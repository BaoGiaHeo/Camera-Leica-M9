package com.example.camui

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LunaDreamCapturePolicyTest {
    private fun allowed(
        cameraMode: String,
        imageCaptureUsesRaw: Boolean = false,
        ultraHdr: Boolean = false,
        burstMode: Boolean = false,
        hdrBracketMode: Boolean = false,
        focusBracketMode: Boolean = false,
        nativeProcessingEnabled: Boolean = false,
        livePhotoEnabled: Boolean = false
    ): Boolean = LunaDreamCapturePolicy.supportsStackedJpegCapture(
        cameraMode = cameraMode,
        imageCaptureUsesRaw = imageCaptureUsesRaw,
        ultraHdr = ultraHdr,
        burstMode = burstMode,
        hdrBracketMode = hdrBracketMode,
        focusBracketMode = focusBracketMode,
        nativeProcessingEnabled = nativeProcessingEnabled,
        livePhotoEnabled = livePhotoEnabled
    )

    @Test
    fun allowsPhotoJpegCapture() {
        assertTrue(allowed("Photo"))
    }

    @Test
    fun allowsProJpegEvenWhenSavedRawPreferenceWasPreviouslySelected() {
        // The policy receives the actual CameraX output format, not the stale RAW preference.
        assertTrue(allowed("Pro", imageCaptureUsesRaw = false))
    }

    @Test
    fun ordinaryStillMayUseCamera2ZslButMultiFrameStackMustNot() {
        assertTrue(
            LunaDreamCapturePolicy.shouldEnableCamera2Zsl(
                zslSupported = true,
                multiFrameStackSelected = false,
                postCaptureProcessingRequested = false,
                rawCaptureActive = false,
                livePhotoEnabled = false,
                oemExtensionActive = false
            )
        )
        assertFalse(
            LunaDreamCapturePolicy.shouldEnableCamera2Zsl(
                zslSupported = true,
                multiFrameStackSelected = true,
                postCaptureProcessingRequested = false,
                rawCaptureActive = false,
                livePhotoEnabled = false,
                oemExtensionActive = false
            )
        )
    }

    @Test
    fun camera2ZslFallsBackWhenAnyOrdinaryStillRequirementIsMissing() {
        fun selected(
            zslSupported: Boolean = true,
            multiFrameStackSelected: Boolean = false,
            postCaptureProcessingRequested: Boolean = false,
            rawCaptureActive: Boolean = false,
            livePhotoEnabled: Boolean = false,
            oemExtensionActive: Boolean = false
        ) = LunaDreamCapturePolicy.shouldEnableCamera2Zsl(
            zslSupported, multiFrameStackSelected, rawCaptureActive, livePhotoEnabled, oemExtensionActive
        )

        assertFalse(selected(zslSupported = false))
        assertFalse(selected(multiFrameStackSelected = true))
        assertFalse(selected(postCaptureProcessingRequested = true))
        assertFalse(selected(rawCaptureActive = true))
        assertFalse(selected(livePhotoEnabled = true))
        assertFalse(selected(oemExtensionActive = true))
    }

    @Test
    fun lunaDreamNeverSelectsZeroShutterLagForItsMultiFrameStack() {
        assertFalse(
            LunaDreamCapturePolicy.shouldUseZeroShutterLag(
                zslSupported = true,
                lunaDreamJpegCapture = true,
                rawCaptureActive = false,
                livePhotoEnabled = false,
                oemExtensionActive = false
            )
        )
    }

    @Test
    fun rawDreamFormatMismatchGuardRejectsMissingRawJpegOutputInProMode() {
        assertTrue(
            LunaDreamCapturePolicy.shouldRejectRawDreamFormatMismatch(
                cameraMode = "Pro",
                rawDreamSelected = true,
                imageCaptureUsesRawJpeg = false
            )
        )
    }

    @Test
    fun rawDreamFormatMismatchGuardProtectsTheProOnlyCameraMode() {
        assertTrue(
            LunaDreamCapturePolicy.shouldRejectRawDreamFormatMismatch(
                cameraMode = "Pro",
                rawDreamSelected = true,
                imageCaptureUsesRawJpeg = false
            )
        )
        assertFalse(
            LunaDreamCapturePolicy.shouldRejectRawDreamFormatMismatch(
                cameraMode = "Pro",
                rawDreamSelected = true,
                imageCaptureUsesRawJpeg = true
            )
        )
        assertFalse(
            LunaDreamCapturePolicy.shouldRejectRawDreamFormatMismatch(
                cameraMode = "Video",
                rawDreamSelected = true,
                imageCaptureUsesRawJpeg = false
            )
        )
    }

    @Test
    fun rejectsActualRawOutput() {
        assertFalse(allowed("Pro", imageCaptureUsesRaw = true))
    }

    @Test
    fun rejectsUnsupportedCaptureCombinations() {
        assertFalse(allowed("Pro", ultraHdr = true))
        assertFalse(allowed("Pro", burstMode = true))
        assertFalse(allowed("Pro", hdrBracketMode = true))
        assertFalse(allowed("Pro", focusBracketMode = true))
        assertFalse(allowed("Pro", nativeProcessingEnabled = true))
        assertFalse(allowed("Pro", livePhotoEnabled = true))
        assertFalse(allowed("Video"))
    }
}
