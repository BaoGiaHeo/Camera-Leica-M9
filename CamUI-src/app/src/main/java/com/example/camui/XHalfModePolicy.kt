package com.example.camui

/** X-Half is an independent camera surface; it keeps only Fujifilm film looks. */
internal object XHalfModePolicy {
    fun visibleFilters(items: List<Pair<String, String>>): List<Pair<String, String>> {
        val fuji = items.filter { (id, name) ->
            id != "None" && XPro3ModePolicy.isFujifilmLook(id, name)
        }.distinctBy { it.first }
        return listOf("None" to "Original") + fuji
    }
}
