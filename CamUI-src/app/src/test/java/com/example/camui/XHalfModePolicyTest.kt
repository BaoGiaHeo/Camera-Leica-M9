package com.example.camui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class XHalfModePolicyTest {
    @Test
    fun filterCatalogContainsOnlyUniqueFujifilmLooksAndOriginal() {
        val source = listOf(
            "None" to "Original",
            "provia" to "Provia",
            "velvia" to "Velvia",
            "classic_chrome" to "Classic Chrome",
            "portra_400" to "Portra 400",
            "leica_vivid" to "Leica Vivid",
            "provia" to "Provia duplicate"
        )

        val visible = XHalfModePolicy.visibleFilters(source)

        assertEquals("None", visible.first().first)
        assertEquals(visible.size, visible.distinctBy { it.first }.size)
        visible.drop(1).forEach { (id, name) ->
            assertTrue("$id / $name must be a Fujifilm look", XPro3ModePolicy.isFujifilmLook(id, name))
        }
        assertFalse(visible.any { it.first == "portra_400" || it.first == "leica_vivid" })
    }

    @Test
    fun filterCounterUsesTheSameUniqueCatalogForPositionAndTotal() {
        val items = listOf(
            "None" to "Original",
            "provia" to "Provia",
            "velvia" to "Velvia",
            "provia" to "Provia duplicate"
        )

        assertEquals(3, XHalfModePolicy.filterCount(items))
        assertEquals(1, XHalfModePolicy.filterPosition(items, "None"))
        assertEquals(2, XHalfModePolicy.filterPosition(items, "provia"))
        assertEquals(3, XHalfModePolicy.filterPosition(items, "velvia"))
        assertEquals(1, XHalfModePolicy.filterPosition(items, "missing"))
    }

    @Test
    fun computationalModesAreNotAvailableInXHalf() {
        assertFalse(XHalfModePolicy.allowsNovaOne())
        assertFalse(XHalfModePolicy.allowsNightShot())
    }

    @Test
    fun captureOrientationFollowsGripButPreviewAndHudStayLandscapeLocked() {
        val portraitGripFrameLandscape = XHalfModePolicy.frameIsLandscapeForPhysicalRotation(false)
        val landscapeGripFrameLandscape = XHalfModePolicy.frameIsLandscapeForPhysicalRotation(true)

        assertTrue(portraitGripFrameLandscape)
        assertFalse(landscapeGripFrameLandscape)

        // Portrait physical grip produces a landscape 4:3 still.
        assertEquals(3f / 4f, XHalfModePolicy.outputHeightOverWidth(portraitGripFrameLandscape), 0f)
        // Landscape physical grip produces a portrait 3:4 still.
        assertEquals(4f / 3f, XHalfModePolicy.outputHeightOverWidth(landscapeGripFrameLandscape), 0f)

        // The preview viewport never rotates with the sensor. Its UI frame is always 3:4
        // while the overall app and HUD stay in their fixed landscape window.
        assertEquals(3f / 4f, XHalfModePolicy.previewWidthOverHeight(portraitGripFrameLandscape), 0f)
        assertEquals(3f / 4f, XHalfModePolicy.previewWidthOverHeight(landscapeGripFrameLandscape), 0f)
    }

    @Test
    fun filmTimerCyclesThroughTheFourRequiredStates() {
        assertEquals(2, XHalfModePolicy.nextFilmTimerSeconds(0))
        assertEquals(5, XHalfModePolicy.nextFilmTimerSeconds(2))
        assertEquals(10, XHalfModePolicy.nextFilmTimerSeconds(5))
        assertEquals(0, XHalfModePolicy.nextFilmTimerSeconds(10))
    }

    @Test
    fun filmDistanceFeetAndLcdFormattingMatchTheReference() {
        assertEquals(listOf("0.3", "1", "10", "16"), XHalfModePolicy.FILM_FOCUS_FEET_LABELS)
        assertEquals("3000", XHalfModePolicy.formatRemainingFrames(3000))
        assertEquals("9.9K", XHalfModePolicy.formatRemainingFrames(10000))
        assertEquals("----", XHalfModePolicy.formatRemainingFrames(-1))
        assertEquals("00", XHalfModePolicy.formatFilmFrameCounter(0))
        assertEquals(318, XHalfModePolicy.remainingFilmFrames(0))
    }

    @Test
    fun filmModeDisablesManualSensorAdjustmentsWithoutChangingXHalfMode() {
        assertTrue(XHalfModePolicy.allowsManualExposureControls(false))
        assertFalse(XHalfModePolicy.allowsManualExposureControls(true))
    }

    @Test
    fun zoomIsFixedAtOneTimesRegardlessOfSavedCameraZoom() {
        assertEquals(XHalfModePolicy.LOCKED_ZOOM_RATIO, XHalfModePolicy.lockedZoomRatio(), 0f)
    }
}
