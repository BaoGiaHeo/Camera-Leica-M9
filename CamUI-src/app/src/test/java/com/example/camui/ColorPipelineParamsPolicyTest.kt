package com.example.camui

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ColorPipelineParamsPolicyTest {
    @Test
    fun nightShotTonePadRequiresBothNightModeAndExplicitActivation() {
        assertFalse(isNightShotTonePadEnabled("off", true, "Pro", "off"))
        assertFalse(isNightShotTonePadEnabled("night", false, "Pro", "off"))
        assertFalse(isNightShotTonePadEnabled("night", true, "Photo", "off"))
        assertFalse(isNightShotTonePadEnabled("night", true, "Pro", "luna20"))
        assertTrue(isNightShotTonePadEnabled("night", true, "Pro", "off"))
        assertTrue(isNightShotTonePadEnabled("NIGHT", true, "PRO", "OFF"))
    }
}
