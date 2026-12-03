package com.example.camui

import android.os.PowerManager

/** A display refresh ceiling used only when Android reports sustained thermal pressure. */
internal fun isThermallyConstrained(thermalStatus: Int): Boolean =
    thermalStatus >= PowerManager.THERMAL_STATUS_MODERATE

/**
 * Keep the display at its fastest supported mode while cool. At MODERATE or hotter,
 * prefer 60 Hz (or the closest lower supported mode) to reduce display/compositor power.
 */
internal fun selectThermalRefreshRate(
    supportedRefreshRates: List<Float>,
    thermalStatus: Int
): Float? {
    val validRates = supportedRefreshRates.filter { it.isFinite() && it > 0f }
    if (validRates.isEmpty()) return null
    if (!isThermallyConstrained(thermalStatus)) return validRates.maxOrNull()
    return validRates.filter { it <= 60.5f }.maxOrNull() ?: validRates.minOrNull()
}
