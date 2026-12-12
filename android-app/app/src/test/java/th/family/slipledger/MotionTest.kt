package th.family.slipledger

import th.family.slipledger.designsystem.*
import android.app.Application
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureScreenRoboImage
import java.time.Clock
import java.time.ZoneOffset
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowLooper

/**
 * Motion kit (issue #15). Reduce-motion must remove every animation, and the mid-transition
 * frames are recorded with a paused clock so reviewers can see the motion frame by frame.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], application = Application::class, qualifiers = "w390dp-h844dp-xhdpi")
class MotionTest {
    @get:Rule val compose = createComposeRule()
    private val originalClock = AppClock.clock

    @After
    fun tearDown() {
        AppClock.clock = originalClock
    }

    private fun ImageBitmap.same(other: ImageBitmap): Boolean {
        if (width != other.width || height != other.height) return false
        val a = toPixelMap()
        val b = other.toPixelMap()
        for (x in 0 until width) for (y in 0 until height) if (a[x, y] != b[x, y]) return false
        return true
    }

    /** Changes a value, then snapshots 40 ms later and again once fully settled. */
    private fun midAndRest(reduce: Boolean, effect: @androidx.compose.runtime.Composable (Int) -> Modifier): Pair<ImageBitmap, ImageBitmap> {
        var value by mutableStateOf(1)
        compose.mainClock.autoAdvance = false
        compose.setContent {
            CompositionLocalProvider(LocalReduceMotion provides reduce) {
                Box(Modifier.size(160.dp, 60.dp)) {
                    Text("฿$value,000", effect(value), color = Color.Black, fontSize = 32.sp)
                }
            }
        }
        compose.mainClock.advanceTimeBy(2000)
        value = 2
        compose.mainClock.advanceTimeBy(40)
        val mid = compose.onRoot().captureToImage()
        compose.mainClock.advanceTimeBy(2000)
        return mid to compose.onRoot().captureToImage()
    }

    @Test
    fun reduceMotionDisablesRollingDigits() {
        val (mid, rest) = midAndRest(true) { Modifier.rollingValue(it) }
        assertTrue("reduce-motion frame must already be the resting frame", mid.same(rest))
    }

    @Test
    fun reduceMotionDisablesAmountHighlight() {
        val (mid, rest) = midAndRest(true) { Modifier.amountHighlight(it, Color.Black) }
        assertTrue(mid.same(rest))
    }

    @Test
    fun motionOnAnimatesRollingDigits() {
        val (mid, rest) = midAndRest(false) { Modifier.rollingValue(it) }
        assertFalse("with motion on the 40 ms frame must differ", mid.same(rest))
    }

    @Test
    fun reduceMotionDisablesPathReveal() {
        compose.mainClock.autoAdvance = false
        compose.setContent {
            CompositionLocalProvider(LocalReduceMotion provides true) {
                Box(Modifier.size(160.dp, 60.dp).pathReveal()) { Text("chart", fontSize = 32.sp) }
            }
        }
        compose.mainClock.advanceTimeBy(16)
        val first = compose.onRoot().captureToImage()
        compose.mainClock.advanceTimeBy(2000)
        assertTrue(first.same(compose.onRoot().captureToImage()))
    }

    @Test
    fun reduceMotionDisablesShimmer() {
        var active by mutableStateOf(false)
        compose.mainClock.autoAdvance = false
        compose.setContent {
            CompositionLocalProvider(LocalReduceMotion provides true) {
                Box(Modifier.size(160.dp, 60.dp).scanShimmer(active)) { Text("scan", fontSize = 32.sp) }
            }
        }
        compose.mainClock.advanceTimeBy(100)
        val idle = compose.onRoot().captureToImage()
        active = true
        compose.mainClock.advanceTimeBy(300)
        assertTrue(idle.same(compose.onRoot().captureToImage()))
    }

    // --- Recorded mid-transition frames (PR evidence, goldens under screenshots/motion) ---

    private fun app(): LedgerModel {
        AppClock.clock =
            Clock.fixed(SCREENSHOT_DAY.atTime(12, 0).toInstant(ZoneOffset.UTC), ZoneOffset.UTC)
        val model =
            LedgerModel(
                ApplicationProvider.getApplicationContext(),
                InMemoryLedgerStore(screenshotFixture()),
                FakeSlipReader(),
            )
        model.awaitReady()
        compose.mainClock.autoAdvance = false
        compose.setContent {
            CompositionLocalProvider(LocalReduceMotion provides false) {
                FamilySlip(model, {}, {}, {}, {}, {}, "Gallery sync off", {}, { _, _ -> })
            }
        }
        settle()
        return model
    }

    private fun settle() {
        compose.mainClock.advanceTimeBy(3000)
        ShadowLooper.idleMainLooper()
        compose.mainClock.advanceTimeBy(3000)
    }

    @OptIn(ExperimentalRoborazziApi::class)
    private fun frame(name: String) = captureScreenRoboImage("src/test/screenshots/motion/$name.png")

    @Test
    fun recordRollingTotalFrames() {
        val model = app()
        frame("total-roll-rest")
        val count = model.state.value.entries.size
        model.update { s -> s.copy(entries = s.entries + s.entries.first().copy(id = "motion", amount = 250_000)) }
        val deadline = System.currentTimeMillis() + 10_000
        while (model.state.value.entries.size == count) {
            check(System.currentTimeMillis() < deadline)
            Thread.sleep(5)
            ShadowLooper.idleMainLooper()
        }
        compose.mainClock.advanceTimeByFrame()
        listOf(0, 60, 120, 200).fold(0) { done, at ->
            if (at > done) compose.mainClock.advanceTimeBy((at - done).toLong())
            frame("total-roll-${at}ms")
            at
        }
    }

    @Test
    fun recordFlowRevealFrames() {
        app()
        compose.onNodeWithContentDescription("Flow tab").performClick()
        listOf(0, 120, 260, 400).fold(0) { done, at ->
            if (at > done) compose.mainClock.advanceTimeBy((at - done).toLong())
            frame("flow-reveal-${at}ms")
            at
        }
        settle()
        frame("flow-reveal-rest")
    }
}
