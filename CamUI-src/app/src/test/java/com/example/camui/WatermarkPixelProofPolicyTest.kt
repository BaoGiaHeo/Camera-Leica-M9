package com.example.camui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WatermarkPixelProofPolicyTest {
    @Test
    fun rgbDistanceIgnoresAlphaAndComparesRgbChannels() {
        assertEquals(0, watermarkProofRgbDistance(0x00000000, 0xFF000000.toInt()))
        assertEquals(255, watermarkProofRgbDistance(0xFF000000.toInt(), 0xFFFF0000.toInt()))
        assertEquals(765, watermarkProofRgbDistance(0xFF000000.toInt(), 0xFFFFFFFF.toInt()))
    }

    @Test
    fun changedPixelRequiresMinimumColorDelta() {
        assertFalse(isWatermarkProofPixelChanged(0xFF101010.toInt(), 0xFF1B1B1B.toInt()))
        assertTrue(isWatermarkProofPixelChanged(0xFF101010.toInt(), 0xFF1C1C1C.toInt()))
    }

    @Test
    fun customProofThresholdIsApplied() {
        assertFalse(isWatermarkProofPixelChanged(0xFF000000.toInt(), 0xFF101010.toInt(), 50))
        assertTrue(isWatermarkProofPixelChanged(0xFF000000.toInt(), 0xFF101010.toInt(), 48))
    }
}
