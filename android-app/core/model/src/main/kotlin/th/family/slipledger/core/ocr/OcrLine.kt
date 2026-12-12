package th.family.slipledger.core.ocr

/** One line of OCR output, positioned in slip pixels. Lives in core:model so the parser stays Android-free. */
data class OcrLine(val text: String, val confidence: Float, val x: Float, val y: Float)
