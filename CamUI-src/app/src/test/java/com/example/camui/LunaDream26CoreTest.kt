package com.example.camui

import java.util.Random
import kotlin.math.abs
import kotlin.math.max
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Test JVM thuần (không cần thiết bị). Cần CHẠY được trước khi tích hợp vào app. */
class LunaDream26CoreTest {
    private fun flatLut(v: Float = 0.01f) = FloatArray(LunaDream26Core.LUT_SIZE) { v }

    private fun run(
        y: FloatArray, cb: FloatArray, cr: FloatArray, w: Int, h: Int, lut: FloatArray, strength: Float
    ): Array<FloatArray> {
        val oy = FloatArray(w * h); val ocb = FloatArray(w * h); val ocr = FloatArray(w * h)
        LunaDream26Core.processBlock(y, cb, cr, w, h, lut, strength, LunaDream26Core.Scratch(), oy, ocb, ocr)
        return arrayOf(oy, ocb, ocr)
    }

    @Test
    fun flatImageStaysFlat() {
        val w = 64; val h = 64
        val y = FloatArray(w * h) { 0.5f }
        val c = FloatArray(w * h) { 0.5f }
        val out = run(y, c.copyOf(), c.copyOf(), w, h, flatLut(), 1f)
        for (v in out[0]) assertEquals(0.5f, v, 1e-4f)
    }

    @Test
    fun outputsStayInRange() {
        val rnd = Random(7)
        val w = 96; val h = 96
        val y = FloatArray(w * h) { rnd.nextFloat() }
        val cb = FloatArray(w * h) { rnd.nextFloat() }
        val cr = FloatArray(w * h) { rnd.nextFloat() }
        val out = run(y, cb, cr, w, h, flatLut(0.05f), 1.5f)
        for (plane in out) for (v in plane) assertTrue(v in 0f..1f)
    }

    @Test
    fun tileResultMatchesWholeBlockInsideCore() {
        val rnd = Random(3)
        val w = 200; val h = 200
        val y = FloatArray(w * h) { i -> ((i % w) / 200f) * 0.6f + 0.2f + rnd.nextGaussian().toFloat() * 0.01f }
        val cb = FloatArray(w * h) { 0.5f + rnd.nextGaussian().toFloat() * 0.005f }
        val cr = FloatArray(w * h) { 0.5f + rnd.nextGaussian().toFloat() * 0.005f }
        val lut = flatLut(0.01f)
        val whole = run(y, cb, cr, w, h, lut, 0.6f)

        val halo = LunaDream26Core.HALO
        val x0 = 48; val x1 = 148; val y0 = 48; val y1 = 148
        val sx = x0 - halo; val sy = y0 - halo
        val bw = (x1 - x0) + 2 * halo; val bh = (y1 - y0) + 2 * halo
        fun crop(src: FloatArray) = FloatArray(bw * bh) { i -> src[(sy + i / bw) * w + (sx + i % bw)] }
        val part = run(crop(y), crop(cb), crop(cr), bw, bh, lut, 0.6f)

        var worst = 0f
        for (yy in y0 until y1) for (xx in x0 until x1) {
            val a = whole[0][yy * w + xx]
            val b = part[0][(yy - sy) * bw + (xx - sx)]
            worst = max(worst, abs(a - b))
        }
        assertTrue("lệch tối đa $worst", worst < 1e-3f)
    }

    @Test
    fun noiseLutRecoversKnownSigma() {
        val rnd = Random(1)
        val size = 512
        val sigma = 0.02f
        val luma = FloatArray(size * size) { 0.5f + rnd.nextGaussian().toFloat() * sigma }
        val stats = LunaDream26Core.NoiseStats()
        stats.addStrip(luma, size, size)
        val lut = LunaDream26Core.buildNoiseLut(stats)
        val est = lut[128]
        assertTrue("ước lượng $est so với $sigma", est in (sigma * 0.75f)..(sigma * 1.25f))
    }
    @Test
    fun hardEdgeDoesNotCreateDarkOrBrightRinging() {
        val w = 96; val h = 96
        val y = FloatArray(w * h) { i -> if (i % w < w / 2) 0.2f else 0.8f }
        val c = FloatArray(w * h) { 0.5f }
        val out = run(y, c.copyOf(), c.copyOf(), w, h, flatLut(0.004f), 0.62f)
        for (v in out[0]) assertTrue("giá trị vượt dải", v in 0f..1f)
        for (yy in 12 until h - 12) {
            for (xx in 4 until 40) assertTrue("vùng tối xuất hiện viền sáng", out[0][yy * w + xx] < 0.205f)
            for (xx in 56 until w - 4) assertTrue("vùng sáng xuất hiện viền tối", out[0][yy * w + xx] > 0.795f)
        }
    }

    @Test
    fun sparseLuminanceBinsKeepNoiseSamplesAligned() {
        val stats = LunaDream26Core.NoiseStats()
        repeat(8) {
            stats.sigmas.add(0.006f)
            stats.lumas.add(0.08f)
            stats.sigmas.add(0.042f)
            stats.lumas.add(0.92f)
        }
        val lut = LunaDream26Core.buildNoiseLut(stats, bins = 8, quantile = 0.5f)
        assertTrue("dải tối phải giữ sigma thấp", lut[20] < 0.012f)
        assertTrue("dải sáng phải giữ sigma cao", lut[235] > 0.032f)
        for (i in 1 until lut.size) {
            assertTrue("noise LUT phải đơn điệu tại $i", lut[i] + 1e-6f >= lut[i - 1])
        }
    }

}
