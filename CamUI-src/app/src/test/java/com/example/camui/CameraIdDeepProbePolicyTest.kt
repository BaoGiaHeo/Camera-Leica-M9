package com.example.camui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CameraIdDeepProbePolicyTest {
    @Test
    fun defaultsToCameraKitBoundedZeroThrough127Sweep() {
        assertEquals(0..127, CameraIdDeepProbePolicy.DEFAULT_RANGE)
    }

    @Test
    fun acceptsOnlyNumericUnknownIdsForDeepProbe() {
        assertTrue(
            CameraIdDeepProbePolicy.shouldProbe(
                candidateId = "7",
                publicIds = setOf("0", "1"),
                discoveredPhysicalIds = setOf("2"),
                alreadyProbedIds = emptySet()
            )
        )
        assertFalse(
            CameraIdDeepProbePolicy.shouldProbe(
                candidateId = "camera-wide",
                publicIds = emptySet(),
                discoveredPhysicalIds = emptySet(),
                alreadyProbedIds = emptySet()
            )
        )
    }

    @Test
    fun neverProbesIdsAlreadyKnownFromPublicOrPhysicalLists() {
        val publicIds = setOf("0", "1")
        val physicalIds = setOf("2", "3")
        assertFalse(
            CameraIdDeepProbePolicy.shouldProbe(
                "0", publicIds, physicalIds, emptySet()
            )
        )
        assertFalse(
            CameraIdDeepProbePolicy.shouldProbe(
                "3", publicIds, physicalIds, emptySet()
            )
        )
        assertFalse(
            CameraIdDeepProbePolicy.shouldProbe(
                "9", publicIds, physicalIds, setOf("9")
            )
        )
    }

    @Test
    fun sanitizesNegativeAndUnboundedProbeRanges() {
        assertEquals(0..511, CameraIdDeepProbePolicy.sanitizeRange(-20..511))
        assertEquals(10..4105, CameraIdDeepProbePolicy.sanitizeRange(10..9000))
        assertTrue(CameraIdDeepProbePolicy.sanitizeRange(IntRange.EMPTY).isEmpty())
    }

    @Test
    fun marksHiddenPhysicalIdsAsLogicalOnlyRatherThanStandalone() {
        val status = CameraIdDeepProbePolicy.accessDescription(
            id = "ultra-wide",
            source = "Physical ID ẩn lấy từ Logical Camera",
            parentId = "0",
            publicIds = setOf("0", "1")
        )
        assertTrue(status.contains("logical parent 0"))
        assertTrue(status.contains("không mở độc lập"))
    }

    @Test
    fun doesNotClaimNumericProbeFoundIdsAreSafeToOpen() {
        val status = CameraIdDeepProbePolicy.accessDescription(
            id = "4",
            source = "ID phát hiện bằng quét sâu OEM",
            parentId = null,
            publicIds = setOf("0", "1")
        )
        assertTrue(status.contains("chưa xác minh"))
        assertFalse(status.contains("được công bố; chưa thử mở"))
    }
}
