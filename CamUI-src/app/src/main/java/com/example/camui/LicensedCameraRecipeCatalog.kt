package com.example.camui

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Locale

/**
 * Metadata from the separately licensed Baibian recipe catalog.
 *
 * These records are not LUTs: most entries contain only a preview path and a small
 * vendor parameter map. The app exposes them as a searchable reference catalog until
 * a matching, verified native recipe adapter is available. They are never presented
 * as a working camera filter merely because a JSON record exists.
 */
internal data class LicensedCameraRecipe(
    val id: Int,
    val sourceId: Int,
    val displayName: String,
    val sourceName: String,
    val category: String,
    val groups: List<String>,
    val scene: String,
    val camera: String,
    val type: String,
    val description: String,
    val previewFile: File?,
    val adjustmentNames: List<String>,
    val defaultParameterCount: Int
) {
    val hasEffectParameters: Boolean get() = adjustmentNames.isNotEmpty() || defaultParameterCount > 0

    val processingStatus: String
        get() = when {
            adjustmentNames.isNotEmpty() -> "Effect recipe · native adapter required"
            defaultParameterCount > 0 -> "Camera parameter recipe · native adapter required"
            else -> "Preview catalog only · no transform payload"
        }
}

private val recipeCameraNames = mapOf(
    "canon" to "Canon",
    "kodak" to "Kodak",
    "fuji" to "Fujifilm",
    "lycras_nature" to "Leica",
    "lycra_bright" to "Leica",
    "lycra_black" to "Leica",
    "nikon" to "Nikon",
    "olympus" to "Olympus",
    "panasonic" to "Panasonic",
    "pentax" to "Pentax",
    "ricoh" to "Ricoh",
    "sigma" to "Sigma",
    "sony" to "Sony",
    "hasselblad_01" to "Hasselblad",
    "hasselblad_02" to "Hasselblad",
    "fuji_xpro_01" to "Fujifilm",
    "fuji_xpro_02" to "Fujifilm"
)

private val recipeNameTranslations = mapOf(
    "自然" to "Leica Natural",
    "鲜艳" to "Leica Vivid",
    "单色" to "Leica Monochrome",
    "黑白" to "Black & White",
    "爱美丽" to "Amelie",
    "纪实" to "Documentary",
    "加州酒吧" to "California Bar",
    "布达佩斯" to "Budapest",
    "小行星" to "Little Planet",
    "大吉岭" to "Darjeeling",
    "月伴童话" to "Moonlit Fairy Tale",
    "法兰斯" to "France",
    "水墨影" to "Ink Shadow",
    "奇异旅行" to "Strange Journey",
    "奇幻城堡" to "Fantasy Castle",
    "辛德勒" to "Schindler",
    "英雄" to "Hero",
    "沙丘" to "Dune",
    "冷调玫瑰 · 相机" to "Cool Rose · Camera",
    "玫瑰金 · 相机" to "Rose Gold · Camera",
    "琥珀色 · 相机" to "Amber · Camera",
    "反差色 · 相机" to "High Contrast · Camera",
    "G7X3 · 相机" to "Canon G7X III · Camera",
    "X100 · 相机" to "Fujifilm X100 · Camera",
    "GR3X · 相机" to "Ricoh GR IIIx · Camera",
    "G12 · 相机" to "Canon G12 · Camera",
    "G12 · 闪光色彩" to "Canon G12 · Flash Color",
    "GU · 相机" to "GU · Camera",
    "M7 · 相机" to "Leica M7 · Camera",
    "T3 · 相机" to "Contax T3 · Camera",
    "M10 · 相机" to "Leica M10 · Camera",
    "ZV-E10 · 相机" to "Sony ZV-E10 · Camera",
    "LX10 · 相机" to "Panasonic LX10 · Camera"
)

private val recipeCategoryTranslations = mapOf(
    "相机" to "Camera",
    "大师" to "Master Looks",
    "相机预设" to "Camera Presets",
    "电影" to "Cinema",
    "清新" to "Fresh",
    "人像" to "Portrait",
    "香港" to "Hong Kong",
    "莫兰迪" to "Morandi",
    "暗房特调" to "Darkroom",
    "春日" to "Spring",
    "波西米亚" to "Bohemian",
    "人文" to "Documentary",
    "美食" to "Food",
    "35mm" to "35mm Film",
    "CCD" to "CCD Film",
    "Vlog" to "Vlog",
    "复古LOMO" to "Retro LOMO",
    "暗房特调" to "Darkroom Specials",
    "风景" to "Landscape",
    "复古LOMO" to "Retro LOMO",
    "宝丽来" to "Polaroid",
    "复古" to "Vintage",
    "胶片" to "Film",
    "Ins风" to "Instagram Style",
    "重庆森林" to "Chungking Express",
    "珊瑚色" to "Coral",
    "蓝紫色" to "Blue & Violet",
    "卢瓦尔" to "Loire",
    "冷白皮" to "Cool Skin",
    "盛夏" to "High Summer",
    "深秋" to "Late Autumn",
    "冬日" to "Winter",
    "柔焦" to "Soft Focus",
    "暗调" to "Dark Tone",
    "高饱和" to "High Saturation",
    "动漫" to "Anime",
    "Log" to "Log"
)

private val recipeGroupTranslations = mapOf(
    "创意色彩" to "Creative Color",
    "胶片复古" to "Film Vintage",
    "相机色彩" to "Camera Color",
    "风景四季" to "Seasonal Landscape",
    "人像肤色" to "Portrait Skin Tone",
    "日常清新" to "Everyday Fresh",
    "街拍人文" to "Street & Documentary",
    "电影氛围" to "Cinematic",
    "美食静物" to "Food & Still Life",
    "黑白光影" to "Black & White",
    "柔焦梦幻" to "Soft Focus"
)

private fun recipeDisplayName(name: String, camera: String, category: String): String {
    recipeNameTranslations[name]?.let { return it }
    val cameraLabel = recipeCameraNames[camera.lowercase(Locale.ROOT)]
    if (cameraLabel != null && name.matches(Regex("[A-Z0-9-]{2,8}"))) {
        return "$cameraLabel $name"
    }
    if (name.matches(Regex("[A-Z0-9_-]{2,10}"))) {
        return translatedRecipeCategory(category) + " " + name.replace('_', ' ')
    }
    return name
        .replace(" · 相机", " · Camera")
        .replace(" · 闪光色彩", " · Flash Color")
        .trim()
}

private fun translatedRecipeCategory(value: String): String =
    recipeCategoryTranslations[value] ?: value

private fun translatedRecipeGroup(value: String): String =
    recipeGroupTranslations[value] ?: value

internal fun loadLicensedCameraRecipeCatalog(context: Context): List<LicensedCameraRecipe> {
    val catalogFile = File(
        context.filesDir,
        "licensed_camera_assets/2_BO_LOC/assets/baibian/imported/catalog.json"
    )
    if (!catalogFile.isFile || catalogFile.length() !in 2..2_000_000L) return emptyList()

    return runCatching {
        val array = JSONArray(catalogFile.readText(Charsets.UTF_8))
        buildList {
            for (index in 0 until array.length()) {
                val item = array.optJSONObject(index) ?: continue
                val id = item.optInt("id", -1)
                if (id < 0) continue
                val camera = item.optString("camera", "")
                val sourceName = item.optString("name", "Recipe $id")
                val categorySource = item.optString("category", "Other")
                val paths = item.optJSONArray("paths") ?: JSONArray()
                val previewRelative = paths.optString(0).takeIf {
                    it.isNotBlank() && !it.startsWith("/") && !it.split('/').any { part -> part == ".." }
                }
                val preview = previewRelative?.let { relative ->
                    File(
                        context.filesDir,
                        "licensed_camera_assets/1_LUT/assets/" + relative
                    ).takeIf { it.isFile }
                }
                val groups = item.optJSONArray("groups").toStringList()
                    .map(::translatedRecipeGroup)
                val adjusts = item.optJSONArray("adjusts").toAdjustmentNames()
                val defaultsCount = item.optJSONObject("defaults")?.length() ?: 0
                add(
                    LicensedCameraRecipe(
                        id = id,
                        sourceId = item.optInt("sourceId", id),
                        displayName = recipeDisplayName(sourceName, camera, categorySource),
                        sourceName = sourceName,
                        category = translatedRecipeCategory(categorySource),
                        groups = groups,
                        scene = translateRecipeScene(item.optString("scene", "")),
                        camera = recipeCameraNames[camera.lowercase(Locale.ROOT)] ?: camera,
                        type = item.optString("type", ""),
                        description = item.optString("intro", ""),
                        previewFile = preview,
                        adjustmentNames = adjusts,
                        defaultParameterCount = defaultsCount
                    )
                )
            }
        }.sortedWith(compareBy<LicensedCameraRecipe>({ it.category.lowercase(Locale.ROOT) }, { it.displayName.lowercase(Locale.ROOT) }))
    }.onFailure {
        android.util.Log.e("FUJI_FILTER", "Could not read licensed 296-recipe catalog", it)
    }.getOrDefault(emptyList())
}

private fun JSONArray?.toStringList(): List<String> {
    if (this == null) return emptyList()
    return buildList {
        for (index in 0 until length()) {
            val value = optString(index).trim()
            if (value.isNotEmpty()) add(value)
        }
    }
}

private fun JSONArray?.toAdjustmentNames(): List<String> {
    if (this == null) return emptyList()
    return buildList {
        for (index in 0 until length()) {
            val item = optJSONObject(index) ?: continue
            val name = item.optString("adjustName").trim()
            if (name.isNotEmpty()) add(name.replaceFirstChar { it.titlecase(Locale.ROOT) })
        }
    }
}

internal fun translateRecipeScene(value: String): String = when (value.trim()) {
    "乡野 · 建筑 · 旅行" -> "Countryside · Architecture · Travel"
    "低调人像 · 暗背景" -> "Low-Key Portrait · Dark Background"
    "低饱和静物 · 室内" -> "Low-Saturation Still Life · Indoors"
    "光影 · 人文" -> "Light & Shadow · Documentary"
    "咖啡馆 · 日常静物" -> "Cafés · Everyday Still Life"
    "夜街 · 玻璃倒影" -> "Night Streets · Glass Reflections"
    "山野 · 城市远景" -> "Mountains · Cityscapes"
    "彩色建筑 · 晴天风景" -> "Colorful Architecture · Sunny Landscapes"
    "旅行 · 民宿 · 暖色穿搭" -> "Travel · Guesthouses · Warm Outfits"
    "旅行 · 生活纪实" -> "Travel · Everyday Documentary"
    "旅行记录 · 生活碎片" -> "Travel Notes · Everyday Moments"
    "日光 · 花草 · 日常" -> "Daylight · Flowers & Plants · Everyday Life"
    "日常 · 城市旅行" -> "Everyday Life · City Travel"
    "日常街拍 · 旅行" -> "Everyday Street Photography · Travel"
    "日常记录 · 城市旅行" -> "Everyday Moments · City Travel"
    "暖光人像 · 花卉" -> "Warm-Light Portraits · Flowers"
    "柔光人像 · 浅色穿搭" -> "Soft-Light Portraits · Light Outfits"
    "柔和光线 · 后期调色" -> "Soft Lighting · Color Grading"
    "樱花 · 春日公园" -> "Cherry Blossoms · Spring Parks"
    "环境人像 · 叙事街景" -> "Environmental Portraits · Narrative Streets"
    "秋叶 · 暖光街道" -> "Autumn Leaves · Warm Streets"
    "老物件 · 午后室内" -> "Vintage Objects · Afternoon Interiors"
    "老街 · 彩色建筑" -> "Old Streets · Colorful Architecture"
    "聚会 · 怀旧人像" -> "Gatherings · Nostalgic Portraits"
    "聚会 · 日常随拍" -> "Gatherings · Everyday Candid Photos"
    "自然光人像 · 半身照" -> "Natural-Light Portraits · Half-Length Shots"
    "蓝天 · 云朵 · 绿植" -> "Blue Skies · Clouds · Greenery"
    "蓝天 · 海边 · 绿植" -> "Blue Skies · Coastlines · Greenery"
    "蓝调时刻 · 夜景" -> "Blue Hour · Nightscapes"
    "街头纪实 · 建筑光影" -> "Street Documentary · Architectural Light & Shadow"
    "街拍 · 人文纪实" -> "Street Photography · Documentary"
    "街拍 · 光影 · 创作" -> "Street Photography · Light & Shadow · Creative"
    "逆光人像 · 点光源" -> "Backlit Portraits · Point Lights"
    "雪景 · 冬日静物" -> "Snow Scenes · Winter Still Life"
    "霓虹街道 · 夜间招牌" -> "Neon Streets · Night Signs"
    "餐桌 · 饮品 · 烘焙" -> "Dining Tables · Drinks & Baking"
    "人像" -> "Portrait"
    "风景" -> "Landscape"
    "美食" -> "Food"
    else -> value
}
