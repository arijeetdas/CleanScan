package com.arijeet.cleanscan.core.domain.detector

import com.arijeet.cleanscan.core.domain.model.NormalizedRect
import com.arijeet.cleanscan.core.domain.model.OcrResult
import com.arijeet.cleanscan.core.domain.model.SensitiveCandidate
import com.arijeet.cleanscan.core.domain.model.SensitiveDataKind

/**
 * Pure Kotlin on-device sensitive-data pattern detector.
 * Every detected candidate defaults to confirmedByUser = false so users always approve redactions.
 */
class SensitiveDataDetector {

    private val aadhaarRegex = Regex("""(?<!\d)\d{4}[\s-]?\d{4}[\s-]?\d{4}(?!\d)""")
    private val panRegex = Regex("""\b[A-Z]{5}[0-9]{4}[A-Z]\b""")
    private val emailRegex = Regex("""\b[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}\b""")
    private val phoneRegex = Regex("""(?<!\d)(?:\+91[\s-]?)?[6-9]\d{9}(?!\d)""")
    private val cardRegex = Regex("""(?<!\d)(?:\d[\s-]?){13,19}(?!\d)""")

    fun detect(ocrResult: OcrResult): List<SensitiveCandidate> {
        val candidates = mutableListOf<SensitiveCandidate>()
        var counter = 0

        fun addCandidate(kind: SensitiveDataKind, raw: String, bounds: NormalizedRect) {
            counter++
            candidates += SensitiveCandidate(
                id = "cand_${kind.name.lowercase()}_$counter",
                kind = kind,
                maskedPreview = maskPreview(kind, raw),
                bounds = bounds,
                confirmedByUser = false,
            )
        }

        ocrResult.blocks.forEach { block ->
            val lines = block.lines.ifEmpty {
                listOf(
                    com.arijeet.cleanscan.core.domain.model.OcrLine(
                        text = block.text,
                        bounds = block.bounds,
                    ),
                )
            }
            lines.forEach { line ->
                val text = line.text
                panRegex.findAll(text).forEach { match ->
                    addCandidate(SensitiveDataKind.PAN_LIKE, match.value, line.bounds)
                }
                emailRegex.findAll(text).forEach { match ->
                    addCandidate(SensitiveDataKind.EMAIL, match.value, line.bounds)
                }
                val luhnCardSpans = mutableListOf<IntRange>()
                cardRegex.findAll(text).forEach { match ->
                    val digits = match.value.filter { it.isDigit() }
                    if (digits.length in 13..19 && isValidLuhn(digits)) {
                        luhnCardSpans += match.range
                        addCandidate(SensitiveDataKind.PAYMENT_CARD, digits, line.bounds)
                    }
                }
                aadhaarRegex.findAll(text).forEach { match ->
                    if (luhnCardSpans.none { span -> match.range.first >= span.first && match.range.last <= span.last }) {
                        addCandidate(SensitiveDataKind.AADHAAR_LIKE, match.value, line.bounds)
                    }
                }
                phoneRegex.findAll(text).forEach { match ->
                    if (luhnCardSpans.none { span -> match.range.first >= span.first && match.range.last <= span.last }) {
                        addCandidate(SensitiveDataKind.PHONE, match.value, line.bounds)
                    }
                }
            }
        }

        ocrResult.qrBoxes.forEach { qrRect ->
            addCandidate(SensitiveDataKind.QR_CODE, "QR", qrRect)
        }

        return candidates
    }

    internal fun isValidLuhn(digits: String): Boolean {
        if (digits.length < 13 || digits.any { !it.isDigit() }) return false
        var sum = 0
        var doubleNext = false
        for (i in digits.length - 1 downTo 0) {
            var d = digits[i] - '0'
            if (doubleNext) {
                d *= 2
                if (d > 9) d -= 9
            }
            sum += d
            doubleNext = !doubleNext
        }
        return sum % 10 == 0
    }

    private fun maskPreview(kind: SensitiveDataKind, raw: String): String {
        val clean = raw.trim()
        return when (kind) {
            SensitiveDataKind.AADHAAR_LIKE -> "XXXX XXXX ${clean.filter(Char::isDigit).takeLast(4)}"
            SensitiveDataKind.PAN_LIKE -> "${clean.take(2)}XXXXXX${clean.takeLast(2)}"
            SensitiveDataKind.PAYMENT_CARD -> "**** **** **** ${clean.takeLast(4)}"
            SensitiveDataKind.PHONE -> "******${clean.filter(Char::isDigit).takeLast(4)}"
            SensitiveDataKind.EMAIL -> {
                val parts = clean.split("@")
                if (parts.size == 2) "${parts[0].take(2)}***@${parts[1]}" else "***@***"
            }
            SensitiveDataKind.QR_CODE -> "QR / Barcode Region"
        }
    }
}
