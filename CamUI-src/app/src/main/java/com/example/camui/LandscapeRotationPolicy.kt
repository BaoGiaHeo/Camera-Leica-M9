package com.example.camui

import android.view.Surface

/**
 * Maps all four physical handset quadrants to CameraX target rotations.
 * OrientationEventListener degrees are clockwise from the natural portrait posture.
 */
internal object DeviceRotationPolicy {
    fun isLandscapeCaptureRotation(rotation: Int): Boolean =
        rotation == Surface.ROTATION_90 || rotation == Surface.ROTATION_270
    fun rotationCandidate(filteredDegrees: Float): Int {
        val degrees = ((filteredDegrees % 360f) + 360f) % 360f
        return when {
            degrees >= 315f || degrees < 45f -> Surface.ROTATION_0
            degrees < 135f -> Surface.ROTATION_270
            degrees < 225f -> Surface.ROTATION_180
            else -> Surface.ROTATION_90
        }
    }
}
internal enum class CaptureOrientationSource {
    METADATA,
    CAMERAX,
    RAW_PIXELS
}

internal object CaptureOrientationPolicy {
    private fun matchesExpectedAspect(error: Float, tolerance: Float): Boolean =
        error.isFinite() && error >= 0f && error <= tolerance

    /**
     * Verify orientation class rather than one exact sensor aspect ratio.
     * Tele modules and some OEM crops can legitimately produce 16:9, 3:2 or wider
     * JPEGs while remaining correctly landscape/portrait. Their native ratio must
     * be preserved; only a 90/270-degree axis swap is an orientation failure.
     */
    private fun matchesPixelOrientation(
        width: Int,
        height: Int,
        expectedWidthOverHeight: Float
    ): Boolean {
        if (width <= 0 || height <= 0 ||
            !expectedWidthOverHeight.isFinite() || expectedWidthOverHeight <= 0f
        ) return false
        if (width == height) return false
        return (width > height) == (expectedWidthOverHeight > 1f)
    }

    fun shouldUseCameraXRotationWhenMetadataNeutral(
        forceCameraXWhenMetadataNeutral: Boolean,
        hasExifTransform: Boolean,
        mediaStoreDegrees: Int,
        cameraXDegrees: Int,
        cameraXAspectError: Float,
        rawAspectError: Float,
        aspectTolerance: Float = 0.06f
    ): Boolean {
        val mediaRotation = ((mediaStoreDegrees % 360) + 360) % 360
        val cameraRotation = ((cameraXDegrees % 360) + 360) % 360
        // CameraX/HAL implementations differ: some rotate JPEG pixels and neutralize
        // EXIF, while others leave sensor-oriented pixels for CameraX's rotation hint.
        // Pixel aspect can disambiguate 90/270 degree rotations because they swap axes.
        // It cannot disambiguate 180 degrees, whose dimensions are unchanged; retain the
        // CameraX rotation fallback for that case to avoid saving upside-down reverse-grip shots.
        val rotationSwapsAxes = cameraRotation == 90 || cameraRotation == 270
        val rawPortraitOrLandscapeAlreadyMatches =
            rotationSwapsAxes && matchesExpectedAspect(rawAspectError, aspectTolerance)
        return forceCameraXWhenMetadataNeutral &&
            !hasExifTransform &&
            mediaRotation == 0 &&
            cameraRotation != 0 &&
            !rawPortraitOrLandscapeAlreadyMatches &&
            matchesExpectedAspect(cameraXAspectError, aspectTolerance)
    }

    /**
     * A successful orientation-normalization stage must prove both pixel geometry and
     * neutral EXIF. Writing ORIENTATION_NORMAL alone is not proof that the pixels are upright.
     */
    fun isVerifiedUprightOutput(
        width: Int,
        height: Int,
        orientationIsNormal: Boolean,
        expectedWidthOverHeight: Float,
        aspectTolerance: Float = 0.06f
    ): Boolean {
        if (!orientationIsNormal) return false
        // Do not require a telephoto sensor to have the same 4:3 crop as the main lens.
        // Preserve its native pixel ratio and verify only that the stored pixel axes
        // agree with the expected physical landscape/portrait orientation.
        return matchesPixelOrientation(width, height, expectedWidthOverHeight)
    }

    fun chooseSource(
        metadataAvailable: Boolean,
        metadataAspectError: Float,
        preferCameraXWhenMetadataNeutral: Boolean,
        cameraXAspectError: Float,
        rawAspectError: Float,
        aspectTolerance: Float = 0.06f
    ): CaptureOrientationSource {
        if (metadataAvailable && matchesExpectedAspect(metadataAspectError, aspectTolerance)) {
            return CaptureOrientationSource.METADATA
        }
        if (preferCameraXWhenMetadataNeutral &&
            matchesExpectedAspect(cameraXAspectError, aspectTolerance)
        ) {
            return CaptureOrientationSource.CAMERAX
        }
        if (matchesExpectedAspect(rawAspectError, aspectTolerance)) {
            return CaptureOrientationSource.RAW_PIXELS
        }
        if (matchesExpectedAspect(cameraXAspectError, aspectTolerance)) {
            return CaptureOrientationSource.CAMERAX
        }
        val candidates = buildList {
            if (metadataAvailable && metadataAspectError.isFinite()) {
                add(CaptureOrientationSource.METADATA to metadataAspectError)
            }
            if (cameraXAspectError.isFinite()) add(CaptureOrientationSource.CAMERAX to cameraXAspectError)
            if (rawAspectError.isFinite()) add(CaptureOrientationSource.RAW_PIXELS to rawAspectError)
        }
        return candidates.minByOrNull { it.second }?.first ?: CaptureOrientationSource.RAW_PIXELS
    }
}
