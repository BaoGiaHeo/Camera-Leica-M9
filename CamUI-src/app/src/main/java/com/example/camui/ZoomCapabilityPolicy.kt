package com.example.camui

import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.hypot
import kotlin.math.floor

/** A standalone public CameraX camera and its physical 35mm equivalent. */
internal data class ZoomCameraLensOption(
    val cameraId: String,
    val equivalent35Mm: Float,
    val minimumZoomRatio: Float,
    val maximumZoomRatio: Float,
    val stillCaptureCapable: Boolean = true
)

/** Route for using an independently exposed tele camera instead of cropping the main lens. */
internal data class ZoomCameraLensRoute(
    val cameraId: String,
    val cameraControlZoomRatio: Float,
    val digitalCropRatio: Float,
    val effectiveTotalZoomRatio: Float
)

/**
 * A standalone public tele camera has an optical base magnification relative to the
 * primary rear camera. Logical multi-camera CaptureResults already report total
 * CONTROL_ZOOM_RATIO, so they must not receive this extra multiplier.
 */
internal fun cameraLensBaseZoomRatio(
    activeEquivalent35Mm: Float?,
    mainEquivalent35Mm: Float?,
    activeCameraIsLogical: Boolean,
    activeCameraFacing: String?,
    activeCameraParentId: String?
): Float {
    if (activeCameraIsLogical || activeCameraParentId != null ||
        !activeCameraFacing.equals("BACK", ignoreCase = true)
    ) return 1f
    val active = activeEquivalent35Mm?.takeIf { it.isFinite() && it > 0f } ?: return 1f
    val main = mainEquivalent35Mm?.takeIf { it.isFinite() && it > 0f } ?: return 1f
    return (active / main).takeIf { it.isFinite() && it > 0f } ?: 1f
}

/**
 * Select the longest independently openable rear lens that does not overshoot the
 * requested field of view. Physical IDs nested under a logical camera are not passed
 * here; those are controlled by CONTROL_ZOOM_RATIO on their parent logical camera.
 */
internal fun resolveIndependentZoomCameraRoute(
    requestedTotalZoomRatio: Float,
    defaultCameraId: String?,
    mainEquivalent35Mm: Float?,
    availableLenses: List<ZoomCameraLensOption>,
    activeCameraId: String? = null,
    releaseHysteresis: Float = 0.9f
): ZoomCameraLensRoute? {
    val requested = requestedTotalZoomRatio.takeIf { it.isFinite() && it > 1f } ?: return null
    val main = mainEquivalent35Mm?.takeIf { it.isFinite() && it > 0f } ?: return null
    val defaultId = defaultCameraId ?: return null
    val targetEquivalent = main * requested
    val safeReleaseHysteresis = releaseHysteresis
        .takeIf { it.isFinite() }?.coerceIn(0.5f, 1f) ?: 0.9f
    val tele = availableLenses.asSequence()
        .filter { it.stillCaptureCapable && it.cameraId.isNotBlank() && it.cameraId != defaultId }
        .filter { it.equivalent35Mm.isFinite() && it.equivalent35Mm >= main * 1.15f }
        .filter { it.minimumZoomRatio.isFinite() && it.minimumZoomRatio > 0f }
        .filter { it.maximumZoomRatio.isFinite() && it.maximumZoomRatio >= it.minimumZoomRatio }
        .filter {
            val allowance = if (activeCameraId != null && it.cameraId == activeCameraId) {
                1f / safeReleaseHysteresis
            } else {
                1.001f
            }
            it.equivalent35Mm <= targetEquivalent * allowance
        }
        .maxByOrNull { it.equivalent35Mm }
        ?: return null
    val requestedLensRatio = targetEquivalent / tele.equivalent35Mm
    val cameraRatio = requestedLensRatio.coerceIn(tele.minimumZoomRatio, tele.maximumZoomRatio)
    val achievedTotal = (tele.equivalent35Mm / main) * cameraRatio
    val crop = (requested / achievedTotal.coerceAtLeast(0.01f)).coerceAtLeast(1f)
    return ZoomCameraLensRoute(
        cameraId = tele.cameraId,
        cameraControlZoomRatio = cameraRatio,
        digitalCropRatio = crop,
        effectiveTotalZoomRatio = achievedTotal * crop
    )
}

internal data class EquivalentFocalRange35Mm(
    val shortest: Float?,
    val longest: Float?
)

/** Converts every valid advertised focal length into a 35mm-equivalent range. */
internal fun calculateEquivalentFocalRange35Mm(
    focalLengthsMm: List<Float>,
    sensorWidthMm: Float?,
    sensorHeightMm: Float?
): EquivalentFocalRange35Mm {
    val width = sensorWidthMm?.takeIf { it.isFinite() && it > 0f }
    val height = sensorHeightMm?.takeIf { it.isFinite() && it > 0f }
    if (width == null || height == null) return EquivalentFocalRange35Mm(null, null)
    val diagonal = hypot(width, height)
    if (!diagonal.isFinite() || diagonal <= 0f) return EquivalentFocalRange35Mm(null, null)
    val equivalent = focalLengthsMm
        .filter { it.isFinite() && it > 0f }
        .map { it * 43.27f / diagonal }
        .filter { it.isFinite() && it > 0f }
    return EquivalentFocalRange35Mm(
        shortest = equivalent.minOrNull(),
        longest = equivalent.maxOrNull()
    )
}

data class OpticalZoomAssessment(
    val mainEquivalent35Mm: Float?,
    val longestEquivalent35Mm: Float?,
    val opticalRatio: Float?,
    val hasOpticalTelephoto: Boolean
)

internal data class ZoomExecutionPlan(
    val effectiveZoomRatio: Float,
    val cameraControlZoomRatio: Float,
    val digitalCropRatio: Float,
    val cameraControlMaximum: Float,
    val totalSelectableMaximum: Float
)

/** Combine CameraX and Camera2 limits without discarding a valid logical-camera HAL range. */
internal fun resolveCameraReportedZoomMaximum(
    cameraXMaximum: Float,
    camera2Maximum: Float?
): Float {
    val cameraX = cameraXMaximum.takeIf { it.isFinite() && it >= 1f } ?: 1f
    val camera2 = camera2Maximum?.takeIf { it.isFinite() && it >= 1f }
    return if (camera2 != null) maxOf(cameraX, camera2) else cameraX
}

/** True when the request can be sent through the public Camera2 zoom-ratio key. */
internal fun canUseCamera2ZoomRatio(
    requestedRatio: Float,
    camera2Minimum: Float?,
    camera2Maximum: Float?
): Boolean {
    val minimum = camera2Minimum?.takeIf { it.isFinite() && it > 0f } ?: return false
    val maximum = camera2Maximum?.takeIf { it.isFinite() && it >= minimum } ?: return false
    return requestedRatio.isFinite() && requestedRatio >= minimum && requestedRatio <= maximum
}

internal fun maxTotalSelectableZoom(
    cameraReportedMaximum: Float,
    assessment: OpticalZoomAssessment
): Float = selectableCameraZoomMax(cameraReportedMaximum, assessment)

/**
 * Prefer the CameraX/Camera2 zoom control (which lets a logical multi-camera switch
 * to its physical tele lens). When the active camera's advertised control range is
 * narrower than the discovered optical range, retain a bounded GPU/encoded crop
 * fallback instead of clamping the user's zoom slider to 1x.
 *
 * Non-tele cameras keep a 2x total cap. Tele devices may go up to 2x beyond their
 * longest disclosed optical ratio, while the still-image path applies the same
 * crop to the saved JPEG. No pixels are invented; the effective source detail is
 * reduced by the crop factor.
 */
internal fun resolveZoomExecutionPlan(
    requestedZoomRatio: Float,
    minimumCameraRatio: Float,
    cameraReportedMaximum: Float,
    assessment: OpticalZoomAssessment
): ZoomExecutionPlan {
    val minimum = minimumCameraRatio.takeIf { it.isFinite() && it > 0f } ?: 1f
    val cameraMaximum = cameraReportedMaximum
        .takeIf { it.isFinite() && it >= minimum }
        ?: minimum
    val totalMaximum = maxTotalSelectableZoom(cameraReportedMaximum, assessment)
        .coerceAtLeast(minimum)
    val requested = requestedZoomRatio
        .takeIf { it.isFinite() && it > 0f }
        ?.coerceIn(minimum, totalMaximum)
        ?: minimum
    // Never send a zoom ratio beyond CameraX/Camera2's advertised range. If that range
    // cannot reach the disclosed tele boundary, complete the remaining crop on GPU and
    // in the final JPEG rather than leaving the zoom interaction stuck at 1x.
    val cameraRatio = requested.coerceIn(minimum, cameraMaximum)
    val digitalCrop = (requested / cameraRatio.coerceAtLeast(0.001f))
        .coerceAtLeast(1f)
    return ZoomExecutionPlan(
        effectiveZoomRatio = requested,
        cameraControlZoomRatio = cameraRatio,
        digitalCropRatio = digitalCrop,
        cameraControlMaximum = cameraMaximum,
        totalSelectableMaximum = totalMaximum
    )
}

internal fun assessOpticalZoom(
    equivalentFocalLengths35Mm: List<Float>,
    mainEquivalent35Mm: Float? = null,
    opticalThreshold: Float = 1.05f
): OpticalZoomAssessment {
    val safeLenses = equivalentFocalLengths35Mm
        .filter { it.isFinite() && it > 0f }
        .distinct()
    val main = mainEquivalent35Mm
        ?.takeIf { it.isFinite() && it > 0f }
        ?: safeLenses.minByOrNull { abs(it - 26f) }
    val longest = safeLenses.maxOrNull()
    val ratio = if (main != null && longest != null && main > 0f) longest / main else null
    val threshold = opticalThreshold.takeIf { it.isFinite() && it > 1f } ?: 1.8f
    return OpticalZoomAssessment(
        mainEquivalent35Mm = main,
        longestEquivalent35Mm = longest,
        opticalRatio = ratio,
        hasOpticalTelephoto = ratio != null && ratio >= threshold
    )
}

/**
 * Returns the UI's total zoom ceiling: the active CameraX/Camera2 range plus a
 * bounded crop segment. Logical telephoto ratios are retained even when a HAL's
 * active CameraX adapter exposes only a conservative 1x range.
 */
internal fun selectableCameraZoomMax(
    cameraReportedMax: Float,
    assessment: OpticalZoomAssessment
): Float {
    val reported = cameraReportedMax.takeIf { it.isFinite() && it >= 1f } ?: 1f
    val opticalMaximum = if (assessment.hasOpticalTelephoto) {
        val ratio = assessment.opticalRatio
            ?.takeIf { it.isFinite() && it >= 1f }
            ?: 1f
        floor(ratio * 10f) / 10f
    } else {
        1f
    }
    // Keep a usable 2x crop path even when a HAL reports a 1x active single-lens
    // camera. For a disclosed tele system, permit a bounded 2x crop after its optical
    // boundary; the actual CameraX range remains separately enforced above.
    val requestedMaximum = if (assessment.hasOpticalTelephoto) {
        // A CameraX adapter that only reports 1x can hide a separately disclosed
        // physical tele camera; retain that optical route and let the execution plan
        // use a bounded crop when the active control range is narrower.
        // Once HAL reports a real range above 1x, respect it but never exceed the
        // disclosed optical boundary plus its maximum 2x crop extension.
        if (reported <= 1f) {
            opticalMaximum
        } else {
            minOf(reported, opticalMaximum * 2f)
        }
    } else {
        // Non-tele cameras retain the established 2x crop fallback even when HAL
        // exposes only 1x; the execution plan still caps camera-control zoom to HAL.
        maxOf(reported, 2f).coerceAtMost(2f)
    }
    return requestedMaximum.coerceAtLeast(1f)
}

internal fun logarithmicZoomPosition(
    zoomRatio: Float,
    minimumRatio: Float,
    maximumRatio: Float
): Float {
    val min = minimumRatio.takeIf { it.isFinite() && it > 0f } ?: 1f
    val max = maximumRatio.takeIf { it.isFinite() && it > min } ?: min
    if (max <= min) return 0f
    val zoom = zoomRatio.takeIf { it.isFinite() && it > 0f } ?: min
    return (ln(zoom.coerceIn(min, max) / min) / ln(max / min)).toFloat().coerceIn(0f, 1f)
}

internal fun advanceLogarithmicZoomRatio(
    currentZoom: Float,
    direction: Int,
    minimumRatio: Float,
    maximumRatio: Float,
    deltaSeconds: Float,
    traversalSeconds: Float
): Float {
    val minimum = minimumRatio.takeIf { it.isFinite() && it > 0f } ?: 1f
    val maximum = maximumRatio.takeIf { it.isFinite() && it >= minimum } ?: minimum
    val current = currentZoom.takeIf { it.isFinite() && it > 0f }?.coerceIn(minimum, maximum) ?: minimum
    if (direction == 0 || deltaSeconds <= 0f || !deltaSeconds.isFinite() || maximum <= minimum) return current
    val availableLogTravel = if (direction > 0) {
        // Preserve the requested 1x -> maximum traversal time (for example, 1.2s to 2x).
        ln(maximum.coerceAtLeast(1f) / 1f)
    } else {
        // Zooming out from a telephoto position must traverse the full logarithmic
        // range; using only 1x -> minimum made 100x -> 0.6x take far too long.
        ln(maximum.coerceAtLeast(minimum) / minimum)
    }
    if (availableLogTravel <= 0f) return current
    val duration = traversalSeconds.takeIf { it.isFinite() && it > 0f } ?: 1f
    val factor = kotlin.math.exp((availableLogTravel / duration) * deltaSeconds.coerceAtMost(0.05f))
    return (if (direction > 0) current * factor else current / factor).coerceIn(minimum, maximum)
}


/**
 * Returns the final physical-lens focal-length boundary expressed as a ratio
 * against the main rear camera. It is distinct from the HAL/camera-control
 * maximum, after which the renderer must use its additional GPU crop path.
 */
internal fun opticalZoomBoundaryRatio(
    assessment: OpticalZoomAssessment,
    minimumZoomRatio: Float = 1f
): Float {
    val minimum = minimumZoomRatio.takeIf { it.isFinite() && it > 0f } ?: 1f
    val physicalBoundary = if (assessment.hasOpticalTelephoto) {
        assessment.opticalRatio
            ?.takeIf { it.isFinite() && it >= 1f }
            ?: minimum
    } else {
        // Without a separate telephoto lens, the optical segment ends at the
        // active camera's minimum ratio; the rest of the selectable range is crop.
        minimum
    }
    return maxOf(minimum, physicalBoundary)
}
