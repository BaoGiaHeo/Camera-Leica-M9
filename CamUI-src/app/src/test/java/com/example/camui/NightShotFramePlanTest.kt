package com.example.camui

import org.junit.Assert.assertEquals
import org.junit.Test

class NightShotFramePlanTest {
    @Test fun everySupportedDurationUsesEightFrames() {
        assertEquals(8, NightShotFramePlan.targetFrames(3))
        assertEquals(8, NightShotFramePlan.targetFrames(5))
        assertEquals(8, NightShotFramePlan.targetFrames(10))
    }

    @Test fun durationDoesNotExpandTheFrameCountBeyondEight() {
        assertEquals(8, NightShotFramePlan.targetFrames(0))
        assertEquals(8, NightShotFramePlan.targetFrames(30))
    }
}
