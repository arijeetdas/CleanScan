package com.arijeet.cleanscan.core.engine.pdf

import com.arijeet.cleanscan.core.domain.model.PdfSignatureInfo
import java.io.File

/**
 * Lightweight, 100% offline PDF dictionary inspector for digital signatures and embedded text streams.
 * Pure Kotlin/JVM byte inspection (zero Android dependencies) so it is directly JVM unit-testable.
 */
object PdfSignatureDetector {

    private val sigTypeRegex = Regex("""/Type\s*/Sig\b""")
    private val byteRangeRegex = Regex("""/ByteRange\s*\[""")
    private val sigFieldRegex = Regex("""/FT\s*/Sig\b""")
    private val textOperatorRegex = Regex("""\(([^()]{1,200})\)\s*Tj""")
    private val encryptRegex = Regex("""/Encrypt\s+\d+\s+\d+\s+R""")
    private val annotOrFormRegex = Regex("""/(?:Annots|AcroForm)\b""")
    private val imageSubtypeRegex = Regex("""/Subtype\s*/Image\b""")
    private val widthRegex = Regex("""/Width\s+(\d{2,5})\b""")
    private val heightRegex = Regex("""/Height\s+(\d{2,5})\b""")
    private val metadataTagKeys = listOf("Author", "Creator", "Producer", "Title", "Subject", "Keywords")

    fun hasValidPdfHeader(bytes: ByteArray): Boolean {
        if (bytes.size < 5) return false
        val prefix = bytes.copyOfRange(0, minOf(bytes.size, 1024)).toString(Charsets.ISO_8859_1)
        return "%PDF-" in prefix
    }

    fun isEncrypted(bytes: ByteArray): Boolean {
        val ascii = bytes.toString(Charsets.ISO_8859_1)
        return encryptRegex.containsMatchIn(ascii)
    }

    fun hasAnnotationsOrForms(bytes: ByteArray): Boolean {
        val ascii = bytes.toString(Charsets.ISO_8859_1)
        return annotOrFormRegex.containsMatchIn(ascii)
    }

    fun extractMetadataTags(bytes: ByteArray): Map<String, String> {
        val ascii = bytes.toString(Charsets.ISO_8859_1)
        val found = LinkedHashMap<String, String>()
        for (key in metadataTagKeys) {
            val m = Regex("""/$key\s*\(([^()]{1,160})\)""").find(ascii)
            val value = m?.groupValues?.get(1)?.trim()
            if (!value.isNullOrBlank()) {
                found[key] = value
            }
        }
        return found
    }

    fun detectFromBytes(bytes: ByteArray): PdfSignatureInfo {
        val ascii = bytes.toString(Charsets.ISO_8859_1)
        val sigTypes = sigTypeRegex.findAll(ascii).count()
        val byteRanges = byteRangeRegex.findAll(ascii).count()
        val sigFields = sigFieldRegex.findAll(ascii).count()

        val signed = sigTypes > 0 || byteRanges > 0 || sigFields > 0
        val count = maxOf(sigTypes, byteRanges, sigFields)
        return PdfSignatureInfo(
            isDigitallySigned = signed,
            signatureFieldCount = count,
            signerSummary = if (signed) "Digital signature dictionary detected ($count)" else null,
        )
    }

    fun readUpTo(file: File, maxBytes: Int): ByteArray {
        val target = minOf(file.length(), maxBytes.toLong()).toInt().coerceAtLeast(0)
        if (target == 0) return ByteArray(0)
        val buffer = ByteArray(target)
        var offset = 0
        file.inputStream().use { input ->
            while (offset < target) {
                val read = input.read(buffer, offset, target - offset)
                if (read <= 0) break
                offset += read
            }
        }
        return if (offset == target) buffer else buffer.copyOf(offset)
    }

    fun detectFromFile(file: File): PdfSignatureInfo {
        if (!file.exists() || !file.isFile) return PdfSignatureInfo(isDigitallySigned = false)
        // Cap read to first 4 MB for large files, or full read up to 8 MB
        val bytes = if (file.length() <= 8L * 1024L * 1024L) {
            file.readBytes()
        } else {
            readUpTo(file, 4 * 1024 * 1024)
        }
        return detectFromBytes(bytes)
    }

    fun estimateEmbeddedTextCharCount(bytes: ByteArray): Int {
        val ascii = bytes.toString(Charsets.ISO_8859_1)
        return textOperatorRegex.findAll(ascii).sumOf { it.groupValues[1].length }
    }

    /**
     * Inspects embedded `/Subtype /Image` XObject dictionaries and returns the largest
     * `(width, height)` pixel dimensions found (used to render raster/screenshot PDFs at
     * exact 1:1 native pixel resolution before applying super-resolution).
     */
    fun detectMaxEmbeddedImageDimensions(bytes: ByteArray): Pair<Int, Int>? {
        val ascii = bytes.toString(Charsets.ISO_8859_1)
        var bestArea = 0L
        var best: Pair<Int, Int>? = null
        imageSubtypeRegex.findAll(ascii).forEach { match ->
            val objMarker = ascii.lastIndexOf("obj", match.range.first)
            val start = if (objMarker >= 0 && match.range.first - objMarker <= 450) {
                objMarker
            } else {
                (match.range.first - 200).coerceAtLeast(0)
            }
            val streamMarker = ascii.indexOf("stream", match.range.last)
            val endObjMarker = ascii.indexOf("endobj", match.range.last)
            val end = listOf(streamMarker, endObjMarker)
                .filter { it >= 0 && it - match.range.last <= 450 }
                .minOrNull()
                ?: (match.range.last + 240).coerceAtMost(ascii.length)
            val window = ascii.substring(start, end)
            val w = widthRegex.find(window)?.groupValues?.get(1)?.toIntOrNull() ?: return@forEach
            val h = heightRegex.find(window)?.groupValues?.get(1)?.toIntOrNull() ?: return@forEach
            if (w >= 64 && h >= 64) {
                val area = w.toLong() * h.toLong()
                if (area > bestArea) {
                    bestArea = area
                    best = Pair(w, h)
                }
            }
        }
        return best
    }
}
