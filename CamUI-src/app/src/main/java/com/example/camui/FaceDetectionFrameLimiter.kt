package com.example.camui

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
    const val PREVIEW_LUMA_SAMPLE_INTERVAL_MS = 200L
    const val LEVEL_SENSOR_UPDATE_INTERVAL_NS = 50_000_000L

    fun shouldPublishLevelSample(lastPublishedNs: Long, currentNs: Long): Boolean {
        if (currentNs <= 0L) return false
        if (lastPublishedNs <= 0L) return true
        return currentNs >= lastPublishedNs &&
            currentNs - lastPublishedNs >= LEVEL_SENSOR_UPDATE_INTERVAL_NS
    }

    fun previewLumaSampleStep(width: Int, height: Int, overlayAnalysisEnabled: Boolean): Int {
        if (overlayAnalysisEnabled) return 8
        return maxOf(12, maxOf(width, height).coerceAtLeast(1) / 40)
    }
}
