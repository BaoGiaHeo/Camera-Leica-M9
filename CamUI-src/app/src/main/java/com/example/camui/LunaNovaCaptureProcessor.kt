package com.example.camui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import androidx.exifinterface.media.ExifInterface
import com.luna.nova.LunaNova
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.atomic.AtomicLong

/**
 * Runs the bundled Luna Nova native engine on the burst JPEGs from the active CameraX
 * graph. The JPEGs are decoded one at a time and converted into full-range YUV 4:2:0.
 * Direct input buffers are reused; nativeAddFrame copies each frame before returning.
 */
internal object LunaNovaCaptureProcessor {
    private const val TAG = "FUJI_LUNANOVA"
    const val REQUIRED_FRAMES = 8
    const val MINIMUM_FRAMES = 5
    const val OUTPUT_PIXELS = 60_000_000L
    private const val JPEG_QUALITY = 98
    private val sequence = AtomicLong(0L)

    suspend fun mergeFramesIntoUri(
        context: Context,
        frames: List<File>,
        target: Uri,
        onProgress: (Int) -> Unit = {}
    ): Boolean = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        require(frames.size in MINIMUM_FRAMES..REQUIRED_FRAMES) {
            "Luna Nova 1 cần $MINIMUM_FRAMES–$REQUIRED_FRAMES khung hợp lệ; hiện có ${frames.size}."
        }
        require(frames.all { it.isFile && it.length() > 0L }) {
            "Luna Nova nhận được tệp JPEG nguồn rỗng hoặc không tồn tại."
        }

        val stamp = sequence.incrementAndGet()
        val staged = File(context.cacheDir, "luna-nova-1-$stamp.jpg")
        val backup = File(context.cacheDir, "luna-nova-1-$stamp.original.jpg")
        var session = 0L
        var outputBitmap: Bitmap? = null
        var committed = false

        try {
            val bounds = readBounds(frames.first())
            val width = bounds.first and -2
            val height = bounds.second and -2
            require(width >= 64 && height >= 64) { "Kích thước ảnh đầu vào Luna Nova không hợp lệ." }
            val firstRotation = readExifRotation(frames.first())

            // Do not let a failed AE lock silently turn Nova into a bracketed stack.
            // Missing or materially different EXIF exposure metadata is a hard rejection.
            val exposureMetadata = frames.map { file ->
                val exif = ExifInterface(file.absolutePath)
                val exposureTime = exif.getAttributeDouble(
                    ExifInterface.TAG_EXPOSURE_TIME,
                    Double.NaN
                )
                val iso = exif.getAttributeInt(
                    ExifInterface.TAG_PHOTOGRAPHIC_SENSITIVITY,
                    exif.getAttributeInt(ExifInterface.TAG_ISO_SPEED_RATINGS, -1)
                )
                exposureTime to iso
            }
            check(LunaNovaCapturePolicy.hasConsistentExposure(exposureMetadata)) {
                "NO_HDR_REJECTED: shutter time or ISO differs between Nova 1 frames by more than 12%, or EXIF exposure metadata is missing."
            }
            Log.i(
                TAG,
                "SAME_EXPOSURE_VERIFIED frames=${exposureMetadata.size} " +
                    "shutterRange=${exposureMetadata.minOf { it.first }}..${exposureMetadata.maxOf { it.first }} " +
                    "isoRange=${exposureMetadata.minOf { it.second }}..${exposureMetadata.maxOf { it.second }}"
            )

            val yBytes = ByteArray(width * height)
            val uBytes = ByteArray((width / 2) * (height / 2))
            val vBytes = ByteArray(uBytes.size)
            val yBuffer = ByteBuffer.allocateDirect(yBytes.size).order(ByteOrder.nativeOrder())
            val uBuffer = ByteBuffer.allocateDirect(uBytes.size).order(ByteOrder.nativeOrder())
            val vBuffer = ByteBuffer.allocateDirect(vBytes.size).order(ByteOrder.nativeOrder())
            val pixels = IntArray(width * height)

            session = LunaNova.nativeCreate(
                Runtime.getRuntime().availableProcessors().coerceIn(2, 4),
                2
            )
            check(session != 0L) { "Không khởi tạo được Luna Nova native session." }

            frames.forEachIndexed { index, file ->
                val frameBounds = readBounds(file)
                require((frameBounds.first and -2) == width && (frameBounds.second and -2) == height) {
                    "Kích thước khung $index không đồng nhất: ${frameBounds.first}x${frameBounds.second}, cần ${width}x${height}."
                }
                require(readExifRotation(file) == firstRotation) {
                    "Hướng EXIF của khung $index khác khung tham chiếu."
                }

                val bitmap = decodeFrame(file, width, height)
                try {
                    bitmap.getPixels(pixels, 0, width, 0, 0, width, height)
                    rgbToYuv420(pixels, width, height, yBytes, uBytes, vBytes)
                    yBuffer.clear()
                    uBuffer.clear()
                    vBuffer.clear()
                    yBuffer.put(yBytes).flip()
                    uBuffer.put(uBytes).flip()
                    vBuffer.put(vBytes).flip()

                    val code = LunaNova.nativeAddFrame(
                        session,
                        yBuffer,
                        width,
                        uBuffer,
                        vBuffer,
                        width / 2,
                        1,
                        width,
                        height
                    )
                    check(code == 0) {
                        "Luna Nova từ chối khung ${index + 1}/${frames.size} (native code $code)."
                    }
                } finally {
                    if (!bitmap.isRecycled) bitmap.recycle()
                }
                onProgress(5 + ((index + 1) * 65 / frames.size))
                Log.d(TAG, "FRAME_ACCEPTED index=${index + 1} total=${frames.size} size=${width}x${height}")
            }

            val outputWidth = if (firstRotation == 90 || firstRotation == 270) height else width
            val outputHeight = if (firstRotation == 90 || firstRotation == 270) width else height
            outputBitmap = Bitmap.createBitmap(outputWidth, outputHeight, Bitmap.Config.ARGB_8888)
            val finishCode = LunaNova.nativeFinish(session, outputBitmap!!, firstRotation)
            check(finishCode == 0) { "Luna Nova finish thất bại (native code $finishCode)." }

            FileOutputStream(staged).use { stream ->
                check(outputBitmap!!.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, stream)) {
                    "Không mã hóa được JPEG Luna Nova."
                }
                stream.flush()
                stream.fd.sync()
            }
            check(staged.isFile && staged.length() > 0L) { "JPEG Luna Nova đầu ra rỗng." }
            ExifInterface(staged.absolutePath).apply {
                setAttribute(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL.toString())
                setAttribute(
                    ExifInterface.TAG_IMAGE_DESCRIPTION,
                    "FUJIFILM_MODE=LUNA_NOVA_1;FRAMES=${frames.size};SOURCE=${width}x${height}"
                )
                saveAttributes()
            }
            onProgress(82)

            // The capture row is still IS_PENDING. Keep a byte-for-byte rollback copy
            // until the replacement JPEG has been read back and its dimensions verified.
            context.contentResolver.openInputStream(target)?.use { input ->
                FileOutputStream(backup).use { output ->
                    input.copyTo(output)
                    output.flush()
                    output.fd.sync()
                }
            } ?: error("Không đọc được JPEG gốc để tạo bản khôi phục Luna Nova.")
            check(backup.length() > 0L) { "Bản khôi phục ảnh gốc bị rỗng." }

            context.contentResolver.openOutputStream(target, "wt")?.use { output ->
                staged.inputStream().use { input -> input.copyTo(output) }
                output.flush()
            } ?: error("Không mở được MediaStore JPEG đích để ghi kết quả Luna Nova.")

            val actual = context.contentResolver.openInputStream(target)?.use { input ->
                val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeStream(input, null, options)
                options.outWidth to options.outHeight
            } ?: (0 to 0)
            check(actual.first == outputWidth && actual.second == outputHeight) {
                "Kích thước JPEG Luna Nova sau ghi không khớp: ${actual.first}x${actual.second}; cần ${outputWidth}x${outputHeight}."
            }
            committed = true
            onProgress(100)
            Log.i(TAG, "NATIVE_FUSION_COMPLETE frames=${frames.size} source=${width}x${height} output=${outputWidth}x${outputHeight}")
            true
        } catch (failure: Throwable) {
            if (!committed && backup.isFile && backup.length() > 0L) {
                runCatching {
                    context.contentResolver.openOutputStream(target, "wt")?.use { output ->
                        backup.inputStream().use { input -> input.copyTo(output) }
                        output.flush()
                    } ?: error("Không khôi phục được ảnh gốc MediaStore.")
                }.onFailure { rollback -> Log.e(TAG, "ROLLBACK_FAILED uri=$target", rollback) }
            }
            Log.e(TAG, "NOVA_CAPTURE_FAILED frames=${frames.size}", failure)
            throw failure
        } finally {
            if (session != 0L) runCatching { LunaNova.nativeDestroy(session) }
            outputBitmap?.let { if (!it.isRecycled) it.recycle() }
            runCatching { staged.delete() }
            runCatching { backup.delete() }
        }
    }

    private fun readBounds(file: File): Pair<Int, Int> {
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, options)
        require(options.outWidth > 0 && options.outHeight > 0) {
            "Không đọc được kích thước JPEG: ${file.name}"
        }
        return options.outWidth to options.outHeight
    }

    private fun readExifRotation(file: File): Int {
        val orientation = ExifInterface(file.absolutePath)
            .getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
        return when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90
            ExifInterface.ORIENTATION_ROTATE_180 -> 180
            ExifInterface.ORIENTATION_ROTATE_270 -> 270
            ExifInterface.ORIENTATION_NORMAL, ExifInterface.ORIENTATION_UNDEFINED -> 0
            else -> 0
        }
    }

    private fun decodeFrame(file: File, width: Int, height: Int): Bitmap {
        val bitmap = BitmapFactory.decodeFile(
            file.absolutePath,
            BitmapFactory.Options().apply {
                inPreferredConfig = Bitmap.Config.ARGB_8888
                inMutable = false
            }
        ) ?: error("Không giải mã được JPEG nguồn Luna Nova: ${file.name}")
        if (bitmap.width == width && bitmap.height == height) return bitmap
        val cropped = Bitmap.createBitmap(bitmap, 0, 0, width, height)
        if (!bitmap.isRecycled) bitmap.recycle()
        return cropped
    }

    private fun rgbToYuv420(
        pixels: IntArray,
        width: Int,
        height: Int,
        yPlane: ByteArray,
        uPlane: ByteArray,
        vPlane: ByteArray
    ) {
        var yIndex = 0
        var uvIndex = 0
        for (row in 0 until height step 2) {
            val row0 = row * width
            val row1 = row0 + width
            for (column in 0 until width step 2) {
                var uSum = 0
                var vSum = 0
                for (dy in 0..1) {
                    val rowOffset = if (dy == 0) row0 else row1
                    for (dx in 0..1) {
                        val color = pixels[rowOffset + column + dx]
                        val red = (color shr 16) and 0xff
                        val green = (color shr 8) and 0xff
                        val blue = color and 0xff
                        yPlane[yIndex++] =
                            ((77 * red + 150 * green + 29 * blue + 128) shr 8).coerceIn(0, 255).toByte()
                        uSum += (128 + ((-43 * red - 85 * green + 128 * blue) shr 8)).coerceIn(0, 255)
                        vSum += (128 + ((128 * red - 107 * green - 21 * blue) shr 8)).coerceIn(0, 255)
                    }
                }
                uPlane[uvIndex] = (uSum / 4).toByte()
                vPlane[uvIndex] = (vSum / 4).toByte()
                uvIndex++
            }
        }
    }
}
