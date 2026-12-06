package com.example.camui

/** X-Half is an independent camera surface; it keeps only Fujifilm film looks. */
internal object XHalfModePolicy {
    const val LOCKED_ZOOM_RATIO = 1f
    // X Half stores a portrait 3:4 frame even though the app body remains landscape.
    const val OUTPUT_HEIGHT_OVER_WIDTH = 4f / 3f
    const val PREVIEW_WIDTH_OVER_HEIGHT = 3f / 4f

    fun visibleFilters(items: List<Pair<String, String>>): List<Pair<String, String>> {
        val fuji = items.filter { (id, name) ->
            id != "None" && XPro3ModePolicy.isFujifilmLook(id, name)
        }.distinctBy { it.first }
        return listOf("None" to "Original") + fuji
    }

    /** X-Half is a single-frame, simple camera surface. */
    fun allowsNovaOne(): Boolean = false

    fun allowsNightShot(): Boolean = false

    /** Saved camera zoom is never restored while X-Half is selected. */
    fun lockedZoomRatio(): Float = LOCKED_ZOOM_RATIO
}
