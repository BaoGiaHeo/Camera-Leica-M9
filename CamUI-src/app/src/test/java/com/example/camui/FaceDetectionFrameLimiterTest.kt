package com.example.camui

import android.os.PowerManager

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FaceDetectionFrameLimiterTest {
    @Test
    fun firstFrameRunsImmediately() {
        assertTrue(shouldRunFaceDetectionFrame(1_000L, 0L))
    }

    @Test
    fun defaultLimitDoesNotRunMoreOftenThanFifteenFramesPerSecond() {
        assertFalse(shouldRunFaceDetectionFrame(1_066L, 1_000L))
        assertTrue(shouldRunFaceDetectionFrame(1_067L, 1_000L))
    }

    @Test
    fun explicitFifteenFramePerSecondLimitMatchesTheDefault() {
        assertFalse(shouldRunFaceDetectionFrame(1_066L, 1_000L, maxFramesPerSecond = 15))
        assertTrue(shouldRunFaceDetectionFrame(1_067L, 1_000L, maxFramesPerSecond = 15))
    }

    @Test
    fun thermalPerformanceModeCanLimitFaceAnalysisToTenFramesPerSecond() {
        assertFalse(shouldRunFaceDetectionFrame(1_099L, 1_000L, CameraAnalysisPolicy.PERFORMANCE_FACE_DETECTION_FPS))
        assertTrue(shouldRunFaceDetectionFrame(1_100L, 1_000L, CameraAnalysisPolicy.PERFORMANCE_FACE_DETECTION_FPS))
    }

    @Test
    fun levelSensorPublishesAtMostTwentyTimesPerSecond() {
        assertTrue(CameraAnalysisPolicy.shouldPublishLevelSample(0L, 1_000_000_000L))
        assertFalse(CameraAnalysisPolicy.shouldPublishLevelSample(1_000_000_000L, 1_049_999_999L))
        assertTrue(CameraAnalysisPolicy.shouldPublishLevelSample(1_000_000_000L, 1_050_000_000L))
        assertFalse(CameraAnalysisPolicy.shouldPublishLevelSample(1_050_000_000L, 1_040_000_000L))
    }

    @Test
    fun liveExposureUiIsLimitedToTenUpdatesPerSecond() {
        assertTrue(shouldPublishLiveExposureUi(0L, 1_000L))
        assertFalse(shouldPublishLiveExposureUi(1_000L, 1_099L))
        assertTrue(shouldPublishLiveExposureUi(1_000L, 1_100L))
        assertFalse(shouldPublishLiveExposureUi(1_100L, 1_050L))
    }

    @Test
    fun lumaSamplingIsSparseWhenNoPixelOverlayIsVisible() {
        assertEquals(16, CameraAnalysisPolicy.previewLumaSampleStep(640, 480, false))
        assertEquals(8, CameraAnalysisPolicy.previewLumaSampleStep(640, 480, true))
    }

    @Test
    fun invalidFpsIsClampedAndNonMonotonicTimeIsRejected() {
        assertFalse(shouldRunFaceDetectionFrame(1_010L, 1_000L, maxFramesPerSecond = 100))
        assertFalse(shouldRunFaceDetectionFrame(900L, 1_000L))
        assertTrue(shouldRunFaceDetectionFrame(1_017L, 1_000L, maxFramesPerSecond = 60))
    }

    @Test
    fun faceDetectionRateDropsAsThermalStatusRises() {
        assertEquals(
            CameraAnalysisPolicy.NORMAL_FACE_DETECTION_FPS,
            CameraAnalysisPolicy.faceDetectionFramesPerSecond(PowerManager.THERMAL_STATUS_NONE, false)
        )
        assertEquals(
            CameraAnalysisPolicy.PERFORMANCE_FACE_DETECTION_FPS,
            CameraAnalysisPolicy.faceDetectionFramesPerSecond(PowerManager.THERMAL_STATUS_NONE, true)
        )
        assertEquals(
            CameraAnalysisPolicy.WARM_FACE_DETECTION_FPS,
            CameraAnalysisPolicy.faceDetectionFramesPerSecond(PowerManager.THERMAL_STATUS_LIGHT, false)
        )
        assertEquals(
            CameraAnalysisPolicy.PERFORMANCE_FACE_DETECTION_FPS,
            CameraAnalysisPolicy.faceDetectionFramesPerSecond(PowerManager.THERMAL_STATUS_LIGHT, true)
        )
        assertEquals(
            CameraAnalysisPolicy.HOT_FACE_DETECTION_FPS,
            CameraAnalysisPolicy.faceDetectionFramesPerSecond(PowerManager.THERMAL_STATUS_MODERATE, false)
        )
        assertEquals(
            CameraAnalysisPolicy.SEVERE_FACE_DETECTION_FPS,
            CameraAnalysisPolicy.faceDetectionFramesPerSecond(PowerManager.THERMAL_STATUS_SEVERE, false)
        )
        assertEquals(
            CameraAnalysisPolicy.CRITICAL_FACE_DETECTION_FPS,
            CameraAnalysisPolicy.faceDetectionFramesPerSecond(PowerManager.THERMAL_STATUS_CRITICAL, false)
        )
    }

    @Test
    fun lumaSamplingIntervalAndDensityIncreaseWithThermalPressure() {
        assertEquals(
            CameraAnalysisPolicy.PREVIEW_LUMA_SAMPLE_INTERVAL_MS,
            CameraAnalysisPolicy.previewLumaSampleIntervalMs(PowerManager.THERMAL_STATUS_NONE)
        )
        assertEquals(
            CameraAnalysisPolicy.LIGHT_LUMA_SAMPLE_INTERVAL_MS,
            CameraAnalysisPolicy.previewLumaSampleIntervalMs(PowerManager.THERMAL_STATUS_LIGHT)
        )
        assertEquals(
            CameraAnalysisPolicy.MODERATE_LUMA_SAMPLE_INTERVAL_MS,
            CameraAnalysisPolicy.previewLumaSampleIntervalMs(PowerManager.THERMAL_STATUS_MODERATE)
        )
        assertEquals(
            CameraAnalysisPolicy.SEVERE_LUMA_SAMPLE_INTERVAL_MS,
            CameraAnalysisPolicy.previewLumaSampleIntervalMs(PowerManager.THERMAL_STATUS_SEVERE)
        )
        assertEquals(
            CameraAnalysisPolicy.CRITICAL_LUMA_SAMPLE_INTERVAL_MS,
            CameraAnalysisPolicy.previewLumaSampleIntervalMs(PowerManager.THERMAL_STATUS_CRITICAL)
        )
        assertEquals(8, CameraAnalysisPolicy.previewLumaSampleStep(640, 480, true))
        assertEquals(
            10,
            CameraAnalysisPolicy.previewLumaSampleStep(
                640, 480, true, PowerManager.THERMAL_STATUS_LIGHT
            )
        )
        assertEquals(
            12,
            CameraAnalysisPolicy.previewLumaSampleStep(
                640, 480, true, PowerManager.THERMAL_STATUS_MODERATE
            )
        )
        assertEquals(
            16,
            CameraAnalysisPolicy.previewLumaSampleStep(
                640, 480, true, PowerManager.THERMAL_STATUS_SEVERE
            )
        )
        assertEquals(
            20,
            CameraAnalysisPolicy.previewLumaSampleStep(
                640, 480, true, PowerManager.THERMAL_STATUS_CRITICAL
            )
        )
    }
}
