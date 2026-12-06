package com.example.camui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LicensedWatermarkRendererPolicyTest {
    @Test
    fun templateKeysAreUniquePathSegments() {
        assertTrue(LicensedWatermarkRenderer.isSafeTemplateKey("classic/17"))
        assertTrue(LicensedWatermarkRenderer.isSafeTemplateKey("leica_17u/1747017"))
        assertFalse(LicensedWatermarkRenderer.isSafeTemplateKey("../classic/17"))
        assertFalse(LicensedWatermarkRenderer.isSafeTemplateKey("classic/../17"))
        assertFalse(LicensedWatermarkRenderer.isSafeTemplateKey("/classic/17"))
    }

    @Test
    fun locationDisabledSelectsLocationFreeVariantWhenPresent() {
        assertEquals("layout_loc_off", LicensedWatermarkRenderer.chooseVariantKey(
            listOf("layout", "layout_loc_off"), locationEnabled = false
        ))
    }

    @Test
    fun defaultVariantUsesCanonicalLayoutWhenAvailable() {
        assertEquals("layout", LicensedWatermarkRenderer.chooseVariantKey(
            listOf("outer_border_left", "layout", "outer_border_right"), locationEnabled = true
        ))
    }

    @Test
    fun fallbackVariantIsDeterministic() {
        assertEquals("bottom", LicensedWatermarkRenderer.chooseVariantKey(
            listOf("bottom", "center", "top"), locationEnabled = true
        ))
    }

    @Test
    fun watermarkTemplateScaleIsSmallerAndHonorsUserSizeControl() {
        val normal = licensedWatermarkRenderScale(1200, 1f)
        val smaller = licensedWatermarkRenderScale(1200, 0.9f)
        val larger = licensedWatermarkRenderScale(1200, 1.1f)
        assertTrue(normal < (1200f / 400f))
        assertTrue(smaller < normal)
        assertTrue(larger > normal)
        assertEquals(0.68f, normal / (1200f / 400f), 0.0001f)
    }

    @Test
    fun genericLogoPlaceholderIsOnlyFujifilmBrandedForFujiGroups() {
        assertTrue(isFujifilmWatermarkGroup("Fujifilm"))
        assertTrue(isFujifilmWatermarkGroup("fuji"))
        assertFalse(isFujifilmWatermarkGroup("Leica"))
        assertFalse(isFujifilmWatermarkGroup("Film"))
        assertFalse(isFujifilmWatermarkGroup("Disney"))
    }
}
