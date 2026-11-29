package com.example.camui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PreviewFpsPolicyTest {
    @Test
    fun fixedTargetsNeverSelectSixtyFps() {
        val ranges = listOf(
            PreviewFpsRange(15, 30),
            PreviewFpsRange(30, 30),
            PreviewFpsRange(24, 60),
            PreviewFpsRange(60, 60)
        )
        assertEquals(PreviewFpsRange(30, 30), selectPreviewFpsRange("30", ranges).range)
        assertEquals(30, selectPreviewFpsRange("30", ranges).targetFps)
        // A saved legacy "60" preference is safely normalized to 30.
        assertEquals(PreviewFpsRange(30, 30), selectPreviewFpsRange("60", ranges).range)
        assertEquals(30, selectPreviewFpsRange("60", ranges).targetFps)
        assertTrue(selectPreviewFpsRange("24", ranges).range != null)
    }

    @Test
    fun fixedThirtyFallsBackToTwentyFourWhenNeeded() {
        val selection = selectPreviewFpsRange(
            "30",
            listOf(PreviewFpsRange(15, 24), PreviewFpsRange(24, 24))
        )
        assertEquals(PreviewFpsRange(24, 24), selection.range)
        assertEquals(24, selection.targetFps)
        assertTrue(selection.fellBack)
    }

    @Test
    fun autoUsesOnlyAnAeRangeCappedAtThirty() {
        val selection = selectPreviewFpsRange(
            "AUTO",
            listOf(PreviewFpsRange(15, 30), PreviewFpsRange(24, 60), PreviewFpsRange(30, 60))
        )
        assertEquals(PreviewFpsRange(15, 30), selection.range)
        assertEquals(null, selection.targetFps)
        assertFalse(selection.fellBack)
    }

    @Test
    fun supportedModesNeverAdvertiseSixtyEvenWhenCameraCanReachIt() {
        val ranges = listOf(PreviewFpsRange(15, 30), PreviewFpsRange(24, 60), PreviewFpsRange(60, 60))
        assertEquals(
            listOf("30", "24", "AUTO"),
            supportedPreviewFpsModes(ranges, listOf(16_666_666L))
        )
        assertEquals(
            listOf("30", "24", "AUTO"),
            supportedPreviewFpsModes(ranges, listOf(33_333_333L))
        )
        assertEquals(
            listOf("24"),
            supportedPreviewFpsModes(ranges, listOf(41_666_666L))
        )
        assertEquals("30", highestSupportedPreviewFpsMode(listOf("30", "24", "AUTO")))
    }

    @Test
    fun emptyCapabilityListDoesNotInventARequest() {
        val selection = selectPreviewFpsRange("30", emptyList())
        assertEquals(null, selection.range)
        assertEquals(null, selection.targetFps)
        assertTrue(selection.fellBack)
    }
}
