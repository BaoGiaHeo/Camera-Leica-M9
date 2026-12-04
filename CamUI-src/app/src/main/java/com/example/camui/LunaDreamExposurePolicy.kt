package com.example.camui

import kotlin.math.max

internal enum class LunaDreamExposureCheck {
    CONSISTENT,
    MISSING_METADATA,
    INCOMPLETE_METADATA,
    EXPOSURE_MISMATCH
}

/** Strict same-exposure guard for multi-frame denoise/deghost; it never applies exposure gain. */
internal fun checkLunaDreamSameExposure(
    exifFrames: List<Map<String, String>>,
    maximumRelativeDifference: Double = 0.12
): LunaDreamExposureCheck {
    if (exifFrames.size < 2 || !maximumRelativeDifference.isFinite() || maximumRelativeDifference !in 0.0..0.5) {
        return LunaDreamExposureCheck.INCOMPLETE_METADATA
    }

    fun rational(value: String?): Double? {
        val raw = value?.trim()?.replace(',', '.') ?: return null
        val slash = raw.indexOf('/')
        val parsed = if (slash >= 0) {
            val numerator = raw.substring(0, slash).trim().toDoubleOrNull() ?: return null
            val denominator = raw.substring(slash + 1).trim().toDoubleOrNull() ?: return null
            if (denominator == 0.0) return null
            numerator / denominator
        } else raw.toDoubleOrNull() ?: return null
        return parsed.takeIf { it.isFinite() && it > 0.0 }
    }

    fun shutterIso(attributes: Map<String, String>): Double? {
        val seconds = rational(attributes["ExposureTime"]) ?: return null
        val iso = rational(attributes["ISOSpeedRatings"]) ?: return null
        return (seconds * iso).takeIf { it.isFinite() && it > 0.0 }
    }

    val shutterIsoValues = exifFrames.map(::shutterIso)
    if (shutterIsoValues.all { it == null }) return LunaDreamExposureCheck.MISSING_METADATA
    if (shutterIsoValues.any { it == null }) return LunaDreamExposureCheck.INCOMPLETE_METADATA

    // Compare aperture too only when every frame reports it. Mixed availability would
    // make the comparison inconsistent, so it fails closed rather than assuming f/1.
    val apertures = exifFrames.map { rational(it["FNumber"]) }
    if (apertures.any { it != null } && apertures.any { it == null }) {
        return LunaDreamExposureCheck.INCOMPLETE_METADATA
    }
    val knownShutterIso = shutterIsoValues.filterNotNull()
    val values = if (apertures.all { it != null }) {
        knownShutterIso.indices.map { index ->
            val aperture = apertures[index] ?: return LunaDreamExposureCheck.INCOMPLETE_METADATA
            (knownShutterIso[index] / (aperture * aperture)).takeIf { it.isFinite() && it > 0.0 }
        }
    } else knownShutterIso.map { it.takeIf { value -> value.isFinite() && value > 0.0 } }
    if (values.all { it == null }) return LunaDreamExposureCheck.MISSING_METADATA
    if (values.any { it == null }) return LunaDreamExposureCheck.INCOMPLETE_METADATA
    val known = values.filterNotNull()
    val low = known.minOrNull() ?: return LunaDreamExposureCheck.MISSING_METADATA
    val high = known.maxOrNull() ?: return LunaDreamExposureCheck.MISSING_METADATA
    if (low <= 0.0 || high / max(low, 1e-12) - 1.0 > maximumRelativeDifference) {
        return LunaDreamExposureCheck.EXPOSURE_MISMATCH
    }
    return LunaDreamExposureCheck.CONSISTENT
}
