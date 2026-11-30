package com.example.camui

import org.junit.Assert.assertEquals
import org.junit.Test

class NightShotFusionTest {
    @Test
    fun stableSceneUsesTheSameRunningAverageBlend() {
        val reference = 0xFF506478.toInt() // 80, 100, 120
        val next = 0xFF64788C.toInt() // 100, 120, 140
        assertEquals(0xFF5A6E82.toInt(), NightShotFusion.blendPixel(reference, next, frameIndex = 1))
    }

    @Test
    fun moderateMotionKeepsTheReferenceExposureDominant() {
        val reference = 0xFF506478.toInt() // 80, 100, 120
        val next = 0xFF6E8296.toInt() // 110, 130, 150
        assertEquals(0xFF53677B.toInt(), NightShotFusion.blendPixel(reference, next, frameIndex = 1))
    }

    @Test
    fun strongMotionDisagreementKeepsTheReferencePixel() {
        val reference = 0xFF506478.toInt()
        val next = 0xFFDC1414.toInt()
        assertEquals(reference, NightShotFusion.blendPixel(reference, next, frameIndex = 1))
    }

    @Test(expected = IllegalArgumentException::class)
    fun frameIndexCannotBeZero() {
        NightShotFusion.blendPixel(0xFF000000.toInt(), 0xFFFFFFFF.toInt(), frameIndex = 0)
    }
}
