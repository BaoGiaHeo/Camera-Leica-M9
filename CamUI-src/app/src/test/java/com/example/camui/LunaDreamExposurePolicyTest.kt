package com.example.camui

import org.junit.Assert.assertEquals
import org.junit.Test

class LunaDreamExposurePolicyTest {
    private fun frame(time: String, iso: String = "100", f: String = "2.0") = mapOf(
        "ExposureTime" to time,
        "ISOSpeedRatings" to iso,
        "FNumber" to f
    )

    @Test fun sameExposureIsAccepted() {
        assertEquals(
            LunaDreamExposureCheck.CONSISTENT,
            checkLunaDreamSameExposure(listOf(frame("1/100"), frame("1/100"), frame("1/100")))
        )
    }

    @Test fun smallSensorMetadataRoundingIsAccepted() {
        assertEquals(
            LunaDreamExposureCheck.CONSISTENT,
            checkLunaDreamSameExposure(listOf(frame("1/100", "100"), frame("1/99", "100")))
        )
    }

    @Test fun bracketedExposureIsRejectedWithoutNormalizingIt() {
        assertEquals(
            LunaDreamExposureCheck.EXPOSURE_MISMATCH,
            checkLunaDreamSameExposure(listOf(frame("1/100"), frame("1/50"), frame("1/200")))
        )
    }

    @Test fun missingExposureMetadataIsRejected() {
        assertEquals(
            LunaDreamExposureCheck.MISSING_METADATA,
            checkLunaDreamSameExposure(listOf(emptyMap(), emptyMap()))
        )
        assertEquals(
            LunaDreamExposureCheck.INCOMPLETE_METADATA,
            checkLunaDreamSameExposure(listOf(frame("1/100"), emptyMap()))
        )
    }

    @Test fun apertureIsIncludedInTheExposureComparison() {
        assertEquals(
            LunaDreamExposureCheck.EXPOSURE_MISMATCH,
            checkLunaDreamSameExposure(listOf(frame("1/100", "100", "1.8"), frame("1/100", "100", "2.8")))
        )
    }
}
