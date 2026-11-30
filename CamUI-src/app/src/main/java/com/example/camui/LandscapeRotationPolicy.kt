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
internal object CaptureOrientationPolicy {
    fun shouldUseCameraXRotationWhenMetadataNeutral(forceCameraXWhenMetadataNeutral: Boolean, hasExifTransform: Boolean, mediaStoreDegrees: Int, cameraXDegrees: Int): Boolean {
        val mediaRotation = ((mediaStoreDegrees % 360) + 360) % 360
        val cameraRotation = ((cameraXDegrees % 360) + 360) % 360
        return forceCameraXWhenMetadataNeutral && !hasExifTransform && mediaRotation == 0 && cameraRotation != 0
    }
}
