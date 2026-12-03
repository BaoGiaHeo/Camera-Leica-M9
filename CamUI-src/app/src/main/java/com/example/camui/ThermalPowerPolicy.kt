package com.example.camui

import android.os.PowerManager

/** A display refresh ceiling used only when Android reports sustained thermal pressure. */
internal fun isThermallyConstrained(thermalStatus: Int): Boolean =
    thermalStatus >= PowerManager.THERMAL_STATUS_LIGHT

/**
 * Keep the display at its fastest supported mode while cool. At LIGHT, cap it at 90 Hz;
 * at MODERATE or hotter, prefer 60 Hz (or the closest lower supported mode).
 */
internal fun selectThermalRefreshRate(
    supportedRefreshRates: List<Float>,
    thermalStatus: Int
): Float? {
    val validRates = supportedRefreshRates.filter { it.isFinite() && it > 0f }
    if (validRates.isEmpty()) return null
    if (thermalStatus >= PowerManager.THERMAL_STATUS_MODERATE) {
        return validRates.filter { it <= 60.5f }.maxOrNull() ?: validRates.minOrNull()
    }
    if (thermalStatus >= PowerManager.THERMAL_STATUS_LIGHT) {
        return validRates.filter { it <= 90.5f }.maxOrNull() ?: validRates.minOrNull()
    }
    return validRates.maxOrNull()
}
