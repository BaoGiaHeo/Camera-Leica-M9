package com.example.camui

import android.content.Context
import android.os.Build
import android.view.View
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DigitalZoomPreviewEffectTest {
    @Test
    fun api33To36UsesAgslLanczosForDigitalPreviewAndKeepsViewBoundsScaleNeutral() {
        assumeTrue("AGSL preview zoom is enabled on Android 13–16", Build.VERSION.SDK_INT in 33..36)
        val context = ApplicationProvider.getApplicationContext<Context>()
        val preview = View(context).apply { layout(0, 0, 640, 360) }
        val renderer = DigitalZoomPreviewEffect()

        val mode = renderer.apply(preview, 2f)

        assertEquals("AGSL_GPU_UNIFORM", mode)
        assertEquals(1f, preview.scaleX, 0.0001f)
        assertEquals(1f, preview.scaleY, 0.0001f)
        assertTrue("Preview view bounds should remain the original LCD bounds", preview.width == 640 && preview.height == 360)

        // Multiple zoom frames must update the existing shader uniform, not scale the
        // PreviewView or change the camera/overlay coordinate rectangle.
        renderer.updateCropScale(preview, 2.5f)
        renderer.updateCropScale(preview, 3f)
        assertEquals(1f, preview.scaleX, 0.0001f)
        assertEquals(1f, preview.scaleY, 0.0001f)
        assertTrue("Repeated zoom updates must preserve LCD bounds", preview.width == 640 && preview.height == 360)

        renderer.updateCropScale(preview, 1f)
        assertEquals(1f, preview.scaleX, 0.0001f)
        assertEquals(1f, preview.scaleY, 0.0001f)

        renderer.clear(preview)
        assertEquals(1f, preview.scaleX, 0.0001f)
        assertEquals(1f, preview.scaleY, 0.0001f)
    }

    @Test
    fun android17UsesViewScaleFallbackForCameraPreviewZoom() {
        assumeTrue("This regression guard applies to Android 17 / API 37+", Build.VERSION.SDK_INT >= 37)
        val context = ApplicationProvider.getApplicationContext<Context>()
        val preview = View(context).apply { layout(0, 0, 640, 360) }
        val renderer = DigitalZoomPreviewEffect()

        assertEquals("VIEW_SCALE_FALLBACK", renderer.apply(preview, 2f))
        assertEquals(2f, preview.scaleX, 0.0001f)
        assertEquals(2f, preview.scaleY, 0.0001f)
        renderer.updateCropScale(preview, 2.5f)
        assertEquals(2.5f, preview.scaleX, 0.0001f)
        assertEquals(2.5f, preview.scaleY, 0.0001f)
        renderer.updateCropScale(preview, 1f)
        assertEquals(1f, preview.scaleX, 0.0001f)
        assertEquals(1f, preview.scaleY, 0.0001f)
        renderer.clear(preview)
    }

    @Test
    fun oneTimesZoomRemovesThePreviewCropEffect() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val preview = View(context).apply { layout(0, 0, 640, 360) }
        val renderer = DigitalZoomPreviewEffect()

        assertEquals("NONE", renderer.apply(preview, 1f))
        assertEquals(1f, preview.scaleX, 0.0001f)
        assertEquals(1f, preview.scaleY, 0.0001f)
        renderer.clear(preview)
    }

    @Test
    fun api33To36KeepsEffectThroughInvalidReadingsAndTransientOneTimes() {
        assumeTrue("AGSL preview zoom is enabled on Android 13–16", Build.VERSION.SDK_INT in 33..36)
        val context = ApplicationProvider.getApplicationContext<Context>()
        val preview = View(context).apply { layout(0, 0, 640, 360) }
        val renderer = DigitalZoomPreviewEffect()
        assertEquals("AGSL_GPU_UNIFORM", renderer.apply(preview, 2f))
        assertNotNull(renderer.currentRenderEffect())
        renderer.updateCropScale(preview, Float.NaN)
        assertEquals("AGSL_GPU_UNIFORM", renderer.apply(preview, Float.NaN))
        assertNotNull(renderer.currentRenderEffect())
        assertEquals("NONE", renderer.apply(preview, 1f))
        assertNotNull(renderer.currentRenderEffect())
        assertEquals("AGSL_GPU_UNIFORM", renderer.apply(preview, 1.5f))
        assertNotNull(renderer.currentRenderEffect())
        renderer.clear(preview)
        assertNull(renderer.currentRenderEffect())
    }
}
