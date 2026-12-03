package com.example.camui

/**
 * A photographed-content rectangle is needed only when a high-resolution model must prove
 * that the final 50/108MP target belongs to the photo and not to a watermark footer.
 * Ordinary captures are verified by the watermark marker and encoded pixel-region proof.
 */
/** These labels represent the unmodified camera rendering, not a film-look transform. */
internal fun isNeutralFilmLookPreset(preset: String?): Boolean {
    val value = preset?.trim().orEmpty()
    return value.isEmpty() ||
        value.equals("None", ignoreCase = true) ||
        value.equals("STD", ignoreCase = true) ||
        value.equals("Standard", ignoreCase = true)
}

/** A saved JPEG is successful only when every requested image transform was committed. */
internal fun isFinalPhotoOutputAccepted(
    watermarkVerified: Boolean,
    filterRequested: Boolean,
    filterCommitted: Boolean
): Boolean = watermarkVerified && (!filterRequested || filterCommitted)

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

/**
 * An already-finalized JPEG may be reused only when no new film-look pass is requested.
 * Marker/pixel proof is enough for ordinary photos; LunaDream/Night Shot also require
 * their content rectangle when the caller is enforcing the high-resolution MP target.
 */
internal fun canReuseExistingFinalizedPhoto(
    watermarkEnabled: Boolean,
    existingMarker: String?,
    watermarkPixelsVerified: Boolean,
    photoContentPixels: Long?,
    requirePhotoContentRect: Boolean,
    filterRequested: Boolean
): Boolean {
    if (filterRequested) return false
    if (!watermarkEnabled) return existingMarker == "FM-WM=0"
    return existingMarker == "FM-WM=1" &&
        watermarkPixelsVerified &&
        (!requirePhotoContentRect || (photoContentPixels ?: 0L) > 0L)
}
