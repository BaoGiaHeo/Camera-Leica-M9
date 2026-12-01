package com.example.camui

import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Formats watermark shutter metadata in seconds.
 * The camera-derived capture label is used when EXIF is implausible or sharply conflicts
 * with the captured shutter value. This formats display text only; original EXIF is untouched.
 */
internal object WatermarkShutterFormatter {
    private const val MIN_EXPOSURE_SECONDS = 0.000001
    private const val MAX_EXPOSURE_SECONDS = 3_600.0
    private const val MAX_EXIF_FALLBACK_RELATIVE_ERROR = 0.50

    fun format(exifExposureTime: String?, cameraShutter: String?): String {
        val exifSeconds = parseSeconds(exifExposureTime)
            ?.takeIf { it in MIN_EXPOSURE_SECONDS..MAX_EXPOSURE_SECONDS }
        val cameraSeconds = parseSeconds(cameraShutter)
            ?.takeIf { it in MIN_EXPOSURE_SECONDS..MAX_EXPOSURE_SECONDS }

        val selectedSeconds = when {
            exifSeconds != null && cameraSeconds != null -> {
                val relativeError = abs(exifSeconds - cameraSeconds) /
                    maxOf(exifSeconds, cameraSeconds)
                if (relativeError > MAX_EXIF_FALLBACK_RELATIVE_ERROR) cameraSeconds
                else exifSeconds
            }
            exifSeconds != null -> exifSeconds
            cameraSeconds != null -> cameraSeconds
            else -> null
        }

        if (selectedSeconds != null) return formatSeconds(selectedSeconds)
        return cameraShutter?.trim()?.takeIf { it.equals("AUTO", ignoreCase = true) } ?: ""
    }

    private fun parseSeconds(value: String?): Double? {
        val raw = value?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val normalized = raw
            .replace(Regex("(?i)s$"), "")
            .removeSuffix("\"")
            .trim()
        val slash = normalized.indexOf('/')
        val seconds = if (slash >= 0) {
            if (slash != normalized.lastIndexOf('/')) return null
            val numerator = normalized.substring(0, slash).trim().toDoubleOrNull() ?: return null
            val denominator = normalized.substring(slash + 1).trim().toDoubleOrNull() ?: return null
            if (denominator == 0.0) return null
            numerator / denominator
        } else {
            normalized.toDoubleOrNull() ?: return null
        }
        return seconds.takeIf { it.isFinite() && it > 0.0 }
    }

    private fun formatSeconds(seconds: Double): String {
        return if (seconds >= 0.4) {
            val number = String.format(java.util.Locale.US, "%.1f", seconds).removeSuffix(".0")
            number + "S"
        } else {
            "1/" + (1.0 / seconds).roundToInt().coerceAtLeast(1) + "S"
        }
    }
}
