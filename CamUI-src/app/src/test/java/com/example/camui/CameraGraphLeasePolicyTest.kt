package com.example.camui

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CameraGraphLeasePolicyTest {
    @Test
    fun idleCameraGraphCanBeRebound() {
        assertFalse(
            isCameraGraphBusy(
                captureSubmissionInFlight = false,
                burstMode = false,
                processing = false,
                multiFrameHoldActive = false,
                nightShotCaptureInProgress = false,
                livePhotoCaptureInProgress = false,
                starTrailCaptureInProgress = false,
                bracketCaptureActive = false
            )
        )
    }

    @Test
    fun everyCaptureOrProcessingLeaseDefersRebind() {
        val idle = listOf(false, false, false, false, false, false, false, false)
        for (index in idle.indices) {
            val flags = idle.toMutableList().also { it[index] = true }
            assertTrue(
                "lease index $index must defer CameraGraph teardown",
                isCameraGraphBusy(
                    captureSubmissionInFlight = flags[0],
                    burstMode = flags[1],
                    processing = flags[2],
                    multiFrameHoldActive = flags[3],
                    nightShotCaptureInProgress = flags[4],
                    livePhotoCaptureInProgress = flags[5],
                    starTrailCaptureInProgress = flags[6],
                    bracketCaptureActive = flags[7]
                )
            )
        }
    }

    @Test
    fun rebindCanResumeOnlyAfterAllLeasesAreReleased() {
        assertTrue(
            isCameraGraphBusy(
                captureSubmissionInFlight = false,
                burstMode = false,
                processing = false,
                multiFrameHoldActive = false,
                nightShotCaptureInProgress = false,
                livePhotoCaptureInProgress = true,
                starTrailCaptureInProgress = false,
                bracketCaptureActive = false
            )
        )
        assertFalse(
            isCameraGraphBusy(
                captureSubmissionInFlight = false,
                burstMode = false,
                processing = false,
                multiFrameHoldActive = false,
                nightShotCaptureInProgress = false,
                livePhotoCaptureInProgress = false,
                starTrailCaptureInProgress = false,
                bracketCaptureActive = false
            )
        )
    }
}
