package com.example.camui

internal const val CAMERA_SHUTTER_MAX_EXPOSURE_NS = 33_333_333L

/** Clamp manual and sensor-following shutter values to the requested 1/30 s ceiling. */
internal fun clampCameraShutterExposureNs(value: Long): Long =
    value.coerceIn(1L, CAMERA_SHUTTER_MAX_EXPOSURE_NS)

/** The UI range uses only camera-advertised values at or faster than 1/30 s. */
internal fun effectiveCameraShutterRange(lowerNs: Long, upperNs: Long): Pair<Long, Long>? {
    val lower = lowerNs.coerceAtLeast(1L)
    val upper = upperNs.coerceAtMost(CAMERA_SHUTTER_MAX_EXPOSURE_NS)
    return if (lower <= upper) lower to upper else null
}

internal data class CameraExposureRequestState(
    val automatic: Boolean,
    val sensorSensitivityIso: Int?,
    val sensorExposureTimeNs: Long?,
    val sensorFrameDurationNs: Long?
)

/** Resolves dynamic ISO/Tv request values without requiring a CameraX rebind. */
internal fun resolveCameraExposureRequestState(
    manualIsoEnabled: Boolean,
    manualShutterEnabled: Boolean,
    manualIso: Int,
    manualShutterNs: Long,
    liveIso: Int,
    liveShutterNs: Long
): CameraExposureRequestState {
    if (!manualIsoEnabled && !manualShutterEnabled) {
        return CameraExposureRequestState(true, null, null, null)
    }
    val resolvedIso = (if (manualIsoEnabled) manualIso else liveIso)
        .takeIf { it > 0 } ?: 400
    val requestedExposure = (if (manualShutterEnabled) manualShutterNs else liveShutterNs)
        .takeIf { it > 0L } ?: 16_666_667L
    val resolvedExposure = clampCameraShutterExposureNs(requestedExposure)
    return CameraExposureRequestState(
        automatic = false,
        sensorSensitivityIso = resolvedIso,
        sensorExposureTimeNs = resolvedExposure,
        sensorFrameDurationNs = maxOf(resolvedExposure, 10_000_000L)
    )
}
