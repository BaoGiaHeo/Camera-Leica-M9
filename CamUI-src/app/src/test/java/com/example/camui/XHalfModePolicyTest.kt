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
}
