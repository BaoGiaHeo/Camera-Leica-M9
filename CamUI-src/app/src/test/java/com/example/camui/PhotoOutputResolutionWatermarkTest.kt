package com.example.camui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PhotoOutputResolutionWatermarkTest {
    @Test
    fun verificationRectangleFollowsFullFrameResampling() {
        val description = "CAMERA=FUJIFILM\\nFM-WM-RECT=10,20,30,40;BG=-1;BASE=AAAA"
        val remapped = PhotoOutputResolution.remapWatermarkVerificationRect(
            description = description,
            cropLeft = 0,
            cropTop = 0,
            cropWidth = 100,
            cropHeight = 100,
            outputWidth = 200,
            outputHeight = 300
        )
        assertTrue(remapped.startsWith("CAMERA=FUJIFILM\\n"))
        assertTrue(remapped.contains("FM-WM-RECT=20,60,60,120;BG=-1;BASE=AAAA"))
    }

    @Test
    fun verificationRectangleIsDiscardedWhenCropRemovesFooter() {
        val description = "FM-WM-RECT=10,90,30,100;BG=-1;BASE=AAAA"
        val remapped = PhotoOutputResolution.remapWatermarkVerificationRect(
            description = description,
            cropLeft = 0,
            cropTop = 0,
            cropWidth = 100,
            cropHeight = 80,
            outputWidth = 200,
            outputHeight = 160
        )
        assertEquals("", remapped)
    }
}
