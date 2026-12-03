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
        assertTrue(
            canReuseExistingFinalizedPhoto(
                watermarkEnabled = true,
                existingMarker = "FM-WM=1",
                watermarkPixelsVerified = true,
                photoContentPixels = null,
                requirePhotoContentRect = false,
                filterRequested = false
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
        assertFalse(
            canReuseExistingFinalizedPhoto(
                watermarkEnabled = true,
                existingMarker = "FM-WM=1",
                watermarkPixelsVerified = true,
                photoContentPixels = null,
                requirePhotoContentRect = true,
                filterRequested = false
            )
        )
        assertTrue(
            canReuseExistingFinalizedPhoto(
                watermarkEnabled = true,
                existingMarker = "FM-WM=1",
                watermarkPixelsVerified = true,
                photoContentPixels = 108_000_000L,
                requirePhotoContentRect = true,
                filterRequested = false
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
            canReuseExistingFinalizedPhoto(
                watermarkEnabled = true,
                existingMarker = "FM-WM=1",
                watermarkPixelsVerified = false,
                photoContentPixels = 10_000_000L,
                requirePhotoContentRect = false,
                filterRequested = false
            )
        )
    }

    @Test
    fun selectingANewFilmLookNeverReusesTheOldWatermarkedOrUnwatermarkedJpeg() {
        assertFalse(
            canReuseExistingFinalizedPhoto(
                watermarkEnabled = true,
                existingMarker = "FM-WM=1",
                watermarkPixelsVerified = true,
                photoContentPixels = null,
                requirePhotoContentRect = false,
                filterRequested = true
            )
        )
        assertFalse(
            canReuseExistingFinalizedPhoto(
                watermarkEnabled = false,
                existingMarker = "FM-WM=0",
                watermarkPixelsVerified = false,
                photoContentPixels = null,
                requirePhotoContentRect = false,
                filterRequested = true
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
        assertTrue(
            canReuseExistingFinalizedPhoto(
                watermarkEnabled = false,
                existingMarker = "FM-WM=0",
                watermarkPixelsVerified = false,
                photoContentPixels = null,
                requirePhotoContentRect = true,
                filterRequested = false
            )
        )
    }

    @Test
    fun noneStdAndStandardAreNeutralFilmLookPresets() {
        assertTrue(isNeutralFilmLookPreset(null))
        assertTrue(isNeutralFilmLookPreset(""))
        assertTrue(isNeutralFilmLookPreset("None"))
        assertTrue(isNeutralFilmLookPreset("STD"))
        assertTrue(isNeutralFilmLookPreset("Standard"))
        assertFalse(isNeutralFilmLookPreset("Classic Chrome"))
    }

    @Test
    fun requestedFilterMustBeCommittedBeforeOutputCanBeAccepted() {
        assertTrue(isFinalPhotoOutputAccepted(true, filterRequested = false, filterCommitted = false))
        assertTrue(isFinalPhotoOutputAccepted(true, filterRequested = true, filterCommitted = true))
        assertFalse(isFinalPhotoOutputAccepted(true, filterRequested = true, filterCommitted = false))
        assertFalse(isFinalPhotoOutputAccepted(false, filterRequested = false, filterCommitted = true))
    }
}
