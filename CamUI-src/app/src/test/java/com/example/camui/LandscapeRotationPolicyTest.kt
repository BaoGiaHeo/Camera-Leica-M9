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
    @Test fun cameraXRotationIsUsedOnlyWhenMetadataIsNeutral() {
        assertTrue(CaptureOrientationPolicy.shouldUseCameraXRotationWhenMetadataNeutral(true, false, 0, 90))
        assertFalse(CaptureOrientationPolicy.shouldUseCameraXRotationWhenMetadataNeutral(true, true, 0, 90))
        assertFalse(CaptureOrientationPolicy.shouldUseCameraXRotationWhenMetadataNeutral(true, false, 270, 90))
        assertFalse(CaptureOrientationPolicy.shouldUseCameraXRotationWhenMetadataNeutral(false, false, 0, 90))
    }
}
