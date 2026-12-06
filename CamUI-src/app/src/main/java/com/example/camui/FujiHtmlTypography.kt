package com.example.camui

import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight

/**
 * Typeface set shipped inside the camera app for the HTML reference design.
 * Saira SemiCondensed is used as the local Barlow Condensed-style UI face;
 * Share Tech Mono is used for technical readouts and LCD-style numerals.
 */
internal object FujiHtmlTypography {
    val condensed = FontFamily(
        Font(R.font.saira_semicondensed_regular, FontWeight.Normal),
        Font(R.font.saira_semicondensed_medium, FontWeight.Medium),
        Font(R.font.saira_semicondensed_semibold, FontWeight.SemiBold),
        Font(R.font.saira_semicondensed_bold, FontWeight.Bold)
    )
    val mono = FontFamily(Font(R.font.share_tech_mono, FontWeight.Normal))
}
