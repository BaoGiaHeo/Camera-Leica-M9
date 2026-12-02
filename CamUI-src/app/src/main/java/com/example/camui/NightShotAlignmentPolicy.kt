package com.example.camui

import kotlin.math.roundToInt

internal data class AlignedFrameSample(val x: Int, val y: Int)

internal fun alignedFrameSample(
    sourceX: Float,
    sourceY: Float,
    width: Int,
    height: Int
): AlignedFrameSample? {
    if (width <= 0 || height <= 0 || !sourceX.isFinite() || !sourceY.isFinite()) return null
    // Check float coordinates before rounding: -0.2px rounds to zero but is still outside.
    if (sourceX < 0f || sourceY < 0f ||
        sourceX > (width - 1).toFloat() || sourceY > (height - 1).toFloat()
    ) return null
    val x = sourceX.roundToInt()
    val y = sourceY.roundToInt()
    if (x !in 0 until width || y !in 0 until height) return null
    return AlignedFrameSample(x, y)
}
