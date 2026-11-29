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
}
