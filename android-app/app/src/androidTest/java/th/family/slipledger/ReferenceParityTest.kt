package th.family.slipledger

import android.content.ContentValues
import android.graphics.Bitmap
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.Settings
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.io.File
import java.time.LocalDate
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Public evidence uses only synthetic transactions, never gallery photos or imported slips. */
@RunWith(AndroidJUnit4::class)
class ReferenceParityTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test
    fun referenceNavigationThemeAndLiveLedgerProducePublicEvidence() {
        assumeTrue(
            "Public evidence capture runs only on an emulator",
            Build.MODEL.startsWith("sdk_") || Build.FINGERPRINT.startsWith("generic"),
        )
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
            assertEquals(
                "Reference wheel keeps its 390:344 scene ratio",
                390f / 344f,
                bounds.width / bounds.height,
                .025f,
            )
            screenshot("home")

            compose.onNodeWithContentDescription("View alerts").performClick()
            compose.onNodeWithText("Card limits").assertIsDisplayed()
            compose.onNodeWithText("1 over cap").assertIsDisplayed()
            screenshot("card-limits")
            compose.onNodeWithContentDescription("TESS reference scene").performTouchInput {
                swipe(
                    androidx.compose.ui.geometry.Offset(width * .8f, height * .7f),
                    androidx.compose.ui.geometry.Offset(width * .2f, height * .7f),
                    600,
                )
            }
            compose.waitForIdle()
            compose.onNodeWithText("Budgets", substring = false).assertIsDisplayed()
            compose.onNodeWithText("2 over", substring = false).assertIsDisplayed()
            screenshot("budgets")

            // The source Home plus opens Settings rather than a manual-entry form.
            compose.onNodeWithContentDescription("Edit cards, limits and rules").performClick()
            compose.onNodeWithText("Cards & AI rules").assertIsDisplayed()
            compose.onNodeWithContentDescription("Open your cards").assertIsDisplayed()
            screenshot("settings")

            compose.onNodeWithContentDescription("Background colour").performClick()
            compose.onNodeWithContentDescription("Periwinkle").performClick()
            compose.waitUntil(10000) {
                repository.state.value.theme == 8 && !repository.isSaving.value
            }
            compose.onNodeWithText("BACKGROUND").assertIsDisplayed()
            compose.onNodeWithContentDescription("Periwinkle").assertIsSelected()
            compose.activityRule.scenario.recreate()
            compose.waitForIdle()
            assertEquals("Theme survives activity recreation", 8, repository.state.value.theme)
            compose.onNodeWithContentDescription("Background colour").performClick()
            compose.onNodeWithContentDescription("Periwinkle").assertIsSelected()
            compose.onNodeWithContentDescription("Mist").performClick()
            compose.waitUntil(10000) {
                repository.state.value.theme == 0 && !repository.isSaving.value
            }
            // Selecting a theme leaves the panel open. Navigation closes it.
            compose.onNodeWithText("BACKGROUND").assertIsDisplayed()
            compose.runOnIdle { compose.activity.onBackPressedDispatcher.onBackPressed() }
            compose.waitForIdle()

            compose.onNodeWithContentDescription("Flow tab").performClick()
            compose
                .onNodeWithContentDescription(
                    "Spending flow: people, cards, categories and shops. Total THB 10,500.00"
                )
                .assertIsDisplayed()
            compose.onNodeWithText("All spending").assertIsDisplayed()
            screenshot("flow")

            // Freeze Compose's animation clock before entering a continuously spinning graph.
            compose.mainClock.autoAdvance = false
            compose.onNodeWithText("Graph", substring = false).performClick()
            compose.mainClock.advanceTimeBy(100)
            val spinning =
                compose.onAllNodesWithText("Spinning", substring = false).fetchSemanticsNodes()
            if (spinning.isNotEmpty()) {
                compose.onNodeWithText("Spinning", substring = false).performClick()
            } else {
                // CI may disable Android animations; the app then starts with spin paused.
                compose.onNodeWithText("Spin", substring = false).assertIsDisplayed()
            }
            compose.mainClock.advanceTimeBy(6000)
            compose
                .onNodeWithContentDescription("3D spending graph. Drag to rotate. Spin paused.")
                .assertIsDisplayed()
            compose.onNodeWithText("Reset", substring = false).performClick()
            compose.mainClock.advanceTimeBy(6000)
            compose.onNodeWithText("All spending").assertIsDisplayed()
            screenshot("graph")
            val reducedMotion =
                Settings.Global.getFloat(
                    app.contentResolver,
                    Settings.Global.ANIMATOR_DURATION_SCALE,
                    1f,
                ) == 0f
            if (reducedMotion) {
                compose.onNodeWithText("Spin", substring = false).assertIsDisplayed()
            } else {
                compose.onNodeWithText("Spin", substring = false).performClick()
                compose.mainClock.advanceTimeBy(100)
                compose.onNodeWithText("Spinning", substring = false).assertIsDisplayed()
                compose.onNodeWithText("Spinning", substring = false).performClick()
                compose.mainClock.advanceTimeBy(100)
            }
            compose.onNode(hasSetTextAction()).performTextInput("Food total")
            compose.mainClock.advanceTimeBy(100)
            compose.onNodeWithText("Ask", substring = false).performClick()
            compose.mainClock.advanceTimeBy(500)
            compose.onNodeWithText("Muse answer").assertIsDisplayed()
            compose.onNodeWithText("THB 3,000.00", substring = true).assertExists()
            compose.onNodeWithText("Clear question").performClick()
            compose.mainClock.advanceTimeBy(100)
            compose.onNodeWithContentDescription("Home tab").performClick()
            compose.mainClock.advanceTimeBy(1000)
            compose
                .onNodeWithContentDescription("Spending wheel. Total THB 10,500.00")
                .assertIsDisplayed()
            assertEquals(
                "All screens retain the same ledger",
                1050000L,
                MoneyGraph.from(repository.state.value.entries).total,
            )
            for ((themeIndex, themeName) in
                listOf(0 to "mist", 8 to "peri", 1 to "graphite", 13 to "midnight")) {
                runBlocking { repository.update { it.copy(theme = themeIndex) }.join() }
                compose.mainClock.advanceTimeBy(1000)
                compose.onNodeWithContentDescription("Home tab").performClick()
                compose.mainClock.advanceTimeBy(1000)
                repeat(2) {
                    compose
                        .onNodeWithContentDescription("Spending wheel. Total THB 10,500.00")
                        .performTouchInput { click(center) }
                    compose.mainClock.advanceTimeBy(1000)
                }
                screenshot("home-$themeName")
                compose.onNodeWithContentDescription("Flow tab").performClick()
                compose.mainClock.advanceTimeBy(1000)
                screenshot("flow-$themeName")
                compose.onNodeWithText("Graph", substring = false).performClick()
                compose.mainClock.advanceTimeBy(100)
                if (
                    compose
                        .onAllNodesWithText("Spinning", substring = false)
                        .fetchSemanticsNodes()
                        .isNotEmpty()
                )
                    compose.onNodeWithText("Spinning", substring = false).performClick()
                compose.mainClock.advanceTimeBy(6000)
                screenshot("graph-$themeName")
                compose.onNodeWithContentDescription("Settings tab").performClick()
                compose.mainClock.advanceTimeBy(1000)
                screenshot("settings-$themeName")
            }
            compose.onNodeWithContentDescription("Open your cards").performClick()
            compose.mainClock.advanceTimeBy(1000)
            screenshot("settings-open")
            compose.onNodeWithContentDescription("Add a card").performClick()
            compose.mainClock.advanceTimeBy(1000)
            screenshot("add-card")
            compose.onNodeWithContentDescription("Close", useUnmergedTree = true).performClick()
            compose.mainClock.advanceTimeBy(1000)
        } finally {
            // Leave continuous graph animation before restoring the normal test clock.
            compose.mainClock.autoAdvance = false
            runCatching {
                compose.onNodeWithContentDescription("Home tab").performClick()
                compose.mainClock.advanceTimeBy(1000)
            }
            compose.mainClock.autoAdvance = originalClock
            replace(repository, original)
            preferences
                .edit()
                .apply {
                    if (hadEnabled) putBoolean("enabled", wasEnabled) else remove("enabled")
                }
                .commit()
        }
    }

    private fun replace(repository: LedgerModel, state: LedgerState) {
        runBlocking { repository.update { state }.join() }
        assertEquals(state, repository.state.value)
        compose.waitForIdle()
    }

    private fun screenshot(name: String) {
        compose.waitForIdle()
        val directory =
            File(compose.activity.getExternalFilesDir(null), "screenshots").apply { mkdirs() }
        val bitmap =
            (if (name == "add-card") compose.onRoot()
                else compose.onNodeWithContentDescription("TESS reference scene"))
                .captureToImage()
                .asAndroidBitmap()
        File(directory, "$name.png").outputStream().use {
            assertTrue("PNG evidence saved", bitmap.compress(Bitmap.CompressFormat.PNG, 100, it))
        }
        // The Android test runner may uninstall the target package. Downloads evidence survives it.
        val resolver = compose.activity.contentResolver
        val collection = MediaStore.Downloads.EXTERNAL_CONTENT_URI
        val relative = Environment.DIRECTORY_DOWNLOADS + "/TESS-public-evidence/"
        resolver.delete(
            collection,
            "${MediaStore.MediaColumns.DISPLAY_NAME} = ? AND ${MediaStore.MediaColumns.RELATIVE_PATH} = ?",
            arrayOf("$name.png", relative),
        )
        val values =
            ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, "$name.png")
                put(MediaStore.MediaColumns.MIME_TYPE, "image/png")
                put(MediaStore.MediaColumns.RELATIVE_PATH, relative)
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
        val uri = checkNotNull(resolver.insert(collection, values))
        try {
            checkNotNull(resolver.openOutputStream(uri)).use {
                assertTrue(
                    "Public PNG evidence saved",
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, it),
                )
            }
            resolver.update(
                uri,
                ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) },
                null,
                null,
            )
        } catch (error: Throwable) {
            resolver.delete(uri, null, null)
            throw error
        }
    }

    private fun referenceFixture(): LedgerState {
        val accounts = listOf("••4417", "••0932", "••7781")
        data class Row(
            val owner: String,
            val card: Int,
            val category: String,
            val amount: Long,
            val shop: String,
        )
        val rows =
            listOf(
                Row("You", 0, "Food", 1200, "Taco Bell"),
                Row("You", 0, "Food", 300, "GrabFood"),
                Row("You", 1, "Fashion", 1900, "Uniqlo"),
                Row("You", 1, "Fashion", 100, "H&M"),
                Row("You", 1, "Home", 300, "Amazon"),
                Row("Muse", 0, "Food", 600, "GrabFood"),
                Row("Muse", 0, "Food", 500, "7-Eleven"),
                Row("Muse", 0, "Food", 400, "Starbucks"),
                Row("Muse", 0, "Home", 1000, "Amazon"),
                Row("Muse", 0, "Other", 430, "Netflix"),
                Row("Muse", 0, "Other", 170, "Agoda"),
                Row("Muse", 1, "Home", 400, "Amazon"),
                Row("Muse", 1, "Home", 600, "IKEA"),
                Row("Muse", 1, "Other", 350, "Agoda"),
                Row("Muse", 1, "Other", 150, "Spotify"),
                Row("AI Agent", 2, "Home", 300, "IKEA"),
                Row("AI Agent", 2, "Home", 500, "Shopee"),
                Row("AI Agent", 2, "Home", 400, "HomePro"),
                Row("AI Agent", 2, "Fashion", 300, "H&M"),
                Row("AI Agent", 2, "Fashion", 300, "Zara"),
                Row("AI Agent", 2, "Other", 300, "Spotify"),
            )
        return LedgerState(
            entries =
                rows.mapIndexed { index, row ->
                    Entry(
                        id = "public-reference-$index",
                        amount = row.amount * 100,
                        payee =
                            listOf("Test Cafe", "Test Market", "Test Studio", "Test Store")[
                                index % 4],
                        day = LocalDate.now().toString(),
                        category = row.category,
                        owner = row.owner,
                        account = accounts[row.card],
                        confirmed = true,
                    )
                },
            accounts = accounts,
            cards =
                listOf(
                    CardProfile(
                        accounts[0],
                        "4417",
                        creditLimit = 3000000,
                        monthlyCap = 500000,
                        users = setOf("You", "Muse"),
                    ),
                    CardProfile(
                        accounts[1],
                        "0932",
                        creditLimit = 2000000,
                        monthlyCap = 350000,
                        users = setOf("You", "Muse"),
                    ),
                    CardProfile(
                        accounts[2],
                        "7781",
                        type = "Virtual",
                        creditLimit = 5000000,
                        monthlyCap = 400000,
                        users = setOf("AI Agent"),
                    ),
                ),
            budgets =
                mapOf(
                    "Food" to 350000L,
                    "Home" to 300000L,
                    "Fashion" to 200000L,
                    "Other" to 150000L,
                ),
            agents =
                listOf(
                    AgentPolicy("Muse", accounts = setOf(accounts[0], accounts[1])),
                    AgentPolicy(
                        "AI Agent",
                        monthlyLimit = 300000,
                        accounts = setOf(accounts[2]),
                        askBeforeSave = false,
                    ),
                ),
        )
    }
}
