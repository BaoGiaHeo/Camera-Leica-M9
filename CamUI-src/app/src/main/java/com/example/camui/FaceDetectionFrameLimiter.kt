package com.example.camui

import android.os.PowerManager

/**
 * Limits the ML Kit fallback analyzer to no more than the requested frames per second.
 * The default 15fps keeps face/eye tracking responsive without processing every camera
 * frame on devices whose analyzer stream runs at 30/60fps.
 */
internal fun shouldRunFaceDetectionFrame(
    nowMs: Long,
    lastStartedAtMs: Long,
    maxFramesPerSecond: Int = CameraAnalysisPolicy.NORMAL_FACE_DETECTION_FPS
): Boolean {
    val safeFps = maxFramesPerSecond.coerceIn(1, 60)
    val minimumIntervalMs = (1_000L + safeFps - 1L) / safeFps
    if (lastStartedAtMs <= 0L) return true
    return nowMs >= lastStartedAtMs && nowMs - lastStartedAtMs >= minimumIntervalMs
}


/**
 * Keeps background camera analysis below the preview frame rate and prevents high-frequency
 * sensor samples from invalidating the full camera Compose tree.
 */
internal object CameraAnalysisPolicy {
    const val NORMAL_FACE_DETECTION_FPS = 15
    const val PERFORMANCE_FACE_DETECTION_FPS = 10
    const val WARM_FACE_DETECTION_FPS = 12
    const val HOT_FACE_DETECTION_FPS = 7
    const val SEVERE_FACE_DETECTION_FPS = 4
    const val CRITICAL_FACE_DETECTION_FPS = 2
    const val PREVIEW_LUMA_SAMPLE_INTERVAL_MS = 200L
    const val LIGHT_LUMA_SAMPLE_INTERVAL_MS = 250L
    const val MODERATE_LUMA_SAMPLE_INTERVAL_MS = 350L
    const val SEVERE_LUMA_SAMPLE_INTERVAL_MS = 700L
    const val CRITICAL_LUMA_SAMPLE_INTERVAL_MS = 1_000L
    const val LEVEL_SENSOR_UPDATE_INTERVAL_NS = 50_000_000L
    const val LIVE_EXPOSURE_UI_INTERVAL_MS = 100L

    /** Lower optional-analysis cadence as Android's thermal manager reports rising heat. */
    fun faceDetectionFramesPerSecond(thermalStatus: Int, performanceMode: Boolean): Int = when {
        thermalStatus >= PowerManager.THERMAL_STATUS_CRITICAL -> CRITICAL_FACE_DETECTION_FPS
        thermalStatus >= PowerManager.THERMAL_STATUS_SEVERE -> SEVERE_FACE_DETECTION_FPS
        thermalStatus >= PowerManager.THERMAL_STATUS_MODERATE -> HOT_FACE_DETECTION_FPS
        performanceMode -> PERFORMANCE_FACE_DETECTION_FPS
        thermalStatus >= PowerManager.THERMAL_STATUS_LIGHT -> WARM_FACE_DETECTION_FPS
        else -> NORMAL_FACE_DETECTION_FPS
    }

    fun previewLumaSampleIntervalMs(thermalStatus: Int): Long = when {
        thermalStatus >= PowerManager.THERMAL_STATUS_CRITICAL -> CRITICAL_LUMA_SAMPLE_INTERVAL_MS
        thermalStatus >= PowerManager.THERMAL_STATUS_SEVERE -> SEVERE_LUMA_SAMPLE_INTERVAL_MS
        thermalStatus >= PowerManager.THERMAL_STATUS_MODERATE -> MODERATE_LUMA_SAMPLE_INTERVAL_MS
        thermalStatus >= PowerManager.THERMAL_STATUS_LIGHT -> LIGHT_LUMA_SAMPLE_INTERVAL_MS
        else -> PREVIEW_LUMA_SAMPLE_INTERVAL_MS
    }

    fun shouldPublishLevelSample(lastPublishedNs: Long, currentNs: Long): Boolean {
        if (currentNs <= 0L) return false
        if (lastPublishedNs <= 0L) return true
        return currentNs >= lastPublishedNs &&
            currentNs - lastPublishedNs >= LEVEL_SENSOR_UPDATE_INTERVAL_NS
    }

    fun previewLumaSampleStep(
        width: Int,
        height: Int,
        overlayAnalysisEnabled: Boolean,
        thermalStatus: Int = PowerManager.THERMAL_STATUS_NONE
    ): Int {
        val baseStep = if (overlayAnalysisEnabled) 8 else maxOf(12, maxOf(width, height).coerceAtLeast(1) / 40)
        val thermalMinimum = when {
            thermalStatus >= PowerManager.THERMAL_STATUS_CRITICAL -> 20
            thermalStatus >= PowerManager.THERMAL_STATUS_SEVERE -> 16
            thermalStatus >= PowerManager.THERMAL_STATUS_MODERATE -> 12
            thermalStatus >= PowerManager.THERMAL_STATUS_LIGHT -> 10
            else -> 1
        }
        return maxOf(baseStep, thermalMinimum)
    }
}


/** Camera2 reports exposure metadata every preview frame; the visible ISO/SS text needs 10Hz. */
internal fun shouldPublishLiveExposureUi(lastPublishedAtMs: Long, nowMs: Long): Boolean {
    if (nowMs < lastPublishedAtMs) return false
    return lastPublishedAtMs <= 0L ||
        nowMs - lastPublishedAtMs >= CameraAnalysisPolicy.LIVE_EXPOSURE_UI_INTERVAL_MS
}
