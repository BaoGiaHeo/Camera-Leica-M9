package com.example.camui

/** X-Half is an independent camera surface; it keeps only Fujifilm film looks. */
internal object XHalfModePolicy {
    const val LOCKED_ZOOM_RATIO = 1f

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
