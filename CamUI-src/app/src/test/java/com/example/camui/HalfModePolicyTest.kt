package com.example.camui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class HalfModePolicyTest {
    @Test
    fun onlyFujifilmLooksRemainVisibleAndOriginalIsFirst() {
        val result = HalfModePolicy.visibleFilters(
            listOf(
                "None" to "Original",
                "Provia" to "Provia",
                "fuji_classic" to "Fujifilm Classic",
                "kodak_portra" to "Portra 400",
                "hasselblad_blue" to "Hasselblad Blue"
            )
        )
        assertEquals("None", result.first().first)
        assertEquals(listOf("None", "Provia", "fuji_classic"), result.map { it.first })
    }

    @Test
    fun halfModeDisablesLunaDreamAndNightShot() {
        assertFalse(HalfModePolicy.allowsLunaDream())
        assertFalse(HalfModePolicy.allowsNightShot())
        assertEquals("off", HalfModePolicy.normalizeLunaDream("luna20"))
        assertEquals("off", HalfModePolicy.normalizeNightShot("night"))
    }
}
