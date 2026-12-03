package com.example.camui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CameraZoomHoldPolicyTest {
    @Test
    fun emitsFirstFrameThenCapsContinuousInputAtThirtyHertz() {
        assertTrue(shouldEmitCameraZoomHoldFrame(0L, 1L))
        assertFalse(shouldEmitCameraZoomHoldFrame(1_000_000_000L, 1_016_666_667L))
        assertTrue(shouldEmitCameraZoomHoldFrame(1_000_000_000L, 1_033_333_333L))
    }

    @Test
    fun recoversWhenMonotonicTimestampResetsOrMovesBackwards() {
        assertTrue(shouldEmitCameraZoomHoldFrame(50L, 40L))
        assertTrue(shouldEmitCameraZoomHoldFrame(-1L, 40L))
    }

    @Test
    fun elapsedTimePreservesZoomSpeedAndCapsLongFrameStalls() {
        assertEquals(1f / 30f, cameraZoomHoldElapsedSeconds(0L, 10L), 0.0001f)
        assertEquals(0.04f, cameraZoomHoldElapsedSeconds(100L, 40_000_100L), 0.0001f)
        assertEquals(0.08f, cameraZoomHoldElapsedSeconds(100L, 500_000_100L), 0.0001f)
    }
}
