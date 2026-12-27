package com.arijeet.cleanscan.core.engine.pdf

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.nio.charset.StandardCharsets

class PdfPasswordCryptoTest {

    private fun buildMinimalPdfWithMetadata(): ByteArray {
        val streamContent = "BT /F1 12 Tf 72 720 Td (Hello CleanScan 1234 5678 9012) Tj ET"
        val pdf = """%PDF-1.4
1 0 obj
<< /Type /Catalog /Pages 2 0 R >>
endobj
2 0 obj
<< /Type /Pages /Kids [3 0 R] /Count 1 >>
endobj
3 0 obj
<< /Type /Page /Parent 2 0 R /MediaBox [0 0 612 792] /Contents 4 0 R >>
endobj
4 0 obj
<< /Length ${streamContent.length} >>
stream
$streamContent
endstream
endobj
5 0 obj
<< /Author (Arijeet QA) /Producer (CleanScan Test) /Title (Sample) >>
endobj
xref
0 6
0000000000 65535 f 
0000000009 00000 n 
0000000058 00000 n 
0000000115 00000 n 
0000000192 00000 n 
0000000310 00000 n 
trailer
<< /Size 6 /Root 1 0 R /Info 5 0 R >>
startxref
380
%%EOF
"""
        return pdf.toByteArray(StandardCharsets.ISO_8859_1)
    }

    @Test
    fun `encrypt and decrypt PDF round trip works and rejects wrong password`() {
        val raw = buildMinimalPdfWithMetadata()
        assertTrue(PdfSignatureDetector.hasValidPdfHeader(raw))
        assertFalse(PdfSignatureDetector.isEncrypted(raw))
        assertEquals(3, PdfSignatureDetector.extractMetadataTags(raw).size)

        val locked = PdfPasswordCrypto.encryptPdfBytes(raw, "cleanscan123")
        assertTrue(PdfSignatureDetector.hasValidPdfHeader(locked))
        assertTrue(PdfSignatureDetector.isEncrypted(locked))

        // Wrong password must fail cleanly without corrupting
        try {
            PdfPasswordCrypto.decryptPdfBytes(locked, "wrong_password")
            fail("Expected IllegalArgumentException for wrong password")
        } catch (expected: IllegalArgumentException) {
            assertTrue(expected.message?.contains("Incorrect", ignoreCase = true) == true)
        }

        // Correct password unlocks cleanly
        val unlocked = PdfPasswordCrypto.decryptPdfBytes(locked, "cleanscan123")
        assertTrue(PdfSignatureDetector.hasValidPdfHeader(unlocked))
        assertFalse(PdfSignatureDetector.isEncrypted(unlocked))
        val unlockedText = String(unlocked, StandardCharsets.ISO_8859_1)
        assertTrue("Expected original stream text after decryption", "Hello CleanScan" in unlockedText)
    }

    @Test
    fun `pdfA1b metadata injection embeds ISO 19005-1 XMP tags`() {
        val raw = buildMinimalPdfWithMetadata()
        val pdfA = PdfPasswordCrypto.injectPdfA1bMetadata(raw)
        val ascii = String(pdfA, StandardCharsets.ISO_8859_1)
        assertTrue(PdfSignatureDetector.hasValidPdfHeader(pdfA))
        assertTrue("<pdfaid:part>1</pdfaid:part>" in ascii)
        assertTrue("<pdfaid:conformance>B</pdfaid:conformance>" in ascii)
        assertTrue("/Metadata " in ascii)
    }
}
