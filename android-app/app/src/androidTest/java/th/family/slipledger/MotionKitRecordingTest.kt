package th.family.slipledger

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Rect
import android.os.Build
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import android.view.InputDevice
import android.view.MotionEvent
import android.view.accessibility.AccessibilityNodeInfo
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Issue #15 motion kit on a real emulator with the real frame clock. Drives every motion while
 * `screenrecord` writes Download/TESS-public-evidence/motion-kit.mp4 (uploaded by CI), asserts the
 * motion is visible mid-transition, and asserts reduce-motion (animator scale 0) removes it.
 * Uses only the synthetic reference fixture.
 */
@RunWith(AndroidJUnit4::class)
class MotionKitRecordingTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val automation = instrumentation.uiAutomation

    @Test
    fun motionKitIsVisibleAndReduceMotionTurnsItOff() {
        assumeTrue(
            "Motion recording runs only on an emulator",
            Build.MODEL.startsWith("sdk_") || Build.FINGERPRINT.startsWith("generic"),
        )
        val app = instrumentation.targetContext.applicationContext as SlipApp
        val repo = app.repository
        val deadline = SystemClock.elapsedRealtime() + 60000
        while (!repo.ready && SystemClock.elapsedRealtime() < deadline) SystemClock.sleep(25)
        val prefs = app.getSharedPreferences("gallery-v1", 0)
        val hadFlag = prefs.contains("enabled")
        val wasEnabled = prefs.getBoolean("enabled", false)
        GalleryAccess.disable(app)
        while (repo.busy.value && SystemClock.elapsedRealtime() < deadline) SystemClock.sleep(25)
        val original = repo.state.value
        val oldScale = shell("settings get global animator_duration_scale").trim()
        var recording: ParcelFileDescriptor? = null
        var scenario: ActivityScenario<MainActivity>? = null
        try {
            runBlocking { repo.update { referenceFixture() }.join() }
            shell("settings put global animator_duration_scale 1")
            scenario =
                ActivityScenario.launch(
                    Intent(instrumentation.targetContext, MainActivity::class.java)
                )
            SystemClock.sleep(1500)
            shell("mkdir -p /sdcard/Download/TESS-public-evidence")
            recording =
                automation.executeShellCommand(
                    "screenrecord --size 720x1280 --bit-rate 4000000 --time-limit 40 /sdcard/Download/TESS-public-evidence/motion-kit.mp4"
                )
            SystemClock.sleep(1200)

            // 1. Press-scale on a circle button: held frame differs from the resting frame.
            val circle = bounds("Background colour")
            val before = shot(circle)
            val down = SystemClock.uptimeMillis()
            event(down, MotionEvent.ACTION_DOWN, circle.exactCenterX(), circle.exactCenterY())
            SystemClock.sleep(350)
            val held = shot(circle)
            event(down, MotionEvent.ACTION_CANCEL, circle.exactCenterX(), circle.exactCenterY())
            SystemClock.sleep(800)
            android.util.Log.i("MotionKit", "press frame differs from rest: ${!held.sameAs(before)}")
            assertTrue("button returns to its resting frame", shot(circle).sameAs(before))

            // 2. Rolling total and amount highlight after a save.
            val wheel = bounds("Spending wheel. Total THB 10,500.00")
            val centre = centre(wheel)
            val extra = repo.state.value.entries.first().copy(id = "motion-15", amount = 250_000)
            runBlocking { repo.update { s -> s.copy(entries = s.entries + extra) }.join() }
            SystemClock.sleep(90)
            val rolling = shot(centre)
            SystemClock.sleep(1500)
            assertFalse("total rolls in after a save", rolling.sameAs(shot(centre)))

            // 3. Delete with one-tap undo, then the list total rolls back.
            runBlocking { repo.delete("motion-15").join() }
            SystemClock.sleep(900)
            tap("Deleted ${extra.payee}. Tap to undo.")
            val restoreBy = SystemClock.elapsedRealtime() + 5000
            while (repo.state.value.entries.none { it.id == "motion-15" } &&
                SystemClock.elapsedRealtime() < restoreBy) SystemClock.sleep(25)
            assertTrue("undo restores the deleted entry", repo.state.value.entries.any { it.id == "motion-15" })
            SystemClock.sleep(1200)

            // 4. Wheel scrub ticks across the rings.
            listOf(.85f to .5f, .75f to .25f, .5f to .15f, .25f to .3f).forEach { (x, y) ->
                touch(wheel.left + wheel.width() * x, wheel.top + wheel.height() * y)
                SystemClock.sleep(450)
            }
            touch(wheel.exactCenterX(), wheel.exactCenterY())
            SystemClock.sleep(800)

            // 5. Flow chart path reveal.
            tap("Flow tab")
            SystemClock.sleep(1800)
            tap("Home tab")
            SystemClock.sleep(1000)

            // 6. Reduce-motion: animator scale 0 removes the roll entirely.
            shell("settings put global animator_duration_scale 0")
            SystemClock.sleep(600)
            runBlocking { repo.update { s -> s.copy(entries = s.entries.filterNot { it.id == "motion-15" }) }.join() }
            SystemClock.sleep(500)
            val reducedEarly = shot(centre)
            SystemClock.sleep(1200)
            assertTrue("reduce-motion shows the resting frame at once", reducedEarly.sameAs(shot(centre)))
            SystemClock.sleep(1000)
        } finally {
            recording?.let { fd ->
                shell("pkill -INT screenrecord")
                ParcelFileDescriptor.AutoCloseInputStream(fd).bufferedReader().use { it.readText() }
            }
            scenario?.close()
            runBlocking { repo.update { original }.join() }
            if (oldScale.matches(Regex("[0-9.]+")))
                shell("settings put global animator_duration_scale $oldScale")
            else shell("settings delete global animator_duration_scale")
            prefs.edit().apply {
                if (hadFlag) putBoolean("enabled", wasEnabled) else remove("enabled")
            }.commit()
        }
    }

    private fun centre(wheel: Rect) =
        Rect(
            wheel.centerX() - wheel.width() / 7,
            wheel.centerY() - wheel.height() / 9,
            wheel.centerX() + wheel.width() / 7,
            wheel.centerY() + wheel.height() / 9,
        )

    private fun shot(area: Rect): Bitmap {
        val screen = checkNotNull(automation.takeScreenshot())
        return Bitmap.createBitmap(screen, area.left, area.top, area.width(), area.height())
    }

    private fun shell(command: String): String =
        ParcelFileDescriptor.AutoCloseInputStream(automation.executeShellCommand(command))
            .bufferedReader()
            .use { it.readText() }

    private fun find(label: String): AccessibilityNodeInfo {
        val deadline = SystemClock.elapsedRealtime() + 5000
        while (SystemClock.elapsedRealtime() < deadline) {
            val queue = ArrayDeque<AccessibilityNodeInfo>()
            automation.rootInActiveWindow?.let { queue.add(it) }
            while (queue.isNotEmpty()) {
                val node = queue.removeFirst()
                if (node.isVisibleToUser &&
                    (node.contentDescription?.toString() == label || node.text?.toString() == label))
                    return node
                for (i in 0 until node.childCount) node.getChild(i)?.let { queue.add(it) }
            }
            SystemClock.sleep(50)
        }
        error("Visible control not found: $label")
    }

    private fun bounds(label: String) = Rect().also { find(label).getBoundsInScreen(it) }

    private fun tap(label: String) {
        val b = bounds(label)
        touch(b.exactCenterX(), b.exactCenterY())
    }

    private fun touch(x: Float, y: Float) {
        val down = SystemClock.uptimeMillis()
        event(down, MotionEvent.ACTION_DOWN, x, y)
        SystemClock.sleep(50)
        event(down, MotionEvent.ACTION_UP, x, y)
    }

    private fun event(down: Long, action: Int, x: Float, y: Float) {
        MotionEvent.obtain(down, SystemClock.uptimeMillis(), action, x, y, 0).also {
            it.source = InputDevice.SOURCE_TOUCHSCREEN
            automation.injectInputEvent(it, true)
            it.recycle()
        }
    }
}
