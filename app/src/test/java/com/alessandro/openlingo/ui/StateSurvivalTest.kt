package com.alessandro.openlingo.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Verifica che lo stato UI convertito a rememberSaveable sopravviva alla ricreazione. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class StateSurvivalTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun glassDropdown_mantieneMenuApertoDopoRicreazione() {
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            MaterialTheme {
                GlassDropdown(
                    label = "Livello",
                    options = listOf("A1" to "Livello A1", "A2" to "Livello A2"),
                    selected = "A1",
                    onSelect = {}
                )
            }
        }

        compose.onNodeWithText("Livello A1").performClick()
        compose.onNodeWithText("Livello A2").assertIsDisplayed()

        restoration.emulateSavedInstanceStateRestore()

        compose.onNodeWithText("Livello A2").assertIsDisplayed()
    }
}
