package th.family.slipledger.core.ocr

import android.content.Context
import android.graphics.Bitmap
import java.util.concurrent.Executors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Reads the text lines of a payment slip image. */
interface SlipReader {
    suspend fun read(bitmap: Bitmap): List<OcrLine>

    /** Loads the models ahead of the first scan. Returns immediately. */
    fun preload() {}

    /** Frees the models; the next [read] or [preload] loads them again. */
    fun release() {}
}

/**
 * Production [SlipReader]. The engine is created once and kept for the process lifetime (until
 * [release]). Every engine call runs on one dedicated background thread, never on the caller's.
 */
class OnnxSlipReader(
    context: Context,
    private val xnnpack: Boolean = false,
) : SlipReader {
    private val app = context.applicationContext
    private val thread =
        Executors.newSingleThreadExecutor { Thread(it, "tess-ocr").apply { isDaemon = true } }
            .asCoroutineDispatcher()
    private val scope = CoroutineScope(SupervisorJob() + thread)
    private var engine: OpenThaiOcr? = null // only touched on [thread]

    private fun engine() = engine ?: OpenThaiOcr(app, xnnpack).also { engine = it }

    override suspend fun read(bitmap: Bitmap): List<OcrLine> =
        withContext(thread) { engine().read(bitmap) }

    override fun preload() {
        scope.launch { engine() }
    }

    override fun release() {
        scope.launch {
            engine?.close()
            engine = null
        }
    }
}
