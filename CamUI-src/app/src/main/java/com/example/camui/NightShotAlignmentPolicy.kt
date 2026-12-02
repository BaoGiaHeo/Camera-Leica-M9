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
    val x = sourceX.roundToInt()
    val y = sourceY.roundToInt()
    if (x !in 0 until width || y !in 0 until height) return null
    return AlignedFrameSample(x, y)
}
