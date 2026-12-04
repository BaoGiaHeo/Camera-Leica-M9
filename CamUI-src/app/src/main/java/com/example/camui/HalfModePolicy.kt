package com.example.camui

/** Reduced native camera surface: Fujifilm film looks only; no computational stacks. */
internal object HalfModePolicy {
    fun visibleFilters(items: List<Pair<String, String>>): List<Pair<String, String>> {
        val fuji = items.filter { (id, name) ->
            id != "None" && XPro3ModePolicy.isFujifilmLook(id, name)
        }.distinctBy { it.first }
        return listOf("None" to "Original") + fuji
    }
    fun allowsLunaDream(): Boolean = false
    fun allowsNightShot(): Boolean = false
    fun normalizeLunaDream(selected: String): String = if (allowsLunaDream()) selected else "off"
    fun normalizeNightShot(selected: String): String = if (allowsNightShot()) selected else "off"
}
