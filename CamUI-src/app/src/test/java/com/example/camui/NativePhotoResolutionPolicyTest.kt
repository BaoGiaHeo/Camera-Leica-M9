package com.example.camui

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NativePhotoResolutionPolicyTest {
    @Test
    fun rejectsUpscalingBelowTheAdvertisedNativePixelTarget() {
        assertFalse(
            NativePhotoResolutionPolicy.hasEnoughNativePhotoPixels(
                nativePhotoPixels = 12_500_000L,
                requestedPhotoPixels = 60_000_000L
            )
        )
        assertFalse(
            NativePhotoResolutionPolicy.hasEnoughNativePhotoPixels(
                nativePhotoPixels = 59_999_999L,
                requestedPhotoPixels = 60_000_000L
            )
        )
    }

    @Test
    fun acceptsSourceAtOrAboveTheAdvertisedNativePixelTarget() {
        assertTrue(
            NativePhotoResolutionPolicy.hasEnoughNativePhotoPixels(
                nativePhotoPixels = 60_000_000L,
                requestedPhotoPixels = 60_000_000L
            )
        )
        assertTrue(
            NativePhotoResolutionPolicy.hasEnoughNativePhotoPixels(
                nativePhotoPixels = 108_000_000L,
                requestedPhotoPixels = 60_000_000L
            )
        )
    }

    @Test
    fun rejectsInvalidPixelCounts() {
        assertFalse(NativePhotoResolutionPolicy.hasEnoughNativePhotoPixels(0L, 60_000_000L))
        assertFalse(NativePhotoResolutionPolicy.hasEnoughNativePhotoPixels(60_000_000L, 0L))
        assertFalse(NativePhotoResolutionPolicy.hasEnoughNativePhotoPixels(-1L, 60_000_000L))
    }
}
