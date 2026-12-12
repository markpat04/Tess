package th.family.slipledger

import th.family.slipledger.designsystem.*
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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Motion kit (issue #15) on a paused clock: with motion on the 40 ms frame differs from rest; with
 * reduce-motion every effect is already at rest.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], application = android.app.Application::class, qualifiers = "w390dp-h844dp-xhdpi")
class MotionTest {
    @get:Rule val compose = createComposeRule()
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
        compose.runOnUiThread { value = 2 }
        androidx.compose.runtime.snapshots.Snapshot.sendApplyNotifications()
        compose.mainClock.advanceTimeByFrame()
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
        compose.runOnUiThread { active = true }
        androidx.compose.runtime.snapshots.Snapshot.sendApplyNotifications()
        compose.mainClock.advanceTimeBy(300)
        assertTrue(idle.same(compose.onRoot().captureToImage()))
    }
}
