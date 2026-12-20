package org.redeck

import android.app.Application
import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.Room
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import java.io.File
import java.io.IOException

private val Context.settings by preferencesDataStore("settings")
private val defaultView = stringPreferencesKey("view")
private val sorting = stringPreferencesKey("sorting")
private val invert = booleanPreferencesKey("invert")
private val shelfTheme = stringPreferencesKey("theme")
private val pulseOnDisplay = booleanPreferencesKey("pulseOnDisplay")
private val motion = booleanPreferencesKey("motion")
private val lastGame = stringPreferencesKey("lastGame")

private val effectsEnabled = booleanPreferencesKey("effectsEnabled")
private val musicEnabled = booleanPreferencesKey("musicEnabled")
private val effectsVolume = stringPreferencesKey("effectsVolume")
private val musicVolume = stringPreferencesKey("musicVolume")

enum class ShelfTheme {
    Graphite, Retro, Solo, Prism, Relay;

    companion object {
        fun fromStored(name: String?): ShelfTheme =
            if (name == "Porcelain") Retro else entries.find { it.name == name } ?: Graphite
    }
}

data class Settings(val initial: Shelf = Shelf.All, val order: Order = Order.Title,
                    val swap: Boolean = false, val animate: Boolean = true, val last: String? = null,
                    val audio: AudioSettings = AudioSettings(), val theme: ShelfTheme = ShelfTheme.Graphite,
                    val pulseOnDisplay: Boolean = false)
data class Library(val apps: List<Game>, val settings: Settings)

internal val libraryMigration1To2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE Customization ADD COLUMN projectUrl TEXT")
        db.execSQL("ALTER TABLE Customization ADD COLUMN portNotes TEXT")
    }
}

internal val libraryMigration2To3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE Customization ADD COLUMN shell TEXT")
        db.execSQL("ALTER TABLE Customization ADD COLUMN crop TEXT")
    }
}

class DeckModel(private val context: Application) : AndroidViewModel(context) {
    private val db = Room.databaseBuilder(context, LibraryDb::class.java, "library.db")
        .addMigrations(libraryMigration1To2, libraryMigration2To3).build()
    private val dao = db.games()
    private val packages = MutableStateFlow<List<Installed>?>(null)
    private fun readSettings(p: Preferences) =
        Settings(Shelf.entries.find { it.name == p[defaultView] } ?: Shelf.All,
            Order.entries.find { it.name == p[sorting] } ?: Order.Title,
            p[invert] ?: false, p[motion] ?: true, p[lastGame],
            AudioSettings(p[effectsEnabled] ?: true, p[musicEnabled] ?: true,
                Volume.entries.find { it.name == p[effectsVolume] } ?: Volume.Medium,
                Volume.entries.find { it.name == p[musicVolume] } ?: Volume.Low),
            ShelfTheme.fromStored(p[shelfTheme]), p[pulseOnDisplay] ?: false)

    private val preferences = context.settings.data.catch {
        if (it is IOException) emit(emptyPreferences()) else throw it
    }.map(::readSettings)
    val library = combine(packages.filterNotNull(), dao.observe(), preferences) { installed, saved, settings ->
        Library(reconcile(installed, saved), settings)
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val notices = MutableSharedFlow<String>(extraBufferCapacity = 2)
    val messages = notices.asSharedFlow()
    private var scan: Job? = null

    fun refresh() {
        scan?.cancel()
        scan = viewModelScope.launch {
            try {
                packages.value = withContext(Dispatchers.IO) {
                    context.packageManager.installed(context.packageName)
                }
            } catch (_: SecurityException) {
                if (packages.value == null) packages.value = emptyList()
                notices.emit("Android blocked access to installed apps")
            }
        }
    }

    fun configure(change: (Settings) -> Settings) = viewModelScope.launch {
        context.settings.edit {
            // Apply each input to the latest stored values, even between UI frames.
            val s = change(readSettings(it))
            it[defaultView] = s.initial.name
            it[sorting] = s.order.name
            it[invert] = s.swap
            it[motion] = s.animate
            it[pulseOnDisplay] = s.pulseOnDisplay
            it[shelfTheme] = s.theme.name
            it[effectsEnabled] = s.audio.effects
            it[musicEnabled] = s.audio.music
            it[effectsVolume] = s.audio.effectsVolume.name
            it[musicVolume] = s.audio.musicVolume.name
        }
    }

    fun edit(id: String, change: (Customization) -> Customization) = viewModelScope.launch {
        dao.update(id, change)
    }

    fun played(id: String) = viewModelScope.launch {
        dao.update(id) { it.copy(played = System.currentTimeMillis()) }
        context.settings.edit { it[lastGame] = id }
    }

    fun artwork(id: String, type: Art, uri: Uri?) = viewModelScope.launch(Dispatchers.IO) {
        var newFile: File? = null
        try {
            if (uri != null) newFile = importImage(context, uri)
            var old: String? = null
            dao.update(id) {
                old = it.art(type)
                it.withArt(type, newFile?.absolutePath)
            }
            old?.let { File(it).delete() }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            newFile?.delete()
            notices.emit("Couldn’t save artwork. Choose an image under 32 MB.")
        }
    }

    fun saveLook(id: String, look: WorkshopLook) = viewModelScope.launch(Dispatchers.IO) {
        var fresh: File? = null
        try {
            val bytes = look.cover
            if (bytes != null) {
                fresh = File.createTempFile("art", ".img", context.filesDir)
                fresh.writeBytes(bytes)
            }
            var old: String? = null
            dao.update(id) {
                if (fresh != null) old = it.tile
                it.copy(shell = look.shell.takeUnless { value -> value == ShellColor.Standard }?.name,
                    crop = look.crop.takeUnless { value -> value == CoverCrop.Fill }?.name,
                    tile = fresh?.absolutePath ?: it.tile)
            }
            fresh = null
            old?.let { File(it).delete() }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            fresh?.delete()
            notices.emit("Couldn’t save the cartridge look.")
        }
    }

    override fun onCleared() { db.close() }
}

// Copy the original so EXIF rotation and logo transparency survive import.
internal fun importImage(context: Context, uri: Uri): File {
    val target = File.createTempFile("art", ".img", context.filesDir)
    try {
        requireNotNull(context.contentResolver.openInputStream(uri)).use { input ->
            target.outputStream().use { out ->
                val buffer = ByteArray(32768)
                var total = 0
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    total += count
                    require(total <= 32 * 1024 * 1024)
                    out.write(buffer, 0, count)
                }
            }
        }
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(target.path, opts)
        require(opts.outWidth in 1..16384 && opts.outHeight in 1..16384)
        opts.inJustDecodeBounds = false
        opts.inSampleSize = (maxOf(opts.outWidth, opts.outHeight) / 128).coerceAtLeast(1)
        requireNotNull(BitmapFactory.decodeFile(target.path, opts)).recycle()
        return target
    } catch (e: Exception) {
        target.delete()
        throw e
    }
}
