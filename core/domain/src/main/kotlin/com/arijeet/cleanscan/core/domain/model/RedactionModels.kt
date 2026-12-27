package com.arijeet.cleanscan.core.domain.model

import kotlinx.serialization.Serializable

/**
 * Irreversible redaction modes ONLY.
 * ADR-005: Gaussian blur is explicitly banned because it is partially reversible via deconvolution.
 */
@Serializable
enum class RedactionMode {
    SOLID_MASK,
    MOSAIC,
}

@Serializable
data class RedactionBox(
    val id: String,
    val bounds: NormalizedRect,
    val mode: RedactionMode = RedactionMode.SOLID_MASK,
    val maskColorArgb: Long = 0xFF000000L,
    val mosaicBlockPx: Int = 28,
    val rotationDegrees: Float = 0f,
) {
    init {
        require(mosaicBlockPx >= 12) { "Mosaic block size must be at least 12px for irreversibility" }
    }
}

@Serializable
data class WatermarkSpec(
    val text: String,
    val opacity: Float = 0.28f,
    val angleDegrees: Float = -28f,
    val spacingFraction: Float = 0.25f,
    val fontSizeSp: Float = 18f,
) {
    init {
        require(opacity in 0.05f..0.85f) { "Watermark opacity must be within [0.05f, 0.85f]" }
    }
}

@Serializable
data class RedactionReport(
    val originalHiddenCharCount: Int,
    val finalHiddenCharCount: Int,
    val strippedMetadataTags: List<String>,
    val outputSizeBytes: Long,
    val outputSha256Hex: String,
) {
    val isZeroHiddenTextVerified: Boolean
        get() = finalHiddenCharCount == 0
}
