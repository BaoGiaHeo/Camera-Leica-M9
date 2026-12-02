package com.example.camui

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.net.Uri
import android.provider.MediaStore
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Exercises the real MediaStore -> ImageSink -> EXIF read-back path. The printed case
 * deliberately uses a region larger than 640px so the verifier takes its downsampled
 * BitmapRegionDecoder path (the path that previously compared unlike pixel samples).
 */
@RunWith(AndroidJUnit4::class)
class ImageSinkWatermarkRoundTripTest {
    @Test
    fun printedWatermarkMarkerAndPixelProofSurviveJpegAndMediaStoreRoundTrip() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val resolver = context.contentResolver
        val uri = createPendingImage(context, "watermark-round-trip-on")
        val photo = Bitmap.createBitmap(1024, 512, Bitmap.Config.ARGB_8888)
        val rendered = Bitmap.createBitmap(1024, 612, Bitmap.Config.ARGB_8888)
        try {
            Canvas(photo).apply {
                drawColor(Color.rgb(54, 72, 88))
                val detail = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.rgb(170, 180, 190)
                    strokeWidth = 5f
                }
                drawLine(30f, 40f, 980f, 470f, detail)
            }
            Canvas(rendered).apply {
                drawColor(Color.BLACK)
                drawBitmap(photo, 0f, 0f, null)
                val watermark = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                    strokeWidth = 5f
                    textSize = 32f
                }
                // A high-contrast signature-like mark in the footer ensures many
                // normalized samples detect real rendered pixels.
                drawText("FUJIFILM  X-PRO 3", 40f, 570f, watermark)
                drawLine(20f, 558f, 1000f, 558f, watermark)
            }
            val frame = WatermarkStage.printed(
                uri = uri,
                bitmap = rendered,
                sourceExif = emptyMap(),
                verificationRegion = Rect(0, 512, 1024, 612),
                verificationBackgroundColor = Color.BLACK,
                unwatermarkedBitmap = photo,
                photoContentRegion = Rect(0, 0, 1024, 512)
            )
            val result = ImageSink.write(context, frame)

            assertTrue("ImageSink did not write the final JPEG", result.written)
            assertEquals("FM-WM=1", result.marker)
            assertTrue("Sink did not certify the watermark pixel region", result.watermarkPrinted)
            assertEquals("FM-WM=1", ImageSink.readWatermarkMarker(context, uri))
            assertTrue("Persisted MediaStore JPEG did not pass watermark verification",
                ImageSink.verifyStoredWatermark(context, uri))
        } finally {
            if (!photo.isRecycled) photo.recycle()
            if (!rendered.isRecycled) rendered.recycle()
            resolver.delete(uri, null, null)
        }
    }

    @Test
    fun intentionalWatermarkSkipWritesAndReadsTheZeroMarker() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val resolver = context.contentResolver
        val uri = createPendingImage(context, "watermark-round-trip-off")
        val bitmap = Bitmap.createBitmap(320, 240, Bitmap.Config.ARGB_8888)
        try {
            Canvas(bitmap).drawColor(Color.rgb(70, 80, 90))
            resolver.openOutputStream(uri, "wt")?.use { output ->
                assertTrue(bitmap.compress(Bitmap.CompressFormat.JPEG, 96, output))
            } ?: throw AssertionError("Could not create source JPEG for skip test")

            val skipped = WatermarkStage.intentionallySkipped(
                uri = uri,
                sourceExif = emptyMap(),
                width = bitmap.width,
                height = bitmap.height
            )
            val result = ImageSink.write(context, skipped)

            assertTrue(result.written)
            assertEquals("FM-WM=0", result.marker)
            assertEquals("FM-WM=0", ImageSink.readWatermarkMarker(context, uri))
        } finally {
            if (!bitmap.isRecycled) bitmap.recycle()
            resolver.delete(uri, null, null)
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
        ) { "Could not insert a temporary MediaStore test row" }
    }
}
