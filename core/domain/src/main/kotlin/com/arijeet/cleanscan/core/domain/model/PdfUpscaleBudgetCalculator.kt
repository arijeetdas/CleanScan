package com.arijeet.cleanscan.core.domain.model

import kotlin.math.floor
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Pure-Kotlin budget calculator coupling PDF Upscaling quality (1.25x..3.0x)
 * with the user's Target Max Size (KB) and Grayscale setting.
 */
data class PdfUpscaleBudget(
    val canUpscaleWithinLimit: Boolean,
    val maxAllowedUpscaleFactor: Float,
    val effectiveUpscaleFactor: Float,
    val estimatedOutputKb: Int,
    val minUpscaleRequiredKb: Int,
    val isCappedByTargetSize: Boolean,
    val statusMessage: String,
)

object PdfUpscaleBudgetCalculator {
    const val MIN_UPSCALE_FACTOR = 1.25f
    const val MAX_UPSCALE_FACTOR = 3.0f
    private const val STEP = 0.05f

    /**
     * Estimates output PDF size in KB for a given upscale factor.
     *
     * Scaling by [factor] increases pixel area by ~factor^2, while JPEG compression
     * scales sub-linearly (~factor^1.45) plus a small per-page PDF container overhead.
     * Grayscale saves ~30% of encoded image bytes.
     */
    fun estimateOutputKb(
        originalSizeBytes: Long,
        pageCount: Int,
        upscaleFactor: Float,
        grayscale: Boolean,
    ): Int {
        val safePages = pageCount.coerceAtLeast(1)
        val originalKb = (originalSizeBytes / 1024L).toDouble().coerceAtLeast(1.0)
        // Baseline per-page floor for high-DPI rasterized print rendering
        val baselineKb = max(originalKb, safePages * 24.0)
        val clampedFactor = upscaleFactor.coerceIn(1.0f, MAX_UPSCALE_FACTOR).toDouble()
        val areaGrowth = clampedFactor.pow(1.45)
        val colorMultiplier = if (grayscale) 0.70 else 1.0
        val overheadKb = safePages * 4.0
        return (baselineKb * areaGrowth * colorMultiplier + overheadKb).roundToInt().coerceAtLeast(16)
    }

    /**
     * Computes the maximum slider range for Target Max Size in the Optimize sheet
     * so users can both compress below original size and allocate headroom for upscaling.
     */
    fun maxTargetSizeSliderKb(originalSizeBytes: Long, pageCount: Int): Int {
        val originalKb = (originalSizeBytes / 1024L).toInt().coerceAtLeast(16)
        val maxUpscaleKb = estimateOutputKb(
            originalSizeBytes = originalSizeBytes,
            pageCount = pageCount,
            upscaleFactor = MAX_UPSCALE_FACTOR,
            grayscale = false,
        )
        return maxOf(originalKb * 4, maxUpscaleKb + 64, 512).coerceAtMost(50_000)
    }

    fun evaluate(
        originalSizeBytes: Long,
        pageCount: Int,
        targetMaxKb: Int,
        requestedUpscaleFactor: Float,
        grayscale: Boolean,
        enforceMaxSize: Boolean = true,
    ): PdfUpscaleBudget {
        val clampedRequested = requestedUpscaleFactor.coerceIn(MIN_UPSCALE_FACTOR, MAX_UPSCALE_FACTOR)

        if (!enforceMaxSize) {
            val estOutKb = estimateOutputKb(originalSizeBytes, pageCount, clampedRequested, grayscale)
            val formattedEff = String.format(java.util.Locale.US, "%.2fx", clampedRequested)
            val estLabel = FileSizeFormatter.formatKb(estOutKb)
            return PdfUpscaleBudget(
                canUpscaleWithinLimit = true,
                maxAllowedUpscaleFactor = MAX_UPSCALE_FACTOR,
                effectiveUpscaleFactor = clampedRequested,
                estimatedOutputKb = estOutKb,
                minUpscaleRequiredKb = estimateOutputKb(originalSizeBytes, pageCount, MIN_UPSCALE_FACTOR, grayscale),
                isCappedByTargetSize = false,
                statusMessage = "$formattedEff quality enhancement · Est. ~$estLabel (no size limit)",
            )
        }

        val safeTargetKb = targetMaxKb.coerceAtLeast(16)
        val minRequiredKb = estimateOutputKb(
            originalSizeBytes = originalSizeBytes,
            pageCount = pageCount,
            upscaleFactor = MIN_UPSCALE_FACTOR,
            grayscale = grayscale,
        )

        if (safeTargetKb < minRequiredKb) {
            val targetLabel = FileSizeFormatter.formatKb(safeTargetKb)
            val minReqLabel = FileSizeFormatter.formatKb(minRequiredKb)
            return PdfUpscaleBudget(
                canUpscaleWithinLimit = false,
                maxAllowedUpscaleFactor = 1.0f,
                effectiveUpscaleFactor = 1.0f,
                estimatedOutputKb = minRequiredKb,
                minUpscaleRequiredKb = minRequiredKb,
                isCappedByTargetSize = true,
                statusMessage = "Upscaling exceeds the $targetLabel limit (needs ~$minReqLabel) — raise Target Max Size to enable",
            )
        }

        // Find highest 0.05x step (25..60 => 1.25x..3.00x) whose estimated output fits within safeTargetKb
        var bestStep = 25
        for (step in 25..60) {
            val candidate = step / 20f
            val est = estimateOutputKb(originalSizeBytes, pageCount, candidate, grayscale)
            if (est <= safeTargetKb) {
                bestStep = step
            } else {
                break
            }
        }
        val bestAllowed = (bestStep / 20f).coerceIn(MIN_UPSCALE_FACTOR, MAX_UPSCALE_FACTOR)

        val effective = clampedRequested.coerceAtMost(bestAllowed)
        val isCapped = clampedRequested > bestAllowed + 0.01f
        val estOutKb = estimateOutputKb(originalSizeBytes, pageCount, effective, grayscale)
            .coerceAtMost(safeTargetKb)

        val formattedEff = String.format(java.util.Locale.US, "%.2fx", effective)
        val formattedMax = String.format(java.util.Locale.US, "%.2fx", bestAllowed)
        val targetLabel = FileSizeFormatter.formatKb(safeTargetKb)
        val estLabel = FileSizeFormatter.formatKb(estOutKb)
        val message = when {
            isCapped -> "Capped at $formattedMax to stay within $targetLabel (Est. ~$estLabel)"
            bestAllowed >= MAX_UPSCALE_FACTOR - 0.01f -> "$formattedEff quality enhancement · Est. ~$estLabel (max 3.00x)"
            else -> "$formattedEff quality enhancement · Max $formattedMax within $targetLabel (Est. ~$estLabel)"
        }

        return PdfUpscaleBudget(
            canUpscaleWithinLimit = true,
            maxAllowedUpscaleFactor = bestAllowed,
            effectiveUpscaleFactor = effective,
            estimatedOutputKb = estOutKb,
            minUpscaleRequiredKb = minRequiredKb,
            isCappedByTargetSize = isCapped,
            statusMessage = message,
        )
    }
}
