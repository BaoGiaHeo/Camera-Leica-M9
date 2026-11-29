package com.example.camui

import android.graphics.Bitmap
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Mobile fast local tone mapping for merged LunaDream frames.
 *
 * The guided illumination map is evaluated on a bounded thumbnail (at most 720 px
 * on its longest side), while colour is applied row-by-row to the original bitmap.
 * It uses no OpenCV/native dependency and keeps the source bitmap dimensions intact.
 */
internal object FastLocalToneMapper {
    private const val MAX_MAP_DIMENSION = 720
    private const val GUIDED_EPSILON = 0.045f

    fun apply(bitmap: Bitmap, onProgress: ((Int) -> Unit)? = null) {
        if (bitmap.isRecycled || !bitmap.isMutable || bitmap.width < 8 || bitmap.height < 8) return

        val scale = min(1f, MAX_MAP_DIMENSION.toFloat() / max(bitmap.width, bitmap.height).toFloat())
        val mapWidth = (bitmap.width * scale).roundToInt().coerceAtLeast(8)
        val mapHeight = (bitmap.height * scale).roundToInt().coerceAtLeast(8)
        val thumbnail = Bitmap.createScaledBitmap(bitmap, mapWidth, mapHeight, true)
        try {
            val count = mapWidth * mapHeight
            val pixels = IntArray(count)
            thumbnail.getPixels(pixels, 0, mapWidth, 0, 0, mapWidth, mapHeight)
            val logLuminance = FloatArray(count)
            for (i in pixels.indices) {
                val color = pixels[i]
                val red = ((color ushr 16) and 0xFF) / 255f
                val green = ((color ushr 8) and 0xFF) / 255f
                val blue = (color and 0xFF) / 255f
                val luminance = 0.2126f * red.pow(2.2f) +
                    0.7152f * green.pow(2.2f) +
                    0.0722f * blue.pow(2.2f)
                val value = ln(max(luminance, 0.00001f))
                logLuminance[i] = value
            }
            // Self-guided filter: q = mean(a) * I + mean(b), with a=var/(var+eps).
            // The separable box filter makes the low-resolution illumination pass O(N).
            val radius = (min(mapWidth, mapHeight) / 72).coerceIn(4, 10)
            val mean = boxBlur(logLuminance, mapWidth, mapHeight, radius)
            val squared = FloatArray(count) { index ->
                val value = logLuminance[index]
                value * value
            }
            val meanSquared = boxBlur(squared, mapWidth, mapHeight, radius)
            val coefficientA = FloatArray(count)
            val coefficientB = FloatArray(count)
            for (i in 0 until count) {
                val variance = (meanSquared[i] - mean[i] * mean[i]).coerceAtLeast(0f)
                val a = variance / (variance + GUIDED_EPSILON)
                coefficientA[i] = a
                coefficientB[i] = mean[i] * (1f - a)
            }
            val meanA = boxBlur(coefficientA, mapWidth, mapHeight, radius)
            val meanB = boxBlur(coefficientB, mapWidth, mapHeight, radius)
            val illumination = FloatArray(count) { index ->
                (meanA[index] * logLuminance[index] + meanB[index])
            }

            // Robust exposure estimate from the guided illumination map. Sampling
            // caps temporary memory while remaining deterministic.
            val medianSampleStep = (count / 131_072).coerceAtLeast(1)
            val medianSamples = FloatArray((count + medianSampleStep - 1) / medianSampleStep)
            var medianSampleIndex = 0
            for (index in illumination.indices step medianSampleStep) {
                medianSamples[medianSampleIndex++] = exp(illumination[index])
            }
            medianSamples.sort()
            val medianBase = medianSamples[medianSampleIndex / 2]
            val exposureGain = (0.20f / (medianBase + 0.0001f)).coerceIn(0.6f, 3.5f)

            val sourceWidth = bitmap.width
            val sourceHeight = bitmap.height
            val sourceRow = IntArray(sourceWidth)
            val outputRow = IntArray(sourceWidth)
            val mapScaleX = mapWidth.toFloat() / sourceWidth
            val mapScaleY = mapHeight.toFloat() / sourceHeight
            val progressInterval = (sourceHeight / 48).coerceAtLeast(1)
            for (y in 0 until sourceHeight) {
                bitmap.getPixels(sourceRow, 0, sourceWidth, 0, y, sourceWidth, 1)
                val mapY = ((y + 0.5f) * mapScaleY - 0.5f).coerceIn(0f, (mapHeight - 1).toFloat())
                for (x in 0 until sourceWidth) {
                    val color = sourceRow[x]
                    val red8 = (color ushr 16) and 0xFF
                    val green8 = (color ushr 8) and 0xFF
                    val blue8 = color and 0xFF
                    val red = (red8 / 255f).pow(2.2f)
                    val green = (green8 / 255f).pow(2.2f)
                    val blue = (blue8 / 255f).pow(2.2f)
                    val sourceLuma = max(
                        0.2126f * red + 0.7152f * green + 0.0722f * blue,
                        0.00001f
                    )
                    val sourceLog = ln(sourceLuma)
                    val mapX = ((x + 0.5f) * mapScaleX - 0.5f).coerceIn(0f, (mapWidth - 1).toFloat())
                    val baseLog = sampleBilinear(illumination, mapWidth, mapHeight, mapX, mapY)
                    val baseLinear = exp(baseLog).coerceAtLeast(0.00001f)
                    val detail = sourceLog - baseLog

                    // ACES compresses low-frequency illumination, then captured detail
                    // is reinjected. This avoids treating texture as part of the HDR base.
                    val acesInput = baseLinear * exposureGain
                    val acesBase = ((acesInput * (2.51f * acesInput + 0.03f)) /
                        (acesInput * (2.43f * acesInput + 0.59f) + 0.14f)).coerceIn(0f, 1f)
                    val noiseGate = (sourceLuma / (sourceLuma + 0.015f)).coerceIn(0.25f, 1f)
                    val targetLuma = (acesBase * exp(detail * 1.05f * noiseGate))
                        .coerceIn(0.00001f, 1f)

                    // A subtle chroma compression keeps saturated highlights natural.
                    val ratioRed = (red / sourceLuma).coerceAtLeast(0f).pow(0.95f)
                    val ratioGreen = (green / sourceLuma).coerceAtLeast(0f).pow(0.95f)
                    val ratioBlue = (blue / sourceLuma).coerceAtLeast(0f).pow(0.95f)
                    val outRed = (ratioRed * targetLuma).coerceIn(0f, 1f).pow(1f / 2.2f)
                    val outGreen = (ratioGreen * targetLuma).coerceIn(0f, 1f).pow(1f / 2.2f)
                    val outBlue = (ratioBlue * targetLuma).coerceIn(0f, 1f).pow(1f / 2.2f)
                    outputRow[x] = (0xFF shl 24) or
                        ((outRed * 255f).roundToInt().coerceIn(0, 255) shl 16) or
                        ((outGreen * 255f).roundToInt().coerceIn(0, 255) shl 8) or
                        (outBlue * 255f).roundToInt().coerceIn(0, 255)
                }
                bitmap.setPixels(outputRow, 0, sourceWidth, 0, y, sourceWidth, 1)
                if (y % progressInterval == 0) {
                    runCatching { onProgress?.invoke((y * 100 / sourceHeight).coerceIn(0, 100)) }
                }
            }
            runCatching { onProgress?.invoke(100) }
        } finally {
            if (thumbnail !== bitmap && !thumbnail.isRecycled) thumbnail.recycle()
        }
    }

    private fun boxBlur(source: FloatArray, width: Int, height: Int, radius: Int): FloatArray {
        val horizontal = FloatArray(source.size)
        val output = FloatArray(source.size)
        val safeRadius = radius.coerceAtLeast(1)

        for (y in 0 until height) {
            val row = y * width
            var sum = 0f
            for (x in 0..safeRadius.coerceAtMost(width - 1)) sum += source[row + x]
            for (x in 0 until width) {
                val left = (x - safeRadius).coerceAtLeast(0)
                val right = (x + safeRadius).coerceAtMost(width - 1)
                if (x > 0) {
                    val removeIndex = x - safeRadius - 1
                    val addIndex = x + safeRadius
                    if (removeIndex >= 0) sum -= source[row + removeIndex]
                    if (addIndex < width) sum += source[row + addIndex]
                }
                horizontal[row + x] = sum / (right - left + 1).toFloat()
            }
        }

        for (x in 0 until width) {
            var sum = 0f
            for (y in 0..safeRadius.coerceAtMost(height - 1)) sum += horizontal[y * width + x]
            for (y in 0 until height) {
                val top = (y - safeRadius).coerceAtLeast(0)
                val bottom = (y + safeRadius).coerceAtMost(height - 1)
                if (y > 0) {
                    val removeIndex = y - safeRadius - 1
                    val addIndex = y + safeRadius
                    if (removeIndex >= 0) sum -= horizontal[removeIndex * width + x]
                    if (addIndex < height) sum += horizontal[addIndex * width + x]
                }
                output[y * width + x] = sum / (bottom - top + 1).toFloat()
            }
        }
        return output
    }

    private fun sampleBilinear(
        source: FloatArray,
        width: Int,
        height: Int,
        x: Float,
        y: Float
    ): Float {
        val x0 = x.toInt().coerceIn(0, width - 1)
        val y0 = y.toInt().coerceIn(0, height - 1)
        val x1 = min(x0 + 1, width - 1)
        val y1 = min(y0 + 1, height - 1)
        val fx = (x - x0).coerceIn(0f, 1f)
        val fy = (y - y0).coerceIn(0f, 1f)
        val top = source[y0 * width + x0] * (1f - fx) +
            source[y0 * width + x1] * fx
        val bottom = source[y1 * width + x0] * (1f - fx) +
            source[y1 * width + x1] * fx
        return top * (1f - fy) + bottom * fy
    }
}
