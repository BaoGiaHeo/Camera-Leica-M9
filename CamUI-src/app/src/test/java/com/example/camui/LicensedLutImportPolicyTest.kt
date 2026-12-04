package com.example.camui

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LicensedLutImportPolicyTest {
    @Test
    fun rejectsHdrToSdrConversionLut() {
        assertTrue(LicensedLutImportPolicy.isHdrLutSourcePath(
            "1_LUT/res/raw/lut_normal_hdr2sdr.png"
        ))
    }

    @Test
    fun rejectsHdrNamedDirectoryAndFilenameCaseInsensitively() {
        assertTrue(LicensedLutImportPolicy.isHdrLutSourcePath("1_LUT/HDR/lut_standard.png"))
        assertTrue(LicensedLutImportPolicy.isHdrLutSourcePath("1_LUT/res/raw/LUT_HDR_CINEMA.png"))
    }

    @Test
    fun rejectsHdrInStandaloneNamesAndNestedZipPaths() {
        assertTrue(LicensedLutImportPolicy.isHdrLutSourcePath("my_hdr_look.cube"))
        assertTrue(LicensedLutImportPolicy.isHdrLutSourcePath("folder/HDR/emulated_look.png"))
        assertTrue(LicensedLutImportPolicy.isHdrLutSourcePath("camera-Hdr2Sdr.bin"))
    }

    @Test
    fun retainsStandardFujifilmAndSdrLuts() {
        assertFalse(LicensedLutImportPolicy.isHdrLutSourcePath("1_LUT/res/raw/lut_cc.png"))
        assertFalse(LicensedLutImportPolicy.isHdrLutSourcePath("1_LUT/res/raw/lut_nc.png"))
        assertFalse(LicensedLutImportPolicy.isHdrLutSourcePath("1_LUT/res/raw/lut_fuji_chrome.png"))
        assertFalse(LicensedLutImportPolicy.isHdrLutSourcePath("1_LUT/assets/cameralook/tone-0.lut"))
    }
}
