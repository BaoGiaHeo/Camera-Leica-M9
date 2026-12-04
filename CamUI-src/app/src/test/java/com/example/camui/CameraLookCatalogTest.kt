package com.example.camui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CameraLookCatalogTest {
    @Test
    fun routesAllTwentyTwoNewLooksAndExistingPortra160ToOriginalClu1Tables() {
        val ids = listOf(
            "camera_looks_fujifilm_cc_ii", "camera_looks_pearl_glow", "camera_looks_pocket",
            "camera_looks_fujifilm_nn", "camera_looks_fujifilm_nc", "camera_looks_ricoh_positive_film",
            "camera_looks_ricoh_negative_film", "camera_looks_all_round_400", "camera_looks_hasselblad_blue",
            "camera_looks_kodak_5207", "camera_looks_fujifilm_cc", "camera_looks_800t_cool_tone",
            "camera_looks_fujifilm_c200", "camera_looks_g7x_ii", "camera_looks_kodak_5219",
            "camera_looks_classic_u", "camera_looks_g12", "camera_looks_kodak_positive_64",
            "color_film_portra_160", "camera_looks_hasselblad_blue_ii",
            "camera_looks_panasonic_s9_warm_tone", "camera_looks_ricoh_gr_iii", "camera_looks_sigma_bf"
        )
        assertTrue(suppliedCameraLookLutCatalogIsValid())
        assertEquals((0..22).toList(), ids.map { requireNotNull(suppliedCameraLookLutIndex(it)) })
        assertEquals(
            SUPPLIED_CAMERA_LOOK_LUT_PREFIX + "color_film_portra_160",
            builtInCameraLookPreset("color_film_portra_160")
        )
        assertEquals(
            SUPPLIED_CAMERA_LOOK_LUT_PREFIX + "camera_looks_fujifilm_cc_ii",
            builtInCameraLookPreset("camera_looks_fujifilm_cc_ii")
        )
    }

    @Test
    fun translatesImportedFujifilmSourceFilterNamesToEnglish() {
        assertEquals("Fujifilm FJ", englishSourceFujifilmFilterName("1300003", "FJ"))
        assertEquals(
            "Fujifilm X-Pro3 Classic Negative",
            englishSourceFujifilmFilterName("source_1300016", "X-Pro3 01")
        )
        assertEquals(
            "Fujifilm X-Pro3 Film Look",
            englishSourceFujifilmFilterName("catalog:1300017", "X-Pro3 02")
        )
        assertEquals("Imported", englishSourceFujifilmFilterName("9999999", "Imported"))
    }

    @Test
    fun licensedImportedLutReplacesBuiltInEntryWithTheSameNormalizedName() {
        val merged = mergeCameraLookPresetsPreferImported(
            builtIn = listOf(
                "builtin:fuji_cc" to "Fujifilm CC",
                "builtin:portra" to "Portra 400"
            ),
            imported = listOf(
                "camera_lut:new_cc" to "  FUJIFILM-C.C. ",
                "camera_lut:new_acros" to "Fujifilm Acros"
            )
        )

        assertEquals(
            listOf("camera_lut:new_cc", "camera_lut:new_acros", "builtin:portra"),
            merged.map { it.first }
        )
    }

    @Test
    fun selectedBuiltInLookMovesToSameNameLicensedReplacement() {
        val imported = listOf(
            "camera_lut:new_cc" to "FUJIFILM C.C.",
            "camera_lut:new_acros" to "Fujifilm Acros"
        )

        assertEquals(
            "camera_lut:new_cc",
            findImportedCameraLookReplacement("Fujifilm CC", imported)
        )
        assertEquals(null, findImportedCameraLookReplacement("Portra 400", imported))
        assertEquals(null, findImportedCameraLookReplacement("   ", imported))
    }

    @Test
    fun keepsAllNinetyFiveBuiltInLookNamesAndTheirCategories() {
        val catalog = builtInCameraLookCatalog()
        assertEquals(95, catalog.size)
        assertEquals(95, catalog.map { it.second }.distinct().size)
        assertEquals(
            setOf("fujifilm", "color_film", "classic", "bw", "leica", "hasselblad", "zeiss", "sony", "cinema_log", "basic", "camera_looks", "cloud_filters"),
            catalog.map { it.first }.toSet()
        )
        assertTrue(catalog.all { (category, name) -> category.isNotBlank() && name.isNotBlank() })
    }
}
