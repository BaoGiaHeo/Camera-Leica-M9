package com.example.camui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class LunaDream26BitmapProcessorTest {
    @Test
    fun nextBandRestoresTheLastHaloRowsBeforeTheBoundary() {
        assertEquals(236, lunaDreamTopHaloStartRowForNextBand(rowCount = 256, halo = 20))
        assertEquals(492, lunaDreamTopHaloStartRowForNextBand(rowCount = 512, halo = 20))
    }

    @Test
    fun nextBandHaloRejectsInvalidBounds() {
        assertThrows(IllegalArgumentException::class.java) {
            lunaDreamTopHaloStartRowForNextBand(rowCount = 16, halo = 20)
        }
    }
}
