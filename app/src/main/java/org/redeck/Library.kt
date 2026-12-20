package org.redeck

import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import androidx.room.*
import kotlinx.coroutines.flow.Flow

enum class Shelf(val title: String) { All("All games"), Favorites("Favorites"), Recent("Recently played") }
enum class Order(val title: String) { Title("Title A–Z"), Played("Last played"), Installed("Newest first") }
enum class Art(val label: String) { Background("Background"), Tile("Shelf artwork"), Logo("Game logo") }

@Entity
data class Customization(
    @PrimaryKey val id: String,
    val name: String? = null,
    val included: Boolean? = null,
    val favorite: Boolean = false,
    val played: Long = 0,
    val background: String? = null,
    val tile: String? = null,
    val logo: String? = null,
    val projectUrl: String? = null,
    val portNotes: String? = null,
    val shell: String? = null,
    val crop: String? = null
) {
    fun art(type: Art) = when (type) {
        Art.Background -> background
        Art.Tile -> tile
        Art.Logo -> logo
    }
    fun withArt(type: Art, path: String?) = when (type) {
        Art.Background -> copy(background = path)
        Art.Tile -> copy(tile = path)
        Art.Logo -> copy(logo = path)
    }
}

@Dao
interface GameDao {
    @Query("SELECT * FROM Customization") fun observe(): Flow<List<Customization>>
    @Query("SELECT * FROM Customization WHERE id = :id") suspend fun get(id: String): Customization?
    @Upsert suspend fun put(value: Customization)

    @Transaction
    suspend fun update(id: String, transform: (Customization) -> Customization) {
        put(transform(get(id) ?: Customization(id)))
    }
}

@Database(entities = [Customization::class], version = 3)
abstract class LibraryDb : RoomDatabase() {
    abstract fun games(): GameDao
}

data class Installed(val id: String, val label: String, val game: Boolean, val installed: Long, val updatedAt: Long = 0,
                     val versionName: String? = null, val versionCode: Long? = null)
data class Game(val app: Installed, val info: Customization = Customization(app.id)) {
    val title get() = info.name ?: app.label
    val visible get() = info.included ?: app.game
    val id get() = app.id
}

fun reconcile(installed: List<Installed>, saved: List<Customization>): List<Game> {
    val records = saved.associateBy { it.id }
    return installed.distinctBy { it.id }.map { Game(it, records[it.id] ?: Customization(it.id)) }
        .sortedWith(compareBy({ it.app.label.lowercase() }, { it.id }))
}

fun List<Game>.shelf(view: Shelf, order: Order): List<Game> {
    val byTitle = compareBy<Game>({ it.title.lowercase() }, { it.id })
    val sort = when (if (view == Shelf.Recent) Order.Played else order) {
        Order.Title -> byTitle
        Order.Played -> compareByDescending<Game> { it.info.played }.then(byTitle)
        Order.Installed -> compareByDescending<Game> { it.app.installed }.then(byTitle)
    }
    return filter { it.visible && when (view) {
        Shelf.All -> true
        Shelf.Favorites -> it.info.favorite
        Shelf.Recent -> it.info.played > 0
    } }.sortedWith(sort)
}

@Suppress("DEPRECATION")
fun PackageManager.installed(self: String): List<Installed> {
    val main = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    return queryIntentActivities(main, 0).map { it.activityInfo.applicationInfo }
        .filter { it.packageName != self }.distinctBy { it.packageName }.mapNotNull { app ->
            try {
                val pkg = getPackageInfo(app.packageName, 0)
                Installed(app.packageName, app.loadLabel(this).toString(),
                    app.category == ApplicationInfo.CATEGORY_GAME || app.flags and ApplicationInfo.FLAG_IS_GAME != 0,
                    pkg.firstInstallTime, pkg.lastUpdateTime, pkg.versionName,
                    if (Build.VERSION.SDK_INT >= 28) pkg.longVersionCode else pkg.versionCode.toLong())
            } catch (_: PackageManager.NameNotFoundException) { null }
        }
}
