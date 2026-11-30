package com.example.camui

import android.hardware.camera2.CaptureRequest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class Camera2StillCaptureQualityPolicyTest {

    @Test
    fun selectsHighQualityModesOnlyWhenTheHalAdvertisesThem() {
        val selected = selectCamera2StillCaptureQualityModes(
            ordinarySinglePhoto = true,
            availableNoiseReductionModes = setOf(
                CaptureRequest.NOISE_REDUCTION_MODE_FAST,
                CaptureRequest.NOISE_REDUCTION_MODE_HIGH_QUALITY
            ),
            availableEdgeModes = setOf(
                CaptureRequest.EDGE_MODE_FAST,
                CaptureRequest.EDGE_MODE_HIGH_QUALITY
            ),
            highQualityNoiseReductionMode = CaptureRequest.NOISE_REDUCTION_MODE_HIGH_QUALITY,
            highQualityEdgeMode = CaptureRequest.EDGE_MODE_HIGH_QUALITY
        )

        assertEquals(CaptureRequest.NOISE_REDUCTION_MODE_HIGH_QUALITY, selected.noiseReduction)
        assertEquals(CaptureRequest.EDGE_MODE_HIGH_QUALITY, selected.edge)
    }

    @Test
    fun leavesUnsupportedHighQualityModesToTheCameraHal() {
        val selected = selectCamera2StillCaptureQualityModes(
            ordinarySinglePhoto = true,
            availableNoiseReductionModes = setOf(CaptureRequest.NOISE_REDUCTION_MODE_FAST),
            availableEdgeModes = setOf(CaptureRequest.EDGE_MODE_FAST),
            highQualityNoiseReductionMode = CaptureRequest.NOISE_REDUCTION_MODE_HIGH_QUALITY,
            highQualityEdgeMode = CaptureRequest.EDGE_MODE_HIGH_QUALITY
        )

        assertNull(selected.noiseReduction)
        assertNull(selected.edge)
    }

    @Test
    fun neverChangesBurstNoiseOrEdgeModes() {
        val selected = selectCamera2StillCaptureQualityModes(
            ordinarySinglePhoto = false,
            availableNoiseReductionModes = setOf(
                CaptureRequest.NOISE_REDUCTION_MODE_FAST,
                CaptureRequest.NOISE_REDUCTION_MODE_HIGH_QUALITY
            ),
            availableEdgeModes = setOf(
                CaptureRequest.EDGE_MODE_FAST,
                CaptureRequest.EDGE_MODE_HIGH_QUALITY
            ),
            highQualityNoiseReductionMode = CaptureRequest.NOISE_REDUCTION_MODE_HIGH_QUALITY,
            highQualityEdgeMode = CaptureRequest.EDGE_MODE_HIGH_QUALITY
        )

        assertNull(selected.noiseReduction)
        assertNull(selected.edge)
    }
}
