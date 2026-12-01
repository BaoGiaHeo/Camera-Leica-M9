package com.example.camui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CaptureStorageEstimateTest {
    private val gb = 1024L * 1024L * 1024L

    @Test
    fun remainingShotEstimateUsesAvailableSharedStorageAndReservesHeadroom() {
        val normal = CaptureStorageEstimate.estimateShots(2L * gb, "off", "off", "jpeg")
        val luna10 = CaptureStorageEstimate.estimateShots(2L * gb, "luna10", "off", "jpeg")
        val luna20 = CaptureStorageEstimate.estimateShots(2L * gb, "luna20", "off", "jpeg")
        val luna30 = CaptureStorageEstimate.estimateShots(2L * gb, "luna30", "off", "jpeg")
        assertTrue(normal > luna10)
        assertTrue(luna10 > luna20)
        assertTrue(luna20 > luna30)
    }

    @Test
    fun noEstimateIsDisplayedWhenOnlyTheReservedStorageRemains() {
        assertEquals(0, CaptureStorageEstimate.estimateShots(384L * 1024L * 1024L, "off", "off", "jpeg"))
        assertEquals(0, CaptureStorageEstimate.estimateShots(0L, "luna20", "off", "jpeg"))
    }

    @Test
    fun highResolutionLunaDreamThreeUsesTheConservativeLargeCaptureBudget() {
        val luna20 = CaptureStorageEstimate.estimateShots(2L * gb, "luna20", "off", "jpeg")
        val luna30 = CaptureStorageEstimate.estimateShots(2L * gb, "luna30", "off", "jpeg")
        assertTrue(luna30 < luna20)
    }
}
