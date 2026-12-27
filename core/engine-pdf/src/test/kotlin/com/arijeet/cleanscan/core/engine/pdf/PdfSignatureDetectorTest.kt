package com.arijeet.cleanscan.core.engine.pdf

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PdfSignatureDetectorTest {

    @Test
    fun detectsSignedPdfDictionaryAndByteRange() {
        val signedPdfBytes = """
            %PDF-1.7
            1 0 obj << /Type /Sig /Filter /Adobe.PPKLite /SubFilter /adbe.pkcs7.detached /ByteRange [0 100 200 300] >> endobj
            %%EOF
        """.trimIndent().toByteArray(Charsets.ISO_8859_1)

        val info = PdfSignatureDetector.detectFromBytes(signedPdfBytes)
        assertTrue(info.isDigitallySigned)
        assertTrue(info.signatureFieldCount >= 1)
    }

    @Test
    fun reportsUnsignedForCleanFlattenedPdf() {
        val cleanPdfBytes = """
            %PDF-1.7
            1 0 obj << /Type /Catalog /Pages 2 0 R >> endobj
            %%EOF
        """.trimIndent().toByteArray(Charsets.ISO_8859_1)

        val info = PdfSignatureDetector.detectFromBytes(cleanPdfBytes)
        assertFalse(info.isDigitallySigned)
        assertEquals(0, PdfSignatureDetector.estimateEmbeddedTextCharCount(cleanPdfBytes))
    }

    @Test
    fun countsEmbeddedTextOperatorsBeforeFlatten() {
        val textPdf = """
            %PDF-1.7
            BT (Aadhaar 4821 9034 1122) Tj ET
            %%EOF
        """.trimIndent().toByteArray(Charsets.ISO_8859_1)

        assertTrue(PdfSignatureDetector.estimateEmbeddedTextCharCount(textPdf) > 10)
    }
}
