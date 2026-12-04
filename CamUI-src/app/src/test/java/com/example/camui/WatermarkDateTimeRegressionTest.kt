package com.example.camui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertNotNull
import org.junit.Test

class WatermarkDateTimeRegressionTest {
    @Test
    fun slashDateFormatKeepsDateAndTimeControlsIndependent() {
        val source = "MM/dd/yyyy HH:mm"
        assertEquals("MM/dd/yyyy", watermarkVisibleTimeFormat(source, true, false))
        assertEquals("HH:mm", watermarkVisibleTimeFormat(source, false, true))
    }

    @Test
    fun weekdayAndMonthOnlyPatternsFollowDateVisibility() {
        assertEquals("EEE", watermarkVisibleTimeFormat("EEE", true, false))
        assertEquals("MM", watermarkVisibleTimeFormat("MM", true, false))
        assertEquals("", watermarkVisibleTimeFormat("EEE", false, true))
    }

    @Test
    fun timeOnlyWatermarkDoesNotInventMidnightWhenCaptureTimeIsMissing() {
        assertNull(parseWatermarkTimestamp("2026.12.04", "", requireTime = true))
    }

    @Test
    fun dateOnlyWatermarkCanUseCaptureDateWithoutClockValue() {
        assertNotNull(parseWatermarkTimestamp("2026.12.04", "", requireTime = false))
    }

    @Test
    fun incompleteOrLenientDatesAreRejected() {
        assertNull(parseWatermarkTimestamp("2026.13.04", "13:43"))
        assertNull(parseWatermarkTimestamp("2026.12.04 trailing", "13:43"))
    }
}
