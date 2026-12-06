package com.example.camui

/**
 * A pixel-count guard for modes that advertise a native megapixel target.
 * Resampling may change dimensions, but it cannot create new sensor detail.
 */
internal object NativePhotoResolutionPolicy {
    fun hasEnoughNativePhotoPixels(
        nativePhotoPixels: Long,
        requestedPhotoPixels: Long
    ): Boolean =
        nativePhotoPixels > 0L &&
            requestedPhotoPixels > 0L &&
            nativePhotoPixels >= requestedPhotoPixels
}
