package com.arijeet.cleanscan.core.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PdfUpscaleBudgetCalculatorTest {

    @Test
    fun `tight target max size disables upscaling and reports limit exceeded`() {
        val budget = PdfUpscaleBudgetCalculator.evaluate(
            originalSizeBytes = 500L * 1024L,
            pageCount = 4,
            targetMaxKb = 200,
            requestedUpscaleFactor = 2.0f,
            grayscale = false,
        )

        assertFalse(budget.canUpscaleWithinLimit)
        assertEquals(1.0f, budget.effectiveUpscaleFactor, 0.001f)
        assertTrue(budget.isCappedByTargetSize)
        assertTrue(budget.statusMessage.contains("200 KB"))
    }

    @Test
    fun `generous target max size enables upscaling up to max factor`() {
        val budget = PdfUpscaleBudgetCalculator.evaluate(
            originalSizeBytes = 200L * 1024L,
            pageCount = 2,
            targetMaxKb = 3000,
            requestedUpscaleFactor = 2.5f,
            grayscale = false,
        )

        assertTrue(budget.canUpscaleWithinLimit)
        assertEquals(3.0f, budget.maxAllowedUpscaleFactor, 0.01f)
        assertEquals(2.5f, budget.effectiveUpscaleFactor, 0.01f)
        assertFalse(budget.isCappedByTargetSize)
        assertTrue(budget.estimatedOutputKb <= 3000)
    }

    @Test
    fun `moderate target max size caps requested upscale factor to stay within limit`() {
        val minReq = PdfUpscaleBudgetCalculator.estimateOutputKb(
            originalSizeBytes = 300L * 1024L,
            pageCount = 2,
            upscaleFactor = 1.25f,
            grayscale = false,
        )
        val moderateTarget = minReq + 120
        val budget = PdfUpscaleBudgetCalculator.evaluate(
            originalSizeBytes = 300L * 1024L,
            pageCount = 2,
            targetMaxKb = moderateTarget,
            requestedUpscaleFactor = 3.0f,
            grayscale = false,
        )

        assertTrue(budget.canUpscaleWithinLimit)
        assertTrue(budget.maxAllowedUpscaleFactor >= 1.25f)
        assertTrue(budget.maxAllowedUpscaleFactor < 3.0f)
        assertTrue(budget.isCappedByTargetSize)
        assertEquals(budget.maxAllowedUpscaleFactor, budget.effectiveUpscaleFactor, 0.01f)
        assertTrue(budget.estimatedOutputKb <= moderateTarget)
    }

    @Test
    fun `grayscale frees up byte budget and unlocks higher upscale factor`() {
        val colorBudget = PdfUpscaleBudgetCalculator.evaluate(
            originalSizeBytes = 300L * 1024L,
            pageCount = 2,
            targetMaxKb = 600,
            requestedUpscaleFactor = 3.0f,
            grayscale = false,
        )
        val grayBudget = PdfUpscaleBudgetCalculator.evaluate(
            originalSizeBytes = 300L * 1024L,
            pageCount = 2,
            targetMaxKb = 600,
            requestedUpscaleFactor = 3.0f,
            grayscale = true,
        )

        assertTrue(grayBudget.maxAllowedUpscaleFactor > colorBudget.maxAllowedUpscaleFactor)
    }

    @Test
    fun `disabled max size toggle unlocks full upscaling without size limit`() {
        val budget = PdfUpscaleBudgetCalculator.evaluate(
            originalSizeBytes = 500L * 1024L,
            pageCount = 4,
            targetMaxKb = 100, // would normally block upscaling if enforced
            requestedUpscaleFactor = 3.0f,
            grayscale = false,
            enforceMaxSize = false,
        )

        assertTrue(budget.canUpscaleWithinLimit)
        assertEquals(3.0f, budget.maxAllowedUpscaleFactor, 0.001f)
        assertEquals(3.0f, budget.effectiveUpscaleFactor, 0.001f)
        assertFalse(budget.isCappedByTargetSize)
        assertTrue(budget.statusMessage.contains("no size limit"))
    }
}
