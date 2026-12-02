package com.example.camui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PhotoOutputResolutionWatermarkTest {
    @Test
    fun verificationRectangleFollowsFullFrameResampling() {
        val description = "CAMERA=FUJIFILM\nFM-WM-RECT=10,20,30,40;BG=-1;BASE=AAAA\nFM-WM-PHOTO-RECT=5,5,95,85"
        val remapped = PhotoOutputResolution.remapWatermarkVerificationRect(
            description = description,
            cropLeft = 0,
            cropTop = 0,
            cropWidth = 100,
            cropHeight = 100,
            outputWidth = 200,
            outputHeight = 300
        )
        assertTrue(remapped.startsWith("CAMERA=FUJIFILM\n"))
        assertTrue(remapped.contains("FM-WM-RECT=20,60,60,120;BG=-1;BASE=AAAA"))
        assertTrue(remapped.contains("FM-WM-PHOTO-RECT=10,15,190,255"))
    }

    @Test
    fun verificationRectangleIsDiscardedWhenCropRemovesFooter() {
        val description = "FM-WM-RECT=10,90,30,100;BG=-1;BASE=AAAA"
        val remapped = PhotoOutputResolution.remapWatermarkVerificationRect(
            description = description, cropLeft = 0, cropTop = 0, cropWidth = 100,
            cropHeight = 80, outputWidth = 200, outputHeight = 160
        )
        assertEquals("", remapped)
    }
    @Test fun tileEncodeBudgetScalesWithOutputPixels() {
        assertEquals(30_000L, adaptiveJpegTileEncodeBudgetMs(50_000_000L))
        assertEquals(34_000L, adaptiveJpegTileEncodeBudgetMs(60_000_000L))
        assertEquals(60_000L, adaptiveJpegTileEncodeBudgetMs(108_000_000L))
        assertEquals(100_000L, adaptiveJpegTileEncodeBudgetMs(180_000_000L))
        assertEquals(120_000L, adaptiveJpegTileEncodeBudgetMs(250_000_000L))
    }
 
    @Test
    fun watermarkCanvasAddsOnlyThePixelAreaNeededToKeepThePhotoAtItsModelTarget() {
        assertEquals(
            55_000_000L,
            watermarkCanvasTargetPixels(
                requestedPhotoPixels = 50_000_000L,
                sourceCanvasPixels = 1_100_000L,
                sourcePhotoPixels = 1_000_000L
            )
        )
        assertEquals(
            180_000_000L,
            watermarkCanvasTargetPixels(
                requestedPhotoPixels = 180_000_000L,
                sourceCanvasPixels = 1_000_000L,
                sourcePhotoPixels = 1_000_000L
            )
        )
    }

    @Test
    fun bothLunaDreamTargetsPreservePhotoMegapixelsWithAndWithoutWatermarkAcrossRatios() {
        val targets = listOf(
            "LunaDream 1.0" to Tuning.LUNA_DREAM_10_MAX_OUTPUT_PIXELS,
            "LunaDream 2.0" to Tuning.LUNA_DREAM_20_MAX_OUTPUT_PIXELS
        )
        val heightOverWidthRatios = listOf(
            4f / 3f, 3f / 4f, 1f, 16f / 9f, 9f / 16f,
            21f / 9f, 9f / 21f, 65f / 24f, 24f / 65f
        )
        targets.forEach { (mode, targetPixels) ->
            val alignment = if (mode == "LunaDream 2.0") 16 else 1
            heightOverWidthRatios.forEach { ratio ->
                val noWatermark = PhotoOutputGeometry.calculate(
                    sourceWidth = 65_000,
                    sourceHeight = 65_000,
                    targetPixels = targetPixels,
                    targetHeightOverWidth = ratio,
                    dimensionAlignment = alignment
                )
                assertTrue("$mode no-watermark target exceeded for ratio=$ratio",
                    isWithinRequestedPixelTolerance(noWatermark.outputPixels, targetPixels, 1))

                // The photo uses 10/11 of a bordered canvas. The tile budget must scale
                // the entire frame up by the inverse content fraction so the photograph,
                // not just the decorative canvas, still reaches its model target.
                val canvasTarget = watermarkCanvasTargetPixels(
                    requestedPhotoPixels = targetPixels,
                    sourceCanvasPixels = 1_100_000L,
                    sourcePhotoPixels = 1_000_000L
                )!!
                val withWatermark = PhotoOutputGeometry.calculate(
                    sourceWidth = 65_000,
                    sourceHeight = 65_000,
                    targetPixels = canvasTarget,
                    targetHeightOverWidth = ratio,
                    dimensionAlignment = alignment
                )
                val actualPhotoPixels = (
                    withWatermark.outputPixels.toDouble() *
                        1_000_000.0 / 1_100_000.0
                    ).toLong()
                assertTrue("$mode watermark canvas target exceeded for ratio=$ratio",
                    withWatermark.outputPixels <= canvasTarget)
                assertTrue("$mode photo-content MP rejected for ratio=$ratio: $actualPhotoPixels",
                    isWithinRequestedPixelTolerance(actualPhotoPixels, targetPixels, 1))
            }
        }
    }

    @Test
    fun nativeTileTimingSeparatesResamplingFromJpegEncoding() {
        val parsed = parseNativeTileStageDurations(
            "TILE_TIMING;nangMs=1234;jpegMs=567"
        )
        assertEquals(NativeTileStageDurations(1234L, 567L), parsed)
        assertEquals(null, parseNativeTileStageDurations("JPEG_TILE_FAILED"))
        assertEquals(null, parseNativeTileStageDurations(null))
    }

    @Test
    fun anUnverifiedWatermarkPreflightCannotEnterTheTileExporter() {
        assertTrue(shouldProceedWithLunaDreamTileExport(
            tilePreflightRequired = false,
            preflightVerified = false
        ))
        assertTrue(shouldProceedWithLunaDreamTileExport(
            tilePreflightRequired = true,
            preflightVerified = true
        ))
        assertFalse(shouldProceedWithLunaDreamTileExport(
            tilePreflightRequired = true,
            preflightVerified = false
        ))
    }

    @Test
    fun photoContentRectangleIsRescaledAlongWithTheWatermarkCanvas() {
        val description = "FM-WM-PHOTO-RECT=5,5,95,85"
        val remapped = PhotoOutputResolution.remapWatermarkVerificationRect(
            description = description,
            cropLeft = 0,
            cropTop = 0,
            cropWidth = 100,
            cropHeight = 100,
            outputWidth = 200,
            outputHeight = 300
        )
        assertEquals("FM-WM-PHOTO-RECT=10,15,190,255", remapped)
    }

}
