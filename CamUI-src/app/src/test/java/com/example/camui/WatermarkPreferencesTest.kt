package com.example.camui

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WatermarkPreferencesTest {
    @Test fun missingPreferenceDefaultsToEnabled() {
        assertTrue(WatermarkPreferences.resolveEnabled(null))
    }
    @Test fun explicitUserOffIsPreserved() {
        assertFalse(WatermarkPreferences.resolveEnabled(false))
    }
    @Test fun explicitUserOnIsPreserved() {
        assertTrue(WatermarkPreferences.resolveEnabled(true))
    }

    @Test fun watermarkBitmapPreflightUsesSystemMemoryHeadroom() {
        val mib = 1024L * 1024L
        assertTrue(
            hasWatermarkSystemMemoryHeadroom(
                requiredBytes = 600L * mib,
                availableBytes = 1024L * mib,
                lowMemoryThresholdBytes = 256L * mib,
                lowMemory = false
            )
        )
    }

    @Test fun watermarkBitmapPreflightRejectsLowOrInsufficientSystemMemory() {
        val mib = 1024L * 1024L
        assertFalse(
            hasWatermarkSystemMemoryHeadroom(
                requiredBytes = 600L * mib,
                availableBytes = 1024L * mib,
                lowMemoryThresholdBytes = 256L * mib,
                lowMemory = true
            )
        )
        assertFalse(
            hasWatermarkSystemMemoryHeadroom(
                requiredBytes = 800L * mib,
                availableBytes = 1024L * mib,
                lowMemoryThresholdBytes = 256L * mib,
                lowMemory = false
            )
        )
    }
}
