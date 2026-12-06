package com.example.camui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CaptureStorageEstimateTest {
    private val gb = 1024L * 1024L * 1024L

    @Test
    fun remainingShotEstimateUsesAvailableSharedStorageAndReservesHeadroom() {
        val normal = CaptureStorageEstimate.estimateShots(2L * gb, "off", "off", "jpeg")
        val nova = CaptureStorageEstimate.estimateShots(2L * gb, "nova1", "off", "jpeg")
        val legacyNovaAliases = listOf("luna10", "luna20", "luna30")
            .map { CaptureStorageEstimate.estimateShots(2L * gb, it, "off", "jpeg") }

        assertTrue(normal > nova)
        assertEquals(listOf(nova, nova, nova), legacyNovaAliases)
    }

    @Test
    fun noEstimateIsDisplayedWhenOnlyTheReservedStorageRemains() {
        assertEquals(0, CaptureStorageEstimate.estimateShots(384L * 1024L * 1024L, "off", "off", "jpeg"))
        assertEquals(0, CaptureStorageEstimate.estimateShots(0L, "luna20", "off", "jpeg"))
    }

    @Test
    fun novaOneUsesTheConservativeLargeCaptureBudget() {
        val normal = CaptureStorageEstimate.estimateShots(2L * gb, "off", "off", "jpeg")
        val nova = CaptureStorageEstimate.estimateShots(2L * gb, "nova1", "off", "jpeg")
        assertTrue(nova < normal)
        assertEquals(nova, CaptureStorageEstimate.estimateShots(2L * gb, "luna30", "off", "jpeg"))
    }
}
