package org.redeck

import android.content.Context
import android.net.Uri
import android.view.KeyEvent
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import java.io.File

class DeckTest {
    @get:Rule val compose = createComposeRule()
    private val context get() = ApplicationProvider.getApplicationContext<Context>()
    private lateinit var pad: Controls
    private val cues = mutableListOf<Cue>()
    private var launched: String? = null
    private var launchCount = 0
    private val external = mutableStateOf(false)
    private val apps = listOf("Aster", "Boreal", "Coast").map {
        Installed("test.$it", it, true, 0)
    }
    private val state = mutableStateOf(Library(reconcile(apps, emptyList()), Settings(animate = false)))

    private fun render(pulseIdleMillis: Long = 45_000L) {
        compose.setContent {
            pad = androidx.compose.runtime.remember { Controls() }
            Deck(state.value, pad, { launched = it; launchCount++ }, { id, change ->
                state.value = state.value.copy(apps = state.value.apps.map {
                    if (it.id == id) it.copy(info = change(it.info)) else it
                })
            }, { state.value = state.value.copy(settings = it(state.value.settings)) }, { _, _, _ -> }, {}, sound = { cues += it }, hasMusic = true, saveLook = { id, look ->
                state.value = state.value.copy(apps = state.value.apps.map {
                    if (it.id == id) it.copy(info = it.info.copy(shell = look.shell.name, crop = look.crop.name)) else it
                })
            }, externalDisplay = external.value, pulseIdleMillis = pulseIdleMillis)
        }
        // A cold emulator can install the app before the first window attaches.
        compose.waitUntil(8000) {
            runCatching { compose.onAllNodesWithText("All games").fetchSemanticsNodes().isNotEmpty() }
                .getOrDefault(false)
        }
    }

    private fun press(vararg codes: Int) {
        compose.runOnIdle {
            codes.forEach { assertTrue(pad.key(KeyEvent(KeyEvent.ACTION_DOWN, it))) }
        }
        compose.waitForIdle()
    }

    @Test fun portCardStaysWithSelectedPackageAndBackRestoresPlay() {
        state.value = state.value.copy(apps = state.value.apps.map {
            if (it.id == "test.Boreal") it.copy(
                app = it.app.copy(versionName = "1.4", versionCode = 14),
                info = it.info.copy(name = "Boreal portable", included = true)) else it
        })
        render()
        press(KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_BUTTON_Y)
        press(KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_BUTTON_A)
        compose.onNodeWithText("Port Card").assertIsDisplayed()
        compose.onNodeWithText("1.4 (14)").assertIsDisplayed()
        compose.onNodeWithText("Add my notes").performClick()
        compose.onNode(hasSetTextAction()).performTextInput("Undocked only")
        compose.onNodeWithText("Save").performClick()
        compose.runOnIdle {
            assertEquals("Undocked only", state.value.apps.single { it.id == "test.Boreal" }.info.portNotes)
            assertNull(state.value.apps.single { it.id == "test.Aster" }.info.portNotes)
        }
        press(KeyEvent.KEYCODE_BUTTON_B)
        compose.onNodeWithText("Game options").assertIsDisplayed()
        press(KeyEvent.KEYCODE_BUTTON_B, KeyEvent.KEYCODE_BUTTON_A)
        assertEquals("test.Boreal", launched)
    }

    @Test fun portCardMigrationPreservesExistingCustomization() {
        val name = "port-card-migration-test.db"
        context.deleteDatabase(name)
        context.openOrCreateDatabase(name, Context.MODE_PRIVATE, null).use {
            it.execSQL("CREATE TABLE Customization (id TEXT NOT NULL PRIMARY KEY, name TEXT, included INTEGER, favorite INTEGER NOT NULL, played INTEGER NOT NULL, background TEXT, tile TEXT, logo TEXT)")
            it.execSQL("INSERT INTO Customization VALUES ('test.port', 'Saved name', 1, 1, 10, NULL, 'saved-cover', NULL)")
            it.version = 1
        }
        val db = Room.databaseBuilder(context, LibraryDb::class.java, name)
            .addMigrations(libraryMigration1To2, libraryMigration2To3).build()
        try {
            runBlocking {
                val old = requireNotNull(db.games().get("test.port"))
                assertEquals("Saved name", old.name)
                assertEquals("saved-cover", old.tile)
                assertTrue(old.favorite)
                assertNull(old.portNotes)
                db.games().update(old.id) { it.copy(portNotes = "Good undocked") }
                assertEquals("Good undocked", db.games().get(old.id)?.portNotes)
            }
        } finally {
            db.close()
            context.deleteDatabase(name)
        }
    }

    @Test fun workshopPreviewsBeforeSaveAndRetainsSelectedGame() {
        render()
        press(KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_BUTTON_Y)
        compose.onNodeWithText("Cartridge Workshop").performClick()
        compose.onNodeWithText("CARTRIDGE PREVIEW").assertIsDisplayed()
        press(KeyEvent.KEYCODE_BUTTON_A)
        compose.onNodeWithText("Cobalt").assertIsDisplayed()
        compose.runOnIdle { assertNull(state.value.apps[1].info.shell) }
        press(KeyEvent.KEYCODE_BUTTON_B)
        compose.onNodeWithText("Game options").assertIsDisplayed()
        press(KeyEvent.KEYCODE_BUTTON_A)
        compose.onNodeWithText("Theme default").assertIsDisplayed()
        press(KeyEvent.KEYCODE_BUTTON_A, KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_BUTTON_A)
        compose.onNodeWithText("Fit entire cover").assertIsDisplayed()
        repeat(4) { press(KeyEvent.KEYCODE_DPAD_DOWN) }
        press(KeyEvent.KEYCODE_BUTTON_A)
        compose.runOnIdle {
            assertEquals("Cobalt", state.value.apps[1].info.shell)
            assertEquals("Fit", state.value.apps[1].info.crop)
            assertNull(state.value.apps[0].info.shell)
        }
        press(KeyEvent.KEYCODE_BUTTON_B, KeyEvent.KEYCODE_BUTTON_A)
        assertEquals("test.Boreal", launched)
    }

    @Test fun lookFileRoundTripsOnlyAppearanceAndRejectsBrokenInput() {
        val bitmap = android.graphics.Bitmap.createBitmap(24, 24, android.graphics.Bitmap.Config.ARGB_8888)
        bitmap.eraseColor(android.graphics.Color.MAGENTA)
        val cover = java.io.ByteArrayOutputStream().use {
            bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it)
            it.toByteArray()
        }
        bitmap.recycle()
        val encoded = LookFile.encode(WorkshopLook(ShellColor.Jade, CoverCrop.Close, cover))
        val decoded = LookFile.decode(encoded.inputStream())
        assertEquals(ShellColor.Jade, decoded.shell)
        assertEquals(CoverCrop.Close, decoded.crop)
        assertNotNull(decoded.cover)
        assertEquals(setOf("format", "version", "shell", "crop", "cover"),
            org.json.JSONObject(encoded.decodeToString()).keys().asSequence().toSet())
        assertNull(LookFile.decode(LookFile.encode(WorkshopLook(ShellColor.Standard, CoverCrop.Fill)).inputStream()).cover)
        assertTrue(runCatching { LookFile.decode(encoded.decodeToString().replace("Jade", "Bad").byteInputStream()) }.isFailure)
        assertTrue(runCatching { LookFile.decode("not a look".byteInputStream()) }.isFailure)
        assertTrue(runCatching { LookFile.readBytes(ByteArray(9).inputStream(), 8) }.isFailure)
    }

    @Test fun onlyRealMovesMakeSoundAndTouchSharesControllerCues() {
        render()
        press(KeyEvent.KEYCODE_DPAD_LEFT)
        compose.onNodeWithText("All games").performClick()
        compose.waitForIdle()
        assertTrue(cues.isEmpty())
        press(KeyEvent.KEYCODE_DPAD_RIGHT)
        press(KeyEvent.KEYCODE_BUTTON_X)
        compose.onNodeWithText("Favorites").performClick()
        compose.waitForIdle()
        press(KeyEvent.KEYCODE_DPAD_RIGHT)
        press(KeyEvent.KEYCODE_BUTTON_Y)
        press(KeyEvent.KEYCODE_BUTTON_B)
        press(KeyEvent.KEYCODE_BUTTON_A)
        assertEquals(listOf(Cue.Move, Cue.Favorite, Cue.Snap, Cue.Confirm, Cue.Back, Cue.Launch), cues)
    }

    @Test fun musicAndEffectsHaveIndependentControls() {
        render()
        press(KeyEvent.KEYCODE_BUTTON_START)
        repeat(3) { press(KeyEvent.KEYCODE_DPAD_DOWN) }
        press(KeyEvent.KEYCODE_BUTTON_A)
        assertEquals(AudioSettings(), state.value.settings.audio)
        compose.onNodeWithText("Background music").performClick()
        compose.waitForIdle()
        assertTrue(state.value.settings.audio.effects)
        assertFalse(state.value.settings.audio.music)
        compose.onNodeWithText("Music volume").performClick()
        compose.waitForIdle()
        assertEquals(Volume.Medium, state.value.settings.audio.musicVolume)
        compose.onNodeWithText("UI volume").performClick()
        compose.waitForIdle()
        assertEquals(Volume.High, state.value.settings.audio.effectsVolume)
        compose.onNodeWithText("UI sounds").performClick()
        compose.waitForIdle()
        cues.clear()
        press(KeyEvent.KEYCODE_DPAD_DOWN)
        compose.onNodeWithText("Background music").performClick()
        compose.waitForIdle()
        assertEquals(AudioSettings(effects = false, music = true, effectsVolume = Volume.High,
            musicVolume = Volume.Medium), state.value.settings.audio)
        compose.onNodeWithText("Off").assertIsDisplayed()
        compose.onNodeWithText("High").assertIsDisplayed()
        press(KeyEvent.KEYCODE_BUTTON_START)
        press(KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_BUTTON_X, KeyEvent.KEYCODE_BUTTON_R1)
        assertTrue(cues.isEmpty())
    }

    @Test fun cyclingThemesPreservesFocusLaunchAndBack() {
        render()
        press(KeyEvent.KEYCODE_DPAD_RIGHT)
        for (theme in listOf(ShelfTheme.Retro, ShelfTheme.Solo, ShelfTheme.Prism, ShelfTheme.Relay, ShelfTheme.Graphite)) {
            press(KeyEvent.KEYCODE_BUTTON_START)
            press(KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_BUTTON_A)
            compose.onNodeWithText("Theme").performClick()
            compose.onNodeWithText(theme.name).performClick()
            assertEquals(theme, state.value.settings.theme)
            press(KeyEvent.KEYCODE_BUTTON_B, KeyEvent.KEYCODE_BUTTON_B)
            compose.onNodeWithContentDescription("Boreal").assertIsSelected().assertIsDisplayed()
            press(KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_BUTTON_A)
            assertEquals("test.Coast", launched)
            launched = null
            press(KeyEvent.KEYCODE_BUTTON_R1)
            compose.onNodeWithText("No favorites yet").assertIsDisplayed()
            press(KeyEvent.KEYCODE_ESCAPE)
            compose.onNodeWithContentDescription("Coast").assertIsSelected()
            press(KeyEvent.KEYCODE_DPAD_LEFT)
        }
    }

    @Test fun relayCancelsOrLaunchesExactlyOnce() {
        state.value = state.value.copy(settings = Settings(theme = ShelfTheme.Relay, animate = true))
        render()
        press(KeyEvent.KEYCODE_DPAD_RIGHT)
        press(KeyEvent.KEYCODE_BUTTON_A, KeyEvent.KEYCODE_BUTTON_B)
        assertNull(launched)
        press(KeyEvent.KEYCODE_BUTTON_A, KeyEvent.KEYCODE_BUTTON_A)
        compose.waitUntil(3000) { launched != null }
        assertEquals("test.Boreal", launched)
        assertEquals(1, launchCount)
    }

    @Test fun pulseWakesWithoutLaunchingAndKeepsTheSelection() {
        state.value = state.value.copy(settings = Settings(pulseOnDisplay = true, animate = false))
        render(pulseIdleMillis = 900)
        press(KeyEvent.KEYCODE_DPAD_RIGHT)
        compose.onNodeWithText("PRESS ANY BUTTON TO WAKE").assertDoesNotExist()
        compose.runOnIdle { external.value = true }
        compose.waitUntil(4000) { compose.onAllNodesWithText("PRESS ANY BUTTON TO WAKE").fetchSemanticsNodes().isNotEmpty() }
        press(KeyEvent.KEYCODE_BUTTON_A)
        assertNull(launched)
        compose.onNodeWithText("PRESS ANY BUTTON TO WAKE").assertDoesNotExist()
        compose.onNodeWithContentDescription("Boreal").assertIsSelected()
        press(KeyEvent.KEYCODE_BUTTON_A)
        assertEquals("test.Boreal", launched)
        compose.waitUntil(4000) { compose.onAllNodesWithText("PRESS ANY BUTTON TO WAKE").fetchSemanticsNodes().isNotEmpty() }
        compose.runOnIdle { external.value = false }
        compose.onNodeWithText("PRESS ANY BUTTON TO WAKE").assertDoesNotExist()
    }

    @Test fun rapidInputLaunchesFocusedGameAndHandlesRemoval() {
        render()
        press(KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_BUTTON_A)
        assertEquals("test.Coast", launched)
        press(KeyEvent.KEYCODE_BUTTON_X)
        press(KeyEvent.KEYCODE_BUTTON_R1)
        compose.onNodeWithText("Coast").assertExists()
        press(KeyEvent.KEYCODE_BUTTON_X)
        compose.onNodeWithText("No favorites yet").assertExists()
        press(KeyEvent.KEYCODE_BUTTON_B)
        compose.runOnIdle { state.value = state.value.copy(apps = state.value.apps.dropLast(1)) }
        compose.onNodeWithText("Boreal").assertExists()
    }

    @Test fun shoulderAndConfirmInOneFrameLaunchFromNewShelf() {
        state.value = state.value.copy(apps = reconcile(apps, listOf(
            Customization("test.Boreal", favorite = true))))
        render()
        press(KeyEvent.KEYCODE_BUTTON_R1, KeyEvent.KEYCODE_BUTTON_A)
        assertEquals("test.Boreal", launched)
    }

    @Test fun canRenameAndHideUsingControllerOnly() {
        render()
        press(KeyEvent.KEYCODE_BUTTON_Y)
        press(KeyEvent.KEYCODE_BUTTON_A)
        press(KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_BUTTON_A, KeyEvent.KEYCODE_BUTTON_START)
        press(KeyEvent.KEYCODE_BUTTON_B)
        compose.onNodeWithText("AsterB").assertExists()
        press(KeyEvent.KEYCODE_BUTTON_Y)
        press(KeyEvent.KEYCODE_BUTTON_R1, KeyEvent.KEYCODE_BUTTON_A)
        compose.onNodeWithText("AsterB").assertDoesNotExist()
        compose.onNodeWithText("Boreal").assertExists()
    }

    @Test fun canAddMissedPortAndLaunchWithSwappedButtons() {
        state.value = Library(reconcile(apps.map { it.copy(game = false) }, emptyList()),
            Settings(swap = true, animate = false))
        render()
        press(KeyEvent.KEYCODE_BUTTON_B)
        press(KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_BUTTON_B)
        press(KeyEvent.KEYCODE_BUTTON_A)
        compose.onNodeWithText("Boreal").assertExists()
        press(KeyEvent.KEYCODE_BUTTON_B)
        assertEquals("test.Boreal", launched)
    }

    @Test fun artworkCopyAndMetadataSurviveDatabaseReopen() = runBlocking {
        val file = importImage(context, Uri.parse("android.resource://${context.packageName}/${R.drawable.valley}"))
        val name = "test-library.db"
        fun database() = Room.databaseBuilder(context, LibraryDb::class.java, name).build()
        suspend fun withDb(block: suspend (LibraryDb) -> Unit) {
            val db = database()
            try { block(db) } finally { db.close() }
        }
        try {
            withDb {
                it.games().update("test") { row -> row.withArt(Art.Background, file.path) }
                it.games().update("test") { row -> row.copy(favorite = true) }
            }
            withDb {
                val row = requireNotNull(it.games().get("test"))
                assertTrue(row.favorite)
                assertTrue(File(requireNotNull(row.background)).length() > 0)
            }
        } finally {
            file.delete()
            context.deleteDatabase(name)
        }
    }
}
