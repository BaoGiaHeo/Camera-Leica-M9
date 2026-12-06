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
    fun xHalfFilmRollDisplaysExactlySixteenFujifilmLooks() {
        val source = buildList {
            add("None" to "Original")
            repeat(22) { index -> add("fuji_custom_$index" to "Fujifilm Look $index") }
            add("portra_400" to "Portra 400")
            add("leica_vivid" to "Leica Vivid")
        }
        val visible = XHalfModePolicy.visibleFilters(source)
        assertEquals("None", visible.first().first)
        assertEquals(16, visible.drop(1).size)
        assertTrue(visible.drop(1).all { (id, name) -> XPro3ModePolicy.isFujifilmLook(id, name) })
    }

    @Test
    fun computationalModesAreNotAvailableInXHalf() {
        assertFalse(XHalfModePolicy.allowsNovaOne())
        assertFalse(XHalfModePolicy.allowsNightShot())
    }

    @Test
    fun photoAndPreviewFrameArePortraitThreeByFourInsideLandscapeUi() {
        assertEquals(4f / 3f, XHalfModePolicy.OUTPUT_HEIGHT_OVER_WIDTH, 0f)
        assertEquals(3f / 4f, XHalfModePolicy.PREVIEW_WIDTH_OVER_HEIGHT, 0f)
    }

    @Test
    fun zoomIsFixedAtOneTimesRegardlessOfSavedCameraZoom() {
        assertEquals(XHalfModePolicy.LOCKED_ZOOM_RATIO, XHalfModePolicy.lockedZoomRatio(), 0f)
    }

    @Test
    fun xHalfFilmTimerCyclesOffTwoFiveTenAndBackToOff() {
        assertEquals(2, XHalfModePolicy.nextFilmTimerSeconds(0))
        assertEquals(5, XHalfModePolicy.nextFilmTimerSeconds(2))
        assertEquals(10, XHalfModePolicy.nextFilmTimerSeconds(5))
        assertEquals(0, XHalfModePolicy.nextFilmTimerSeconds(10))
    }

    @Test
    fun focusDistanceStopsMapThroughCamera2DioptersAndClampToLensRange() {
        assertEquals(1f, XHalfModePolicy.focusFractionForDistance(0.1f, 10f), 0f)
        assertEquals(0.5f, XHalfModePolicy.focusFractionForDistance(0.2f, 10f), 0f)
        assertEquals(1f, XHalfModePolicy.focusFractionForDistance(0.1f, 2f), 0f)
        assertEquals(0f, XHalfModePolicy.focusFractionForDistance(5f, 0f), 0f)
        assertEquals(0f, XHalfModePolicy.focusFractionForDistance(0.1f, 0f), 0f)
    }

    @Test
    fun filmMeterAndFeetStopLabelsStayPaired() {
        assertEquals(listOf(0.1f, 0.3f, 3f, 5f), XHalfModePolicy.FILM_FOCUS_METERS)
        assertEquals(listOf("0.3", "1", "10", "16"), XHalfModePolicy.FILM_FOCUS_FEET_LABELS)
    }

    @Test
    fun lcdFrameCountFitsAndCapsLargeStorageValues() {
        assertEquals("00", XHalfModePolicy.formatFilmFrameCounter(0))
        assertEquals("09", XHalfModePolicy.formatFilmFrameCounter(9))
        assertEquals("318", XHalfModePolicy.formatRemainingFrames(318))
        assertEquals("9.9K", XHalfModePolicy.formatRemainingFrames(10_000))
        assertEquals("----", XHalfModePolicy.formatRemainingFrames(-1))
        assertEquals(318, XHalfModePolicy.remainingFilmFrames(0))
        assertEquals(317, XHalfModePolicy.remainingFilmFrames(1))
        assertEquals(0, XHalfModePolicy.remainingFilmFrames(400))
    }
}
