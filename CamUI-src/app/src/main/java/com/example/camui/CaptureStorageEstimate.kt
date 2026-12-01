package com.example.camui

import android.content.Context
import android.os.Environment
import android.os.StatFs

/**
 * Conservative estimate of how many completed captures fit in shared phone storage.
 * LunaDream estimates include temporary burst frames as well as the final JPEG.
 */
internal object CaptureStorageEstimate {
    private const val RESERVED_BYTES = 384L * 1024L * 1024L
    private const val MB = 1024L * 1024L

    fun availableShots(
        context: Context,
        lunaDreamMode: String,
        nightShotMode: String,
        rawCaptureMode: String
    ): Int? = runCatching {
        val storageRoot = Environment.getExternalStorageDirectory()
        estimateShots(
            availableBytes = StatFs(storageRoot.absolutePath).availableBytes,
            lunaDreamMode = lunaDreamMode,
            nightShotMode = nightShotMode,
            rawCaptureMode = rawCaptureMode
        )
    }.getOrNull()

    internal fun estimateShots(
        availableBytes: Long,
        lunaDreamMode: String,
        nightShotMode: String,
        rawCaptureMode: String
    ): Int {
        val usable = (availableBytes - RESERVED_BYTES).coerceAtLeast(0L)
        // Estimate final saved JPEG/RAW size, not temporary burst frames that are deleted
        // after fusion. The three LunaDream levels have different target resolutions.
        val bytesPerCapture = when {
            rawCaptureMode == "raw" -> 50L * MB
            nightShotMode == "night" -> 72L * MB
            rawCaptureMode == "raw_dream" -> 55L * MB
            lunaDreamMode in setOf("luna30", "luna3", "3.0") -> 140L * MB
            lunaDreamMode in setOf("luna20", "luna25", "2.0") -> 86L * MB
            lunaDreamMode == "luna10" -> 42L * MB
            else -> 8L * MB
        }.coerceAtLeast(1L)
        return (usable / bytesPerCapture).coerceIn(0L, 999_999L).toInt()
    }
}
