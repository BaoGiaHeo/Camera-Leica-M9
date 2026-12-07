package com.example.camui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CameraExposureRequestPolicyTest {
    @Test
    fun bothManualControlsUseTheSelectedIsoAndShutter() {
        val state = resolveCameraExposureRequestState(true, true, 1600, 500_000_000L, 640, 33_333_333L)
        assertFalse(state.automatic)
        assertEquals(1600, state.sensorSensitivityIso)
        assertEquals(CAMERA_SHUTTER_MAX_EXPOSURE_NS, state.sensorExposureTimeNs)
        assertEquals(CAMERA_SHUTTER_MAX_EXPOSURE_NS, state.sensorFrameDurationNs)
    }

    @Test
    fun autoIsoWithManualShutterUsesTheLatestLiveIso() {
        val state = resolveCameraExposureRequestState(false, true, 2000, 250_000_000L, 800, 16_666_667L)
        assertFalse(state.automatic)
        assertEquals(800, state.sensorSensitivityIso)
        assertEquals(CAMERA_SHUTTER_MAX_EXPOSURE_NS, state.sensorExposureTimeNs)
        assertEquals(CAMERA_SHUTTER_MAX_EXPOSURE_NS, state.sensorFrameDurationNs)
    }

    @Test
    fun autoShutterWithManualIsoUsesTheLatestLiveShutter() {
        val state = resolveCameraExposureRequestState(true, false, 1200, 1_000_000_000L, 400, 40_000_000L)
        assertFalse(state.automatic)
        assertEquals(1200, state.sensorSensitivityIso)
        assertEquals(CAMERA_SHUTTER_MAX_EXPOSURE_NS, state.sensorExposureTimeNs)
        assertEquals(CAMERA_SHUTTER_MAX_EXPOSURE_NS, state.sensorFrameDurationNs)
    }

    @Test
    fun twoAutoControlsReturnToAeWithoutManualSensorValues() {
        val state = resolveCameraExposureRequestState(false, false, 1200, 1_000_000_000L, 400, 40_000_000L)
        assertTrue(state.automatic)
        assertNull(state.sensorSensitivityIso)
        assertNull(state.sensorExposureTimeNs)
        assertNull(state.sensorFrameDurationNs)
    }

    @Test
    fun invalidLiveValuesUseSafeExposureDefaults() {
        val state = resolveCameraExposureRequestState(false, true, 0, 10_000_000L, 0, 0L)
        assertEquals(400, state.sensorSensitivityIso)
        assertEquals(10_000_000L, state.sensorExposureTimeNs)
    }
    @Test
    fun shutterRangeNeverExposesValuesSlowerThanOneThirtieth() {
        assertEquals(
            10_000_000L to CAMERA_SHUTTER_MAX_EXPOSURE_NS,
            effectiveCameraShutterRange(10_000_000L, 2_000_000_000L)
        )
        assertEquals(null, effectiveCameraShutterRange(40_000_000L, 2_000_000_000L))
    }

    @Test
    fun invalidOrOversizedShutterValuesAreClamped() {
        assertEquals(1L, clampCameraShutterExposureNs(0L))
        assertEquals(CAMERA_SHUTTER_MAX_EXPOSURE_NS, clampCameraShutterExposureNs(500_000_000L))
        assertEquals(16_666_667L, clampCameraShutterExposureNs(16_666_667L))
    }

}
