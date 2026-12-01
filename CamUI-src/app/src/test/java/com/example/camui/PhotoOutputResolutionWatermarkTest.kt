package com.example.camui

import org.junit.Assert.assertEquals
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
