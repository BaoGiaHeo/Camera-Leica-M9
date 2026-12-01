package com.example.camui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.assertNull
import org.junit.Test

class LunaDreamOutputPolicyTest {
    @Test
    fun allLunaDreamModelsShareOneResolutionAndMegapixelSpecification() {
        assertEquals(LunaDreamOutputTarget(50_000_000L), lunaDreamOutputTarget("luna15"))
        assertEquals(LunaDreamOutputTarget(108_000_000L), lunaDreamOutputTarget("luna20"))
        assertEquals(LunaDreamOutputTarget(180_000_000L), lunaDreamOutputTarget("luna25"))
        assertEquals(LunaDreamOutputTarget(180_000_000L), lunaDreamOutputTarget("luna30"))
        assertNull(lunaDreamOutputTarget("off"))
    }

    @Test
    fun outputDimensionsMatchTheSelectedFrameRatioForEveryModel() {
        val modes = listOf(
            "luna15" to 50_000_000L,
            "luna20" to 108_000_000L,
            "luna25" to 180_000_000L,
            "luna30" to 180_000_000L
        )
        modes.forEach { (mode, targetPixels) ->
            val alignment = if (targetPixels >= 180_000_000L) 16 else 1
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
    fun lunaDream30RequestsAnExact180MegapixelOutputTarget() {
        assertEquals(180_000_000L, Tuning.LUNA_DREAM_30_MAX_OUTPUT_PIXELS)
        assertEquals(178_200_000L, Tuning.LUNA_DREAM_30_MIN_OUTPUT_PIXELS)
        assertEquals(Tuning.LUNA_DREAM_30_MAX_OUTPUT_PIXELS * 99L / 100L, Tuning.LUNA_DREAM_30_MIN_OUTPUT_PIXELS)
        assertTrue(isWithinRequestedPixelTolerance(178_200_000L, 180_000_000L))
        assertTrue(isWithinRequestedPixelTolerance(180_000_000L, 180_000_000L))
        assertTrue(!isWithinRequestedPixelTolerance(176_000_000L, 180_000_000L))
        assertTrue(!isWithinRequestedPixelTolerance(182_100_000L, 180_000_000L))
    }

    @Test
    fun lunaDream30UsesA180MegapixelTargetWithOnlyOnePercentAlignmentTolerance() {
        val target = lunaDreamOutputTarget("luna30")!!
        assertEquals(180_000_000L, target.targetPixels)
        assertEquals(Tuning.LUNA_DREAM_30_MAX_OUTPUT_PIXELS, target.targetPixels)
        assertEquals(178_200_000L, Tuning.LUNA_DREAM_30_MIN_OUTPUT_PIXELS)
        assertTrue(Tuning.LUNA_DREAM_30_MIN_OUTPUT_PIXELS < target.targetPixels)
        assertEquals(
            target.targetPixels * 99L / 100L,
            Tuning.LUNA_DREAM_30_MIN_OUTPUT_PIXELS
        )
    }

    @Test
    fun lunaDream20SelectsHQWhileLunaDream30SelectsLunaUp() {
        assertEquals(JpegTileResampler.BILINEAR, lunaDreamTileResampler("luna15"))
        assertEquals(JpegTileResampler.HQ_BICUBIC, lunaDreamTileResampler("luna20"))
        assertEquals(JpegTileResampler.LUNA_UP_LANCZOS2, lunaDreamTileResampler("luna30"))
    }

    @Test
    fun legacyModesDoNotAccidentallyReceiveTheNewUpscalers() {
        assertEquals(JpegTileResampler.BILINEAR, lunaDreamTileResampler("luna25"))
        assertEquals(JpegTileResampler.BILINEAR, lunaDreamTileResampler("off"))
        assertEquals("HQ", lunaDreamUpscaleEngineName("luna20"))
        assertEquals("Luna UP", lunaDreamUpscaleEngineName("luna30"))
        assertEquals("Legacy", lunaDreamUpscaleEngineName("luna15"))
    }

    @Test
    fun nativeTileModeIdsMatchTheJniEncoderContract() {
        assertEquals(0, JpegTileResampler.BILINEAR.nativeMode)
        assertEquals(1, JpegTileResampler.HQ_BICUBIC.nativeMode)
        assertEquals(2, JpegTileResampler.LUNA_UP_LANCZOS2.nativeMode)
    }

}
