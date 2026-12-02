package com.example.camui

import android.hardware.camera2.CaptureRequest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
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
            highQualityEdgeMode = CaptureRequest.EDGE_MODE_HIGH_QUALITY,
            availableAberrationModes = setOf(
                CaptureRequest.COLOR_CORRECTION_ABERRATION_MODE_FAST,
                CaptureRequest.COLOR_CORRECTION_ABERRATION_MODE_HIGH_QUALITY
            ),
            highQualityAberrationMode = CaptureRequest.COLOR_CORRECTION_ABERRATION_MODE_HIGH_QUALITY
        )

        assertEquals(CaptureRequest.NOISE_REDUCTION_MODE_HIGH_QUALITY, selected.noiseReduction)
        assertEquals(CaptureRequest.EDGE_MODE_HIGH_QUALITY, selected.edge)
        assertEquals(CaptureRequest.COLOR_CORRECTION_ABERRATION_MODE_HIGH_QUALITY, selected.aberrationCorrection)
    }

    @Test
    fun leavesUnsupportedHighQualityModesToTheCameraHal() {
        val selected = selectCamera2StillCaptureQualityModes(
            ordinarySinglePhoto = true,
            availableNoiseReductionModes = setOf(CaptureRequest.NOISE_REDUCTION_MODE_FAST),
            availableEdgeModes = setOf(CaptureRequest.EDGE_MODE_FAST),
            highQualityNoiseReductionMode = CaptureRequest.NOISE_REDUCTION_MODE_HIGH_QUALITY,
            highQualityEdgeMode = CaptureRequest.EDGE_MODE_HIGH_QUALITY,
            availableAberrationModes = setOf(CaptureRequest.COLOR_CORRECTION_ABERRATION_MODE_FAST),
            highQualityAberrationMode = CaptureRequest.COLOR_CORRECTION_ABERRATION_MODE_HIGH_QUALITY
        )

        assertNull(selected.noiseReduction)
        assertNull(selected.edge)
        assertNull(selected.aberrationCorrection)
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
            highQualityEdgeMode = CaptureRequest.EDGE_MODE_HIGH_QUALITY,
            availableAberrationModes = setOf(
                CaptureRequest.COLOR_CORRECTION_ABERRATION_MODE_FAST,
                CaptureRequest.COLOR_CORRECTION_ABERRATION_MODE_HIGH_QUALITY
            ),
            highQualityAberrationMode = CaptureRequest.COLOR_CORRECTION_ABERRATION_MODE_HIGH_QUALITY
        )

        assertNull(selected.noiseReduction)
        assertNull(selected.edge)
        assertNull(selected.aberrationCorrection)
    }

    @Test
    fun onlyPixelCountRejectionsMentionMegapixels() {
        assertTrue(captureRejectionHeadline(CaptureRejectionReason.OUTPUT_PIXEL_COUNT).contains("MP"))
        assertTrue(captureRejectionHeadline(CaptureRejectionReason.FINAL_PIXEL_COUNT).contains("MP"))
        assertFalse(captureRejectionHeadline(CaptureRejectionReason.ORIENTATION_VERIFICATION).contains("MP"))
        assertFalse(captureRejectionHeadline(CaptureRejectionReason.NIGHT_SHOT_FRAME_COUNT).contains("MP"))
        assertFalse(captureRejectionHeadline(CaptureRejectionReason.NIGHT_SHOT_MERGE).contains("MP"))
        assertFalse(captureRejectionHeadline(CaptureRejectionReason.SELECTED_MODEL).contains("MP"))
        assertFalse(captureRejectionHeadline(CaptureRejectionReason.OUTPUT_PREFLIGHT).contains("MP"))
        assertFalse(captureRejectionHeadline(CaptureRejectionReason.OUTPUT_PROCESSING).contains("MP"))
    }

    @Test
    fun preflightAndTileFailuresAreNotMisreportedAsMegapixelFailures() {
        assertTrue(captureRejectionHeadline(CaptureRejectionReason.OUTPUT_PREFLIGHT).contains("watermark"))
        assertTrue(captureRejectionHeadline(CaptureRejectionReason.OUTPUT_PROCESSING).contains("xuất JPEG"))
        assertFalse(captureRejectionHeadline(CaptureRejectionReason.OUTPUT_PREFLIGHT).contains("MP"))
        assertFalse(captureRejectionHeadline(CaptureRejectionReason.OUTPUT_PROCESSING).contains("MP"))
    }

    @Test
    fun ordinaryCaptureFailureMessagesNameTheActualValidationStage() {
        assertTrue(captureRejectionHeadline(CaptureRejectionReason.ORIENTATION_VERIFICATION).contains("EXIF"))
        assertTrue(captureRejectionHeadline(CaptureRejectionReason.NIGHT_SHOT_MERGE).contains("Night Shot"))
    }
}
