package com.example.camui

/**
 * True while CameraX still owns a request, a computational frame stack, or a final export.
 * A camera rebind must wait for all these leases before calling ProcessCameraProvider.unbindAll().
 */
internal fun isCameraGraphBusy(
    captureSubmissionInFlight: Boolean,
    capturePipelineInFlight: Boolean,
    burstMode: Boolean,
    processing: Boolean,
    multiFrameHoldActive: Boolean,
    nightShotCaptureInProgress: Boolean,
    livePhotoCaptureInProgress: Boolean,
    starTrailCaptureInProgress: Boolean,
    bracketCaptureActive: Boolean,
    zoomInteractionInFlight: Boolean = false
): Boolean =
    captureSubmissionInFlight ||
        capturePipelineInFlight ||
        burstMode ||
        processing ||
        multiFrameHoldActive ||
        nightShotCaptureInProgress ||
        livePhotoCaptureInProgress ||
        starTrailCaptureInProgress ||
        bracketCaptureActive ||
        zoomInteractionInFlight
