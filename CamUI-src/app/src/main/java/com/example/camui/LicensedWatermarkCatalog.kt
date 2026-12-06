package com.example.camui

import android.content.Context
import org.json.JSONObject
import java.io.File
import java.util.Locale

/**
 * Index of licensed still-photo templates installed under app-private storage.
 * WatermarkPanelScreen validates each candidate with LicensedWatermarkRenderer.prepare()
 * before exposing it, and capture finalization renders the selected template through
 * the same renderer. Unsupported nodes or missing assets fail closed.
 */
internal data class LicensedWatermarkTemplate(
    /** Unique path key; template IDs may repeat across vendor groups. */
    val key: String,
    val id: String,
    val displayName: String,
    val group: String,
    val description: String,
    val showInMenu: Boolean,
    val priority: Int,
    val unsupportedModes: List<String>,
    val layoutNodeCount: Int,
    val imageNodeCount: Int,
    val textNodeCount: Int,
    val configFile: File
)

internal fun loadLicensedWatermarkCatalog(context: Context): List<LicensedWatermarkTemplate> {
    val root = File(
        context.filesDir,
        "licensed_camera_assets/4_WATERMARK/assets/watermarks"
    )
    if (!root.isDirectory) return emptyList()

    return runCatching {
        root.walkTopDown()
            .filter { it.isFile && it.name == "meta.json" }
            .mapNotNull { metaFile ->
                runCatching {
                    require(metaFile.length() in 2..256_000L)
                    val metaRoot = JSONObject(metaFile.readText(Charsets.UTF_8))
                    val metadata = metaRoot.optJSONObject("metadata") ?: JSONObject()
                    val id = metadata.optString("id", metaFile.parentFile?.name.orEmpty())
                    val group = metaFile.parentFile?.parentFile?.name.orEmpty()
                    val nameKey = metadata.optString("name", "").removePrefix("@")
                    val i18nFile = File(metaFile.parentFile, "i18n.json")
                    val i18n = if (i18nFile.isFile && i18nFile.length() <= 512_000L) {
                        JSONObject(i18nFile.readText(Charsets.UTF_8))
                    } else JSONObject()
                    val localized = i18n.optJSONObject(nameKey)
                    val displayName = localized?.optString("default", "")?.takeIf { it.isNotBlank() }
                        ?: localized?.optString("en", "")?.takeIf { it.isNotBlank() }
                        ?: englishWatermarkGroupName(group) + " " + id
                    val configFile = File(metaFile.parentFile, "config.json")
                    val (layouts, images, texts) = if (configFile.isFile && configFile.length() <= 1_500_000L) {
                        countWatermarkLayoutNodes(JSONObject(configFile.readText(Charsets.UTF_8)))
                    } else Triple(0, 0, 0)
                    val modes = metadata.optJSONArray("reminder_not_support_mode")
                        ?.let { array ->
                            buildList {
                                for (index in 0 until array.length()) {
                                    array.optString(index).takeIf { it.isNotBlank() }?.let(::add)
                                }
                            }
                        }.orEmpty()
                    LicensedWatermarkTemplate(
                        key = metaFile.parentFile?.relativeTo(root)?.path
                            ?.replace(File.separatorChar, '/') ?: return@runCatching null,
                        id = id,
                        displayName = displayName,
                        group = englishWatermarkGroupName(group),
                        description = metadata.optString("description", ""),
                        showInMenu = metadata.optBoolean("show_in_menu", true),
                        priority = metadata.optInt("priority", 0),
                        unsupportedModes = modes,
                        layoutNodeCount = layouts,
                        imageNodeCount = images,
                        textNodeCount = texts,
                        configFile = configFile
                    ).takeIf { it.id.isNotBlank() && configFile.isFile }
                }.getOrNull()
            }
            .distinctBy { it.key }
            .sortedWith(compareBy<LicensedWatermarkTemplate>({ it.group.lowercase(Locale.ROOT) }, { it.priority }, { it.id }))
            .toList()
    }.onFailure {
        android.util.Log.e("FUJI_WATERMARK", "Could not index licensed watermark templates", it)
    }.getOrDefault(emptyList())
}

private fun countWatermarkLayoutNodes(config: JSONObject): Triple<Int, Int, Int> {
    var layouts = 0
    var images = 0
    var texts = 0

    fun visit(value: org.json.JSONArray?) {
        if (value == null) return
        for (index in 0 until value.length()) {
            val node = value.optJSONObject(index) ?: continue
            when (node.optString("type")) {
                "Layout" -> layouts += 1
                "ImageView" -> images += 1
                "TextView" -> texts += 1
            }
            visit(node.optJSONArray("childViews"))
        }
    }

    val groups = config.optJSONArray("layout_group")
    if (groups != null) {
        for (index in 0 until groups.length()) {
            val group = groups.optJSONObject(index) ?: continue
            group.keys().forEach { key ->
                val value = group.opt(key)
                if (value is org.json.JSONArray) {
                    // Some vendor variants contain a nested one-element array holding
                    // the layout tree; others are simple Layout lists.
                    for (childIndex in 0 until value.length()) {
                        val child = value.optJSONObject(childIndex) ?: continue
                        if (child.optString("type") == "Layout") {
                            layouts += 1
                            visit(child.optJSONArray("childViews"))
                        } else {
                            val nested = child.optJSONArray("childViews")
                            visit(nested)
                        }
                    }
                }
            }
        }
    }
    return Triple(layouts, images, texts)
}

private fun englishWatermarkGroupName(group: String): String = when (group.lowercase(Locale.ROOT)) {
    "classic" -> "Classic"
    "leica" -> "Leica"
    "leica_17u" -> "Leica 17 Ultra"
    "leica_18pm" -> "Leica 18 Pro"
    "film" -> "Film"
    "standard" -> "Standard"
    "disney" -> "Disney"
    "tag" -> "Tag"
    else -> group.replace('_', ' ').replaceFirstChar { it.titlecase(Locale.ROOT) }
}
