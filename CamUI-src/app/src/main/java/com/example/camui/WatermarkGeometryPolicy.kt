package com.example.camui

/**
 * Shared watermark geometry rules. All dimensions use the short side of the
 * final upright output image as their reference unit.
 */
internal fun watermarkFooterFractionForRows(rows: Int): Float = when (rows) {
    1 -> 0.075f
    2 -> 0.095f
    else -> 0.11f
}

internal fun watermarkLogoHeightFraction(size: String?): Float = when (size?.uppercase()) {
    "S" -> 0.020f
    "L" -> 0.034f
    else -> 0.026f
}

/**
 * Returns true when a light footer is required for legible dark text.
 * Dark images receive a light plate; bright images receive a dark plate.
 */
internal fun watermarkAutoUsesLightPlate(luminance: Float): Boolean =
    luminance.isFinite() && luminance <= 0.5f

internal data class WatermarkCaptionBrandLayout(
    val left: Float,
    val labelRight: Float,
    val modelLeft: Float,
    val modelRight: Float,
    val logoLeft: Float,
    val logoRight: Float,
    val groupWidth: Float
)

/** Keeps the Shot-on text and FUJIFILM mark as one centered, tightly spaced group. */
internal fun watermarkCaptionBrandLayout(
    canvasWidth: Float,
    labelWidth: Float,
    modelWidth: Float,
    logoWidth: Float,
    textSize: Float
): WatermarkCaptionBrandLayout {
    require(canvasWidth.isFinite() && canvasWidth > 0f)
    require(labelWidth.isFinite() && labelWidth >= 0f)
    require(modelWidth.isFinite() && modelWidth >= 0f)
    require(logoWidth.isFinite() && logoWidth >= 0f)
    require(textSize.isFinite() && textSize > 0f)
    val gap = textSize * 0.16f
    val groupWidth = labelWidth + modelWidth + gap + logoWidth
    val left = (canvasWidth - groupWidth) * 0.5f
    val labelRight = left + labelWidth
    val modelLeft = labelRight
    val modelRight = modelLeft + modelWidth
    val logoLeft = modelRight + gap
    val logoRight = logoLeft + logoWidth
    return WatermarkCaptionBrandLayout(
        left = left,
        labelRight = labelRight,
        modelLeft = modelLeft,
        modelRight = modelRight,
        logoLeft = logoLeft,
        logoRight = logoRight,
        groupWidth = groupWidth
    )
}
