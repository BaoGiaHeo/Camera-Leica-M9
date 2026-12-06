package com.example.camui

/** Rules that keep X Half and X Half Film independent from the standard camera UI. */
internal object XHalfModePolicy {
    const val LOCKED_ZOOM_RATIO = 1f
    const val OUTPUT_HEIGHT_OVER_WIDTH = 4f / 3f
    const val PREVIEW_WIDTH_OVER_HEIGHT = 3f / 4f
    const val FILM_ROLL_FRAMES = 318

    val FILM_FOCUS_METERS = listOf(0.1f, 0.3f, 3f, 5f)
    val FILM_FOCUS_FEET_LABELS = listOf("0.3", "1", "10", "16")

    fun visibleFilters(items: List<Pair<String, String>>): List<Pair<String, String>> {
        val fuji = items.filter { (id, name) ->
            id != "None" && XPro3ModePolicy.isFujifilmLook(id, name)
        }.distinctBy { it.first }
        // X Half keeps a fixed 16-look Fujifilm film roll; other global catalogs remain independent.
        return listOf("None" to "Original") + fuji.take(16)
    }

    fun allowsNovaOne(): Boolean = false
    fun allowsNightShot(): Boolean = false
    fun lockedZoomRatio(): Float = LOCKED_ZOOM_RATIO

    /** X Half's dedicated timer: OFF -> 2s -> 5s -> 10s -> OFF. */
    fun nextFilmTimerSeconds(current: Int): Int = when (current) {
        0 -> 2
        2 -> 5
        5 -> 10
        else -> 0
    }

    /**
     * Camera2 LENS_INFO_MINIMUM_FOCUS_DISTANCE and LENS_FOCUS_DISTANCE are diopters.
     * A requested distance is mapped to 1/metres and clamped to the lens capability.
     */
    fun focusFractionForDistance(distanceMeters: Float, maximumDiopters: Float): Float {
        if (!distanceMeters.isFinite() || distanceMeters <= 0f ||
            !maximumDiopters.isFinite() || maximumDiopters <= 0f
        ) return 0f
        val requestedDiopters = 1f / distanceMeters
        return (requestedDiopters / maximumDiopters).coerceIn(0f, 1f)
    }

    fun focusDistanceIndex(distanceMeters: Float): Int =
        FILM_FOCUS_METERS.indices.minByOrNull { index ->
            kotlin.math.abs(FILM_FOCUS_METERS[index] - distanceMeters)
        } ?: 0

    fun formatRemainingFrames(value: Int): String = when {
        value < 0 -> "----"
        value > 9_999 -> "9.9K"
        else -> value.toString()
    }

    fun formatFilmFrameCounter(captured: Int): String =
        captured.coerceAtLeast(0).toString().padStart(2, '0')

    fun remainingFilmFrames(captured: Int): Int =
        (FILM_ROLL_FRAMES - captured.coerceAtLeast(0)).coerceAtLeast(0)
}
