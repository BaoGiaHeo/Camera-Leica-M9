package com.example.camui

/**
 * A photographed-content rectangle is needed only when a high-resolution model must prove
 * that the final 50/108MP target belongs to the photo and not to a watermark footer.
 * Ordinary captures are verified by the watermark marker and encoded pixel-region proof.
 */
internal fun isWatermarkFinalizationVerified(
    watermarkEnabled: Boolean,
    expectedMarker: String,
    actualMarker: String?,
    pixelVerified: Boolean,
    photoContentPixels: Long?,
    requirePhotoContentRect: Boolean
): Boolean {
    val markerMatches = actualMarker == expectedMarker
    val watermarkPixelsMatch = !watermarkEnabled || pixelVerified
    val photoRectangleMatches = !watermarkEnabled ||
        !requirePhotoContentRect ||
        (photoContentPixels ?: 0L) > 0L
    return markerMatches && watermarkPixelsMatch && photoRectangleMatches
}
