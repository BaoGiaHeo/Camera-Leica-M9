package com.example.camui

/** Returns false for an absent or fully black preview snapshot. */
internal fun isUsablePreviewSnapshot(sampledArgbPixels: IntArray): Boolean {
    if (sampledArgbPixels.isEmpty()) return false
    val visiblePixels = sampledArgbPixels.count { color ->
        val red = (color shr 16) and 0xFF
        val green = (color shr 8) and 0xFF
        val blue = color and 0xFF
        // Low threshold preserves genuinely dark scenes while rejecting an all-zero
        // Surface snapshot that would otherwise freeze the whole viewfinder black.
        (red * 3 + green * 6 + blue) / 10 > 7
    }
    return visiblePixels >= 1
}


/**
 * Keep the last verified camera frame visible whenever PreviewView has no live stream.
 * During LunaDream/NightShot processing, keep the intentional frozen treatment visible
 * even while CameraX still reports STREAMING. An ordinary still capture does not freeze
 * a live stream, but it must not expose a black gap if the HAL pauses preview temporarily.
 */
internal fun shouldDisplayFrozenPreview(
    snapshotAvailable: Boolean,
    previewStreamIsStreaming: Boolean,
    isProcessing: Boolean,
    previewFreezeEffect: String,
    stillCaptureInFlight: Boolean = false
): Boolean =
    snapshotAvailable &&
        (stillCaptureInFlight || !previewStreamIsStreaming ||
            (isProcessing && previewFreezeEffect != "off"))
