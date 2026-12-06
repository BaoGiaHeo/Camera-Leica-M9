package com.example.camui

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.net.Uri
import android.os.SystemClock
import android.provider.MediaStore
import android.util.Log
import androidx.exifinterface.media.ExifInterface
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * High-resolution model output may start only after the merged working JPEG has passed
 * the selected look/watermark preflight. A missing proof is a hard stop, never a reason
 * to continue with an unverified tile source.
 */
internal fun shouldProceedWithTileExport(
    tilePreflightRequired: Boolean,
    preflightVerified: Boolean
): Boolean = !tilePreflightRequired || preflightVerified

internal data class NativeTileStageDurations(
    val resamplingMs: Long,
    val jpegEncodingMs: Long
)

internal fun parseNativeTileStageDurations(result: String?): NativeTileStageDurations? {
    val value = result ?: return null
    val match = Regex("TILE_TIMING;nangMs=(\\d+);jpegMs=(\\d+)").matchEntire(value)
        ?: return null
    val resampling = match.groupValues[1].toLongOrNull() ?: return null
    val encoding = match.groupValues[2].toLongOrNull() ?: return null
    return NativeTileStageDurations(resampling, encoding)
}

data class PhotoOutputResult(
    val width: Int,
    val height: Int,
    val requestedPixels: Long,
    /** Total pixels in the saved JPEG canvas, including any watermark frame/footer. */
    val actualPixels: Long,
    /** Pixels occupied by the original photograph, excluding watermark-added canvas area. */
    val photoContentPixels: Long = actualPixels
) {
    // The model target applies to photographed content, not the decorative watermark canvas.
    val reachedRequestedSize: Boolean get() =
        photoContentPixels >= requestedPixels * 990L / 1000L
}

/**
 * PhotoOutput output sizing preserves the source frame ratio. PhotoOutput 2.0 requires its
 * configured 108MP target to fit the available safe heap; it fails rather than silently
 * saving a smaller file. Resampling sets pixel dimensions; it does not create optical detail.
 */
/**
 * Returns the largest output target that can fit in the currently available RGB_565
 * heap budget. The 10% margin protects encoder and MediaStore allocations.
 */
internal fun adaptivePhotoOutputTargetPixels(
    requestedPixels: Long,
    usableHeapBytes: Long,
    minimumPixels: Long
): Long? {
    if (requestedPixels <= 0L || usableHeapBytes <= 0L || minimumPixels <= 0L) return null
    val safeBytes = (usableHeapBytes.toDouble() * 0.90).toLong()
    val safePixels = (safeBytes / 2L).coerceAtMost(requestedPixels)
    return safePixels.takeIf { it >= minimumPixels }
}

internal fun isWithinRequestedPixelTolerance(
    actualPixels: Long,
    requestedPixels: Long,
    tolerancePercent: Int = 1
): Boolean {
    if (actualPixels <= 0L || requestedPixels <= 0L || tolerancePercent !in 0..10) return false
    val floorPixels = requestedPixels * (100L - tolerancePercent) / 100L
    val ceilingPixels = requestedPixels * (100L + tolerancePercent) / 100L
    return actualPixels in floorPixels..ceilingPixels
}
internal fun adaptiveJpegTileEncodeBudgetMs(targetPixels: Long): Long {
    val safePixels = targetPixels.coerceAtLeast(1L)
    val estimatedMs = ((safePixels + 1_799_999L) / 1_800_000L) * 1_000L
    return estimatedMs.coerceIn(30_000L, 120_000L)
}

/**
 * The selected PhotoOutput megapixel target belongs to the photo itself. If a watermark
 * added a border/footer before tile encoding, calculate the larger whole-canvas target
 * needed to preserve that exact photo-pixel budget after uniform resampling.
 */
internal fun watermarkCanvasTargetPixels(
    requestedPhotoPixels: Long,
    sourceCanvasPixels: Long,
    sourcePhotoPixels: Long
): Long? {
    if (requestedPhotoPixels <= 0L || sourceCanvasPixels <= 0L ||
        sourcePhotoPixels <= 0L || sourcePhotoPixels > sourceCanvasPixels
    ) return null
    val scaled = kotlin.math.ceil(
        requestedPhotoPixels.toDouble() * sourceCanvasPixels.toDouble() / sourcePhotoPixels.toDouble()
    )
    if (!scaled.isFinite() || scaled > Long.MAX_VALUE.toDouble()) return null
    return scaled.toLong().coerceAtLeast(requestedPhotoPixels)
}

object PhotoOutputResolution {
    private const val TAG = "FUJI_PHOTO_OUTPUT"
    private const val MIN_OUTPUT_PIXELS = 4L
    private const val MAX_TILE_CANVAS_PIXELS = 400_000_000L
    private const val RESERVED_HEAP_BYTES = 64L * 1024L * 1024L

    /**
     * Returns the persisted photo-content area in pixels when a watermark rectangle is
     * present. A null result means the JPEG has no photo/canvas marker and its full area
     * remains the effective image area.
     */
    fun readWatermarkedPhotoContentPixels(context: Context, uri: Uri): Long? = runCatching {
        // Read EXIF and image bounds through separate, short-lived handles. Some MediaStore
        // providers behave inconsistently when a file descriptor and input stream are held
        // open at the same time for the same row.
        val description = context.contentResolver.openFileDescriptor(uri, "r")?.use { descriptor ->
            ExifInterface(descriptor.fileDescriptor)
                .getAttribute(ExifInterface.TAG_IMAGE_DESCRIPTION).orEmpty()
        } ?: return@runCatching null

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        // decodeStream() intentionally returns null when inJustDecodeBounds=true. The
        // authoritative success signal is the dimensions populated in Options, not the
        // decoder's Bitmap return value. Treating that expected null as failure caused
        // every watermarked photo-content proof to be rejected on the real capture path.
        val boundsReadable = context.contentResolver.openInputStream(uri)?.use { input ->
            BitmapFactory.decodeStream(input, null, bounds)
            bounds.outWidth > 0 && bounds.outHeight > 0
        } ?: false
        if (!boundsReadable) {
            Log.w(
                TAG,
                "PHOTO_CONTENT_RECT_READ_FAILED reason=dimensions uri=$uri " +
                    "bounds=${bounds.outWidth}x${bounds.outHeight}"
            )
            return@runCatching null
        }

        val rect = parsePhotoContentRect(description, bounds.outWidth, bounds.outHeight)
        if (rect == null) {
            val markerPresent = description.contains("FM-WM-PHOTO-RECT=")
            Log.w(
                TAG,
                "PHOTO_CONTENT_RECT_READ_FAILED reason=${if (markerPresent) "invalid_rect" else "marker_missing"} " +
                    "markerPresent=$markerPresent bounds=${bounds.outWidth}x${bounds.outHeight}"
            )
            return@runCatching null
        }
        rect.width().toLong() * rect.height().toLong()
    }.onFailure {
        Log.e(TAG, "Could not read persisted watermark photo-content rectangle uri=$uri", it)
    }.getOrNull()

    /**
     * Center-crop the upright JPEG to the selected frame ratio while preserving the
     * source pixel density. The crop must not be upscaled back to the uncropped pixel
     * count: that wastes heap and can cause high-resolution captures to silently keep
     * their original 4:3 frame.
     */
    fun applyAspectRatio(
        context: Context,
        uri: Uri,
        targetHeightOverWidth: Float?
    ): PhotoOutputResult? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        val decoded = context.contentResolver.openInputStream(uri)?.use { input ->
            BitmapFactory.decodeStream(input, null, bounds)
            bounds.outWidth > 0 && bounds.outHeight > 0
        } ?: false
        if (!decoded) return null
        val sourcePixels = bounds.outWidth.toLong() * bounds.outHeight.toLong()
        if (sourcePixels !in MIN_OUTPUT_PIXELS..250_000_000L) return null
        val crop = PhotoOutputGeometry.calculate(
            bounds.outWidth,
            bounds.outHeight,
            sourcePixels,
            targetHeightOverWidth
        )
        val nativeCropPixels = crop.sourceCropPixels
        if (nativeCropPixels !in MIN_OUTPUT_PIXELS..sourcePixels) return null
        Log.i(
            TAG,
            "Aspect crop budget: source=${bounds.outWidth}x${bounds.outHeight} " +
                "crop=${crop.sourceWidth}x${crop.sourceHeight} " +
                "nativeCropPixels=$nativeCropPixels"
        )
        return interpolateToMp(context, uri, nativeCropPixels, targetHeightOverWidth)
    }

    fun interpolateToMp(
        context: Context, uri: Uri, targetPixels: Long,
        targetHeightOverWidth: Float? = null, adaptiveMinimumPixels: Long? = null,
        useNativeTileEncoder: Boolean = false,
        tileModeLabel: String? = null,
        tileResampler: JpegTileResampler = JpegTileResampler.BILINEAR,
        requireNativePhotoPixels: Boolean = false,
        onStageDuration: ((String, Long) -> Unit)? = null
    ): PhotoOutputResult? {
        require(targetPixels in MIN_OUTPUT_PIXELS..250_000_000L) {
            "Unsupported output pixel target"
        }
        require(adaptiveMinimumPixels == null) {
            "6.3.0 uses fixed 50MP and 108MP targets; adaptive-resolution targets are no longer supported."
        }
        if (useNativeTileEncoder) {
            require(tileResampler != JpegTileResampler.BILINEAR) {
                "The native tile encoder requires a quality resampler."
            }
            val minimumPixels = targetPixels * 990L / 1000L
            val modeLabel = tileModeLabel ?: when (tileResampler) {
                JpegTileResampler.HQ_BICUBIC -> "High-quality bicubic"
                JpegTileResampler.LANCZOS3 -> "Lanczos-3"
                JpegTileResampler.BILINEAR -> error("Unsupported tile resampler")
            }
            return interpolateToMpByTiles(
                context = context,
                uri = uri,
                targetPixels = targetPixels,
                targetHeightOverWidth = targetHeightOverWidth,
                minimumPixels = minimumPixels,
                modeLabel = modeLabel,
                tileResampler = tileResampler,
                requireNativePhotoPixels = requireNativePhotoPixels,
                onStageDuration = onStageDuration
            )
        }
        require(tileResampler == JpegTileResampler.BILINEAR) {
            "A high-resolution tile resampler requires the native tile encoder."
        }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss_SSS", Locale.US).format(Date())
        val temp = File(context.cacheDir, "fuji-photo-output-$stamp.jpg")
        val backup = File(context.cacheDir, "fuji-photo-output-original-$stamp.jpg")
        var source: Bitmap? = null
        var output: Bitmap? = null
        var replacing = false
        val stageWatchdog = if (adaptiveMinimumPixels != null) {
            CaptureStageWatchdog(context, "PhotoOutput 2.0 upscale")
        } else null
        return try {
            stageWatchdog?.beginStage("đọc EXIF và giải mã ảnh nguồn", Tuning.CAPTURE_DECODE_BUDGET_MS)
            val tags = readExif(context, uri)
            source = decodeExifOrientedBitmap(context, uri)
                ?: error("Cannot decode original JPEG")
            stageWatchdog?.checkpoint()

            val src = source!!
            val sourceWidth = src.width
            val sourceHeight = src.height
            require(sourceWidth > 0 && sourceHeight > 0) { "Invalid source size" }

            // Measure remaining heap after the source RGB_565 bitmap has been decoded.
            // PhotoOutput 2.0 uses one fixed 108MP output target. If the safe heap budget cannot
            // hold that target, capture is rejected before publishing a deceptively smaller JPEG.
            val runtime = Runtime.getRuntime()
            val usedHeap = (runtime.totalMemory() - runtime.freeMemory()).coerceAtLeast(0L)
            val freeHeapHeadroom = (runtime.maxMemory() - usedHeap).coerceAtLeast(0L)
            val usableHeap = (freeHeapHeadroom - RESERVED_HEAP_BYTES).coerceAtLeast(0L)
            val effectiveTargetPixels = if (adaptiveMinimumPixels != null) {
                adaptivePhotoOutputTargetPixels(targetPixels, usableHeap, adaptiveMinimumPixels)
                    ?: error(
                        "Not enough heap for PhotoOutput 2.0 108MP output " +
                            "${adaptiveMinimumPixels / 1_000_000L}MP; original photo retained"
                    )
            } else {
                targetPixels
            }
            if (effectiveTargetPixels < targetPixels) {
                Log.w(
                    TAG,
                    "Adaptive memory output: requested=${targetPixels / 1_000_000L}MP " +
                        "safeTarget=${effectiveTargetPixels / 1_000_000L}MP " +
                        "usableHeapBytes=$usableHeap"
                )
            }

            // Geometry is independently unit-tested. Portrait uses a center crop from
            // the original Bitmap; null target ratio preserves the complete landscape frame.
            val geometry = PhotoOutputGeometry.calculate(
                sourceWidth,
                sourceHeight,
                effectiveTargetPixels,
                targetHeightOverWidth,
                dimensionAlignment = if (effectiveTargetPixels >= 60_000_000L) 16 else 1
            )
            val sourceRect = Rect(
                geometry.sourceLeft,
                geometry.sourceTop,
                geometry.sourceLeft + geometry.sourceWidth,
                geometry.sourceTop + geometry.sourceHeight
            )
            val destinationRect = Rect(0, 0, geometry.outputWidth, geometry.outputHeight)

            val width = geometry.outputWidth
            val height = geometry.outputHeight
            val outputPixels = geometry.outputPixels
            val outputBytes = outputPixels * 2L // RGB_565.
            require(outputPixels >= effectiveTargetPixels * 990L / 1000L) {
                "Selected MP geometry was not reached; original photo retained"
            }
            require(outputBytes <= usableHeap) {
                "Not enough free heap for the requested output; original photo retained"
            }

            if (sourceWidth == width && sourceHeight == height &&
                sourceRect.left == 0 && sourceRect.top == 0 &&
                sourceRect.width() == sourceWidth && sourceRect.height() == sourceHeight
            ) {
                stageWatchdog?.beginStage("xác minh JPEG đầu ra", Tuning.CAPTURE_VERIFY_BUDGET_MS)
                verifyStoredOutput(context, uri, width, height)
                stageWatchdog?.finish()
                return PhotoOutputResult(width, height, targetPixels, outputPixels)
            }

            stageWatchdog?.beginStage("upscale và dựng ảnh đầu ra", Tuning.CAPTURE_DETAIL_BUDGET_MS)
            val resamplingStartedAtMs = SystemClock.elapsedRealtime()
            output = Bitmap.createBitmap(width, height, Bitmap.Config.RGB_565)
            Canvas(output!!).drawBitmap(
                src,
                sourceRect,
                destinationRect,
                Paint(Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG).apply {
                    isAntiAlias = true
                }
            )
            onStageDuration?.invoke(
                "Nâng",
                SystemClock.elapsedRealtime() - resamplingStartedAtMs
            )
            // Release the source before JPEG compression; the resized output is now complete.
            if (!src.isRecycled) src.recycle()
            source = null
            stageWatchdog?.checkpoint()
            stageWatchdog?.beginStage("mã hóa JPEG", Tuning.CAPTURE_ENCODE_BUDGET_MS)
            val jpegEncodeStartedAtMs = SystemClock.elapsedRealtime()
// JPEG_INTERMEDIATE_ALLOWLIST: resolution-conversion staging/backup/rollback JPEG; final capture is written by ImageSink.
            FileOutputStream(temp).use { stream ->
// JPEG_INTERMEDIATE_ALLOWLIST: resolution-conversion staging/backup/rollback JPEG; final capture is written by ImageSink.
                check(output!!.compress(Bitmap.CompressFormat.JPEG, 98, stream)) {
                    "JPEG encoding failed"
                }
                stream.flush()
                stream.fd.sync()
            }
            onStageDuration?.invoke(
                "Mã hóa",
                SystemClock.elapsedRealtime() - jpegEncodeStartedAtMs
            )
            check(temp.length() > 0L)
            val outputTags = tags[ExifInterface.TAG_IMAGE_DESCRIPTION]?.let { description ->
                val remapped = remapWatermarkVerificationRect(
                    description,
                    geometry.sourceLeft,
                    geometry.sourceTop,
                    geometry.sourceWidth,
                    geometry.sourceHeight,
                    width,
                    height
                )
                if (remapped.isNotBlank()) tags + (ExifInterface.TAG_IMAGE_DESCRIPTION to remapped)
                else tags - ExifInterface.TAG_IMAGE_DESCRIPTION
            } ?: tags
            writeExif(temp, outputTags)
            stageWatchdog?.checkpoint()
            stageWatchdog?.beginStage("ghi JPEG và tạo bản khôi phục", Tuning.CAPTURE_PUBLISH_BUDGET_MS)
            val filePublishStartedAtMs = SystemClock.elapsedRealtime()

            context.contentResolver.openInputStream(uri)?.use { input ->
// JPEG_INTERMEDIATE_ALLOWLIST: resolution-conversion staging/backup/rollback JPEG; final capture is written by ImageSink.
                FileOutputStream(backup).use { stream ->
                    input.copyTo(stream)
                    stream.fd.sync()
                }
            } ?: error("Cannot back up source image")

            replacing = true
// JPEG_INTERMEDIATE_ALLOWLIST: resolution-conversion staging/backup/rollback JPEG; final capture is written by ImageSink.
            val copied = context.contentResolver.openOutputStream(uri, "wt")?.use { dest ->
                temp.inputStream().use { it.copyTo(dest) }
                true
            } ?: false
            check(copied) { "MediaStore replacement failed" }
            stageWatchdog?.checkpoint()

            context.contentResolver.openFileDescriptor(uri, "rw")?.use { fd ->
                ExifInterface(fd.fileDescriptor).apply {
                    setAttribute(
                        ExifInterface.TAG_ORIENTATION,
                        ExifInterface.ORIENTATION_NORMAL.toString()
                    )
                    setAttribute(ExifInterface.TAG_PIXEL_X_DIMENSION, width.toString())
                    setAttribute(ExifInterface.TAG_PIXEL_Y_DIMENSION, height.toString())
                    setAttribute(ExifInterface.TAG_IMAGE_WIDTH, width.toString())
                    setAttribute(ExifInterface.TAG_IMAGE_LENGTH, height.toString())
                    saveAttributes()
                }
            }
            if (uri.authority == MediaStore.AUTHORITY) {
                runCatching {
                    context.contentResolver.update(
                        uri,
                        ContentValues().apply {
                            put(MediaStore.Images.Media.ORIENTATION, 0)
                            put(MediaStore.Images.Media.WIDTH, width)
                            put(MediaStore.Images.Media.HEIGHT, height)
                        },
                        null,
                        null
                    )
                }.onFailure {
                    // EXIF dimensions and the encoded JPEG are verified below; cached
                    // MediaStore columns are best-effort for providers without update support.
                    Log.w(TAG, "Optional MediaStore dimensions update was rejected uri=$uri", it)
                }
            }

            stageWatchdog?.beginStage("xác minh JPEG đã ghi", Tuning.CAPTURE_VERIFY_BUDGET_MS)
            verifyStoredOutput(context, uri, width, height)
            onStageDuration?.invoke(
                "Ghi file",
                SystemClock.elapsedRealtime() - filePublishStartedAtMs
            )
            val actualAspect = width.toDouble() / height.toDouble()
            Log.i(
                TAG,
                "Requested=${targetPixels / 1_000_000L}MP actual=${outputPixels / 1_000_000L}MP " +
                    "source=${sourceWidth}x${sourceHeight}, crop=${geometry.sourceWidth}x${geometry.sourceHeight} " +
                    "at=${geometry.sourceLeft},${geometry.sourceTop}, " +
                    "requestedWidthOverHeight=${"%.5f".format(Locale.US, geometry.requestedWidthOverHeight)}, " +
                    "dimensions=${width}x${height} aspect=${"%.5f".format(Locale.US, actualAspect)}"
            )
            check(outputPixels >= effectiveTargetPixels * 990L / 1000L) {
                "Output verification fell below the safe memory-adaptive megapixel target"
            }
            Log.i(TAG, "Exact requested output accepted: requested=${targetPixels} actual=${outputPixels}")
            stageWatchdog?.finish()
            PhotoOutputResult(width, height, targetPixels, outputPixels)
        } catch (failure: Throwable) {
            if (replacing && backup.exists()) {
                runCatching {
// JPEG_INTERMEDIATE_ALLOWLIST: resolution-conversion staging/backup/rollback JPEG; final capture is written by ImageSink.
                    context.contentResolver.openOutputStream(uri, "wt")?.use { dest ->
                        backup.inputStream().use { it.copyTo(dest) }
                    } ?: error("Rollback failed")
                }.onFailure {
                    Log.e(TAG, "Original restore failed", it)
                }
            }
            Log.e(TAG, "PhotoOutput output sizing skipped; original retained", failure)
            if (stageWatchdog != null) {
                val stage = stageWatchdog.currentStage
                val reason = failure.message?.takeIf { it.isNotBlank() } ?: failure.javaClass.simpleName
                val message = "PhotoOutput 2.0 dừng ở bước $stage: $reason"
                CaptureDiagnostics.recordWarning(context, message)
                CrashContextDiagnostics.recordUiEvent("PHOTO_OUTPUT_30_STAGE_FAILED stage=$stage reason=$reason")
                Log.e(TAG, message, failure)
            }
            null
        } finally {
            source?.let { if (!it.isRecycled) it.recycle() }
            output?.let { if (!it.isRecycled) it.recycle() }
            runCatching { temp.delete() }
            runCatching { backup.delete() }
        }
    }

    /**
     * PhotoOutput 2.0 path: decode only source scanlines, resample a bounded 64-row stripe,
     * and stream those stripes into one JPEG through libjpeg-turbo. No source-sized or
     * destination-sized Bitmap is allocated on the Kotlin heap.
     */
    private fun interpolateToMpByTiles(
        context: Context,
        uri: Uri,
        targetPixels: Long,
        targetHeightOverWidth: Float?,
        minimumPixels: Long,
        modeLabel: String,
        tileResampler: JpegTileResampler,
        requireNativePhotoPixels: Boolean,
        onStageDuration: ((String, Long) -> Unit)?
    ): PhotoOutputResult? {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss_SSS", Locale.US).format(Date())
        val filePrefix = modeLabel.lowercase(Locale.US).replace(Regex("[^a-z0-9]+"), "-")
        val sourceBackup = File(context.cacheDir, "fuji-$filePrefix-source-$stamp.jpg")
        val encodedTemp = File(context.cacheDir, "fuji-$filePrefix-tile-$stamp.jpg")
        // The decorative canvas can be larger than the selected photo-pixel target.
        // Reserve the maximum bounded encoder window up front, then choose the actual
        // stage deadline after reading the saved photo-content rectangle.
        val maximumEncodeBudgetMs = adaptiveJpegTileEncodeBudgetMs(MAX_TILE_CANVAS_PIXELS)
        val watchdog = CaptureStageWatchdog(
            context, "$modeLabel tile upscale",
            totalBudgetMs = maximumEncodeBudgetMs * 2L + 60_000L
        )
        var replacing = false
        return try {
            watchdog.beginStage("đọc EXIF và sao lưu JPEG nguồn", 15_000L)
            val tags = readExif(context, uri)
            val orientation = context.contentResolver.openFileDescriptor(uri, "r")?.use { descriptor ->
                ExifInterface(descriptor.fileDescriptor).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            } ?: error("Không đọc được EXIF Orientation của ảnh nguồn.")
            check(orientation == ExifInterface.ORIENTATION_NORMAL) {
                "Ảnh nguồn chưa chuẩn hóa hướng (EXIF=$orientation); không được nâng theo tile sai chiều."
            }

            context.contentResolver.openInputStream(uri)?.use { input ->
// JPEG_INTERMEDIATE_ALLOWLIST: source backup used only to restore the pre-tile JPEG if native encoding or ImageSink publication fails.
                FileOutputStream(sourceBackup).use { backup ->
                    input.copyTo(backup)
                    backup.flush()
                    backup.fd.sync()
                }
            } ?: error("Không mở được JPEG nguồn để sao lưu.")
            check(sourceBackup.length() > 0L) { "JPEG nguồn rỗng; không thể chạy tile encoder." }

            watchdog.beginStage("đọc kích thước và tính hình học tile", 8_000L)
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            sourceBackup.inputStream().use { input -> BitmapFactory.decodeStream(input, null, bounds) }
            val sourceWidth = bounds.outWidth
            val sourceHeight = bounds.outHeight
            check(sourceWidth >= 2 && sourceHeight >= 2) {
                "Không đọc được kích thước JPEG nguồn."
            }
            val sourceCanvasPixels = sourceWidth.toLong() * sourceHeight.toLong()
            check(sourceCanvasPixels <= 250_000_000L) {
                "Ảnh nguồn vượt giới hạn pixel an toàn của JPEG decoder."
            }
            val sourceDescription = tags[ExifInterface.TAG_IMAGE_DESCRIPTION].orEmpty()
            val sourcePhotoRect = parsePhotoContentRect(sourceDescription, sourceWidth, sourceHeight)
            val sourceMarker = tags[ExifInterface.TAG_USER_COMMENT]
            if (sourceMarker == "FM-WM=1") {
                check(sourcePhotoRect != null) {
                    "Ảnh có FM-WM=1 nhưng thiếu FM-WM-PHOTO-RECT; từ chối xuất MP không thể xác minh."
                }
            }
            if (sourcePhotoRect != null) {
                require(targetHeightOverWidth == null) {
                    "Ảnh đã có watermark phải giữ toàn bộ canvas; không được crop mất footer hoặc vùng ảnh."
                }
            }
            val sourcePhotoPixels = sourcePhotoRect?.let {
                it.width().toLong() * it.height().toLong()
            } ?: sourceCanvasPixels
            val canvasTargetPixels = if (sourcePhotoRect != null) {
                watermarkCanvasTargetPixels(targetPixels, sourceCanvasPixels, sourcePhotoPixels)
                    ?: error("Không thể tính ngân sách pixel cho canvas watermark.")
            } else targetPixels
            val canvasMinimumPixels = if (sourcePhotoRect != null) {
                watermarkCanvasTargetPixels(minimumPixels, sourceCanvasPixels, sourcePhotoPixels)
                    ?: error("Không thể tính ngưỡng pixel tối thiểu cho canvas watermark.")
            } else minimumPixels
            check(canvasTargetPixels <= MAX_TILE_CANVAS_PIXELS) {
                "Watermark canvas cần ${canvasTargetPixels / 1_000_000L}MP để giữ đủ ${targetPixels / 1_000_000L}MP ảnh chụp; vượt giới hạn an toàn ${MAX_TILE_CANVAS_PIXELS / 1_000_000L}MP."
            }
            val encodeBudgetMs = adaptiveJpegTileEncodeBudgetMs(canvasTargetPixels)
            val geometry = PhotoOutputGeometry.calculate(
                sourceWidth = sourceWidth,
                sourceHeight = sourceHeight,
                targetPixels = canvasTargetPixels,
                targetHeightOverWidth = targetHeightOverWidth,
                dimensionAlignment = 16
            )
            val nativePhotoPixelsAvailable = if (sourcePhotoRect != null) {
                sourcePhotoPixels
            } else {
                geometry.sourceCropPixels
            }
            if (requireNativePhotoPixels) {
                check(
                    NativePhotoResolutionPolicy.hasEnoughNativePhotoPixels(
                        nativePhotoPixelsAvailable,
                        targetPixels
                    )
                ) {
                    "$modeLabel requires at least ${targetPixels / 1_000_000L}MP of native photo pixels; " +
                        "source has ${nativePhotoPixelsAvailable / 1_000_000L}MP. " +
                        "Upscaling is disabled and the original photo is retained."
                }
            }
            val width = geometry.outputWidth
            val height = geometry.outputHeight
            val outputPixels = geometry.outputPixels
            check(outputPixels >= canvasMinimumPixels) {
                "$modeLabel whole-canvas output is below its required pixel floor: ${width}x$height " +
                    "canvasPixels=$outputPixels minimumCanvasPixels=$canvasMinimumPixels."
            }
            check(width <= 65_000 && height <= 65_000) {
                "Kích thước đầu ra vượt giới hạn JPEG."
            }
            watchdog.checkpoint()

            watchdog.beginStage("nâng ảnh và mã hóa JPEG theo tile 64 hàng", encodeBudgetMs)
            val deadlineMs = SystemClock.elapsedRealtime() + encodeBudgetMs * 2L - 2_000L
            val nativeTimingResult = JpegTileEncoder.encode(
                sourcePath = sourceBackup.absolutePath,
                outputPath = encodedTemp.absolutePath,
                targetWidth = width,
                targetHeight = height,
                cropLeft = geometry.sourceLeft,
                cropTop = geometry.sourceTop,
                cropWidth = geometry.sourceWidth,
                cropHeight = geometry.sourceHeight,
                quality = 98,
                resamplerAlgorithm = tileResampler.nativeMode,
                deadlineElapsedRealtimeMs = deadlineMs
            )
            val nativeStageDurations = parseNativeTileStageDurations(nativeTimingResult)
                ?: error(nativeTimingResult ?: "Native JPEG tile encoder không trả về số đo giai đoạn.")
            onStageDuration?.invoke("Nâng", nativeStageDurations.resamplingMs)
            onStageDuration?.invoke("Mã hóa", nativeStageDurations.jpegEncodingMs)
            check(encodedTemp.isFile && encodedTemp.length() > 0L) {
                "Native JPEG tile encoder không tạo được file."
            }
            watchdog.checkpoint()

            watchdog.beginStage("ghi JPEG đã mã hóa qua ImageSink và xác minh watermark", 15_000L)
            val outputTags = tags[ExifInterface.TAG_IMAGE_DESCRIPTION]?.let { description ->
                val remapped = remapWatermarkVerificationRect(
                    description,
                    geometry.sourceLeft,
                    geometry.sourceTop,
                    geometry.sourceWidth,
                    geometry.sourceHeight,
                    width,
                    height
                )
                if (remapped.isNotBlank()) tags + (ExifInterface.TAG_IMAGE_DESCRIPTION to remapped)
                else tags - ExifInterface.TAG_IMAGE_DESCRIPTION
            } ?: tags
            val outputPhotoRect = parsePhotoContentRect(
                outputTags[ExifInterface.TAG_IMAGE_DESCRIPTION].orEmpty(),
                width,
                height
            )
            val photoContentPixels = outputPhotoRect?.let {
                it.width().toLong() * it.height().toLong()
            } ?: outputPixels
            check(photoContentPixels >= minimumPixels) {
                "$modeLabel photo-content area is below its required pixel floor: " +
                    "photoPixels=$photoContentPixels minimumPhotoPixels=$minimumPixels."
            }
            writeExif(encodedTemp, outputTags)
            val tileFrame = WatermarkStage.encodedTileJpeg(
                uri = uri,
                encodedJpeg = encodedTemp,
                sourceExif = outputTags,
                width = width,
                height = height
            )
            replacing = true
            val sinkResult = ImageSink.write(context, tileFrame, onStageDuration)
            check(sinkResult.written) { "ImageSink không thể xuất JPEG PhotoOutput 2.0 theo tile." }
            check(sinkResult.marker == if (tileFrame.watermarkPrinted) "FM-WM=1" else "FM-WM=0") {
                "ImageSink xác minh marker watermark của JPEG tile không thành công: ${sinkResult.marker}"
            }
            check(!tileFrame.watermarkPrinted || sinkResult.watermarkPrinted) {
                "Watermark trên JPEG tile không vượt qua xác minh pixel sau khi ghi."
            }

            if (uri.authority == MediaStore.AUTHORITY) {
                runCatching {
                    context.contentResolver.update(
                        uri,
                        ContentValues().apply {
                            put(MediaStore.Images.Media.ORIENTATION, 0)
                            put(MediaStore.Images.Media.WIDTH, width)
                            put(MediaStore.Images.Media.HEIGHT, height)
                        },
                        null,
                        null
                    )
                }.onFailure {
                    // EXIF dimensions and the encoded JPEG are verified below; cached
                    // MediaStore columns are best-effort for providers without update support.
                    Log.w(TAG, "Optional MediaStore dimensions update was rejected uri=$uri", it)
                }
            }
            watchdog.beginStage("xác minh JPEG đầu ra đã lưu", 10_000L)
            verifyStoredOutput(context, uri, width, height)
            watchdog.finish()
            Log.i(
                TAG,
                "PHOTO_OUTPUT_TILE_SUCCESS mode=$modeLabel resampler=${tileResampler.name} " +
                    "requestedPhotoMP=${targetPixels / 1_000_000L} actualPhotoMP=${photoContentPixels / 1_000_000L} " +
                    "canvasTargetMP=${canvasTargetPixels / 1_000_000L} source=${sourceWidth}x$sourceHeight " +
                    "crop=${geometry.sourceWidth}x${geometry.sourceHeight} " +
                    "output=${width}x$height canvasPixels=$outputPixels photoContentPixels=$photoContentPixels " +
                    "tileRows=64 bytes=${encodedTemp.length()}"
            )
            CrashContextDiagnostics.recordUiEvent(
                "PHOTO_OUTPUT_TILE_SUCCESS mode=$modeLabel output=${width}x$height " +
                    "canvasPixels=$outputPixels photoContentPixels=$photoContentPixels tileRows=64"
            )
            PhotoOutputResult(width, height, targetPixels, outputPixels, photoContentPixels)
        } catch (failure: Throwable) {
            val stage = watchdog.currentStage
            val reason = failure.message?.takeIf { it.isNotBlank() } ?: failure.javaClass.simpleName
            val message = "$modeLabel dừng ở bước $stage: $reason"
            if (replacing && sourceBackup.isFile && sourceBackup.length() > 0L) {
                runCatching {
// JPEG_INTERMEDIATE_ALLOWLIST: rollback restores the original source JPEG only after ImageSink tile publication or pixel verification fails.
                    context.contentResolver.openOutputStream(uri, "wt")?.use { destination ->
                        sourceBackup.inputStream().use { it.copyTo(destination) }
                        destination.flush()
                    } ?: error("Không mở được MediaStore để khôi phục ảnh gốc.")
                }.onFailure { rollbackFailure ->
                    Log.e(TAG, "PhotoOutput 2.0 rollback failed: ${rollbackFailure.message}", rollbackFailure)
                    CaptureDiagnostics.recordWarning(
                        context,
                        "PhotoOutput 2.0 không khôi phục được ảnh gốc: ${rollbackFailure.message ?: rollbackFailure.javaClass.simpleName}"
                    )
                }
            }
            CaptureDiagnostics.recordWarning(context, message)
            CrashContextDiagnostics.recordUiEvent("PHOTO_OUTPUT_TILE_FAILED mode=$modeLabel stage=$stage reason=$reason")
            PhotoOutputDiagnostics.record(context, "TILE_UPSCALE_FAILED", "stage=$stage; reason=$reason", failure)
            Log.e(TAG, message, failure)
            throw IllegalStateException(message, failure)
        } finally {
            runCatching { sourceBackup.delete() }
            runCatching { encodedTemp.delete() }
        }
    }

    /**
     * Remap the watermark verification rectangle into the resampled JPEG coordinate space.
     * The compact BASE payload stores sample colours in a normalized 64×32 grid, so those
     * samples remain valid when the complete watermarked frame is resampled without cropping.
     */
    private fun parsePhotoContentRect(
        description: String,
        imageWidth: Int,
        imageHeight: Int
    ): Rect? {
        val match = Regex("FM-WM-PHOTO-RECT=(-?\\d+),(-?\\d+),(-?\\d+),(-?\\d+)")
            .find(description) ?: return null
        val values = match.groupValues
        val left = values[1].toIntOrNull() ?: return null
        val top = values[2].toIntOrNull() ?: return null
        val right = values[3].toIntOrNull() ?: return null
        val bottom = values[4].toIntOrNull() ?: return null
        return Rect(left, top, right, bottom).takeIf {
            imageWidth > 0 && imageHeight > 0 &&
                it.left >= 0 && it.top >= 0 &&
                it.right <= imageWidth && it.bottom <= imageHeight &&
                it.width() >= 2 && it.height() >= 2
        }
    }

    /**
     * Remap both the watermark verification region and the original photo rectangle
     * into the output JPEG coordinate space. The BASE payload remains normalized to
     * its corresponding region, so its sample colors still match after uniform resize.
     */
    internal fun remapWatermarkVerificationRect(
        description: String,
        cropLeft: Int,
        cropTop: Int,
        cropWidth: Int,
        cropHeight: Int,
        outputWidth: Int,
        outputHeight: Int
    ): String {
        require(cropWidth > 0 && cropHeight > 0 && outputWidth > 0 && outputHeight > 0)

        fun mapRect(left: Int, top: Int, right: Int, bottom: Int): IntArray? {
            val clippedLeft = left.coerceIn(cropLeft, cropLeft + cropWidth)
            val clippedTop = top.coerceIn(cropTop, cropTop + cropHeight)
            val clippedRight = right.coerceIn(cropLeft, cropLeft + cropWidth)
            val clippedBottom = bottom.coerceIn(cropTop, cropTop + cropHeight)
            if (clippedRight - clippedLeft < 2 || clippedBottom - clippedTop < 2) return null
            val newLeft = kotlin.math.floor(
                (clippedLeft - cropLeft).toDouble() * outputWidth / cropWidth
            ).toInt().coerceIn(0, outputWidth - 1)
            val newTop = kotlin.math.floor(
                (clippedTop - cropTop).toDouble() * outputHeight / cropHeight
            ).toInt().coerceIn(0, outputHeight - 1)
            val newRight = kotlin.math.ceil(
                (clippedRight - cropLeft).toDouble() * outputWidth / cropWidth
            ).toInt().coerceIn(newLeft + 1, outputWidth)
            val newBottom = kotlin.math.ceil(
                (clippedBottom - cropTop).toDouble() * outputHeight / cropHeight
            ).toInt().coerceIn(newTop + 1, outputHeight)
            return intArrayOf(newLeft, newTop, newRight, newBottom)
        }

        val watermarkPattern = Regex(
            "FM-WM-RECT=(-?\\d+),(-?\\d+),(-?\\d+),(-?\\d+);BG=(-?\\d+);BASE=([A-Za-z0-9+/=]+)"
        )
        val photoPattern = Regex("FM-WM-PHOTO-RECT=(-?\\d+),(-?\\d+),(-?\\d+),(-?\\d+)")
        return description.lineSequence().mapNotNull { line ->
            val watermark = watermarkPattern.matchEntire(line)
            if (watermark != null) {
                val values = watermark.groupValues
                val mapped = mapRect(
                    values[1].toInt(), values[2].toInt(), values[3].toInt(), values[4].toInt()
                ) ?: return@mapNotNull null
                return@mapNotNull "FM-WM-RECT=${mapped[0]},${mapped[1]},${mapped[2]},${mapped[3]};BG=${values[5]};BASE=${values[6]}"
            }
            val photo = photoPattern.matchEntire(line)
            if (photo != null) {
                val values = photo.groupValues
                val mapped = mapRect(
                    values[1].toInt(), values[2].toInt(), values[3].toInt(), values[4].toInt()
                ) ?: return@mapNotNull null
                return@mapNotNull "FM-WM-PHOTO-RECT=${mapped[0]},${mapped[1]},${mapped[2]},${mapped[3]}"
            }
            line.takeIf { it.isNotBlank() }
        }.joinToString("\n")
    }

    /**
     * Reopen the final MediaStore item and verify the data that other apps will read.
     * The in-memory output dimensions alone are not sufficient because stream replacement,
     * EXIF writes or MediaStore metadata can fail independently.
     */
    private fun verifyStoredOutput(
        context: Context,
        uri: Uri,
        expectedWidth: Int,
        expectedHeight: Int
    ) {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        val readable = context.contentResolver.openInputStream(uri)?.use { input ->
            BitmapFactory.decodeStream(input, null, bounds)
            bounds.outWidth > 0 && bounds.outHeight > 0
        } ?: false
        check(readable) { "Could not read the saved image dimensions from MediaStore" }
        check(bounds.outWidth == expectedWidth && bounds.outHeight == expectedHeight) {
            "Saved dimensions mismatch: expected ${expectedWidth}x${expectedHeight}, got ${bounds.outWidth}x${bounds.outHeight}"
        }
        val orientation = context.contentResolver.openFileDescriptor(uri, "r")?.use { descriptor ->
            ExifInterface(descriptor.fileDescriptor).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
        } ?: error("Could not reopen saved EXIF metadata")
        check(orientation == ExifInterface.ORIENTATION_NORMAL) {
            "Saved EXIF orientation is not normalized: $orientation"
        }
        val actualAspect = bounds.outWidth.toDouble() / bounds.outHeight.toDouble()
        val expectedAspect = expectedWidth.toDouble() / expectedHeight.toDouble()
        val tolerance = maxOf(0.0005, 2.0 / minOf(expectedWidth, expectedHeight).toDouble())
        check(kotlin.math.abs(actualAspect - expectedAspect) <= tolerance) {
            "Saved aspect ratio mismatch: expected $expectedAspect, got $actualAspect"
        }
        Log.i(
            TAG,
            "Stored output verified: ${bounds.outWidth}x${bounds.outHeight}, " +
                "EXIF orientation=$orientation, aspect=${"%.5f".format(Locale.US, actualAspect)}"
        )
    }

    /**
     * BitmapFactory returns the stored pixel matrix and does not apply JPEG EXIF orientation.
     * Normalize it before measuring/fitting, then write ORIENTATION_NORMAL on the output.
     * Without this step portrait captures can be sized as landscape (and vice versa).
     */
    private fun decodeExifOrientedBitmap(context: Context, uri: Uri): Bitmap? {
        val orientation = runCatching {
            context.contentResolver.openFileDescriptor(uri, "r")?.use { descriptor ->
                ExifInterface(descriptor.fileDescriptor).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            } ?: ExifInterface.ORIENTATION_NORMAL
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

        val decoded = context.contentResolver.openInputStream(uri)?.use { input ->
            BitmapFactory.decodeStream(
                input,
                null,
                BitmapFactory.Options().apply {
                    inPreferredConfig = Bitmap.Config.RGB_565
                    inDither = true
                }
            )
        } ?: return null

        val matrix = android.graphics.Matrix()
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
            else -> return decoded
        }

        val oriented = Bitmap.createBitmap(
            decoded, 0, 0, decoded.width, decoded.height, matrix, true
        )
        if (oriented !== decoded && !decoded.isRecycled) decoded.recycle()
        return oriented
    }

    private fun readExif(context: Context, uri: Uri): Map<String, String> {
        val keys = listOf(
            ExifInterface.TAG_DATETIME,
            ExifInterface.TAG_DATETIME_ORIGINAL,
            ExifInterface.TAG_DATETIME_DIGITIZED,
            ExifInterface.TAG_MAKE,
            ExifInterface.TAG_MODEL,
            ExifInterface.TAG_SOFTWARE,
            ExifInterface.TAG_EXPOSURE_TIME,
            ExifInterface.TAG_F_NUMBER,
            ExifInterface.TAG_ISO_SPEED_RATINGS,
            ExifInterface.TAG_FOCAL_LENGTH,
            ExifInterface.TAG_WHITE_BALANCE,
            ExifInterface.TAG_FLASH,
            ExifInterface.TAG_IMAGE_DESCRIPTION,
            ExifInterface.TAG_USER_COMMENT,
            ExifInterface.TAG_GPS_LATITUDE,
            ExifInterface.TAG_GPS_LATITUDE_REF,
            ExifInterface.TAG_GPS_LONGITUDE,
            ExifInterface.TAG_GPS_LONGITUDE_REF,
            ExifInterface.TAG_GPS_ALTITUDE,
            ExifInterface.TAG_GPS_ALTITUDE_REF,
            ExifInterface.TAG_GPS_TIMESTAMP,
            ExifInterface.TAG_GPS_DATESTAMP
        )
        return runCatching {
            context.contentResolver.openFileDescriptor(uri, "r")?.use { fd ->
                val exif = ExifInterface(fd.fileDescriptor)
                keys.mapNotNull { key ->
                    exif.getAttribute(key)?.let { key to it }
                }.toMap()
            }.orEmpty()
        }.getOrDefault(emptyMap())
    }

    private fun writeExif(file: File, tags: Map<String, String>) {
        ExifInterface(file.absolutePath).apply {
            tags.forEach { (key, value) -> setAttribute(key, value) }
            setAttribute(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL.toString())
            saveAttributes()
        }
    }
}
