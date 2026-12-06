package com.example.camui

import android.content.Context
import android.os.Environment
import android.os.StatFs

/**
 * Conservative estimate of how many completed captures fit in shared phone storage.
 * Luna Nova estimates include burst frames and the final tiled 60MP JPEG.
 */
internal object CaptureStorageEstimate {
    private const val RESERVED_BYTES = 384L * 1024L * 1024L
    private const val MB = 1024L * 1024L

    fun availableShots(
        context: Context,
        lunaNovaMode: String,
        nightShotMode: String,
        rawCaptureMode: String
    ): Int? = runCatching {
        val storageRoot = Environment.getExternalStorageDirectory()
        estimateShots(
            availableBytes = StatFs(storageRoot.absolutePath).availableBytes,
            lunaNovaMode = lunaNovaMode,
            nightShotMode = nightShotMode,
            rawCaptureMode = rawCaptureMode
        )
    }.getOrNull()

    internal fun estimateShots(
        availableBytes: Long,
        lunaNovaMode: String,
        nightShotMode: String,
        rawCaptureMode: String
    ): Int {
        val usable = (availableBytes - RESERVED_BYTES).coerceAtLeast(0L)
        // Estimate final saved JPEG/RAW size, not temporary burst frames that are deleted
        // after fusion. Nova 1 uses one fixed 60MP JPEG output target.
        val bytesPerCapture = when {
            rawCaptureMode == "raw" -> 50L * MB
            nightShotMode == "night" -> 72L * MB
            rawCaptureMode == "raw_dream" -> 55L * MB
            LunaNovaCapturePolicy.normalizeMode(lunaNovaMode) == LunaNovaCapturePolicy.MODE_NOVA_1 -> 60L * MB
            
            
            else -> 8L * MB
        }.coerceAtLeast(1L)
        return (usable / bytesPerCapture).coerceIn(0L, 999_999L).toInt()
    }
}
