package com.example.camui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CameraUiAdaptiveScalePolicyTest {
    @Test
    fun phoneLandscapeUsesOneScaleForGeometryButtonsAndTypography() {
        val scale = CameraUiAdaptiveScalePolicy.calculate(
            availableWidthDp = 900f,
            availableHeightDp = 412f,
            smallestScreenWidthDp = 412,
            densityDpi = 420,
            designWidthDp = 1846f,
            designHeightDp = 852f
        )
        assertEquals(412f / 852f, scale.geometryScale, 0.001f)
        assertEquals(scale.geometryScale, scale.typographyScale, 0.001f)
    }

    @Test
    fun compactHighDensityLandscapeDoesNotKeepTextLargerThanItsControls() {
        val scale = CameraUiAdaptiveScalePolicy.calculate(
            availableWidthDp = 520f,
            availableHeightDp = 230f,
            smallestScreenWidthDp = 350,
            densityDpi = 640,
            designWidthDp = 1536f,
            designHeightDp = 688f
        )
        assertEquals(230f / 688f, scale.geometryScale, 0.001f)
        assertEquals(scale.geometryScale, scale.typographyScale, 0.001f)
    }

    @Test
    fun largeLandscapeUsesUniformScaleWithoutUnboundedGrowth() {
        val scale = CameraUiAdaptiveScalePolicy.calculate(
            availableWidthDp = 1280f,
            availableHeightDp = 720f,
            smallestScreenWidthDp = 720,
            densityDpi = 560,
            designWidthDp = 1846f,
            designHeightDp = 852f
        )
        assertTrue(scale.geometryScale > 0.68f)
        assertEquals(scale.geometryScale, scale.typographyScale, 0.001f)
        assertTrue(scale.typographyScale <= 1.5f)
    }
}
