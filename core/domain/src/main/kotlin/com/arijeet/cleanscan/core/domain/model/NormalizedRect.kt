package com.arijeet.cleanscan.core.domain.model

import kotlinx.serialization.Serializable
import kotlin.math.ceil
import kotlin.math.floor

/**
 * Resolution-independent normalized bounding box in [0f, 1f] document coordinates.
 */
@Serializable
data class NormalizedRect(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
) {
    init {
        require(left in 0f..1f && top in 0f..1f && right in 0f..1f && bottom in 0f..1f) {
            "NormalizedRect coordinates must be within [0f, 1f]"
        }
        require(left <= right && top <= bottom) {
            "NormalizedRect must have left <= right and top <= bottom"
        }
    }

    fun toPixelBounds(widthPx: Int, heightPx: Int): PixelRect {
        require(widthPx > 0 && heightPx > 0) { "Target dimensions must be positive" }
        return PixelRect(
            left = floor(left * widthPx).toInt().coerceIn(0, widthPx),
            top = floor(top * heightPx).toInt().coerceIn(0, heightPx),
            right = ceil(right * widthPx).toInt().coerceIn(0, widthPx),
            bottom = ceil(bottom * heightPx).toInt().coerceIn(0, heightPx),
        )
    }

    companion object {
        fun clamped(left: Float, top: Float, right: Float, bottom: Float): NormalizedRect {
            val l = minOf(left, right).coerceIn(0f, 1f)
            val r = maxOf(left, right).coerceIn(0f, 1f)
            val t = minOf(top, bottom).coerceIn(0f, 1f)
            val b = maxOf(top, bottom).coerceIn(0f, 1f)
            return NormalizedRect(l, t, r, b)
        }
    }
}

data class PixelRect(
    val left: Int,
    val top: Int,
    val right: Int,
    val bottom: Int,
) {
    val width: Int get() = right - left
    val height: Int get() = bottom - top
}
