package com.example.camui

/** X-Pro 3 uses only Fujifilm-branded looks and disables the computational stack modes. */
internal object XPro3ModePolicy {
    private val sourceFujifilmFilterIds = setOf("1300003", "1300016", "1300017")
    private val sourceFujifilmFilterNames = setOf("fj", "x-pro3 01", "x-pro3 02")

    fun isFujifilmLook(id: String, displayName: String): Boolean {
        val normalizedId = id.lowercase().trim()
        val normalizedName = displayName.lowercase().trim()
        val sourceIdMatch = sourceFujifilmFilterIds.any { sourceId ->
            normalizedId == sourceId ||
                Regex("(^|[^0-9])" + sourceId + "($|[^0-9])").containsMatchIn(normalizedId)
        }
        return sourceIdMatch ||
            normalizedId.contains("fuji") ||
            normalizedName.startsWith("fujifilm") ||
            normalizedName in sourceFujifilmFilterNames ||
            normalizedName in setOf(
                "provia", "velvia", "astia", "classic chrome", "classic neg",
                "eterna", "pro neg std", "pro neg hi", "nostalgic neg",
                "reala ace", "acros", "bleach bypass"
            )
    }

    fun visibleFujifilmLooks(items: List<Pair<String, String>>): List<Pair<String, String>> =
        items.filter { (id, name) -> isFujifilmLook(id, name) }
            .distinctBy { it.first }

    fun allowsLunaDream(xPro3Enabled: Boolean): Boolean = !xPro3Enabled
    fun allowsNightShot(xPro3Enabled: Boolean): Boolean = !xPro3Enabled
    fun allowsRawDream(xPro3Enabled: Boolean): Boolean = !xPro3Enabled

    /** Shared held-zoom acceleration curve; camera requests are still throttled separately. */
    fun zoomSpeed(heldMillis: Long): Float {
        val normalized = (heldMillis.coerceAtLeast(0L) / 450f).coerceIn(0f, 1f)
        return 1.05f + 1.15f * normalized
    }
}
