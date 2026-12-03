package com.example.camui

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.net.Uri
import android.provider.MediaStore
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Runs the common post-capture finalizer for both LunaDream mode preferences.
 * This deliberately isolates the shared crop/look/watermark/ImageSink boundary:
 * the proprietary capture fusion and HQ/Luna-UP resamplers are covered separately
 * by geometry/policy tests and are not replaced by a synthetic camera capture here.
 */
@RunWith(AndroidJUnit4::class)
class LunaDreamFinalExportMatrixTest {
    @Test
    fun sharedFinalizerHandlesBothModelsWatermarkStatesFiltersAndSelectedFrames() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val resolver = context.contentResolver
        val prefs = context.getSharedPreferences("fujifilm_settings", Context.MODE_PRIVATE)
        val originalPreferences = prefs.all.toMap()
        val source = Bitmap.createBitmap(800, 600, Bitmap.Config.ARGB_8888)

        Canvas(source).apply {
            drawColor(Color.rgb(44, 58, 76))
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(220, 178, 118)
                strokeWidth = 8f
            }
            drawLine(24f, 36f, 760f, 550f, paint)
            paint.color = Color.rgb(98, 190, 174)
            drawCircle(240f, 210f, 78f, paint)
            paint.color = Color.WHITE
            paint.textSize = 38f
            drawText("FUJI MATRIX", 330f, 130f, paint)
        }

        val modes = listOf(
            "luna10" to Tuning.LUNA_DREAM_10_MAX_OUTPUT_PIXELS,
            "luna20" to Tuning.LUNA_DREAM_20_MAX_OUTPUT_PIXELS
        )
        val selectedFrames = listOf(
            "landscape-4x3" to (3f / 4f),
            "portrait-3x4" to (4f / 3f),
            "square-1x1" to 1f
        )
        val filters = listOf("None", "Classic Chrome")

        try {
            modes.forEach { (mode, expectedTargetPixels) ->
                assertEquals(expectedTargetPixels, lunaDreamOutputTarget(mode)?.targetPixels)
                selectedFrames.forEach { (frameName, heightOverWidth) ->
                    listOf(false, true).forEach { watermarkEnabled ->
                        filters.forEach { filter ->
                            val caseName = "$mode-$frameName-wm-$watermarkEnabled-filter-$filter"
                            val savedPreferences = prefs.edit()
                                .putBoolean(WatermarkPreferences.KEY_ENABLED, watermarkEnabled)
                                .putString("selected_filter", filter)
                                .putString("lunadream_mode", mode)
                                .putString("nightshot_mode", "off")
                                .putBoolean("nightshot_tone_pad_enabled", false)
                                .putString("camera_mode", "Pro")
                                .putString("watermark_template", "bar")
                                .putString("watermark_style", "White")
                                .putBoolean("watermark_appearance_mapping_v1", true)
                                .putBoolean("watermark_invert", false)
                                .putInt("watermark_size_step", 0)
                                .putString("watermark_save_mode", "watermarked")
                                .putString("watermark_brand", "fujifilm")
                                .putString("watermark_custom_model", "TEST CAMERA")
                                .putBoolean("watermark_location_enabled", false)
                                .putBoolean("watermark_field_location", false)
                                .putBoolean("watermark_field_name", true)
                                .putBoolean("watermark_field_lens", true)
                                .putBoolean("watermark_field_focal", true)
                                .putBoolean("watermark_field_aperture", true)
                                .putBoolean("watermark_field_shutter", true)
                                .putBoolean("watermark_field_iso", true)
                                .putBoolean("watermark_field_date", true)
                                .putBoolean("watermark_field_clock", false)
                                .putBoolean("watermark_field_filter", true)
                                .commit()
                            assertTrue("Could not set preferences for $caseName", savedPreferences)

                            val uri = createPendingImage(context, caseName)
                            try {
                                resolver.openOutputStream(uri, "wt")?.use { output ->
                                    assertTrue("Could not encode source JPEG for $caseName",
                                        source.compress(Bitmap.CompressFormat.JPEG, 96, output))
                                } ?: throw AssertionError("Could not open source JPEG destination for $caseName")

                                val cropped = PhotoOutputResolution.applyAspectRatio(
                                    context = context,
                                    uri = uri,
                                    targetHeightOverWidth = heightOverWidth
                                )
                                assertNotNull("Selected frame crop failed for $caseName", cropped)

                                var filterCommitted = false
                                val finalized = WatermarkFinalizer.ensure(
                                    context = context,
                                    uri = uri,
                                    focal = "24 mm",
                                    aperture = "f/1.8",
                                    shutter = "1/125 s",
                                    iso = "200",
                                    captureTimestampMillis = System.currentTimeMillis(),
                                    onFilterCommitted = { applied -> filterCommitted = applied }
                                )
                                assertTrue("Common finalizer failed for $caseName", finalized)
                                if (!filter.equals("None", ignoreCase = true)) {
                                    assertTrue("Selected filter pixels were not committed for $caseName",
                                        filterCommitted)
                                }

                                val expectedMarker = if (watermarkEnabled) "FM-WM=1" else "FM-WM=0"
                                assertEquals("Marker mismatch for $caseName",
                                    expectedMarker, ImageSink.readWatermarkMarker(context, uri))
                                if (watermarkEnabled) {
                                    assertTrue("Pixel watermark proof failed for $caseName",
                                        ImageSink.verifyStoredWatermark(context, uri))
                                    val photoContentPixelsBeforeMetadata = PhotoOutputResolution
                                        .readWatermarkedPhotoContentPixels(context, uri)
                                    assertNotNull("Photo-content rectangle missing for $caseName",
                                        photoContentPixelsBeforeMetadata)
                                    assertTrue(
                                        "Upright metadata finalization failed for $caseName",
                                        finalizeCapturedImageMetadata(context, uri)
                                    )
                                    assertEquals(
                                        "Photo-content proof changed after metadata finalization for $caseName",
                                        photoContentPixelsBeforeMetadata,
                                        PhotoOutputResolution.readWatermarkedPhotoContentPixels(context, uri)
                                    )
                                }
                            } finally {
                                resolver.delete(uri, null, null)
                            }
                        }
                    }
                }
            }
        } finally {
            if (!source.isRecycled) source.recycle()
            restorePreferences(prefs, originalPreferences)
        }
    }

    @Test
    fun ordinaryProModeStillPrintsAndVerifiesWatermark() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val resolver = context.contentResolver
        val prefs = context.getSharedPreferences("fujifilm_settings", Context.MODE_PRIVATE)
        val originalPreferences = prefs.all.toMap()
        val source = Bitmap.createBitmap(640, 480, Bitmap.Config.ARGB_8888)
        val uri = createPendingImage(context, "ordinary-pro-watermark")
        try {
            Canvas(source).apply {
                drawColor(Color.rgb(52, 64, 78))
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                    textSize = 42f
                }
                drawText("STANDARD PRO", 42f, 210f, paint)
                paint.color = Color.rgb(202, 150, 92)
                paint.strokeWidth = 7f
                drawLine(28f, 35f, 600f, 450f, paint)
            }
            assertTrue(prefs.edit()
                .putBoolean(WatermarkPreferences.KEY_ENABLED, true)
                .putString("lunadream_mode", "off")
                .putString("nightshot_mode", "off")
                .putString("camera_mode", "Pro")
                .putString("selected_filter", "None")
                .putString("watermark_template", "bar")
                .putString("watermark_style", "White")
                .putBoolean("watermark_appearance_mapping_v1", true)
                .putBoolean("watermark_invert", false)
                .putInt("watermark_size_step", 0)
                .putString("watermark_save_mode", "watermarked")
                .putString("watermark_brand", "fujifilm")
                .putString("watermark_custom_model", "TEST CAMERA")
                .putBoolean("watermark_location_enabled", false)
                .putBoolean("watermark_field_location", false)
                .putBoolean("watermark_field_name", true)
                .putBoolean("watermark_field_lens", true)
                .putBoolean("watermark_field_focal", true)
                .putBoolean("watermark_field_aperture", true)
                .putBoolean("watermark_field_shutter", true)
                .putBoolean("watermark_field_iso", true)
                .putBoolean("watermark_field_date", true)
                .putBoolean("watermark_field_clock", false)
                .putBoolean("watermark_field_filter", true)
                .commit())
            resolver.openOutputStream(uri, "wt")?.use { output ->
                assertTrue(source.compress(Bitmap.CompressFormat.JPEG, 96, output))
            } ?: throw AssertionError("Could not open standard Pro JPEG destination")

            assertTrue(
                "Standard Pro finalizer failed",
                WatermarkFinalizer.ensure(
                    context, uri, "24 mm", "f/1.8", "1/125 s", "200",
                    captureTimestampMillis = System.currentTimeMillis()
                )
            )
            assertEquals("FM-WM=1", ImageSink.readWatermarkMarker(context, uri))
            assertTrue(ImageSink.verifyStoredWatermark(context, uri))
        } finally {
            if (!source.isRecycled) source.recycle()
            resolver.delete(uri, null, null)
            restorePreferences(prefs, originalPreferences)
        }
    }

    private fun createPendingImage(context: Context, name: String): Uri {
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, "$name.jpg")
            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
            put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/FujifilmMode/Test")
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }
        return requireNotNull(
            context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
        ) { "Could not insert temporary MediaStore image $name" }
    }

    private fun restorePreferences(
        preferences: android.content.SharedPreferences,
        snapshot: Map<String, *>
    ) {
        val editor = preferences.edit().clear()
        snapshot.forEach { (key, value) ->
            when (value) {
                is Boolean -> editor.putBoolean(key, value)
                is String -> editor.putString(key, value)
                is Int -> editor.putInt(key, value)
                is Long -> editor.putLong(key, value)
                is Float -> editor.putFloat(key, value)
                is Set<*> -> editor.putStringSet(key, value.filterIsInstance<String>().toSet())
            }
        }
        check(editor.commit()) { "Could not restore test SharedPreferences" }
    }
}
