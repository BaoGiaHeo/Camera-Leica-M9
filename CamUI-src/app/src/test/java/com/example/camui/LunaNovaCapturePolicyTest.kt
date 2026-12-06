package com.example.camui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LunaNovaCapturePolicyTest {
    @Test
    fun oneNovaModeAndLegacyPreferencesMigrateToIt() {
        assertEquals(LunaNovaCapturePolicy.MODE_OFF, LunaNovaCapturePolicy.normalizeMode(null))
        assertEquals(LunaNovaCapturePolicy.MODE_OFF, LunaNovaCapturePolicy.normalizeMode("off"))
        assertEquals(LunaNovaCapturePolicy.MODE_NOVA_1, LunaNovaCapturePolicy.normalizeMode("nova1"))
        listOf("luna10", "luna15", "luna20", "luna25", "luna26", "luna30", "luna3", "1.5", "2.0", "3.0")
            .forEach { legacy -> assertEquals(legacy, LunaNovaCapturePolicy.MODE_NOVA_1,
                LunaNovaCapturePolicy.normalizeMode(legacy)) }
        assertEquals(LunaNovaCapturePolicy.MODE_OFF, LunaNovaCapturePolicy.normalizeMode("unknown"))
    }

    @Test
    fun novaOneAcceptsStableSameExposureStack() {
        val stack = List(LunaNovaCapturePolicy.MINIMUM_FRAMES) {
            (1.0 / 60.0) to 100
        }
        assertTrue(LunaNovaCapturePolicy.hasConsistentExposure(stack))
    }

    @Test
    fun novaOneRejectsExposureBracketOrChangingIso() {
        val exposureBracket = listOf(
            (1.0 / 60.0) to 100,
            (1.0 / 60.0) to 100,
            (1.0 / 30.0) to 100,
            (1.0 / 60.0) to 100,
            (1.0 / 60.0) to 100
        )
        val changingIso = listOf(
            (1.0 / 60.0) to 100,
            (1.0 / 60.0) to 100,
            (1.0 / 60.0) to 200,
            (1.0 / 60.0) to 100,
            (1.0 / 60.0) to 100
        )
        assertFalse(LunaNovaCapturePolicy.hasConsistentExposure(exposureBracket))
        assertFalse(LunaNovaCapturePolicy.hasConsistentExposure(changingIso))
    }

    @Test
    fun novaOneRejectsIncompleteOrMissingExposureMetadata() {
        assertFalse(
            LunaNovaCapturePolicy.hasConsistentExposure(
                listOf((1.0 / 60.0) to 100, (1.0 / 60.0) to 100)
            )
        )
        assertFalse(
            LunaNovaCapturePolicy.hasConsistentExposure(
                List(LunaNovaCapturePolicy.MINIMUM_FRAMES) { Double.NaN to 100 }
            )
        )
        assertFalse(
            LunaNovaCapturePolicy.hasConsistentExposure(
                List(LunaNovaCapturePolicy.MINIMUM_FRAMES) { (1.0 / 60.0) to -1 }
            )
        )
    }

    @Test
    fun novaOneHasSingleSixtyMegapixelOutputTarget() {
        assertEquals(60_000_000L, LunaNovaCapturePolicy.OUTPUT_PIXELS)
        assertEquals(60_000_000L, LunaNovaCapturePolicy.outputTargetPixels(LunaNovaCapturePolicy.MODE_NOVA_1))
        assertNull(LunaNovaCapturePolicy.outputTargetPixels(LunaNovaCapturePolicy.MODE_OFF))
    }

    @Test
    fun novaRequiresPhotoOrProOrdinaryJpegWithoutHdrOrOtherCaptureModes() {
        assertTrue(LunaNovaCapturePolicy.supportsStackedJpegCapture(
            cameraMode = "Photo", imageCaptureUsesRaw = false, ultraHdr = false,
            burstMode = false, hdrBracketMode = false, focusBracketMode = false,
            nativeProcessingEnabled = false, livePhotoEnabled = false
        ))
        assertTrue(LunaNovaCapturePolicy.supportsStackedJpegCapture(
            cameraMode = "Pro", imageCaptureUsesRaw = false, ultraHdr = false,
            burstMode = false, hdrBracketMode = false, focusBracketMode = false,
            nativeProcessingEnabled = false, livePhotoEnabled = false
        ))
        assertFalse(LunaNovaCapturePolicy.supportsStackedJpegCapture(
            cameraMode = "Pro", imageCaptureUsesRaw = true, ultraHdr = false,
            burstMode = false, hdrBracketMode = false, focusBracketMode = false,
            nativeProcessingEnabled = false, livePhotoEnabled = false
        ))
        assertFalse(LunaNovaCapturePolicy.supportsStackedJpegCapture(
            cameraMode = "Pro", imageCaptureUsesRaw = false, ultraHdr = true,
            burstMode = false, hdrBracketMode = false, focusBracketMode = false,
            nativeProcessingEnabled = false, livePhotoEnabled = false
        ))
    }

    @Test
    fun novaSelectionRejectsEveryConflictingPipelineWithoutFallback() {
        assertTrue(LunaNovaCapturePolicy.canCapture(
            cameraMode = "Photo", outputIsJpeg = true, ultraHdr = false, burst = false,
            hdrBracket = false, focusBracket = false, nativeProcessing = false,
            livePhoto = false, selectedMode = LunaNovaCapturePolicy.MODE_NOVA_1
        ))
        assertFalse(LunaNovaCapturePolicy.canCapture(
            cameraMode = "Pro", outputIsJpeg = false, ultraHdr = false, burst = false,
            hdrBracket = false, focusBracket = false, nativeProcessing = false,
            livePhoto = false, selectedMode = LunaNovaCapturePolicy.MODE_NOVA_1
        ))
        assertFalse(LunaNovaCapturePolicy.canCapture(
            cameraMode = "Pro", outputIsJpeg = true, ultraHdr = true, burst = false,
            hdrBracket = false, focusBracket = false, nativeProcessing = false,
            livePhoto = false, selectedMode = LunaNovaCapturePolicy.MODE_NOVA_1
        ))
        assertFalse(LunaNovaCapturePolicy.canCapture(
            cameraMode = "Pro", outputIsJpeg = true, ultraHdr = false, burst = false,
            hdrBracket = false, focusBracket = false, nativeProcessing = false,
            livePhoto = false, selectedMode = LunaNovaCapturePolicy.MODE_OFF
        ))
    }

    @Test
    fun multiFrameNovaDoesNotUseCamera2Zsl() {
        assertFalse(LunaNovaCapturePolicy.shouldEnableCamera2Zsl(
            zslSupported = true, multiFrameStackSelected = true,
            postCaptureProcessingRequested = false, rawCaptureActive = false,
            livePhotoEnabled = false, oemExtensionActive = false
        ))
    }
}
