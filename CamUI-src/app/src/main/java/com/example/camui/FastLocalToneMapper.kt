package com.example.camui

import android.graphics.Bitmap
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import java.util.concurrent.ExecutorService
import java.util.concurrent.Future
import java.util.concurrent.atomic.AtomicInteger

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
    private const val STRIPE_ROWS = 64
    private const val CHROMA_STEPS = 1024
    private const val CHROMA_MAX = 128f
    private const val BASE_EXP_STEPS = 4096
    private const val DETAIL_EXP_STEPS = 2048
    private const val DETAIL_EXP_MIN = -12f

    // Lookup tables keep the original transfer curves while replacing repeated per-pixel
    // pow/ln/exp calls with bounded interpolation. The error is far below one JPEG code value.
    private val LINEAR_LUT = FloatArray(256) { index ->
        (index / 255f).pow(2.2f)
    }
    private val LOG_LUT = FloatArray(65_536) { index ->
        ln(max(index / 65_535f, 0.00001f))
    }
    private val GAMMA_LUT = IntArray(65_536) { index ->
        ((index / 65_535f).coerceIn(0f, 1f).pow(1f / 2.2f) * 255f).roundToInt().coerceIn(0, 255)
    }
    private val CHROMA_POWER_LUT = FloatArray((CHROMA_MAX * CHROMA_STEPS).toInt() + 1) { index ->
        (index / CHROMA_STEPS.toFloat()).pow(0.95f)
    }
    private val BASE_EXP_LUT = FloatArray(12 * BASE_EXP_STEPS + 1) { index ->
        exp(-12f + index / BASE_EXP_STEPS.toFloat())
    }
    private val DETAIL_EXP_LUT = FloatArray(24 * DETAIL_EXP_STEPS + 1) { index ->
        exp(DETAIL_EXP_MIN + index / DETAIL_EXP_STEPS.toFloat())
    }

    fun apply(
        bitmap: Bitmap,
        workers: ExecutorService? = null,
        onProgress: ((Int) -> Unit)? = null
    ) {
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
                val expIndex = ((illumination[index] + 12f) * BASE_EXP_STEPS)
                    .roundToInt().coerceIn(0, BASE_EXP_LUT.lastIndex)
                medianSamples[medianSampleIndex++] = BASE_EXP_LUT[expIndex]
            }
            medianSamples.sort()
            val medianBase = medianSamples[medianSampleIndex / 2]
            val exposureGain = (0.20f / (medianBase + 0.0001f)).coerceIn(0.6f, 3.5f)

            applyOutputRows(
                bitmap = bitmap,
                illumination = illumination,
                mapWidth = mapWidth,
                mapHeight = mapHeight,
                exposureGain = exposureGain,
                workers = workers,
                onProgress = onProgress
            )
            runCatching { onProgress?.invoke(100) }
        } finally {
            if (thumbnail !== bitmap && !thumbnail.isRecycled) thumbnail.recycle()
        }
    }

    /**
     * The local map is shared and immutable. Workers read and write disjoint 64-row
     * stripes; bitmap access is synchronized only for each larger transfer, while
     * expensive pixel math runs in parallel. This avoids a second full-resolution
     * IntArray and retains every source pixel with the same tone-map equations.
     */
    private fun applyOutputRows(
        bitmap: Bitmap,
        illumination: FloatArray,
        mapWidth: Int,
        mapHeight: Int,
        exposureGain: Float,
        workers: ExecutorService?,
        onProgress: ((Int) -> Unit)?
    ) {
        val width = bitmap.width
        val height = bitmap.height
        val mapScaleX = mapWidth.toFloat() / width
        val mapScaleY = mapHeight.toFloat() / height
        val mapX0 = IntArray(width)
        val mapX1 = IntArray(width)
        val mapXF = FloatArray(width)
        for (x in 0 until width) {
            val mx = ((x + 0.5f) * mapScaleX - 0.5f).coerceIn(0f, (mapWidth - 1).toFloat())
            val x0 = mx.toInt().coerceIn(0, mapWidth - 1)
            mapX0[x] = x0
            mapX1[x] = (x0 + 1).coerceAtMost(mapWidth - 1)
            mapXF[x] = (mx - x0).coerceIn(0f, 1f)
        }
        val nextStripe = AtomicInteger(0)
        val completedRows = AtomicInteger(0)
        val lastProgress = AtomicInteger(-1)
        val workerCount = if (workers == null) 1 else minOf(4, Runtime.getRuntime().availableProcessors().coerceAtLeast(1))
        val progressLock = Any()

        fun processRows() {
            val input = IntArray(width * STRIPE_ROWS)
            val output = IntArray(width * STRIPE_ROWS)
            while (true) {
                val top = nextStripe.getAndAdd(STRIPE_ROWS)
                if (top >= height) break
                val rows = min(STRIPE_ROWS, height - top)
                synchronized(bitmap) {
                    bitmap.getPixels(input, 0, width, 0, top, width, rows)
                }
                for (row in 0 until rows) {
                    val y = top + row
                    val mapY = ((y + 0.5f) * mapScaleY - 0.5f)
                        .coerceIn(0f, (mapHeight - 1).toFloat())
                    val y0 = mapY.toInt().coerceIn(0, mapHeight - 1)
                    val y1 = (y0 + 1).coerceAtMost(mapHeight - 1)
                    val fy = (mapY - y0).coerceIn(0f, 1f)
                    val topOffset = y0 * mapWidth
                    val bottomOffset = y1 * mapWidth
                    val inputOffset = row * width
                    val outputOffset = row * width
                    for (x in 0 until width) {
                        val color = input[inputOffset + x]
                        val red8 = (color ushr 16) and 0xFF
                        val green8 = (color ushr 8) and 0xFF
                        val blue8 = color and 0xFF
                        val red = LINEAR_LUT[red8]
                        val green = LINEAR_LUT[green8]
                        val blue = LINEAR_LUT[blue8]
                        val sourceLuma = max(
                            0.2126f * red + 0.7152f * green + 0.0722f * blue,
                            0.00001f
                        )
                        val logIndex = (sourceLuma * 65_535f).roundToInt().coerceIn(0, LOG_LUT.lastIndex)
                        val sourceLog = LOG_LUT[logIndex]
                        val x0 = mapX0[x]
                        val x1 = mapX1[x]
                        val fx = mapXF[x]
                        val topValue = illumination[topOffset + x0] * (1f - fx) +
                            illumination[topOffset + x1] * fx
                        val bottomValue = illumination[bottomOffset + x0] * (1f - fx) +
                            illumination[bottomOffset + x1] * fx
                        val baseLog = topValue * (1f - fy) + bottomValue * fy
                        val baseExpIndex = ((baseLog + 12f) * BASE_EXP_STEPS)
                            .roundToInt().coerceIn(0, BASE_EXP_LUT.lastIndex)
                        val baseLinear = BASE_EXP_LUT[baseExpIndex].coerceAtLeast(0.00001f)
                        val detail = sourceLog - baseLog
                        val acesInput = baseLinear * exposureGain
                        val acesBase = ((acesInput * (2.51f * acesInput + 0.03f)) /
                            (acesInput * (2.43f * acesInput + 0.59f) + 0.14f)).coerceIn(0f, 1f)
                        val noiseGate = (sourceLuma / (sourceLuma + 0.015f)).coerceIn(0.25f, 1f)
                        val detailExpIndex = ((detail * 1.05f * noiseGate - DETAIL_EXP_MIN) * DETAIL_EXP_STEPS)
                            .roundToInt().coerceIn(0, DETAIL_EXP_LUT.lastIndex)
                        val targetLuma = (acesBase * DETAIL_EXP_LUT[detailExpIndex])
                            .coerceIn(0.00001f, 1f)

                        val ratioRedIndex = ((red / sourceLuma).coerceAtLeast(0f) * CHROMA_STEPS)
                            .roundToInt().coerceIn(0, CHROMA_POWER_LUT.lastIndex)
                        val ratioGreenIndex = ((green / sourceLuma).coerceAtLeast(0f) * CHROMA_STEPS)
                            .roundToInt().coerceIn(0, CHROMA_POWER_LUT.lastIndex)
                        val ratioBlueIndex = ((blue / sourceLuma).coerceAtLeast(0f) * CHROMA_STEPS)
                            .roundToInt().coerceIn(0, CHROMA_POWER_LUT.lastIndex)
                        val outRed = (CHROMA_POWER_LUT[ratioRedIndex] * targetLuma)
                            .coerceIn(0f, 1f)
                        val outGreen = (CHROMA_POWER_LUT[ratioGreenIndex] * targetLuma)
                            .coerceIn(0f, 1f)
                        val outBlue = (CHROMA_POWER_LUT[ratioBlueIndex] * targetLuma)
                            .coerceIn(0f, 1f)
                        output[outputOffset + x] =
                            (0xFF shl 24) or
                                (GAMMA_LUT[(outRed * 65_535f).roundToInt().coerceIn(0, 65_535)] shl 16) or
                                (GAMMA_LUT[(outGreen * 65_535f).roundToInt().coerceIn(0, 65_535)] shl 8) or
                                GAMMA_LUT[(outBlue * 65_535f).roundToInt().coerceIn(0, 65_535)]
                    }
                }
                synchronized(bitmap) {
                    bitmap.setPixels(output, 0, width, 0, top, width, rows)
                }
                val progress = (completedRows.addAndGet(rows) * 100 / height).coerceIn(0, 100)
                if (progress > lastProgress.get()) {
                    synchronized(progressLock) {
                        if (progress > lastProgress.get()) {
                            lastProgress.set(progress)
                            runCatching { onProgress?.invoke(progress) }
                        }
                    }
                }
            }
        }

        if (workers == null || workerCount == 1) {
            processRows()
        } else {
            val futures = ArrayList<Future<*>>(workerCount)
            repeat(workerCount) { futures += workers.submit { processRows() } }
            futures.forEach { it.get() }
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
