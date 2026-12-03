package com.example.camui

/**
 * Camera zoom controls do not need a new hardware command on every display vsync.
 * The conflated CameraX command queue is capped at 30 Hz, so hold input uses the
 * same cadence while the rendered zoom indicator remains independently animated.
 */
internal const val CAMERA_ZOOM_HOLD_REPEAT_INTERVAL_MS = 33L
private const val CAMERA_ZOOM_HOLD_MIN_INTERVAL_NS = 33_333_333L

internal fun shouldEmitCameraZoomHoldFrame(
    previousFrameNanos: Long,
    nowNanos: Long
): Boolean {
    if (previousFrameNanos <= 0L || nowNanos <= previousFrameNanos) return true
    return nowNanos - previousFrameNanos >= CAMERA_ZOOM_HOLD_MIN_INTERVAL_NS
}

internal fun cameraZoomHoldElapsedSeconds(
    previousFrameNanos: Long,
    nowNanos: Long
): Float {
    if (previousFrameNanos <= 0L || nowNanos <= previousFrameNanos) return 1f / 30f
    return ((nowNanos - previousFrameNanos).toFloat() / 1_000_000_000f)
        .coerceIn(0.001f, 0.08f)
}
