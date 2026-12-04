package com.example.camui

/**
 * Legacy film-look groups retained as the 95 selectable app-authored film recipes.
 * The separate 41-entry archive catalog is optional and does not gate these entries.
 */
internal data class BuiltInCameraLookGroupDefinition(
    val id: String,
    val presets: List<String>
)

internal val builtInCameraLookGroupDefinitions = listOf(
    BuiltInCameraLookGroupDefinition("fujifilm", listOf(
        "Provia", "Velvia", "Astia", "Classic Chrome", "Classic Neg", "Eterna",
        "Pro Neg Std", "Pro Neg Hi", "Nostalgic Neg", "Reala Ace", "Bleach Bypass", "Acros"
    )),
    BuiltInCameraLookGroupDefinition("color_film", listOf(
        "Portra 160", "Portra 400", "Portra 800", "Gold 200", "Ektar 100",
        "Kodachrome 64", "ColorPlus 200", "CineStill 800T", "Vision3 250D",
        "Vision3 500T", "400H", "Ektachrome 100"
    )),
    BuiltInCameraLookGroupDefinition("classic", listOf(
        "Kodak Portra 400", "Agfa", "Kodak Gold", "Fuji 400"
    )),
    BuiltInCameraLookGroupDefinition("bw", listOf("Tri-X 400", "T-Max 400", "Monochrome")),
    BuiltInCameraLookGroupDefinition("leica", listOf("Leica Vivid", "Leica Natural", "Leica Mono")),
    BuiltInCameraLookGroupDefinition("hasselblad", listOf("Hasselblad HNCS")),
    BuiltInCameraLookGroupDefinition("zeiss", listOf("Zeiss Cool", "Zeiss Warm")),
    BuiltInCameraLookGroupDefinition("sony", listOf("Sony S-Cinetone", "Sony S-Log3")),
    BuiltInCameraLookGroupDefinition("cinema_log", listOf("Cine Tone", "Cinematic Log", "Soft Log")),
    BuiltInCameraLookGroupDefinition("basic", listOf("Vivid", "Natural", "Cool", "Warm")),
    BuiltInCameraLookGroupDefinition("camera_looks", listOf(
        "Fujifilm CC II",
        "Pearl Glow",
        "Pocket",
        "Fujifilm NN",
        "Fujifilm NC",
        "Ricoh Positive Film",
        "Ricoh Negative Film",
        "All-Round 400",
        "Hasselblad Blue",
        "Kodak 5207",
        "Fujifilm CC",
        "800T Cool Tone",
        "Fujifilm C200",
        "G7X II",
        "Kodak 5219",
        "Classic U",
        "G12",
        "Kodak Positive 64",
        "Hasselblad Blue II",
        "Panasonic S9 Warm Tone",
        "Ricoh GR III",
        "Sigma BF"
    )),
    BuiltInCameraLookGroupDefinition("cloud_filters", listOf(
        "High-Contrast Monochrome",
        "Brown Fade",
        "Blue Monochrome",
        "Dream Blossom",
        "Distinct",
        "Black & Gold",
        "Cool White",
        "Original Portrait",
        "Classic",
        "Crimson Glow",
        "Distant Mountain Teal",
        "Neutral",
        "Cream",
        "Clean White",
        "Bright Shine",
        "Fresh",
        "Clarity",
        "Korean Film",
        "Besson",
        "Freehand Brushwork",
        "High Contrast",
        "High Texture",
        "Reversal",
        "Monsoon",
        "Kyoto",
        "Relaxed",
        "Old Alley"
    ))
)

/**
 * Merge the new licensed LUTs ahead of the app's older catalog.
 *
 * A preset ID is an implementation detail and changes between sources; use a
 * normalized display name for duplicate detection so the newly supplied LUT
 * replaces the old app entry instead of appearing twice.
 */
private fun cameraLookDisplayNameKey(displayName: String): String =
    java.text.Normalizer.normalize(
        displayName.trim(),
        java.text.Normalizer.Form.NFKC
    ).lowercase(java.util.Locale.ROOT).filter(Char::isLetterOrDigit)

/** Resolve a previously selected built-in entry to its same-name licensed replacement. */
internal fun findImportedCameraLookReplacement(
    selectedDisplayName: String,
    imported: List<Pair<String, String>>
): String? {
    val selectedKey = cameraLookDisplayNameKey(selectedDisplayName)
    if (selectedKey.isEmpty()) return null
    return imported.firstOrNull { (_, displayName) ->
        cameraLookDisplayNameKey(displayName) == selectedKey
    }?.first
}

internal fun mergeCameraLookPresetsPreferImported(
    builtIn: List<Pair<String, String>>,
    imported: List<Pair<String, String>>
): List<Pair<String, String>> {
    val seenNames = HashSet<String>()
    return (imported + builtIn).filter { (_, displayName) ->
        val key = cameraLookDisplayNameKey(displayName)
        key.isNotEmpty() && seenNames.add(key)
    }
}

/** Stable names and category IDs for legacy regression tests. */
internal fun builtInCameraLookCatalog(): List<Pair<String, String>> =
    builtInCameraLookGroupDefinitions.flatMap { group -> group.presets.map { group.id to it } }

internal data class BuiltInCameraLutDefinition(
    val id: String,
    val name: String,
    val categoryId: String,
    val categoryName: String,
    /** Exact relative entry path inside camera_lut_pack.zip. */
    val archivePath: String
)

internal const val BUILT_IN_CAMERA_LUT_PREFIX = "builtin_camera_lut:"

internal fun builtInCameraLutPreset(id: String): String = BUILT_IN_CAMERA_LUT_PREFIX + id

internal fun builtInCameraLutId(preset: String): String? =
    preset.removePrefix(BUILT_IN_CAMERA_LUT_PREFIX)
        .takeIf { preset.startsWith(BUILT_IN_CAMERA_LUT_PREFIX) }

internal fun builtInCameraLutDefinition(id: String): BuiltInCameraLutDefinition? =
    builtInCameraLutDefinitions.firstOrNull { it.id == id }

/**
 * Names are English translations of the seven supplied Chinese .cube filenames;
 * abbreviations in the .bin filenames are preserved rather than guessing expansions.
 */
internal val builtInCameraLutDefinitions = listOf(
    BuiltInCameraLutDefinition("fuji_acros", "Fujifilm Acros", "fujifilm", "Fujifilm", "lut_fuji_acros.bin"),
    BuiltInCameraLutDefinition("fuji_chrome", "Fujifilm Chrome", "fujifilm", "Fujifilm", "lut_fuji_chrome.bin"),
    BuiltInCameraLutDefinition("fuji_classic_negative", "Fujifilm Classic Negative", "fujifilm", "Fujifilm", "lut_fuji_cneg.bin"),
    BuiltInCameraLutDefinition("fuji_nostalgic_negative", "Fujifilm Nostalgic Negative", "fujifilm", "Fujifilm", "lut_fuji_nn.bin"),
    BuiltInCameraLutDefinition("fuji_pro_neg_hi", "Fujifilm Pro Neg Hi", "fujifilm", "Fujifilm", "lut_fuji_pnh.bin"),

    BuiltInCameraLutDefinition("hasselblad_hb", "Hasselblad HB", "hasselblad", "Hasselblad", "lut_hassel_hb.bin"),
    BuiltInCameraLutDefinition("hasselblad_hc", "Hasselblad HC", "hasselblad", "Hasselblad", "lut_hassel_hc.bin"),
    BuiltInCameraLutDefinition("hasselblad_hg", "Hasselblad HG", "hasselblad", "Hasselblad", "lut_hassel_hg.bin"),
    BuiltInCameraLutDefinition("hasselblad_hm", "Hasselblad HM", "hasselblad", "Hasselblad", "lut_hassel_hm.bin"),
    BuiltInCameraLutDefinition("hasselblad_hn", "Hasselblad HN", "hasselblad", "Hasselblad", "lut_hassel_hn.bin"),
    BuiltInCameraLutDefinition("hasselblad_hp", "Hasselblad HP", "hasselblad", "Hasselblad", "lut_hassel_hp.bin"),
    BuiltInCameraLutDefinition("hasselblad_hs", "Hasselblad HS", "hasselblad", "Hasselblad", "lut_hassel_hs.bin"),
    BuiltInCameraLutDefinition("hasselblad_hw", "Hasselblad HW", "hasselblad", "Hasselblad", "lut_hassel_hw.bin"),

    BuiltInCameraLutDefinition("kodak_100", "Kodak 100", "kodak", "Kodak", "lut_kodak_100.bin"),
    BuiltInCameraLutDefinition("kodak_200", "Kodak 200", "kodak", "Kodak", "lut_kodak_200.bin"),
    BuiltInCameraLutDefinition("kodak_400", "Kodak 400", "kodak", "Kodak", "lut_kodak_400.bin"),
    BuiltInCameraLutDefinition("kodak_64", "Kodak 64", "kodak", "Kodak", "lut_kodak_64.bin"),

    BuiltInCameraLutDefinition("arri_709", "ARRI 709", "cinema", "Cinema / ARRI", "lut_arri709.bin"),
    BuiltInCameraLutDefinition("arri_dune", "ARRI Dune", "cinema", "Cinema / ARRI", "lut_arridune.bin"),
    BuiltInCameraLutDefinition("arri_joker", "ARRI Joker", "cinema", "Cinema / ARRI", "lut_arrijoker.bin"),
    BuiltInCameraLutDefinition("arri_lala", "ARRI Lala", "cinema", "Cinema / ARRI", "lut_arrilala.bin"),
    BuiltInCameraLutDefinition("arri_reveal", "ARRI Reveal", "cinema", "Cinema / ARRI", "lut_arrireveal.bin"),
    BuiltInCameraLutDefinition("alexa", "ARRI Alexa", "cinema", "Cinema / ARRI", "lut_alexa.bin"),

    BuiltInCameraLutDefinition("r_bleach", "R Bleach", "creative_film", "Creative Film", "lut_r_bleach.bin"),
    BuiltInCameraLutDefinition("r_cross", "R Cross", "creative_film", "Creative Film", "lut_r_cross.bin"),
    BuiltInCameraLutDefinition("r_cross_2", "R Cross 2", "creative_film", "Creative Film", "lut_r_cross2.bin"),
    BuiltInCameraLutDefinition("r_hbw", "R HBW", "creative_film", "Creative Film", "lut_r_hbw.bin"),
    BuiltInCameraLutDefinition("r_negative", "R Negative", "creative_film", "Creative Film", "lut_r_neg.bin"),
    BuiltInCameraLutDefinition("r_positive", "R Positive", "creative_film", "Creative Film", "lut_r_pos.bin"),
    BuiltInCameraLutDefinition("r_retro", "R Retro", "creative_film", "Creative Film", "lut_r_retro.bin"),
    BuiltInCameraLutDefinition("r_soft", "R Soft", "creative_film", "Creative Film", "lut_r_soft.bin"),
    BuiltInCameraLutDefinition("r_standard", "R Standard", "creative_film", "Creative Film", "lut_r_std.bin"),
    BuiltInCameraLutDefinition("r_street", "R Street", "creative_film", "Creative Film", "lut_r_street.bin"),
    BuiltInCameraLutDefinition("p9_vibrant", "P9 Vibrant", "p9", "P9", "lut_p9vibrant.bin"),

    BuiltInCameraLutDefinition("hasselblad_classic_cube", "Hasselblad Classic", "hasselblad", "Hasselblad", "cubes/哈苏/哈苏 经典.cube"),
    BuiltInCameraLutDefinition("hasselblad_vivid_cube", "Hasselblad Vivid", "hasselblad", "Hasselblad", "cubes/哈苏/哈苏 鲜艳.cube"),
    BuiltInCameraLutDefinition("fujifilm_standard_cube", "Fujifilm Standard", "fujifilm", "Fujifilm", "cubes/富士/富士 标准.cube"),
    BuiltInCameraLutDefinition("fujifilm_classic_positive_cube", "Fujifilm Classic Positive", "fujifilm", "Fujifilm", "cubes/富士/富士 经典正片.cube"),
    BuiltInCameraLutDefinition("leica_cls_cube", "Leica CLS Film Look", "leica", "Leica", "cubes/徕卡/徕卡 CLS 胶片质感.cube"),
    BuiltInCameraLutDefinition("kodak_ultramax_400_cube", "Kodak Ultramax 400", "kodak", "Kodak", "cubes/柯达/柯达 Ultramax 400.cube"),
    BuiltInCameraLutDefinition("milk_tea_still_life_cube", "Milk Tea Still Life", "creative", "Creative", "cubes/风格/奶茶色静物.cube")
)

internal fun builtInCameraLutCatalogIsValid(): Boolean =
    builtInCameraLutDefinitions.size == 41 &&
        builtInCameraLutDefinitions.map { it.id }.toSet().size == 41 &&
        builtInCameraLutDefinitions.map { it.archivePath }.toSet().size == 41

/** Selectable, app-authored legacy film looks restored independently of optional LUT ZIP assets. */
internal data class BuiltInCameraLookPresetDefinition(
    val id: String,
    val name: String,
    val categoryId: String,
    val categoryName: String
)

private fun cameraLookSlug(value: String): String =
    value.lowercase()
        .replace(Regex("[^a-z0-9]+"), "_")
        .trim('_')

private val builtInCameraLookCategoryNames = mapOf(
    "fujifilm" to "Fujifilm",
    "color_film" to "Color Film",
    "classic" to "Classic",
    "bw" to "Black & White",
    "leica" to "Leica",
    "hasselblad" to "Hasselblad",
    "zeiss" to "Zeiss",
    "sony" to "Sony",
    "cinema_log" to "Cinema / Log",
    "basic" to "Basic",
    "camera_looks" to "Camera Looks",
    "cloud_filters" to "Cloud Filters"
)

internal val builtInCameraLookPresetDefinitions: List<BuiltInCameraLookPresetDefinition> =
    builtInCameraLookGroupDefinitions.flatMap { group ->
        val categoryName = builtInCameraLookCategoryNames[group.id] ?: group.id
        group.presets.map { name ->
            BuiltInCameraLookPresetDefinition(
                id = group.id + "_" + cameraLookSlug(name),
                name = name,
                categoryId = group.id,
                categoryName = categoryName
            )
        }
    }

internal const val BUILT_IN_CAMERA_LOOK_PREFIX = "builtin_camera_look:"

internal const val SUPPLIED_CAMERA_LOOK_LUT_PREFIX = "supplied_camera_look_lut:"

private val suppliedCameraLookLutIndices = mapOf(
    "camera_looks_fujifilm_cc_ii" to 0,
    "camera_looks_pearl_glow" to 1,
    "camera_looks_pocket" to 2,
    "camera_looks_fujifilm_nn" to 3,
    "camera_looks_fujifilm_nc" to 4,
    "camera_looks_ricoh_positive_film" to 5,
    "camera_looks_ricoh_negative_film" to 6,
    "camera_looks_all_round_400" to 7,
    "camera_looks_hasselblad_blue" to 8,
    "camera_looks_kodak_5207" to 9,
    "camera_looks_fujifilm_cc" to 10,
    "camera_looks_800t_cool_tone" to 11,
    "camera_looks_fujifilm_c200" to 12,
    "camera_looks_g7x_ii" to 13,
    "camera_looks_kodak_5219" to 14,
    "camera_looks_classic_u" to 15,
    "camera_looks_g12" to 16,
    "camera_looks_kodak_positive_64" to 17,
    "color_film_portra_160" to 18,
    "camera_looks_hasselblad_blue_ii" to 19,
    "camera_looks_panasonic_s9_warm_tone" to 20,
    "camera_looks_ricoh_gr_iii" to 21,
    "camera_looks_sigma_bf" to 22
)

internal fun suppliedCameraLookLutIndex(lookId: String): Int? =
    suppliedCameraLookLutIndices[lookId]

internal fun suppliedCameraLookLutId(preset: String): String? =
    preset.removePrefix(SUPPLIED_CAMERA_LOOK_LUT_PREFIX)
        .takeIf { preset.startsWith(SUPPLIED_CAMERA_LOOK_LUT_PREFIX) }

internal fun suppliedCameraLookLutCatalogIsValid(): Boolean =
    suppliedCameraLookLutIndices.size == 23 &&
        suppliedCameraLookLutIndices.values.toSet() == (0..22).toSet() &&
        suppliedCameraLookLutIndices.keys.all { builtInCameraLookDefinition(it) != null }

internal fun builtInCameraLookPreset(id: String): String =
    if (suppliedCameraLookLutIndex(id) != null) {
        SUPPLIED_CAMERA_LOOK_LUT_PREFIX + id
    } else {
        BUILT_IN_CAMERA_LOOK_PREFIX + id
    }

internal fun builtInCameraLookId(preset: String): String? =
    preset.removePrefix(BUILT_IN_CAMERA_LOOK_PREFIX)
        .takeIf { preset.startsWith(BUILT_IN_CAMERA_LOOK_PREFIX) }

internal fun builtInCameraLookDefinition(id: String): BuiltInCameraLookPresetDefinition? =
    builtInCameraLookPresetDefinitions.firstOrNull { it.id == id }

/** English labels for the three Fujifilm entries in the supplied source catalog. */
internal fun englishSourceFujifilmFilterName(id: String, fallback: String = ""): String =
    when (id.filter { it.isDigit() }) {
        "1300003" -> "Fujifilm FJ"
        "1300016" -> "Fujifilm X-Pro3 Classic Negative"
        "1300017" -> "Fujifilm X-Pro3 Film Look"
        else -> fallback.trim()
    }

internal fun builtInCameraLookCatalogIsValid(): Boolean =
    builtInCameraLookPresetDefinitions.size == 95 &&
        builtInCameraLookPresetDefinitions.map { it.id }.toSet().size == 95
