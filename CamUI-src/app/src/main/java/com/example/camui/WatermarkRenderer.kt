package com.example.camui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.util.Log
import androidx.core.content.ContextCompat
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

internal object WatermarkRenderer {
    private const val TAG = "FUJI_WATERMARK_RENDER"
    private const val BLACK = 0xFF0A0A0A.toInt()
    private const val WHITE = 0xFFF2F2F2.toInt()
    private const val GREY = 0xFF8E8E8E.toInt()

    private data class Fonts(
        val regular: Typeface,
        val medium: Typeface,
        val semibold: Typeface,
        val regularCapRatio: Float,
        val mediumCapRatio: Float,
        val semiboldCapRatio: Float
    )
    private data class Fragment(val text: String, val typeface: Typeface, val color: Int, val capRatio: Float)

    // Typefaces and cap-height metrics are immutable for the lifetime of this process.
    // Cache them once so every preview/export render avoids reopening and parsing font files.
    private val fontsLock = Any()
    @Volatile
    private var cachedFonts: Fonts? = null

    private fun loadFonts(context: Context): Fonts {
        cachedFonts?.let { return it }
        return synchronized(fontsLock) {
            cachedFonts ?: run {
                val regular = context.resources.getFont(R.font.saira_semicondensed_regular)
                val medium = context.resources.getFont(R.font.saira_semicondensed_medium)
                val semibold = context.resources.getFont(R.font.saira_semicondensed_semibold)
                Fonts(
                    regular, medium, semibold,
                    readCapRatio(context, R.font.saira_semicondensed_regular, regular),
                    readCapRatio(context, R.font.saira_semicondensed_medium, medium),
                    readCapRatio(context, R.font.saira_semicondensed_semibold, semibold)
                ).also { cachedFonts = it }
            }
        }
    }

    private fun readCapRatio(context: Context, fontId: Int, typeface: Typeface): Float {
        val parsed = runCatching {
            val bytes = context.resources.openRawResource(fontId).use { it.readBytes() }
            parseCapRatio(bytes)
        }.getOrNull()
        if (parsed != null) return parsed
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            textSize = 100f
        }
        val bounds = Rect()
        paint.getTextBounds("H", 0, 1, bounds)
        Log.w(TAG, "SAIRA_OS2_CAPHEIGHT_FALLBACK fontId=" + fontId + " capAt100=" + bounds.height())
        return (bounds.height() / 100f).coerceIn(0.45f, 0.9f)
    }

    private fun parseCapRatio(bytes: ByteArray): Float? {
        if (bytes.size < 12) return null
        val buffer = ByteBuffer.wrap(bytes).order(ByteOrder.BIG_ENDIAN)
        val count = buffer.getShort(4).toInt() and 0xFFFF
        var os2 = -1
        var head = -1
        var os2Length = 0
        for (index in 0 until count) {
            val pos = 12 + index * 16
            if (pos + 16 > bytes.size) return null
            val tag = String(bytes, pos, 4, Charsets.US_ASCII)
            val offset = buffer.getInt(pos + 8).toLong() and 0xFFFFFFFFL
            val length = buffer.getInt(pos + 12).toLong() and 0xFFFFFFFFL
            if (offset > Int.MAX_VALUE || length > Int.MAX_VALUE) continue
            when (tag) {
                "OS/2" -> { os2 = offset.toInt(); os2Length = length.toInt() }
                "head" -> head = offset.toInt()
            }
        }
        if (os2 < 0 || head < 0 || os2Length < 90 || os2 + 90 > bytes.size || head + 20 > bytes.size) return null
        val unitsPerEm = buffer.getShort(head + 18).toInt() and 0xFFFF
        val version = buffer.getShort(os2).toInt() and 0xFFFF
        if (version < 2 || unitsPerEm <= 0) return null
        val capHeight = buffer.getShort(os2 + 88).toInt()
        if (capHeight <= 0 || capHeight >= unitsPerEm) return null
        return capHeight.toFloat() / unitsPerEm
    }

    fun outputDimensions(
        sourceWidth: Int,
        sourceHeight: Int,
        settings: WatermarkLayoutSettings,
        metadata: WatermarkPhotoMetadata
    ): Pair<Int, Int> {
        val geometry = WatermarkGeometry.build(sourceWidth, sourceHeight, settings, metadata)
        return geometry.canvasWidth to geometry.canvasHeight
    }

    /** Shared by the preview and final photo. The photograph itself is never resized. */
    fun render(
        context: Context,
        source: Bitmap,
        settings: WatermarkLayoutSettings,
        metadata: WatermarkPhotoMetadata
    ): Bitmap {
        require(!source.isRecycled && source.width > 0 && source.height > 0)
        val geometry = WatermarkGeometry.build(source.width, source.height, settings, metadata)
        val outputConfig = if (source.config == Bitmap.Config.RGB_565) {
            Bitmap.Config.RGB_565
        } else {
            Bitmap.Config.ARGB_8888
        }
        val output = Bitmap.createBitmap(geometry.canvasWidth, geometry.canvasHeight, outputConfig)
        try {
            draw(context, Canvas(output), source, geometry, settings, metadata)
            Log.i(
                TAG,
                "RENDER layout=" + settings.layout.id +
                    " source=" + source.width + "x" + source.height +
                    " output=" + output.width + "x" + output.height +
                    " S=" + geometry.shortSide +
                    " sizeStep=" + settings.sizeStep +
                    " lines=" + geometry.visibleTextLines
            )
            return output
        } catch (failure: Throwable) {
            output.recycle()
            throw failure
        }
    }

    /** Preview and export use the same layout/drawing functions; only preview source pixels are reduced. */
    fun renderPreview(
        context: Context,
        source: Bitmap,
        settings: WatermarkLayoutSettings,
        metadata: WatermarkPhotoMetadata,
        maximumLongSide: Int = 1600
    ): Bitmap {
        val factor = min(1f, maximumLongSide.toFloat() / max(source.width, source.height))
        val previewSource = if (factor < 0.999f) {
            Bitmap.createScaledBitmap(
                source,
                (source.width * factor).roundToInt().coerceAtLeast(1),
                (source.height * factor).roundToInt().coerceAtLeast(1),
                true
            )
        } else source
        return try {
            render(context, previewSource, settings, metadata)
        } finally {
            if (previewSource !== source && !previewSource.isRecycled) previewSource.recycle()
        }
    }

    private fun draw(
        context: Context,
        canvas: Canvas,
        source: Bitmap,
        geometry: WatermarkLayoutGeometry,
        settings: WatermarkLayoutSettings,
        metadata: WatermarkPhotoMetadata
    ) {
        val fonts = loadFonts(context)
        val isDark = settings.invert ||
            settings.layout == WatermarkLayoutType.BLACK ||
            settings.layout == WatermarkLayoutType.DOT_DARK
        val primary = if (isDark) WHITE else BLACK
        val secondary = if (isDark) 0xFF9A9A9A.toInt() else GREY
        canvas.drawColor(watermarkVerificationBackgroundColor(settings.layout, settings.invert))

        drawSourceAtNativeSize(canvas, source, geometry.photoRect)
        when (geometry.layout) {
            WatermarkLayoutType.BAR -> drawBar(context, canvas, geometry, settings, metadata, fonts, primary, secondary)
            WatermarkLayoutType.CAPTION -> drawCaption(context, canvas, geometry, settings, metadata, fonts, isDark)
            WatermarkLayoutType.GALLERY -> drawGallery(context, canvas, geometry, settings, metadata, fonts)
            WatermarkLayoutType.BLACK -> drawBlack(context, canvas, geometry, settings, metadata, fonts)
            WatermarkLayoutType.DOT_LIGHT, WatermarkLayoutType.DOT_DARK ->
                drawDot(context, canvas, geometry, settings, metadata, fonts, isDark)
            WatermarkLayoutType.SPLIT ->
                drawSplit(context, canvas, geometry, settings, metadata, fonts, isDark)
            WatermarkLayoutType.PALETTE ->
                drawPalette(context, canvas, source, geometry, settings, metadata, fonts, isDark)
            WatermarkLayoutType.FILM_FRAME ->
                drawFilmFrame(context, canvas, geometry, settings, metadata, fonts, isDark)
        }
    }

    private fun drawSourceAtNativeSize(canvas: Canvas, source: Bitmap, rect: WatermarkRect) {
        require(rect.width.roundToInt() == source.width && rect.height.roundToInt() == source.height) {
            "Watermark photo rectangle must preserve source pixel dimensions"
        }
        canvas.drawBitmap(
            source,
            null,
            RectF(rect.left, rect.top, rect.right, rect.bottom),
            Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        )
    }

    /**
     * Fujifilm's app-owned watermark mark is deliberately an aperture glyph,
     * not a wordmark. No "FUJIFILM" lettering is burned into the photograph.
     */
    @Suppress("UNUSED_PARAMETER")
    private fun drawLogo(context: Context, canvas: Canvas, rect: WatermarkRect, white: Boolean) {
        val height = rect.height.coerceAtLeast(1f)
        val width = rect.width.coerceAtLeast(height)
        val ink = if (white) WHITE else 0xFF202124.toInt()
        val centerX = rect.left + height * 0.48f
        val centerY = rect.centerY
        val radius = height * 0.39f
        val stroke = (height * 0.055f).coerceAtLeast(1f)
        val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ink
            style = Paint.Style.STROKE
            strokeWidth = stroke
        }
        canvas.drawCircle(centerX, centerY, radius, ring)
        val bladePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ink
            style = Paint.Style.STROKE
            strokeWidth = stroke * 0.82f
            strokeCap = Paint.Cap.ROUND
        }
        canvas.save()
        for (index in 0 until 6) {
            canvas.save()
            canvas.rotate(index * 60f, centerX, centerY)
            canvas.drawLine(
                centerX - radius * 0.12f,
                centerY - radius * 0.12f,
                centerX + radius * 0.76f,
                centerY - radius * 0.76f,
                bladePaint
            )
            canvas.restore()
        }
        canvas.restore()
        canvas.drawCircle(
            centerX,
            centerY,
            height * 0.075f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ink }
        )
        val lineStart = rect.left + height * 1.10f
        val lineEnd = rect.right - height * 0.08f
        if (lineEnd > lineStart) {
            val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = ink
                strokeCap = Paint.Cap.ROUND
                strokeWidth = stroke * 0.88f
            }
            val lineGap = height * 0.22f
            val y = centerY
            canvas.drawLine(lineStart, y - lineGap, lineEnd, y - lineGap, linePaint)
            canvas.drawLine(lineStart, y, lineEnd - height * 0.18f, y, linePaint)
            canvas.drawLine(lineStart, y + lineGap, lineEnd - height * 0.36f, y + lineGap, linePaint)
        }
    }

    private fun fitPaint(
        text: String,
        typeface: Typeface,
        color: Int,
        capHeightPx: Float,
        maxWidth: Float,
        capRatio: Float,
        align: Paint.Align = Paint.Align.LEFT,
        minimumScale: Float = 0.85f
    ): Paint? {
        if (text.isBlank() || maxWidth <= 0f) return null
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
            this.typeface = typeface
            this.color = color
            textAlign = align
            textSize = (capHeightPx / capRatio.coerceIn(0.4f, 0.9f)).coerceAtLeast(1f)
        }
        val minimum = paint.textSize * minimumScale.coerceIn(0.5f, 1f)
        while (paint.measureText(text) > maxWidth && paint.textSize > minimum + 0.25f) {
            paint.textSize = (paint.textSize * 0.97f).coerceAtLeast(minimum)
        }
        return paint.takeIf { it.measureText(text) <= maxWidth }
    }

    private fun drawMeasuredText(
        canvas: Canvas,
        text: String,
        centerX: Float,
        centerY: Float,
        maxWidth: Float,
        capHeightPx: Float,
        typeface: Typeface,
        color: Int,
        capRatio: Float,
        align: Paint.Align = Paint.Align.CENTER,
        minimumScale: Float = 0.85f
    ): Boolean {
        val paint = fitPaint(text, typeface, color, capHeightPx, maxWidth, capRatio, align, minimumScale) ?: return false
        val cap = Rect()
        paint.getTextBounds("H", 0, 1, cap)
        val baseline = centerY - (cap.top + cap.bottom) * 0.5f
        canvas.drawText(text, centerX, baseline, paint)
        return true
    }

    private fun drawRichLine(
        canvas: Canvas,
        fragments: List<Fragment>,
        centerX: Float,
        centerY: Float,
        maxWidth: Float,
        capHeight: Float
    ): Boolean {
        val visible = fragments.filter { it.text.isNotBlank() }
        if (visible.isEmpty()) return false
        val paints = visible.map { fragment ->
            Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
                typeface = fragment.typeface
                color = fragment.color
                textSize = capHeight / fragment.capRatio.coerceIn(0.4f, 0.9f)
            }
        }
        var total = visible.indices.sumOf { paints[it].measureText(visible[it].text).toDouble() }.toFloat()
        if (total > maxWidth) {
            val factor = maxWidth / total
            if (factor < 0.85f) return false
            paints.forEach { it.textSize *= factor }
            total = visible.indices.sumOf { paints[it].measureText(visible[it].text).toDouble() }.toFloat()
        }
        val cap = Rect()
        paints.first().getTextBounds("H", 0, 1, cap)
        val baseline = centerY - (cap.top + cap.bottom) * 0.5f
        var x = centerX - total * 0.5f
        visible.indices.forEach { index ->
            canvas.drawText(visible[index].text, x, baseline, paints[index])
            x += paints[index].measureText(visible[index].text)
        }
        return true
    }

    private fun specs(metadata: WatermarkPhotoMetadata, settings: WatermarkLayoutSettings): String =
        WatermarkGeometry.buildSpecs(metadata, settings)

    /** Remove a maker prefix from the stamped model label; the Fuji mark itself is icon-only. */
    private fun cameraModelLabel(metadata: WatermarkPhotoMetadata): String =
        metadata.cameraName.trim()
            .replace(Regex("(?i)^FUJIFILM\\s+"), "")
            .ifBlank { "CAMERA" }

    private fun drawBar(
        context: Context, canvas: Canvas, geometry: WatermarkLayoutGeometry,
        settings: WatermarkLayoutSettings, metadata: WatermarkPhotoMetadata,
        fonts: Fonts, primary: Int, secondary: Int
    ) {
        val footer = geometry.footerRect ?: return
        canvas.drawRect(
            RectF(footer.left, footer.top, footer.right, footer.bottom),
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = watermarkVerificationBackgroundColor(WatermarkLayoutType.BAR, settings.invert)
            }
        )
        drawLogo(context, canvas, geometry.logoRect ?: return, settings.invert)
        val metadataArea = geometry.metadataRect ?: return
        val s = geometry.shortSide
        val lines = listOf(
            specs(metadata, settings),
            cameraModelLabel(metadata).takeIf { settings.fields.cameraName }.orEmpty(),
            metadata.visibleLocation(settings)
        ).filter { it.isNotBlank() }
        if (lines.isEmpty()) return
        val cap = s * 0.0235f * settings.sizeScale
        val step = s * 0.0406f * settings.sizeScale
        val blockHeight = cap + (lines.size - 1) * step
        val top = footer.centerY - blockHeight * 0.5f
        val right = metadataArea.right
        val textWidth = metadataArea.width.coerceAtLeast(s * 0.20f)
        lines.forEachIndexed { index, line ->
            drawMeasuredText(
                canvas, line, right, top + cap * 0.5f + index * step,
                textWidth, cap, fonts.medium,
                if (index == 0) primary else secondary,
                fonts.mediumCapRatio, Paint.Align.RIGHT
            )
        }
    }

    private fun drawCaption(
        context: Context,
        canvas: Canvas,
        geometry: WatermarkLayoutGeometry,
        settings: WatermarkLayoutSettings,
        metadata: WatermarkPhotoMetadata,
        fonts: Fonts,
        dark: Boolean
    ) {
        val footer = geometry.footerRect ?: return
        val footerTop = footer.top
        val centerX = geometry.canvasWidth * 0.5f
        val s = geometry.shortSide * settings.sizeScale
        val primary = if (dark) WHITE else BLACK
        val secondary = if (dark) 0xFFB7B7BC.toInt() else 0xFF6E6E6E.toInt()
        val location = metadata.visibleLocation(settings)

        val textSize = s * 0.025f
        val labelPaint = Paint().apply {
            typeface = fonts.regular
            color = secondary
            this.textSize = textSize
            isAntiAlias = true
            textAlign = Paint.Align.LEFT
        }
        val modelPaint = Paint().apply {
            typeface = fonts.semibold
            color = primary
            this.textSize = textSize
            isAntiAlias = true
            textAlign = Paint.Align.LEFT
        }
        val label = "Shot on "
        val model = cameraModelLabel(metadata)
        val baseLogoHeight = textSize * 1.12f
        val baseLogoWidth = baseLogoHeight * 6.2f
        val availableWidth = geometry.canvasWidth * 0.92f
        val brandGap = textSize * 0.16f
        val modelWidthBudget = (
            availableWidth - labelPaint.measureText(label) - baseLogoWidth - brandGap
        ).coerceAtLeast(textSize * 0.8f)
        val visibleModelCharacters = modelPaint.breakText(model, true, modelWidthBudget, null)
        val fittedModel = if (visibleModelCharacters < model.length) {
            model.take(visibleModelCharacters).trimEnd() + "…"
        } else {
            model
        }
        val naturalWidth = labelPaint.measureText(label) + modelPaint.measureText(fittedModel) +
            baseLogoWidth + brandGap
        val fitScale = (availableWidth / naturalWidth.coerceAtLeast(1f)).coerceIn(0.35f, 1f)
        labelPaint.textSize = textSize * fitScale
        modelPaint.textSize = textSize * fitScale
        val labelWidth = labelPaint.measureText(label)
        val modelWidth = modelPaint.measureText(fittedModel)
        val logoHeight = baseLogoHeight * fitScale
        val logoWidth = baseLogoWidth * fitScale
        val group = watermarkCaptionBrandLayout(
            canvasWidth = geometry.canvasWidth.toFloat(),
            labelWidth = labelWidth,
            modelWidth = modelWidth,
            logoWidth = logoWidth,
            textSize = textSize * fitScale
        )
        val rowCount = 1 +
            (if (settings.fields.focalLength || settings.fields.aperture ||
                settings.fields.shutter || settings.fields.iso) 1 else 0) +
            (if (location.isNotBlank()) 1 else 0)
        val centers = when (rowCount) {
            1 -> listOf(0.50f)
            2 -> listOf(0.34f, 0.72f)
            else -> listOf(0.25f, 0.55f, 0.84f)
        }
        val row1CenterY = footerTop + footer.height * centers[0]
        val baseline = row1CenterY - (modelPaint.ascent() + modelPaint.descent()) * 0.5f
        canvas.drawText(label, group.left, baseline, labelPaint)
        canvas.drawText(fittedModel, group.modelLeft, baseline, modelPaint)
        val textCenterY = row1CenterY
        drawLogo(
            context, canvas,
            WatermarkRect(
                group.logoLeft, textCenterY - logoHeight * 0.5f,
                group.logoRight, textCenterY + logoHeight * 0.5f
            ),
            dark
        )

        val f = settings.fields
        val line2 = buildList {
            if (f.focalLength) metadata.focal(settings).takeIf { it.isNotBlank() }?.let(::add)
            if (f.aperture) metadata.aperture.takeIf { it.isNotBlank() }?.let(::add)
            if (f.shutter) metadata.shutter.takeIf { it.isNotBlank() }?.let(::add)
            if (f.iso) metadata.iso.takeIf { it.isNotBlank() }?.let { add("ISO" + it.removePrefix("ISO").trim()) }
        }.joinToString("  ")
        var rowIndex = 1
        if (line2.isNotBlank()) {
            drawMeasuredText(
                canvas, line2, centerX, footerTop + footer.height * centers[rowIndex++],
                geometry.canvasWidth * 0.90f, s * 0.019f,
                fonts.regular, secondary, fonts.regularCapRatio
            )
        }
        if (location.isNotBlank()) {
            drawMeasuredText(
                canvas, location, centerX, footerTop + footer.height * centers[rowIndex],
                geometry.canvasWidth * 0.90f, s * 0.019f,
                fonts.regular, secondary, fonts.regularCapRatio
            )
        }
    }

    private fun drawDot(
        context: Context,
        canvas: Canvas,
        geometry: WatermarkLayoutGeometry,
        settings: WatermarkLayoutSettings,
        metadata: WatermarkPhotoMetadata,
        fonts: Fonts,
        dark: Boolean
    ) {
        val footer = geometry.footerRect ?: return
        val s = geometry.shortSide * settings.sizeScale
        val foreground = if (dark) WHITE else 0xFF0F0F12.toInt()
        val secondary = if (dark) 0xFFB9B9BD.toInt() else 0xFF5D5D62.toInt()
        canvas.drawRect(
            RectF(footer.left, footer.top, footer.right, footer.bottom),
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = if (dark) 0xFF0F0F12.toInt() else Color.WHITE }
        )
        drawLogo(context, canvas, geometry.logoRect ?: return, dark)
        val spec = specs(metadata, settings)
        val right = footer.right - s * 0.054f
        val cap = s * 0.025f
        val specPaint = fitPaint(
            spec, fonts.medium, foreground, cap, footer.width * 0.54f,
            fonts.mediumCapRatio, Paint.Align.RIGHT
        )
        if (specPaint != null) {
            val centerY = footer.centerY - s * 0.012f
            val bounds = Rect()
            specPaint.getTextBounds("H", 0, 1, bounds)
            val baseline = centerY - (bounds.top + bounds.bottom) * 0.5f
            val dotSize = s * 0.032f
            val dotX = right - specPaint.measureText(spec) - s * 0.029f - dotSize * 0.5f
            canvas.drawCircle(
                dotX, centerY, dotSize * 0.5f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF19B88F.toInt() }
            )
            canvas.drawText(spec, right, baseline, specPaint)
        }
        val secondaryLine = listOf(
            cameraModelLabel(metadata).takeIf { settings.fields.cameraName }.orEmpty(),
            metadata.date.takeIf { settings.fields.date }.orEmpty()
        ).filter { it.isNotBlank() }.joinToString("  ·  ")
        if (secondaryLine.isNotBlank()) {
            drawMeasuredText(
                canvas, secondaryLine, right, footer.centerY + s * 0.032f,
                footer.width * 0.54f, s * 0.014f,
                fonts.regular, secondary, fonts.regularCapRatio, Paint.Align.RIGHT
            )
        }
    }

    private fun drawSplit(
        context: Context,
        canvas: Canvas,
        geometry: WatermarkLayoutGeometry,
        settings: WatermarkLayoutSettings,
        metadata: WatermarkPhotoMetadata,
        fonts: Fonts,
        dark: Boolean
    ) {
        val footer = geometry.footerRect ?: return
        val s = geometry.shortSide * settings.sizeScale
        val primary = if (dark) WHITE else 0xFF101014.toInt()
        val secondary = if (dark) 0xFFB6B6BC.toInt() else 0xFF626269.toInt()
        canvas.drawRect(
            RectF(footer.left, footer.top, footer.right, footer.bottom),
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = if (dark) 0xFF0F0F12.toInt() else Color.WHITE }
        )
        val left = geometry.photoRect.left + s * 0.044f
        val name = cameraModelLabel(metadata).takeIf { settings.fields.cameraName }.orEmpty()
        val dateTime = listOf(
            metadata.date.takeIf { settings.fields.date }.orEmpty(),
            metadata.time.takeIf { settings.fields.time }.orEmpty()
        ).filter { it.isNotBlank() }.joinToString("  ")
        drawMeasuredText(
            canvas, name, left, footer.centerY - s * 0.012f,
            footer.width * 0.34f, s * 0.019f, fonts.semibold, primary,
            fonts.semiboldCapRatio, Paint.Align.LEFT
        )
        drawMeasuredText(
            canvas, dateTime, left, footer.centerY + s * 0.020f,
            footer.width * 0.34f, s * 0.014f, fonts.regular, secondary,
            fonts.regularCapRatio, Paint.Align.LEFT
        )

        val logo = geometry.logoRect ?: return
        val dividerX = logo.left - s * 0.025f
        canvas.drawLine(
            dividerX, footer.top + s * 0.018f,
            dividerX, footer.bottom - s * 0.018f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (dark) 0xFF626269.toInt() else 0xFFD0D0D4.toInt()
                strokeWidth = max(1f, s * 0.0012f)
            }
        )
        val right = dividerX - s * 0.025f
        drawMeasuredText(
            canvas, specs(metadata, settings), right, footer.centerY - s * 0.012f,
            footer.width * 0.36f, s * 0.019f, fonts.semibold, primary,
            fonts.semiboldCapRatio, Paint.Align.RIGHT
        )
        val attribution = listOf("Baoaka06", metadata.visibleLocation(settings))
            .filter { it.isNotBlank() }.joinToString("  ·  ")
        drawMeasuredText(
            canvas, attribution, right, footer.centerY + s * 0.020f,
            footer.width * 0.36f, s * 0.014f, fonts.regular, secondary,
            fonts.regularCapRatio, Paint.Align.RIGHT
        )
        drawLogo(context, canvas, logo, dark)
    }

    private fun drawFilmFrame(
        context: Context,
        canvas: Canvas,
        geometry: WatermarkLayoutGeometry,
        settings: WatermarkLayoutSettings,
        metadata: WatermarkPhotoMetadata,
        fonts: Fonts,
        dark: Boolean
    ) {
        val footer = geometry.footerRect ?: return
        val s = geometry.shortSide * settings.sizeScale
        val foreground = if (dark) WHITE else 0xFF17191B.toInt()
        val secondary = if (dark) 0xFFB6B8BC.toInt() else 0xFF666A70.toInt()
        canvas.drawRect(
            RectF(footer.left, footer.top, footer.right, footer.bottom),
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (dark) 0xFF111316.toInt() else Color.WHITE
            }
        )
        val photo = geometry.photoRect
        val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = if (dark) 0xFF484C52.toInt() else 0xFFE0E2E4.toInt()
            strokeWidth = max(1f, s * 0.0012f)
        }
        canvas.drawRect(RectF(photo.left, photo.top, photo.right, photo.bottom), framePaint)
        val logo = geometry.logoRect ?: return
        drawLogo(context, canvas, logo, dark)
        val dividerX = logo.right + s * 0.027f
        canvas.drawLine(
            dividerX, footer.top + s * 0.020f,
            dividerX, footer.bottom - s * 0.020f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (dark) 0xFF52565C.toInt() else 0xFFD9DBDE.toInt()
                strokeWidth = max(1f, s * 0.0012f)
            }
        )
        val left = dividerX + s * 0.028f
        val right = footer.right - s * 0.045f
        val identityLine = listOf(
            cameraModelLabel(metadata).takeIf { settings.fields.cameraName }.orEmpty(),
            metadata.date.takeIf { settings.fields.date }.orEmpty(),
            metadata.visibleLocation(settings)
        ).filter { it.isNotBlank() }.joinToString("  ·  ")
        drawMeasuredText(
            canvas, specs(metadata, settings), left, footer.centerY - s * 0.014f,
            (right - left).coerceAtLeast(1f), s * 0.021f,
            fonts.semibold, foreground, fonts.semiboldCapRatio, Paint.Align.LEFT
        )
        drawMeasuredText(
            canvas, identityLine, left, footer.centerY + s * 0.025f,
            (right - left).coerceAtLeast(1f), s * 0.0145f,
            fonts.regular, secondary, fonts.regularCapRatio, Paint.Align.LEFT
        )
        val filter = metadata.filterName.takeIf { settings.fields.filter && it.isNotBlank() }
        if (filter != null) {
            drawMeasuredText(
                canvas, filter.uppercase(java.util.Locale.ROOT), right, footer.centerY,
                s * 0.34f, s * 0.014f,
                fonts.medium, secondary, fonts.mediumCapRatio, Paint.Align.RIGHT
            )
        }
    }

    private fun drawPalette(
        context: Context,
        canvas: Canvas,
        source: Bitmap,
        geometry: WatermarkLayoutGeometry,
        settings: WatermarkLayoutSettings,
        metadata: WatermarkPhotoMetadata,
        fonts: Fonts,
        dark: Boolean
    ) {
        val s = geometry.shortSide * settings.sizeScale
        val foreground = if (dark) WHITE else 0xFF101014.toInt()
        val secondary = if (dark) 0xFFB6B6BC.toInt() else 0xFF65656B.toInt()
        val logo = geometry.logoRect
        if (logo != null) drawLogo(context, canvas, logo, dark)
        val name = cameraModelLabel(metadata).takeIf { settings.fields.cameraName }.orEmpty()
        drawMeasuredText(
            canvas, name, geometry.canvasWidth * 0.5f,
            geometry.photoRect.top - s * 0.075f,
            geometry.canvasWidth * 0.82f, s * 0.022f,
            fonts.semibold, foreground, fonts.semiboldCapRatio
        )

        val footer = geometry.footerRect ?: return
        val dateY = footer.top + s * 0.045f
        val specsY = footer.top + s * 0.087f
        val location = if (settings.locationMode.equals("COORDS", true)) {
            metadata.coordinates.ifBlank { metadata.location }
        } else metadata.visibleLocation(settings)
        val locationY = footer.top + s * 0.129f
        if (settings.fields.date) {
            drawMeasuredText(
                canvas, metadata.date, footer.centerX, dateY,
                footer.width * 0.90f, s * 0.016f, fonts.regular, secondary,
                fonts.regularCapRatio
            )
        }
        drawMeasuredText(
            canvas, specs(metadata, settings), footer.centerX, specsY,
            footer.width * 0.90f, s * 0.017f, fonts.medium, foreground,
            fonts.mediumCapRatio
        )
        if (settings.locationEnabled && settings.fields.location && location.isNotBlank()) {
            drawMeasuredText(
                canvas, location, footer.centerX, locationY,
                footer.width * 0.90f, s * 0.014f, fonts.regular, secondary,
                fonts.regularCapRatio
            )
        }

        val palette = extractWatermarkPalette(source, 5).ifEmpty { listOf(0xFF777777.toInt()) }
        val swatchHeight = s * 0.057f
        val swatchWidth = min(s * 0.72f, geometry.sourceWidth * 0.48f)
        val textBottom = locationY + s * 0.009f
        val defaultTop = footer.bottom - s * 0.082f
        val swatchTop = max(defaultTop, textBottom + s * 0.018f)
            .coerceAtMost(footer.bottom - swatchHeight - s * 0.012f)
        val left = footer.centerX - swatchWidth * 0.5f
        palette.take(5).let { colors ->
            repeat(5) { index ->
                val color = colors.getOrElse(index) { colors.last() }
                val x1 = left + swatchWidth * index / 5f
                val x2 = left + swatchWidth * (index + 1) / 5f
                canvas.drawRect(
                    x1, swatchTop, x2, swatchTop + swatchHeight,
                    Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }
                )
            }
        }
    }

    private fun drawGallery(
        context: Context, canvas: Canvas, geometry: WatermarkLayoutGeometry,
        settings: WatermarkLayoutSettings, metadata: WatermarkPhotoMetadata, fonts: Fonts
    ) {
        val photo = geometry.photoRect
        val primary = if (settings.invert) 0xFFF2F2F2.toInt() else 0xFF111111.toInt()
        val secondary = if (settings.invert) 0xFF9A9A9A.toInt() else 0xFF6E6E6E.toInt()
        drawLogo(context, canvas, geometry.logoRect ?: return, settings.invert)
        val s = geometry.shortSide
        drawRichLine(
            canvas,
            listOf(
                Fragment("Shot on ", fonts.regular, secondary, fonts.regularCapRatio),
                Fragment(cameraModelLabel(metadata), fonts.semibold, primary, fonts.semiboldCapRatio),
                Fragment(" | ", fonts.regular, secondary, fonts.regularCapRatio),
                Fragment(if (settings.fields.date) metadata.date else "", fonts.regular, secondary, fonts.regularCapRatio)
            ),
            geometry.canvasWidth * 0.5f, photo.bottom + s * 0.14f * settings.sizeScale,
            geometry.canvasWidth * 0.88f, s * 0.021f * settings.sizeScale
        )
        val location = metadata.visibleLocation(settings)
        if (location.isNotBlank()) {
            drawMeasuredText(
                canvas, location, geometry.canvasWidth * 0.5f, photo.bottom + s * 0.189f * settings.sizeScale,
                geometry.canvasWidth * 0.86f, s * 0.019f * settings.sizeScale,
                fonts.regular, secondary, fonts.regularCapRatio
            )
        }
    }

    private fun balancedBadgeLines(value: String): List<String> {
        val words = value.trim().uppercase(java.util.Locale.ROOT)
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }
        if (words.size <= 1) return listOf(value.trim().uppercase(java.util.Locale.ROOT))
        var best = words.size / 2
        var bestScore = Float.MAX_VALUE
        for (split in 1 until words.size) {
            val first = words.take(split).joinToString(" ")
            val second = words.drop(split).joinToString(" ")
            val score = maxOf(first.length, second.length) + kotlin.math.abs(first.length - second.length) * 0.35f
            if (score < bestScore) {
                bestScore = score
                best = split
            }
        }
        return listOf(words.take(best).joinToString(" "), words.drop(best).joinToString(" "))
    }

    private fun drawBlack(
        context: Context, canvas: Canvas, geometry: WatermarkLayoutGeometry,
        settings: WatermarkLayoutSettings, metadata: WatermarkPhotoMetadata, fonts: Fonts
    ) {
        val footer = geometry.footerRect ?: return
        val s = geometry.shortSide
        val filter = metadata.filterName.takeIf { settings.fields.filter && it.isNotBlank() && !it.equals("STD", true) }
        val badge = geometry.badgeRect
        if (filter != null && badge != null) {
            val badgeColour = when (metadata.filterCategory.lowercase()) {
                "classic", "vintage", "cổ điển" -> 0xFF2F8F7A.toInt()
                "monochrome", "black & white", "đen trắng" -> 0xFF6B6B6B.toInt()
                else -> 0xFF2FA05A.toInt()
            }
            canvas.drawRoundRect(
                RectF(badge.left, badge.top, badge.right, badge.bottom),
                s * 0.006f, s * 0.006f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply { color = badgeColour }
            )
            val badgeLines = balancedBadgeLines(filter)
            badgeLines.forEachIndexed { index, line ->
                drawMeasuredText(
                    canvas, line, badge.centerX,
                    badge.centerY + (index - (badgeLines.size - 1) / 2f) * s * 0.018f,
                    badge.width * 0.88f, s * 0.013f * settings.sizeScale,
                    fonts.semibold, Color.WHITE, fonts.semiboldCapRatio,
                    minimumScale = 0.70f
                )
            }
        }
        val leftStart = badge?.right?.plus(s * 0.016f) ?: footer.left + s * 0.01f
        val logoHeight = s * 0.022f * settings.sizeScale
        val logoWidth = logoHeight * 6.2f
        val logoCenterX = leftStart + logoWidth * 0.5f
        val logoCenterY = footer.centerY - s * 0.017f * settings.sizeScale
        drawLogo(
            context, canvas,
            WatermarkRect(logoCenterX - logoWidth / 2f, logoCenterY - logoHeight / 2f,
                logoCenterX + logoWidth / 2f, logoCenterY + logoHeight / 2f),
            true
        )
        if (filter != null) {
            drawMeasuredText(
                canvas, filter, logoCenterX, footer.centerY + s * 0.022f * settings.sizeScale,
                logoWidth * 1.65f, s * 0.014f * settings.sizeScale,
                fonts.regular, 0xFF9A9A9A.toInt(), fonts.regularCapRatio
            )
        }
        val f = settings.fields
        val specs = listOf(
            metadata.focal(settings).takeIf { f.focalLength }.orEmpty(),
            metadata.aperture.takeIf { f.aperture }.orEmpty(),
            metadata.shutter.removeSuffix("s").takeIf { f.shutter }.orEmpty(),
            metadata.iso.removePrefix("ISO").trim().let { if (f.iso && it.isNotBlank()) "ISO " + it else "" }
        ).filter { it.isNotBlank() }.joinToString(" ")
        val right = footer.right - s * 0.01f
        drawMeasuredText(
            canvas, specs, right, footer.centerY - s * 0.017f * settings.sizeScale,
            s * 0.60f, s * 0.0175f * settings.sizeScale,
            fonts.semibold, 0xFFF2F2F2.toInt(), fonts.semiboldCapRatio, Paint.Align.RIGHT
        )
        val lens = metadata.lensName.takeIf { f.lens }.orEmpty()
        val location = metadata.visibleLocation(settings)
        val lower = listOf(lens, location).filter { it.isNotBlank() }.joinToString(" · ")
        if (lower.isNotBlank()) {
            drawMeasuredText(
                canvas, lower, right, footer.centerY + s * 0.022f * settings.sizeScale,
                s * 0.60f, s * 0.014f * settings.sizeScale,
                fonts.regular, 0xFF9A9A9A.toInt(), fonts.regularCapRatio, Paint.Align.RIGHT
            )
        }
    }
}
