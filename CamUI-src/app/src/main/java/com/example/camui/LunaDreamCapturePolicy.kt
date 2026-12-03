package com.example.camui

internal data class LunaDreamOutputTarget(
    val targetPixels: Long
)

/** One source of truth for the model picker and the final JPEG output pipeline. */
internal fun lunaDreamOutputTarget(modeId: String): LunaDreamOutputTarget? = when (modeId) {
    "luna10" -> LunaDreamOutputTarget(Tuning.LUNA_DREAM_10_MAX_OUTPUT_PIXELS)
    "luna20" -> LunaDreamOutputTarget(Tuning.LUNA_DREAM_20_MAX_OUTPUT_PIXELS)
    else -> null
}

/**
 * Calculate the output dimensions using the same pure geometry function as the JPEG writer.
 * The virtual source only supplies a center-crop rectangle; no bitmap is allocated here.
 */
internal fun lunaDreamOutputDimensions(
    modeId: String,
    targetHeightOverWidth: Float
): Pair<Int, Int>? {
    val target = lunaDreamOutputTarget(modeId) ?: return null
    val safeRatio = targetHeightOverWidth.takeIf { it.isFinite() && it > 0f } ?: (3f / 4f)
    val alignment = if (target.targetPixels >= Tuning.LUNA_DREAM_20_MAX_OUTPUT_PIXELS) 16 else 1
    val geometry = PhotoOutputGeometry.calculate(
        sourceWidth = 65_000,
        sourceHeight = 65_000,
        targetPixels = target.targetPixels,
        targetHeightOverWidth = safeRatio,
        dimensionAlignment = alignment
    )
    return geometry.outputWidth to geometry.outputHeight
}

/**
 * Eligibility for multi-frame LunaDream processing. The actual CameraX output format is
 * authoritative; a remembered RAW preference must not reject a JPEG-only Pro capture.
 */
internal object LunaDreamCapturePolicy {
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
        (cameraMode == "Photo" || cameraMode == "Pro") &&
            !imageCaptureUsesRaw &&
            !ultraHdr &&
            !burstMode &&
            !hdrBracketMode &&
            !focusBracketMode &&
            !nativeProcessingEnabled &&
            !livePhotoEnabled

    /**
     * Camera2 ZSL is kept for ordinary stills only. Multi-frame stacks submit a sequence
     * of ImageCapture requests on the same CameraGraph; on affected CameraX devices the
     * ZSL reprocessing graph closes while the queue is active and cancels the first request.
     */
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

    /** A multi-frame LunaDream stack always uses CameraX MINIMIZE_LATENCY, never ZSL. */
    fun shouldUseZeroShutterLag(
        zslSupported: Boolean,
        lunaDreamJpegCapture: Boolean,
        rawCaptureActive: Boolean,
        livePhotoEnabled: Boolean,
        oemExtensionActive: Boolean
    ): Boolean = false

    /** RAW+JPEG capability check applies to the app's Pro capture path. */
    fun shouldRejectRawDreamFormatMismatch(
        cameraMode: String,
        rawDreamSelected: Boolean,
        imageCaptureUsesRawJpeg: Boolean
    ): Boolean =
        cameraMode == "Pro" && rawDreamSelected && !imageCaptureUsesRawJpeg
}
