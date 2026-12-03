package com.example.camui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LunaDreamOutputPolicyTest {
    @Test
    fun onlyTwoLunaDreamModelsHaveFixedMegapixelTargets() {
        assertEquals(LunaDreamOutputTarget(50_000_000L), lunaDreamOutputTarget("luna10"))
        assertEquals(LunaDreamOutputTarget(108_000_000L), lunaDreamOutputTarget("luna20"))
        assertNull(lunaDreamOutputTarget("luna15"))
        assertNull(lunaDreamOutputTarget("luna25"))
        assertNull(lunaDreamOutputTarget("luna30"))
        assertNull(lunaDreamOutputTarget("off"))
    }

    @Test
    fun outputDimensionsMatchSelectedFrameRatioForBothModels() {
        val modes = listOf("luna10" to 50_000_000L, "luna20" to 108_000_000L)
        modes.forEach { (mode, targetPixels) ->
            val alignment = if (targetPixels >= 108_000_000L) 16 else 1
            val portrait = lunaDreamOutputDimensions(mode, 16f / 9f)!!
            val landscape = lunaDreamOutputDimensions(mode, 9f / 16f)!!
            val expectedPortrait = PhotoOutputGeometry.calculate(
                65_000, 65_000, targetPixels, 16f / 9f, alignment
            )
            val expectedLandscape = PhotoOutputGeometry.calculate(
                65_000, 65_000, targetPixels, 9f / 16f, alignment
            )
            assertEquals(expectedPortrait.outputWidth to expectedPortrait.outputHeight, portrait)
            assertEquals(expectedLandscape.outputWidth to expectedLandscape.outputHeight, landscape)
            assertTrue(portrait.second > portrait.first)
            assertTrue(landscape.first > landscape.second)
            assertTrue(portrait.first.toLong() * portrait.second <= targetPixels)
            assertTrue(landscape.first.toLong() * landscape.second <= targetPixels)
        }
        assertNull(lunaDreamOutputDimensions("off", 16f / 9f))
    }

    @Test
    fun onlyLunaDream10And20SelectTheirModelResamplers() {
        assertEquals(JpegTileResampler.HQ_BICUBIC, lunaDreamTileResampler("luna10"))
        assertEquals(JpegTileResampler.LUNA_UP_LANCZOS3, lunaDreamTileResampler("luna20"))
        assertEquals(JpegTileResampler.BILINEAR, lunaDreamTileResampler("off"))
        assertEquals(JpegTileResampler.BILINEAR, lunaDreamTileResampler("luna25"))
        assertEquals("LunaDream 1.0", lunaDreamUpscaleEngineName("luna10"))
        assertEquals("LunaDream 2.0", lunaDreamUpscaleEngineName("luna20"))
    }

    @Test
    fun nativeTileModeIdsMatchTheJniEncoderContract() {
        assertEquals(0, JpegTileResampler.BILINEAR.nativeMode)
        assertEquals(1, JpegTileResampler.HQ_BICUBIC.nativeMode)
        assertEquals(2, JpegTileResampler.LUNA_UP_LANCZOS3.nativeMode)
    }
}
