package com.arijeet.cleanscan.core.domain.detector

import com.arijeet.cleanscan.core.domain.model.NormalizedRect
import com.arijeet.cleanscan.core.domain.model.OcrBlock
import com.arijeet.cleanscan.core.domain.model.OcrLine
import com.arijeet.cleanscan.core.domain.model.OcrResult
import com.arijeet.cleanscan.core.domain.model.SensitiveDataKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SensitiveDataDetectorTest {

    private val detector = SensitiveDataDetector()
    private val sampleBounds = NormalizedRect(0.1f, 0.1f, 0.8f, 0.2f)

    @Test
    fun detectsAadhaarPanPhoneEmailAndQrWithUserConfirmationFalse() {
        val ocr = OcrResult(
            fullText = "",
            blocks = listOf(
                OcrBlock(
                    text = "KYC",
                    bounds = sampleBounds,
                    lines = listOf(
                        OcrLine("UID: 4821 9034 1122", sampleBounds),
                        OcrLine("PAN: ABCDE1234F", sampleBounds),
                        OcrLine("Mobile: +91 9876543210", sampleBounds),
                        OcrLine("Email: contact@arijeet.in", sampleBounds),
                    ),
                ),
            ),
            qrBoxes = listOf(NormalizedRect(0.7f, 0.7f, 0.95f, 0.95f)),
        )

        val detected = detector.detect(ocr)
        val kinds = detected.map { it.kind }.toSet()

        assertTrue(SensitiveDataKind.AADHAAR_LIKE in kinds)
        assertTrue(SensitiveDataKind.PAN_LIKE in kinds)
        assertTrue(SensitiveDataKind.PHONE in kinds)
        assertTrue(SensitiveDataKind.EMAIL in kinds)
        assertTrue(SensitiveDataKind.QR_CODE in kinds)
        assertTrue(detected.all { !it.confirmedByUser })
    }

    @Test
    fun luhnCheckAcceptsValidCardAndRejectsInvalidChecksum() {
        assertTrue(detector.isValidLuhn("4532015112830366"))
        assertFalse(detector.isValidLuhn("4532015112830367"))

        val ocr = OcrResult(
            fullText = "",
            blocks = listOf(
                OcrBlock(
                    text = "Cards",
                    bounds = sampleBounds,
                    lines = listOf(
                        OcrLine("Valid: 4532 0151 1283 0366", sampleBounds),
                        OcrLine("Invalid: 4532 0151 1283 0367", sampleBounds),
                    ),
                ),
            ),
        )

        val cards = detector.detect(ocr).filter { it.kind == SensitiveDataKind.PAYMENT_CARD }
        assertEquals(1, cards.size)
        assertEquals("**** **** **** 0366", cards.first().maskedPreview)
    }
}
