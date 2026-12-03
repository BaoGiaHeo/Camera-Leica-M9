package com.example.camui

import android.view.Surface
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DeviceRotationPolicyTest {
    @Test
    fun mapsAllFourPhysicalOrientations() {
        assertEquals(Surface.ROTATION_0, DeviceRotationPolicy.rotationCandidate(0f))
        assertEquals(Surface.ROTATION_0, DeviceRotationPolicy.rotationCandidate(20f))
        assertEquals(Surface.ROTATION_270, DeviceRotationPolicy.rotationCandidate(90f))
        assertEquals(Surface.ROTATION_180, DeviceRotationPolicy.rotationCandidate(180f))
        assertEquals(Surface.ROTATION_90, DeviceRotationPolicy.rotationCandidate(270f))
        assertEquals(Surface.ROTATION_0, DeviceRotationPolicy.rotationCandidate(359f))
    }

    @Test
    fun handlesAnglesOutsideOneTurn() {
        assertEquals(Surface.ROTATION_270, DeviceRotationPolicy.rotationCandidate(450f))
        assertEquals(Surface.ROTATION_90, DeviceRotationPolicy.rotationCandidate(-90f))
    }
    @Test
    fun captureAspectFollowsPhysicalGrip() {
        assertFalse(DeviceRotationPolicy.isLandscapeCaptureRotation(Surface.ROTATION_0))
        assertTrue(DeviceRotationPolicy.isLandscapeCaptureRotation(Surface.ROTATION_90))
        assertFalse(DeviceRotationPolicy.isLandscapeCaptureRotation(Surface.ROTATION_180))
        assertTrue(DeviceRotationPolicy.isLandscapeCaptureRotation(Surface.ROTATION_270))
    }
    @Test fun cameraXRotationIsUsedOnlyWhenMetadataIsNeutralAndAspectMatches() {
        assertTrue(CaptureOrientationPolicy.shouldUseCameraXRotationWhenMetadataNeutral(
            true, false, 0, 90, cameraXAspectError = 0.02f, rawAspectError = 0.20f
        ))
        assertFalse(CaptureOrientationPolicy.shouldUseCameraXRotationWhenMetadataNeutral(
            true, true, 0, 90, cameraXAspectError = 0.02f, rawAspectError = 0.20f
        ))
        assertFalse(CaptureOrientationPolicy.shouldUseCameraXRotationWhenMetadataNeutral(
            true, false, 270, 90, cameraXAspectError = 0.02f, rawAspectError = 0.20f
        ))
        assertFalse(CaptureOrientationPolicy.shouldUseCameraXRotationWhenMetadataNeutral(
            true, false, 0, 90, cameraXAspectError = 0.20f, rawAspectError = 0.20f
        ))
        assertFalse(CaptureOrientationPolicy.shouldUseCameraXRotationWhenMetadataNeutral(
            false, false, 0, 90, cameraXAspectError = 0.02f, rawAspectError = 0.20f
        ))
        // Some camera HALs rotate JPEG pixels already but leave orientation metadata neutral.
        // Never apply the CameraX hint again when those pixels already match portrait geometry.
        assertFalse(CaptureOrientationPolicy.shouldUseCameraXRotationWhenMetadataNeutral(
            true, false, 0, 90, cameraXAspectError = 0.02f, rawAspectError = 0.01f
        ))
        // A 180-degree correction does not change dimensions. Unlike 90/270 degrees,
        // aspect cannot prove whether the reverse-grip JPEG was already physically rotated,
        // so keep CameraX's frozen rotation hint when EXIF and MediaStore are neutral.
        assertTrue(CaptureOrientationPolicy.shouldUseCameraXRotationWhenMetadataNeutral(
            true, false, 0, 180, cameraXAspectError = 0.01f, rawAspectError = 0.01f
        ))
        assertEquals(CaptureOrientationSource.RAW_PIXELS,
            CaptureOrientationPolicy.chooseSource(
                metadataAvailable = false,
                metadataAspectError = Float.POSITIVE_INFINITY,
                preferCameraXWhenMetadataNeutral = false,
                cameraXAspectError = 0.01f,
                rawAspectError = 0.01f
            ))
    }

    @Test fun explicitMetadataMustMatchTargetGeometryBeforeItWins() {
        assertEquals(CaptureOrientationSource.RAW_PIXELS,
            CaptureOrientationPolicy.chooseSource(true, 0.25f, false, 0.18f, 0.01f))
        assertEquals(CaptureOrientationSource.METADATA,
            CaptureOrientationPolicy.chooseSource(true, 0.01f, true, 0.01f, 0.25f))
        assertEquals(CaptureOrientationSource.CAMERAX,
            CaptureOrientationPolicy.chooseSource(false, Float.POSITIVE_INFINITY, true, 0.01f, 0.25f))
    }
    @Test
    fun uprightOutputRequiresNormalExifAndMatchingOrientationNotExactSensorAspect() {
        assertTrue(CaptureOrientationPolicy.isVerifiedUprightOutput(
            width = 750,
            height = 1000,
            orientationIsNormal = true,
            expectedWidthOverHeight = 3f / 4f
        ))
        assertTrue(CaptureOrientationPolicy.isVerifiedUprightOutput(
            width = 1000,
            height = 750,
            orientationIsNormal = true,
            expectedWidthOverHeight = 4f / 3f
        ))
        // Telephoto sensors may export 16:9 / 3:2 pixels. They are still correctly
        // oriented landscape frames and must not be rejected for differing from 4:3.
        assertTrue(CaptureOrientationPolicy.isVerifiedUprightOutput(
            width = 1920,
            height = 1080,
            orientationIsNormal = true,
            expectedWidthOverHeight = 4f / 3f
        ))
        assertTrue(CaptureOrientationPolicy.isVerifiedUprightOutput(
            width = 4032,
            height = 2268,
            orientationIsNormal = true,
            expectedWidthOverHeight = 4f / 3f
        ))
        assertTrue(CaptureOrientationPolicy.isVerifiedUprightOutput(
            width = 1080,
            height = 1920,
            orientationIsNormal = true,
            expectedWidthOverHeight = 3f / 4f
        ))
        assertFalse(CaptureOrientationPolicy.isVerifiedUprightOutput(
            width = 1000,
            height = 750,
            orientationIsNormal = true,
            expectedWidthOverHeight = 3f / 4f
        ))
        assertFalse(CaptureOrientationPolicy.isVerifiedUprightOutput(
            width = 750,
            height = 1000,
            orientationIsNormal = false,
            expectedWidthOverHeight = 3f / 4f
        ))
        assertFalse(CaptureOrientationPolicy.isVerifiedUprightOutput(
            width = 0,
            height = 1000,
            orientationIsNormal = true,
            expectedWidthOverHeight = 3f / 4f
        ))
        assertFalse(CaptureOrientationPolicy.isVerifiedUprightOutput(
            width = 1000,
            height = 1000,
            orientationIsNormal = true,
            expectedWidthOverHeight = 4f / 3f
        ))
    }

}
