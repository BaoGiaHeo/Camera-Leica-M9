package com.example.camui

import android.hardware.camera2.CameraCharacteristics
import android.os.PowerManager
import org.junit.Assert.assertEquals
import org.junit.Test

class CameraStackQueuePolicyTest {
    private val burstCapabilities = intArrayOf(
        CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_BURST_CAPTURE
    )

    @Test
    fun novaUsesTwoRequestsOnFullBurstCapableCameraWhenCool() {
        assertEquals(
            2,
            CameraStackQueuePolicy.maxInFlightCaptures(
                captureUseLunaNova = true,
                captureUseNightShot = false,
                captureUseMilkyWayStack = false,
                hardwareLevel = CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL_FULL,
                requestCapabilities = burstCapabilities,
                thermalStatus = PowerManager.THERMAL_STATUS_NONE
            )
        )
    }

    @Test
    fun levelThreeCameraCanUseTheBoundedQueue() {
        assertEquals(
            2,
            CameraStackQueuePolicy.maxInFlightCaptures(
                captureUseLunaNova = true,
                captureUseNightShot = false,
                captureUseMilkyWayStack = false,
                hardwareLevel = CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL_3,
                requestCapabilities = burstCapabilities,
                thermalStatus = PowerManager.THERMAL_STATUS_LIGHT
            )
        )
    }

    @Test
    fun novaStaysSingleRequestOnLimitedOrUnadvertisedCamera() {
        assertEquals(
            1,
            CameraStackQueuePolicy.maxInFlightCaptures(
                captureUseLunaNova = true,
                captureUseNightShot = false,
                captureUseMilkyWayStack = false,
                hardwareLevel = CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL_LIMITED,
                requestCapabilities = burstCapabilities,
                thermalStatus = PowerManager.THERMAL_STATUS_NONE
            )
        )
        assertEquals(
            1,
            CameraStackQueuePolicy.maxInFlightCaptures(
                captureUseLunaNova = true,
                captureUseNightShot = false,
                captureUseMilkyWayStack = false,
                hardwareLevel = CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL_FULL,
                requestCapabilities = intArrayOf(),
                thermalStatus = PowerManager.THERMAL_STATUS_NONE
            )
        )
    }

    @Test
    fun novaReturnsToSingleRequestAtModerateThermalPressure() {
        assertEquals(
            1,
            CameraStackQueuePolicy.maxInFlightCaptures(
                captureUseLunaNova = true,
                captureUseNightShot = false,
                captureUseMilkyWayStack = false,
                hardwareLevel = CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL_3,
                requestCapabilities = burstCapabilities,
                thermalStatus = PowerManager.THERMAL_STATUS_MODERATE
            )
        )
    }

    @Test
    fun nightShotAndOrdinaryCaptureKeepTheirExistingQueueDepths() {
        assertEquals(
            2,
            CameraStackQueuePolicy.maxInFlightCaptures(
                captureUseLunaNova = false,
                captureUseNightShot = true,
                captureUseMilkyWayStack = false,
                hardwareLevel = null,
                requestCapabilities = null,
                thermalStatus = PowerManager.THERMAL_STATUS_CRITICAL
            )
        )
        assertEquals(
            1,
            CameraStackQueuePolicy.maxInFlightCaptures(
                captureUseLunaNova = false,
                captureUseNightShot = false,
                captureUseMilkyWayStack = false,
                hardwareLevel = null,
                requestCapabilities = null,
                thermalStatus = PowerManager.THERMAL_STATUS_NONE
            )
        )
    }
}
