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
