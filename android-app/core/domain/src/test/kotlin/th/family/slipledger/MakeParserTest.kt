package th.family.slipledger

import th.family.slipledger.core.ocr.OcrLine
import org.junit.Assert.*
import org.junit.Test

class MakeParserTest {
    private fun line(text: String, x: Float, y: Float, c: Float = .99f) = OcrLine(text, c, x, y)

    // Synthetic MAKE transfer slip layout; no real account data.
    private val slip = listOf(
        line("TRANSFER COMPLETED", 100f, 50f),
        line("10 Dec 2026 14:35", 100f, 100f),
        line("Synthetic Sender", 100f, 200f),
        line("xxx-x-x1111-x", 100f, 260f),
        line("Synthetic Shop", 100f, 360f),
        line("xxx-x-x2222-x", 100f, 420f),
        line("Amount", 100f, 500f),
        line("1,234.50", 120f, 560f, .96f),
        line("Fee", 100f, 640f),
        line("2.50", 110f, 690f),
        line("Transaction ID: 0123 456", 100f, 800f),
    )

    @Test
    fun parsesASupportedMakeSlip() {
        val e = MakeParser.parse(slip, "digest")
        assertEquals(123450L, e.amount)
        assertEquals(250L, e.fee)
        assertEquals("2026-12-10", e.day)
        assertEquals("14:35", e.time)
        assertEquals("Synthetic Shop", e.payee)
        assertEquals("Synthetic Sender", e.sender)
        assertEquals("1111" to "2222", e.senderTail to e.recipientTail)
        assertEquals("0123456", e.reference)
        assertEquals(.96f, e.confidence)
        assertEquals("digest", e.digest)
        assertTrue(e.supportedSlip)
    }

    @Test
    fun thaiBuddhistDatesConvertToIso() {
        assertEquals("2026-12-10", MakeParser.parse(listOf(line("10 ธ.ค. 69", 0f, 0f)), "d").day)
        assertEquals("2026-12-10", MakeParser.parse(listOf(line("10/12/2569", 0f, 0f)), "d").day)
        assertEquals("", MakeParser.parse(listOf(line("31/02/2026", 0f, 0f)), "d").day)
    }

    @Test
    fun ambiguousAmountsAndUnsupportedSlipsAreNotTrusted() {
        val e = MakeParser.parse(listOf(line("100.00", 0f, 0f), line("200.00", 0f, 40f)), "d")
        assertEquals(0L, e.amount)
        assertFalse(e.supportedSlip)
        assertFalse(MakeParser.parse(slip.filterNot { it.text.startsWith("Transaction") }, "d").supportedSlip)
    }
}
