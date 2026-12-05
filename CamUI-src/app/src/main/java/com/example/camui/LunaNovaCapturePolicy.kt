package com.example.camui

/**
 * Luna Nova 1 is the only selectable multi-frame model.
 * Legacy LunaDream preference values migrate to Nova 1; old processors are never selected.
 */
internal object LunaNovaCapturePolicy {
    const val MODE_OFF = "off"
    const val MODE_NOVA_1 = "nova1"
    const val FRAME_COUNT = 8
    const val MINIMUM_FRAMES = 5
    const val OUTPUT_PIXELS = 60_000_000L

    fun normalizeMode(value: String?): String = when (value?.lowercase()?.trim()) {
        MODE_NOVA_1, "luna10", "luna20", "luna25", "luna30", "luna3", "1.0", "2.0", "3.0" ->
            MODE_NOVA_1
        else -> MODE_OFF
    }

    fun outputTargetPixels(mode: String): Long? =
        if (mode == MODE_NOVA_1) OUTPUT_PIXELS else null

    fun supportsStackedJpegCapture(
        cameraMode: String,
        imageCaptureUsesRaw: Boolean,
        ultraHdr: Boolean,
        burstMode: Boolean,
        hdrBracketMode: Boolean,
        focusBracketMode: Boolean,
        nativeProcessingEnabled: Boolean,
        livePhotoEnabled: Boolean
    ): Boolean =
        cameraMode in setOf("Photo", "Pro") &&
            !imageCaptureUsesRaw &&
            !ultraHdr &&
            !burstMode &&
            !hdrBracketMode &&
            !focusBracketMode &&
            !nativeProcessingEnabled &&
            !livePhotoEnabled

    fun shouldEnableCamera2Zsl(
        zslSupported: Boolean,
        multiFrameStackSelected: Boolean,
        postCaptureProcessingRequested: Boolean,
        rawCaptureActive: Boolean,
        livePhotoEnabled: Boolean,
        oemExtensionActive: Boolean
    ): Boolean =
        zslSupported &&
            !multiFrameStackSelected &&
            !postCaptureProcessingRequested &&
            !rawCaptureActive &&
            !livePhotoEnabled &&
            !oemExtensionActive

    fun shouldRejectRawDreamFormatMismatch(
        cameraMode: String,
        rawDreamSelected: Boolean,
        imageCaptureUsesRawJpeg: Boolean
    ): Boolean =
        cameraMode == "Pro" && rawDreamSelected && !imageCaptureUsesRawJpeg

    fun canCapture(
        cameraMode: String,
        outputIsJpeg: Boolean,
        ultraHdr: Boolean,
        burst: Boolean,
        hdrBracket: Boolean,
        focusBracket: Boolean,
        nativeProcessing: Boolean,
        livePhoto: Boolean,
        selectedMode: String
    ): Boolean =
        selectedMode == MODE_NOVA_1 &&
            cameraMode in setOf("Photo", "Pro") &&
            outputIsJpeg &&
            !ultraHdr &&
            !burst &&
            !hdrBracket &&
            !focusBracket &&
            !nativeProcessing &&
            !livePhoto
}
