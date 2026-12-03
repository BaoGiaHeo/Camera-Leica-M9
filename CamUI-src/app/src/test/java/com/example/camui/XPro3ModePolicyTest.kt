package com.example.camui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class XPro3ModePolicyTest {
    @Test fun onlyFujifilmLooksAreAvailableInXProMode() {
        val values = listOf(
            "fuji_provia" to "Fujifilm Provia",
            "builtin_camera_look:fujifilm_velvia" to "Velvia",
            "leica_natural" to "Leica Natural",
            "sony_cine" to "Sony S-Cinetone",
            "fujifilm_acros" to "Fujifilm Acros"
        )
        assertEquals(
            listOf(values[0], values[1], values[4]),
            XPro3ModePolicy.visibleFujifilmLooks(values)
        )
    }

    @Test fun includesFujifilmEntriesFromImportedCameraCatalog() {
        val imported = listOf(
            "1300003" to "FJ",
            "catalog:1300016" to "X-Pro3 01",
            "source_1300017" to "X-Pro3 02",
            "1300002" to "CN",
            "1300009" to "KD"
        )
        assertEquals(
            imported.take(3),
            XPro3ModePolicy.visibleFujifilmLooks(imported)
        )
    }

    @Test fun recognizesImportedCustomLutsByFujifilmCategory() {
        assertTrue(XPro3ModePolicy.isFujifilmLook("camera_lut:custom-id", "Fujifilm"))
        assertFalse(XPro3ModePolicy.isFujifilmLook("camera_lut:custom-id", "Imported LUT"))
        assertFalse(XPro3ModePolicy.isFujifilmLook("camera_lut:custom-id", "Leica"))
    }

    @Test fun onlyLicensedFujifilmPngLutsEnterHalfMode() {
        val imported = listOf(
            "camera_lut:cc-id" to "Fujifilm",
            "camera_lut:nc-id" to "Fujifilm",
            "camera_lut:autumn-id" to "Other",
            "camera_lut:sony-id" to "Sony"
        )
        assertEquals(
            imported.take(2),
            imported.filter { (id, category) -> XPro3ModePolicy.isFujifilmLook(id, category) }
        )
    }

    @Test fun xProDisablesComputationalCaptureModes() {
        assertFalse(XPro3ModePolicy.allowsLunaDream(true))
        assertFalse(XPro3ModePolicy.allowsNightShot(true))
        assertFalse(XPro3ModePolicy.allowsRawDream(true))
        assertTrue(XPro3ModePolicy.allowsLunaDream(false))
        assertTrue(XPro3ModePolicy.allowsNightShot(false))
    }

    @Test fun zoomSpeedAcceleratesDuringHold() {
        assertTrue(XPro3ModePolicy.zoomSpeed(0L) > 1.0f)
        assertTrue(XPro3ModePolicy.zoomSpeed(450L) > XPro3ModePolicy.zoomSpeed(0L))
        assertEquals(XPro3ModePolicy.zoomSpeed(450L), XPro3ModePolicy.zoomSpeed(5_000L), 0.0001f)
    }
}
