package com.example.camui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LunaDreamDetailPolicyTest {
    @Test
    fun flatAreasReceiveNoSyntheticDetailCorrection() {
        assertEquals(
            0f,
            lunaDreamFineTextureCorrection(
                centerLuma = 128f,
                crossMean = 128f,
                diagonalMean = 128f,
                localMin = 128f,
                localMax = 128f,
                strength = lunaDreamFineTextureStrength(enhancedProfile = true)
            ),
            0.0001f
        )
    }

    @Test
    fun subtleDirectionalTextureGetsARealButSmallCorrection() {
        val correction = lunaDreamFineTextureCorrection(
            centerLuma = 116f,
            crossMean = 114f,
            diagonalMean = 113f,
            localMin = 112f,
            localMax = 118f,
            strength = lunaDreamFineTextureStrength(enhancedProfile = true)
        )
        assertTrue(correction > 0.25f)
        assertTrue(correction < 1f)
    }

    @Test
    fun correctionNeverExceedsTheConfiguredMicroDetailLimit() {
        val correction = lunaDreamFineTextureCorrection(
            centerLuma = 150f,
            crossMean = 100f,
            diagonalMean = 105f,
            localMin = 98f,
            localMax = 153f,
            strength = lunaDreamFineTextureStrength(enhancedProfile = true)
        )
        assertTrue(correction in -3.5f..3.5f)
    }

    @Test
    fun clipsAndInvalidInputsDoNotReceiveTextureBoost() {
        assertEquals(
            0f,
            lunaDreamFineTextureCorrection(250f, 245f, 244f, 240f, 255f, 0.18f),
            0.0001f
        )
        assertEquals(
            0f,
            lunaDreamFineTextureCorrection(Float.NaN, 100f, 100f, 99f, 101f, 0.18f),
            0.0001f
        )
    }

    @Test
    fun enhancedMicroTextureProfileIsBoundedForLunaDream20() {
        assertEquals(0.18f, lunaDreamFineTextureStrength(enhancedProfile = true), 0.0001f)
        assertEquals(0.08f, lunaDreamFineTextureStrength(enhancedProfile = false), 0.0001f)
    }

    @Test
    fun currentAndLegacyIdsResolveToTheTwoBoundedTextureProfiles() {
        assertEquals(0.08f, lunaDreamFineTextureStrength("luna10")!!, 0.0001f)
        assertEquals(0.08f, lunaDreamFineTextureStrength("luna15")!!, 0.0001f)
        assertEquals(0.18f, lunaDreamFineTextureStrength("luna20")!!, 0.0001f)
        assertEquals(0.18f, lunaDreamFineTextureStrength("luna25")!!, 0.0001f)
        assertEquals(0.18f, lunaDreamFineTextureStrength("luna30")!!, 0.0001f)
        org.junit.Assert.assertNull(lunaDreamFineTextureStrength("off"))
    }
}
