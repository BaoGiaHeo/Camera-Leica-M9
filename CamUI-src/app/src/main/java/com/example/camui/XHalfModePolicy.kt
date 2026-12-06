package com.example.camui

/** X-Half is an independent camera surface; it keeps only Fujifilm film looks. */
internal object XHalfModePolicy {
    const val LOCKED_ZOOM_RATIO = 1f
    // X Half's portrait film frame follows the handset grip, not the app's fixed landscape UI.
    const val PORTRAIT_OUTPUT_HEIGHT_OVER_WIDTH = 4f / 3f
    const val LANDSCAPE_OUTPUT_HEIGHT_OVER_WIDTH = 3f / 4f
    const val PORTRAIT_PREVIEW_WIDTH_OVER_HEIGHT = 3f / 4f
    const val LANDSCAPE_PREVIEW_WIDTH_OVER_HEIGHT = 4f / 3f

    /**
     * X Half's viewfinder sensor is mounted perpendicular to the landscape-locked app canvas:
     * physical portrait grip therefore produces a landscape 4:3 frame, and physical landscape
     * grip produces the portrait 3:4 frame (the same cross-axis behaviour as the X Half UI).
     */
    fun frameIsLandscapeForPhysicalRotation(physicalLandscape: Boolean): Boolean = !physicalLandscape

    fun outputHeightOverWidth(isLandscapeFrame: Boolean): Float =
        if (isLandscapeFrame) LANDSCAPE_OUTPUT_HEIGHT_OVER_WIDTH
        else PORTRAIT_OUTPUT_HEIGHT_OVER_WIDTH

    fun previewWidthOverHeight(isLandscapeFrame: Boolean): Float =
        if (isLandscapeFrame) LANDSCAPE_PREVIEW_WIDTH_OVER_HEIGHT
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
