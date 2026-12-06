package com.example.camui

/** Rules that keep X Half and X Half Film independent from the standard camera UI. */
internal object XHalfModePolicy {
    const val LOCKED_ZOOM_RATIO = 1f
    const val OUTPUT_HEIGHT_OVER_WIDTH = 4f / 3f
    // UI viewfinder is fixed portrait 3:4 while the app window and HUD remain landscape.
    const val PREVIEW_WIDTH_OVER_HEIGHT = 3f / 4f
    const val FILM_ROLL_FRAMES = 318

    val FILM_FOCUS_METERS = listOf(0.1f, 0.3f, 3f, 5f)
    val FILM_FOCUS_FEET_LABELS = listOf("0.3", "1", "10", "16")

    /**
     * X-Half's sensor orientation is cross-axis to the landscape-locked app:
     * physical landscape grip produces a portrait 3:4 file; physical portrait grip
     * produces a landscape 4:3 file. Only the still-image output orientation changes.
     */
    fun frameIsLandscapeForPhysicalRotation(physicalLandscape: Boolean): Boolean = !physicalLandscape

    fun outputHeightOverWidth(isLandscapeFrame: Boolean): Float =
        if (isLandscapeFrame) 3f / 4f else OUTPUT_HEIGHT_OVER_WIDTH

    /** The on-screen frame never rotates; only the captured image follows the grip. */
    fun previewWidthOverHeight(isLandscapeFrame: Boolean): Float = PREVIEW_WIDTH_OVER_HEIGHT

    fun allowsManualExposureControls(filmMode: Boolean): Boolean = !filmMode

    fun visibleFilters(items: List<Pair<String, String>>): List<Pair<String, String>> {
        val fuji = items.filter { (id, name) ->
            id != "None" && XPro3ModePolicy.isFujifilmLook(id, name)
        }.distinctBy { it.first }
        return listOf("None" to "Original") + fuji
    }

    /** Count all displayed choices, including Original, exactly once. */
    fun filterCount(items: List<Pair<String, String>>): Int =
        items.distinctBy { it.first }.size.coerceAtLeast(1)

    /** One-based position in the same unique list used for the total. */
    fun filterPosition(items: List<Pair<String, String>>, selectedId: String): Int {
        val uniqueIds = items.map { it.first }.distinct()
        val index = uniqueIds.indexOf(selectedId)
        return if (index < 0) 1 else index + 1
    }

    fun allowsNovaOne(): Boolean = false
    fun allowsNightShot(): Boolean = false
    fun lockedZoomRatio(): Float = LOCKED_ZOOM_RATIO

    /** OFF -> 2s -> 5s -> 10s -> OFF. */
    fun nextFilmTimerSeconds(current: Int): Int = when (current) {
        0 -> 2
        2 -> 5
        5 -> 10
        else -> 0
    }

    /** Camera2 focus distances are diopters; convert metres to a normalized lens position. */
    fun focusFractionForDistance(distanceMeters: Float, maximumDiopters: Float): Float {
        if (!distanceMeters.isFinite() || distanceMeters <= 0f ||
            !maximumDiopters.isFinite() || maximumDiopters <= 0f
        ) return 0f
        return ((1f / distanceMeters) / maximumDiopters).coerceIn(0f, 1f)
    }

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
