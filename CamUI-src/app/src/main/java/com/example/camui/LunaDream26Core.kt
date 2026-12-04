package com.example.camui

import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

internal object LunaDream26Core {
    const val TILE = 256
    const val HALO = 20
    const val MAX_BLOCK = TILE + 2 * HALO
    const val DEFAULT_STRENGTH = 0.62f
    const val LUT_SIZE = 256
    private const val BLOCK = 32
    private const val FLOOR = 0.4f / 255f
    private const val CAP = 0.08f

    class NoiseStats {
        internal val sigmas = ArrayList<Float>()
        internal val lumas = ArrayList<Float>()
        val blockCount: Int get() = sigmas.size

        fun addStrip(luma: FloatArray, width: Int, rows: Int) {
            require(width > 1 && rows > 1 && luma.size >= width * rows)
            for (top in 0 until rows step BLOCK) {
                for (left in 0 until width step BLOCK) {
                    val residuals = ArrayList<Float>(BLOCK * BLOCK / 4)
                    var mean = 0f
                    var count = 0
                    val bottom = min(rows - 1, top + BLOCK)
                    val right = min(width - 1, left + BLOCK)
                    for (y in top until bottom) for (x in left until right) {
                        val i = y * width + x
                        val a = luma[i]
                        val b = luma[i + 1]
                        val c = luma[i + width]
                        val d = luma[i + width + 1]
                        residuals.add(abs((a - b - c + d) * 0.5f))
                        mean += (a + b + c + d) * 0.25f
                        count++
                    }
                    if (residuals.size >= 16) {
                        residuals.sort()
                        val mid = residuals.size / 2
                        val med = if (residuals.size % 2 == 0)
                            (residuals[mid - 1] + residuals[mid]) * 0.5f
                        else residuals[mid]
                        sigmas.add((med / 0.6745f).coerceIn(FLOOR, CAP))
                        lumas.add((mean / count.coerceAtLeast(1)).coerceIn(0f, 1f))
                    }
                }
            }
        }
    }

    class Scratch {
        private val n = MAX_BLOCK * MAX_BLOCK
        val fine = FloatArray(n)
        val mid = FloatArray(n)
        val coarse = FloatArray(n)
        val temp = FloatArray(n)
        val low1 = FloatArray(n)
        val low2 = FloatArray(n)
        val low3 = FloatArray(n)
        val lo = FloatArray(n)
        val hi = FloatArray(n)
        val eps = FloatArray(n)
    }

    fun buildNoiseLut(stats: NoiseStats, bins: Int = 16, quantile: Float = 0.20f): FloatArray {
        val lut = FloatArray(LUT_SIZE)
        if (stats.blockCount < 4) {
            val value = if (stats.blockCount == 0) FLOOR else
                stats.sigmas.sorted()[stats.blockCount / 2].coerceIn(FLOOR, CAP)
            lut.fill(value)
            return lut
        }
        val buckets = Array(bins) { ArrayList<Float>() }
        for (i in stats.sigmas.indices) {
            val bin = (stats.lumas[i] * bins).toInt().coerceIn(0, bins - 1)
            buckets[bin].add(stats.sigmas[i])
        }
        val centers = FloatArray(bins) { (it + 0.5f) / bins }
        val knownX = ArrayList<Float>()
        val knownY = ArrayList<Float>()
        for (i in 0 until bins) if (buckets[i].size >= 4) {
            knownX.add(centers[i])
            knownY.add(quantile(buckets[i], quantile).coerceIn(FLOOR, CAP))
        }
        if (knownX.isEmpty()) {
            val all = stats.sigmas.sorted()
            val v = quantile(all, quantile).coerceIn(FLOOR, CAP)
            lut.fill(v)
            return lut
        }
        for (i in knownY.indices) knownY[i] = max(knownY[i], if (i == 0) FLOOR else knownY[i - 1])
        // Smooth only the occupied luminance bins. knownX and knownY are sparse
        // by design; using the full 'bins' count here would misalign the LUT samples
        // whenever some luminance buckets have too few samples.
        val smooth = FloatArray(knownY.size)
        for (i in knownY.indices) {
            val previousIsAdjacent = i > 0 && knownX[i] - knownX[i - 1] <= 1.5f / bins
            val nextIsAdjacent = i < knownY.lastIndex && knownX[i + 1] - knownX[i] <= 1.5f / bins
            // Do not blur across empty luminance regions: doing so leaks bright-scene
            // noise estimates into dark bins (and vice versa) on sparse histograms.
            val a = if (previousIsAdjacent) knownY[i - 1] else knownY[i]
            val b = knownY[i]
            val c = if (nextIsAdjacent) knownY[i + 1] else knownY[i]
            val weight = (if (previousIsAdjacent) 1f else 0f) +
                2f + (if (nextIsAdjacent) 1f else 0f)
            smooth[i] = ((if (previousIsAdjacent) a else 0f) + 2f * b +
                (if (nextIsAdjacent) c else 0f)) / weight
        }
        for (i in 0 until LUT_SIZE) {
            lut[i] = interpolate(i / 255f, knownX, smooth.toList()).coerceIn(FLOOR, CAP)
        }
        return lut
    }

    fun medianSigma255(lut: FloatArray): Float {
        val sorted = lut.sorted()
        return sorted[sorted.size / 2] * 255f
    }

    fun rgbToYcc(r: Float, g: Float, b: Float, i: Int, y: FloatArray, cb: FloatArray, cr: FloatArray) {
        val yy = 0.299f * r + 0.587f * g + 0.114f * b
        y[i] = yy
        cb[i] = (b - yy) * 0.564f + 0.5f
        cr[i] = (r - yy) * 0.713f + 0.5f
    }

    fun yccToRgb(y: Float, cb: Float, cr: Float): Int {
        val u = cb - 0.5f
        val v = cr - 0.5f
        val r = y + v / 0.713f
        val b = y + u / 0.564f
        val g = (y - 0.299f * r - 0.114f * b) / 0.587f
        fun q(v: Float) = (v * 255f + 0.5f).toInt().coerceIn(0, 255)
        return (0xFF shl 24) or (q(r) shl 16) or (q(g) shl 8) or q(b)
    }

    fun processBlock(
        y: FloatArray, cb: FloatArray, cr: FloatArray,
        width: Int, height: Int, lut: FloatArray, strength: Float,
        s: Scratch, outY: FloatArray, outCb: FloatArray, outCr: FloatArray
    ) {
        require(width in 1..MAX_BLOCK && height in 1..MAX_BLOCK)
        require(y.size >= width * height && cb.size >= width * height && cr.size >= width * height)
        val n = width * height
        val amount = strength.takeIf { it.isFinite() }?.coerceIn(0f, 1.5f) ?: DEFAULT_STRENGTH

        // Fine/mid/coarse edge-aware scale separation. Only luma is sharpened.
        gaussian(y, s.low1, s.temp, width, height, 1)
        gaussian(y, s.low2, s.temp, width, height, 3)
        gaussian(y, s.low3, s.temp, width, height, 7)

        for (i in 0 until n) {
            val noise = lut[(y[i] * 255f).toInt().coerceIn(0, 255)].coerceIn(FLOOR, CAP)
            s.eps[i] = noise * noise * 1.6f
            val fine = y[i] - s.low1[i]
            val mid = s.low1[i] - s.low2[i]
            val coarse = s.low2[i] - s.low3[i]
            s.fine[i] = fine
            s.mid[i] = mid
            s.coarse[i] = coarse
        }

        // Chroma gets stronger low-variance smoothing to suppress coloured speckles,
        // while the luma edge structure remains protected.
        gaussian(cb, s.low3, s.temp, width, height, 2)
        for (i in 0 until n) {
            val noise = lut[(y[i] * 255f).toInt().coerceIn(0, 255)]
            val w = (0.14f + noise * 3.0f).coerceIn(0.14f, 0.30f)
            outCb[i] = (cb[i] * (1f - w) + s.low3[i] * w).coerceIn(0f, 1f)
        }
        gaussian(cr, s.low3, s.temp, width, height, 2)
        for (i in 0 until n) {
            val noise = lut[(y[i] * 255f).toInt().coerceIn(0, 255)]
            val w = (0.14f + noise * 3.0f).coerceIn(0.14f, 0.30f)
            outCr[i] = (cr[i] * (1f - w) + s.low3[i] * w).coerceIn(0f, 1f)
        }

        minMax3(y, s.lo, s.hi, width, height)
        for (yy in 1 until height - 1) for (xx in 1 until width - 1) {
            val i = yy * width + xx
            val noise = lut[(y[i] * 255f).toInt().coerceIn(0, 255)]
            val gx = (y[i - 1] - y[i + 1]) * 0.5f
            val gy = (y[i - width] - y[i + width]) * 0.5f
            val gradient = sqrt(gx * gx + gy * gy)
            val edgeGate = smoothstep(noise * 1.15f, noise * 4f + 1f / 255f, gradient)
            val textureGate = smoothstep(noise * 1.5f, noise * 3.8f + 1f / 255f, abs(s.mid[i]))
            val gate = max(edgeGate, 0.70f * textureGate)
            val detail = amount * gate * (
                1.05f * coring(s.fine[i], 1.35f * noise) +
                0.72f * coring(s.mid[i], 0.85f * noise) +
                0.20f * coring(s.coarse[i], 0.65f * noise)
            )
            val boost = detail.coerceIn(-0.045f, 0.045f)
            val fineDenoiseGate = 1f - smoothstep(noise * 0.75f, noise * 2.2f, abs(s.fine[i]))
            val denoised = y[i] - s.fine[i] * fineDenoiseGate * 0.32f
            val restored = denoised + boost
            val margin = max(0.55f / 255f, min(2.2f / 255f, noise * 0.10f))
            outY[i] = restored.coerceIn(s.lo[i] - margin, s.hi[i] + margin).coerceIn(0f, 1f)
        }

        // Keep border samples stable. The adapter writes only the tile core, which is
        // separated from this border by HALO rows/columns.
        for (x in 0 until width) {
            outY[x] = y[x]
            outY[(height - 1) * width + x] = y[(height - 1) * width + x]
        }
        for (yy in 0 until height) {
            outY[yy * width] = y[yy * width]
            outY[yy * width + width - 1] = y[yy * width + width - 1]
        }
        for (i in 0 until n) {
            if (!outCb[i].isFinite()) outCb[i] = cb[i].coerceIn(0f, 1f)
            if (!outCr[i].isFinite()) outCr[i] = cr[i].coerceIn(0f, 1f)
        }
    }

    private fun minMax3(src: FloatArray, lo: FloatArray, hi: FloatArray, w: Int, h: Int) {
        for (yy in 0 until h) for (xx in 0 until w) {
            val x0 = max(0, xx - 1); val x1 = min(w - 1, xx + 1)
            val y0 = max(0, yy - 1); val y1 = min(h - 1, yy + 1)
            var mn = 1f; var mx = 0f
            for (y0i in y0..y1) for (x0i in x0..x1) {
                val v = src[y0i * w + x0i]
                mn = min(mn, v); mx = max(mx, v)
            }
            lo[yy * w + xx] = mn; hi[yy * w + xx] = mx
        }
    }

    // Sliding-window separable box low-pass: O(pixels) work, avoiding a radius loop per sample.
    private fun gaussian(src: FloatArray, dst: FloatArray, tmp: FloatArray, w: Int, h: Int, radius: Int) {
        val diameter = radius * 2 + 1
        val inverse = 1f / diameter
        for (yy in 0 until h) {
            val row = yy * w
            var sum = 0f
            for (k in -radius..radius) sum += src[row + k.coerceIn(0, w - 1)]
            for (xx in 0 until w) {
                tmp[row + xx] = sum * inverse
                if (xx + 1 < w) {
                    val remove = (xx - radius).coerceIn(0, w - 1)
                    val add = (xx + radius + 1).coerceIn(0, w - 1)
                    sum += src[row + add] - src[row + remove]
                }
            }
        }
        for (xx in 0 until w) {
            var sum = 0f
            for (k in -radius..radius) sum += tmp[k.coerceIn(0, h - 1) * w + xx]
            for (yy in 0 until h) {
                dst[yy * w + xx] = sum * inverse
                if (yy + 1 < h) {
                    val remove = (yy - radius).coerceIn(0, h - 1)
                    val add = (yy + radius + 1).coerceIn(0, h - 1)
                    sum += tmp[add * w + xx] - tmp[remove * w + xx]
                }
            }
        }
    }

    private fun coring(v: Float, threshold: Float): Float =
        if (abs(v) <= threshold) 0f else if (v > 0f) v - threshold else v + threshold

    private fun smoothstep(lo: Float, hi: Float, value: Float): Float {
        val t = ((value - lo) / max(hi - lo, 1e-8f)).coerceIn(0f, 1f)
        return t * t * (3f - 2f * t)
    }

    private fun quantile(values: List<Float>, q: Float): Float {
        val sorted = values.sorted()
        if (sorted.isEmpty()) return FLOOR
        val p = q.coerceIn(0f, 1f) * (sorted.size - 1)
        val lo = p.toInt(); val hi = min(sorted.lastIndex, lo + 1)
        return sorted[lo] + (sorted[hi] - sorted[lo]) * (p - lo)
    }

    private fun interpolate(x: Float, xs: List<Float>, ys: List<Float>): Float {
        if (x <= xs.first()) return ys.first()
        if (x >= xs.last()) return ys.last()
        for (i in 1 until xs.size) if (x <= xs[i]) {
            val t = (x - xs[i - 1]) / (xs[i] - xs[i - 1])
            return ys[i - 1] + (ys[i] - ys[i - 1]) * t
        }
        return ys.last()
    }
}
