package com.example.camui

/**
 * Source-level guard for licensed PNG LUT imports.
 *
 * HDR conversion/processing LUTs are never registered as selectable sRGB film looks.
 * The original resource pack remains preserved in app-private storage for provenance.
 */
internal object LicensedLutImportPolicy {
    fun isHdrLutSourcePath(path: String): Boolean {
        val normalized = path.replace('\\\\', '/')
        return normalized.split('/').any { segment ->
            segment.contains("hdr", ignoreCase = true)
        }
    }
}
