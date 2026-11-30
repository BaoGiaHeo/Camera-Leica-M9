package com.example.camui

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Bounded, source-only micro-texture restoration after temporal denoising.
 * This changes existing local luminance residuals; it never synthesizes texture.
 */
internal fun lunaDreamFineTextureStrength(enhancedProfile: Boolean): Float =
    if (enhancedProfile) 0.18f else 0.08f

/** Use a conservative fine-detail recovery pass on every multi-frame LunaDream tier. */
internal fun lunaDreamFineTextureStrength(modeId: String): Float? = when (modeId) {
    "luna20", "luna25" -> 0.08f
    "luna30" -> 0.18f
    else -> null
}

internal fun lunaDreamFineTextureCorrection(
    centerLuma: Float,
    crossMean: Float,
    diagonalMean: Float,
    localMin: Float,
    localMax: Float,
    strength: Float
): Float {
    if (
        !centerLuma.isFinite() || !crossMean.isFinite() || !diagonalMean.isFinite() ||
        !localMin.isFinite() || !localMax.isFinite() || !strength.isFinite() ||
        localMin > localMax
    ) return 0f

    if (centerLuma !in 16f..240f) return 0f

    val crossResidual = centerLuma - crossMean
    val diagonalResidual = centerLuma - diagonalMean
    val edgeMagnitude = max(abs(crossResidual), abs(diagonalResidual))
    if (edgeMagnitude !in 1.8f..52f) return 0f

    // Blend cross and diagonal residuals so fine fabric/skin/hair texture is not
    // restricted to a single horizontal/vertical edge direction.
    val highFrequencyResidual = crossResidual * 0.55f + diagonalResidual * 0.45f
    val directionalCoherence = (1f - abs(crossMean - diagonalMean) / 72f)
        .coerceIn(0.28f, 1f)
    val safeStrength = strength.coerceIn(0.04f, 0.18f)
    val correctionLimit = min(3.5f, (edgeMagnitude * 0.30f).coerceAtLeast(0.75f))
    val localCorrection = (highFrequencyResidual * safeStrength * directionalCoherence)
        .coerceIn(-correctionLimit, correctionLimit)
    return localCorrection.coerceIn(
        (localMin - 1.5f).coerceAtLeast(0f) - centerLuma,
        (localMax + 1.5f).coerceAtMost(255f) - centerLuma
    )
}
