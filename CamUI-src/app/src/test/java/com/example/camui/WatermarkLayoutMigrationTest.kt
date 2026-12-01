package com.example.camui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WatermarkLayoutMigrationTest {
    @Test
    fun exposesTheNewModernLayoutAlongsideLegacyTemplates() {
        assertEquals(
            setOf("A", "B", "D", "E", "F", "G", "H", "I", "J"),
            WatermarkLayoutType.values().map { it.id }.toSet()
        )
        assertEquals(9, WatermarkLayoutType.values().size)
        assertEquals(WatermarkLayoutType.MODERN, WatermarkLayoutType.fromPreference(null))
        assertEquals(WatermarkLayoutType.MODERN, WatermarkLayoutType.fromPreference("bar"))
        assertEquals(WatermarkLayoutType.MODERN, WatermarkLayoutType.fromPreference("modern"))
        assertEquals("modern", WatermarkLayoutType.preferenceValue(WatermarkLayoutType.MODERN))
        assertFalse(WatermarkLayoutType.values().any { it.name == "CARD" })
    }

    @Test
    fun legacyCardPreferenceMigratesToDotLight() {
        assertEquals(WatermarkLayoutType.DOT_LIGHT, WatermarkLayoutType.fromPreference("card"))
        assertEquals(WatermarkLayoutType.DOT_LIGHT, WatermarkLayoutType.fromPreference("CARD"))
        assertEquals("dot_light", WatermarkLayoutType.preferenceValue(WatermarkLayoutType.DOT_LIGHT))
    }

    @Test
    fun everyLayoutPreservesOriginalPhotoPixelDimensions() {
        val metadata = WatermarkPhotoMetadata(
            cameraName = "Camera X", focal35mm = "33mm",
            aperture = "f/1.4", shutter = "1/100s", iso = "ISO 100"
        )
        WatermarkLayoutType.values().forEach { style ->
            val geometry = WatermarkGeometry.build(
                1920, 1280, WatermarkLayoutSettings(layout = style), metadata
            )
            assertEquals(style, geometry.layout)
            assertEquals(1920f, geometry.photoRect.width, 0.001f)
            assertEquals(1280f, geometry.photoRect.height, 0.001f)
            assertTrue(geometry.canvasWidth >= 1920)
            assertTrue(geometry.canvasHeight >= 1280)
            assertTrue(geometry.footerRect != null)
        }
    }

    @Test
    fun modernTemplateAddsAnInsetFrameAndSeparateFooterWithoutResizingThePhoto() {
        val geometry = WatermarkGeometry.build(
            1920, 1280,
            WatermarkLayoutSettings(layout = WatermarkLayoutType.MODERN),
            WatermarkPhotoMetadata(cameraName = "FUJIFILM X-Pro 3", focal35mm = "23mm")
        )
        assertEquals(1920f, geometry.photoRect.width, 0.001f)
        assertEquals(1280f, geometry.photoRect.height, 0.001f)
        assertTrue(geometry.photoRect.left > 0f)
        assertTrue(geometry.photoRect.top > 0f)
        assertTrue(geometry.footerRect!!.top > geometry.photoRect.bottom)
        assertTrue(geometry.logoRect != null)
        assertTrue(geometry.metadataRect != null)
    }

    @Test
    fun dotStylesUseTheRequestedShortSideFooterFraction() {
        val metadata = WatermarkPhotoMetadata(cameraName = "Camera X")
        val light = WatermarkGeometry.build(1920, 1280, WatermarkLayoutSettings(layout = WatermarkLayoutType.DOT_LIGHT), metadata)
        val dark = WatermarkGeometry.build(1920, 1280, WatermarkLayoutSettings(layout = WatermarkLayoutType.DOT_DARK), metadata)
        assertEquals(1280f * 0.176f, light.footerRect!!.height, 1.1f)
        assertEquals(light.footerRect!!.height, dark.footerRect!!.height, 0.001f)
    }

    @Test
    fun watermarkVerificationBackgroundMatchesTheRendererFillForLightAndDarkStyles() {
        val dark = 0xFF0F0F12.toInt()
        val pureBlack = 0xFF000000.toInt()
        val white = 0xFFFFFFFF.toInt()

        // BAR's inverted footer is drawn with Color.BLACK, not the renderer's dark canvas gray.
        assertEquals(
            pureBlack,
            watermarkVerificationBackgroundColor(WatermarkLayoutType.BAR, invert = true)
        )
        assertEquals(
            white,
            watermarkVerificationBackgroundColor(WatermarkLayoutType.BAR, invert = false)
        )
        assertEquals(dark, watermarkVerificationBackgroundColor(WatermarkLayoutType.MODERN, invert = true))
        assertEquals(white, watermarkVerificationBackgroundColor(WatermarkLayoutType.MODERN, invert = false))
        assertEquals(
            dark,
            watermarkVerificationBackgroundColor(WatermarkLayoutType.CAPTION, invert = true)
        )
        assertEquals(
            dark,
            watermarkVerificationBackgroundColor(WatermarkLayoutType.DOT_DARK, invert = false)
        )
        assertEquals(
            white,
            watermarkVerificationBackgroundColor(WatermarkLayoutType.DOT_LIGHT, invert = false)
        )
    }

    @Test
    fun watermarkStyleMigrationPreservesLegacyPolarityUntilTheNewUiIsSaved() {
        assertTrue(resolveWatermarkAppearanceInvert("White", legacyInvert = true, appearanceMappingEnabled = false))
        assertFalse(resolveWatermarkAppearanceInvert("Black", legacyInvert = false, appearanceMappingEnabled = false))
        assertFalse(resolveWatermarkAppearanceInvert("White", legacyInvert = true, appearanceMappingEnabled = true))
        assertTrue(resolveWatermarkAppearanceInvert("Black", legacyInvert = false, appearanceMappingEnabled = true))
        assertTrue(resolveWatermarkAppearanceInvert("Auto", legacyInvert = true, appearanceMappingEnabled = true))
        assertTrue(resolveWatermarkAppearanceInvert("LiquidGlass", legacyInvert = true, appearanceMappingEnabled = true))
    }

    @Test
    fun sizeSettingMovesInFivePercentStepsAndClampsAtTwoSteps() {
        assertEquals(0.90f, WatermarkLayoutSettings(sizeStep = -2).sizeScale, 0.0001f)
        assertEquals(1.00f, WatermarkLayoutSettings(sizeStep = 0).sizeScale, 0.0001f)
        assertEquals(1.10f, WatermarkLayoutSettings(sizeStep = 2).sizeScale, 0.0001f)
        assertEquals(1.10f, WatermarkLayoutSettings(sizeStep = 9).sizeScale, 0.0001f)
    }
}
