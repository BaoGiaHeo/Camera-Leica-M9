package com.example.camui

import org.junit.Assert.assertEquals
import org.junit.Test

class WatermarkShutterFormatterTest {
    @Test fun formatsFractionalExposureAsReciprocalSeconds() {
        assertEquals("1/195S", WatermarkShutterFormatter.format(null, "1/195s"))
        assertEquals("1/250S", WatermarkShutterFormatter.format("1/250", null))
        assertEquals("1/195S", WatermarkShutterFormatter.format("0.005128205", null))
    }

    @Test fun rejectsUnscaledExifValuesAndUsesCameraShutterFallback() {
        assertEquals("1/195S", WatermarkShutterFormatter.format("19500", "1/195s"))
        assertEquals("1/195S", WatermarkShutterFormatter.format("1/19500", "1/195s"))
    }

    @Test fun keepsExifWhenItAgreesWithTheCaptureValue() {
        assertEquals("1/250S", WatermarkShutterFormatter.format("1/250", "1/250s"))
        assertEquals("2S", WatermarkShutterFormatter.format("2/1", "2.0s"))
    }

    @Test fun preservesAutomaticExposureLabelWhenNoNumericValueExists() {
        assertEquals("AUTO", WatermarkShutterFormatter.format(null, "AUTO"))
        assertEquals("", WatermarkShutterFormatter.format(null, null))
    }
}
