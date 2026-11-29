package com.example.camui

import android.content.Context
import kotlin.math.roundToInt

/**
 * Immutable color recipe shared by the live GPU preview and the JPEG renderer.
 * The preference names are kept stable so camera restarts preserve the recipe.
 */
internal data class ColorPipelineParams(
    val lutId: String,
    val intensity: Float,
    /** -1 faded / +1 rich: saturation and contrast. */
    val toneX: Float,
    /** -1 dark / +1 bright: exposure in EV with highlight roll-off. */
    val toneY: Float,
    val highlights: Float,
    val shadows: Float,
    val colorChrome: Float,
    val sharpness: Float,
    val noiseReduction: Float
) {
    companion object {
        fun from(context: Context, lutId: String): ColorPipelineParams {
            val prefs = context.getSharedPreferences("fujifilm_settings", Context.MODE_PRIVATE)
            val active = !lutId.equals("None", ignoreCase = true)
            return ColorPipelineParams(
                lutId = lutId,
                intensity = if (active) prefs.getFloat("film_filter_intensity", 1f).coerceIn(0f, 1f) else 1f,
                toneX = if (active) prefs.getFloat("film_custom_temperature", 0f).coerceIn(-1f, 1f) else 0f,
                toneY = if (active) prefs.getFloat("film_custom_tone", 0f).coerceIn(-1f, 1f) else 0f,
                highlights = if (active) prefs.getFloat("film_custom_highlight", 0f).coerceIn(-1f, 1f) else 0f,
                shadows = if (active) prefs.getFloat("film_custom_shadow", 0f).coerceIn(-1f, 1f) else 0f,
                colorChrome = if (active) prefs.getFloat("film_custom_color_chrome", 0f).coerceIn(0f, 1f) else 0f,
                sharpness = if (active) prefs.getFloat("film_custom_sharpness", 0f).coerceIn(0f, 1f) else 0f,
                noiseReduction = if (active) prefs.getFloat("film_custom_noise_reduction", 0f).coerceIn(0f, 1f) else 0f
            )
        }
    }

    /** The same proportional spatial radius is used by preview and full-size JPEG. */
    fun spatialRadius(width: Int, height: Int): Int =
        (minOf(width, height).coerceAtLeast(1) * 0.0012f).roundToInt().coerceAtLeast(1)
}
