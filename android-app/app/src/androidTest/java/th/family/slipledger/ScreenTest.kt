package th.family.slipledger

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Rule
import org.junit.Test

class ScreenTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun confirmsEntryAndConnectsRealTotal() {
        val merchant = "UI test " + System.currentTimeMillis()
        compose.waitForIdle()
        compose.onNodeWithText("Add manually").performScrollTo().performClick()
        compose.onNodeWithText("Amount (THB)").performTextInput("123.45")
        compose.onNodeWithText("Recipient / shop").performTextInput(merchant)
        compose.onNodeWithText("Confirm and save").performClick()
        compose.waitUntil(10000) {
            compose.onAllNodesWithText("THB 123.45").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText("Transactions", useUnmergedTree = true).performClick()
        compose.onNodeWithText(merchant).performScrollTo().assertIsDisplayed()
        compose.activityRule.scenario.recreate()
        compose.waitForIdle()
        compose.onNodeWithText(merchant).performScrollTo().performClick()
        compose.onNodeWithText("Delete transaction").performScrollTo().performClick()
        compose.onNodeWithText("Delete", substring = false).performClick()
        compose.waitUntil(10000) {
            compose.onAllNodesWithText(merchant).fetchSemanticsNodes().isEmpty()
        }
    }
}
