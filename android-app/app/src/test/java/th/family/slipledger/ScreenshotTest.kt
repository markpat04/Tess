package th.family.slipledger

import th.family.slipledger.designsystem.*
import android.app.Application
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureScreenRoboImage
import java.time.Clock
import java.time.ZoneOffset
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowLooper

/**
 * Screenshot guard (ADR 0002 visual invariant). Every screen in every theme is rendered on the
 * JVM with fixed seed data, a fixed clock and the 390x844 reference frame, then compared with the
 * goldens in src/test/screenshots. Record with `recordRoborazziDebug`, check with
 * `verifyRoborazziDebug`.
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], application = Application::class, qualifiers = "w390dp-h844dp-xhdpi")
class ScreenshotTest(private val themeIndex: Int, private val themeName: String) {
    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{1}")
        fun themes() =
            appThemes.mapIndexed { index, theme ->
                arrayOf<Any>(index, theme.name.lowercase().replace(' ', '-'))
            }
    }

    @get:Rule val compose = createComposeRule()
    private val originalClock = AppClock.clock

    @Before
    fun setUp() {
        AppClock.clock =
            Clock.fixed(SCREENSHOT_DAY.atTime(12, 0).toInstant(ZoneOffset.UTC), ZoneOffset.UTC)
        val model =
            LedgerModel(
                ApplicationProvider.getApplicationContext(),
                InMemoryLedgerStore(screenshotFixture().copy(theme = themeIndex)),
                FakeSlipReader(),
            )
        model.awaitReady()
        compose.mainClock.autoAdvance = false
        compose.setContent {
            FamilySlip(model, {}, {}, {}, {}, {}, "Gallery sync off", {}, { _, _ -> })
        }
        settle()
    }

    @After
    fun tearDown() {
        AppClock.clock = originalClock
    }

    private fun settle(ms: Long = 3000) {
        compose.mainClock.advanceTimeBy(ms)
        ShadowLooper.idleMainLooper()
        compose.mainClock.advanceTimeBy(ms)
    }

    @OptIn(ExperimentalRoborazziApi::class)
    private fun capture(screen: String) {
        settle()
        captureScreenRoboImage("src/test/screenshots/$screen-$themeName.png")
    }

    private fun tab(name: String) {
        compose.onNodeWithContentDescription("$name tab").performClick()
        settle()
    }

    @Test fun home() = capture("home")

    @Test
    fun flow() {
        tab("Flow")
        capture("flow")
    }

    @Test
    fun graph() {
        tab("Flow")
        compose.onNodeWithText("Graph", substring = false).performClick()
        settle(100)
        if (compose.onAllNodesWithText("Spinning", substring = false).fetchSemanticsNodes().isNotEmpty())
            compose.onNodeWithText("Spinning", substring = false).performClick()
        settle()
        compose.onNodeWithText("Reset", substring = false).performClick()
        capture("graph")
    }

    @Test
    fun settings() {
        tab("Settings")
        capture("settings")
    }

    @Test
    fun themePicker() {
        compose.onNodeWithContentDescription("Background colour").performClick()
        capture("theme-picker")
    }

    @Test
    fun ledgerDialog() {
        openLedger()
        capture("ledger")
    }

    @Test
    fun editor() {
        openLedger()
        compose.onNodeWithText("Taco Bell").performClick()
        capture("editor")
    }

    private fun openLedger() {
        tab("Settings")
        compose.mainClock.autoAdvance = true
        compose.onNodeWithText("Transactions").performScrollTo()
        compose.mainClock.autoAdvance = false
        compose.onNodeWithText("Transactions").performClick()
        settle()
    }
}
