package com.example.camui

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WatermarkFinalizationPolicyTest {
    @Test
    fun ordinaryWatermarkedPhotoNeedsMarkerAndPixelProofButNotPhotoMpRectangle() {
        assertTrue(
            isWatermarkFinalizationVerified(
                watermarkEnabled = true,
                expectedMarker = "FM-WM=1",
                actualMarker = "FM-WM=1",
                pixelVerified = true,
                photoContentPixels = null,
                requirePhotoContentRect = false
            )
        )
    }

    @Test
    fun highResolutionModelStillRequiresReadablePhotoContentRectangle() {
        assertFalse(
            isWatermarkFinalizationVerified(
                watermarkEnabled = true,
                expectedMarker = "FM-WM=1",
                actualMarker = "FM-WM=1",
                pixelVerified = true,
                photoContentPixels = null,
                requirePhotoContentRect = true
            )
        )
        assertTrue(
            isWatermarkFinalizationVerified(
                watermarkEnabled = true,
                expectedMarker = "FM-WM=1",
                actualMarker = "FM-WM=1",
                pixelVerified = true,
                photoContentPixels = 108_000_000L,
                requirePhotoContentRect = true
            )
        )
    }

    @Test
    fun wrongMarkerOrUnverifiedWatermarkPixelsAlwaysFails() {
        assertFalse(
            isWatermarkFinalizationVerified(
                watermarkEnabled = true,
                expectedMarker = "FM-WM=1",
                actualMarker = "FM-WM=0",
                pixelVerified = true,
                photoContentPixels = 10_000_000L,
                requirePhotoContentRect = false
            )
        )
        assertFalse(
            isWatermarkFinalizationVerified(
                watermarkEnabled = true,
                expectedMarker = "FM-WM=1",
                actualMarker = "FM-WM=1",
                pixelVerified = false,
                photoContentPixels = 10_000_000L,
                requirePhotoContentRect = false
            )
        )
    }

    @Test
    fun intentionalWatermarkSkipNeedsOnlyTheSkipMarker() {
        assertTrue(
            isWatermarkFinalizationVerified(
                watermarkEnabled = false,
                expectedMarker = "FM-WM=0",
                actualMarker = "FM-WM=0",
                pixelVerified = true,
                photoContentPixels = null,
                requirePhotoContentRect = true
            )
        )
    }
}
