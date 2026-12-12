package th.family.slipledger

import java.math.BigDecimal

/** One line of OCR output, positioned in slip pixels. */
data class OcrLine(val text: String, val confidence: Float, val x: Float, val y: Float)

fun money(value: Long) = "THB " + "%,.2f".format(java.util.Locale.US, BigDecimal.valueOf(value, 2))

fun expense(entry: Entry) =
    when (entry.kind) {
        "Expense" -> entry.amount + entry.fee
        "Refund" -> -entry.amount
        "Transfer" -> entry.fee
        else -> 0
    }
