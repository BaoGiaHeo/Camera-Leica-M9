package com.example.camui

import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight

/**
 * Exact font payloads extracted from the Fujifilm X Half Camera (4) reference.
 * Keep the four roles separate: interface/ISO, LCD readouts, filter wheel and OSD.
 */
internal object FujiHtmlTypography {
    val interfaceIso = FontFamily(
        Font(R.font.fuji_xhf4, FontWeight.Normal),
        Font(R.font.fuji_xhf4, FontWeight.Medium),
        Font(R.font.fuji_xhf4, FontWeight.SemiBold),
        Font(R.font.fuji_xhf4, FontWeight.Bold)
    )
    // Backwards-compatible alias used by the existing camera UI.
    val condensed = interfaceIso
    val lcd = FontFamily(Font(R.font.fuji_xhlcd, FontWeight.Normal))
    val filter = FontFamily(Font(R.font.fuji_xhflt, FontWeight.Normal))
    val osd = FontFamily(Font(R.font.fuji_xhosd, FontWeight.Normal))
    val mono = FontFamily(Font(R.font.share_tech_mono, FontWeight.Normal))
}
