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
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import java.io.File
import java.io.IOException

private val Context.settings by preferencesDataStore("settings")
private val defaultView = stringPreferencesKey("view")
private val sorting = stringPreferencesKey("sorting")
private val invert = booleanPreferencesKey("invert")
private val motion = booleanPreferencesKey("motion")
private val lastGame = stringPreferencesKey("lastGame")

data class Settings(val initial: Shelf = Shelf.All, val order: Order = Order.Title,
                    val swap: Boolean = false, val animate: Boolean = true, val last: String? = null)
data class Library(val apps: List<Game>, val settings: Settings)

class DeckModel(private val context: Application) : AndroidViewModel(context) {
    private val db = Room.databaseBuilder(context, LibraryDb::class.java, "library.db").build()
    private val dao = db.games()
    private val packages = MutableStateFlow<List<Installed>?>(null)
    private val preferences = context.settings.data.catch {
        if (it is IOException) emit(emptyPreferences()) else throw it
    }.map { p ->
        Settings(Shelf.entries.find { it.name == p[defaultView] } ?: Shelf.All,
            Order.entries.find { it.name == p[sorting] } ?: Order.Title,
            p[invert] ?: false, p[motion] ?: true, p[lastGame])
    }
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

    fun configure(s: Settings) = viewModelScope.launch {
        context.settings.edit {
            it[defaultView] = s.initial.name
            it[sorting] = s.order.name
            it[invert] = s.swap
            it[motion] = s.animate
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
