package com.example.camui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PortraitModeEngineTest {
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
