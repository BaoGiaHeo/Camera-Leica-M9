package com.example.camui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PortraitModeEngineTest {
    @Test fun bokehSliderMapsPreciselyAcrossFStopRange() {
        assertEquals(0.95f, PortraitModeMath.fStopFromSliderFraction(0f), 0.0001f)
        assertEquals(3.9f, PortraitModeMath.fStopFromSliderFraction(0.5f), 0.0001f)
        assertEquals(16.0f, PortraitModeMath.fStopFromSliderFraction(1f), 0.0001f)
        assertEquals(0.95f, PortraitModeMath.fStopFromSliderFraction(-1f), 0.0001f)
        assertEquals(16.0f, PortraitModeMath.fStopFromSliderFraction(2f), 0.0001f)
        assertEquals(0f, PortraitModeMath.sliderFractionFromFStop(0.95f), 0.0001f)
        assertEquals(0.5f, PortraitModeMath.sliderFractionFromFStop(3.9f), 0.002f)
        assertEquals(1f, PortraitModeMath.sliderFractionFromFStop(16.0f), 0.0001f)
        assertEquals("F/0.95", PortraitModeMath.formatFStop(0.95f))
        assertEquals("F/16.0", PortraitModeMath.formatFStop(16.0f))
        assertEquals(1f, PortraitModeMath.blurStrengthFromFStop(0.95f), 0.0001f)
        assertEquals(0f, PortraitModeMath.blurStrengthFromFStop(16.0f), 0.0001f)
    }
    @Test fun foregroundMaskHasSoftTransitionAtSubjectEdges() {
        assertEquals(0f, PortraitModeMath.foregroundOpacity(0f), 0.0001f)
        assertEquals(0f, PortraitModeMath.foregroundOpacity(0.30f), 0.0001f)
        assertEquals(0.5f, PortraitModeMath.foregroundOpacity(0.53f), 0.01f)
        assertEquals(1f, PortraitModeMath.foregroundOpacity(0.76f), 0.0001f)
        assertEquals(1f, PortraitModeMath.foregroundOpacity(1f), 0.0001f)
    }

    @Test fun portraitRequiresOneOrdinaryJpegCapture() {
        assertTrue(eligible())
        assertFalse(eligible(raw = true))
        assertFalse(eligible(ultraHdr = true))
        assertFalse(eligible(livePhoto = true))
        assertFalse(eligible(burst = true))
        assertFalse(eligible(bracketing = true))
        assertFalse(eligible(lunaDream = true))
        assertFalse(eligible(nightShot = true))
        assertFalse(eligible(requested = false))
    }

    private fun eligible(
        requested: Boolean = true,
        raw: Boolean = false,
        ultraHdr: Boolean = false,
        livePhoto: Boolean = false,
        burst: Boolean = false,
        bracketing: Boolean = false,
        lunaDream: Boolean = false,
        nightShot: Boolean = false
    ) = PortraitModeMath.isCaptureEligible(
        requested, raw, ultraHdr, livePhoto, burst, bracketing, lunaDream, nightShot
    )
}
