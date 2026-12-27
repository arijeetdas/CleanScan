package com.arijeet.cleanscan.core.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class SensitiveDataKind {
    AADHAAR_LIKE,
    PAN_LIKE,
    PHONE,
    EMAIL,
    PAYMENT_CARD,
    QR_CODE,
}

@Serializable
data class OcrElement(
    val text: String,
    val bounds: NormalizedRect,
    val confidence: Float = 1f,
)

@Serializable
data class OcrLine(
    val text: String,
    val bounds: NormalizedRect,
    val elements: List<OcrElement> = emptyList(),
)

@Serializable
data class OcrBlock(
    val text: String,
    val bounds: NormalizedRect,
    val lines: List<OcrLine> = emptyList(),
)

@Serializable
data class OcrResult(
    val fullText: String,
    val blocks: List<OcrBlock> = emptyList(),
    val qrBoxes: List<NormalizedRect> = emptyList(),
    val script: String = "latin",
)

@Serializable
data class SensitiveCandidate(
    val id: String,
    val kind: SensitiveDataKind,
    val maskedPreview: String,
    val bounds: NormalizedRect,
    val confirmedByUser: Boolean = false,
)
