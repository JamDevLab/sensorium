package de.jamdevlab.sensorium.ui

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [35], qualifiers = "en-w384dp-h832dp-mdpi")
class AppTest {
    @get:Rule
    val rule = createComposeRule()

    @Test
    fun searchOpenCountAndGoBack() {
        rule.setContent { App() }
        rule.onNodeWithContentDescription("Search tools").performTextInput("counter")
        rule.onAllNodesWithText("Compass").assertCountEquals(0)
        rule.onNodeWithText("Counter").performClick()
        rule.onNodeWithText("0").assertIsDisplayed()
        repeat(2) { rule.onNodeWithText("+").performClick() }
        rule.onNodeWithText("2").assertIsDisplayed()
        rule.onAllNodesWithText("1").assertCountEquals(0)
        rule.onNodeWithContentDescription("Back").performClick()
        // The search is still there, so "back" leads to where the user came from.
        rule.onNodeWithText("Step counter").assertIsDisplayed()
        rule.onNodeWithContentDescription("Clear").performClick()
        rule.onNodeWithText("Favorites").assertIsDisplayed()
    }
}
