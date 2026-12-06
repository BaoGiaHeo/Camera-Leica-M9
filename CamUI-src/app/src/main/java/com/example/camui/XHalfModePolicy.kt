package com.example.camui

/** X-Half is an independent camera surface; it keeps only Fujifilm film looks. */
internal object XHalfModePolicy {
    const val LOCKED_ZOOM_RATIO = 1f
    // X Half's portrait film frame follows the handset grip, not the app's fixed landscape UI.
    const val PORTRAIT_OUTPUT_HEIGHT_OVER_WIDTH = 4f / 3f
    const val LANDSCAPE_OUTPUT_HEIGHT_OVER_WIDTH = 3f / 4f
    const val PORTRAIT_PREVIEW_WIDTH_OVER_HEIGHT = 3f / 4f
    const val LANDSCAPE_PREVIEW_WIDTH_OVER_HEIGHT = 4f / 3f

    fun outputHeightOverWidth(isLandscapeCapture: Boolean): Float =
        if (isLandscapeCapture) LANDSCAPE_OUTPUT_HEIGHT_OVER_WIDTH
        else PORTRAIT_OUTPUT_HEIGHT_OVER_WIDTH

    fun previewWidthOverHeight(isLandscapeCapture: Boolean): Float =
        if (isLandscapeCapture) LANDSCAPE_PREVIEW_WIDTH_OVER_HEIGHT
        else PORTRAIT_PREVIEW_WIDTH_OVER_HEIGHT

    /** Film mode is auto-exposure/auto-WB only; ordinary X Half retains sensor controls. */
    fun allowsManualExposureControls(filmMode: Boolean): Boolean = !filmMode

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
