package org.redeck

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class SettingsNavigationTest {
    @get:Rule val compose = createComposeRule()
    private lateinit var pad: Controls
    private var launched: String? = null
    private val library = mutableStateOf(Library(
        reconcile(listOf(Installed("settings.test", "Settings sample", true, 0)), emptyList()),
        Settings(animate = false)
    ))

    private fun render() {
        compose.setContent {
            pad = androidx.compose.runtime.remember { Controls() }
            Deck(library.value, pad, { launched = it }, { _, _ -> },
                { change -> library.value = library.value.copy(settings = change(library.value.settings)) },
                { _, _, _ -> }, {})
        }
    }

    private fun press(vararg keys: Press) {
        keys.forEach {
            compose.runOnIdle { pad.handle(it) }
            compose.waitForIdle()
        }
    }

    @Test fun settingsBackReturnsToTheSameCategoryAndStartClosesSettings() {
        render()
        press(Press.Start, Press.A)
        compose.onNodeWithText("Select installed apps to add or hide.").assertIsDisplayed()
        press(Press.B, Press.A)
        compose.onNodeWithText("Select installed apps to add or hide.").assertIsDisplayed()

        press(Press.B, Press.Down, Press.Down, Press.A)
        compose.onNodeWithText("Confirm button").assertIsDisplayed()
        press(Press.B, Press.A)
        compose.onNodeWithText("Confirm button").assertIsDisplayed()
        press(Press.Start, Press.A)
        compose.runOnIdle { assertEquals("settings.test", launched) }
    }

    @Test fun themePickerOpensOnTheSavedChoiceAndPulseLivesInAppearance() {
        render()
        press(Press.Start, Press.Down, Press.A, Press.A)
        compose.onNodeWithText("Choose a theme").assertIsDisplayed()
        compose.onNodeWithText("In use").assertIsDisplayed()
        press(Press.Down, Press.A)
        compose.runOnIdle { assertEquals(ShelfTheme.Retro, library.value.settings.theme) }

        // Open the picker again and choose the next theme without moving back to the
        // previous focus manually. The saved Retro row must be the starting point.
        press(Press.A, Press.Down, Press.A)
        compose.runOnIdle { assertEquals(ShelfTheme.Solo, library.value.settings.theme) }

        press(Press.Down, Press.Down, Press.A)
        compose.runOnIdle { assertTrue(library.value.settings.pulseOnDisplay) }
        compose.onNodeWithText("Preview Pulse").assertIsDisplayed()
    }
}
