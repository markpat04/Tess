package th.family.slipledger

import android.content.ContentValues
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.os.Environment
import android.os.StrictMode
import android.provider.MediaStore
import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import th.family.slipledger.core.ocr.OnnxSlipReader
import th.family.slipledger.core.ocr.OpenThaiOcr

@RunWith(AndroidJUnit4::class)
class SlipReaderTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext

    @Test
    fun ocrNeverRunsOnTheMainThread() {
        val bitmap = slip()
        var text = ""
        instrumentation.runOnMainSync {
            val previous = StrictMode.getThreadPolicy()
            // Any disk or network access by the engine on the main thread kills the process.
            StrictMode.setThreadPolicy(
                StrictMode.ThreadPolicy.Builder().detectAll().penaltyLog().penaltyDeath().build()
            )
            try {
                val reader = OnnxSlipReader(context)
                reader.preload()
                text = runBlocking { reader.read(bitmap) }.joinToString("\n") { it.text }
                reader.release()
            } finally {
                StrictMode.setThreadPolicy(previous)
            }
        }
        assertTrue("Recognized text: $text", text.contains("120.50"))
    }

    /** Publishes first-scan latency (lazy vs preloaded) and XNNPACK vs default CPU numbers. */
    @Test
    fun measuresFirstScanLatency() {
        val bitmap = slip()
        val result = JSONObject().put("device", android.os.Build.MODEL).put("abi", android.os.Build.SUPPORTED_ABIS[0])
        for (xnnpack in listOf(false, true)) {
            val start = System.nanoTime()
            val engine = OpenThaiOcr(context, xnnpack)
            val loaded = System.nanoTime()
            val text = engine.read(bitmap).joinToString { it.text }
            val firstRead = System.nanoTime()
            val steady = (1..5).map {
                val t = System.nanoTime()
                engine.read(bitmap)
                System.nanoTime() - t
            }.average()
            engine.close()
            assertTrue("Recognized text: $text", text.contains("120.50"))
            val ms = { ns: Number -> ns.toDouble() / 1e6 }
            result.put(
                if (xnnpack) "xnnpack" else "cpu",
                JSONObject()
                    .put("modelLoadMs", ms(loaded - start))
                    // Before #11: models loaded inside the first scan.
                    .put("firstScanLazyMs", ms(firstRead - start))
                    // After #11: models preloaded after the first frame.
                    .put("firstScanPreloadedMs", ms(firstRead - loaded))
                    .put("steadyScanMs", ms(steady)),
            )
        }
        Log.i("TessOcrLatency", result.toString())
        publish(result.toString(2))
    }

    private fun slip(): Bitmap {
        val bitmap = Bitmap.createBitmap(900, 1100, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.WHITE)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.BLACK; textSize = 42f }
        listOf("MAKE by KBank", "Transfer successful", "Amount", "120.50 THB", "To", "Test shop", "10/12/2026")
            .forEachIndexed { i, t -> canvas.drawText(t, 65f, 110f + i * 120, paint) }
        return bitmap
    }

    private fun publish(json: String) {
        val resolver = context.contentResolver
        val collection = MediaStore.Downloads.EXTERNAL_CONTENT_URI
        val relative = Environment.DIRECTORY_DOWNLOADS + "/TESS-public-evidence/"
        resolver.delete(
            collection,
            "${MediaStore.MediaColumns.DISPLAY_NAME} = ? AND ${MediaStore.MediaColumns.RELATIVE_PATH} = ?",
            arrayOf("ocr-latency.json", relative),
        )
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, "ocr-latency.json")
            put(MediaStore.MediaColumns.MIME_TYPE, "application/json")
            put(MediaStore.MediaColumns.RELATIVE_PATH, relative)
        }
        val uri = checkNotNull(resolver.insert(collection, values))
        checkNotNull(resolver.openOutputStream(uri)).use { it.write(json.toByteArray()) }
    }
}
