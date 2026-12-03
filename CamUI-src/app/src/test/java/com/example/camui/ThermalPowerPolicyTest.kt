package com.example.camui

import android.os.PowerManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ThermalPowerPolicyTest {
    @Test
    fun coolDeviceCanUseHighestRefreshMode() {
        assertEquals(
            120f,
            selectThermalRefreshRate(
                listOf(60f, 90f, 120f),
                PowerManager.THERMAL_STATUS_NONE
            )!!,
            0.01f
        )
        assertFalse(isThermallyConstrained(PowerManager.THERMAL_STATUS_NONE))
        assertTrue(isThermallyConstrained(PowerManager.THERMAL_STATUS_LIGHT))
    }

    @Test
    fun lightThermalStateUsesNinetyHertzWhenSupported() {
        assertEquals(
            90f,
            selectThermalRefreshRate(
                listOf(60f, 90f, 120f),
                PowerManager.THERMAL_STATUS_LIGHT
            )!!,
            0.01f
        )
    }

    @Test
    fun warmOrHotDeviceUsesSixtyHertzWhenSupported() {
        assertEquals(
            60f,
            selectThermalRefreshRate(
                listOf(60f, 90f, 120f),
                PowerManager.THERMAL_STATUS_MODERATE
            )!!,
            0.01f
        )
        assertEquals(
            60f,
            selectThermalRefreshRate(
                listOf(60f, 90f, 120f),
                PowerManager.THERMAL_STATUS_SEVERE
            )!!,
            0.01f
        )
        assertTrue(isThermallyConstrained(PowerManager.THERMAL_STATUS_MODERATE))
    }

    @Test
    fun fallsBackToLowestSupportedModeWhenSixtyIsUnavailable() {
        assertEquals(
            90f,
            selectThermalRefreshRate(
                listOf(90f, 120f),
                PowerManager.THERMAL_STATUS_CRITICAL
            )!!,
            0.01f
        )
    }

    @Test
    fun invalidRefreshRatesAreIgnored() {
        assertNull(selectThermalRefreshRate(emptyList(), PowerManager.THERMAL_STATUS_NONE))
        assertNull(selectThermalRefreshRate(listOf(Float.NaN, 0f, -1f), PowerManager.THERMAL_STATUS_MODERATE))
        assertEquals(
            120f,
            selectThermalRefreshRate(
                listOf(Float.NaN, -1f, 120f),
                PowerManager.THERMAL_STATUS_NONE
            )!!,
            0.01f
        )
    }
}
