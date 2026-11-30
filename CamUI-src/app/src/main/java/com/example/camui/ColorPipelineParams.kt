package com.example.camui

import android.content.Context
import kotlin.math.roundToInt

/**
 * A standalone Tone Pad recipe is active only when the user enabled it in Night Shot.
 * This keeps ordinary photos and LunaDream captures unchanged when Night Shot is off.
 */
internal fun isNightShotTonePadEnabled(
    nightShotMode: String?,
    storedEnabled: Boolean,
    cameraMode: String?,
    lunaDreamMode: String?
): Boolean = storedEnabled &&
    nightShotMode.equals("night", ignoreCase = true) &&
    cameraMode.equals("Pro", ignoreCase = true) &&
    lunaDreamMode.equals("off", ignoreCase = true)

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
            val tonePadActive = isNightShotTonePadEnabled(
                nightShotMode = prefs.getString("nightshot_mode", "off"),
                storedEnabled = prefs.getBoolean("nightshot_tone_pad_enabled", false),
                cameraMode = prefs.getString("camera_mode", "Pro"),
                lunaDreamMode = prefs.getString("lunadream_mode", "off")
            )
            val recipeIntensity = prefs.getFloat("film_filter_intensity", 1f).coerceIn(0f, 1f)
            val tonePadIntensity = prefs.getFloat("nightshot_tone_pad_intensity", 1f).coerceIn(0f, 1f)
            val baseToneX = if (active) {
                prefs.getFloat("film_custom_temperature", 0f).coerceIn(-1f, 1f)
            } else 0f
            val baseToneY = if (active) {
                prefs.getFloat("film_custom_tone", 0f).coerceIn(-1f, 1f)
            } else 0f
            val nightToneX = if (tonePadActive) {
                prefs.getFloat("nightshot_tone_pad_x", 0f).coerceIn(-1f, 1f) * tonePadIntensity
            } else 0f
            val nightToneY = if (tonePadActive) {
                prefs.getFloat("nightshot_tone_pad_y", 0f).coerceIn(-1f, 1f) * tonePadIntensity
            } else 0f
            return ColorPipelineParams(
                lutId = lutId,
                intensity = if (active) recipeIntensity else 1f,
                toneX = (baseToneX + nightToneX).coerceIn(-1f, 1f),
                toneY = (baseToneY + nightToneY).coerceIn(-1f, 1f),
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
