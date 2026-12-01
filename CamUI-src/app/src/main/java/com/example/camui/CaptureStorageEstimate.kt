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
        val bytesPerCapture = when {
            rawCaptureMode == "raw" -> 38L * MB
            nightShotMode == "night" -> 32L * MB + 8L * 3L * MB
            rawCaptureMode == "raw_dream" -> 30L * MB + 8L * 3L * MB
            lunaDreamMode in setOf("luna20", "luna25", "luna30") -> 60L * MB + 8L * 3L * MB
            lunaDreamMode == "luna10" -> 15L * MB + 5L * 2L * MB
            else -> 7L * MB
        }.coerceAtLeast(1L)
        return (usable / bytesPerCapture).coerceIn(0L, 999_999L).toInt()
    }
}
