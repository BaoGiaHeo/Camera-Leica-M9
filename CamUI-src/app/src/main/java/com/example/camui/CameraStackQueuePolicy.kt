package com.example.camui

import android.hardware.camera2.CameraCharacteristics
import android.os.PowerManager

/**
 * Conservative queue depth for CameraX multi-frame stacks.
 *
 * The sensor/HAL still owns the capture cadence; this only decides how many still
 * requests the app may have outstanding while JPEG callbacks are being drained.
 */
internal object CameraStackQueuePolicy {
    const val SINGLE_REQUEST = 1
    const val BOUNDED_BURST_REQUESTS = 2

    fun maxInFlightCaptures(
        captureUseLunaNova: Boolean,
        captureUseNightShot: Boolean,
        captureUseMilkyWayStack: Boolean,
        hardwareLevel: Int?,
        requestCapabilities: IntArray?,
        thermalStatus: Int
    ): Int {
        // Existing Night Shot scheduling is intentionally unchanged.
        if (captureUseNightShot || captureUseMilkyWayStack) {
            return BOUNDED_BURST_REQUESTS
        }
        if (!captureUseLunaNova) return SINGLE_REQUEST
        if (thermalStatus >= PowerManager.THERMAL_STATUS_MODERATE) return SINGLE_REQUEST

        val highEndCamera2Level = hardwareLevel == CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL_FULL ||
            hardwareLevel == CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL_3
        val advertisedBurstCapture = requestCapabilities?.contains(
            CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_BURST_CAPTURE
        ) == true

        return if (highEndCamera2Level && advertisedBurstCapture) {
            BOUNDED_BURST_REQUESTS
        } else {
            SINGLE_REQUEST
        }
    }
}
