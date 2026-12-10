package th.family.slipledger

import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.time.LocalDate

/** Public evidence uses only synthetic transactions, never gallery photos or imported slips. */
@RunWith(AndroidJUnit4::class)
class ReferenceParityTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun referenceNavigationThemeAndLiveLedgerProducePublicEvidence() {
        val app = compose.activity.application as SlipApp
        val repository = app.repository
        compose.waitUntil(20000) { repository.ready }
        val preferences = app.getSharedPreferences("gallery-v1", 0)
        val hadEnabled = preferences.contains("enabled")
        val wasEnabled = preferences.getBoolean("enabled", false)
        GalleryAccess.disable(app)
        compose.waitUntil(60000) { !repository.busy.value }
        val original = repository.state.value
        val originalClock = compose.mainClock.autoAdvance
        try {
            replace(repository, referenceFixture())
            compose.onNodeWithContentDescription("Home tab").performClick()
            val wheel = compose.onNodeWithContentDescription("Spending wheel. Total THB 10,500.00")
            wheel.assertIsDisplayed()
            val bounds = wheel.fetchSemanticsNode().boundsInRoot
            assertEquals("Reference wheel keeps its 390:344 scene ratio", 390f / 344f, bounds.width / bounds.height, .025f)
            screenshot("home")

            compose.onNodeWithContentDescription("View alerts").performClick()
            compose.onNodeWithText("Alerts & limits").assertIsDisplayed()

            // The source Home plus opens Settings rather than a manual-entry form.
            compose.onNodeWithContentDescription("Edit cards, limits and rules").performClick()
            compose.onNodeWithText("Cards & AI rules").assertIsDisplayed()
            compose.onNodeWithContentDescription("Open your cards").assertIsDisplayed()
            screenshot("settings")

            compose.onNodeWithContentDescription("Background colour").performClick()
            compose.onNodeWithContentDescription("Periwinkle").performClick()
            compose.waitUntil(10000) { repository.state.value.theme == 8 && !repository.isSaving.value }
            compose.onNodeWithText("BACKGROUND").assertIsDisplayed()
            compose.onNodeWithContentDescription("Periwinkle").assertIsSelected()
            compose.activityRule.scenario.recreate()
            compose.waitForIdle()
            assertEquals("Theme survives activity recreation", 8, repository.state.value.theme)
            compose.onNodeWithContentDescription("Background colour").performClick()
            compose.onNodeWithContentDescription("Periwinkle").assertIsSelected()
            compose.onNodeWithContentDescription("Mist").performClick()
            compose.waitUntil(10000) { repository.state.value.theme == 0 && !repository.isSaving.value }
            // Selecting a theme leaves the panel open. Navigation closes it.
            compose.onNodeWithText("BACKGROUND").assertIsDisplayed()
            compose.runOnIdle { compose.activity.onBackPressedDispatcher.onBackPressed() }
            compose.waitForIdle()

            compose.onNodeWithContentDescription("Flow tab").performClick()
            compose.onNodeWithContentDescription("Spending flow: people, cards, categories and shops. Total THB 10,500.00").assertIsDisplayed()
            compose.onNodeWithText("All spending").assertIsDisplayed()
            screenshot("flow")

            // Freeze Compose's animation clock before entering a continuously spinning graph.
            compose.mainClock.autoAdvance = false
            compose.onNodeWithText("Graph", substring = false).performClick()
            compose.mainClock.advanceTimeBy(100)
            val spinning = compose.onAllNodesWithText("Spinning", substring = false).fetchSemanticsNodes()
            if (spinning.isNotEmpty()) {
                compose.onNodeWithText("Spinning", substring = false).performClick()
            } else {
                // CI may disable Android animations; the app then starts with spin paused.
                compose.onNodeWithText("Spin", substring = false).assertIsDisplayed()
            }
            compose.mainClock.advanceTimeBy(6000)
            compose.onNodeWithContentDescription("3D spending graph. Drag to rotate. Spin paused.").assertIsDisplayed()
            compose.onNodeWithText("Reset", substring = false).performClick()
            compose.mainClock.advanceTimeBy(6000)
            compose.onNodeWithText("All spending").assertIsDisplayed()
            screenshot("graph")
            compose.onNodeWithText("Spin", substring = false).performClick()
            compose.onNodeWithText("Spinning", substring = false).assertIsDisplayed()
            compose.onNodeWithText("Spinning", substring = false).performClick()
            compose.onNodeWithContentDescription("Home tab").performClick()
            compose.mainClock.advanceTimeBy(1000)
            compose.onNodeWithContentDescription("Spending wheel. Total THB 10,500.00").assertIsDisplayed()
            assertEquals("All screens retain the same ledger", 1050000L, MoneyGraph.from(repository.state.value.entries).total)
        } finally {
            // Leave continuous graph animation before restoring the normal test clock.
            compose.mainClock.autoAdvance = false
            runCatching {
                compose.onNodeWithContentDescription("Home tab").performClick()
                compose.mainClock.advanceTimeBy(1000)
            }
            compose.mainClock.autoAdvance = originalClock
            replace(repository, original)
            preferences.edit().apply {
                if (hadEnabled) putBoolean("enabled", wasEnabled) else remove("enabled")
            }.commit()
        }
    }

    private fun replace(repository: LedgerModel, state: LedgerState) {
        runBlocking { repository.update { state }.join() }
        assertEquals(state, repository.state.value)
        compose.waitForIdle()
    }

    private fun screenshot(name: String) {
        compose.waitForIdle()
        val directory = File(compose.activity.getExternalFilesDir(null), "screenshots").apply { mkdirs() }
        val bitmap = compose.onRoot().captureToImage().asAndroidBitmap()
        File(directory, "$name.png").outputStream().use {
            assertTrue("PNG evidence saved", bitmap.compress(Bitmap.CompressFormat.PNG, 100, it))
        }
    }

    private fun referenceFixture(): LedgerState {
        val accounts = listOf("••4417", "••0932", "••7781")
        data class Row(val owner: String, val card: Int, val category: String, val amount: Long)
        val rows = listOf(
            Row("You", 0, "Food", 1200), Row("You", 0, "Other", 300),
            Row("You", 1, "Fashion", 2000), Row("You", 1, "Other", 300),
            Row("Muse", 0, "Food", 1800), Row("Muse", 0, "Home", 1000),
            Row("Muse", 0, "Other", 300), Row("Muse", 1, "Home", 1300),
            Row("Muse", 1, "Other", 200), Row("AI Agent", 2, "Home", 1200),
            Row("AI Agent", 2, "Fashion", 600), Row("AI Agent", 2, "Other", 300),
        )
        return LedgerState(
            entries = rows.mapIndexed { index, row ->
                Entry(
                    id = "public-reference-$index", amount = row.amount * 100,
                    payee = listOf("Test Cafe", "Test Market", "Test Studio", "Test Store")[index % 4],
                    day = LocalDate.now().toString(), category = row.category,
                    owner = row.owner, account = accounts[row.card], confirmed = true,
                )
            },
            accounts = accounts,
            cards = listOf(
                CardProfile(accounts[0], "4417", creditLimit = 3000000, monthlyCap = 500000, users = setOf("You", "Muse")),
                CardProfile(accounts[1], "0932", creditLimit = 2000000, monthlyCap = 350000, users = setOf("You", "Muse")),
                CardProfile(accounts[2], "7781", type = "Virtual", creditLimit = 5000000, monthlyCap = 400000, users = setOf("AI Agent")),
            ),
            budgets = mapOf("Food" to 350000L, "Home" to 300000L, "Fashion" to 200000L, "Other" to 150000L),
            agents = listOf(
                AgentPolicy("Muse", accounts = setOf(accounts[0], accounts[1])),
                AgentPolicy("AI Agent", monthlyLimit = 300000, accounts = setOf(accounts[2]), askBeforeSave = false),
            ),
        )
    }
}
