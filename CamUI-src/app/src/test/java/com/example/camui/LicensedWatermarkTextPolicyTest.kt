package com.example.camui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LicensedWatermarkTextPolicyTest {

    @Test
    fun combinedExifLineKeepsVisibleFieldsWhenOneFieldIsDisabled() {
        assertEquals(
            "f/1.8 1/125s ISO200",
            watermarkExifText(
                "@exif=@{focal}mm  f/@{aperture}  @{speed}s  ISO@{iso}",
                focal = "24mm",
                aperture = "f/1.8",
                shutter = "1/125s",
                iso = "ISO 200",
                showFocal = false,
                showAperture = true,
                showShutter = true,
                showIso = true
            )
        )
    }

    @Test
    fun standaloneExifFieldsRespectTheirOwnVisibility() {
        assertEquals(
            "1.8",
            watermarkExifText(
                "@exif=@{aperture}", "24mm", "f/1.8", "1/125s", "ISO 200",
                showFocal = true, showAperture = true, showShutter = true, showIso = true
            )
        )
        assertEquals(
            "ISO200",
            watermarkExifText(
                "@exif=ISO@{iso}", "24mm", "f/1.8", "1/125s", "ISO 200",
                showFocal = true, showAperture = true, showShutter = true, showIso = true
            )
        )
    }

    @Test
    fun exifLineIsEmptyOnlyWhenAllItsFieldsAreHiddenOrMissing() {
        assertEquals(
            "",
            watermarkExifText(
                "@exif=@{focal}mm  f/@{aperture}  @{speed}s  ISO@{iso}",
                focal = "24mm",
                aperture = "f/1.8",
                shutter = "1/125s",
                iso = "ISO 200",
                showFocal = false,
                showAperture = false,
                showShutter = false,
                showIso = false
            )
        )
    }

    @Test
    fun combinedDateTimeFormatHonorsIndependentVisibilityToggles() {
        val format = "yyyy.MM.dd HH:mm"
        assertEquals(format, watermarkVisibleTimeFormat(format, showDate = true, showTime = true))
        assertEquals("yyyy.MM.dd", watermarkVisibleTimeFormat(format, showDate = true, showTime = false))
        assertEquals("HH:mm", watermarkVisibleTimeFormat(format, showDate = false, showTime = true))
        assertEquals("", watermarkVisibleTimeFormat(format, showDate = false, showTime = false))
    }

    @Test
    fun dateAndTimeOnlyPatternsRespectTheirOwnVisibilityToggle() {
        assertEquals("", watermarkVisibleTimeFormat("yyyy.MM.dd", showDate = false, showTime = true))
        assertEquals("", watermarkVisibleTimeFormat("HH:mm", showDate = true, showTime = false))
        assertEquals("yyyy.MM.dd", watermarkVisibleTimeFormat("yyyy.MM.dd", showDate = true, showTime = false))
        assertEquals("HH:mm", watermarkVisibleTimeFormat("HH:mm", showDate = false, showTime = true))
    }

    @Test
    fun malformedCaptureTimeNeverFallsBackToUnixEpoch() {
        assertNull(parseWatermarkTimestamp("2026.02.30", "14:32"))
        assertNull(parseWatermarkTimestamp("not-a-date", "14:32"))
    }

    @Test
    fun validCaptureTimestampUsesTheFrozenCaptureDateAndTime() {
        assertNotNull(parseWatermarkTimestamp("2026.12.04", "13:43"))
        assertNotNull(parseWatermarkTimestamp("2026.12.04", ""))
    }

    @Test
    fun fontLetterSpacingIsInterpretedAsEm() {
        assertEquals(2f, watermarkLetterSpacingPixels(0.04f, 50f), 0.0001f)
        assertEquals(-0.4f, watermarkLetterSpacingPixels(-0.02f, 20f), 0.0001f)
    }

    @Test
    fun textGravityControlsTextAlignmentIndependentlyOfLayoutGravity() {
        assertEquals(
            WatermarkTextHorizontalAlignment.END,
            watermarkTextHorizontalAlignment("right|center_vertical")
        )
        assertEquals(
            WatermarkTextHorizontalAlignment.CENTER,
            watermarkTextHorizontalAlignment("center_horizontal")
        )
        assertEquals(
            WatermarkTextHorizontalAlignment.START,
            watermarkTextHorizontalAlignment("")
        )
    }

    @Test
    fun invertModeSwapsOnlyOpaqueWhiteAndBlackBackgrounds() {
        assertEquals("black", watermarkEffectiveBackgroundName("white", invert = true))
        assertEquals("white", watermarkEffectiveBackgroundName("black", invert = true))
        assertEquals("white", watermarkEffectiveBackgroundName("white", invert = false))
        assertEquals("transparent_white", watermarkEffectiveBackgroundName("transparent_white", invert = true))
    }

    @Test
    fun variableSystemFontWeightIsReadFromWghtAxis() {
        assertEquals(501, watermarkFontWeightFromVariation("'wght' 501"))
        assertEquals(380, watermarkFontWeightFromVariation("'wght' 380"))
        assertEquals(601, watermarkFontWeightFromVariation("'wght' 601"))
        assertNull(watermarkFontWeightFromVariation(""))
    }

    @Test
    fun filterTemplatePrefixIsPreservedWhenResolvingLookName() {
        assertEquals(
            "LEICA CLASSIC CHROME",
            watermarkFilterText("LEICA \${uppercase_name}", "Classic Chrome", "")
        )
        assertEquals("VELVIA", watermarkFilterText("\${uppercase_name}", "", "Velvia"))
        assertEquals("", watermarkFilterText("LEICA \${uppercase_name}", "", ""))
    }
    @Test
    fun constrainedAddressTextWrapsAndEllipsizesAtMaxLineCount() {
        val wrapped = watermarkWrapTextToMaxLines(
            "12 Main Street Central District Ho Chi Minh City",
            maxWidth = 15f,
            maxLines = 2
        ) { it.length.toFloat() }
        assertEquals(2, wrapped.lines().size)
        assertTrue(wrapped.endsWith("…"))
        assertTrue(wrapped.lines().first().length <= 15)
        assertTrue(wrapped.lines().last().length <= 15)
    }

    @Test
    fun shortAddressDoesNotGainUnneededLineBreaks() {
        assertEquals(
            "Dong Thap",
            watermarkWrapTextToMaxLines("Dong Thap", 20f, 3) { it.length.toFloat() }
        )
    }

    @Test
    fun emptyModelTokenResolvesToCameraName() {
        assertEquals("FUJIFILM X100VI", watermarkModelText("@model=", "FUJIFILM X100VI", true))
        assertEquals("", watermarkModelText("@model=", "FUJIFILM X100VI", false))
    }

    @Test
    fun modelVersionTokensResolveAndStaticLabelsRemainVisible() {
        assertEquals(
            "FUJIFILM X100VI",
            watermarkModelText("@model=@{versionName}", "FUJIFILM X100VI", true)
        )
        assertEquals("Ultra", watermarkModelText("@model=Ultra", "", false))
    }

    @Test
    fun customWatermarkTextOverridesLocalizedDefault() {
        assertEquals("MY COPYRIGHT", watermarkCustomText("  MY COPYRIGHT  ", "Always believe"))
    }

    @Test
    fun localizedDefaultRemainsWhenCustomCopyrightIsEmpty() {
        assertEquals(
            "Always believe that something wonderful is about to happen",
            watermarkCustomText("", "Always believe that something wonderful is about to happen")
        )
    }

    @Test
    fun customTokenWithoutUserTextAndWithoutDefaultRemainsEmpty() {
        assertEquals("", watermarkCustomText("", ""))
    }

    @Test
    fun numericCustomTokensDoNotBecomeInventedUserText() {
        assertEquals("", watermarkCustomTextForTemplate("@custom=0.4", "MY COPYRIGHT", ""))
    }

    @Test
    fun onlyExplicitDefaultTextTemplatesAcceptCustomReplacement() {
        assertEquals(
            "MY COPYRIGHT",
            watermarkCustomTextForTemplate(
                "@custom=0.8;@defaultText=@wm_film_16_custom_text_v2",
                "MY COPYRIGHT",
                "Always believe"
            )
        )
        assertEquals(
            "Always believe",
            watermarkCustomTextForTemplate(
                "@custom=0.8;@defaultText=@wm_film_16_custom_text_v2",
                "",
                "Always believe"
            )
        )
    }

    @Test
    fun latLngSwitchUsesTheSelectedLocationMode() {
        assertEquals(
            "Dong Thap",
            watermarkLocationText("location_latlng_switch", "10.4,105.6", "Dong Thap")
        )
        assertEquals(
            "10.4,105.6",
            watermarkLocationText("location_latlng", "10.4,105.6", "Dong Thap")
        )
        assertEquals(
            "Dong Thap",
            watermarkLocationText("location_address", "10.4,105.6", "Dong Thap")
        )
    }

}
