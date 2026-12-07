package com.example.camui

import java.io.File
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FujiTypographyAssetTest {
    @Test
    fun bundledFujiFontResourcesExistAndHaveValidSfntSignatures() {
        assertFontSignature(
            "src/main/res/font/fuji_xhf4.otf",
            byteArrayOf(0x4F, 0x54, 0x54, 0x4F),
            "XHF4 interface/ISO OTF"
        )
        assertFontSignature(
            "src/main/res/font/fuji_xhlcd.ttf",
            byteArrayOf(0x00, 0x01, 0x00, 0x00),
            "XHLCD LCD TTF"
        )
        assertFontSignature(
            "src/main/res/font/fuji_xhflt.otf",
            byteArrayOf(0x4F, 0x54, 0x54, 0x4F),
            "XHFLT filter OTF"
        )
        assertFontSignature(
            "src/main/res/font/fuji_xhosd.ttf",
            byteArrayOf(0x00, 0x01, 0x00, 0x00),
            "XHOSD HUD/OSD TTF"
        )

        val fallbackFont = File("src/main/res/font/share_tech_mono.ttf")
        assertTrue("Missing Share Tech Mono fallback font", fallbackFont.isFile)
        assertTrue("Share Tech Mono fallback font is unexpectedly small", fallbackFont.length() > 10_000L)
        val license = File("src/main/assets/fonts/ShareTechMono-OFL.txt")
        assertTrue("Missing Share Tech Mono OFL notice", license.isFile)
        assertTrue("Share Tech Mono OFL notice is incomplete", license.readText().contains("SIL OPEN FONT LICENSE Version 1.1"))
        assertTrue(FujiTypography.GLYPH_TEST_CHARACTERS.contains("ĂÂĐÊÔƠƯ"))
        assertTrue(FujiTypography.GLYPH_TEST_CHARACTERS.contains("ăâđêôơư"))
        val theme = File("src/main/res/values/themes.xml").readText()
        val tuning = File("src/main/java/com/example/camui/Tuning.kt").readText()
        assertTrue("Legacy Arial fallback support must remain available", tuning.contains("fonts/arial.ttf"))
        assertTrue("Legacy bold Arial fallback support must remain available", tuning.contains("fonts/arial_bold.ttf"))
        assertTrue("Android XML theme must use sans-serif fallback", theme.contains(">sans</item>"))
        assertFalse("Android XML theme must not force the VCR pixel font", theme.contains("@font/vcr_osd_mono_kk7"))
    }

    private fun assertFontSignature(path: String, signature: ByteArray, label: String) {
        val font = File(path)
        assertTrue("Missing $label resource: ${font.path}", font.isFile)
        assertTrue("$label resource is unexpectedly small", font.length() > 8_000L)
        val actual = ByteArray(4)
        font.inputStream().use { input ->
            var offset = 0
            while (offset < actual.size) {
                val count = input.read(actual, offset, actual.size - offset)
                check(count > 0) { "Truncated $label resource" }
                offset += count
            }
        }
        assertArrayEquals("$label has an invalid SFNT signature", signature, actual)
    }
}
