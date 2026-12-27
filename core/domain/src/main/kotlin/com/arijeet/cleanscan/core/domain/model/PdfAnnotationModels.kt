package com.arijeet.cleanscan.core.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class PdfFontFamily {
    SANS,
    SERIF,
    MONO,
    BOLD,
}

@Serializable
enum class PdfShapeKind {
    RECTANGLE,
    CIRCLE,
    LINE,
    ARROW,
}

@Serializable
data class PdfTextAnnotation(
    val id: String,
    val text: String,
    val bounds: NormalizedRect,
    val fontSizeSp: Float = 18f,
    val colorArgb: Long = 0xFF111111L,
    val fontFamily: PdfFontFamily = PdfFontFamily.SANS,
)

@Serializable
data class PdfImageAnnotation(
    val id: String,
    val imagePath: String,
    val bounds: NormalizedRect,
    val isSignature: Boolean = false,
)

@Serializable
data class PdfShapeAnnotation(
    val id: String,
    val kind: PdfShapeKind,
    val bounds: NormalizedRect,
    val colorArgb: Long = 0xFFD32F2FL,
    val strokeWidthPx: Float = 5f,
)

@Serializable
data class PdfInkStroke(
    val id: String,
    val points: List<NormalizedPoint>,
    val colorArgb: Long = 0xFF006A60L,
    val strokeWidthPx: Float = 6f,
)

@Serializable
data class PdfCropRect(
    val left: Float = 0f,
    val top: Float = 0f,
    val right: Float = 1f,
    val bottom: Float = 1f,
) {
    val isCropped: Boolean
        get() = left > 0.005f || top > 0.005f || right < 0.995f || bottom < 0.995f
}

@Serializable
data class PdfPageOverlaySpec(
    val texts: List<PdfTextAnnotation> = emptyList(),
    val images: List<PdfImageAnnotation> = emptyList(),
    val shapes: List<PdfShapeAnnotation> = emptyList(),
    val strokes: List<PdfInkStroke> = emptyList(),
    val crop: PdfCropRect? = null,
) {
    val isEmpty: Boolean
        get() = texts.isEmpty() && images.isEmpty() && shapes.isEmpty() && strokes.isEmpty() &&
            (crop == null || !crop.isCropped)
}
