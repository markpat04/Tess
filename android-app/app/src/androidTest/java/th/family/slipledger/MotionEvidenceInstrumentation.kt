package th.family.slipledger

import android.app.Activity
import android.app.Instrumentation
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Rect
import android.os.Build
import android.os.Bundle
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.accessibility.AccessibilityNodeInfo
import java.io.File
import kotlinx.coroutines.runBlocking

/**
 * Explicit development harness, excluded from the release APK and ordinary JUnit discovery. Uses
 * Android's real frame clock, not Compose's auto-advancing test clock.
 */
class MotionEvidenceInstrumentation : Instrumentation() {
    private var options = Bundle()

    override fun onCreate(arguments: Bundle?) {
        super.onCreate(arguments)
        options = arguments ?: Bundle()
        start()
    }

    override fun onStart() {
        var original: LedgerState? = null
        var activity: Activity? = null
        var repository: LedgerModel? = null
        var recording: ParcelFileDescriptor? = null
        var oldScale: String? = null
        var oldFontScale: String? = null
        var oldMessage: String? = null
        var galleryEnabled = false
        var galleryHadFlag = false
        var galleryChanged = false
        val result = Bundle()
        var resultCode = Activity.RESULT_CANCELED
        try {
            check(Build.MODEL.startsWith("sdk_") || Build.FINGERPRINT.startsWith("generic")) {
                "Motion evidence is restricted to an emulator, never a personal device."
            }
            waitForIdleSync()
            val app = targetContext.applicationContext as SlipApp
            val repo = app.repository
            repository = repo
            val deadline = SystemClock.elapsedRealtime() + 20000
            while (!repo.ready && SystemClock.elapsedRealtime() < deadline) SystemClock.sleep(25)
            check(repo.ready)
            val prefs = app.getSharedPreferences("gallery-v1", 0)
            galleryHadFlag = prefs.contains("enabled")
            galleryEnabled = prefs.getBoolean("enabled", false)
            galleryChanged = true
            GalleryAccess.disable(app)
            while (repo.busy.value && SystemClock.elapsedRealtime() < deadline) SystemClock.sleep(
                25
            )
            check(!repo.busy.value)
            original = repo.state.value
            oldMessage = repo.message.value
            repo.message.value = ""
            val fixture = referenceFixture()
            runBlocking { repo.update { fixture }.join() }
            check(repo.state.value == fixture && !repo.isSaving.value) {
                "Synthetic ledger was not committed; capture cancelled."
            }
            oldScale = shell("settings get global animator_duration_scale").trim()
            shell("settings put global animator_duration_scale 1")
            oldFontScale = shell("settings get system font_scale").trim()
            shell(
                "settings put system font_scale ${if(options.getString("largeFont")=="true")"2.0"else "1.0"}"
            )
            SystemClock.sleep(300)
            activity =
                startActivitySync(
                    Intent(targetContext, MainActivity::class.java)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                )
            SystemClock.sleep(1000)
            check(repo.state.value.entries == fixture.entries && !repo.busy.value) {
                "Capture requires only the synthetic fixture."
            }
            if (options.getString("largeFont") == "true") {
                snapshot("large-home")
                tap("View alerts")
                SystemClock.sleep(800)
                snapshot("large-card-limits")
                val largeWheel =
                    Rect().also {
                        find("Spending wheel. Total THB 10,500.00").getBoundsInScreen(it)
                    }
                touch(
                    largeWheel.left + largeWheel.width() * .85f,
                    largeWheel.top + largeWheel.height() * .5f,
                )
                SystemClock.sleep(800)
                find("Fashion")
                snapshot("large-home-focus")

                tap("Settings tab")
                SystemClock.sleep(800)
                snapshot("large-settings")
                tap("Flow tab")
                SystemClock.sleep(800)
                snapshot("large-flow")
                result.putString(
                    "stream",
                    "Large-font native captures saved under app external manual-evidence.\n",
                )
                resultCode = Activity.RESULT_OK
                return
            }
            shell("mkdir -p /sdcard/Download/TESS-public-evidence")
            recording =
                uiAutomation.executeShellCommand(
                    "screenrecord --size 720x1280 --bit-rate 2500000 --time-limit 18 /sdcard/Download/TESS-public-evidence/native-motion.mp4"
                )
            SystemClock.sleep(500)
            tap("View alerts")
            SystemClock.sleep(700)
            tap("Edit cards, limits and rules")
            SystemClock.sleep(500)
            tap("Open your cards")
            SystemClock.sleep(900)
            tap("Background colour")
            SystemClock.sleep(500)
            tap("Periwinkle")
            SystemClock.sleep(400)
            sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
            SystemClock.sleep(400)
            tap("Add a card")
            SystemClock.sleep(900)
            tap("Close")
            SystemClock.sleep(600)
            tap("Home tab")
            SystemClock.sleep(600)
            val wheel = find("Spending wheel. Total THB 10,500.00")
            val bounds = Rect().also { wheel.getBoundsInScreen(it) }
            touch(bounds.left + bounds.width() * .85f, bounds.top + bounds.height() * .5f)
            SystemClock.sleep(700)
            touch(bounds.left + bounds.width() * .5f, bounds.top + bounds.height() * .5f)
            SystemClock.sleep(500)
            tap("Flow tab")
            SystemClock.sleep(600)
            tap("Graph")
            SystemClock.sleep(1600)
            tap("Spinning")
            SystemClock.sleep(500)
            tap("Home tab")
            result.putString(
                "stream",
                "Synthetic native interaction recording: Download/TESS-public-evidence/native-motion.mp4\n",
            )
            resultCode = Activity.RESULT_OK
        } catch (error: Throwable) {
            result.putString("stream", "Motion evidence failed: ${error.message}\n")
        } finally {
            var recorderFinished = recording == null
            var cleanupError: Throwable? = null
            fun cleanup(action: () -> Unit) {
                try {
                    action()
                } catch (error: Throwable) {
                    cleanupError = cleanupError ?: error
                }
            }
            cleanup {
                recording?.let { fd ->
                    // EOF proves the foreground recorder exited, even if its startup was delayed.
                    ParcelFileDescriptor.AutoCloseInputStream(fd).bufferedReader().use {
                        it.readText()
                    }
                }
                recorderFinished = true
            }
            cleanup { activity?.let { runOnMainSync { it.finish() } } }
            cleanup {
                check(recorderFinished) {
                    "Recorder exit not confirmed; original ledger was not exposed."
                }
                repository?.let { repo ->
                    original?.let { saved ->
                        runBlocking { repo.update { saved }.join() }
                        check(repo.state.value == saved) {
                            "Original ledger could not be restored."
                        }
                    }
                }
            }
            cleanup {
                if (galleryChanged)
                    targetContext
                        .getSharedPreferences("gallery-v1", 0)
                        .edit()
                        .apply {
                            if (galleryHadFlag) putBoolean("enabled", galleryEnabled)
                            else remove("enabled")
                        }
                        .commit()
            }
            cleanup { if (oldMessage != null) repository?.message?.value = oldMessage!! }
            cleanup {
                oldFontScale?.let { scale ->
                    if (scale.matches(Regex("[0-9.]+")))
                        shell("settings put system font_scale $scale")
                    else shell("settings delete system font_scale")
                }
            }
            cleanup {
                oldScale?.let { scale ->
                    if (scale.matches(Regex("[0-9.]+")))
                        shell("settings put global animator_duration_scale $scale")
                    else shell("settings delete global animator_duration_scale")
                }
            }
            if (cleanupError != null) {
                resultCode = Activity.RESULT_CANCELED
                result.putString(
                    "stream",
                    "Motion evidence cleanup failed: ${cleanupError?.message}\n",
                )
            }
            finish(resultCode, result)
        }
    }

    private fun snapshot(name: String) {
        val bitmap = checkNotNull(uiAutomation.takeScreenshot())
        val directory =
            File(targetContext.getExternalFilesDir(null), "manual-evidence").apply { mkdirs() }
        File(directory, "$name.png").outputStream().use {
            check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it))
        }
    }

    private fun shell(command: String): String =
        ParcelFileDescriptor.AutoCloseInputStream(uiAutomation.executeShellCommand(command))
            .bufferedReader()
            .use { it.readText() }

    private fun find(label: String): AccessibilityNodeInfo {
        val deadline = SystemClock.elapsedRealtime() + 5000
        while (SystemClock.elapsedRealtime() < deadline) {
            val queue = ArrayDeque<AccessibilityNodeInfo>()
            uiAutomation.rootInActiveWindow?.let { queue.add(it) }
            while (queue.isNotEmpty()) {
                val node = queue.removeFirst()
                if (
                    node.isVisibleToUser &&
                        (node.contentDescription?.toString() == label ||
                            node.text?.toString() == label)
                )
                    return node
                for (i in 0 until node.childCount) node.getChild(i)?.let { queue.add(it) }
            }
            SystemClock.sleep(50)
        }
        error("Visible control not found: $label")
    }

    private fun tap(label: String) {
        val bounds = Rect()
        find(label).getBoundsInScreen(bounds)
        touch(bounds.exactCenterX(), bounds.exactCenterY())
    }

    private fun touch(x: Float, y: Float) {
        val down = SystemClock.uptimeMillis()
        MotionEvent.obtain(down, down, MotionEvent.ACTION_DOWN, x, y, 0).also {
            it.source = InputDevice.SOURCE_TOUCHSCREEN
            uiAutomation.injectInputEvent(it, true)
            it.recycle()
        }
        SystemClock.sleep(50)
        MotionEvent.obtain(down, SystemClock.uptimeMillis(), MotionEvent.ACTION_UP, x, y, 0).also {
            it.source = InputDevice.SOURCE_TOUCHSCREEN
            uiAutomation.injectInputEvent(it, true)
            it.recycle()
        }
    }
}
