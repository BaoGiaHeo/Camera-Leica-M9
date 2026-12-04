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
                capturePipelineInFlight = false,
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
        val idle = listOf(false, false, false, false, false, false, false, false, false)
        for (index in idle.indices) {
            val flags = idle.toMutableList().also { it[index] = true }
            assertTrue(
                "lease index $index must defer CameraGraph teardown",
                isCameraGraphBusy(
                    captureSubmissionInFlight = flags[0],
                    capturePipelineInFlight = flags[1],
                    burstMode = flags[2],
                    processing = flags[3],
                    multiFrameHoldActive = flags[4],
                    nightShotCaptureInProgress = flags[5],
                    livePhotoCaptureInProgress = flags[6],
                    starTrailCaptureInProgress = flags[7],
                    bracketCaptureActive = flags[8]
                )
            )
        }
    }

    @Test
    fun zoomGestureKeepsCameraGraphBoundUntilGestureFinishes() {
        assertTrue(
            isCameraGraphBusy(
                captureSubmissionInFlight = false,
                capturePipelineInFlight = false,
                burstMode = false,
                processing = false,
                multiFrameHoldActive = false,
                nightShotCaptureInProgress = false,
                livePhotoCaptureInProgress = false,
                starTrailCaptureInProgress = false,
                bracketCaptureActive = false,
                zoomInteractionInFlight = true
            )
        )
        assertFalse(
            isCameraGraphBusy(
                captureSubmissionInFlight = false,
                capturePipelineInFlight = false,
                burstMode = false,
                processing = false,
                multiFrameHoldActive = false,
                nightShotCaptureInProgress = false,
                livePhotoCaptureInProgress = false,
                starTrailCaptureInProgress = false,
                bracketCaptureActive = false,
                zoomInteractionInFlight = false
            )
        )
    }

    @Test
    fun rebindCanResumeOnlyAfterAllLeasesAreReleased() {
        assertTrue(
            isCameraGraphBusy(
                captureSubmissionInFlight = false,
                capturePipelineInFlight = false,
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
                capturePipelineInFlight = false,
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
