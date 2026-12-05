package com.example.camui

internal object LunaNovaCapturePolicy {
    const val MODE_OFF = "off"
    const val MODE_NOVA_1 = "nova1"
    const val FRAME_COUNT = 8
    const val MINIMUM_FRAMES = 5
    const val OUTPUT_PIXELS = 60_000_000L

    fun normalizeMode(value: String?): String =
        if (value == MODE_NOVA_1) MODE_NOVA_1 else MODE_OFF

    fun outputTargetPixels(mode: String): Long? =
        if (mode == MODE_NOVA_1) OUTPUT_PIXELS else null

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
