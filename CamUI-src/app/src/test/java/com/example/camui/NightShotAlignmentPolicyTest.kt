package com.example.camui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NightShotAlignmentPolicyTest {
    @Test
    fun keepsValidEdgeCoordinatesWithoutClamping() {
        assertEquals(AlignedFrameSample(0, 0), alignedFrameSample(0f, 0f, 4000, 3000))
        assertEquals(AlignedFrameSample(3999, 2999), alignedFrameSample(3999f, 2999f, 4000, 3000))
    }

    @Test
    fun rejectsOutOfBoundsWarpSamplesInsteadOfRepeatingEdgePixels() {
        assertNull(alignedFrameSample(-0.6f, 10f, 4000, 3000))
        assertNull(alignedFrameSample(-0.1f, 10f, 4000, 3000))
        assertNull(alignedFrameSample(3999.1f, 10f, 4000, 3000))
        assertNull(alignedFrameSample(4000f, 10f, 4000, 3000))
        assertNull(alignedFrameSample(10f, -0.1f, 4000, 3000))
        assertNull(alignedFrameSample(10f, 3000f, 4000, 3000))
        assertNull(alignedFrameSample(Float.NaN, 10f, 4000, 3000))
    }
}
