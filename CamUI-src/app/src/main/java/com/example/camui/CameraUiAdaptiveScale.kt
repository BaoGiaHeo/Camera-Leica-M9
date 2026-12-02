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

        val smallestWidth = smallestScreenWidthDp.takeIf { it > 0 } ?: min(width, height).toInt()
        val typographyFloor = when {
            smallestWidth < 360 -> 0.66f
            smallestWidth < 400 -> 0.69f
            smallestWidth < 480 -> 0.72f
            else -> 0.76f
        }
        val densityAdjustment = when {
            densityDpi in 1..239 -> 1.04f
            densityDpi > 560 -> 0.97f
            else -> 1f
        }
        val typography = (max(sqrt(geometry), typographyFloor) * densityAdjustment)
            .coerceIn(0.62f, 1.08f)
        return CameraUiAdaptiveScales(geometry, typography)
    }
}
