package com.example.camui

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.ImageFormat
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.SystemClock
import android.provider.MediaStore
import android.util.Log
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Callable
import java.util.concurrent.Executor
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import kotlin.coroutines.resume
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.min
import kotlin.math.sqrt

/**
 * NightShot uses a multi-frame running average to reduce sensor/JPEG noise.
 * Star Trails uses a per-channel lighten/max composite so bright star positions
 * accumulate into trails. Processing is row-based and keeps only two RGB_565
 * frames in memory at a time.
 */
internal data class NightShotFrameCaptureResult(
    val success: Boolean,
    val sensorTimestampNanos: Long?,
    val jpegBytes: ByteArray? = null,
    val rotationDegrees: Int = 0,
    val failureReason: String? = null
)

object NightShotProcessor {
    private const val TAG = "FUJI_NIGHTSHOT"
    private const val MAX_OUTPUT_PIXELS = 108_000_000L
    private const val FRAME_CAPTURE_TIMEOUT_MS = 12_000L
    // Match the three-deep capture request queue. These workers only copy compressed JPEG
    // buffers and close ImageProxy promptly; a modest scheduling boost reduces camera callback
    // hold time without touching sensor exposure or the fusion algorithm.
    private val frameCaptureExecutor: ExecutorService = Executors.newFixedThreadPool(3) { runnable ->
        Thread({
            runCatching {
                android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_MORE_FAVORABLE)
            }
            runnable.run()
        }, "FujiFrameCapture").apply { isDaemon = true }
    }
    private val EXIF_TAGS = listOf(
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
        ExifInterface.TAG_FLASH
    )

    enum class MergeMode {
        NIGHT_SHOT,
        MILKY_WAY_STACK,
        STAR_TRAILS,
        HDR_BRACKET,
        FOCUS_STACK
    }

    private data class GrayLevel(
        val width: Int,
        val height: Int,
        val pixels: IntArray
    )

    private data class FlowTrack(val x: Float, val y: Float, val dx: Float, val dy: Float)

    private data class AlignmentTransform(
        val a: Float = 1f, val b: Float = 0f, val c: Float = 0f,
        val d: Float = 0f, val e: Float = 1f, val f: Float = 0f
    ) {
        fun sourceX(x: Float, y: Float): Float = a * x + b * y + c
        fun sourceY(x: Float, y: Float): Float = d * x + e * y + f
        companion object {
            fun translation(x: Float, y: Float) = AlignmentTransform(c = x, f = y)
        }
    }

    fun copyUriToFile(context: Context, uri: Uri, destination: File): Boolean =
        runCatching {
            destination.parentFile?.mkdirs()
            context.contentResolver.openInputStream(uri)?.use { input ->
// JPEG_INTERMEDIATE_ALLOWLIST: frame/merge/backup/rollback JPEG is an internal processing stage; CameraScreen runs WatermarkFinalizer before publishing the final capture.
                FileOutputStream(destination).use { output ->
                    input.copyTo(output)
                }
            } ?: error("Cannot read the first camera frame")
            destination.length() > 0L
        }.onFailure { Log.e(TAG, "Could not copy first frame", it) }.getOrDefault(false)

    internal suspend fun captureFrameToFile(
        capture: ImageCapture,
        destination: File,
        rotationOverrideDegrees: Int? = null
    ): NightShotFrameCaptureResult {
        val normalizedRotationOverride = rotationOverrideDegrees?.let { ((it % 360) + 360) % 360 }
            ?.takeIf { it == 0 || it == 90 || it == 180 || it == 270 }
        val rawCompanion = File(
            destination.parentFile,
            destination.nameWithoutExtension + "-discard.dng"
        )
        fun clearTemporaryFiles() {
            runCatching { destination.delete() }
            runCatching { rawCompanion.delete() }
        }
        val result = withTimeoutOrNull(FRAME_CAPTURE_TIMEOUT_MS) {
            suspendCancellableCoroutine<NightShotFrameCaptureResult> { continuation ->
                runCatching {
                    destination.parentFile?.mkdirs()
                    clearTemporaryFiles()
                    if (capture.outputFormat == ImageCapture.OUTPUT_FORMAT_RAW_JPEG) {
                        // RAW_SENSOR output preserves the native DNG as the sensor master. No computational JPEG model is attached.
                        // retain only their JPEG companion for fusion; temporary DNGs are deleted.
                        // JPEG_INTERMEDIATE_ALLOWLIST: RAW+JPEG capture JPEG is an internal stack source; final photo is rewritten through WatermarkFinalizer/ImageSink.
                        val rawOptions = ImageCapture.OutputFileOptions.Builder(rawCompanion).build()
                        // JPEG_INTERMEDIATE_ALLOWLIST: RAW+JPEG capture JPEG is an internal stack source; final photo is rewritten through WatermarkFinalizer/ImageSink.
                        val jpegOptions = ImageCapture.OutputFileOptions.Builder(destination).build()
                        var rawSaved = false
                        var jpegSaved = false
                        fun finishIfReady() {
                            if (rawSaved && jpegSaved && continuation.isActive) {
                                val rotationDegrees = normalizedRotationOverride
                                if (rotationDegrees != null && destination.isFile) {
                                    val orientation = when (rotationDegrees) {
                                        90 -> ExifInterface.ORIENTATION_ROTATE_90
                                        180 -> ExifInterface.ORIENTATION_ROTATE_180
                                        270 -> ExifInterface.ORIENTATION_ROTATE_270
                                        else -> ExifInterface.ORIENTATION_NORMAL
                                    }
                                    runCatching {
                                        ExifInterface(destination.absolutePath).apply {
                                            setAttribute(ExifInterface.TAG_ORIENTATION, orientation.toString())
                                            saveAttributes()
                                        }
                                    }.onFailure { Log.e(TAG, "Could not apply frozen rotation to RAW+JPEG companion", it) }
                                }
                                val success = destination.exists() && destination.length() > 0L
                                runCatching { rawCompanion.delete() }
                                continuation.resume(
                                    NightShotFrameCaptureResult(
                                        success = success,
                                        sensorTimestampNanos = null,
                                        failureReason = if (success) null else "RAW+JPEG callback completed but the JPEG companion is missing or empty"
                                    )
                                )
                            }
                        }
                        capture.takePicture(
                            rawOptions,
                            jpegOptions,
                            frameCaptureExecutor,
                            object : ImageCapture.OnImageSavedCallback {
                                override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                                    if (outputFileResults.imageFormat == ImageFormat.RAW_SENSOR) {
                                        rawSaved = rawCompanion.exists() && rawCompanion.length() > 0L
                                    } else {
                                        jpegSaved = destination.exists() && destination.length() > 0L
                                    }
                                    finishIfReady()
                                }

                                override fun onError(exception: ImageCaptureException) {
                                    Log.e(TAG, "RAW+JPEG burst frame capture failed", exception)
                                    clearTemporaryFiles()
                                    if (continuation.isActive) {
                                        continuation.resume(
                                            NightShotFrameCaptureResult(
                                                success = false,
                                                sensorTimestampNanos = null,
                                                failureReason = "RAW+JPEG ImageCaptureException: " +
                                                    (exception.message ?: exception.javaClass.simpleName)
                                            )
                                        )
                                    }
                                }
                            }
                        )
                    } else {
                        capture.takePicture(
                            frameCaptureExecutor,
                            object : ImageCapture.OnImageCapturedCallback() {
                                override fun onCaptureSuccess(image: ImageProxy) {
                                    // Read image metadata and plane bytes while the CameraX reader buffer is open.
                                    // Always close it, including when a vendor ImageProxy throws during metadata access.
                                    val frameData = try {
                                        runCatching {
                                            val imageInfo = image.imageInfo
                                            val plane = image.planes.firstOrNull()
                                                ?: error("Captured JPEG has no image plane")
                                            val buffer = plane.buffer.duplicate()
                                            val bytes = ByteArray(buffer.remaining()).apply { buffer.get(this) }
                                            Triple(imageInfo.timestamp, imageInfo.rotationDegrees, bytes)
                                        }.onFailure {
                                            Log.e(TAG, "Could not copy captured ImageProxy frame", it)
                                        }.getOrNull()
                                    } finally {
                                        runCatching { image.close() }
                                    }
                                    val timestampNanos = frameData?.first
                                    val cameraXRotationDegrees = frameData?.second ?: 0
                                    val rotationDegrees = normalizedRotationOverride ?: cameraXRotationDegrees
                                    val validJpeg = frameData?.third?.takeIf { it.isNotEmpty() }
                                    Log.i(TAG, "Stack frame rotationDegrees=$rotationDegrees cameraX=$cameraXRotationDegrees explicitOverride=${normalizedRotationOverride != null}")
                                    if (continuation.isActive) {
                                        continuation.resume(
                                            NightShotFrameCaptureResult(
                                                success = validJpeg != null,
                                                sensorTimestampNanos = if (validJpeg != null) timestampNanos else null,
                                                jpegBytes = validJpeg,
                                                rotationDegrees = rotationDegrees,
                                                failureReason = if (validJpeg == null) "ImageProxy returned no usable JPEG bytes or frame metadata" else null
                                            )
                                        )
                                    } else {
                                        clearTemporaryFiles()
                                    }
                                    if (validJpeg == null) {
                                        clearTemporaryFiles()
                                        Log.e(TAG, "Captured ImageProxy returned an empty JPEG buffer")
                                    }
                                }

                                override fun onError(exception: ImageCaptureException) {
                                    Log.e(TAG, "ImageProxy frame capture failed", exception)
                                    clearTemporaryFiles()
                                    if (continuation.isActive) {
                                        continuation.resume(
                                            NightShotFrameCaptureResult(
                                                success = false,
                                                sensorTimestampNanos = null,
                                                failureReason = "ImageCaptureException: " +
                                                    (exception.message ?: exception.javaClass.simpleName)
                                            )
                                        )
                                    }
                                }
                            }
                        )
                    }
                }.onFailure {
                    Log.e(TAG, "Could not start frame capture", it)
                    clearTemporaryFiles()
                    if (continuation.isActive) {
                        continuation.resume(
                            NightShotFrameCaptureResult(
                                success = false,
                                sensorTimestampNanos = null,
                                failureReason = it.message?.takeIf(String::isNotBlank)
                                    ?: it.javaClass.simpleName
                            )
                        )
                    }
                }
                continuation.invokeOnCancellation { clearTemporaryFiles() }
            }
        }
        if (result == null) {
            clearTemporaryFiles()
            Log.w(TAG, "Frame capture timed out after ${FRAME_CAPTURE_TIMEOUT_MS}ms")
            return NightShotFrameCaptureResult(
                success = false,
                sensorTimestampNanos = null,
                failureReason = "Capture timed out after ${FRAME_CAPTURE_TIMEOUT_MS}ms"
            )
        }
        if (!result.success) clearTemporaryFiles()
        return result
    }

    /**
     * Materializes a captured JPEG only after its burst has finished. RAW+JPEG paths
     * already write their internal JPEG companion and therefore return jpegBytes=null.
     */
    internal fun persistCapturedFrameToCache(
        destination: File,
        result: NightShotFrameCaptureResult
    ): Boolean {
        if (!result.success) return false
        val jpegBytes = result.jpegBytes
            ?: return destination.exists() && destination.length() > 0L
        return runCatching {
            check(jpegBytes.isNotEmpty()) { "Captured JPEG buffer is empty" }
            destination.parentFile?.mkdirs()
            // JPEG_INTERMEDIATE_ALLOWLIST: cache-only in-memory burst frame materialized after acquisition; final photo is still written through ImageSink/WatermarkFinalizer.
            FileOutputStream(destination).use { output ->
                output.write(jpegBytes)
            }
            val orientation = when (result.rotationDegrees) {
                90 -> ExifInterface.ORIENTATION_ROTATE_90
                180 -> ExifInterface.ORIENTATION_ROTATE_180
                270 -> ExifInterface.ORIENTATION_ROTATE_270
                else -> ExifInterface.ORIENTATION_NORMAL
            }
            ExifInterface(destination.absolutePath).apply {
                setAttribute(ExifInterface.TAG_ORIENTATION, orientation.toString())
                saveAttributes()
            }
            destination.exists() && destination.length() > 0L
        }.onFailure {
            Log.e(TAG, "Could not materialize buffered ImageProxy frame", it)
        }.getOrDefault(false)
    }

    /**
     * Star Trails needs the original CameraX failure cause so a closed graph can be
     * recovered before a new session is started. The JPEG is persisted only when
     * the capture callback and cache write both succeed.
     */
    internal suspend fun captureFrameToFileAndPersist(
        capture: ImageCapture,
        destination: File,
        rotationOverrideDegrees: Int? = null
    ): NightShotFrameCaptureResult {
        val result = captureFrameToFile(capture, destination, rotationOverrideDegrees)
        if (!result.success) return result
        return if (persistCapturedFrameToCache(destination, result)) {
            result
        } else {
            result.copy(
                success = false,
                failureReason = "CameraX frame was captured but could not be persisted to the temporary JPEG cache"
            )
        }
    }

    internal suspend fun captureFrameToFile(
        capture: ImageCapture,
        destination: File,
        @Suppress("UNUSED_PARAMETER") callbackExecutor: Executor
    ): Boolean {
        val result = captureFrameToFile(capture, destination)
        return persistCapturedFrameToCache(destination, result)
    }


    fun mergeFramesIntoUri(
        context: Context,
        frames: List<File>,
        destinationUri: Uri,
        mode: MergeMode,
        onFailure: ((String, Throwable?) -> Unit)? = null,
        onProgress: ((Int) -> Unit)? = null
    ): Boolean {
        if (mode == MergeMode.HDR_BRACKET) {
            val reason = "HDR processing is disabled by the NO-HDR policy"
            Log.w(TAG, "Merge rejected for $mode: $reason")
            runCatching { onFailure?.invoke(reason, null) }
            return false
        }
        if (mode !in setOf(
                MergeMode.NIGHT_SHOT,
                MergeMode.MILKY_WAY_STACK,
                MergeMode.STAR_TRAILS,
                MergeMode.FOCUS_STACK
            )
        ) {
            val reason = "Unsupported multi-frame mode: $mode"
            Log.e(TAG, reason)
            runCatching { onFailure?.invoke(reason, null) }
            return false
        }

        val invalidIndex = frames.indexOfFirst { !it.isFile || it.length() <= 0L }
        if (frames.size < 2 || invalidIndex >= 0) {
            val reason = if (frames.size < 2) {
                "Need at least 2 valid frames; received ${frames.size}"
            } else {
                "Frame ${invalidIndex + 1} is missing or empty"
            }
            Log.e(TAG, "Merge rejected for $mode: $reason")
            runCatching { onFailure?.invoke(reason, null) }
            return false
        }

        val prefix = when (mode) {
            MergeMode.STAR_TRAILS -> "star-"
            MergeMode.NIGHT_SHOT -> "night-shot-"
            MergeMode.MILKY_WAY_STACK -> "milky-way-"
            MergeMode.FOCUS_STACK -> "focus-"
            MergeMode.HDR_BRACKET -> "hdr-"
        }
        val tempOutput = File(context.cacheDir, "fuji-$prefix${System.nanoTime()}.jpg")
        val startMs = SystemClock.elapsedRealtime()
        var base: Bitmap? = null
        var alignmentReference: Bitmap? = null
        var alignmentReferenceState: AlignmentReferenceState? = null
        var publishing = false
        var stage = "initializing merge"
        var stageStartedAt = startMs
        var stageDeadlineMs = startMs
        val durations = linkedMapOf<String, Long>()
        var decodeMs = 0L
        var alignmentMs = 0L
        var fusionMs = 0L
        var encodeMs = 0L
        var publishMs = 0L

        fun finishStage() {
            if (stage == "initializing merge") return
            durations[stage] = (SystemClock.elapsedRealtime() - stageStartedAt).coerceAtLeast(0L)
        }
        fun beginStage(name: String, budgetMs: Long) {
            finishStage()
            stage = name
            stageStartedAt = SystemClock.elapsedRealtime()
            stageDeadlineMs = stageStartedAt +
                (budgetMs.coerceAtLeast(250L) * Tuning.CAPTURE_STAGE_WATCHDOG_FACTOR)
        }
        fun checkStage() {
            val now = SystemClock.elapsedRealtime()
            if (now > stageDeadlineMs) {
                error("Capture stage '$stage' exceeded its bounded processing budget")
            }
        }

        return try {
            if (mode == MergeMode.NIGHT_SHOT || mode == MergeMode.MILKY_WAY_STACK) {
                beginStage("verify same-exposure burst (NO HDR)", Tuning.CAPTURE_EXIF_BUDGET_MS)
                ensureNoHdrExposureConsistency(frames.map(::readExif))
                checkStage()
            }

            beginStage("read reference EXIF", Tuning.CAPTURE_EXIF_BUDGET_MS)
            val referenceExif = readExif(frames.first())
            checkStage()

            val maxPixels = when (mode) {
                MergeMode.FOCUS_STACK -> 16_000_000L
                MergeMode.MILKY_WAY_STACK -> 60_000_000L
                MergeMode.NIGHT_SHOT -> MAX_OUTPUT_PIXELS
                MergeMode.STAR_TRAILS -> MAX_OUTPUT_PIXELS
                MergeMode.HDR_BRACKET -> error("HDR is disabled")
            }
            beginStage("decode reference frame", Tuning.CAPTURE_DECODE_BUDGET_MS)
            val decodeStarted = SystemClock.elapsedRealtime()
            base = decodeUpright(
                frames.first(),
                null,
                null,
                maxPixels,
                mutable = true
            ) ?: error("Could not decode first frame")
            decodeMs += SystemClock.elapsedRealtime() - decodeStarted
            checkStage()

            val width = base!!.width
            val height = base!!.height
            require(width >= 3 && height >= 3) { "Reference frame is too small" }
            val oldRow = IntArray(width)
            val newRow = IntArray(width)
            val upperRow = IntArray(width)
            val lowerRow = IntArray(width)
            val bestScores = if (mode == MergeMode.FOCUS_STACK) ByteArray(width * height) else null

            if (mode != MergeMode.STAR_TRAILS) {
                alignmentReference = makeAlignmentThumbnail(base!!)
                alignmentReferenceState = preparePyramidalAlignmentReference(alignmentReference!!)
            }

            if (bestScores != null) {
                beginStage("initialize focus sharpness map", Tuning.CAPTURE_ALIGN_BUDGET_MS)
                for (y in 0 until height) {
                    if (y % 64 == 0) checkStage()
                    base!!.getPixels(newRow, 0, width, 0, y, width, 1)
                    base!!.getPixels(upperRow, 0, width, 0, (y - 1).coerceAtLeast(0), width, 1)
                    base!!.getPixels(lowerRow, 0, width, 0, (y + 1).coerceAtMost(height - 1), width, 1)
                    for (x in 0 until width) {
                        bestScores[y * width + x] =
                            focusSharpnessScore(newRow, upperRow, lowerRow, x, width).toByte()
                    }
                }
            }

            val mergeCount = (frames.size - 1).coerceAtLeast(1)
            for (frameIndex in 1 until frames.size) {
                beginStage("decode frame ${frameIndex + 1}/${frames.size}", Tuning.CAPTURE_DECODE_BUDGET_MS)
                val decodeFrameStarted = SystemClock.elapsedRealtime()
                val current = decodeUpright(frames[frameIndex], width, height, maxPixels)
                    ?: error("Could not decode frame ${frameIndex + 1}")
                decodeMs += SystemClock.elapsedRealtime() - decodeFrameStarted
                checkStage()
                try {
                    beginStage("align frame ${frameIndex + 1}/${frames.size}", Tuning.CAPTURE_ALIGN_BUDGET_MS)
                    val alignmentStarted = SystemClock.elapsedRealtime()
                    val transform = if (mode == MergeMode.STAR_TRAILS) {
                        AlignmentTransform()
                    } else {
                        estimatePyramidalLucasKanade(alignmentReferenceState!!, current)
                    }
                    alignmentMs += SystemClock.elapsedRealtime() - alignmentStarted
                    checkStage()
                    val shiftX = transform.c.roundToInt().coerceIn(-width / 12, width / 12)
                    val shiftY = transform.f.roundToInt().coerceIn(-height / 12, height / 12)

                    beginStage("fuse frame ${frameIndex + 1}/${frames.size}", Tuning.CAPTURE_FUSION_BUDGET_MS)
                    val fusionStarted = SystemClock.elapsedRealtime()
                    val progressInterval = (height / 8).coerceAtLeast(1)
                    for (y in 0 until height) {
                        if (y % progressInterval == 0) {
                            checkStage()
                            val fraction = (frameIndex - 1 + y.toFloat() / height) / mergeCount
                            runCatching { onProgress?.invoke((5 + fraction * 90f).toInt()) }
                        }
                        val sourceY = (y + shiftY).coerceIn(0, height - 1)
                        base!!.getPixels(oldRow, 0, width, 0, y, width, 1)
                        current.getPixels(newRow, 0, width, 0, sourceY, width, 1)
                        if (bestScores != null) {
                            current.getPixels(upperRow, 0, width, 0, (sourceY - 1).coerceAtLeast(0), width, 1)
                            current.getPixels(lowerRow, 0, width, 0, (sourceY + 1).coerceAtMost(height - 1), width, 1)
                        }
                        for (x in 0 until width) {
                            val sourceX = (x + shiftX).coerceIn(0, width - 1)
                            val old = oldRow[x]
                            val fresh = newRow[sourceX]
                            val ar = (old ushr 16) and 0xFF
                            val ag = (old ushr 8) and 0xFF
                            val ab = old and 0xFF
                            val br = (fresh ushr 16) and 0xFF
                            val bg = (fresh ushr 8) and 0xFF
                            val bb = fresh and 0xFF

                            when (mode) {
                                MergeMode.STAR_TRAILS -> {
                                    val oldLuma = luma(ar, ag, ab)
                                    val newLuma = luma(br, bg, bb)
                                    if (newLuma >= STAR_TRAIL_MIN_LUMA &&
                                        newLuma >= oldLuma + STAR_TRAIL_MIN_DELTA
                                    ) {
                                        oldRow[x] = packRgb(max(ar, br), max(ag, bg), max(ab, bb))
                                    }
                                }
                                MergeMode.NIGHT_SHOT, MergeMode.MILKY_WAY_STACK -> {
                                    val oldLuma = luma(ar, ag, ab)
                                    val newLuma = luma(br, bg, bb)
                                    val lumaDelta = kotlin.math.abs(oldLuma - newLuma)
                                    val colorDelta = max(
                                        kotlin.math.abs(ar - br),
                                        max(kotlin.math.abs(ag - bg), kotlin.math.abs(ab - bb))
                                    )
                                    val threshold = (22 + (oldLuma + newLuma) / 36).coerceIn(22, 34)
                                    when {
                                        lumaDelta <= threshold && colorDelta <= threshold * 2 -> {
                                            val divisor = frameIndex + 1
                                            oldRow[x] = packRgb(
                                                (ar * frameIndex + br) / divisor,
                                                (ag * frameIndex + bg) / divisor,
                                                (ab * frameIndex + bb) / divisor
                                            )
                                        }
                                        lumaDelta <= threshold * 2 && colorDelta <= threshold * 3 -> {
                                            oldRow[x] = packRgb(
                                                (ar * 7 + br) / 8,
                                                (ag * 7 + bg) / 8,
                                                (ab * 7 + bb) / 8
                                            )
                                        }
                                        else -> Unit
                                    }
                                }
                                MergeMode.FOCUS_STACK -> {
                                    val score = focusSharpnessScore(newRow, upperRow, lowerRow, sourceX, width)
                                    val index = y * width + x
                                    val previous = bestScores!![index].toInt() and 0xFF
                                    if (score > previous) {
                                        oldRow[x] = fresh
                                        bestScores[index] = score.toByte()
                                    }
                                }
                                MergeMode.HDR_BRACKET -> error("HDR is disabled")
                            }
                        }
                        base!!.setPixels(oldRow, 0, width, 0, y, width, 1)
                    }
                    fusionMs += SystemClock.elapsedRealtime() - fusionStarted
                    checkStage()
                } finally {
                    current.recycle()
                }
            }

            if (mode == MergeMode.MILKY_WAY_STACK) {
                beginStage("preserve existing star cores", Tuning.CAPTURE_DETAIL_BUDGET_MS)
                enhanceNightStarPeaks(base!!)
            }

            if (mode == MergeMode.NIGHT_SHOT) {
                beginStage("ONNX detail restoration and denoising", Tuning.CAPTURE_DETAIL_BUDGET_MS)
                val fusedNightBitmap = base
                    ?: error("Night Shot fusion produced no base bitmap for ONNX.")
                val aiStartedAt = SystemClock.elapsedRealtime()
                base = LunaNovaAiRuntime.enhanceBlocking(
                    context = context,
                    input = fusedNightBitmap,
                    recycleInput = true
                ) { done, total ->
                    // Enforce the existing bounded detail-stage budget during inference,
                    // not only after the complete ONNX image has finished.
                    checkStage()
                    val aiProgress = 82 + (done * 13 / total.coerceAtLeast(1))
                    runCatching { onProgress?.invoke(aiProgress.coerceIn(82, 95)) }
                }
                check(base!!.width == width && base!!.height == height) {
                    "ONNX Night Shot post-process changed the fused image dimensions."
                }
                checkStage()
                Log.i(
                    TAG,
                    "ONNX_NIGHT_SHOT_RESTORATION_COMPLETE mode=$mode model=lunanova.onnx " +
                        "elapsedMs=${SystemClock.elapsedRealtime() - aiStartedAt} " +
                        "size=${base!!.width}x${base!!.height} runtime=${LunaNovaAiRuntime.status()}"
                )
            }

            runCatching { onProgress?.invoke(96) }
            beginStage("encode merged JPEG", Tuning.CAPTURE_ENCODE_BUDGET_MS)
            val encodeStarted = SystemClock.elapsedRealtime()
            FileOutputStream(tempOutput).use { output ->
                check(base!!.compress(Bitmap.CompressFormat.JPEG, 96, output)) {
                    "Could not encode merged image"
                }
                output.flush()
                output.fd.sync()
            }
            writeExif(tempOutput, referenceExif)
            encodeMs = SystemClock.elapsedRealtime() - encodeStarted
            checkStage()

            beginStage("write merged JPEG to MediaStore", Tuning.CAPTURE_PUBLISH_BUDGET_MS)
            val publishStarted = SystemClock.elapsedRealtime()
            publishing = true
            context.contentResolver.openOutputStream(destinationUri, "wt")?.use { output ->
                tempOutput.inputStream().use { input -> input.copyTo(output) }
                output.flush()
            } ?: error("Could not write merged image to MediaStore")

            beginStage("verify merged JPEG", Tuning.CAPTURE_VERIFY_BUDGET_MS)
            val verification = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            val readable = context.contentResolver.openInputStream(destinationUri)?.use { input ->
                BitmapFactory.decodeStream(input, null, verification)
                true
            } ?: false
            check(readable && verification.outWidth >= 3 && verification.outHeight >= 3) {
                "Merged output could not be reopened as a valid JPEG"
            }
            checkStage()
            if (destinationUri.authority != context.packageName + ".fileprovider") {
                context.contentResolver.update(
                    destinationUri,
                    ContentValues().apply { put(MediaStore.Images.Media.ORIENTATION, 0) },
                    null,
                    null
                )
            }
            publishing = false
            publishMs = SystemClock.elapsedRealtime() - publishStarted
            finishStage()
            runCatching { onProgress?.invoke(100) }
            val totalMs = SystemClock.elapsedRealtime() - startMs
            Log.i(
                TAG,
                "Merged ${frames.size} frames as $mode at ${width}x${height}; " +
                    "decode=${decodeMs}ms align=${alignmentMs}ms fusion=${fusionMs}ms " +
                    "encode=${encodeMs}ms publish=${publishMs}ms total=${totalMs}ms; " +
                    "stages=$durations"
            )
            true
        } catch (failure: Throwable) {
            if (publishing) {
                runCatching {
                    context.contentResolver.openOutputStream(destinationUri, "wt")?.use { output ->
                        frames.first().inputStream().use { it.copyTo(output) }
                        output.flush()
                    } ?: error("Could not restore the original first frame after merge failure")
                }.onFailure { Log.e(TAG, "Could not restore original JPEG after merge publish failure", it) }
            }
            runCatching { finishStage() }
            val elapsed = SystemClock.elapsedRealtime() - startMs
            val reason = failure.message?.takeIf { it.isNotBlank() } ?: failure.javaClass.simpleName
            Log.e(
                TAG,
                "Multi-frame merge failed for $mode at stage=$stage after ${elapsed}ms; " +
                    "decode=$decodeMs align=$alignmentMs fusion=$fusionMs encode=$encodeMs publish=$publishMs; " +
                    "stages=$durations; reason=$reason",
                failure
            )
            runCatching { onFailure?.invoke(reason, failure) }
            false
        } finally {
            alignmentReference?.recycle()
            base?.recycle()
            runCatching { tempOutput.delete() }
        }
    }

    private fun ensureNoHdrExposureConsistency(frames: List<Map<String, String>>) {
        require(frames.size >= 2) { "NO_HDR_REJECTED: at least two EXIF records are required." }
        fun parseRational(value: String?): Double? {
            val raw = value?.trim()?.takeIf { it.isNotEmpty() } ?: return null
            val parts = raw.split('/')
            return runCatching {
                if (parts.size == 2) {
                    val numerator = parts[0].trim().toDouble()
                    val denominator = parts[1].trim().toDouble()
                    if (denominator == 0.0) null else numerator / denominator
                } else raw.toDouble()
            }.getOrNull()?.takeIf { it.isFinite() && it > 0.0 }
        }
        val exposureIsoProducts = frames.map { tags ->
            val exposure = parseRational(tags[ExifInterface.TAG_EXPOSURE_TIME])
                ?: error("NO_HDR_REJECTED: EXIF ExposureTime is missing in one or more frames.")
            val iso = parseRational(tags[ExifInterface.TAG_ISO_SPEED_RATINGS])
                ?: error("NO_HDR_REJECTED: EXIF ISO is missing in one or more frames.")
            exposure * iso
        }
        val minimum = exposureIsoProducts.minOrNull() ?: error("NO_HDR_REJECTED: missing exposure values.")
        val maximum = exposureIsoProducts.maxOrNull() ?: error("NO_HDR_REJECTED: missing exposure values.")
        require(minimum > 0.0 && maximum / minimum <= 1.12) {
            "NO_HDR_REJECTED: burst exposure/ISO differs by more than 12%; no exposure compensation or HDR fusion is allowed."
        }
    }

    private fun focusSharpnessScore(
        centerRow: IntArray,
        upperRow: IntArray,
        lowerRow: IntArray,
        x: Int,
        width: Int
    ): Int {
        val left = luma(centerRow[(x - 1).coerceAtLeast(0)])
        val right = luma(centerRow[(x + 1).coerceAtMost(width - 1)])
        val up = luma(upperRow[x])
        val down = luma(lowerRow[x])
        return (kotlin.math.abs(left - right) + kotlin.math.abs(up - down)).coerceIn(0, 255)
    }

    private data class NightStarPeak(val x: Int, val y: Int, val brightness: Int)

    private fun enhanceNightStarPeaks(bitmap: Bitmap) {
        val width = bitmap.width
        val height = bitmap.height
        if (width < 5 || height < 5) return

        val above = IntArray(width)
        val center = IntArray(width)
        val below = IntArray(width)
        val candidates = ArrayList<NightStarPeak>(512)
        for (y in 1 until height - 1) {
            bitmap.getPixels(above, 0, width, 0, y - 1, width, 1)
            bitmap.getPixels(center, 0, width, 0, y, width, 1)
            bitmap.getPixels(below, 0, width, 0, y + 1, width, 1)
            for (x in 1 until width - 1) {
                val brightness = luma(center[x])
                if (brightness < 190) continue
                val brightestNeighbour = maxOf(
                    luma(above[x - 1]), luma(above[x]), luma(above[x + 1]),
                    luma(center[x - 1]), luma(center[x + 1]),
                    luma(below[x - 1]), luma(below[x]), luma(below[x + 1])
                )
                if (brightness - brightestNeighbour >= 14) {
                    candidates.add(NightStarPeak(x, y, brightness))
                }
            }
        }
        if (candidates.isEmpty()) return

        val strongest = candidates.sortedByDescending { it.brightness }.take(1_200)
        val arm = (min(width, height) / 1_000f).coerceIn(2.5f, 8f)
        val canvas = android.graphics.Canvas(bitmap)
        val glowPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(34, 255, 250, 230)
            style = android.graphics.Paint.Style.FILL
        }
        val rayPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(96, 255, 255, 248)
            style = android.graphics.Paint.Style.STROKE
            strokeCap = android.graphics.Paint.Cap.ROUND
            strokeWidth = (arm * 0.30f).coerceAtLeast(1f)
        }
        val fineRayPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(48, 220, 238, 255)
            style = android.graphics.Paint.Style.STROKE
            strokeCap = android.graphics.Paint.Cap.ROUND
            strokeWidth = (arm * 0.16f).coerceAtLeast(0.7f)
        }
        strongest.forEach { star ->
            val strength = ((star.brightness - 190) / 65f).coerceIn(0.35f, 1f)
            val radius = arm * (0.75f + strength * 0.55f)
            val x = star.x.toFloat()
            val y = star.y.toFloat()
            canvas.drawCircle(x, y, radius * 1.25f, glowPaint)
            canvas.drawLine(x - radius * 2.2f, y, x + radius * 2.2f, y, rayPaint)
            canvas.drawLine(x, y - radius * 2.2f, x, y + radius * 2.2f, rayPaint)
            canvas.drawLine(x - radius, y - radius, x + radius, y + radius, fineRayPaint)
            canvas.drawLine(x - radius, y + radius, x + radius, y - radius, fineRayPaint)
        }
        Log.i(TAG, "Enhanced ${strongest.size} existing star point sources with restrained peak highlights")
    }

    private const val ALIGNMENT_MAX_DIMENSION = 128
    private const val ALIGNMENT_MAX_SHIFT = 6
    private const val STAR_TRAIL_MIN_LUMA = 22
    private const val STAR_TRAIL_MIN_DELTA = 5
    private const val ALIGNMENT_LK_MAX_FEATURES = 96
    private const val ALIGNMENT_LK_WINDOW_RADIUS = 3
    private const val ALIGNMENT_LK_ITERATIONS = 5

    private data class AlignmentReferenceState(
        val thumbnail: Bitmap,
        val pyramid: List<GrayLevel>,
        val features: List<Pair<Int, Int>>
    )

    private fun preparePyramidalAlignmentReference(thumbnail: Bitmap): AlignmentReferenceState {
        val pyramid = buildGrayPyramid(thumbnail)
        val features = if (pyramid.size >= 2) detectShiTomasiFeatures(pyramid.first()) else emptyList()
        return AlignmentReferenceState(thumbnail, pyramid, features)
    }

    /**
     * Sparse pyramidal Lucas-Kanade on a small luminance thumbnail.
     * The reference pyramid and Shi–Tomasi points are prepared once per 2.0 stack.
     */
    private fun estimatePyramidalLucasKanade(
        reference: AlignmentReferenceState,
        currentFrame: Bitmap
    ): AlignmentTransform {
        val referenceThumbnail = reference.thumbnail
        val currentThumbnail = makeAlignmentThumbnail(currentFrame)
        try {
            val width = referenceThumbnail.width
            val height = referenceThumbnail.height
            if (currentThumbnail.width != width || currentThumbnail.height != height ||
                width < 48 || height < 48
            ) {
                val shift = estimateGlobalTranslation(referenceThumbnail, currentFrame)
                return AlignmentTransform.translation(shift.first.toFloat(), shift.second.toFloat())
            }

            val referencePyramid = reference.pyramid
            val currentPyramid = buildGrayPyramid(currentThumbnail)
            if (referencePyramid.size < 2 || currentPyramid.size != referencePyramid.size ||
                reference.features.size < 8
            ) {
                val shift = estimateGlobalTranslation(referenceThumbnail, currentFrame)
                return AlignmentTransform.translation(shift.first.toFloat(), shift.second.toFloat())
            }

            val tracks = ArrayList<FlowTrack>(reference.features.size)
            for ((x, y) in reference.features) {
                trackPyramidalLucasKanade(referencePyramid, currentPyramid, x, y)?.let {
                    tracks.add(FlowTrack(x.toFloat(), y.toFloat(), it.first, it.second))
                }
            }
            val translation = robustTranslationConsensus(tracks)
            if (translation == null) {
                val shift = estimateGlobalTranslation(referenceThumbnail, currentFrame)
                return AlignmentTransform.translation(shift.first.toFloat(), shift.second.toFloat())
            }

            val scaleX = currentFrame.width.toFloat() / width
            val scaleY = currentFrame.height.toFloat() / height
            val affine = fitRobustAffineTransform(tracks, translation) ?: return AlignmentTransform.translation(
                translation.first * scaleX, translation.second * scaleY
            )
            // Convert thumbnail coordinates to full-resolution pixel coordinates.
            return AlignmentTransform(
                a = affine[0],
                b = affine[1] * scaleX / scaleY,
                c = affine[2] * scaleX,
                d = affine[3] * scaleY / scaleX,
                e = affine[4],
                f = affine[5] * scaleY
            )
        } finally {
            currentThumbnail.recycle()
        }
    }

    private fun fitRobustAffineTransform(
        tracks: List<FlowTrack>,
        seedTranslation: Pair<Float, Float>
    ): FloatArray? {
        if (tracks.size < 8) return null
        var inliers = tracks.filter {
            kotlin.math.abs(it.dx - seedTranslation.first) <= 2.5f &&
                kotlin.math.abs(it.dy - seedTranslation.second) <= 2.5f
        }
        if (inliers.size < 8) return null

        fun solve(values: List<FlowTrack>, useX: Boolean): DoubleArray? {
            val matrix = Array(3) { DoubleArray(4) }
            for (track in values) {
                val x = track.x.toDouble()
                val y = track.y.toDouble()
                val target = if (useX) (track.x + track.dx).toDouble()
                    else (track.y + track.dy).toDouble()
                val row = doubleArrayOf(x, y, 1.0)
                for (i in 0..2) {
                    for (j in 0..2) matrix[i][j] += row[i] * row[j]
                    matrix[i][3] += row[i] * target
                }
            }
            for (column in 0..2) {
                var pivot = column
                for (row in column + 1..2) {
                    if (kotlin.math.abs(matrix[row][column]) >
                        kotlin.math.abs(matrix[pivot][column])
                    ) pivot = row
                }
                if (kotlin.math.abs(matrix[pivot][column]) < 1e-8) return null
                val temp = matrix[column]
                matrix[column] = matrix[pivot]
                matrix[pivot] = temp
                val divisor = matrix[column][column]
                for (j in column..3) matrix[column][j] /= divisor
                for (row in 0..2) {
                    if (row == column) continue
                    val factor = matrix[row][column]
                    for (j in column..3) matrix[row][j] -= factor * matrix[column][j]
                }
            }
            return doubleArrayOf(matrix[0][3], matrix[1][3], matrix[2][3])
        }

        var coefficientsX: DoubleArray? = null
        var coefficientsY: DoubleArray? = null
        repeat(3) {
            coefficientsX = solve(inliers, true) ?: return null
            coefficientsY = solve(inliers, false) ?: return null
            val ax = coefficientsX!!
            val ay = coefficientsY!!
            val refined = inliers.filter { track ->
                val predictedX = ax[0] * track.x + ax[1] * track.y + ax[2]
                val predictedY = ay[0] * track.x + ay[1] * track.y + ay[2]
                val errorX = predictedX - (track.x + track.dx)
                val errorY = predictedY - (track.y + track.dy)
                errorX * errorX + errorY * errorY <= 2.4 * 2.4
            }
            if (refined.size < 8) return null
            inliers = refined
        }

        val x = coefficientsX ?: return null
        val y = coefficientsY ?: return null
        val a = x[0].toFloat()
        val b = x[1].toFloat()
        val c = x[2].toFloat()
        val d = y[0].toFloat()
        val e = y[1].toFloat()
        val f = y[2].toFloat()
        val determinant = a * e - b * d
        if (!listOf(a, b, c, d, e, f, determinant).all { it.isFinite() }) return null
        if (a !in 0.94f..1.06f || e !in 0.94f..1.06f ||
            kotlin.math.abs(b) > 0.05f || kotlin.math.abs(d) > 0.05f ||
            determinant !in 0.88f..1.12f ||
            kotlin.math.abs(c) > 10f || kotlin.math.abs(f) > 10f
        ) return null
        return floatArrayOf(a, b, c, d, e, f)
    }

    private fun buildGrayPyramid(bitmap: Bitmap): List<GrayLevel> {
        val colors = IntArray(bitmap.width * bitmap.height)
        bitmap.getPixels(colors, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
        var width = bitmap.width
        var height = bitmap.height
        var gray = IntArray(colors.size) { index -> luma(colors[index]) }
        val pyramid = ArrayList<GrayLevel>(3)
        pyramid.add(GrayLevel(width, height, gray))

        while (pyramid.size < 3 && min(width, height) >= 48) {
            val nextWidth = width / 2
            val nextHeight = height / 2
            val next = IntArray(nextWidth * nextHeight)
            for (y in 0 until nextHeight) {
                val sourceRow = y * 2 * width
                val targetRow = y * nextWidth
                for (x in 0 until nextWidth) {
                    val source = sourceRow + x * 2
                    next[targetRow + x] = (
                        gray[source] + gray[source + 1] +
                            gray[source + width] + gray[source + width + 1]
                        ) / 4
                }
            }
            width = nextWidth
            height = nextHeight
            gray = next
            pyramid.add(GrayLevel(width, height, gray))
        }
        return pyramid
    }

    private fun detectShiTomasiFeatures(level: GrayLevel): List<Pair<Int, Int>> {
        data class Candidate(val x: Int, val y: Int, val score: Float)

        val width = level.width
        val height = level.height
        val pixels = level.pixels
        val candidates = ArrayList<Candidate>()
        val radius = 2
        for (y in radius + 1 until height - radius - 1 step 2) {
            for (x in radius + 1 until width - radius - 1 step 2) {
                var xx = 0f
                var xy = 0f
                var yy = 0f
                for (dy in -radius..radius) {
                    val row = (y + dy) * width
                    for (dx in -radius..radius) {
                        val index = row + x + dx
                        val gx = (pixels[index + 1] - pixels[index - 1]) * 0.5f
                        val gy = (pixels[index + width] - pixels[index - width]) * 0.5f
                        xx += gx * gx
                        xy += gx * gy
                        yy += gy * gy
                    }
                }
                val trace = xx + yy
                val discriminant = kotlin.math.sqrt(
                    ((xx - yy) * (xx - yy) + 4f * xy * xy).coerceAtLeast(0f)
                )
                val score = (trace - discriminant) * 0.5f
                if (score > 40f) candidates.add(Candidate(x, y, score))
            }
        }

        candidates.sortByDescending { it.score }
        val selected = ArrayList<Pair<Int, Int>>(ALIGNMENT_LK_MAX_FEATURES)
        val minDistanceSquared = 36
        for (candidate in candidates) {
            if (selected.none { (x, y) ->
                    val dx = x - candidate.x
                    val dy = y - candidate.y
                    dx * dx + dy * dy < minDistanceSquared
                }
            ) {
                selected.add(candidate.x to candidate.y)
                if (selected.size >= ALIGNMENT_LK_MAX_FEATURES) break
            }
        }
        return selected
    }

    private fun trackPyramidalLucasKanade(
        reference: List<GrayLevel>,
        current: List<GrayLevel>,
        originalX: Int,
        originalY: Int
    ): Pair<Float, Float>? {
        val maxLevel = min(reference.size, current.size) - 1
        var flowX = 0f
        var flowY = 0f
        val radius = ALIGNMENT_LK_WINDOW_RADIUS

        for (level in maxLevel downTo 0) {
            if (level < maxLevel) {
                flowX *= 2f
                flowY *= 2f
            }
            val scale = (1 shl level).toFloat()
            val referenceLevel = reference[level]
            val currentLevel = current[level]
            val pointX = originalX / scale
            val pointY = originalY / scale
            if (pointX < radius + 2 || pointY < radius + 2 ||
                pointX >= referenceLevel.width - radius - 2 ||
                pointY >= referenceLevel.height - radius - 2
            ) return null

            var meanError = Float.MAX_VALUE
            for (iteration in 0 until ALIGNMENT_LK_ITERATIONS) {
                var a11 = 0f
                var a12 = 0f
                var a22 = 0f
                var b1 = 0f
                var b2 = 0f
                var errorSum = 0f
                var samples = 0

                for (dy in -radius..radius) {
                    for (dx in -radius..radius) {
                        val rx = pointX + dx
                        val ry = pointY + dy
                        val template = sampleGray(referenceLevel, rx, ry)
                        val gradientX = (
                            sampleGray(referenceLevel, rx + 1f, ry) -
                                sampleGray(referenceLevel, rx - 1f, ry)
                            ) * 0.5f
                        val gradientY = (
                            sampleGray(referenceLevel, rx, ry + 1f) -
                                sampleGray(referenceLevel, rx, ry - 1f)
                            ) * 0.5f
                        val warped = sampleGrayBilinear(
                            currentLevel,
                            rx + flowX,
                            ry + flowY
                        )
                        val residual = warped - template
                        a11 += gradientX * gradientX
                        a12 += gradientX * gradientY
                        a22 += gradientY * gradientY
                        b1 += gradientX * residual
                        b2 += gradientY * residual
                        errorSum += kotlin.math.abs(residual)
                        samples++
                    }
                }

                val determinant = a11 * a22 - a12 * a12
                if (!determinant.isFinite() || determinant < 1e-3f) return null
                val deltaX = (-a22 * b1 + a12 * b2) / determinant
                val deltaY = (a12 * b1 - a11 * b2) / determinant
                if (!deltaX.isFinite() || !deltaY.isFinite()) return null
                flowX += deltaX
                flowY += deltaY
                meanError = errorSum / samples.coerceAtLeast(1)
                if (kotlin.math.abs(deltaX) + kotlin.math.abs(deltaY) < 0.02f) break
                if (kotlin.math.abs(flowX) > 8f || kotlin.math.abs(flowY) > 8f) return null
            }
            if (meanError > 48f) return null
        }

        return if (flowX.isFinite() && flowY.isFinite()) flowX to flowY else null
    }

    private fun sampleGray(level: GrayLevel, x: Float, y: Float): Float {
        val px = x.roundToInt().coerceIn(0, level.width - 1)
        val py = y.roundToInt().coerceIn(0, level.height - 1)
        return level.pixels[py * level.width + px].toFloat()
    }

    private fun sampleGrayBilinear(level: GrayLevel, x: Float, y: Float): Float {
        if (x < 0f || y < 0f || x >= level.width - 1 || y >= level.height - 1) {
            return 0f
        }
        val x0 = x.toInt()
        val y0 = y.toInt()
        val xWeight = x - x0
        val yWeight = y - y0
        val index = y0 * level.width + x0
        val top = level.pixels[index] * (1f - xWeight) +
            level.pixels[index + 1] * xWeight
        val bottom = level.pixels[index + level.width] * (1f - xWeight) +
            level.pixels[index + level.width + 1] * xWeight
        return top * (1f - yWeight) + bottom * yWeight
    }

    /** RANSAC-style translation consensus; independently moving features are discarded. */
    private fun robustTranslationConsensus(tracks: List<FlowTrack>): Pair<Float, Float>? {
        if (tracks.size < 8) return null
        var bestInliers = emptyList<FlowTrack>()
        val threshold = 1.8f
        for (candidate in tracks) {
            val inliers = tracks.filter {
                kotlin.math.abs(it.dx - candidate.dx) <= threshold &&
                    kotlin.math.abs(it.dy - candidate.dy) <= threshold
            }
            if (inliers.size > bestInliers.size) bestInliers = inliers
        }
        if (bestInliers.size < max(8, tracks.size / 5)) return null

        fun median(values: List<Float>): Float {
            val sorted = values.sorted()
            val middle = sorted.size / 2
            return if (sorted.size % 2 == 0) {
                (sorted[middle - 1] + sorted[middle]) * 0.5f
            } else sorted[middle]
        }

        return median(bestInliers.map { it.dx }) to median(bestInliers.map { it.dy })
    }

    private fun luma(red: Int, green: Int, blue: Int): Int =
        (red * 3 + green * 6 + blue) / 10

    private fun makeAlignmentThumbnail(source: Bitmap): Bitmap {
        val scale = min(
            1f,
            ALIGNMENT_MAX_DIMENSION.toFloat() / max(source.width, source.height).toFloat()
        )
        val width = (source.width * scale).toInt().coerceAtLeast(32)
        val height = (source.height * scale).toInt().coerceAtLeast(32)
        return Bitmap.createScaledBitmap(source, width, height, true)
    }

    /**
     * Estimates a small global translation using luminance gradients on a thumbnail.
     * Gradients are less sensitive to exposure changes between auto-exposed night frames.
     * The returned shift tells the merger which source pixel to read for each reference pixel.
     */
    private fun estimateGlobalTranslation(
        referenceThumbnail: Bitmap,
        currentFrame: Bitmap
    ): Pair<Int, Int> {
        val thumbnail = makeAlignmentThumbnail(currentFrame)
        try {
            val width = referenceThumbnail.width
            val height = referenceThumbnail.height
            if (thumbnail.width != width || thumbnail.height != height ||
                width < 28 || height < 28
            ) return 0 to 0

            val referencePixels = IntArray(width * height)
            val currentPixels = IntArray(width * height)
            referenceThumbnail.getPixels(referencePixels, 0, width, 0, 0, width, height)
            thumbnail.getPixels(currentPixels, 0, width, 0, 0, width, height)

            // Compute each thumbnail's gradient once. The search below evaluates hundreds of
            // candidate shifts; recalculating RGB luminance inside every candidate multiplied
            // the same Color conversions by the number of tested offsets.
            val referenceGradients = buildGradientMap(referencePixels, width, height)
            val currentGradients = buildGradientMap(currentPixels, width, height)

            var bestDx = 0
            var bestDy = 0
            var bestScore = Double.POSITIVE_INFINITY
            var secondBestScore = Double.POSITIVE_INFINITY
            val border = ALIGNMENT_MAX_SHIFT + 2
            val step = if (min(width, height) > 96) 3 else 2

            for (dy in -ALIGNMENT_MAX_SHIFT..ALIGNMENT_MAX_SHIFT) {
                for (dx in -ALIGNMENT_MAX_SHIFT..ALIGNMENT_MAX_SHIFT) {
                    var totalError = 0L
                    var samples = 0
                    for (y in border until height - border step step) {
                        for (x in border until width - border - 1 step step) {
                            val refIndex = y * width + x
                            val currentIndex = (y + dy) * width + x + dx
                            totalError += kotlin.math.abs(
                                referenceGradients[refIndex] - currentGradients[currentIndex]
                            ).toLong()
                            samples++
                        }
                    }
                    if (samples == 0) continue
                    val score = totalError.toDouble() / samples
                    if (score < bestScore) {
                        secondBestScore = bestScore
                        bestScore = score
                        bestDx = dx
                        bestDy = dy
                    } else if (score < secondBestScore) {
                        secondBestScore = score
                    }
                }
            }

            // On a textureless scene, every offset looks alike. Avoid applying a random shift.
            if (!bestScore.isFinite() || bestScore < 0.0 ||
                secondBestScore - bestScore < 0.15
            ) return 0 to 0

            val scaleX = currentFrame.width.toFloat() / width
            val scaleY = currentFrame.height.toFloat() / height
            return (bestDx * scaleX).toInt() to (bestDy * scaleY).toInt()
        } finally {
            thumbnail.recycle()
        }
    }

    private fun luma(color: Int): Int =
        luma((color ushr 16) and 0xFF, (color ushr 8) and 0xFF, color and 0xFF)

    /** Equivalent to Color.rgb for clamped channels. */
    private fun packRgb(red: Int, green: Int, blue: Int): Int =
        (0xFF shl 24) or ((red and 0xFF) shl 16) or ((green and 0xFF) shl 8) or (blue and 0xFF)

    /** Precompute the same two-axis luma-gradient score used by the translation matcher. */
    private fun buildGradientMap(pixels: IntArray, width: Int, height: Int): IntArray {
        val luminance = IntArray(pixels.size) { index -> luma(pixels[index]) }
        val gradients = IntArray(pixels.size)
        for (y in 0 until height) {
            val row = y * width
            val downRow = min(height - 1, y + 1) * width
            for (x in 0 until width) {
                val index = row + x
                val rightIndex = row + min(width - 1, x + 1)
                gradients[index] =
                    kotlin.math.abs(luminance[index] - luminance[rightIndex]) +
                        kotlin.math.abs(luminance[index] - luminance[downRow + x])
            }
        }
        return gradients
    }

    fun saveStarTrails(
        context: Context,
        frames: List<File>,
        onProgress: ((Int) -> Unit)? = null
    ): Uri? {
        if (frames.size < 2) return null
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, "FUJI_STAR_TRAILS_" + stamp + ".jpg")
            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
            put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/FujifilmMode")
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }
        val uri = context.contentResolver.insert(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            values
        ) ?: return null
        val merged = mergeFramesIntoUri(context, frames, uri, MergeMode.STAR_TRAILS, onProgress = onProgress)
        if (!merged) {
            runCatching { context.contentResolver.delete(uri, null, null) }
            return null
        }
        val published = context.contentResolver.update(
            uri,
            ContentValues().apply {
                put(MediaStore.Images.Media.IS_PENDING, 0)
                put(MediaStore.Images.Media.ORIENTATION, 0)
            },
            null,
            null
        )
        if (published <= 0) {
            runCatching { context.contentResolver.delete(uri, null, null) }
            return null
        }
        return uri
    }

    /**
     * Creates an HDR exposure-fusion or focus-stack JPEG while retaining every source frame.
     * The merge is bounded to 16MP and memory-aware; if it fails, source frames remain saved.
     */
    fun mergeBracketUrisIntoNewImage(
        context: Context,
        frameUris: List<Uri>,
        mode: MergeMode,
        onProgress: ((Int) -> Unit)? = null
    ): Uri? {
        if (mode == MergeMode.HDR_BRACKET) {
            Log.w(TAG, "HDR bracket output rejected: NO-HDR policy is active")
            return null
        }
        if (mode != MergeMode.FOCUS_STACK) return null
        if (frameUris.size < 2) return null
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss_SSS", Locale.US).format(Date())
        val prefix = if (mode == MergeMode.HDR_BRACKET) "FUJI_HDR_MERGED_" else "FUJI_FOCUS_STACK_"
        val folder = if (mode == MergeMode.HDR_BRACKET) "HDR-Bracketing" else "Focus-Bracketing"
        val outputUri = context.contentResolver.insert(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, prefix + stamp + ".jpg")
                put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/FujifilmMode/" + folder)
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
        ) ?: return null
        val tempDirectory = File(context.cacheDir, "fuji-bracket-" + System.nanoTime())
        val tempFrames = frameUris.indices.map { index ->
            File(tempDirectory, "frame-" + index.toString().padStart(2, '0') + ".jpg")
        }
        return try {
            tempDirectory.mkdirs()
            val copied = frameUris.indices.all { index ->
                copyUriToFile(context, frameUris[index], tempFrames[index])
            }
            if (!copied) error("Could not stage every source bracket frame")
            val merged = mergeFramesIntoUri(context, tempFrames, outputUri, mode, onProgress = onProgress)
            if (!merged) error("Bracket merge did not finish")
            val published = context.contentResolver.update(
                outputUri,
                ContentValues().apply {
                    put(MediaStore.Images.Media.IS_PENDING, 0)
                    put(MediaStore.Images.Media.ORIENTATION, 0)
                },
                null,
                null
            )
            if (published <= 0) error("Could not publish merged bracket image")
            outputUri
        } catch (failure: Throwable) {
            Log.e(TAG, "Bracket merge failed; source frames remain saved", failure)
            runCatching { context.contentResolver.delete(outputUri, null, null) }
            null
        } finally {
            tempFrames.forEach { runCatching { it.delete() } }
            runCatching { tempDirectory.delete() }
        }
    }

    private fun decodeUpright(
        file: File,
        targetWidth: Int?,
        targetHeight: Int?,
        pixelLimit: Long = MAX_OUTPUT_PIXELS,
        heapBytesPerPixel: Double = 4.0,
        mutable: Boolean = false
    ): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        val exif = runCatching { ExifInterface(file.absolutePath) }.getOrNull()
        val orientation = exif?.getAttributeInt(
            ExifInterface.TAG_ORIENTATION,
            ExifInterface.ORIENTATION_NORMAL
        ) ?: ExifInterface.ORIENTATION_NORMAL
        val swapsAxes = orientation == ExifInterface.ORIENTATION_TRANSPOSE ||
            orientation == ExifInterface.ORIENTATION_ROTATE_90 ||
            orientation == ExifInterface.ORIENTATION_TRANSVERSE ||
            orientation == ExifInterface.ORIENTATION_ROTATE_270
        val visibleWidth = if (swapsAxes) bounds.outHeight else bounds.outWidth
        val visibleHeight = if (swapsAxes) bounds.outWidth else bounds.outHeight

        val wantedWidth: Int
        val wantedHeight: Int
        if (targetWidth != null && targetHeight != null) {
            wantedWidth = targetWidth
            wantedHeight = targetHeight
        } else {
            val pixels = visibleWidth.toLong() * visibleHeight.toLong()
            // Two RGB_565 full-resolution frames are live during merging. Reserve headroom
            // for decode/orientation buffers; 60MP is a ceiling, not a guaranteed output size.
            val heapSafePixelCap = (
                Runtime.getRuntime().maxMemory().toDouble() * 0.42 / heapBytesPerPixel.coerceAtLeast(2.0)
            ).toLong().coerceAtLeast(4_000_000L)
            val effectivePixelCap = min(pixelLimit, heapSafePixelCap)
            val factor = if (pixels > effectivePixelCap) {
                sqrt(effectivePixelCap.toDouble() / pixels.toDouble())
            } else 1.0
            wantedWidth = (visibleWidth * factor).toInt().coerceAtLeast(1)
            wantedHeight = (visibleHeight * factor).toInt().coerceAtLeast(1)
        }

        val scaleByWidth = visibleWidth.toFloat() / wantedWidth.toFloat()
        val scaleByHeight = visibleHeight.toFloat() / wantedHeight.toFloat()
        val scale = min(scaleByWidth, scaleByHeight).coerceAtLeast(1f)
        var sampleSize = 1
        while (sampleSize * 2 <= scale) sampleSize *= 2

        val options = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.RGB_565
            inDither = true
            inMutable = mutable
        }
        val decoded = BitmapFactory.decodeFile(file.absolutePath, options) ?: return null
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.setScale(-1f, 1f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.setRotate(180f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.setScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.setRotate(90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.setRotate(90f)
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.setRotate(270f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.setRotate(270f)
        }
        var upright = if (matrix.isIdentity) {
            decoded
        } else {
            Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true).also {
                if (it !== decoded) decoded.recycle()
            }
        }
        if (upright.width != wantedWidth || upright.height != wantedHeight) {
            val scaled = Bitmap.createScaledBitmap(upright, wantedWidth, wantedHeight, true)
            if (scaled !== upright) upright.recycle()
            upright = scaled
        }
        if (upright.config != Bitmap.Config.RGB_565) {
            val compact = upright.copy(Bitmap.Config.RGB_565, mutable) ?: return null
            if (compact !== upright) upright.recycle()
            upright = compact
        }
        // EXIF rotation and scaling may return an immutable Bitmap even when the decoder
        // was asked for a mutable one. Fusion writes its accumulated pixels back into the
        // base image, so enforce mutability after every transform.
        if (mutable && !upright.isMutable) {
            val writable = upright.copy(Bitmap.Config.RGB_565, true) ?: return null
            if (writable !== upright) upright.recycle()
            upright = writable
        }
        return upright
    }

    private fun readExif(file: File): Map<String, String> = runCatching {
        val exif = ExifInterface(file.absolutePath)
        EXIF_TAGS.mapNotNull { tag -> exif.getAttribute(tag)?.let { tag to it } }.toMap()
    }.getOrDefault(emptyMap())

    private fun writeExif(file: File, tags: Map<String, String>) {
        runCatching {
            ExifInterface(file.absolutePath).apply {
                tags.forEach { (tag, value) -> setAttribute(tag, value) }
                setAttribute(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL.toString()
                )
                saveAttributes()
            }
        }.onFailure { Log.w(TAG, "Could not restore every EXIF tag", it) }
    }
}
