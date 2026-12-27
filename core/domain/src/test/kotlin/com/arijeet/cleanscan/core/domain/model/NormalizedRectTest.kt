package com.arijeet.cleanscan.core.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class NormalizedRectTest {

    @Test
    fun clampedNormalizesInvertedAndOutOfBoundsCoordinates() {
        val rect = NormalizedRect.clamped(left = 1.2f, top = -0.3f, right = 0.25f, bottom = 0.75f)
        assertEquals(0.25f, rect.left, 0.0001f)
        assertEquals(0f, rect.top, 0.0001f)
        assertEquals(1f, rect.right, 0.0001f)
        assertEquals(0.75f, rect.bottom, 0.0001f)
    }

    @Test
    fun toPixelBoundsProjectsAccuratelyAcrossHighResolutionExport() {
        val rect = NormalizedRect(0.1f, 0.2f, 0.5f, 0.4f)
        val px = rect.toPixelBounds(widthPx = 4000, heightPx = 3000)
        assertEquals(PixelRect(400, 600, 2000, 1200), px)
        assertEquals(1600, px.width)
        assertEquals(600, px.height)
    }
}
