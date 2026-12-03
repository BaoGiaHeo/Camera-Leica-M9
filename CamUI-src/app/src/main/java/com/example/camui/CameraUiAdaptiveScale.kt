package com.example.camui

import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

internal data class CameraUiAdaptiveScales(
    val geometryScale: Float,
    val typographyScale: Float
)

internal object CameraUiAdaptiveScalePolicy {
    fun calculate(
        availableWidthDp: Float,
        availableHeightDp: Float,
        smallestScreenWidthDp: Int,
        densityDpi: Int,
        designWidthDp: Float,
        designHeightDp: Float
    ): CameraUiAdaptiveScales {
        val width = availableWidthDp.takeIf { it.isFinite() && it > 0f } ?: designWidthDp
        val height = availableHeightDp.takeIf { it.isFinite() && it > 0f } ?: designHeightDp
        val designLong = max(designWidthDp, designHeightDp).coerceAtLeast(1f)
        val designShort = min(designWidthDp, designHeightDp).coerceAtLeast(1f)
        val geometry = min(
            max(width, height) / designLong,
            min(width, height) / designShort
        ).coerceIn(0.25f, 1.5f)

        // Geometry is the single scale source for the entire fixed-design canvas:
        // dp positions, button hit targets, icon sizes and sp typography must contract
        // together. Previously a typography floor made labels larger than their controls
        // on high-density/compact landscape displays (e.g. ISO wrapping inside its key).
        // LocalDensity compensates for the base system fontScale, so assigning the same
        // ratio here keeps the user's accessibility font setting while preserving layout fit.
        val typography = geometry
        return CameraUiAdaptiveScales(geometry, typography)
    }
}
