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
        MODE_NOVA_1,
        // One-time preference migration only; these IDs never select a legacy processor.
        "luna10", "luna15", "luna20", "luna25", "luna26", "luna30", "luna3",
        "luna1.0", "luna1.5", "luna2.0", "luna3.0", "1.0", "1.5", "2.0", "3.0" ->
            MODE_NOVA_1
        else -> MODE_OFF
    }

    fun outputTargetPixels(mode: String): Long? =
        if (mode == MODE_NOVA_1) OUTPUT_PIXELS else null

    /**
     * Nova 1 is a same-exposure stack, not an exposure bracket. Require the shutter
     * time and ISO of every saved source frame to stay within a narrow tolerance.
     */
    fun hasConsistentExposure(
        frames: List<Pair<Double, Int>>,
        toleranceFraction: Double = 0.12
    ): Boolean {
        if (frames.size !in MINIMUM_FRAMES..FRAME_COUNT) return false
        if (!toleranceFraction.isFinite() || toleranceFraction !in 0.0..0.5) return false

        val exposureTimes = frames.map { it.first }
        val isoValues = frames.map { it.second }
        if (exposureTimes.any { !it.isFinite() || it <= 0.0 } ||
            isoValues.any { it <= 0 }
        ) return false

        fun withinTolerance(values: List<Double>): Boolean {
            val minimum = values.minOrNull() ?: return false
            val maximum = values.maxOrNull() ?: return false
            return minimum > 0.0 && maximum <= minimum * (1.0 + toleranceFraction)
        }

        return withinTolerance(exposureTimes) &&
            withinTolerance(isoValues.map(Int::toDouble))
    }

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

    fun shouldRejectRawNovaFormatMismatch(
        cameraMode: String,
        rawNovaSelected: Boolean,
        imageCaptureUsesRawJpeg: Boolean
    ): Boolean =
        cameraMode == "Pro" && rawNovaSelected && !imageCaptureUsesRawJpeg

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
