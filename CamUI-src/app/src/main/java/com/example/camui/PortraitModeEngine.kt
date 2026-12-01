package com.example.camui

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Rect
import android.net.Uri
import android.os.SystemClock
import android.util.Log
import androidx.camera.core.ImageProxy
import androidx.exifinterface.media.ExifInterface
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.segmentation.subject.SubjectSegmentation
import com.google.mlkit.vision.segmentation.subject.SubjectSegmenter
import com.google.mlkit.vision.segmentation.subject.SubjectSegmenterOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.suspendCancellableCoroutine
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.roundToInt
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

internal data class PortraitPhotoResult(
    val applied: Boolean,
    val reason: String,
    val width: Int = 0,
    val height: Int = 0
)

/**
 * Shared subject segmentation for the live portrait overlay and ordinary JPEG export.
 * Preview analysis is throttled and copies a small YUV frame before returning, so it
 * never keeps CameraX's ImageProxy alive or changes the existing AF/luma analyzer.
 */
internal class PortraitModeEngine(context: Context) : AutoCloseable {
    private val appContext = context.applicationContext
    private val segmenterDelegate = lazy {
        SubjectSegmentation.getClient(
            SubjectSegmenterOptions.Builder()
                .enableForegroundConfidenceMask()
                .build()
        )
    }
    private val segmenter: SubjectSegmenter by segmenterDelegate
    private val busy = AtomicBoolean(false)
    private val lastPreviewStartMs = AtomicLong(0L)
    private val closed = AtomicBoolean(false)
    // Mask copying and preview blur rendering stay off the UI thread.
    private val callbackExecutor: ExecutorService = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "FujiPortraitSegmentation").apply { isDaemon = true }
    }

    fun analyzePreview(
        image: ImageProxy,
        frontCamera: Boolean,
        fStop: Float,
        onOverlay: (Bitmap?) -> Unit
    ) {
        if (closed.get()) return
        val now = SystemClock.elapsedRealtime()
        val previous = lastPreviewStartMs.get()
        if (now - previous < PREVIEW_INTERVAL_MS ||
            !lastPreviewStartMs.compareAndSet(previous, now) ||
            !busy.compareAndSet(false, true)
        ) return

        val previewBitmap = runCatching { imageProxyToPreviewBitmap(image, frontCamera) }
            .onFailure { Log.w(TAG, "Could not create the small portrait preview frame", it) }
            .getOrNull()
        if (previewBitmap == null) {
            busy.set(false)
            onOverlay(null)
            return
        }

        val task = runCatching {
            segmenter.process(InputImage.fromBitmap(previewBitmap, 0))
        }.getOrElse {
            previewBitmap.recycle()
            busy.set(false)
            Log.w(TAG, "Subject segmentation preview request failed", it)
            onOverlay(null)
            return
        }

        task.addOnSuccessListener(callbackExecutor) { result ->
            val overlay = runCatching {
                makeBlurOverlay(
                    previewBitmap,
                    copyMask(
                        requireNotNull(result.foregroundConfidenceMask) {
                            "ML Kit did not return a foreground confidence mask"
                        },
                        previewBitmap.width,
                        previewBitmap.height
                    ),
                    fStop
                )
            }.onFailure {
                Log.w(TAG, "Could not render portrait preview mask", it)
            }.getOrNull()
            onOverlay(overlay)
        }.addOnFailureListener(callbackExecutor) { error ->
            Log.w(TAG, "Subject segmentation preview failed; keeping the original preview", error)
            onOverlay(null)
        }.addOnCompleteListener(callbackExecutor) {
            if (!previewBitmap.isRecycled) previewBitmap.recycle()
            busy.set(false)
        }
    }

    suspend fun applyToPhoto(uri: Uri, fStop: Float): PortraitPhotoResult {
        while (!busy.compareAndSet(false, true)) delay(35L)
        return try {
            withContext(Dispatchers.IO) { applyCapturedJpeg(uri, fStop) }
        } catch (failure: Throwable) {
            Log.e(TAG, "Portrait photo processing failed; original photo is retained", failure)
            PortraitPhotoResult(
                applied = false,
                reason = failure.message?.takeIf { it.isNotBlank() } ?: failure.javaClass.simpleName
            )
        } finally {
            busy.set(false)
        }
    }

    private suspend fun applyCapturedJpeg(uri: Uri, fStop: Float): PortraitPhotoResult {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        appContext.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            ?: return PortraitPhotoResult(false, "Không đọc được ảnh nguồn.")
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            return PortraitPhotoResult(false, "Kích thước JPEG nguồn không hợp lệ.")
        }

        val orientation = appContext.contentResolver.openInputStream(uri)?.use {
            ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
        } ?: ExifInterface.ORIENTATION_NORMAL
        val sourcePixels = bounds.outWidth.toLong() * bounds.outHeight.toLong()
        val runtime = Runtime.getRuntime()
        val heapUsed = runtime.totalMemory() - runtime.freeMemory()
        val heapAvailable = (runtime.maxMemory() - heapUsed).coerceAtLeast(0L)
        val estimatedPeak = sourcePixels * 8L + 80L * 1024L * 1024L
        if (estimatedPeak.toDouble() > heapAvailable.toDouble() * 0.82) {
            return PortraitPhotoResult(
                false,
                "Ảnh quá lớn để tạo hiệu ứng chân dung an toàn trên bộ nhớ hiện tại (" +
                    bounds.outWidth + "×" + bounds.outHeight + "). Ảnh gốc được giữ nguyên."
            )
        }

        var decoded = appContext.contentResolver.openInputStream(uri)?.use { input ->
            BitmapFactory.decodeStream(
                input,
                null,
                BitmapFactory.Options().apply {
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                    inDither = false
                }
            )
        } ?: return PortraitPhotoResult(false, "Giải mã JPEG nguồn thất bại.")
        val upright = normalizeExifOrientation(decoded, orientation)
        if (upright !== decoded) decoded.recycle()
        decoded = upright
        try {
            val maskSize = scaledSize(decoded.width, decoded.height, MAX_MASK_DIMENSION)
            val maskInput = Bitmap.createScaledBitmap(decoded, maskSize.first, maskSize.second, true)
            val maskValues = try {
                awaitForegroundMask(maskInput)
            } finally {
                if (maskInput !== decoded && !maskInput.isRecycled) maskInput.recycle()
            }
            val foregroundCoverage = maskValues.sum() / maskValues.size.coerceAtLeast(1)
            if (!foregroundCoverage.isFinite() || foregroundCoverage < 0.006f) {
                return PortraitPhotoResult(false, "AI chưa phát hiện được chủ thể đủ rõ; ảnh gốc được giữ nguyên.")
            }

            val blurSize = scaledSize(decoded.width, decoded.height, MAX_BLUR_DIMENSION)
            val blurInput = Bitmap.createScaledBitmap(decoded, blurSize.first, blurSize.second, true)
            val blurredPixels = try {
                boxBlur(blurInput, savedPhotoBlurRadius(fStop))
            } finally {
                if (blurInput !== decoded && !blurInput.isRecycled) blurInput.recycle()
            }
            val output = compositeFullResolution(
                source = decoded,
                mask = maskValues,
                maskWidth = maskSize.first,
                maskHeight = maskSize.second,
                blurred = blurredPixels,
                blurredWidth = blurSize.first,
                blurredHeight = blurSize.second
            )
            try {
                publishEditedJpeg(uri, output)
                Log.i(
                    TAG,
                    "PORTRAIT_APPLIED size=" + decoded.width + "x" + decoded.height +
                        " mask=" + maskSize.first + "x" + maskSize.second +
                        " blur=" + blurSize.first + "x" + blurSize.second +
                        " foregroundCoverage=" + foregroundCoverage
                )
                return PortraitPhotoResult(true, "Portrait blur applied", decoded.width, decoded.height)
            } finally {
                output.recycle()
                blurredPixels.fill(0)
            }
        } finally {
            if (!decoded.isRecycled) decoded.recycle()
        }
    }

    private suspend fun awaitForegroundMask(bitmap: Bitmap): FloatArray =
        suspendCancellableCoroutine { continuation ->
            val task = runCatching {
                segmenter.process(InputImage.fromBitmap(bitmap, 0))
            }.getOrElse {
                if (continuation.isActive) continuation.resumeWithException(it)
                return@suspendCancellableCoroutine
            }
            task.addOnSuccessListener(callbackExecutor) { result ->
                runCatching {
                    copyMask(
                        requireNotNull(result.foregroundConfidenceMask) {
                            "ML Kit did not return a foreground confidence mask"
                        },
                        bitmap.width,
                        bitmap.height
                    )
                }.onSuccess { values ->
                    if (continuation.isActive) continuation.resume(values)
                }.onFailure {
                    if (continuation.isActive) continuation.resumeWithException(it)
                }
            }.addOnFailureListener(callbackExecutor) {
                if (continuation.isActive) continuation.resumeWithException(it)
            }
        }

    private fun copyMask(buffer: java.nio.FloatBuffer, width: Int, height: Int): FloatArray {
        val required = width * height
        val values = FloatArray(required)
        val copy = buffer.duplicate()
        require(copy.remaining() >= required) {
            "ML Kit mask size " + copy.remaining() + " is smaller than image " + width + "x" + height
        }
        for (index in values.indices) {
            values[index] = copy.get().takeIf { it.isFinite() }?.coerceIn(0f, 1f) ?: 0f
        }
        return values
    }

    private fun imageProxyToPreviewBitmap(image: ImageProxy, frontCamera: Boolean): Bitmap? {
        if (image.format != android.graphics.ImageFormat.YUV_420_888) return null
        val planes = image.planes
        if (planes.size < 3) return null
        val crop = image.cropRect
        val cropWidth = crop.width()
        val cropHeight = crop.height()
        if (cropWidth <= 0 || cropHeight <= 0) return null
        val requested = scaledSize(cropWidth, cropHeight, PREVIEW_MAX_DIMENSION)
        val outWidth = requested.first
        val outHeight = requested.second
        val yPlane = planes[0]
        val uPlane = planes[1]
        val vPlane = planes[2]
        val yBuffer = yPlane.buffer.duplicate()
        val uBuffer = uPlane.buffer.duplicate()
        val vBuffer = vPlane.buffer.duplicate()
        val yBase = yBuffer.position()
        val uBase = uBuffer.position()
        val vBase = vBuffer.position()
        val pixels = IntArray(outWidth * outHeight)

        for (dy in 0 until outHeight) {
            val sy = crop.top + ((dy + 0.5f) * cropHeight / outHeight).toInt().coerceIn(0, cropHeight - 1)
            for (dx in 0 until outWidth) {
                val sx = crop.left + ((dx + 0.5f) * cropWidth / outWidth).toInt().coerceIn(0, cropWidth - 1)
                val yIndex = yBase + sy * yPlane.rowStride + sx * yPlane.pixelStride
                val uvX = sx / 2
                val uvY = sy / 2
                val uIndex = uBase + uvY * uPlane.rowStride + uvX * uPlane.pixelStride
                val vIndex = vBase + uvY * vPlane.rowStride + uvX * vPlane.pixelStride
                if (yIndex !in yBase until yBuffer.limit() ||
                    uIndex !in uBase until uBuffer.limit() ||
                    vIndex !in vBase until vBuffer.limit()
                ) continue
                val yValue = (yBuffer.get(yIndex).toInt() and 0xFF) - 16
                val uValue = (uBuffer.get(uIndex).toInt() and 0xFF) - 128
                val vValue = (vBuffer.get(vIndex).toInt() and 0xFF) - 128
                val c = yValue.coerceAtLeast(0)
                val red = ((298 * c + 409 * vValue + 128) shr 8).coerceIn(0, 255)
                val green = ((298 * c - 100 * uValue - 208 * vValue + 128) shr 8).coerceIn(0, 255)
                val blue = ((298 * c + 516 * uValue + 128) shr 8).coerceIn(0, 255)
                pixels[dy * outWidth + dx] = Color.rgb(red, green, blue)
            }
        }
        val raw = Bitmap.createBitmap(pixels, outWidth, outHeight, Bitmap.Config.ARGB_8888)
        val transform = Matrix().apply {
            if (image.imageInfo.rotationDegrees != 0) postRotate(image.imageInfo.rotationDegrees.toFloat())
            if (frontCamera) postScale(-1f, 1f)
        }
        if (image.imageInfo.rotationDegrees == 0 && !frontCamera) return raw
        return Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, transform, true)
            .also { if (it !== raw) raw.recycle() }
    }

    private fun makeBlurOverlay(source: Bitmap, mask: FloatArray, fStop: Float): Bitmap {
        val width = source.width
        val height = source.height
        val smallSize = scaledSize(width, height, maxOf(48, maxOf(width, height) / 6))
        val small = Bitmap.createScaledBitmap(source, smallSize.first, smallSize.second, true)
        val blurredSmall = boxBlur(small, previewBlurRadius(fStop))
        if (small !== source && !small.isRecycled) small.recycle()
        val blurredBitmap = Bitmap.createBitmap(blurredSmall, smallSize.first, smallSize.second, Bitmap.Config.ARGB_8888)
        val upscaled = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        Canvas(upscaled).drawBitmap(
            blurredBitmap,
            null,
            Rect(0, 0, width, height),
            Paint(Paint.FILTER_BITMAP_FLAG)
        )
        blurredBitmap.recycle()
        blurredSmall.fill(0)
        val blurredPixels = IntArray(width * height)
        upscaled.getPixels(blurredPixels, 0, width, 0, 0, width, height)
        upscaled.recycle()
        for (index in blurredPixels.indices) {
            val foreground = PortraitModeMath.foregroundOpacity(mask[index])
            val alpha = ((1f - foreground) * 228f).toInt().coerceIn(0, 228)
            blurredPixels[index] = (alpha shl 24) or (blurredPixels[index] and 0x00FFFFFF)
        }
        return Bitmap.createBitmap(blurredPixels, width, height, Bitmap.Config.ARGB_8888)
    }

    private fun previewBlurRadius(fStop: Float): Int =
        blurRadiusForFStop(fStop, PREVIEW_MAX_BLUR_RADIUS, minimumRadius = 0)

    private fun savedPhotoBlurRadius(fStop: Float): Int =
        blurRadiusForFStop(fStop, CAPTURE_MAX_BLUR_RADIUS, minimumRadius = 0)

    private fun blurRadiusForFStop(fStop: Float, maximumRadius: Int, minimumRadius: Int): Int {
        val safeFStop = fStop.takeIf { it.isFinite() }?.coerceIn(0.95f, 16f) ?: 2.8f
        // A lower f-number gives stronger simulated background separation.
        val strength = PortraitModeMath.blurStrengthFromFStop(safeFStop)
        return (minimumRadius + (maximumRadius - minimumRadius) * strength)
            .roundToInt().coerceIn(minimumRadius, maximumRadius)
    }

    private fun boxBlur(bitmap: Bitmap, radius: Int): IntArray {
        val width = bitmap.width
        val height = bitmap.height
        val source = IntArray(width * height)
        bitmap.getPixels(source, 0, width, 0, 0, width, height)
        if (radius <= 0 || width < 2 || height < 2) return source
        val horizontal = IntArray(source.size)
        val output = IntArray(source.size)
        val diameter = radius * 2 + 1

        for (y in 0 until height) {
            var red = 0
            var green = 0
            var blue = 0
            for (offset in -radius..radius) {
                val color = source[y * width + offset.coerceIn(0, width - 1)]
                red += Color.red(color)
                green += Color.green(color)
                blue += Color.blue(color)
            }
            for (x in 0 until width) {
                horizontal[y * width + x] = Color.rgb(red / diameter, green / diameter, blue / diameter)
                val remove = source[y * width + (x - radius).coerceIn(0, width - 1)]
                val add = source[y * width + (x + radius + 1).coerceIn(0, width - 1)]
                red += Color.red(add) - Color.red(remove)
                green += Color.green(add) - Color.green(remove)
                blue += Color.blue(add) - Color.blue(remove)
            }
        }

        for (x in 0 until width) {
            var red = 0
            var green = 0
            var blue = 0
            for (offset in -radius..radius) {
                val color = horizontal[offset.coerceIn(0, height - 1) * width + x]
                red += Color.red(color)
                green += Color.green(color)
                blue += Color.blue(color)
            }
            for (y in 0 until height) {
                output[y * width + x] = Color.rgb(red / diameter, green / diameter, blue / diameter)
                val remove = horizontal[(y - radius).coerceIn(0, height - 1) * width + x]
                val add = horizontal[(y + radius + 1).coerceIn(0, height - 1) * width + x]
                red += Color.red(add) - Color.red(remove)
                green += Color.green(add) - Color.green(remove)
                blue += Color.blue(add) - Color.blue(remove)
            }
        }
        source.fill(0)
        horizontal.fill(0)
        return output
    }

    private fun compositeFullResolution(
        source: Bitmap,
        mask: FloatArray,
        maskWidth: Int,
        maskHeight: Int,
        blurred: IntArray,
        blurredWidth: Int,
        blurredHeight: Int
    ): Bitmap {
        val width = source.width
        val height = source.height
        val output = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val sourceRow = IntArray(width)
        val outputRow = IntArray(width)
        for (y in 0 until height) {
            source.getPixels(sourceRow, 0, width, 0, y, width, 1)
            val normalizedY = if (height <= 1) 0f else y.toFloat() / (height - 1)
            val my = normalizedY * (maskHeight - 1)
            val mY0 = my.toInt().coerceIn(0, maskHeight - 1)
            val mY1 = (mY0 + 1).coerceAtMost(maskHeight - 1)
            val fy = my - mY0
            val by = normalizedY * (blurredHeight - 1)
            val bY0 = by.toInt().coerceIn(0, blurredHeight - 1)
            val bY1 = (bY0 + 1).coerceAtMost(blurredHeight - 1)
            val bFy = by - bY0
            for (x in 0 until width) {
                val normalizedX = if (width <= 1) 0f else x.toFloat() / (width - 1)
                val mx = normalizedX * (maskWidth - 1)
                val mX0 = mx.toInt().coerceIn(0, maskWidth - 1)
                val mX1 = (mX0 + 1).coerceAtMost(maskWidth - 1)
                val fx = mx - mX0
                val top = mask[mY0 * maskWidth + mX0] * (1f - fx) +
                    mask[mY0 * maskWidth + mX1] * fx
                val bottom = mask[mY1 * maskWidth + mX0] * (1f - fx) +
                    mask[mY1 * maskWidth + mX1] * fx
                val confidence = top * (1f - fy) + bottom * fy
                val foreground = PortraitModeMath.foregroundOpacity(confidence)

                val bx = normalizedX * (blurredWidth - 1)
                val bX0 = bx.toInt().coerceIn(0, blurredWidth - 1)
                val bX1 = (bX0 + 1).coerceAtMost(blurredWidth - 1)
                val bFx = bx - bX0
                val blurColor = bilinearColor(
                    blurred[bY0 * blurredWidth + bX0],
                    blurred[bY0 * blurredWidth + bX1],
                    blurred[bY1 * blurredWidth + bX0],
                    blurred[bY1 * blurredWidth + bX1],
                    bFx,
                    bFy
                )
                val sharpColor = sourceRow[x]
                val inverse = 1f - foreground
                outputRow[x] = Color.rgb(
                    (Color.red(sharpColor) * foreground + Color.red(blurColor) * inverse).toInt(),
                    (Color.green(sharpColor) * foreground + Color.green(blurColor) * inverse).toInt(),
                    (Color.blue(sharpColor) * foreground + Color.blue(blurColor) * inverse).toInt()
                )
            }
            output.setPixels(outputRow, 0, width, 0, y, width, 1)
        }
        return output
    }

    private fun bilinearColor(c00: Int, c10: Int, c01: Int, c11: Int, fx: Float, fy: Float): Int {
        fun channel(a: Int, b: Int, c: Int, d: Int, selector: (Int) -> Int): Int {
            val top = selector(a) * (1f - fx) + selector(b) * fx
            val bottom = selector(c) * (1f - fx) + selector(d) * fx
            return (top * (1f - fy) + bottom * fy).toInt().coerceIn(0, 255)
        }
        return Color.rgb(
            channel(c00, c10, c01, c11, Color::red),
            channel(c00, c10, c01, c11, Color::green),
            channel(c00, c10, c01, c11, Color::blue)
        )
    }

    private fun publishEditedJpeg(uri: Uri, bitmap: Bitmap) {
        val resolver = appContext.contentResolver
        val temporary = File.createTempFile("fuji-portrait-", ".jpg", appContext.cacheDir)
        val backup = File.createTempFile("fuji-portrait-original-", ".jpg", appContext.cacheDir)
        try {
            FileOutputStream(temporary).use { output ->
                check(bitmap.compress(Bitmap.CompressFormat.JPEG, 96, output)) {
                    "Portrait JPEG encoding failed"
                }
                output.flush()
                output.fd.sync()
            }
            copyExif(uri, temporary, bitmap.width, bitmap.height)
            resolver.openInputStream(uri)?.use { input ->
                backup.outputStream().use { output -> input.copyTo(output) }
            } ?: error("Could not stage the original JPEG for rollback")
            try {
                resolver.openOutputStream(uri, "wt")?.use { output ->
                    temporary.inputStream().use { input -> input.copyTo(output) }
                    output.flush()
                } ?: error("Could not publish the portrait JPEG")
            } catch (writeFailure: Throwable) {
                runCatching {
                    resolver.openOutputStream(uri, "wt")?.use { output ->
                        backup.inputStream().use { input -> input.copyTo(output) }
                        output.flush()
                    }
                }.onFailure { Log.e(TAG, "Could not restore original JPEG after publish failure", it) }
                throw writeFailure
            }
            if (uri.authority == android.provider.MediaStore.AUTHORITY) {
                runCatching {
                    resolver.update(
                        uri,
                        ContentValues().apply {
                            put(android.provider.MediaStore.Images.Media.WIDTH, bitmap.width)
                            put(android.provider.MediaStore.Images.Media.HEIGHT, bitmap.height)
                        },
                        null,
                        null
                    )
                }
            }
        } finally {
            temporary.delete()
            backup.delete()
        }
    }

    private fun copyExif(sourceUri: Uri, targetFile: File, width: Int, height: Int) {
        val original = appContext.contentResolver.openInputStream(sourceUri)?.use { ExifInterface(it) }
            ?: error("Could not read original EXIF")
        val target = ExifInterface(targetFile.absolutePath)
        val tags = arrayOf(
            "DateTime", "DateTimeOriginal", "DateTimeDigitized", "Make", "Model",
            "LensModel", "FocalLength", "FNumber", "ApertureValue", "ExposureTime",
            "ISOSpeedRatings", "PhotographicSensitivity", "Flash", "WhiteBalance",
            "GPSLatitude", "GPSLatitudeRef", "GPSLongitude", "GPSLongitudeRef",
            "GPSAltitude", "GPSAltitudeRef", "GPSTimeStamp", "GPSDateStamp", "UserComment"
        )
        for (tag in tags) original.getAttribute(tag)?.let { target.setAttribute(tag, it) }
        val description = original.getAttribute(ExifInterface.TAG_IMAGE_DESCRIPTION).orEmpty()
            .lineSequence()
            .filterNot { it.startsWith("FM-WM-RECT=") || it.startsWith("FM-WM-PHOTO-RECT=") }
            .joinToString("\n")
        if (description.isNotBlank()) target.setAttribute(ExifInterface.TAG_IMAGE_DESCRIPTION, description)
        target.setAttribute(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL.toString())
        target.setAttribute(ExifInterface.TAG_PIXEL_X_DIMENSION, width.toString())
        target.setAttribute(ExifInterface.TAG_PIXEL_Y_DIMENSION, height.toString())
        target.setAttribute(ExifInterface.TAG_IMAGE_WIDTH, width.toString())
        target.setAttribute(ExifInterface.TAG_IMAGE_LENGTH, height.toString())
        target.saveAttributes()
    }

    private fun normalizeExifOrientation(source: Bitmap, orientation: Int): Bitmap {
        if (orientation == ExifInterface.ORIENTATION_NORMAL || orientation == ExifInterface.ORIENTATION_UNDEFINED) {
            return source
        }
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.setScale(-1f, 1f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.setRotate(180f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> {
                matrix.setRotate(180f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.setRotate(90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.setRotate(90f)
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.setRotate(-90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.setRotate(-90f)
            else -> return source
        }
        return Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
    }

    private fun scaledSize(width: Int, height: Int, maxDimension: Int): Pair<Int, Int> {
        val scale = minOf(1f, maxDimension.toFloat() / maxOf(width, height).coerceAtLeast(1))
        return (width * scale).toInt().coerceAtLeast(1) to (height * scale).toInt().coerceAtLeast(1)
    }

    private companion object {
        const val TAG = "FUJI_PORTRAIT"
        const val PREVIEW_INTERVAL_MS = 300L
        const val PREVIEW_MAX_DIMENSION = 384
        const val MAX_MASK_DIMENSION = 640
        const val MAX_BLUR_DIMENSION = 768
        const val PREVIEW_MAX_BLUR_RADIUS = 8
        const val CAPTURE_MAX_BLUR_RADIUS = 18
    }

    override fun close() {
        if (!closed.compareAndSet(false, true)) return
        if (segmenterDelegate.isInitialized()) {
            runCatching { segmenter.close() }.onFailure {
                Log.w(TAG, "Could not close the subject segmenter cleanly", it)
            }
        }
        callbackExecutor.shutdownNow()
    }
}

internal object PortraitModeMath {
    private const val MIN_F_STOP = 0.95f
    private const val MAX_F_STOP = 16f
    private const val DEFAULT_F_STOP = 2.8f

    fun fStopFromSliderFraction(fraction: Float): Float {
        val normalized = fraction.takeIf { it.isFinite() }?.coerceIn(0f, 1f) ?: 0f
        if (normalized <= 0f) return MIN_F_STOP
        if (normalized >= 1f) return MAX_F_STOP
        // Log spacing follows photographic stop progression across the full range.
        val value = MIN_F_STOP.toDouble() * exp(
            ln(MAX_F_STOP.toDouble() / MIN_F_STOP.toDouble()) * normalized.toDouble()
        )
        return (value * 10.0).roundToInt() / 10f
    }

    fun sliderFractionFromFStop(fStop: Float): Float {
        val safe = fStop.takeIf { it.isFinite() }?.coerceIn(MIN_F_STOP, MAX_F_STOP)
            ?: DEFAULT_F_STOP
        return (
            ln(safe.toDouble() / MIN_F_STOP.toDouble()) /
                ln(MAX_F_STOP.toDouble() / MIN_F_STOP.toDouble())
            ).toFloat().coerceIn(0f, 1f)
    }

    fun blurStrengthFromFStop(fStop: Float): Float =
        1f - sliderFractionFromFStop(fStop)

    fun formatFStop(fStop: Float): String {
        val safe = fStop.takeIf { it.isFinite() }?.coerceIn(MIN_F_STOP, MAX_F_STOP)
            ?: DEFAULT_F_STOP
        val number = if (safe <= MIN_F_STOP + 0.001f) {
            "0.95"
        } else {
            String.format(java.util.Locale.US, "%.1f", safe)
        }
        return "F/$number"
    }

    fun foregroundOpacity(confidence: Float): Float {
        val value = confidence.takeIf { it.isFinite() }?.coerceIn(0f, 1f) ?: 0f
        val t = ((value - 0.30f) / 0.46f).coerceIn(0f, 1f)
        return t * t * (3f - 2f * t)
    }

    fun isCaptureEligible(
        requested: Boolean,
        raw: Boolean,
        ultraHdr: Boolean,
        livePhoto: Boolean,
        burst: Boolean,
        bracketing: Boolean,
        lunaDream: Boolean,
        nightShot: Boolean
    ): Boolean = requested && !raw && !ultraHdr && !livePhoto && !burst &&
        !bracketing && !lunaDream && !nightShot
}
