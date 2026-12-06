package com.example.camui

import android.graphics.Bitmap
import android.graphics.Color
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * End-to-end smoke test for the bundled lunanova.onnx file.
 *
 * This exercises the real ONNX Runtime session, tensor input/output handling,
 * and the processor's tile path on an Android runtime. It intentionally uses a
 * single 256x256 tile so it validates inference without allocating a large photo.
 */
@RunWith(AndroidJUnit4::class)
class LunaNovaAiRuntimeSmokeTest {

    @Test
    fun bundledOnnxModelLoadsAndProcessesOneTile() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val modelBytes = context.assets.open("lunanova.onnx").use { it.readBytes() }
        assertTrue("lunanova.onnx must be present in APK assets", modelBytes.isNotEmpty())
        assertEquals("Unexpected bundled ONNX size", 445475, modelBytes.size)

        val input = Bitmap.createBitmap(256, 256, Bitmap.Config.ARGB_8888).apply {
            eraseColor(Color.rgb(128, 128, 128))
        }
        var output: Bitmap? = null

        try {
            val backend = LunaNovaAiRuntime.warmUp(context)
            assertTrue("ONNX Runtime backend was not selected", backend.isNotBlank())

            output = LunaNovaAiRuntime.enhance(
                context = context,
                input = input,
                recycleInput = false
            )

            assertNotNull("ONNX inference returned no output bitmap", output)
            assertEquals(256, output!!.width)
            assertEquals(256, output!!.height)
            assertTrue("ONNX result bitmap was unexpectedly recycled", !output!!.isRecycled)
        } finally {
            output?.takeIf { !it.isRecycled }?.recycle()
            if (!input.isRecycled) input.recycle()
            LunaNovaAiRuntime.close()
        }
    }
}
