package org.redeck

import android.content.*
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.hardware.display.DisplayManager
import android.view.KeyEvent
import android.view.MotionEvent
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.*
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle

class MainActivity : ComponentActivity() {
    private val model by viewModels<DeckModel>()
    private val controls = Controls()
    private val audio by lazy { DeckAudio(applicationContext) }
    private var resumed = false
    private var activeWindow by mutableStateOf(false)
    private var externalDisplay by mutableStateOf(false)
    private val displays by lazy { getSystemService(DisplayManager::class.java) }
    private val displayListener = object : DisplayManager.DisplayListener {
        override fun onDisplayAdded(id: Int) = updateDisplay()
        override fun onDisplayChanged(id: Int) = updateDisplay()
        override fun onDisplayRemoved(id: Int) = updateDisplay()
    }

    private fun updateDisplay() {
        externalDisplay = displays?.getDisplays(DisplayManager.DISPLAY_CATEGORY_PRESENTATION)?.isNotEmpty() == true
    }
    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) = model.refresh()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        volumeControlStream = android.media.AudioManager.STREAM_MUSIC
        setContent {
            // ReDeck supplies one cue per action. Suppress Compose's platform tap click.
            val view = androidx.compose.ui.platform.LocalView.current
            DisposableEffect(view) {
                val original = view.isSoundEffectsEnabled
                view.isSoundEffectsEnabled = false
                onDispose { view.isSoundEffectsEnabled = original }
            }
            val library by model.library.collectAsStateWithLifecycle()
            var target by rememberSaveable { mutableStateOf("") }
            var slot by rememberSaveable { mutableStateOf(Art.Tile) }
            val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
                if (uri != null && target.isNotEmpty()) model.artwork(target, slot, uri)
                target = ""
            }
            LaunchedEffect(model) { model.messages.collect { notice(it) } }
            library?.let {
                SideEffect { audio.configure(it.settings.audio) }
                // Claim focus once so Android delivers the first D-pad press to Controls.
                val focus = remember { FocusRequester() }
                LaunchedEffect(focus) { focus.requestFocus() }
                Box(Modifier.focusRequester(focus).focusable()) {
                    Deck(it, controls, ::play, model::edit, model::configure,
                        artwork = { id, type, clear ->
                            if (clear) model.artwork(id, type, null)
                            else {
                                target = id
                                slot = type
                                try {
                                    picker.launch(arrayOf("image/*"))
                                } catch (_: ActivityNotFoundException) {
                                    notice("No image picker available")
                                }
                            }
                        }, exit = { moveTaskToBack(true) },
                        sound = audio::play, hasMusic = audio.hasMusic, saveLook = model::saveLook,
                        externalDisplay = externalDisplay, activeWindow = activeWindow)
                }
            }
        }
    }

    private fun notice(message: String) = Toast.makeText(this, message, Toast.LENGTH_SHORT).show()

    private fun play(id: String) {
        controls.stop()
        try {
            val intent = packageManager.getLaunchIntentForPackage(id) ?: throw ActivityNotFoundException()
            audio.foreground(false)
            startActivity(intent)
            model.played(id)
        } catch (e: RuntimeException) {
            if (e !is ActivityNotFoundException && e !is SecurityException) throw e
            audio.foreground(resumed && hasWindowFocus())
            notice("Game unavailable. Refreshing library…")
            model.refresh()
        }
    }

    override fun onStart() {
        super.onStart()
        displays?.registerDisplayListener(displayListener, Handler(Looper.getMainLooper()))
        updateDisplay()
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addDataScheme("package")
        }
        ContextCompat.registerReceiver(this, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
    }

    override fun onStop() {
        displays?.unregisterDisplayListener(displayListener)
        unregisterReceiver(receiver)
        super.onStop()
    }

    override fun onResume() {
        super.onResume()
        resumed = true
        activeWindow = hasWindowFocus()
        audio.foreground(hasWindowFocus())
        model.refresh()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        activeWindow = resumed && hasFocus
        audio.foreground(resumed && hasFocus)
        if (!hasFocus) controls.stop()
        else WindowCompat.getInsetsController(window, window.decorView).apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.systemBars())
        }
    }

    override fun onDestroy() {
        audio.release()
        super.onDestroy()
    }

    override fun onPause() {
        resumed = false
        activeWindow = false
        audio.foreground(false)
        controls.stop()
        super.onPause()
    }

    override fun dispatchGenericMotionEvent(ev: MotionEvent) = controls.motion(ev) || super.dispatchGenericMotionEvent(ev)
    // Activity's public dispatch hook intercepts the D-pad before Compose moves focus.
    // AndroidX Core marks its forwarding override as library-only.
    @android.annotation.SuppressLint("RestrictedApi")
    override fun dispatchKeyEvent(event: KeyEvent) = controls.key(event) || super.dispatchKeyEvent(event)
}
