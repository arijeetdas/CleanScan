package com.arijeet.cleanscan.core.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class PdfRedactionStrategy {
    KYC_FLATTEN,
    VECTOR_CONTENT_STREAM,
}

@Serializable
data class PdfSignatureInfo(
    val isDigitallySigned: Boolean,
    val signatureFieldCount: Int = 0,
    val signerSummary: String? = null,
)

@Serializable
data class PdfMetadata(
    val pageCount: Int,
    val sizeBytes: Long,
    val embeddedTextCharCount: Int,
    val title: String? = null,
    val author: String? = null,
    val creator: String? = null,
    val producer: String? = null,
    val subject: String? = null,
    val isEncrypted: Boolean = false,
    val hasAnnotationsOrForms: Boolean = false,
    val metadataTags: Map<String, String> = emptyMap(),
    val signatureInfo: PdfSignatureInfo = PdfSignatureInfo(isDigitallySigned = false),
)

@Serializable
data class PageTransformSpec(
    val sourcePageIndex: Int, // -1 inserts a blank A4 page, -2 inserts an image page from imagePath
    val rotationDegrees: Int = 0,
    val imagePath: String? = null,
)

@Serializable
data class PdfCompressTarget(
    val maxBytes: Long,
    val minDpi: Int = 96,
    val maxDpi: Int = 220,
    val grayscale: Boolean = false,
    val enforceMaxBytes: Boolean = true,
    val upscaleEnabled: Boolean = false,
    val upscaleFactor: Float = 1.0f,
) {
    init {
        require(maxBytes >= 16_384L) { "Target PDF size must be at least 16 KB" }
        require(upscaleFactor in 1.0f..3.0f) { "Upscale factor must be between 1.0x and 3.0x" }
    }
}

@Serializable
enum class PdfImageExportFormat(
    val label: String,
    val extension: String,
    val mimeType: String,
) {
    PNG("PNG", "png", "image/png"),
    JPG("JPG", "jpg", "image/jpeg"),
    JPEG("JPEG", "jpeg", "image/jpeg"),
}
