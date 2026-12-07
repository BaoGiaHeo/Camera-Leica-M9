package com.example.camui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WatermarkGeometryPolicyTest {
    @Test
    fun footerHeightsUseSpecifiedOneTwoAndThreeRowFractions() {
        assertEquals(0.075f, watermarkFooterFractionForRows(1), 0.0001f)
        assertEquals(0.095f, watermarkFooterFractionForRows(2), 0.0001f)
        assertEquals(0.11f, watermarkFooterFractionForRows(3), 0.0001f)
        assertEquals(0.11f, watermarkFooterFractionForRows(4), 0.0001f)
    }

    @Test
    fun logoSizesUseSpecifiedShortSideFractions() {
        assertEquals(0.020f, watermarkLogoHeightFraction("S"), 0.0001f)
        assertEquals(0.026f, watermarkLogoHeightFraction("M"), 0.0001f)
        assertEquals(0.034f, watermarkLogoHeightFraction("L"), 0.0001f)
        assertEquals(0.026f, watermarkLogoHeightFraction(null), 0.0001f)
    }

    @Test
    fun autoStyleChoosesLightPlateForDarkImagesAndDarkPlateForBrightImages() {
        assertTrue(watermarkAutoUsesLightPlate(0.1f))
        assertTrue(watermarkAutoUsesLightPlate(0.5f))
        assertFalse(watermarkAutoUsesLightPlate(0.8f))
    }

    @Test
    fun nonFiniteLuminanceUsesDarkPlateFallback() {
        assertFalse(watermarkAutoUsesLightPlate(Float.NaN))
        assertFalse(watermarkAutoUsesLightPlate(Float.POSITIVE_INFINITY))
    }

    @Test
    fun filmFrameWatermarkPreservesNativePhotoPixelsAndAddsOnlyFrameAndFooter() {
        val metadata = WatermarkPhotoMetadata(
            cameraName = "SM-S918B",
            focal35mm = "24mm",
            aperture = "f/1.8",
            shutter = "1/120s",
            iso = "ISO 100"
        )
        val settings = WatermarkLayoutSettings(layout = WatermarkLayoutType.FILM_FRAME)
        val geometry = WatermarkGeometry.build(4000, 3000, settings, metadata)
        assertEquals(4000f, geometry.photoRect.width, 0.001f)
        assertEquals(3000f, geometry.photoRect.height, 0.001f)
        assertTrue(geometry.canvasWidth > 4000)
        assertTrue(geometry.canvasHeight > 3000)
        assertEquals(
            WatermarkLayoutType.FILM_FRAME,
            WatermarkLayoutType.fromPreference(WatermarkLayoutType.preferenceValue(WatermarkLayoutType.FILM_FRAME))
        )
    }

    @Test
    fun captionBrandGroupKeepsShotOnModelAndFujifilmLogoCenteredTogether() {
        val layout = watermarkCaptionBrandLayout(
            canvasWidth = 1_600f,
            labelWidth = 126f,
            modelWidth = 212f,
            logoWidth = 168f,
            textSize = 40f
        )
        assertEquals(800f, (layout.left + layout.left + layout.groupWidth) * 0.5f, 0.001f)
        assertEquals(layout.modelRight + 6.4f, layout.logoLeft, 0.001f)
        assertEquals(168f, layout.logoRight - layout.logoLeft, 0.001f)
        assertTrue(layout.left < layout.labelRight)
        assertTrue(layout.modelRight < layout.logoLeft)
    }

    @Test
    fun fujiWatermarkUsesOrientationAwareMarkAndMetadataForFourThreeAndThreeFour() {
        val metadata = WatermarkPhotoMetadata(
            cameraName = "X-T5",
            focal35mm = "23mm",
            aperture = "f/2.8",
            shutter = "1/125s",
            iso = "ISO 200"
        )
        val settings = WatermarkLayoutSettings(layout = WatermarkLayoutType.BAR)

        val landscape = WatermarkGeometry.build(4000, 3000, settings, metadata)
        val landscapeLogo = requireNotNull(landscape.logoRect)
        val landscapeText = requireNotNull(landscape.metadataRect)
        assertEquals(0.030f, landscapeLogo.height / 3000f, 0.0001f)
        assertEquals(0.42f, landscapeText.left / 4000f, 0.0001f)
        assertTrue(landscapeText.width > 2000f)
        assertTrue(landscapeLogo.right < landscapeText.left)

        val portrait = WatermarkGeometry.build(3000, 4000, settings, metadata)
        val portraitLogo = requireNotNull(portrait.logoRect)
        val portraitText = requireNotNull(portrait.metadataRect)
        assertEquals(0.024f, portraitLogo.height / 3000f, 0.0001f)
        assertEquals(0.30f, portraitText.left / 3000f, 0.0001f)
        assertTrue(portraitText.width > 1800f)
        assertTrue(portraitLogo.right < portraitText.left)
        assertEquals(4f / 3f, landscape.photoRect.width / landscape.photoRect.height, 0.0001f)
        assertEquals(3f / 4f, portrait.photoRect.width / portrait.photoRect.height, 0.0001f)
    }

    @Test
    fun fujiWatermarkModelLabelNeverRepeatsMakerWordmark() {
        assertEquals("X-T5", fujiWatermarkCameraModelLabel("FUJIFILM X-T5"))
        assertEquals("X100V", fujiWatermarkCameraModelLabel("Fujifilm-X100V"))
        assertEquals("SM-S918B", fujiWatermarkCameraModelLabel("SM-S918B"))
        assertEquals("CAMERA", fujiWatermarkCameraModelLabel("  "))
    }

}
