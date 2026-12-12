package th.family.slipledger

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import th.family.slipledger.core.ocr.OcrLine
import th.family.slipledger.core.ocr.OpenThaiOcr

@RunWith(AndroidJUnit4::class)
class DeviceTest {
    @Test
    fun readsAmountWithPinnedModel() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val bitmap = Bitmap.createBitmap(900, 1100, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.WHITE)
        val paint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.BLACK
                textSize = 42f
            }
        listOf(
                "MAKE by KBank",
                "Transfer successful",
                "Amount",
                "120.50 THB",
                "To",
                "Test shop",
                "10/12/2026",
            )
            .forEachIndexed { i, t -> canvas.drawText(t, 65f, 110f + i * 120, paint) }
        OpenThaiOcr(context).use { engine ->
            val lines = engine.read(bitmap)
            val text = lines.joinToString("\n") { it.text }
            assertTrue("Recognized text: $text", text.contains("120.50"))
            val parsed = MakeParser.parse(lines, "test-digest")
            assertEquals(12050L, parsed.amount)
            assertEquals("2026-12-10", parsed.day)
            assertFalse(parsed.confirmed)
        }
        bitmap.recycle()
    }

    @Test
    fun ambiguousAmountRequiresReview() {
        val e =
            MakeParser.parse(
                listOf(OcrLine("100.00", .99f, 0f, 0f), OcrLine("10.00", .99f, 0f, 20f)),
                "test",
            )
        assertEquals(0L, e.amount)
        assertFalse(e.confirmed)
    }

    @Test
    fun encryptedLedgerRoundTrips() {
        val target = InstrumentationRegistry.getInstrumentation().targetContext
        val context =
            object : android.content.ContextWrapper(target) {
                override fun getFilesDir() =
                    java.io.File(target.cacheDir, "ledger-test").apply { mkdirs() }
            }
        val ledger = EncryptedLedger(context)
        val state =
            LedgerState(
                entries =
                    listOf(
                        Entry(
                            amount = 12345,
                            payee = "ร้านทดสอบ",
                            day = "2026-12-10",
                            confirmed = true,
                        )
                    )
            )
        ledger.save(state)
        assertEquals(state, EncryptedLedger(context).load())
        assertFalse(
            java.io.File(context.filesDir, "ledger-v1.enc").readText().contains("ร้านทดสอบ")
        )
    }

    @Test
    fun portableBackupAuthenticatesAndRestores() {
        val state =
            LedgerState(
                entries =
                    listOf(
                        Entry(
                            amount = 12345,
                            payee = "ร้านทดสอบ",
                            day = "2026-12-10",
                            confirmed = true,
                        )
                    )
            )
        val encrypted = PortableBackup.encode(state, "test-password-2026")
        assertEquals(state, PortableBackup.decode(encrypted, "test-password-2026"))
        assertTrue(runCatching { PortableBackup.decode(encrypted, "wrong-password") }.isFailure)
        encrypted[encrypted.lastIndex] = (encrypted.last().toInt() xor 1).toByte()
        assertTrue(runCatching { PortableBackup.decode(encrypted, "test-password-2026") }.isFailure)
    }

    @Test
    @PrivateFixtureTest
    fun readsPrivateMakeFixture() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val bytes =
            runCatching {
                    instrumentation.context.assets.open("private/make-slip.jpg").use {
                        it.readBytes()
                    }
                }
                .getOrNull()
        org.junit.Assume.assumeTrue("Private fixture available locally", bytes != null)
        val expected =
            org.json.JSONObject(
                instrumentation.context.assets.open("private/expected.json").bufferedReader().use {
                    it.readText()
                }
            )
        val bitmap = android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes!!.size)
        OpenThaiOcr(instrumentation.targetContext).use { engine ->
            val lines = engine.read(bitmap)
            // Store diagnostic output only inside the test device's private files.
            java.io
                .File(instrumentation.targetContext.filesDir, "private-ocr-result.json")
                .writeText(
                    org.json
                        .JSONArray(
                            lines.map {
                                org.json
                                    .JSONObject()
                                    .put("text", it.text)
                                    .put("confidence", it.confidence)
                                    .put("x", it.x)
                                    .put("y", it.y)
                            }
                        )
                        .toString()
                )
            val entry = MakeParser.parse(lines, "private-test")
            assertEquals("Amount", expected.getLong("amount"), entry.amount)
            assertEquals("Date", expected.getString("day"), entry.day)
            assertTrue(
                "Recipient",
                expected.getString("payee").equals(entry.payee, ignoreCase = true),
            )
            assertFalse(entry.confirmed)
        }
        bitmap.recycle()
    }
}
