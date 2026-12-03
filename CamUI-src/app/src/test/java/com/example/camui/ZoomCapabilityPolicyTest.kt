package com.example.camui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ZoomCapabilityPolicyTest {
    @Test
    fun tenTimesOpticalPeriscopeKeepsTeleAndAllowsBoundedTwoTimesExtension() {
        val assessment = assessOpticalZoom(listOf(26f, 260f), mainEquivalent35Mm = 26f)
        val plan = resolveZoomExecutionPlan(100f, 0.6f, 60f, assessment)
        assertEquals(20f, plan.cameraControlZoomRatio, 0.0001f)
        assertEquals(1f, plan.digitalCropRatio, 0.0001f)
        assertEquals(20f, plan.effectiveZoomRatio, 0.0001f)
        assertEquals(20f, plan.totalSelectableMaximum, 0.0001f)
        assertEquals(60f, plan.cameraControlMaximum, 0.0001f)
    }

    @Test
    fun threeTimesTelephotoAllowsTwoTimesExtensionWhenHalReportsMore() {
        val assessment = assessOpticalZoom(listOf(26f, 78f), mainEquivalent35Mm = 26f)
        val plan = resolveZoomExecutionPlan(40f, 1f, 12f, assessment)
        assertEquals(6f, plan.cameraControlZoomRatio, 0.0001f)
        assertEquals(1f, plan.digitalCropRatio, 0.0001f)
        assertEquals(6f, plan.effectiveZoomRatio, 0.0001f)
        assertEquals(6f, plan.totalSelectableMaximum, 0.0001f)
    }

    @Test
    fun nonTeleCameraRetainsTwoTimesFallbackWhenHalReportsOnlyOneTimes() {
        val assessment = assessOpticalZoom(listOf(26f), mainEquivalent35Mm = 26f)
        val apiCapped = resolveZoomExecutionPlan(2f, 1f, 1f, assessment)
        assertEquals(1f, apiCapped.cameraControlZoomRatio, 0.0001f)
        assertEquals(2f, apiCapped.effectiveZoomRatio, 0.0001f)
        assertEquals(2f, apiCapped.totalSelectableMaximum, 0.0001f)
        assertEquals(2f, apiCapped.digitalCropRatio, 0.0001f)

        val capped = resolveZoomExecutionPlan(2.5f, 1f, 10f, assessment)
        assertEquals(2f, capped.effectiveZoomRatio, 0.0001f)
        assertEquals(2f, capped.cameraControlZoomRatio, 0.0001f)
        assertEquals(1f, capped.digitalCropRatio, 0.0001f)
    }

    @Test
    fun oneCameraIdWithMultipleFocalLengthsUsesTheFullEquivalentRange() {
        val range = calculateEquivalentFocalRange35Mm(
            focalLengthsMm = listOf(4.5f, 13.5f),
            sensorWidthMm = 6.4f,
            sensorHeightMm = 4.8f
        )
        val expectedShortest = 4.5f * 43.27f / 8f
        val expectedLongest = 13.5f * 43.27f / 8f
        val shortest = checkNotNull(range.shortest)
        val longest = checkNotNull(range.longest)
        assertEquals(expectedShortest, shortest, 0.001f)
        assertEquals(expectedLongest, longest, 0.001f)
        val assessment = assessOpticalZoom(
            listOf(shortest, longest),
            mainEquivalent35Mm = shortest
        )
        assertTrue(assessment.hasOpticalTelephoto)
        assertEquals(3f, assessment.opticalRatio!!, 0.001f)
    }

    @Test
    fun invalidSensorGeometryDoesNotInventEquivalentFocalLengths() {
        val range = calculateEquivalentFocalRange35Mm(
            focalLengthsMm = listOf(4.5f, 13.5f),
            sensorWidthMm = 0f,
            sensorHeightMm = 4.8f
        )
        assertEquals(null, range.shortest)
        assertEquals(null, range.longest)
    }

    @Test
    fun cameraWithoutTelephotoRemainsCappedAtTwoTimesEvenWhenHalReportsMore() {
        val assessment = assessOpticalZoom(listOf(13f, 26f), mainEquivalent35Mm = 26f)
        assertFalse(assessment.hasOpticalTelephoto)
        assertEquals(2f, selectableCameraZoomMax(12f, assessment), 0.0001f)
    }

    @Test
    fun threeTimesTelephotoIsCappedAtItsOpticalRatio() {
        val assessment = assessOpticalZoom(listOf(26f, 78f), mainEquivalent35Mm = 26f)
        assertTrue(assessment.hasOpticalTelephoto)
        assertEquals(3f, assessment.opticalRatio!!, 0.0001f)
        assertEquals(6f, selectableCameraZoomMax(12f, assessment), 0.0001f)
    }

    @Test
    fun tenTimesPeriscopeAllowsBoundedCropAfterItsOpticalBoundary() {
        val assessment = assessOpticalZoom(listOf(26f, 260f), mainEquivalent35Mm = 26f)
        assertTrue(assessment.hasOpticalTelephoto)
        assertEquals(10f, assessment.opticalRatio!!, 0.0001f)
        assertEquals(20f, selectableCameraZoomMax(80f, assessment), 0.0001f)
        assertEquals(20f, selectableCameraZoomMax(24f, assessment), 0.0001f)
        assertEquals(5f, selectableCameraZoomMax(5f, assessment), 0.0001f)
    }

    @Test
    fun shorterTelephotoStillSetsItsOwnOpticalMaximum() {
        val assessment = assessOpticalZoom(listOf(24f, 36f), mainEquivalent35Mm = 24f)
        assertTrue(assessment.hasOpticalTelephoto)
        assertEquals(1.5f, assessment.opticalRatio!!, 0.0001f)
        assertEquals(3f, selectableCameraZoomMax(10f, assessment), 0.0001f)
        val plan = resolveZoomExecutionPlan(3f, 1f, 10f, assessment)
        assertEquals(3f, plan.effectiveZoomRatio, 0.0001f)
        assertEquals(1f, plan.digitalCropRatio, 0.0001f)
    }

    @Test
    fun rejectsInvalidLensValuesAndInvalidCameraMaximum() {
        val assessment = assessOpticalZoom(listOf(Float.NaN, -1f, 26f))
        assertFalse(assessment.hasOpticalTelephoto)
        assertNotNull(assessment.mainEquivalent35Mm)
        assertEquals(2f, selectableCameraZoomMax(Float.NaN, assessment), 0.0001f)
    }

    @Test
    fun opticalZoomBoundaryComesFromTheLongestPhysicalLensNotTheHalLimit() {
        val tele = assessOpticalZoom(listOf(13f, 26f, 78f), mainEquivalent35Mm = 26f)
        assertEquals(3f, opticalZoomBoundaryRatio(tele), 0.0001f)
        assertEquals(3f, opticalZoomBoundaryRatio(tele, minimumZoomRatio = 0.6f), 0.0001f)

        val noTele = assessOpticalZoom(listOf(13f, 26f), mainEquivalent35Mm = 26f)
        assertEquals(1f, opticalZoomBoundaryRatio(noTele), 0.0001f)
    }

    @Test
    fun opticalBoundaryNeverFallsBelowCameraMinimum() {
        val assessment = assessOpticalZoom(listOf(26f), mainEquivalent35Mm = 26f)
        assertEquals(0.6f, opticalZoomBoundaryRatio(assessment, 0.6f), 0.0001f)
        assertEquals(1f, opticalZoomBoundaryRatio(assessment), 0.0001f)
    }

    @Test
    fun zoomBarUsesLogarithmicPosition() {
        assertEquals(0f, logarithmicZoomPosition(0.6f, 0.6f, 10f), 0.0001f)
        assertEquals(1f, logarithmicZoomPosition(10f, 0.6f, 10f), 0.0001f)
        val midpoint = logarithmicZoomPosition( sqrtProduct(0.6f, 10f), 0.6f, 10f)
        assertEquals(0.5f, midpoint, 0.0001f)
    }

    @Test
    fun independentTeleDisclosureKeepsZoomSliderUsableWhenCameraXRangeIsOneTimes() {
        val assessment = assessOpticalZoom(listOf(24f, 72f), mainEquivalent35Mm = 24f)
        val plan = resolveZoomExecutionPlan(
            requestedZoomRatio = 3f,
            minimumCameraRatio = 1f,
            cameraReportedMaximum = 1f,
            assessment = assessment
        )
        assertEquals(3f, plan.effectiveZoomRatio, 0.0001f)
        assertEquals(1f, plan.cameraControlZoomRatio, 0.0001f)
        assertEquals(3f, plan.digitalCropRatio, 0.0001f)
        assertEquals(3f, plan.totalSelectableMaximum, 0.0001f)
    }

    @Test
    fun camera2LogicalZoomRangeIsNotDiscardedWhenCameraXReportsOneTimes() {
        assertEquals(10f, resolveCameraReportedZoomMaximum(1f, 10f), 0.0001f)
        assertEquals(3f, resolveCameraReportedZoomMaximum(2f, 3f), 0.0001f)
        assertEquals(4f, resolveCameraReportedZoomMaximum(4f, null), 0.0001f)
        assertEquals(1f, resolveCameraReportedZoomMaximum(Float.NaN, Float.NaN), 0.0001f)
    }

    @Test
    fun camera2ZoomOverrideRequiresAValidAdvertisedHalRange() {
        assertTrue(canUseCamera2ZoomRatio(3f, 1f, 10f))
        assertTrue(canUseCamera2ZoomRatio(0.6f, 0.6f, 10f))
        assertFalse(canUseCamera2ZoomRatio(11f, 1f, 10f))
        assertFalse(canUseCamera2ZoomRatio(3f, null, 10f))
        assertFalse(canUseCamera2ZoomRatio(Float.NaN, 1f, 10f))
    }

    @Test
    fun routeUsesStandaloneTeleCameraWhenRequestedZoomCrossesItsOpticalFocalLength() {
        val lenses = listOf(
            ZoomCameraLensOption("0", 26f, 1f, 1f),
            ZoomCameraLensOption("2", 78f, 1f, 1.5f),
            ZoomCameraLensOption("3", 120f, 1f, 1f)
        )
        assertEquals(
            null,
            resolveIndependentZoomCameraRoute(2.5f, "0", 26f, lenses)
        )
        val tele = checkNotNull(resolveIndependentZoomCameraRoute(3f, "0", 26f, lenses))
        assertEquals("2", tele.cameraId)
        assertEquals(1f, tele.cameraControlZoomRatio, 0.0001f)
        assertEquals(1f, tele.digitalCropRatio, 0.0001f)
        assertEquals(3f, tele.effectiveTotalZoomRatio, 0.0001f)
    }

    @Test
    fun routeChoosesLongerAvailableTeleAndAddsOnlyResidualCrop() {
        val lenses = listOf(
            ZoomCameraLensOption("0", 26f, 1f, 1f),
            ZoomCameraLensOption("2", 78f, 1f, 1.5f),
            ZoomCameraLensOption("3", 120f, 1f, 1f)
        )
        val route = checkNotNull(resolveIndependentZoomCameraRoute(5f, "0", 26f, lenses))
        assertEquals("3", route.cameraId)
        assertEquals(1f, route.cameraControlZoomRatio, 0.0001f)
        assertEquals(5f / (120f / 26f), route.digitalCropRatio, 0.001f)
        assertEquals(5f, route.effectiveTotalZoomRatio, 0.001f)
    }

    @Test
    fun unavailableStandaloneTeleDoesNotInventCameraRoute() {
        val lenses = listOf(ZoomCameraLensOption("0", 26f, 1f, 8f))
        assertEquals(null, resolveIndependentZoomCameraRoute(4f, "0", 26f, lenses))
        assertEquals(null, resolveIndependentZoomCameraRoute(4f, "0", null, lenses))
    }

    @Test
    fun standaloneTeleZoomResultIsConvertedToPrimaryCameraTotalRatio() {
        assertEquals(
            3f,
            cameraLensBaseZoomRatio(
                activeEquivalent35Mm = 78f,
                mainEquivalent35Mm = 26f,
                activeCameraIsLogical = false,
                activeCameraFacing = "BACK",
                activeCameraParentId = null
            ),
            0.0001f
        )
    }

    @Test
    fun logicalAndNestedPhysicalCameraResultsAreAlreadyInParentZoomSpace() {
        assertEquals(
            1f,
            cameraLensBaseZoomRatio(
                activeEquivalent35Mm = 78f,
                mainEquivalent35Mm = 26f,
                activeCameraIsLogical = true,
                activeCameraFacing = "BACK",
                activeCameraParentId = null
            ),
            0.0001f
        )
        assertEquals(
            1f,
            cameraLensBaseZoomRatio(
                activeEquivalent35Mm = 78f,
                mainEquivalent35Mm = 26f,
                activeCameraIsLogical = false,
                activeCameraFacing = "BACK",
                activeCameraParentId = "0"
            ),
            0.0001f
        )
        assertEquals(
            1f,
            cameraLensBaseZoomRatio(
                activeEquivalent35Mm = 78f,
                mainEquivalent35Mm = 26f,
                activeCameraIsLogical = false,
                activeCameraFacing = "FRONT",
                activeCameraParentId = null
            ),
            0.0001f
        )
    }

    @Test
    fun depthOnlyCameraIsNeverSelectedAsZoomTele() {
        val lenses = listOf(
            ZoomCameraLensOption("0", 26f, 1f, 1f),
            ZoomCameraLensOption("depth", 90f, 1f, 1f, stillCaptureCapable = false)
        )
        assertEquals(null, resolveIndependentZoomCameraRoute(4f, "0", 26f, lenses))
    }

    private fun sqrtProduct(a: Float, b: Float) = kotlin.math.sqrt(a * b)
    @Test
    fun nonTeleCameraMovesFromOneToTwoTimesInAboutOnePointTwoSeconds() {
        val zoom = advanceLogarithmicZoomRatio(1f, 1, 0.6f, 2f, 0.05f, 1.2f)
        var current = 1f
        repeat(24) {
            current = advanceLogarithmicZoomRatio(current, 1, 0.6f, 2f, 0.05f, 1.2f)
        }
        assertTrue(zoom > 1f)
        assertEquals(2f, current, 0.0001f)
    }

    @Test
    fun telephotoZoomOutFromTenTimesCompletesTheFullOpticalRange() {
        var current = 10f
        repeat(130) {
            val next = advanceLogarithmicZoomRatio(
                currentZoom = current,
                direction = -1,
                minimumRatio = 0.6f,
                maximumRatio = 10f,
                deltaSeconds = 0.05f,
                traversalSeconds = 6.5f
            )
            assertTrue(next <= current)
            current = next
        }
        assertEquals(0.6f, current, 0.0002f)
    }

    @Test
    fun zoomHoldIsMonotonicAndStopsAtItsRequestedLimits() {
        var zoomIn = 1f
        repeat(200) {
            val next = advanceLogarithmicZoomRatio(zoomIn, 1, 0.6f, 10f, 0.05f, 6.5f)
            assertTrue(next >= zoomIn)
            zoomIn = next
        }
        assertEquals(10f, zoomIn, 0.0001f)

        var zoomOut = 1f
        repeat(200) {
            val next = advanceLogarithmicZoomRatio(zoomOut, -1, 0.6f, 10f, 0.05f, 6.5f)
            assertTrue(next <= zoomOut)
            zoomOut = next
        }
        assertEquals(0.6f, zoomOut, 0.0001f)
    }

}
