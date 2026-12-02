package com.example.camui

import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * Output geometry for a direct center crop.
 *
 * Ratios supplied by the camera UI are height / width. The source rectangle is
 * cropped around its center to the matching output aspect ratio; no backdrop,
 * padding, or second image layer is generated.
 */
internal data class PhotoOutputGeometryResult(
    val sourceLeft: Int,
    val sourceTop: Int,
    val sourceWidth: Int,
    val sourceHeight: Int,
    val outputWidth: Int,
    val outputHeight: Int,
    val requestedWidthOverHeight: Double
) {
    val outputPixels: Long get() = outputWidth.toLong() * outputHeight.toLong()
    val sourceCropPixels: Long get() = sourceWidth.toLong() * sourceHeight.toLong()
}

internal object PhotoOutputGeometry {
    fun calculate(
        sourceWidth: Int,
        sourceHeight: Int,
        targetPixels: Long,
        targetHeightOverWidth: Float? = null,
        dimensionAlignment: Int = 1
    ): PhotoOutputGeometryResult {
        require(sourceWidth >= 2 && sourceHeight >= 2) { "Source dimensions must be at least 2x2" }
        require(targetPixels >= 4L) { "Target pixel count must be at least four pixels" }
        require(dimensionAlignment >= 1) { "Dimension alignment must be positive" }

        val requestedHeightOverWidth = targetHeightOverWidth
            ?.takeIf { it.isFinite() && it > 0f }
            ?.toDouble()
            ?: (sourceHeight.toDouble() / sourceWidth.toDouble())
        val requestedWidthOverHeight = 1.0 / requestedHeightOverWidth

        fun alignDown(value: Int): Int =
            (value / dimensionAlignment * dimensionAlignment).coerceAtLeast(dimensionAlignment)

        var outputHeight = alignDown(
            sqrt(targetPixels.toDouble() / requestedWidthOverHeight).roundToInt()
        )
        var outputWidth = alignDown((outputHeight * requestedWidthOverHeight).roundToInt())

        // Keep the requested pixel budget and preserve the requested block alignment.
        // LunaDream 3.0 requests 16-pixel dimensions for block/tile-friendly processing.
        while (outputWidth.toLong() * outputHeight.toLong() > targetPixels) {
            val canReduceWidth = outputWidth > dimensionAlignment
            val canReduceHeight = outputHeight > dimensionAlignment
            if (!canReduceWidth && !canReduceHeight) {
                error("Cannot fit output dimensions into target pixel budget")
            }

            // Choose the one-pixel/block reduction that keeps the requested frame ratio
            // closest. Always reduce a dimension before returning, so the pixel budget
            // remains a hard upper bound. This matters for very wide 65:24 XPan frames:
            // dropping one full row can distort the ratio more than dropping one column.
            val widthCandidateError = if (canReduceWidth) {
                abs(
                    (outputWidth - dimensionAlignment).toDouble() / outputHeight -
                        requestedWidthOverHeight
                )
            } else {
                Double.POSITIVE_INFINITY
            }
            val heightCandidateError = if (canReduceHeight) {
                abs(
                    outputWidth.toDouble() / (outputHeight - dimensionAlignment) -
                        requestedWidthOverHeight
                )
            } else {
                Double.POSITIVE_INFINITY
            }

            if (widthCandidateError <= heightCandidateError) {
                outputWidth -= dimensionAlignment
            } else {
                outputHeight -= dimensionAlignment
            }
        }

        // Center-crop the original upright Bitmap to the requested frame ratio.
        val sourceAspect = sourceWidth.toDouble() / sourceHeight.toDouble()
        val sourceLeft: Int
        val sourceTop: Int
        val cropWidth: Int
        val cropHeight: Int
        if (sourceAspect > requestedWidthOverHeight) {
            cropHeight = sourceHeight
            cropWidth = (sourceHeight * requestedWidthOverHeight)
                .roundToInt()
                .coerceIn(2, sourceWidth)
            sourceLeft = (sourceWidth - cropWidth) / 2
            sourceTop = 0
        } else {
            cropWidth = sourceWidth
            cropHeight = (sourceWidth / requestedWidthOverHeight)
                .roundToInt()
                .coerceIn(2, sourceHeight)
            sourceLeft = 0
            sourceTop = (sourceHeight - cropHeight) / 2
        }

        return PhotoOutputGeometryResult(
            sourceLeft = sourceLeft,
            sourceTop = sourceTop,
            sourceWidth = cropWidth,
            sourceHeight = cropHeight,
            outputWidth = outputWidth,
            outputHeight = outputHeight,
            requestedWidthOverHeight = requestedWidthOverHeight
        )
    }
}
