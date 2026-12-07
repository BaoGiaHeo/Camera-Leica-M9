package com.example.camui

import android.graphics.Bitmap
import android.graphics.Color
import android.os.SystemClock
import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.luna.nova.LunaNova
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Repeatable stage benchmarks on an Android runtime.
 *
 * These tests deliberately use synthetic images and do not claim to benchmark a
 * physical camera sensor. They verify the native 8-frame entry point, tiled ONNX
 * inference, and the exact high-ISO classic finishing function used by capture.
 * Timings are emitted as FUJI_PIPELINE_BENCHMARK log records for CI artifacts.
 */
@RunWith(AndroidJUnit4::class)
class LunaNovaPipelineBenchmarkTest {

    @Test
    fun nativeFusionAcceptsEightFramesAndReportsTiming() {
        val width = 512
        val height = 512
        val y = ByteBuffer.allocateDirect(width * height).order(ByteOrder.nativeOrder())
        val chromaSize = (width / 2) * (height / 2)
        val u = ByteBuffer.allocateDirect(chromaSize).order(ByteOrder.nativeOrder())
        val v = ByteBuffer.allocateDirect(chromaSize).order(ByteOrder.nativeOrder())

        for (row in 0 until height) {
            for (column in 0 until width) {
                val checker = if (((column / 16) + (row / 16)) % 2 == 0) 76 else 184
                val texture = (column * 3 + row * 5) % 9
                y.put((checker + texture).toByte())
            }
        }
        repeat(chromaSize) {
            u.put(128.toByte())
            v.put(128.toByte())
        }
        y.flip()
        u.flip()
        v.flip()

        var session = 0L
        var output: Bitmap? = null
        val totalStartedAt = SystemClock.elapsedRealtime()
        var ingestMs = 0L
        var finishMs = 0L
        try {
            session = LunaNova.nativeCreate(4, 2)
            assertTrue("Native Luna Nova session did not initialize", session != 0L)

            val ingestStartedAt = SystemClock.elapsedRealtime()
            repeat(8) { frameIndex ->
                y.position(0)
                u.position(0)
                v.position(0)
                val code = LunaNova.nativeAddFrame(
                    session,
                    y,
                    width,
                    u,
                    v,
                    width / 2,
                    1,
                    width,
                    height
                )
                assertEquals("Native engine rejected synthetic frame ${frameIndex + 1}", 0, code)
            }
            ingestMs = SystemClock.elapsedRealtime() - ingestStartedAt

            output = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val finishStartedAt = SystemClock.elapsedRealtime()
            val finishCode = LunaNova.nativeFinish(session, output!!, 0)
            finishMs = SystemClock.elapsedRealtime() - finishStartedAt
            assertEquals("Native 8-frame fusion did not finish", 0, finishCode)
            assertEquals(width, output!!.width)
            assertEquals(height, output!!.height)

            Log.i(
                "FUJI_PIPELINE_BENCHMARK",
                "stage=native_fusion frames=8 source=${width}x${height} " +
                    "ingestMs=$ingestMs finishMs=$finishMs " +
                    "totalMs=${SystemClock.elapsedRealtime() - totalStartedAt}"
            )
        } finally {
            output?.takeIf { !it.isRecycled }?.recycle()
            if (session != 0L) runCatching { LunaNova.nativeDestroy(session) }
        }
    }

    @Test
    fun onnxProcessesMultipleTilesAndReportsTiming() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val modelBytes = context.assets.open("lunanova.onnx").use { it.readBytes() }
        assertEquals("Unexpected bundled ONNX model size", 445475, modelBytes.size)

        val width = 512
        val height = 512
        val input = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val pixels = IntArray(width * height)
        for (row in 0 until height) {
            for (column in 0 until width) {
                val base = if (((column / 12) + (row / 12)) % 2 == 0) 72 else 168
                val noise = ((column * 13 + row * 7) % 17) - 8
                val value = (base + noise).coerceIn(0, 255)
                pixels[row * width + column] = Color.rgb(value, value, value)
            }
        }
        input.setPixels(pixels, 0, width, 0, 0, width, height)

        var output: Bitmap? = null
        try {
            val warmupStartedAt = SystemClock.elapsedRealtime()
            val backend = kotlinx.coroutines.runBlocking { LunaNovaAiRuntime.warmUp(context) }
            val warmupMs = SystemClock.elapsedRealtime() - warmupStartedAt
            assertTrue("ONNX backend was not selected", backend.isNotBlank())

            val inferenceStartedAt = SystemClock.elapsedRealtime()
            output = kotlinx.coroutines.runBlocking {
                LunaNovaAiRuntime.enhance(context, input, recycleInput = false)
            }
            val inferenceMs = SystemClock.elapsedRealtime() - inferenceStartedAt

            assertNotNull("ONNX inference returned no image", output)
            assertEquals(width, output!!.width)
            assertEquals(height, output!!.height)
            Log.i(
                "FUJI_PIPELINE_BENCHMARK",
                "stage=onnx model=lunanova.onnx backend=$backend source=${width}x${height} " +
                    "warmupMs=$warmupMs inferenceMs=$inferenceMs"
            )
        } finally {
            output?.takeIf { !it.isRecycled }?.recycle()
            if (!input.isRecycled) input.recycle()
            LunaNovaAiRuntime.close()
        }
    }

    @Test
    fun highIsoClassicFinishRunsAndReportsTiming() {
        val width = 512
        val height = 512
        val input = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val pixels = IntArray(width * height)
        for (row in 0 until height) {
            for (column in 0 until width) {
                val checker = if (((column / 8) + (row / 8)) % 2 == 0) 68 else 156
                val noise = ((column * 31 + row * 17) % 19) - 9
                val value = (checker + noise).coerceIn(0, 255)
                val red = (value + ((column % 7) - 3)).coerceIn(0, 255)
                val blue = (value + ((row % 9) - 4)).coerceIn(0, 255)
                pixels[row * width + column] = Color.rgb(red, value, blue)
            }
        }
        input.setPixels(pixels, 0, width, 0, 0, width, height)

        var output: Bitmap? = null
        val startedAt = SystemClock.elapsedRealtime()
        try {
            output = LunaNovaCaptureProcessor.applyClassicFinish(
                input = input,
                iso = 800,
                workerCount = 4
            )
            assertNotNull("Classic finish returned no bitmap", output)
            assertNotSame(
                "High-ISO classic finish must not silently return the unprocessed ONNX input",
                input,
                output
            )
            assertEquals(width, output!!.width)
            assertEquals(height, output!!.height)

            Log.i(
                "FUJI_PIPELINE_BENCHMARK",
                "stage=classic_finish iso=800 workers=4 source=${width}x${height} " +
                    "elapsedMs=${SystemClock.elapsedRealtime() - startedAt} result=applied"
            )
        } finally {
            output?.takeIf { !it.isRecycled }?.recycle()
            if (!input.isRecycled) input.recycle()
        }
    }
}
