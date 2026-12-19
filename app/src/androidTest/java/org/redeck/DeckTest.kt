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
    private var launched: String? = null
    private val apps = listOf("Aster", "Boreal", "Coast").map {
        Installed("test.$it", it, true, 0)
    }
    private val state = mutableStateOf(Library(reconcile(apps, emptyList()), Settings(animate = false)))

    private fun render() {
        compose.setContent {
            pad = androidx.compose.runtime.remember { Controls() }
            Deck(state.value, pad, { launched = it }, { id, change ->
                state.value = state.value.copy(apps = state.value.apps.map {
                    if (it.id == id) it.copy(info = change(it.info)) else it
                })
            }, { state.value = state.value.copy(settings = it) }, { _, _, _ -> }, {})
        }
    }

    private fun press(vararg codes: Int) {
        compose.runOnIdle {
            codes.forEach { assertTrue(pad.key(KeyEvent(KeyEvent.ACTION_DOWN, it))) }
        }
        compose.waitForIdle()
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
