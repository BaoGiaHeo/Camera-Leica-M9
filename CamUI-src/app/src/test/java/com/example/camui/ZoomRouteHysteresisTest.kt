package com.example.camui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class ZoomRouteHysteresisTest {
    private val tele = ZoomCameraLensOption("2", 48f, 1f, 8f)

    private fun route(requested: Float, active: String?) = resolveIndependentZoomCameraRoute(
        requestedTotalZoomRatio = requested,
        defaultCameraId = "0",
        mainEquivalent35Mm = 24f,
        availableLenses = listOf(tele),
        activeCameraId = active
    )

    @Test
    fun switchesToTeleAtItsNativeMagnification() {
        val result = route(2f, active = "0")
        assertNotNull(result)
        assertEquals("2", result!!.cameraId)
        assertEquals(1f, result.cameraControlZoomRatio, 0.0001f)
        assertEquals(2f, result.effectiveTotalZoomRatio, 0.0001f)
    }

    @Test
    fun mainCameraDoesNotJumpToTeleBeforeTheBoundary() {
        assertNull(route(1.95f, active = "0"))
        assertNull(route(1.95f, active = null))
    }

    @Test
    fun teleCameraIsKeptJustBelowTheBoundary() {
        val result = route(1.95f, active = "2")
        assertNotNull(result)
        assertEquals("2", result!!.cameraId)
        // A standalone 2x lens cannot become optically wider than 2x at a 1x minimum.
        assertEquals(2f, result.effectiveTotalZoomRatio, 0.0001f)
    }

    @Test
    fun teleCameraIsReleasedOnceClearlyBelowBoundary() {
        assertNull(route(1.7f, active = "2"))
    }

    @Test
    fun defaultBehaviourWithoutActiveCameraIsUnchanged() {
        assertNull(route(1.99f, active = null))
        assertNotNull(route(2f, active = null))
    }
}
