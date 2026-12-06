package com.example.camui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import androidx.core.content.ContextCompat
import android.util.Log
import android.util.LruCache
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.BreakIterator
import java.text.ParsePosition
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.IdentityHashMap
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

internal fun watermarkExifText(
    expression: String,
    focal: String,
    aperture: String,
    shutter: String,
    iso: String,
    showFocal: Boolean,
    showAperture: Boolean,
    showShutter: Boolean,
    showIso: Boolean
): String {
    var value = expression.removePrefix("@exif=")
    val focalValue = if (showFocal) focal.removeSuffix("mm") else ""
    val apertureValue = if (showAperture) {
        aperture.removePrefix("f/").removePrefix("F/").trim()
    } else ""
    val shutterValue = if (showShutter) shutter.removeSuffix("s") else ""
    val isoValue = if (showIso) iso.removePrefix("ISO").trim() else ""

    value = value
        .replace("@{focal}mm", if (focalValue.isNotBlank()) focalValue + "mm" else "")
        .replace("@{focal}", focalValue)
        .replace(
            "f/@{aperture}",
            if (apertureValue.isNotBlank()) "f/" + apertureValue else ""
        )
        .replace("@{aperture}", apertureValue)
        .replace("@{speed}s", if (shutterValue.isNotBlank()) shutterValue + "s" else "")
        .replace("@{speed}", shutterValue)
        .replace(
            "ISO @{iso}",
            if (isoValue.isNotBlank()) "ISO " + isoValue else ""
        )
        .replace(
            "ISO@{iso}",
            if (isoValue.isNotBlank()) "ISO" + isoValue else ""
        )
        .replace("@{iso}", isoValue)
    return value.replace(Regex("\\s{2,}"), " ").trim()
}

internal fun watermarkEffectiveBackgroundName(name: String, invert: Boolean): String {
    if (!invert) return name
    return when (name.lowercase(Locale.ROOT)) {
        "white" -> "black"
        "black" -> "white"
        else -> name
    }
}

internal fun watermarkFontWeightFromVariation(variation: String): Int? =
    Regex("""['"]?wght['"]?\s+([0-9]+(?:\.[0-9]+)?)""")
        .find(variation)?.groupValues?.getOrNull(1)?.toFloatOrNull()
        ?.roundToInt()?.coerceIn(1, 1000)

internal fun watermarkFilterText(expression: String, filterName: String, filterBadge: String): String {
    val selected = filterName.ifBlank { filterBadge }.trim()
    if (selected.isBlank()) return ""
    val upper = selected.uppercase(Locale.ROOT)
    val placeholder = "\${uppercase_name}"
    return if (expression.contains(placeholder)) expression.replace(placeholder, upper) else upper
}

internal fun watermarkCustomText(customText: String, defaultText: String): String =
    customText.trim().ifBlank { defaultText.trim() }

internal fun watermarkCustomTextForTemplate(
    expression: String,
    customText: String,
    defaultText: String
): String {
    val defaultKey = Regex("@defaultText=([^;]+)").find(expression)?.groupValues?.getOrNull(1)
    if (defaultKey.isNullOrBlank()) return ""
    return watermarkCustomText(customText, defaultText)
}

internal fun watermarkModelText(
    expression: String,
    cameraName: String,
    showCameraName: Boolean
): String {
    val template = expression.removePrefix("@model=").trim()
    val tokenPattern = Regex("""(?:@\{|\$\{)(series|versionNumber|versionName)\}""")
    val isDynamicModel = template.isBlank() || tokenPattern.containsMatchIn(template)
    if (isDynamicModel && !showCameraName) return ""
    val model = cameraName.trim()
    if (template.isBlank()) return model
    return template
        .replace("@{series}", model)
        .replace("@{versionNumber}", "")
        .replace("@{versionName}", model)
        .replace("\${series}", model)
        .replace("\${versionNumber}", "")
        .replace("\${versionName}", model)
        .trim()
}

internal fun watermarkLocationText(
    expression: String,
    coordinates: String,
    visibleLocation: String
): String = when {
    expression.contains("latlng_switch", true) -> visibleLocation.ifBlank { coordinates }
    expression.contains("latlng", true) || expression.contains("coordinate", true) ->
        coordinates.ifBlank { visibleLocation }
    else -> visibleLocation
}

internal fun watermarkWrapTextToMaxLines(
    text: String,
    maxWidth: Float,
    maxLines: Int,
    measure: (String) -> Float
): String {
    val words = text.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
    if (words.isEmpty() || maxLines <= 1 || maxWidth <= 0f) return text
    val lines = mutableListOf<String>()
    var current = ""
    var index = 0
    while (index < words.size) {
        val word = words[index]
        val candidate = if (current.isBlank()) word else "$current $word"
        if (current.isBlank() || measure(candidate) <= maxWidth) {
            current = candidate
            index++
            continue
        }
        lines += current
        if (lines.size >= maxLines - 1) {
            var lastLine = words.drop(index).joinToString(" ")
            val ellipsis = "…"
            val iterator = BreakIterator.getCharacterInstance(Locale.ROOT)
            while (lastLine.isNotEmpty() && measure(lastLine + ellipsis) > maxWidth) {
                iterator.setText(lastLine)
                iterator.last()
                val previous = iterator.previous()
                if (previous == BreakIterator.DONE) {
                    lastLine = ""
                    break
                }
                lastLine = lastLine.substring(0, previous).trimEnd()
            }
            val clipped = if (lastLine.isBlank()) {
                ellipsis.takeIf { measure(it) <= maxWidth }.orEmpty()
            } else lastLine + ellipsis
            lines += clipped
            return lines.joinToString("\n")
        }
        current = word
        index++
    }
    if (current.isNotBlank()) lines += current
    return lines.take(maxLines).joinToString("\n")
}

internal enum class WatermarkTextHorizontalAlignment { START, CENTER, END }

internal fun watermarkTextHorizontalAlignment(
    gravity: String
): WatermarkTextHorizontalAlignment {
    val value = gravity
    return when {
        value.contains("right") -> WatermarkTextHorizontalAlignment.END
        value.contains("center_horizontal") || value == "center" ->
            WatermarkTextHorizontalAlignment.CENTER
        else -> WatermarkTextHorizontalAlignment.START
    }
}

internal fun watermarkLetterSpacingPixels(letterSpacingEm: Float, textSizePx: Float): Float =
    letterSpacingEm * textSizePx

internal fun watermarkVisibleTimeFormat(
    format: String,
    showDate: Boolean,
    showTime: Boolean
): String {
    val hasDate = Regex("[yMdDE]").containsMatchIn(format)
    val hasTime = Regex("[HhKkmsSa]").containsMatchIn(format)
    if (!hasDate && !hasTime) return ""
    if (hasDate && hasTime) {
        val separator = format.lastIndexOf(' ')
        if (separator < 0) return ""
        return when {
            showDate && showTime -> format
            showDate -> format.substring(0, separator).trim()
            showTime -> format.substring(separator + 1).trim()
            else -> ""
        }
    }
    return when {
        hasDate && showDate -> format
        hasTime && showTime -> format
        else -> ""
    }
}

internal fun parseWatermarkTimestamp(
    date: String,
    time: String,
    requireTime: Boolean = false
): Long? {
    fun parse(pattern: String, value: String): Long? {
        if (value.isBlank()) return null
        val formatter = SimpleDateFormat(pattern, Locale.US).apply { isLenient = false }
        val position = ParsePosition(0)
        val parsed = formatter.parse(value, position) ?: return null
        return parsed.time.takeIf { position.errorIndex < 0 && position.index == value.length }
    }
    if (requireTime && time.isBlank()) return null
    return parse("yyyy.MM.dd HH:mm", (date + " " + time).trim())
        ?: if (requireTime) null else parse("yyyy.MM.dd", date.trim())
}

internal data class LicensedWatermarkRenderPlan(
    val canvasWidth: Int,
    val canvasHeight: Int,
    val photoContentRect: Rect,
    val verificationRect: Rect,
    val verificationBackgroundColor: Int,
    internal val root: JSONObject,
    internal val wmRes: JSONObject,
    internal val i18n: JSONObject,
    internal val templateDirectory: File,
    internal val scale: Float,
    internal val metadata: WatermarkPhotoMetadata,
    internal val settings: WatermarkLayoutSettings,
    internal val sourceWidth: Int,
    internal val sourceHeight: Int
)

internal data class LicensedWatermarkRenderResult(
    val bitmap: Bitmap,
    val plan: LicensedWatermarkRenderPlan
)

/** Keep third-party watermark chrome compact on the 4:3/3:4 canvas; source-photo pixels are never scaled. */
internal fun licensedWatermarkRenderScale(shortSidePx: Int, userSizeScale: Float): Float {
    val normalized = (shortSidePx.coerceAtLeast(1) / 400f).coerceAtLeast(0.75f)
    val selected = userSizeScale.takeIf { it.isFinite() }?.coerceIn(0.9f, 1.1f) ?: 1f
    return normalized * 0.68f * selected
}

internal fun isFujifilmWatermarkGroup(group: String): Boolean =
    group.trim().lowercase(Locale.ROOT) in setOf("fuji", "fujifilm")

/**
 * Renderer for the supplied Layout/ImageView/TextView JSON templates.
 *
 * The vendor schemas are rendered as data only. No vendor .so or executable code is
 * loaded. Unknown node types, unsafe paths and missing required source images fail
 * closed, so a selected template is never silently replaced by another watermark.
 */
internal object LicensedWatermarkRenderer {
    private const val TAG = "FUJI_LICENSED_WATERMARK"
    private const val MAX_CONFIG_BYTES = 1_500_000L
    private const val MAX_IMAGE_BYTES = 12L * 1024L * 1024L
    private const val MAX_CANVAS_SIDE = 16_384
    private const val MAX_CANVAS_PIXELS = 180_000_000L
    private val typefaceCache = LruCache<String, Typeface>(64)
    // Licensed templates repeatedly draw the same logos/assets for preview and final export.
    // A bounded cache avoids decoding large PNGs for every watermark without pinning the whole pack.
    private val templateBitmapCache = object : LruCache<String, Bitmap>(16 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int =
            (value.byteCount / 1024).coerceAtLeast(1)
    }

    private fun templateAssetCacheKey(file: File): String =
        file.absolutePath + ":" + file.length() + ":" + file.lastModified()

    private fun cachedTemplateBitmap(file: File): Bitmap? {
        if (!file.isFile || file.length() !in 1..MAX_IMAGE_BYTES) return null
        val key = templateAssetCacheKey(file)
        synchronized(templateBitmapCache) {
            templateBitmapCache.get(key)?.let { return it }
        }
        val decoded = BitmapFactory.decodeFile(file.absolutePath) ?: return null
        synchronized(templateBitmapCache) {
            templateBitmapCache.get(key)?.let {
                if (!decoded.isRecycled) decoded.recycle()
                return it
            }
            templateBitmapCache.put(key, decoded)
        }
        return decoded
    }

    private fun cachedTypeface(key: String, create: () -> Typeface): Typeface =
        synchronized(typefaceCache) {
            typefaceCache.get(key) ?: create().also { typefaceCache.put(key, it) }
        }

    private data class NodeSize(val width: Float, val height: Float)
    internal data class FontStyle(
        val sizeDp: Float,
        val color: Int,
        val typeface: Typeface,
        val letterSpacing: Float,
        val shadowRadiusPx: Float,
        val shadowDxPx: Float,
        val shadowDyPx: Float,
        val shadowColor: Int?
    )
    private data class PathSpec(val kind: String, val path: String, val foregroundIndex: Int?)
    private data class DrawBounds(var left: Float, var top: Float, var right: Float, var bottom: Float) {
        fun include(rect: RectF) {
            if (rect.width() <= 0f || rect.height() <= 0f) return
            left = min(left, rect.left)
            top = min(top, rect.top)
            right = max(right, rect.right)
            bottom = max(bottom, rect.bottom)
        }
        fun toSafeRect(width: Int, height: Int): Rect? {
            if (!left.isFinite() || !top.isFinite() || !right.isFinite() || !bottom.isFinite()) return null
            val rect = Rect(
                left.floorSafe().coerceIn(0, width - 1),
                top.floorSafe().coerceIn(0, height - 1),
                right.ceilSafe().coerceIn(1, width),
                bottom.ceilSafe().coerceIn(1, height)
            )
            return rect.takeIf { it.width() >= 2 && it.height() >= 2 }
        }
    }

    fun templateKey(group: String, id: String): String =
        group.trim().trim('/') + "/" + id.trim().trim('/')

    fun isSafeTemplateKey(value: String): Boolean =
        Regex("[A-Za-z0-9_-]+/[A-Za-z0-9_-]+").matches(value)

    internal fun chooseVariantKey(keys: List<String>, locationEnabled: Boolean): String? {
        if (keys.isEmpty()) return null
        if (!locationEnabled && "layout_loc_off" in keys) return "layout_loc_off"
        if ("layout" in keys) return "layout"
        return keys.first()
    }

    fun prepare(
        context: Context,
        template: LicensedWatermarkTemplate,
        sourceWidth: Int,
        sourceHeight: Int,
        metadata: WatermarkPhotoMetadata,
        settings: WatermarkLayoutSettings
    ): LicensedWatermarkRenderPlan? = runCatching {
        require(sourceWidth > 0 && sourceHeight > 0)
        require(isSafeTemplateKey(template.key)) { "Unsafe licensed watermark template key." }
        require(template.configFile.isFile && template.configFile.length() in 2..MAX_CONFIG_BYTES) {
            "Licensed watermark config is missing or too large."
        }
        val config = JSONObject(template.configFile.readText(Charsets.UTF_8))
        val groups = config.optJSONArray("layout_group")
            ?: error("Licensed watermark has no layout_group.")
        var root: JSONObject? = null
        for (groupIndex in 0 until groups.length()) {
            val group = groups.optJSONObject(groupIndex) ?: continue
            val keys = group.keys().asSequence().toList()
            val variant = chooseVariantKey(keys, settings.locationEnabled && settings.fields.location)
                ?: continue
            val nodes = group.optJSONArray(variant) ?: continue
            root = (0 until nodes.length()).asSequence()
                .mapNotNull { nodes.optJSONObject(it) }
                .firstOrNull { it.optString("type") == "Layout" }
            if (root != null) break
        }
        val rootNode = requireNotNull(root) { "Licensed watermark has no supported Layout root." }
        require(rootNode.optString("id") == "all_content") {
            "Licensed watermark root is not an all_content layout."
        }
        val wmRes = config.optJSONObject("wmRes") ?: JSONObject()
        val i18nFile = File(template.configFile.parentFile, "i18n.json")
        val i18n = if (i18nFile.isFile && i18nFile.length() <= 512_000L) {
            JSONObject(i18nFile.readText(Charsets.UTF_8))
        } else JSONObject()
        val shortSide = min(sourceWidth, sourceHeight)
        val scale = licensedWatermarkRenderScale(shortSide, settings.sizeScale)
        val document = Document(
            template = template,
            wmRes = wmRes,
            i18n = i18n,
            metadata = metadata,
            settings = settings,
            scale = scale,
            sourceWidth = sourceWidth,
            sourceHeight = sourceHeight
        )
        val rootSize = measureNode(document, rootNode, sourceWidth.toFloat(), sourceHeight.toFloat())
        val width = rootSize.width.roundToInt().coerceAtLeast(sourceWidth)
        val height = rootSize.height.roundToInt().coerceAtLeast(sourceHeight)
        require(width in 2..MAX_CANVAS_SIDE && height in 2..MAX_CANVAS_SIDE) {
            "Licensed watermark canvas is outside the safe dimension limit: " + width + "x" + height
        }
        require(width.toLong() * height.toLong() <= MAX_CANVAS_PIXELS) {
            "Licensed watermark canvas exceeds the safe pixel budget."
        }

        val photo = findPhotoImageNode(document, rootNode, 0f, 0f, sourceWidth.toFloat(), sourceHeight.toFloat())
            ?: error("Licensed watermark does not contain the source photo image node.")
        val photoRect = Rect(
            photo.left.roundToInt().coerceIn(0, width - 1),
            photo.top.roundToInt().coerceIn(0, height - 1),
            photo.right.roundToInt().coerceIn(1, width),
            photo.bottom.roundToInt().coerceIn(1, height)
        )
        require(photoRect.width() >= sourceWidth - 2 && photoRect.height() >= sourceHeight - 2) {
            "Licensed watermark source-photo node changes the original photo dimensions."
        }

        val verificationBounds = findWatermarkBounds(document, rootNode, 0f, 0f, sourceWidth.toFloat(), sourceHeight.toFloat())
            ?: error("Licensed watermark has no renderable text or image elements.")
        val verificationRect = verificationBounds.toSafeRect(width, height)
            ?: error("Licensed watermark verification region is empty.")
        require(validateNodeResources(document, rootNode)) {
            "Licensed watermark contains unsupported nodes or missing required assets."
        }
        val verificationRegion = watermarkOnlyVerificationRegion(
            verificationBounds, photoRect, width, height
        ) ?: error("Licensed watermark has no independently verifiable region outside the photo.")
        val backgroundColor = resolveTemplateBackground(document, rootNode)
        LicensedWatermarkRenderPlan(
            canvasWidth = width,
            canvasHeight = height,
            photoContentRect = photoRect,
            verificationRect = verificationRegion,
            verificationBackgroundColor = backgroundColor,
            root = rootNode,
            wmRes = wmRes,
            i18n = i18n,
            templateDirectory = template.configFile.parentFile,
            scale = scale,
            metadata = metadata,
            settings = settings,
            sourceWidth = sourceWidth,
            sourceHeight = sourceHeight
        )
    }.onFailure {
        Log.e(TAG, "Could not prepare licensed watermark " + template.key, it)
    }.getOrNull()

    fun render(
        context: Context,
        source: Bitmap,
        template: LicensedWatermarkTemplate,
        metadata: WatermarkPhotoMetadata,
        settings: WatermarkLayoutSettings
    ): LicensedWatermarkRenderResult {
        val plan = prepare(context, template, source.width, source.height, metadata, settings)
            ?: error("Licensed watermark layout preparation failed: " + template.key)
        val config = if (source.config == Bitmap.Config.RGB_565) Bitmap.Config.RGB_565 else Bitmap.Config.ARGB_8888
        val output = Bitmap.createBitmap(plan.canvasWidth, plan.canvasHeight, config)
        try {
            val document = Document(
                template = template,
                wmRes = plan.wmRes,
                i18n = plan.i18n,
                metadata = metadata,
                settings = settings,
                scale = plan.scale,
                sourceWidth = source.width,
                sourceHeight = source.height
            )
            val canvas = Canvas(output)
            canvas.drawColor(plan.verificationBackgroundColor)
            drawNode(
                context = context,
                document = document,
                node = plan.root,
                canvas = canvas,
                source = source,
                x = 0f,
                y = 0f,
                parentWidth = plan.sourceWidth.toFloat(),
                parentHeight = plan.sourceHeight.toFloat(),
                isRoot = true
            )
            val photoRect = findPhotoImageNode(
                document, plan.root, 0f, 0f, plan.sourceWidth.toFloat(), plan.sourceHeight.toFloat()
            ) ?: error("Licensed watermark photo node disappeared during rendering.")
            val safePhoto = Rect(
                photoRect.left.roundToInt().coerceIn(0, output.width - 1),
                photoRect.top.roundToInt().coerceIn(0, output.height - 1),
                photoRect.right.roundToInt().coerceIn(1, output.width),
                photoRect.bottom.roundToInt().coerceIn(1, output.height)
            )
            require(safePhoto.width() >= source.width - 2 && safePhoto.height() >= source.height - 2) {
                "Licensed watermark renderer resized or cropped the source photo."
            }
            require(!safePhoto.isEmpty && plan.verificationRect.width() >= 2) {
                "Licensed watermark render proof region is invalid."
            }
            Log.i(
                TAG,
                "RENDER_OK key=" + template.key +
                    " source=" + source.width + "x" + source.height +
                    " output=" + output.width + "x" + output.height +
                    " photo=" + safePhoto +
                    " verify=" + plan.verificationRect
            )
            return LicensedWatermarkRenderResult(output, plan.copy(photoContentRect = safePhoto))
        } catch (failure: Throwable) {
            if (!output.isRecycled) output.recycle()
            throw failure
        }
    }

    fun renderPreview(
        context: Context,
        source: Bitmap,
        template: LicensedWatermarkTemplate,
        metadata: WatermarkPhotoMetadata,
        settings: WatermarkLayoutSettings,
        maximumLongSide: Int = 1600
    ): Bitmap {
        val factor = min(1f, maximumLongSide.toFloat() / max(source.width, source.height))
        val preview = if (factor < 0.999f) {
            Bitmap.createScaledBitmap(
                source,
                (source.width * factor).roundToInt().coerceAtLeast(1),
                (source.height * factor).roundToInt().coerceAtLeast(1),
                true
            )
        } else source
        return try {
            render(context, preview, template, metadata, settings).bitmap
        } finally {
            if (preview !== source && !preview.isRecycled) preview.recycle()
        }
    }

    private data class Document(
        val template: LicensedWatermarkTemplate,
        val wmRes: JSONObject,
        val i18n: JSONObject,
        val metadata: WatermarkPhotoMetadata,
        val settings: WatermarkLayoutSettings,
        val scale: Float,
        val sourceWidth: Int,
        val sourceHeight: Int,
        val fontStyleCache: MutableMap<String, FontStyle> = HashMap(),
        val imageBoundsCache: MutableMap<String, Pair<Int, Int>> = HashMap(),
        val nodeMeasureCache: IdentityHashMap<JSONObject, MutableMap<Long, NodeSize>> = IdentityHashMap()
    )

    private fun measureNode(
        document: Document,
        node: JSONObject,
        maxWidth: Float,
        maxHeight: Float
    ): NodeSize {
        // The same immutable JSON nodes can be measured repeatedly while laying out and drawing
        // a template. Cache by object identity and parent bounds to avoid repeated Paint metrics
        // and recursive subtree walks during final watermark composition.
        val boundsKey = (maxWidth.toBits().toLong() shl 32) xor (maxHeight.toBits().toLong() and 0xffffffffL)
        val nodeCache = document.nodeMeasureCache.getOrPut(node) { HashMap() }
        nodeCache[boundsKey]?.let { return it }
        val measured = when (node.optString("type")) {
            "ImageView" -> measureImage(document, node)
            "TextView" -> measureText(document, node, maxWidth, maxHeight)
            "Layout" -> {
                val children = node.optJSONArray("childViews")
                val orientation = node.optString("orientation", "vertical").lowercase(Locale.ROOT)
                var contentWidth = 0f
                var contentHeight = 0f
                if (children != null) {
                    for (index in 0 until children.length()) {
                        val child = children.optJSONObject(index) ?: continue
                        val size = measureNode(document, child, maxWidth, maxHeight)
                        val marginLeft = dimension(document, child.optString("margin_left", "0dp"), maxWidth, maxHeight)
                        val marginTop = dimension(document, child.optString("margin_top", "0dp"), maxWidth, maxHeight)
                        when (orientation) {
                            "vertical" -> {
                                contentWidth = max(contentWidth, size.width + abs(marginLeft))
                                contentHeight += size.height + max(0f, marginTop)
                            }
                            "horizontal" -> {
                                contentWidth += size.width + max(0f, marginLeft)
                                contentHeight = max(contentHeight, size.height + abs(marginTop))
                            }
                            else -> {
                                contentWidth = max(contentWidth, size.width + abs(marginLeft))
                                contentHeight = max(contentHeight, size.height + abs(marginTop))
                            }
                        }
                    }
                }
                val explicitWidth = dimensionSpec(document, node.optString("layout_width", "wrap_content"), maxWidth, maxHeight)
                val explicitHeight = dimensionSpec(document, node.optString("layout_height", "wrap_content"), maxWidth, maxHeight)
                NodeSize(
                    width = when (explicitWidth.first) {
                        "fixed" -> explicitWidth.second
                        "match" -> maxWidth
                        else -> contentWidth
                    }.coerceAtLeast(0f),
                    height = when (explicitHeight.first) {
                        "fixed" -> explicitHeight.second
                        "match" -> maxHeight
                        else -> contentHeight
                    }.coerceAtLeast(0f)
                )
            }
            else -> NodeSize(0f, 0f)
        }
        nodeCache[boundsKey] = measured
        return measured
    }

    private fun measureImage(document: Document, node: JSONObject): NodeSize {
        if (node.optString("id") == "src_image_view") {
            return NodeSize(document.sourceWidth.toFloat(), document.sourceHeight.toFloat())
        }
        val path = parsePath(node.optString("path"))
        val file = path?.let { resolveAssetFile(document.template.configFile.parentFile, it.path) }
        val cacheKey = file?.takeIf { it.isFile && it.length() in 1..MAX_IMAGE_BYTES }
            ?.let(::templateAssetCacheKey)
        val dimensions = cacheKey?.let { key ->
            document.imageBoundsCache[key] ?: run {
                val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                file?.let { BitmapFactory.decodeFile(it.absolutePath, options) }
                if (options.outWidth > 0 && options.outHeight > 0) {
                    (options.outWidth to options.outHeight).also { document.imageBoundsCache[key] = it }
                } else null
            }
        }
        val aspect = if (dimensions != null && dimensions.first > 0 && dimensions.second > 0) {
            dimensions.first.toFloat() / dimensions.second
        } else 1f
        val maxWidth = document.sourceWidth.toFloat()
        val maxHeight = document.sourceHeight.toFloat()
        val rawWidth = dimension(document, node.optString("display_width", "0dp"), maxWidth, maxHeight)
        val rawHeight = dimension(document, node.optString("display_height", "0dp"), maxWidth, maxHeight)
        val width = when {
            rawWidth > 0f && rawHeight > 0f -> rawWidth
            rawWidth > 0f -> rawWidth
            rawHeight > 0f -> rawHeight * aspect
            else -> document.scale * 24f
        }
        val height = when {
            rawWidth > 0f && rawHeight > 0f -> rawHeight
            rawHeight > 0f -> rawHeight
            rawWidth > 0f -> rawWidth / aspect.coerceAtLeast(0.01f)
            else -> width / aspect.coerceAtLeast(0.01f)
        }
        return NodeSize(width.coerceAtLeast(0f), height.coerceAtLeast(0f))
    }

    private fun measureText(
        document: Document,
        node: JSONObject,
        maxWidth: Float,
        maxHeight: Float
    ): NodeSize {
        val text = resolveNodeText(document, node, maxWidth, maxHeight)
        if (text.isBlank()) return NodeSize(0f, 0f)
        val style = fontStyle(document, node.optString("font_ref"))
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = style.typeface
            textSize = style.sizeDp * document.scale
        }
        val spacingPx = watermarkLetterSpacingPixels(style.letterSpacing, paint.textSize)
        val lines = text.split('\n')
        val measuredWidth = lines.maxOfOrNull { trackedTextWidth(it, paint, spacingPx) } ?: 0f
        val measuredHeight = max(style.sizeDp * document.scale * 1.36f, 1f) * lines.size
        val widthSpec = dimensionSpec(
            document, node.optString("layout_width", "wrap_content"), maxWidth, maxHeight
        )
        val heightSpec = dimensionSpec(
            document, node.optString("layout_height", "wrap_content"), maxWidth, maxHeight
        )
        val width = when (widthSpec.first) {
            "fixed" -> widthSpec.second
            "match" -> maxWidth
            else -> measuredWidth
        }
        val height = when (heightSpec.first) {
            "fixed" -> heightSpec.second
            "match" -> maxHeight
            else -> measuredHeight
        }
        return NodeSize(width.coerceAtLeast(0f), height.coerceAtLeast(0f))
    }

    private fun dimensionSpec(
        document: Document,
        raw: String,
        maxWidth: Float,
        maxHeight: Float
    ): Pair<String, Float> {
        val value = raw.trim().lowercase(Locale.ROOT)
        return when {
            value == "wrap_content" || value.isBlank() -> "wrap" to 0f
            value == "match_parent" -> "match" to 0f
            else -> "fixed" to dimension(document, value, maxWidth, maxHeight)
        }
    }

    private fun dimension(
        document: Document,
        raw: String,
        maxWidth: Float,
        maxHeight: Float
    ): Float {
        val value = raw.trim().lowercase(Locale.ROOT)
        if (value.isBlank() || value == "wrap_content" || value == "match_parent") return 0f
        return runCatching {
            when {
                value.endsWith("%w") -> value.removeSuffix("%w").toFloat() * maxWidth / 100f
                value.endsWith("%h") -> value.removeSuffix("%h").toFloat() * maxHeight / 100f
                value.endsWith("dp") -> value.removeSuffix("dp").toFloat() * document.scale
                value.endsWith("px") -> value.removeSuffix("px").toFloat() * document.scale
                else -> value.toFloat() * document.scale
            }.coerceIn(-maxWidth.coerceAtLeast(1f), max(maxWidth, maxHeight) * 1.5f)
        }.getOrDefault(0f)
    }

    private fun drawNode(
        context: Context,
        document: Document,
        node: JSONObject,
        canvas: Canvas,
        source: Bitmap,
        x: Float,
        y: Float,
        parentWidth: Float,
        parentHeight: Float,
        isRoot: Boolean = false
    ) {
        val type = node.optString("type")
        val size = measureNode(document, node, parentWidth, parentHeight)
        val rect = RectF(x, y, x + size.width, y + size.height)
        when (type) {
            "Layout" -> {
                drawLayoutBackground(context, document, node, canvas, rect)
                val orientation = node.optString("orientation", "vertical").lowercase(Locale.ROOT)
                val children = node.optJSONArray("childViews") ?: return
                var cursorX = x
                var cursorY = y
                for (index in 0 until children.length()) {
                    val child = children.optJSONObject(index) ?: continue
                    val childSize = measureNode(document, child, size.width, size.height)
                    val marginLeft = dimension(document, child.optString("margin_left", "0dp"), size.width, size.height)
                    val marginTop = dimension(document, child.optString("margin_top", "0dp"), size.width, size.height)
                    val gravity = child.optString("layout_gravity").ifBlank {
                        node.optString("gravity", "")
                    }
                    val childX: Float
                    val childY: Float
                    when (orientation) {
                        "vertical" -> {
                            cursorY += marginTop
                            childX = alignedX(x, size.width, childSize.width, gravity) + marginLeft
                            childY = cursorY
                            cursorY += childSize.height
                        }
                        "horizontal" -> {
                            cursorX += marginLeft
                            childX = cursorX
                            childY = alignedY(y, size.height, childSize.height, gravity) + marginTop
                            cursorX += childSize.width
                        }
                        else -> {
                            childX = alignedX(x, size.width, childSize.width, gravity) + marginLeft
                            childY = alignedY(y, size.height, childSize.height, gravity) + marginTop
                        }
                    }
                    drawNode(
                        context, document, child, canvas, source,
                        childX, childY, size.width, size.height
                    )
                }
                if (isRoot) {
                    // Root background is intentionally drawn first; the photo node then
                    // covers its own rectangle while any outer canvas remains as designed.
                }
            }
            "ImageView" -> {
                if (node.optString("id") == "src_image_view") {
                    canvas.drawBitmap(
                        source,
                        null,
                        rect,
                        Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
                    )
                } else {
                    val path = parsePath(node.optString("path"))
                        ?: error("Licensed watermark image node has no supported path.")
                    when (path.path) {
                        "__fuji_logo__" -> {
                            // Generic ${logo}/custom_icon placeholders are used by several
                            // vendor packs. Do not brand Leica/Disney/Film/Standard templates as Fuji.
                            if (isFujifilmWatermarkGroup(document.template.group)) {
                                val drawable = ContextCompat.getDrawable(context, R.drawable.fujifilm_logo_white)
                                    ?: error("Fujifilm logo drawable is missing.")
                                path.foregroundIndex?.let { foregroundColor(document, it) }?.let { tint ->
                                    drawable.setColorFilter(tint, PorterDuff.Mode.SRC_IN)
                                }
                                drawable.setBounds(rect.left.roundToInt(), rect.top.roundToInt(),
                                    rect.right.roundToInt(), rect.bottom.roundToInt())
                                drawable.draw(canvas)
                            }
                        }
                        "__separator__" -> {
                            val color = path.foregroundIndex?.let { foregroundColor(document, it) }
                                ?: if (document.settings.invert) Color.WHITE else Color.BLACK
                            val thickness = max(1f, min(rect.width(), rect.height()) * 0.12f)
                            canvas.drawRect(
                                RectF(rect.left, rect.centerY() - thickness / 2f,
                                    rect.right, rect.centerY() + thickness / 2f),
                                Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }
                            )
                        }
                        else -> {
                            val asset = resolveAssetFile(document.template.configFile.parentFile, path.path)
                            require(asset.isFile && asset.length() in 1..MAX_IMAGE_BYTES) {
                                "Licensed watermark image asset is missing: " + path.path
                            }
                            val bitmap = cachedTemplateBitmap(asset)
                                ?: error("Could not decode licensed watermark image: " + path.path)
                            val color = path.foregroundIndex?.let { foregroundColor(document, it) }
                            val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
                            if (path.kind == "fill" && color != null) {
                                paint.colorFilter = PorterDuffColorFilter(color, PorterDuff.Mode.SRC_IN)
                            }
                            canvas.drawBitmap(bitmap, null, rect, paint)
                        }
                    }
                }
            }
            "TextView" -> drawText(document, node, canvas, rect, parentWidth, parentHeight)
            else -> error("Unsupported licensed watermark node type: " + type)
        }
    }

    private fun drawText(
        document: Document,
        node: JSONObject,
        canvas: Canvas,
        rect: RectF,
        parentWidth: Float,
        parentHeight: Float
    ) {
        val text = resolveNodeText(document, node, parentWidth, parentHeight)
        if (text.isBlank()) return
        val style = fontStyle(document, node.optString("font_ref"))
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
            color = style.color
            typeface = style.typeface
            textSize = (style.sizeDp * document.scale).coerceAtLeast(1f)
            textAlign = Paint.Align.LEFT
            if (style.shadowRadiusPx > 0f && style.shadowColor != null) {
                setShadowLayer(
                    style.shadowRadiusPx,
                    style.shadowDxPx,
                    style.shadowDyPx,
                    style.shadowColor
                )
            }
        }
        val spacingPx = watermarkLetterSpacingPixels(style.letterSpacing, paint.textSize)
        val lines = text.split('\n')
        val lineHeight = paint.textSize * 1.28f
        val blockHeight = lineHeight * lines.size
        val verticalGravity = node.optString("gravity")
        val top = when {
            verticalGravity.contains("center_vertical") || verticalGravity == "center" ->
                rect.centerY() - blockHeight / 2f
            verticalGravity.contains("bottom") -> rect.bottom - blockHeight
            else -> rect.top
        }
        val baselineOffset = -paint.ascent()
        val horizontalAlignment = watermarkTextHorizontalAlignment(node.optString("gravity"))
        val rectParams = node.optJSONObject("rect_params")
        if (rectParams != null) {
            val width = rectParams.optDouble("rect_width", rect.width().toDouble()).toFloat()
                .takeIf { it > 0f } ?: rect.width()
            val height = rectParams.optDouble("rect_height", blockHeight.toDouble()).toFloat()
                .takeIf { it > 0f } ?: blockHeight
            val padX = rectParams.optDouble("rect_text_width_gap", 0.0).toFloat() * document.scale
            val padY = rectParams.optDouble("rect_text_height_gap", 0.0).toFloat() * document.scale
            val plate = RectF(rect.left - padX, top - padY, rect.left - padX + width, top - padY + height)
            val fill = resolveColor(document, rectParams.optString("rect_background_color", ""))
                ?: Color.TRANSPARENT
            if (fill ushr 24 != 0) canvas.drawRoundRect(plate, 4f * document.scale, 4f * document.scale,
                Paint(Paint.ANTI_ALIAS_FLAG).apply { color = fill })
            val stroke = resolveColor(document, rectParams.optString("rect_line_color", ""))
            if (stroke != null) {
                val lineWidth = rectParams.optDouble("rect_line_width", 1.0).toFloat() * document.scale
                canvas.drawRoundRect(
                    plate, 4f * document.scale, 4f * document.scale,
                    Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = stroke
                        this.style = Paint.Style.STROKE
                        this.strokeWidth = lineWidth.coerceAtLeast(1f)
                    }
                )
            }
        }
        lines.forEachIndexed { index, line ->
            if (line.isNotBlank()) {
                val lineWidth = trackedTextWidth(line, paint, spacingPx)
                val lineX = when (horizontalAlignment) {
                    WatermarkTextHorizontalAlignment.END -> rect.right - lineWidth
                    WatermarkTextHorizontalAlignment.CENTER -> rect.centerX() - lineWidth / 2f
                    WatermarkTextHorizontalAlignment.START -> rect.left
                }
                drawTrackedText(
                    canvas = canvas,
                    text = line,
                    x = lineX,
                    baseline = top + baselineOffset + index * lineHeight,
                    paint = paint,
                    letterSpacingPx = spacingPx
                )
            }
        }
    }

    private fun trackedTextWidth(text: String, paint: Paint, letterSpacingPx: Float): Float {
        if (text.isEmpty()) return 0f
        val iterator = BreakIterator.getCharacterInstance(Locale.ROOT)
        iterator.setText(text)
        var start = iterator.first()
        var end = iterator.next()
        var width = 0f
        var clusterCount = 0
        while (end != BreakIterator.DONE) {
            width += paint.measureText(text, start, end)
            clusterCount++
            start = end
            end = iterator.next()
        }
        return (width + (clusterCount - 1).coerceAtLeast(0) * letterSpacingPx).coerceAtLeast(0f)
    }

    private fun drawTrackedText(
        canvas: Canvas,
        text: String,
        x: Float,
        baseline: Float,
        paint: Paint,
        letterSpacingPx: Float
    ) {
        if (text.isEmpty()) return
        val iterator = BreakIterator.getCharacterInstance(Locale.ROOT)
        iterator.setText(text)
        var start = iterator.first()
        var end = iterator.next()
        var cursor = x
        var isFirst = true
        while (end != BreakIterator.DONE) {
            if (!isFirst) cursor += letterSpacingPx
            val cluster = text.substring(start, end)
            canvas.drawText(cluster, cursor, baseline, paint)
            cursor += paint.measureText(cluster)
            isFirst = false
            start = end
            end = iterator.next()
        }
    }

    private fun findPhotoImageNode(
        document: Document,
        node: JSONObject,
        x: Float,
        y: Float,
        parentWidth: Float,
        parentHeight: Float
    ): RectF? {
        if (node.optString("type") == "ImageView" && node.optString("id") == "src_image_view") {
            val size = measureNode(document, node, parentWidth, parentHeight)
            return RectF(x, y, x + size.width, y + size.height)
        }
        if (node.optString("type") != "Layout") return null
        val size = measureNode(document, node, parentWidth, parentHeight)
        val orientation = node.optString("orientation", "vertical").lowercase(Locale.ROOT)
        val children = node.optJSONArray("childViews") ?: return null
        var cx = x
        var cy = y
        for (index in 0 until children.length()) {
            val child = children.optJSONObject(index) ?: continue
            val childSize = measureNode(document, child, size.width, size.height)
            val ml = dimension(document, child.optString("margin_left", "0dp"), size.width, size.height)
            val mt = dimension(document, child.optString("margin_top", "0dp"), size.width, size.height)
            val gravity = child.optString("layout_gravity").ifBlank { node.optString("gravity", "") }
            val px: Float
            val py: Float
            when (orientation) {
                "vertical" -> {
                    cy += mt
                    px = alignedX(x, size.width, childSize.width, gravity) + ml
                    py = cy
                    cy += childSize.height
                }
                "horizontal" -> {
                    cx += ml
                    px = cx
                    py = alignedY(y, size.height, childSize.height, gravity) + mt
                    cx += childSize.width
                }
                else -> {
                    px = alignedX(x, size.width, childSize.width, gravity) + ml
                    py = alignedY(y, size.height, childSize.height, gravity) + mt
                }
            }
            val found = findPhotoImageNode(document, child, px, py, size.width, size.height)
            if (found != null) return found
        }
        return null
    }

    private fun findWatermarkBounds(
        document: Document,
        node: JSONObject,
        x: Float,
        y: Float,
        parentWidth: Float,
        parentHeight: Float
    ): DrawBounds? {
        val type = node.optString("type")
        if (type == "ImageView" && node.optString("id") == "src_image_view") return null
        val size = measureNode(document, node, parentWidth, parentHeight)
        if (type == "TextView") {
            val text = resolveNodeText(document, node, parentWidth, parentHeight)
            return if (text.isNotBlank()) DrawBounds(x, y, x + size.width, y + size.height) else null
        }
        if (type == "ImageView") {
            val path = parsePath(node.optString("path")) ?: return null
            if (path.path == "__fuji_logo__") {
                // Do not treat an intentionally removed generic vendor logo as visible
                // watermark content during pixel-proof bounds calculation.
                return if (isFujifilmWatermarkGroup(document.template.group)) {
                    DrawBounds(x, y, x + size.width, y + size.height)
                } else null
            }
            if (path.path == "__separator__") {
                return DrawBounds(x, y, x + size.width, y + size.height)
            }
            val asset = resolveAssetFile(document.template.configFile.parentFile, path.path)
            return if (asset.isFile && asset.length() in 1..MAX_IMAGE_BYTES) {
                DrawBounds(x, y, x + size.width, y + size.height)
            } else null
        }
        if (type != "Layout") return null
        val orientation = node.optString("orientation", "vertical").lowercase(Locale.ROOT)
        val children = node.optJSONArray("childViews") ?: return null
        val union = DrawBounds(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY, Float.NEGATIVE_INFINITY, Float.NEGATIVE_INFINITY)
        var cx = x
        var cy = y
        for (index in 0 until children.length()) {
            val child = children.optJSONObject(index) ?: continue
            val childSize = measureNode(document, child, size.width, size.height)
            val ml = dimension(document, child.optString("margin_left", "0dp"), size.width, size.height)
            val mt = dimension(document, child.optString("margin_top", "0dp"), size.width, size.height)
            val gravity = child.optString("layout_gravity").ifBlank { node.optString("gravity", "") }
            val px: Float
            val py: Float
            when (orientation) {
                "vertical" -> {
                    cy += mt
                    px = alignedX(x, size.width, childSize.width, gravity) + ml
                    py = cy
                    cy += childSize.height
                }
                "horizontal" -> {
                    cx += ml
                    px = cx
                    py = alignedY(y, size.height, childSize.height, gravity) + mt
                    cx += childSize.width
                }
                else -> {
                    px = alignedX(x, size.width, childSize.width, gravity) + ml
                    py = alignedY(y, size.height, childSize.height, gravity) + mt
                }
            }
            findWatermarkBounds(document, child, px, py, size.width, size.height)?.let {
                union.include(RectF(it.left, it.top, it.right, it.bottom))
            }
        }
        return union.takeIf { it.right > it.left && it.bottom > it.top }
    }

    private fun alignedX(parentX: Float, parentWidth: Float, childWidth: Float, gravity: String): Float = when {
        gravity.contains("right") -> parentX + parentWidth - childWidth
        gravity == "center" || gravity.contains("center_horizontal") -> parentX + (parentWidth - childWidth) / 2f
        else -> parentX
    }

    private fun alignedY(parentY: Float, parentHeight: Float, childHeight: Float, gravity: String): Float = when {
        gravity.contains("bottom") -> parentY + parentHeight - childHeight
        gravity.contains("center_vertical") || gravity == "center" -> parentY + (parentHeight - childHeight) / 2f
        else -> parentY
    }

    private val supportedSystemTypefaceNames = setOf(
        "default", "sans-serif", "sans-serif-light", "sans-serif-medium",
        "sans-serif-black", "sans-serif-condensed", "sans-serif-condensed-light",
        "sans-serif-condensed-medium", "sans-serif-smallcaps", "serif",
        "serif-monospace", "monospace", "casual", "cursive"
    )

    private fun isFontSupported(document: Document, ref: String): Boolean {
        val entry = document.wmRes.optJSONObject("fonts")?.optJSONObject(ref) ?: return false
        val typefaceName = entry.optString("typeface", "default").trim()
        if (typefaceName.startsWith("@file=")) {
            val relative = typefaceName.removePrefix("@file=").replace('\\', '/')
            val parts = relative.split('/').filter { it.isNotBlank() }
            if (parts.isEmpty() || parts.any { it == "." || it == ".." }) return false
            val file = File(document.template.configFile.parentFile, parts.joinToString(File.separator))
            return file.isFile && file.length() in 1..8L * 1024L * 1024L
        }
        return typefaceName in supportedSystemTypefaceNames
    }

    private fun fontStyle(document: Document, ref: String): FontStyle {
        document.fontStyleCache[ref]?.let { return it }
        val entry = document.wmRes.optJSONObject("fonts")?.optJSONObject(ref)
            ?: error("Licensed watermark font reference is missing: " + ref)
        val size = entry.optDouble("size", 20.0).toFloat().coerceIn(6f, 160f)
        val typefaceName = entry.optString("typeface", "default").trim()
        val typeface = if (typefaceName.startsWith("@file=")) {
            val path = typefaceName.removePrefix("@file=").replace('\\', '/')
            val file = File(document.template.configFile.parentFile, path)
            require(file.isFile && file.length() in 1..8L * 1024L * 1024L) {
                "Licensed watermark font is missing: " + path
            }
            val variation = entry.optString("variation", "").trim()
            val cacheKey = "file:" + file.absolutePath + ":" + file.length() + ":" +
                file.lastModified() + ":" + variation
            cachedTypeface(cacheKey) {
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O && variation.isNotBlank()) {
                    Typeface.Builder(file).setFontVariationSettings(variation).build()
                } else {
                    Typeface.createFromFile(file)
                }
            }
        } else {
            require(typefaceName in supportedSystemTypefaceNames) {
                "Unsupported licensed watermark typeface: " + typefaceName
            }
            val family = if (typefaceName == "default") "sans-serif" else typefaceName
            val weight = watermarkFontWeightFromVariation(entry.optString("variation"))
            val cacheKey = "system:" + family + ":" + (weight?.toString() ?: "normal")
            cachedTypeface(cacheKey) {
                val baseTypeface = Typeface.create(family, Typeface.NORMAL)
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P && weight != null) {
                    Typeface.create(baseTypeface, weight, false)
                } else {
                    baseTypeface
                }
            }
        }
        val color = entry.optString("color").takeIf { it.isNotBlank() }?.let { resolveColor(document, it) }
            ?: if (document.settings.invert) Color.WHITE else Color.BLACK
        val spacing = entry.optDouble("letterSpacing", 0.0).toFloat()
        val shadow = entry.optJSONArray("shadow")
        fun shadowValue(index: Int): Float = shadow?.optString(index, "0f")
            ?.trim()?.removeSuffix("f")?.toFloatOrNull()?.times(document.scale) ?: 0f
        val shadowRadius = shadowValue(0).coerceAtLeast(0f)
        val shadowDx = shadowValue(1)
        val shadowDy = shadowValue(2)
        val shadowColor = shadow?.optString(3)?.takeIf { it.isNotBlank() }?.let {
            resolveColor(document, it)
        }
        return FontStyle(
            size, color, typeface, spacing,
            shadowRadius, shadowDx, shadowDy, shadowColor
        ).also {
            document.fontStyleCache[ref] = it
        }
    }

    private fun resolveNodeText(
        document: Document,
        node: JSONObject,
        parentWidth: Float,
        parentHeight: Float
    ): String {
        val raw = node.optString("text", "")
        var text = resolveText(document, raw)
        if (node.optBoolean("text_upper", false)) text = text.uppercase(Locale.ROOT)
        if (text.isNotBlank() && raw.startsWith("@location=")) {
            val maxLines = Regex("locationMaxLines=([0-9]+)")
                .find(raw)?.groupValues?.getOrNull(1)?.toIntOrNull()?.coerceIn(1, 8) ?: 1
            val widthSpec = dimensionSpec(
                document, node.optString("layout_width", "wrap_content"), parentWidth, parentHeight
            )
            val widthConstraint = when (widthSpec.first) {
                "fixed" -> widthSpec.second
                "match", "wrap" -> parentWidth
                else -> 0f
            }
            if (maxLines > 1 && widthConstraint > 0f) {
                val style = fontStyle(document, node.optString("font_ref"))
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    typeface = style.typeface
                    textSize = (style.sizeDp * document.scale).coerceAtLeast(1f)
                }
                val spacingPx = watermarkLetterSpacingPixels(style.letterSpacing, paint.textSize)
                text = watermarkWrapTextToMaxLines(text, widthConstraint, maxLines) {
                    trackedTextWidth(it, paint, spacingPx)
                }
            }
        }
        return text
    }

    private fun isBackgroundSupported(document: Document, node: JSONObject, raw: String): Boolean {
        if (raw.startsWith("@background=")) {
            val name = raw.removePrefix("@background=").trim()
            val option = document.wmRes.optJSONArray("background")?.let { array ->
                (0 until array.length()).mapNotNull { array.optJSONObject(it) }
                    .firstOrNull { it.optString("name") == name }
            } ?: return false
            val value = option.optString("value", "")
            val parts = value.split(';').map { it.trim() }
            if (parts.any { it.startsWith("@algo=") }) {
                // Some gradients are explicitly optional, but noise/blur processing is
                // not implemented by this renderer and is never silently substituted.
                return node.optBoolean("background_optional", false) &&
                    parts.none { it.startsWith("@algo=noise_blur") || it.startsWith("@algo=light_blur") || it.startsWith("@algo=dark_blur") }
            }
            val color = parts.firstOrNull { it.startsWith("@color=") }?.removePrefix("@color=")
            val image = parts.firstOrNull { it.startsWith("@img=") }?.removePrefix("@img=")
            val colorValid = color?.let { runCatching { Color.parseColor(it) }.isSuccess } ?: false
            val imageValid = image?.let {
                val file = resolveAssetFile(document.template.configFile.parentFile, it)
                file.isFile && file.length() in 1..MAX_IMAGE_BYTES
            } ?: false
            // Image-backed backgrounds remain unsupported unless explicitly optional.
            // Optional image/algorithm decoration is omitted by design.
            if (image != null && !node.optBoolean("background_optional", false)) return false
            colorValid || (imageValid && node.optBoolean("background_optional", false))
        }
        return resolveColor(document, raw) != null
    }

    private fun drawLayoutBackground(
        context: Context,
        document: Document,
        node: JSONObject,
        canvas: Canvas,
        rect: RectF
    ) {
        val raw = node.optString("background", "").trim()
        if (raw.isBlank()) return
        if (raw.startsWith("@background=")) {
            resolveColor(document, raw)?.let { color ->
                if (Color.alpha(color) != 0) {
                    canvas.drawRect(rect, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color })
                }
            }
            // Optional image/algorithm decorations are omitted deliberately. This keeps
            // the verification baseline a flat, deterministic color rather than treating
            // texture/noise pixels as proof that watermark text was actually rendered.
            return
        }
        resolveColor(document, raw)?.let { color ->
            if (Color.alpha(color) != 0) {
                canvas.drawRect(rect, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color })
            }
        }
    }

    private fun resolveTemplateBackground(document: Document, root: JSONObject): Int {
        val raw = root.optString("background", "")
        val parsed = resolveColor(document, raw)
            ?: if (document.settings.invert) Color.BLACK else Color.WHITE
        return if (Color.alpha(parsed) == 0) Color.BLACK else parsed
    }

    private fun resolveColor(document: Document, expression: String): Int? {
        val raw = expression.trim()
        if (raw.isBlank() || raw == "transparent" || raw == "@background=transparent") return Color.TRANSPARENT
        if (raw.startsWith("#")) return runCatching { Color.parseColor(raw) }.getOrNull()
        val requestedBackgroundName = raw.removePrefix("@background=").trim()
        if (raw.startsWith("@background=")) {
            val backgroundName = watermarkEffectiveBackgroundName(
                requestedBackgroundName,
                document.settings.invert
            )
            val options = document.wmRes.optJSONArray("background")
            if (options != null) {
                for (index in 0 until options.length()) {
                    val option = options.optJSONObject(index) ?: continue
                    if (option.optString("name").equals(backgroundName, true)) {
                        val value = option.optString("value")
                        val colorToken = value.split(';').firstOrNull { it.trim().startsWith("@color=") }
                            ?.trim()?.removePrefix("@color=")
                        if (!colorToken.isNullOrBlank()) {
                            return runCatching { Color.parseColor(colorToken) }.getOrNull()
                        }
                        return if (backgroundName.contains("transparent")) Color.TRANSPARENT else null
                    }
                }
            }
            return when (backgroundName.lowercase(Locale.ROOT)) {
                "white" -> Color.WHITE
                "black" -> Color.BLACK
                "transparent_white", "transparent_black", "transparent" -> Color.TRANSPARENT
                else -> null
            }
        }
        if (raw.startsWith("@foreground=")) {
            val index = raw.removePrefix("@foreground=").toIntOrNull() ?: return null
            return foregroundColor(document, index)
        }
        return runCatching { Color.parseColor(raw) }.getOrNull()
    }

    private fun foregroundColor(document: Document, index: Int): Int? {
        val selectedBackground = if (document.settings.invert) "black" else "white"
        val backgrounds = document.wmRes.optJSONArray("background") ?: return null
        var fallback: JSONObject? = null
        for (i in 0 until backgrounds.length()) {
            val option = backgrounds.optJSONObject(i) ?: continue
            if (fallback == null) fallback = option
            if (option.optString("name").equals(selectedBackground, true)) {
                fallback = option
                break
            }
        }
        val foreground = fallback?.optJSONArray("foreground") ?: return null
        val value = foreground.optString(index, "")
        return runCatching { Color.parseColor(value) }.getOrNull()
    }

    private fun parsePath(raw: String): PathSpec? {
        if (raw.isBlank()) return null
        val values = raw.split(';').mapNotNull { item ->
            val split = item.split('=', limit = 2)
            if (split.size == 2) split[0].trim() to split[1].trim() else null
        }.toMap()
        val path = values["path"] ?: return null
        val kind = values["pathType"] ?: "direct"
        val foreground = values["foreground"]?.toIntOrNull()
        val resolved = when {
            path.contains("$" + "{logo}") || path == "custom_icon" || path == "icon_signature" ->
                "__fuji_logo__"
            path == "separator" -> "__separator__"
            path.startsWith("@type_") || path.contains("@{") -> "__unsupported__"
            else -> path
        }
        return PathSpec(kind, resolved, foreground)
    }

    private fun validateNodeResources(document: Document, node: JSONObject): Boolean {
        return when (node.optString("type")) {
            "Layout" -> {
                val background = node.optString("background", "").trim()
                val optionalBackground = node.optBoolean("background_optional", false)
                val backgroundSupported = background.isBlank() ||
                    isBackgroundSupported(document, node, background) ||
                    optionalBackground
                val children = node.optJSONArray("childViews") ?: JSONArray()
                backgroundSupported && (0 until children.length()).all { index ->
                    val child = children.optJSONObject(index) ?: return@all false
                    validateNodeResources(document, child)
                }
            }
            "TextView" -> {
                val ref = node.optString("font_ref")
                isFontSupported(document, ref)
            }
            "ImageView" -> {
                if (node.optString("id") == "src_image_view") true else {
                    val path = parsePath(node.optString("path")) ?: return false
                    when (path.path) {
                        "__fuji_logo__", "__separator__" -> true
                        else -> {
                            val asset = resolveAssetFile(document.template.configFile.parentFile, path.path)
                            asset.isFile && asset.length() in 1..MAX_IMAGE_BYTES
                        }
                    }
                }
            }
            else -> false
        }
    }

    private fun watermarkOnlyVerificationRegion(
        bounds: DrawBounds,
        photo: Rect,
        width: Int,
        height: Int
    ): Rect? {
        val raw = bounds.toSafeRect(width, height) ?: return null
        val insidePhoto = Rect(
            max(raw.left, photo.left),
            max(raw.top, photo.top),
            min(raw.right, photo.right),
            min(raw.bottom, photo.bottom)
        )
        val outsidePhotoArea = raw.width() * raw.height() - max(0, insidePhoto.width()) * max(0, insidePhoto.height())
        // Keep the measured watermark-node union intact. ImageSink now distinguishes
        // overlay pixels (compared with the pre-watermark source bitmap) from footer
        // pixels (compared with the template background), so both can be verified in
        // one sample grid without admitting untouched photo texture as proof.
        return raw.takeIf { insidePhoto.width() >= 2 && insidePhoto.height() >= 2 || outsidePhotoArea > 0 }
    }

    private fun resolveAssetFile(templateDirectory: File, path: String): File {
        val safeName = path.replace('\\', '/').split('/').filter { it.isNotBlank() && it != "." && it != ".." }
        if (safeName.isEmpty()) return File(templateDirectory, "__missing__")
        val relative = safeName.joinToString(File.separator)
        val candidates = listOf(
            File(templateDirectory, relative),
            File(templateDirectory.parentFile, relative),
            File(templateDirectory.parentFile?.parentFile, relative),
            File(templateDirectory.parentFile?.parentFile?.parentFile, relative)
        )
        return candidates.firstOrNull { it.isFile && it.length() <= MAX_IMAGE_BYTES }
            ?: File(templateDirectory, relative)
    }

    private fun resolveText(document: Document, raw: String): String {
        val text = raw.trim()
        if (text.isBlank()) return ""
        if (text.startsWith("@model=")) {
            return watermarkModelText(
                text,
                document.metadata.cameraName,
                document.settings.fields.cameraName
            )
        }
        if (text.startsWith("@exif=")) {
            return watermarkExifText(
                text,
                focal = document.metadata.focal(document.settings),
                aperture = document.metadata.aperture,
                shutter = document.metadata.shutter,
                iso = document.metadata.iso,
                showFocal = document.settings.fields.focalLength,
                showAperture = document.settings.fields.aperture,
                showShutter = document.settings.fields.shutter,
                showIso = document.settings.fields.iso
            )
        }
        if (text.startsWith("@time=")) {
            val key = text.substringAfter('=').removePrefix("@")
            val sourceFormat = document.i18n.optJSONObject(key)?.optString("default", "")?.takeIf { it.isNotBlank() }
                ?: when {
                    key.contains("yyyy_MM_dd_HH_mm") -> "yyyy.MM.dd HH:mm"
                    key.contains("yyyy_MM_dd") -> "yyyy.MM.dd"
                    key.endsWith("HH_mm") -> "HH:mm"
                    key.endsWith("week") -> "EEE"
                    key.endsWith("_MM") -> "MM"
                    key.endsWith("_dd") -> "dd"
                    else -> ""
                }
            val format = watermarkVisibleTimeFormat(
                sourceFormat,
                showDate = document.settings.fields.date,
                showTime = document.settings.fields.time
            )
            if (format.isBlank()) return ""
            val formatRequiresTime = Regex("[HhKkmsSa]").containsMatchIn(format)
            val timestamp = document.metadata.timeMillisOrNull(formatRequiresTime) ?: return ""
            return runCatching {
                SimpleDateFormat(format, Locale.US).apply { isLenient = false }.format(Date(timestamp))
            }.getOrDefault("")
        }
        if (text.startsWith("@location=")) {
            if (!document.settings.locationEnabled || !document.settings.fields.location) return ""
            val expression = text.substringAfter('=')
            val value = watermarkLocationText(
                expression,
                document.metadata.coordinates,
                document.metadata.visibleLocation(document.settings)
            )
            if (value.isBlank()) return ""
            val limit = Regex("locationLimit=([0-9.]+)").find(expression)?.groupValues?.getOrNull(1)
                ?.toFloatOrNull()?.coerceIn(0.1f, 1f)
            return if (limit != null) value.take((value.length * limit).roundToInt().coerceAtLeast(1)) else value
        }
        if (text.startsWith("@filter=")) {
            if (!document.settings.fields.filter) return ""
            return watermarkFilterText(
                text.substringAfter('='),
                document.metadata.filterName,
                document.metadata.filterBadge
            )
        }
        if (text.startsWith("@custom=")) {
            val defaultKey = Regex("@defaultText=([^;]+)").find(text)?.groupValues?.getOrNull(1)
            val translated = defaultKey?.let {
                document.i18n.optJSONObject(it.removePrefix("@"))?.optString("default", "").orEmpty()
            }.orEmpty()
            return watermarkCustomTextForTemplate(
                text,
                document.metadata.customText,
                translated
            )
        }
        return text
    }

    private fun WatermarkPhotoMetadata.timeMillisOrNull(requireTime: Boolean): Long? =
        parseWatermarkTimestamp(date, time, requireTime)

    private fun Float.floorSafe(): Int = kotlin.math.floor(this).toInt()
    private fun Float.ceilSafe(): Int = ceil(this).toInt()
}
