package com.example.camui

import kotlin.math.roundToInt

/**
 * Exact flat color used by the selected watermark renderer in its footer/canvas.
 * Keep this in sync with WatermarkRenderer.drawBar/drawDot/drawSplit and the
 * canvas background used by CAPTION/GALLERY/PALETTE. The inverted BAR is pure
 * black (not the dark charcoal used by the other inverted layouts).
 */
internal fun watermarkVerificationBackgroundColor(
    layout: WatermarkLayoutType,
    invert: Boolean
): Int = when {
    layout == WatermarkLayoutType.BAR && invert -> 0xFF000000.toInt()
    invert || layout == WatermarkLayoutType.BLACK || layout == WatermarkLayoutType.DOT_DARK ->
        0xFF0F0F12.toInt()
    else -> 0xFFFFFFFF.toInt()
}

/**
 * Appearance selected in Watermark Studio is the canonical user-facing choice.
 * Legacy/automatic styles preserve the explicit invert toggle for compatibility.
 */
internal fun watermarkAppearanceInvert(appearance: String?, legacyInvert: Boolean): Boolean =
    when (appearance?.trim()?.lowercase()) {
        "white" -> false
        "black" -> true
        else -> legacyInvert
    }

internal fun resolveWatermarkAppearanceInvert(
    appearance: String?,
    legacyInvert: Boolean,
    appearanceMappingEnabled: Boolean
): Boolean = if (appearanceMappingEnabled) {
    watermarkAppearanceInvert(appearance, legacyInvert)
} else {
    legacyInvert
}

internal enum class WatermarkLayoutType(val id: String) {
    BAR("A"), CAPTION("B"), GALLERY("D"), BLACK("E"),
    DOT_LIGHT("F"), DOT_DARK("G"), SPLIT("H"), PALETTE("I"), FILM_FRAME("J");

    companion object {
        fun fromPreference(value: String?): WatermarkLayoutType = when (value?.lowercase()) {
            "caption", "b", "center_stack", "minimal_overlay" -> CAPTION
            "gallery", "d", "film_strip", "polaroid" -> GALLERY
            "black", "e", "lcd_osd" -> BAR
            // Legacy CARD and glass/data-card presets migrate to DOT LIGHT.
            "card", "c", "data_card", "glass_card", "dot", "dot_light", "dot-light", "f" -> DOT_LIGHT
            "dot_dark", "dot-dark", "viewfinder", "g" -> DOT_DARK
            "split", "h", "exposure_dial" -> SPLIT
            "palette", "i" -> PALETTE
            "film_frame", "film-frame", "signature", "j" -> FILM_FRAME
            "classic_bar", "corner_stamp" -> BAR
            else -> BAR
        }

        fun preferenceValue(type: WatermarkLayoutType): String = when (type) {
            BAR -> "bar"
            CAPTION -> "caption"
            GALLERY -> "gallery"
            BLACK -> "black"
            DOT_LIGHT -> "dot_light"
            DOT_DARK -> "dot_dark"
            SPLIT -> "split"
            PALETTE -> "palette"
            FILM_FRAME -> "film_frame"
        }
    }
}

internal data class WatermarkFieldVisibility(
    val cameraName: Boolean = true,
    val lens: Boolean = true,
    val focalLength: Boolean = true,
    val aperture: Boolean = true,
    val shutter: Boolean = true,
    val iso: Boolean = true,
    val date: Boolean = true,
    val time: Boolean = false,
    val location: Boolean = true,
    val filter: Boolean = true
)

internal data class WatermarkLayoutSettings(
    val layout: WatermarkLayoutType = WatermarkLayoutType.BAR,
    val sizeStep: Int = 0,
    val invert: Boolean = false,
    val fields: WatermarkFieldVisibility = WatermarkFieldVisibility(),
    val locationEnabled: Boolean = true,
    val locationMode: String = "PLACE",
    val useTrueFocalLength: Boolean = false,
    val customCameraName: String = "",
    val saveMode: String = "watermarked"
) {
    val sizeScale: Float get() = 1f + sizeStep.coerceIn(-2, 2) * 0.05f
}

internal data class WatermarkPhotoMetadata(
    val cameraName: String = "",
    val lensName: String = "",
    val focal35mm: String = "",
    val trueFocalLength: String = "",
    val aperture: String = "",
    val shutter: String = "",
    val iso: String = "",
    val date: String = "",
    val time: String = "",
    val location: String = "",
    val coordinates: String = "",
    val filterName: String = "",
    val filterCategory: String = "Fujifilm",
    val filterBadge: String = "",
    val customText: String = ""
) {
    fun focal(settings: WatermarkLayoutSettings): String =
        if (settings.useTrueFocalLength) trueFocalLength.ifBlank { focal35mm }
        else focal35mm.ifBlank { trueFocalLength }

    fun visibleLocation(settings: WatermarkLayoutSettings): String =
        if (!settings.locationEnabled || !settings.fields.location) "" else
            if (settings.locationMode.equals("COORDS", true)) coordinates.ifBlank { location }
            else location.ifBlank { coordinates }
}

internal data class WatermarkRect(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float
) {
    val width: Float get() = right - left
    val height: Float get() = bottom - top
    val centerX: Float get() = (left + right) * 0.5f
    val centerY: Float get() = (top + bottom) * 0.5f
}

internal data class WatermarkLayoutGeometry(
    val layout: WatermarkLayoutType,
    val sourceWidth: Int,
    val sourceHeight: Int,
    val shortSide: Float,
    val canvasWidth: Int,
    val canvasHeight: Int,
    val photoRect: WatermarkRect,
    val footerRect: WatermarkRect?,
    val cardRect: WatermarkRect?,
    val metadataRect: WatermarkRect?,
    val logoRect: WatermarkRect?,
    val badgeRect: WatermarkRect?,
    val visibleTextLines: Int
) {
    val outputAspectRatio: Float get() = canvasWidth.toFloat() / canvasHeight.coerceAtLeast(1)
    val outputRatioLabel: String get() = canvasWidth.toString() + ":" + canvasHeight
}

internal object WatermarkGeometry {
    fun build(
        sourceWidth: Int,
        sourceHeight: Int,
        settings: WatermarkLayoutSettings,
        metadata: WatermarkPhotoMetadata
    ): WatermarkLayoutGeometry {
        require(sourceWidth > 0 && sourceHeight > 0)
        val s = minOf(sourceWidth, sourceHeight).toFloat()
        val scale = settings.sizeScale
        val lineCount = lineCount(metadata, settings)
        val source = WatermarkRect(0f, 0f, sourceWidth.toFloat(), sourceHeight.toFloat())

        return when (settings.layout) {
            WatermarkLayoutType.BAR -> {
                val barHeight = (s * (10.35f + (lineCount - 1) * 4.06f) * scale / 100f)
                    .roundToInt().coerceAtLeast(1)
                val footer = WatermarkRect(0f, sourceHeight.toFloat(), sourceWidth.toFloat(), (sourceHeight + barHeight).toFloat())
                val logoHeight = s * fujiWatermarkMarkHeightFraction(sourceWidth, sourceHeight) * scale
                val logoWidth = logoHeight * 6.2f
                val logoLeft = s * 0.068f
                val metadataLeft = sourceWidth * fujiWatermarkMetadataLeftFraction(sourceWidth, sourceHeight)
                val metadataRight = (metadataLeft +
                    sourceWidth * fujiWatermarkMetadataWidthFraction(sourceWidth, sourceHeight))
                    .coerceAtMost(sourceWidth - s * 0.063f)
                WatermarkLayoutGeometry(
                    WatermarkLayoutType.BAR, sourceWidth, sourceHeight, s, sourceWidth, sourceHeight + barHeight,
                    source, footer, null,
                    WatermarkRect(metadataLeft, footer.top, metadataRight, footer.bottom),
                    WatermarkRect(logoLeft, footer.centerY - logoHeight / 2f, logoLeft + logoWidth, footer.centerY + logoHeight / 2f),
                    null, lineCount
                )
            }

            WatermarkLayoutType.CAPTION -> {
                val side = s * 0.041f * scale
                val top = side
                val lower = s * 0.23f * scale
                val cw = sourceWidth + (side * 2f).roundToInt()
                val ch = sourceHeight + side.roundToInt() + lower.roundToInt()
                val photo = WatermarkRect(side, top, side + sourceWidth, top + sourceHeight)
                val footer = WatermarkRect(0f, photo.bottom, cw.toFloat(), ch.toFloat())
                WatermarkLayoutGeometry(
                    WatermarkLayoutType.CAPTION, sourceWidth, sourceHeight, s, cw, ch,
                    photo, footer, null, footer, null, null, lineCount
                )
            }

            WatermarkLayoutType.GALLERY -> {
                val side = s * 0.05f * scale
                val lower = s * 0.246f * scale
                val cw = sourceWidth + (side * 2f).roundToInt()
                val ch = sourceHeight + side.roundToInt() + lower.roundToInt()
                val photo = WatermarkRect(side, side, side + sourceWidth, side + sourceHeight)
                val footer = WatermarkRect(0f, photo.bottom, cw.toFloat(), ch.toFloat())
                val logoH = s * 0.039f * scale
                val logoW = logoH * 6.2f
                val logoCenterY = photo.bottom + s * 0.074f * scale
                val logo = WatermarkRect((cw - logoW) / 2f, logoCenterY - logoH / 2f, (cw + logoW) / 2f, logoCenterY + logoH / 2f)
                WatermarkLayoutGeometry(
                    WatermarkLayoutType.GALLERY, sourceWidth, sourceHeight, s, cw, ch,
                    photo, footer, null, footer, logo, null, lineCount
                )
            }

            WatermarkLayoutType.BLACK -> {
                val side = s * 0.032f * scale
                val lower = s * 0.14f * scale
                val cw = sourceWidth + (side * 2f).roundToInt()
                val ch = sourceHeight + side.roundToInt() + lower.roundToInt()
                val photo = WatermarkRect(side, side, side + sourceWidth, side + sourceHeight)
                val footer = WatermarkRect(0f, photo.bottom, cw.toFloat(), ch.toFloat())
                val badge = s * 0.076f * scale
                val bx = side + s * 0.01f
                val badgeRect = WatermarkRect(bx, footer.centerY - badge / 2f, bx + badge, footer.centerY + badge / 2f)
                WatermarkLayoutGeometry(
                    WatermarkLayoutType.BLACK, sourceWidth, sourceHeight, s, cw, ch,
                    photo, footer, null, footer, null, badgeRect, lineCount
                )
            }

            WatermarkLayoutType.DOT_LIGHT, WatermarkLayoutType.DOT_DARK -> {
                val pad = s * 0.024f * scale
                val footerHeight = s * 0.176f * scale
                val cw = sourceWidth + (pad * 2f).roundToInt()
                val photo = WatermarkRect(pad, pad, pad + sourceWidth, pad + sourceHeight)
                val footer = WatermarkRect(0f, photo.bottom, cw.toFloat(), photo.bottom + footerHeight)
                val logoWidth = s * 0.182f * scale
                val logoHeight = logoWidth / 6.2f
                val logoLeft = s * 0.053f * scale
                val logo = WatermarkRect(
                    logoLeft, footer.centerY - logoHeight / 2f,
                    logoLeft + logoWidth, footer.centerY + logoHeight / 2f
                )
                WatermarkLayoutGeometry(
                    settings.layout, sourceWidth, sourceHeight, s, cw, footer.bottom.roundToInt(),
                    photo, footer, null, footer, logo, null, lineCount
                )
            }

            WatermarkLayoutType.SPLIT -> {
                val pad = s * 0.024f * scale
                val footerHeight = s * 0.11f * scale
                val cw = sourceWidth + (pad * 2f).roundToInt()
                val photo = WatermarkRect(pad, pad, pad + sourceWidth, pad + sourceHeight)
                val footer = WatermarkRect(0f, photo.bottom, cw.toFloat(), photo.bottom + footerHeight)
                val logoWidth = s * 0.15f * scale
                val logoHeight = logoWidth / 6.2f
                val logoLeft = footer.right - pad - logoWidth
                val logo = WatermarkRect(
                    logoLeft, footer.centerY - logoHeight / 2f,
                    logoLeft + logoWidth, footer.centerY + logoHeight / 2f
                )
                WatermarkLayoutGeometry(
                    WatermarkLayoutType.SPLIT, sourceWidth, sourceHeight, s, cw, footer.bottom.roundToInt(),
                    photo, footer, null, footer, logo, null, lineCount
                )
            }

            WatermarkLayoutType.FILM_FRAME -> {
                val pad = s * 0.032f * scale
                val footerHeight = s * 0.155f * scale
                val cw = sourceWidth + (pad * 2f).roundToInt()
                val photo = WatermarkRect(pad, pad, pad + sourceWidth, pad + sourceHeight)
                val footer = WatermarkRect(0f, photo.bottom, cw.toFloat(), photo.bottom + footerHeight)
                val logoWidth = s * 0.20f * scale
                val logoHeight = logoWidth / 6.2f
                val logoLeft = pad + s * 0.018f * scale
                val logo = WatermarkRect(
                    logoLeft, footer.centerY - logoHeight / 2f,
                    logoLeft + logoWidth, footer.centerY + logoHeight / 2f
                )
                WatermarkLayoutGeometry(
                    WatermarkLayoutType.FILM_FRAME, sourceWidth, sourceHeight, s, cw,
                    footer.bottom.roundToInt(), photo, footer, null, footer, logo, null, lineCount
                )
            }

            WatermarkLayoutType.PALETTE -> {
                val side = s * 0.045f * scale
                val top = s * 0.269f * scale
                val bottom = s * 0.295f * scale
                val cw = sourceWidth + (side * 2f).roundToInt()
                val ch = sourceHeight + (top + bottom).roundToInt()
                val photo = WatermarkRect(side, top, side + sourceWidth, top + sourceHeight)
                val footer = WatermarkRect(0f, photo.bottom, cw.toFloat(), ch.toFloat())
                val logoWidth = s * 0.316f * scale
                val logoHeight = logoWidth / 6.2f
                val logoLeft = (cw - logoWidth) * 0.5f
                val logoTop = s * 0.082f * scale
                val logo = WatermarkRect(logoLeft, logoTop, logoLeft + logoWidth, logoTop + logoHeight)
                WatermarkLayoutGeometry(
                    WatermarkLayoutType.PALETTE, sourceWidth, sourceHeight, s, cw, ch,
                    photo, footer, null, footer, logo, null, lineCount
                )
            }
        }
    }

    fun buildSpecs(metadata: WatermarkPhotoMetadata, settings: WatermarkLayoutSettings): String {
        val fields = settings.fields
        return buildList {
            if (fields.focalLength) metadata.focal(settings).takeIf { it.isNotBlank() }?.let(::add)
            if (fields.aperture) metadata.aperture.takeIf { it.isNotBlank() }?.let(::add)
            if (fields.shutter) metadata.shutter.takeIf { it.isNotBlank() }?.let(::add)
            if (fields.iso) metadata.iso.takeIf { it.isNotBlank() }?.let {
                add(if (it.startsWith("ISO", true)) it else "ISO $it")
            }
        }.joinToString(" ")
    }

    fun lineCount(metadata: WatermarkPhotoMetadata, settings: WatermarkLayoutSettings): Int {
        val specs = buildSpecs(metadata, settings)
        val model = metadata.cameraName.takeIf { settings.fields.cameraName }.orEmpty()
        val location = metadata.visibleLocation(settings)
        return listOf(specs, model, location).count { it.isNotBlank() }.coerceAtLeast(1)
    }
}
