package th.family.slipledger

import android.app.Application
import android.content.ContentProvider
import android.content.ContentValues
import android.graphics.Bitmap
import android.net.Uri
import android.os.ParcelFileDescriptor
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper
import th.family.slipledger.core.ocr.OcrLine
import th.family.slipledger.core.ocr.SlipReader

@RunWith(AndroidJUnit4::class)
@Config(sdk = [36], application = Application::class)
class LedgerModelTest {
    @Test
    fun loadsFromStoreAndPersistsUpdates() {
        val store = InMemoryLedgerStore(screenshotFixture())
        val model = LedgerModel(ApplicationProvider.getApplicationContext(), store, FakeSlipReader())
        model.awaitReady()
        assertEquals(21, model.state.value.entries.size)

        val saving = model.update { it.copy(theme = 8) }
        val deadline = System.currentTimeMillis() + 10_000
        while (!saving.isCompleted && System.currentTimeMillis() < deadline) {
            Thread.sleep(5)
            ShadowLooper.idleMainLooper()
        }

        assertEquals(8, model.state.value.theme)
        assertEquals(8, store.stored.theme)
    }

    @Test
    fun importedSlipIsReadThroughSlipReader() {
        val reader =
            FakeSlipReader(
                listOf(
                    "MAKE by KBank",
                    "Transfer successful",
                    "Amount",
                    "120.50 THB",
                    "To",
                    "Test shop",
                    "10/12/2026",
                )
            )
        val model =
            LedgerModel(
                ApplicationProvider.getApplicationContext(),
                InMemoryLedgerStore(),
                reader,
            )
        model.awaitReady()
        Robolectric.setupContentProvider(SlipProvider::class.java, "test.slips")

        model.import(Uri.parse("content://test.slips/slip.png"))
        val deadline = System.currentTimeMillis() + 10_000
        while (model.state.value.entries.isEmpty() && System.currentTimeMillis() < deadline) {
            Thread.sleep(5)
            ShadowLooper.idleMainLooper()
        }

        assertEquals(1, reader.reads)
        assertEquals(12050L, model.state.value.entries.single().amount)
    }
}

internal class FakeSlipReader(private val text: List<String> = emptyList()) : SlipReader {
    @Volatile var reads = 0

    override suspend fun read(bitmap: Bitmap): List<OcrLine> {
        reads++
        return text.mapIndexed { i, t -> OcrLine(t, .99f, 0f, i * 40f) }
    }
}

class SlipProvider : ContentProvider() {
    override fun onCreate() = true

    override fun getType(uri: Uri) = "image/png"

    override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor {
        val file = File.createTempFile("slip", ".png")
        val bitmap = Bitmap.createBitmap(90, 110, Bitmap.Config.ARGB_8888)
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        return ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
    }

    override fun query(u: Uri, p: Array<String>?, s: String?, a: Array<String>?, o: String?) = null

    override fun insert(uri: Uri, values: ContentValues?) = null

    override fun delete(uri: Uri, s: String?, a: Array<String>?) = 0

    override fun update(uri: Uri, v: ContentValues?, s: String?, a: Array<String>?) = 0
}
