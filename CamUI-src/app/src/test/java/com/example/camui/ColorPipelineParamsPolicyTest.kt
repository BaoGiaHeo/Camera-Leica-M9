package com.example.camui

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ColorPipelineParamsPolicyTest {
    @Test
    fun nightShotTonePadRequiresBothNightModeAndExplicitActivation() {
        assertFalse(isNightShotTonePadEnabled("off", true))
        assertFalse(isNightShotTonePadEnabled("night", false))
        assertTrue(isNightShotTonePadEnabled("night", true))
        assertTrue(isNightShotTonePadEnabled("NIGHT", true))
    }
}
