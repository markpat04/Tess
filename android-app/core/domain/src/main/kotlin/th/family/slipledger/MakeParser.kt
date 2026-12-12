package th.family.slipledger

import th.family.slipledger.core.ocr.OcrLine
import java.math.BigDecimal
import java.time.LocalDate

object MakeParser {
    private val moneyPattern =
        Regex("(?<![0-9])(?:[0-9]{1,3}(?:,[0-9]{3})+|[0-9]+)\\.[0-9]{2}(?![0-9])")

    private fun amounts(text: String): List<Long> =
        moneyPattern
            .findAll(text)
            .mapNotNull {
                runCatching {
                    BigDecimal(it.value.replace(",", "")).movePointRight(2).longValueExact()
                }
                    .getOrNull()
            }
            .filter { it in 1..999999999999L }
            .distinct()
            .toList()

    fun parse(lines: List<OcrLine>, digest: String): Entry {
        val text = lines.joinToString("\n") { it.text }
        val amountLabel = lines.firstOrNull {
            it.text.trim().equals("Amount", true) || it.text.trim() == "จำนวนเงิน"
        }
        val labeledAmounts =
            amountLabel
                ?.let { label ->
                    lines
                        .filter {
                            it.y >= label.y &&
                                it.y < label.y + 150 &&
                                kotlin.math.abs(it.x - label.x) < 100
                        }
                        .flatMap { amounts(it.text) }
                        .distinct()
                }
                .orEmpty()
        val amount =
            if (labeledAmounts.size == 1) labeledAmounts.single()
            else amounts(text).singleOrNull() ?: 0
        val numericDate =
            Regex("([0-9]{1,2})[/-]([0-9]{1,2})[/-]([0-9]{4})").find(text)?.let { match ->
                runCatching {
                    var year = match.groupValues[3].toInt()
                    if (year > 2400) year -= 543
                    LocalDate.of(
                            year,
                            match.groupValues[2].toInt(),
                            match.groupValues[1].toInt(),
                        )
                        .toString()
                }
                    .getOrNull()
            }
        val englishDate =
            Regex(
                    "(?i)\\b[0-9]{1,2}\\s+(?:Jan|Feb|Mar|Apr|May|Jun|Jul|Aug|Sep|Oct|Nov|Dec)\\s+[0-9]{4}\\b"
                )
                .find(text)
                ?.let { match ->
                    runCatching {
                        LocalDate.parse(
                                match.value,
                                java.time.format
                                    .DateTimeFormatterBuilder()
                                    .parseCaseInsensitive()
                                    .appendPattern("d MMM uuuu")
                                    .toFormatter(java.util.Locale.ENGLISH)
                                    .withResolverStyle(java.time.format.ResolverStyle.STRICT),
                            )
                            .toString()
                    }
                        .getOrNull()
                }
        val thaiMonths =
            listOf(
                "ม.ค.",
                "ก.พ.",
                "มี.ค.",
                "เม.ย.",
                "พ.ค.",
                "มิ.ย.",
                "ก.ค.",
                "ส.ค.",
                "ก.ย.",
                "ต.ค.",
                "พ.ย.",
                "ธ.ค.",
            )
        val thaiDate =
            thaiMonths.withIndex().firstNotNullOfOrNull { (month, name) ->
                Regex("([0-9]{1,2})\\s*" + Regex.escape(name) + "\\s*([0-9]{2,4})(?![0-9])")
                    .find(text)
                    ?.let { match ->
                        runCatching {
                            var year = match.groupValues[2].toInt()
                            if (year < 100) year += 2500
                            if (year > 2400) year -= 543
                            LocalDate.of(year, month + 1, match.groupValues[1].toInt()).toString()
                        }
                            .getOrNull()
                    }
            }
        val recipientLabel = lines.indexOfFirst {
            it.text.trim().let { t ->
                t == "ไปยัง" || t == "ผู้รับ" || t == "ถึง" || t.equals("To", true)
            }
        }
        val accounts =
            lines
                .filter { Regex("(?i)[x*•]{2,}[-x*•0-9\\s]{4,}").containsMatchIn(it.text) }
                .sortedBy { it.y }
        val recipientFromLayout =
            if (accounts.size == 2) {
                val receiverAccount = accounts.last()
                lines
                    .filter {
                        it.y < receiverAccount.y &&
                            receiverAccount.y - it.y <= 100 &&
                            kotlin.math.abs(it.x - receiverAccount.x) < 70 &&
                            it.confidence >= .8f
                    }
                    .maxByOrNull { it.y }
                    ?.text
                    .orEmpty()
            } else ""
        fun nameBefore(account: OcrLine?): String =
            account
                ?.let { a ->
                    lines
                        .filter {
                            it.y < a.y &&
                                a.y - it.y <= 120 &&
                                kotlin.math.abs(it.x - a.x) < 80 &&
                                it.confidence >= .8f
                        }
                        .maxByOrNull { it.y }
                        ?.text
                }
                .orEmpty()
        fun tail(account: OcrLine?): String =
            account?.text?.filter(Char::isDigit)?.takeIf { it.length == 4 }.orEmpty()
        val referenceLine = lines.firstOrNull {
            it.text.contains("Transaction ID", true) ||
                it.text.contains("เลขที่รายการ") ||
                it.text.contains("เลขอ้างอิง")
        }
        val reference = referenceLine?.text?.substringAfter(":", "")?.replace(" ", "").orEmpty()
        val feeLabel = lines.firstOrNull {
            it.text.trim().equals("Fee", true) || it.text.contains("ค่าธรรมเนียม")
        }
        val fee =
            feeLabel?.let { label ->
                lines
                    .filter {
                        it.y >= label.y &&
                            it.y - label.y < 100 &&
                            kotlin.math.abs(it.x - label.x) < 100
                    }
                    .sortedBy { it.y }
                    .firstNotNullOfOrNull { line ->
                        moneyPattern.find(line.text)?.value?.let {
                            runCatching {
                                BigDecimal(it.replace(",", "")).movePointRight(2).longValueExact()
                            }
                                .getOrNull()
                        }
                    }
            } ?: 0
        val supported =
            text.contains("TRANSFER", true) &&
                text.contains("COMPLETED", true) &&
                accounts.size == 2 &&
                amountLabel != null &&
                reference.isNotEmpty()
        val numericConfidence =
            lines.filter { amounts(it.text).contains(amount) }.minOfOrNull { it.confidence } ?: 0f
        return Entry(
            amount = amount,
            payee =
                if (recipientLabel >= 0) lines.getOrNull(recipientLabel + 1)?.text.orEmpty()
                else recipientFromLayout,
            day = numericDate ?: englishDate ?: thaiDate ?: "",
            digest = digest,
            ocr = text,
            time = Regex("(?:[01][0-9]|2[0-3]):[0-5][0-9]").find(text)?.value.orEmpty(),
            sender = nameBefore(accounts.firstOrNull()),
            senderTail = tail(accounts.firstOrNull()),
            recipientTail = tail(accounts.lastOrNull()),
            reference = reference,
            fee = fee,
            confidence = numericConfidence,
            supportedSlip = supported,
        )
    }
}
