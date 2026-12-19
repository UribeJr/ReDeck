package org.redeck

import android.animation.ValueAnimator
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.SoundPool
import android.os.SystemClock
import android.util.Log

enum class Cue(val resource: Int) {
    Move(R.raw.ui_move), Snap(R.raw.ui_snap), Confirm(R.raw.ui_confirm),
    Back(R.raw.ui_back), Favorite(R.raw.ui_favorite), Launch(R.raw.ui_launch)
}

enum class Volume(val effects: Float, val music: Float) {
    Low(.25f, .14f), Medium(.55f, .28f), High(.9f, .5f)
}

data class AudioSettings(
    val effects: Boolean = true,
    val music: Boolean = true,
    val effectsVolume: Volume = Volume.Medium,
    val musicVolume: Volume = Volume.Low
)

/** Owned by the foreground activity. SoundPool handles short overlapping cues only. */
class DeckAudio(private val context: Context) {
    private val manager = context.getSystemService(AudioManager::class.java)
    private val musicAttrs = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA)
        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build()
    private val pool = SoundPool.Builder().setMaxStreams(4)
        .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()).build()
    private val sounds = Cue.entries.associateWith { pool.load(context, it.resource, 1) }
    val hasMusic = context.assets.list("")?.contains("lofi.m4a") == true
    private var settings: AudioSettings? = null
    private var active = false
    private var player: MediaPlayer? = null
    private var ready = false
    private var requested = false
    private var focused = false
    private var volume = 0f
    private var fade: ValueAnimator? = null
    private var lastMove = -100L

    private val focus = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
        .setAudioAttributes(musicAttrs)
        .setWillPauseWhenDucked(true)
        .setOnAudioFocusChangeListener { change ->
            if (requested) {
                focused = change == AudioManager.AUDIOFOCUS_GAIN
                when (change) {
                    AudioManager.AUDIOFOCUS_GAIN -> startIfReady()
                    AudioManager.AUDIOFOCUS_LOSS -> pauseMusic(abandon = true)
                    else -> pauseMusic(abandon = false)
                }
            }
        }.build()

    fun configure(next: AudioSettings) {
        val previous = settings
        if (previous == next) return
        settings = next
        if (!next.effects) pool.autoPause()
        if (previous?.music != next.music) {
            updateMusic(explicit = previous != null)
        } else if (previous.musicVolume != next.musicVolume && player?.isPlaying == true) {
            fadeTo(next.musicVolume.music)
        }
    }

    fun foreground(value: Boolean) {
        if (active == value) return
        active = value
        updateMusic(explicit = false)
    }

    fun play(cue: Cue) {
        val current = settings ?: return
        if (!active || !current.effects) return
        if (cue == Cue.Move) {
            val now = SystemClock.uptimeMillis()
            if (now - lastMove < 55) return
            lastMove = now
        }
        val gain = current.effectsVolume.effects
        pool.play(sounds.getValue(cue), gain, gain, 1, 0, 1f)
    }

    private fun updateMusic(explicit: Boolean) {
        if (!active || settings?.music != true || !hasMusic) {
            pauseMusic(abandon = true)
            return
        }
        // Let an existing podcast or music stream keep playing on entry.
        if (!explicit && manager.isMusicActive) return
        if (!requested) {
            requested = manager.requestAudioFocus(focus) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
            focused = requested
        }
        if (!focused) return
        if (player != null) return startIfReady()
        try {
            val track = MediaPlayer()
            player = track
            track.setAudioAttributes(musicAttrs)
            context.assets.openFd("lofi.m4a").use { track.setDataSource(it) }
            track.isLooping = true
            track.setOnPreparedListener {
                if (it === player) {
                    ready = true
                    startIfReady()
                }
            }
            track.setOnErrorListener { failed, what, extra ->
                Log.w("DeckAudio", "Music playback error: $what / $extra")
                if (failed === player) releasePlayer()
                true
            }
            track.prepareAsync()
        } catch (error: Exception) {
            Log.w("DeckAudio", "Could not open background music", error)
            releasePlayer()
        }
    }

    private fun startIfReady() {
        if (!ready || !active || !focused || settings?.music != true) return
        val track = player ?: return
        if (track.isPlaying) return
        track.setVolume(0f, 0f)
        track.start()
        fadeTo(requireNotNull(settings).musicVolume.music)
    }

    private fun fadeTo(target: Float) {
        fade?.cancel()
        fade = ValueAnimator.ofFloat(volume, target).apply {
            duration = if (volume == 0f) 650L else 180L
            addUpdateListener {
                volume = it.animatedValue as Float
                player?.setVolume(volume, volume)
            }
            start()
        }
    }

    private fun pauseMusic(abandon: Boolean) {
        fade?.cancel()
        volume = 0f
        if (ready && player?.isPlaying == true) player?.pause()
        if (abandon && requested) {
            requested = false
            focused = false
            manager.abandonAudioFocusRequest(focus)
        }
    }

    private fun releasePlayer() {
        ready = false
        pauseMusic(abandon = true)
        player?.release()
        player = null
    }

    fun release() {
        active = false
        releasePlayer()
        pool.release()
    }
}
