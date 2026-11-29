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
            var globalLogMean = 0.0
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
                globalLogMean += value
            }
            globalLogMean = (globalLogMean / count.coerceAtLeast(1)).toFloat()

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
                    val base = sampleBilinear(illumination, mapWidth, mapHeight, mapX, mapY)
                    val detail = sourceLog - base

                    // Compress only broad illumination; retain fine captured texture.
                    val compressedBase = globalLogMean +
                        (base - globalLogMean) * 0.72f + 0.14f
                    val mappedLog = compressedBase + detail * 1.02f
                    val mappedLinear = exp(mappedLog).coerceIn(0f, 1.6f)
                    val acesInput = mappedLinear * 1.18f
                    val aces = ((acesInput * (2.51f * acesInput + 0.03f)) /
                        (acesInput * (2.43f * acesInput + 0.59f) + 0.14f)).coerceIn(0f, 1f)

                    // Avoid lifting deep sensor noise as strongly as real mid-tone detail.
                    val noiseGate = when {
                        sourceLuma < 0.0015f -> 0.24f
                        sourceLuma < 0.008f -> 0.42f
                        sourceLuma < 0.035f -> 0.72f
                        else -> 1f
                    }
                    val targetLuma = (sourceLuma + (aces - sourceLuma) * noiseGate)
                        .coerceIn(0.00001f, 1f)
                    val gain = targetLuma / sourceLuma
                    val outRed = (red * gain).coerceIn(0f, 1f).pow(1f / 2.2f)
                    val outGreen = (green * gain).coerceIn(0f, 1f).pow(1f / 2.2f)
                    val outBlue = (blue * gain).coerceIn(0f, 1f).pow(1f / 2.2f)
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
