package com.example.camui

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import android.os.SystemClock
import android.os.Debug
import android.util.Log
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import kotlin.random.Random
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

internal data class LunaDreamSelfTestReport(
    val success: Boolean,
    val outputWidth: Int,
    val outputHeight: Int,
    val outputMegapixels: Double,
    val stageTimesMs: Map<String, Long>,
    val peakHeapBytes: Long,
    val message: String
) {
    fun toText(): String = buildString {
        appendLine("FujiFilm Mode — LunaDream 2.0 Self-test")
        appendLine("Kết quả: ${if (success) "PASS" else "FAIL"}")
        appendLine("Thời điểm: ${java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(java.util.Date())}")
        appendLine("Đầu ra: ${outputWidth}×${outputHeight} · ${String.format(Locale.US, "%.2f", outputMegapixels)} MP")
        appendLine("Peak heap: ${peakHeapBytes / (1024L * 1024L)} MB")
        appendLine("Thời gian từng bước:")
        stageTimesMs.forEach { (stage, duration) -> appendLine("  $stage: ${duration} ms") }
        appendLine()
        appendLine(message)
        appendLine()
        appendLine("Bài kiểm tra tạo 8 khung JPEG tổng hợp có dịch chuyển và nhiễu, chạy merge LunaDream 2.0, yêu cầu 108MP, chấp nhận tối thiểu an toàn 108MP bằng native JPEG tile 64 hàng, mã hóa và đọc xác minh JPEG đã ghi.")
        appendLine("Bài kiểm tra này không thay thế việc kiểm tra chất lượng ảnh thực tế trên thiết bị.")
    }
}

internal object LunaDreamSelfTest {
    private const val TAG = "FUJI_LUNADREAM_SELFTEST"
    private const val FRAME_WIDTH = 640
    private const val FRAME_HEIGHT = 480
    private const val FRAME_COUNT = 8
    private const val TEST_REQUESTED_OUTPUT_PIXELS = Tuning.LUNA_DREAM_20_MAX_OUTPUT_PIXELS
    private const val TEST_MINIMUM_OUTPUT_PIXELS = Tuning.LUNA_DREAM_20_MAX_OUTPUT_PIXELS

    fun run(context: Context): LunaDreamSelfTestReport {
        val startedAt = SystemClock.elapsedRealtime()
        val stages = linkedMapOf<String, Long>()
        val runtime = Runtime.getRuntime()
        var peakHeap = currentMemoryBytes(runtime)
        var width = 0
        var height = 0
        var megapixels = 0.0
        var message = "Self-test chưa hoàn tất."
        var success = false
        val sampledPeakBytes = AtomicLong(currentMemoryBytes(runtime))
        val sampling = AtomicBoolean(true)
        val memorySampler = Thread({
            while (sampling.get()) {
                val sample = currentMemoryBytes(runtime)
                sampledPeakBytes.accumulateAndGet(sample) { previous, next -> maxOf(previous, next) }
                try {
                    Thread.sleep(25L)
                } catch (_: InterruptedException) {
                    break
                }
            }
        }, "Fuji-LunaDream-SelfTest-Memory").apply {
            isDaemon = true
            start()
        }
        val directory = File(context.cacheDir, "lunadream_self_test")
        val frames = mutableListOf<File>()
        val output = File(directory, "lunadream-30-self-test-output.jpg")
        var outputUri: Uri? = null
        val watermarkPrefs = context.getSharedPreferences("fujifilm_settings", Context.MODE_PRIVATE)
        val watermarkPreferenceWasPresent = watermarkPrefs.contains(WatermarkPreferences.KEY_ENABLED)
        val watermarkPreferenceBefore = watermarkPrefs.getBoolean(
            WatermarkPreferences.KEY_ENABLED,
            WatermarkPreferences.DEFAULT_ENABLED
        )

        try {
            // Always exercise the failure-prone watermark-on path, even when the user
            // has temporarily disabled watermarking in normal camera captures.
            check(WatermarkPreferences.setEnabled(watermarkPrefs, true)) {
                "Không bật được watermark cho self-test." 
            }
            check(directory.exists() || directory.mkdirs()) { "Không tạo được thư mục cache self-test." }
            val generationStart = SystemClock.elapsedRealtime()
            repeat(FRAME_COUNT) { index ->
                val frame = File(directory, "frame-$index.jpg")
                createShiftedNoisyFrame(frame, index)
                frames += frame
            }
            stages["Tạo 8 khung"] = SystemClock.elapsedRealtime() - generationStart
            peakHeap = maxOf(peakHeap, sampledPeakBytes.get())

            check(output.exists() || output.createNewFile()) { "Không tạo được file JPEG tạm." }
            outputUri = FileProvider.getUriForFile(
                context,
                context.packageName + ".fileprovider",
                output
            )

            var mergeFailure = ""
            val mergeStart = SystemClock.elapsedRealtime()
            val merged = NightShotProcessor.mergeFramesIntoUri(
                context = context,
                frames = frames,
                destinationUri = outputUri,
                mode = NightShotProcessor.MergeMode.LUNA_DREAM_20,
                onFailure = { reason, failure ->
                    mergeFailure = reason + (failure?.let { ": ${it.message}" } ?: "")
                }
            )
            stages["Ghép LunaDream 2.0"] = SystemClock.elapsedRealtime() - mergeStart
            peakHeap = maxOf(peakHeap, sampledPeakBytes.get())
            check(merged) { "Ghép thất bại: ${mergeFailure.ifBlank { "không có thông tin lỗi" }}" }

            // The tile path accepts only a WatermarkStage decision payload (FM-WM=1/0).
            // Run the same finalizer used by real captures before exercising the native encoder.
            val watermarkStart = SystemClock.elapsedRealtime()
            check(
                WatermarkFinalizer.ensure(
                    context = context,
                    uri = outputUri,
                    focal = "23mm",
                    aperture = "f/2.0",
                    shutter = "1/125s",
                    iso = "400",
                    captureTimestampMillis = System.currentTimeMillis()
                )
            ) { "Không đóng/xác minh được LUT và watermark trước khi nâng theo tile." }
            stages["LUT + watermark"] = SystemClock.elapsedRealtime() - watermarkStart
            peakHeap = maxOf(peakHeap, sampledPeakBytes.get())

            val upscaleStart = SystemClock.elapsedRealtime()
            val resized = PhotoOutputResolution.interpolateToMp(
                context = context,
                uri = outputUri,
                targetPixels = TEST_REQUESTED_OUTPUT_PIXELS,
                targetHeightOverWidth = null,
                adaptiveMinimumPixels = TEST_MINIMUM_OUTPUT_PIXELS,
                useNativeTileEncoder = true,
                tileModeLabel = "LunaDream self-test",
                tileResampler = JpegTileResampler.LUNA_UP_LANCZOS3
            ) ?: error("Không đạt yêu cầu 108MP hoặc ngưỡng an toàn tối thiểu 108MP.")
            stages["Upscale + mã hóa JPEG"] = SystemClock.elapsedRealtime() - upscaleStart
            peakHeap = maxOf(peakHeap, sampledPeakBytes.get())

            val verifyStart = SystemClock.elapsedRealtime()
            val dimensions = CaptureDiagnostics.readImageDimensions(context, outputUri)
            width = dimensions.first
            height = dimensions.second
            check(width > 0 && height > 0) { "Không đọc lại được kích thước JPEG đầu ra." }
            val canvasPixels = width.toLong() * height.toLong()
            val photoContentPixels = PhotoOutputResolution.readWatermarkedPhotoContentPixels(
                context,
                outputUri
            ) ?: error("JPEG self-test thiếu FM-WM-PHOTO-RECT sau khi nâng tile.")
            megapixels = photoContentPixels / 1_000_000.0
            check(photoContentPixels >= TEST_MINIMUM_OUTPUT_PIXELS * 995L / 1000L) {
                "Vùng ảnh chụp thấp hơn ngưỡng an toàn self-test 108MP: photoPixels=$photoContentPixels canvasPixels=$canvasPixels."
            }
            check(output.length() > 64_000L) {
                "JPEG đầu ra quá nhỏ; dữ liệu nén có thể bị thiếu."
            }
            check(resized.width == width && resized.height == height) {
                "Kích thước PhotoOutputResolution trả về không khớp file JPEG."
            }
            stages["Đọc lại và xác minh"] = SystemClock.elapsedRealtime() - verifyStart
            peakHeap = maxOf(peakHeap, sampledPeakBytes.get())
            success = resized.reachedRequestedSize &&
                photoContentPixels >= TEST_MINIMUM_OUTPUT_PIXELS * 995L / 1000L
            check(success) {
                "Native tile encoder không đạt yêu cầu 108MP ảnh chụp hoặc mức an toàn 108MP: photoActual=${String.format(Locale.US, "%.2f", megapixels)}MP canvas=${String.format(Locale.US, "%.2f", canvasPixels / 1_000_000.0)}MP."
            }
            message = "PASS: đã tạo 8 khung mẫu, chạy merge LunaDream 2.0, bật watermark, nâng ảnh bằng native JPEG tile 64 hàng, ghi và đọc xác minh JPEG mục tiêu 108MP cho vùng ảnh chụp. Ảnh chụp thực ${String.format(Locale.US, "%.2f", megapixels)}MP; canvas watermark ${String.format(Locale.US, "%.2f", canvasPixels / 1_000_000.0)}MP (${width}x$height)."
            LunaDreamDiagnostics.record(
                context,
                "SELF_TEST_TILE_STREAMING_SUCCESS",
                "frames=$FRAME_COUNT; requestedMP=${TEST_REQUESTED_OUTPUT_PIXELS / 1_000_000L}; minimumMP=${TEST_MINIMUM_OUTPUT_PIXELS / 1_000_000L}; output=${width}x$height; mp=${String.format(Locale.US, "%.2f", megapixels)}; tileRows=64; stages=$stages; peakHeap=${sampledPeakBytes.get()}"
            )
            CrashContextDiagnostics.recordUiEvent("LUNADREAM_20_SELF_TEST_TILE_STREAMING_PASS output=${width}x$height stages=$stages")
        } catch (failure: Throwable) {
            message = "FAIL: ${failure.javaClass.simpleName}: ${failure.message ?: "không có chi tiết"}"
            Log.e(TAG, message, failure)
            LunaDreamDiagnostics.record(
                context,
                "SELF_TEST_FAILED",
                "stages=$stages; peakHeap=$peakHeap; reason=$message",
                failure
            )
            CrashContextDiagnostics.recordUiEvent("LUNADREAM_20_SELF_TEST_FAIL stages=$stages reason=$message")
            CaptureDiagnostics.recordWarning(context, "LunaDream 2.0 self-test: $message")
        } finally {
            sampling.set(false)
            memorySampler.interrupt()
            runCatching { memorySampler.join(150L) }
            peakHeap = maxOf(peakHeap, sampledPeakBytes.get())
            frames.forEach { runCatching { it.delete() } }
            runCatching { output.delete() }
            runCatching { directory.delete() }
            runCatching {
                val editor = watermarkPrefs.edit()
                if (watermarkPreferenceWasPresent) {
                    editor.putBoolean(WatermarkPreferences.KEY_ENABLED, watermarkPreferenceBefore)
                } else {
                    editor.remove(WatermarkPreferences.KEY_ENABLED)
                }
                editor.commit()
            }
        }

        stages["Tổng thời gian"] = SystemClock.elapsedRealtime() - startedAt
        return LunaDreamSelfTestReport(
            success = success,
            outputWidth = width,
            outputHeight = height,
            outputMegapixels = megapixels,
            stageTimesMs = stages.toMap(),
            peakHeapBytes = maxOf(peakHeap, sampledPeakBytes.get()),
            message = message
        )
    }

    fun share(context: Context, report: LunaDreamSelfTestReport) {
        runCatching {
            val directory = File(context.cacheDir, "shared_diagnostics").apply {
                if (!exists()) check(mkdirs()) { "Không tạo được thư mục chia sẻ báo cáo." }
            }
            val file = File(directory, "lunadream-20-self-test.txt")
            file.writeText(report.toText(), Charsets.UTF_8)
            val uri = FileProvider.getUriForFile(
                context,
                context.packageName + ".fileprovider",
                file
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, "FujiFilm Mode — LunaDream 2.0 Self-test")
                putExtra(Intent.EXTRA_STREAM, uri)
                clipData = android.content.ClipData.newUri(context.contentResolver, file.name, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(Intent.createChooser(intent, "Chia sẻ kết quả self-test"))
        }.onFailure {
            Log.e(TAG, "Could not share self-test report", it)
            android.widget.Toast.makeText(context, "Không thể chia sẻ báo cáo: ${it.message}", android.widget.Toast.LENGTH_LONG).show()
        }
    }

    private fun createShiftedNoisyFrame(file: File, frameIndex: Int) {
        val random = Random(0x4F554A + frameIndex * 7919)
        val shiftX = (frameIndex % 5) - 2
        val shiftY = ((frameIndex * 3) % 5) - 2
        val pixels = IntArray(FRAME_WIDTH * FRAME_HEIGHT)
        for (y in 0 until FRAME_HEIGHT) {
            for (x in 0 until FRAME_WIDTH) {
                val sourceX = (x - shiftX).coerceIn(0, FRAME_WIDTH - 1)
                val sourceY = (y - shiftY).coerceIn(0, FRAME_HEIGHT - 1)
                val checker = if (((sourceX / 32) + (sourceY / 32)) % 2 == 0) 24 else -18
                val diagonal = ((sourceX * 3 + sourceY * 2) % 96) - 48
                val noise = random.nextInt(-10, 11)
                val red = (92 + checker + diagonal / 3 + noise).coerceIn(0, 255)
                val green = (118 + checker + diagonal / 4 + noise).coerceIn(0, 255)
                val blue = (142 + checker - diagonal / 5 + noise).coerceIn(0, 255)
                pixels[y * FRAME_WIDTH + x] = Color.rgb(red, green, blue)
            }
        }
        val bitmap = Bitmap.createBitmap(FRAME_WIDTH, FRAME_HEIGHT, Bitmap.Config.ARGB_8888)
        try {
            bitmap.setPixels(pixels, 0, FRAME_WIDTH, 0, 0, FRAME_WIDTH, FRAME_HEIGHT)
            // JPEG_INTERMEDIATE_ALLOWLIST: synthetic self-test input frame stored only in app cache.
            FileOutputStream(file).use { stream ->
                // JPEG_INTERMEDIATE_ALLOWLIST: synthetic self-test input frame encode; never published to the photo library.
                check(bitmap.compress(Bitmap.CompressFormat.JPEG, 92, stream)) {
                    "Không mã hóa được khung self-test $frameIndex."
                }
                stream.flush()
                stream.fd.sync()
            }
        } finally {
            if (!bitmap.isRecycled) bitmap.recycle()
        }
    }

    private fun currentMemoryBytes(runtime: Runtime): Long {
        val javaHeap = (runtime.totalMemory() - runtime.freeMemory()).coerceAtLeast(0L)
        val nativeHeap = Debug.getNativeHeapAllocatedSize().coerceAtLeast(0L)
        return javaHeap + nativeHeap
    }
}
