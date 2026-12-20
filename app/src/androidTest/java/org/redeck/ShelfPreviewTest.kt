package org.redeck

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.activity.ComponentActivity
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
import org.junit.Test
import java.io.File

/** The test APK owns all six sample tiles. No records are inserted in the user's library. */
class ShelfPreviewTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test fun rendersLocalArtworkAndSwitchesTitles() {
        val activity = compose.activity
        val dir = File(activity.cacheDir, "preview").apply { mkdirs() }
        val art = InstrumentationRegistry.getInstrumentation().context.assets.open("shelf.png").use {
            BitmapFactory.decodeStream(it)
        }
        val titles = listOf("Cloudbound", "Drift Pass", "Emberling", "Flight Zero", "Foxblade", "High Meadow")
        val games = titles.mapIndexed { i, title ->
            val tile = File(dir, "tile$i.png")
            val size = art.width / 3
            val icon = Bitmap.createBitmap(art, i % 3 * size, i / 3 * size, size, size)
            tile.outputStream().use { icon.compress(Bitmap.CompressFormat.PNG, 100, it) }
            val app = Installed("preview.$i", title, true, 0)
            Game(app, Customization(app.id, tile = tile.path, favorite = i == 0))
        }
        art.recycle()
        compose.runOnUiThread {
            val window = activity.window
            WindowCompat.setDecorFitsSystemWindows(window, false)
            WindowCompat.getInsetsController(window, window.decorView).hide(WindowInsetsCompat.Type.systemBars())
        }
        val pad = Controls()
        val library = mutableStateOf(Library(games, Settings(animate = false)))
        // Show the release APK's music controls without bundling the recording in tests.
        compose.setContent { Deck(library.value, pad, {}, { _, _ -> }, {}, { _, _, _ -> }, {}, hasMusic = true) }
        compose.onNodeWithText("Cloudbound").assertIsDisplayed()
        // Wait for Coil's asynchronous decodes, outside Compose's idle tracking.
        compose.waitUntil(10000) {
            (coil.Coil.imageLoader(activity).memoryCache?.keys?.size ?: 0) >= games.size
        }
        fun capture(name: String) {
            compose.waitForIdle()
            File(dir, "$name.png").outputStream().use {
                compose.onRoot().captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it)
            }
        }
        for (theme in ShelfTheme.entries) {
            compose.runOnIdle { library.value = Library(games, Settings(theme = theme, animate = false)) }
            compose.onNodeWithText("Cloudbound").assertIsDisplayed()
            capture(theme.name)
            compose.runOnIdle { pad.handle(Press.Right) }
            compose.onNodeWithText("Drift Pass").assertIsDisplayed()
            compose.onNodeWithContentDescription("Drift Pass").assertIsSelected().assertIsDisplayed()
            compose.runOnIdle { pad.handle(Press.Left) }
            compose.runOnIdle { library.value = library.value.copy(apps = emptyList()) }
            compose.onNodeWithText("Manage library").assertIsDisplayed()
            capture(theme.name + "Empty")
        }

        // Keep guide screenshots on the same sample library as the theme previews.
        compose.runOnIdle { library.value = Library(games, Settings(theme = ShelfTheme.Retro)) }
        fun press(vararg keys: Press) {
            for (key in keys) compose.runOnIdle { pad.handle(key) }
        }
        press(Press.Start)
        compose.onNodeWithText("Appearance").assertIsDisplayed()
        capture("Settings")
        press(Press.Down, Press.A, Press.A)
        compose.onNodeWithText("Prism").assertExists()
        capture("Themes")
        press(Press.B, Press.B)
        repeat(2) { press(Press.Down) }
        press(Press.A)
        compose.onNodeWithText("Background music").assertIsDisplayed()
        capture("Audio")
        press(Press.B, Press.B, Press.Y, Press.A)
        compose.onNodeWithText("Save").assertIsDisplayed()
        capture("Rename")
        press(Press.B, Press.Down, Press.A)
        compose.onNodeWithText("Shelf artwork").assertIsDisplayed()
        capture("Artwork")
        press(Press.B, Press.B, Press.Start, Press.Down, Press.A)
        repeat(3) { press(Press.Down) }
        press(Press.A)
        compose.onNodeWithText("PRESS ANY BUTTON TO WAKE").assertIsDisplayed()
        capture("Pulse")
        press(Press.A)
        compose.onNodeWithText("PRESS ANY BUTTON TO WAKE").assertDoesNotExist()
    }
}
