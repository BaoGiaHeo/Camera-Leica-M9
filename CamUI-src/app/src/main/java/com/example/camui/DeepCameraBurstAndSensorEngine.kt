package com.example.camui

import android.annotation.SuppressLint
import android.app.ActivityManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageFormat
import android.hardware.camera2.CameraCaptureSession
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraDevice
import android.hardware.camera2.CameraManager
import android.hardware.camera2.CaptureFailure
import android.hardware.camera2.CaptureRequest
import android.hardware.camera2.CaptureResult
import android.hardware.camera2.TotalCaptureResult
import android.hardware.camera2.params.OutputConfiguration
import android.hardware.camera2.params.SessionConfiguration
import android.media.Image
import android.media.ImageReader
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.SystemClock
import android.util.Log
import android.util.Range
import android.util.Size
import android.view.Surface
import androidx.camera.core.ImageProxy
import java.nio.ByteBuffer
import java.util.Locale
import java.util.concurrent.Callable
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CountDownLatch
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.Semaphore
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * DeepCameraBurstAndSensorEngine
 *
 * 1. DeepSensorInspector:
 *    - Khảo sát toàn bộ Camera2 API công khai (logical ID, physical sub-sensor IDs,
 *      concurrent sets API 30+, luồng Maximum Resolution API 31+ cho cảm biến 50MP/108MP/200MP,
 *      tốc độ khung hình thực tế từ minFrameDuration & stallDuration, dải FPS, khả năng ZSL/Burst/RAW).
 *    - Tuân thủ tuyệt đối ranh giới hệ điều hành: không root, không hidden-API reflection,
 *      không giả mạo package/whitelist để vượt qua chặn HAL của hãng.
 *
 * 2. UltraFastBurstEngine + ZslYuvRingBuffer:
 *    - Chụp trực tiếp bằng Camera2 captureBurst vào ImageReader (YUV_420_888) không qua
 *      nén JPEG từng khung và không ghi đĩa từng khung trong lúc chụp.
 *    - Tách riêng luồng nhận Image (copy nhanh + img.close() ngay lập tức) và luồng cộng dồn
 *      đa nhân để cảm biến/HAL không bao giờ bị nghẽn hàng đợi buffer.
 *    - Điều tiết số request đang bay (in-flight Semaphore) vừa khớp maxImages của ImageReader.
 *    - Hỗ trợ ingestImageProxy() để gắn thẳng vào ImageAnalysis của CameraX hiện tại nếu chưa
 *      chuyển toàn bộ camera sang Camera2 thuần.
 *
 * 3. StreamingYuvAccumulator:
 *    - Chọn khung sắc nét nhất trong nhóm đầu làm khung tham chiếu (Laplacian/gradient sharpness).
 *    - Xử lý song song theo dải chẵn (even-height stripes) trên các mặt phẳng Y/U/V.
 *    - Căn chỉnh dịch chuyển toàn cục + loại bỏ bóng ma (Huber/Tukey ghost rejection theo ISO).
 *    - Tích luỹ cố định dấu phẩy Q8 (Int/Long) tránh banding của RGB_565, xuất ARGB_8888 + tăng nét kênh Y.
 */

data class DeepSensorSpecs(
    val id: String,
    val isPhysicalOnly: Boolean,
    val parentLogicalIds: List<String>,
    val facing: String,
    val lensRole: String,
    val hardwareLevel: String,
    val focalLengthsMm: List<Float>,
    val apertures: List<Float>,
    val equivalent35mm: Float?,
    val sensorSizeMm: String,
    val standardPixelArray: String,
    val maxResolutionPixelArray: String?,
    val zoomRatioRange: String?,
    val isoRange: String?,
    val exposureRangeNs: String?,
    val maxJpegSize: Size?,
    val maxUltraResJpegSize: Size?,
    val maxYuvBurstSize: Size?,
    val maxYuvBurstFps: Float,
    val maxJpegBurstFps: Float,
    val highSpeedModes: List<String>,
    val supportedFpsRanges: List<String>,
    val supportsBurstCapture: Boolean,
    val supportsZslReprocessing: Boolean,
    val supportsRaw: Boolean,
    val supportsManualSensor: Boolean,
    val supportsUltraHighRes: Boolean,
    val physicalSubSensorIds: Set<String>
)

data class DeepSensorReport(
    val deviceName: String,
    val sdkInt: Int,
    val totalUniqueSensors: Int,
    val logicalCount: Int,
    val physicalOnlyCount: Int,
    val concurrentCameraPairs: List<Set<String>>,
    val sensors: List<DeepSensorSpecs>,
    val unreadableIds: List<String>,
    val activePhysicalIdHint: String?,
    val hardwareNotes: List<String>
)

data class BurstFeasibilityPlan(
    val requestedFrames: Int,
    val requestedWindowMs: Long,
    val chosenYuvSize: Size,
    val sensorMaxYuvFps: Float,
    val estimatedMinDurationMs: Long,
    val achievableInRequestedWindow: Boolean,
    val recommendedMaxImagesInReader: Int,
    val useStreamingMerge: Boolean,
    val reason: String
)

data class BurstCaptureStats(
    val capturedCount: Int,
    val mergedCount: Int,
    val failedFrameCount: Int,
    val rejectedGhostPixelsRatio: Float,
    val captureElapsedMs: Long,
    val mergeElapsedMs: Long,
    val achievedFps: Float,
    val frameTimestampsNs: List<Long>,
    val frameIntervalsMs: List<Float>,
    val activePhysicalId: String?
)

class CompactYuvFrame(
    val width: Int,
    val height: Int,
    val y: ByteArray,
    val u: ByteArray,
    val v: ByteArray,
    val chromaWidth: Int,
    val chromaHeight: Int,
    val timestampNs: Long,
    val iso: Int,
    val exposureNs: Long,
    val sharpnessScore: Float
) {
    companion object {
        fun fromImage(image: Image, iso: Int, exposureNs: Long): CompactYuvFrame {
            require(image.format == ImageFormat.YUV_420_888 && image.planes.size >= 3) {
                "Chỉ hỗ trợ định dạng YUV_420_888"
            }
            val p = image.planes
            return fromPlanes(
                width = image.width,
                height = image.height,
                yBuf = p[0].buffer, yRowStride = p[0].rowStride, yPixelStride = p[0].pixelStride,
                uBuf = p[1].buffer, uRowStride = p[1].rowStride, uPixelStride = p[1].pixelStride,
                vBuf = p[2].buffer, vRowStride = p[2].rowStride, vPixelStride = p[2].pixelStride,
                timestampNs = image.timestamp,
                iso = iso,
                exposureNs = exposureNs
            )
        }

        fun fromImageProxy(proxy: ImageProxy, iso: Int, exposureNs: Long): CompactYuvFrame {
            require(proxy.format == ImageFormat.YUV_420_888 && proxy.planes.size >= 3) {
                "Chỉ hỗ trợ định dạng YUV_420_888"
            }
            val p = proxy.planes
            return fromPlanes(
                width = proxy.width,
                height = proxy.height,
                yBuf = p[0].buffer, yRowStride = p[0].rowStride, yPixelStride = p[0].pixelStride,
                uBuf = p[1].buffer, uRowStride = p[1].rowStride, uPixelStride = p[1].pixelStride,
                vBuf = p[2].buffer, vRowStride = p[2].rowStride, vPixelStride = p[2].pixelStride,
                timestampNs = proxy.imageInfo.timestamp,
                iso = iso,
                exposureNs = exposureNs
            )
        }

        private fun fromPlanes(
            width: Int,
            height: Int,
            yBuf: ByteBuffer, yRowStride: Int, yPixelStride: Int,
            uBuf: ByteBuffer, uRowStride: Int, uPixelStride: Int,
            vBuf: ByteBuffer, vRowStride: Int, vPixelStride: Int,
            timestampNs: Long,
            iso: Int,
            exposureNs: Long
        ): CompactYuvFrame {
            val yOut = ByteArray(width * height)
            copyPlane(yBuf, yRowStride, yPixelStride, width, height, yOut)

            val cw = (width + 1) / 2
            val ch = (height + 1) / 2
            val uOut = ByteArray(cw * ch)
            val vOut = ByteArray(cw * ch)
            copyPlane(uBuf, uRowStride, uPixelStride, cw, ch, uOut)
            copyPlane(vBuf, vRowStride, vPixelStride, cw, ch, vOut)

            val sharpness = estimateLumaSharpness(yOut, width, height)
            return CompactYuvFrame(
                width = width,
                height = height,
                y = yOut,
                u = uOut,
                v = vOut,
                chromaWidth = cw,
                chromaHeight = ch,
                timestampNs = timestampNs,
                iso = iso.coerceAtLeast(50),
                exposureNs = exposureNs.coerceAtLeast(1L),
                sharpnessScore = sharpness
            )
        }

        private fun copyPlane(
            src: ByteBuffer,
            rowStride: Int,
            pixelStride: Int,
            width: Int,
            height: Int,
            dst: ByteArray
        ) {
            val dup = src.duplicate()
            dup.rewind()
            if (pixelStride == 1 && rowStride == width) {
                dup.get(dst, 0, min(dst.size, dup.remaining()))
                return
            }
            val rowBuf = ByteArray(rowStride)
            for (row in 0 until height) {
                val rowStart = row * rowStride
                if (rowStart >= dup.capacity()) break
                dup.position(rowStart)
                val toRead = min(rowStride, dup.remaining())
                if (toRead <= 0) break
                dup.get(rowBuf, 0, toRead)
                val dstOffset = row * width
                if (pixelStride == 1) {
                    System.arraycopy(rowBuf, 0, dst, dstOffset, min(width, toRead))
                } else {
                    var col = 0
                    var srcIdx = 0
                    while (col < width && srcIdx < toRead) {
                        dst[dstOffset + col] = rowBuf[srcIdx]
                        col++
                        srcIdx += pixelStride
                    }
                }
            }
        }

        private fun estimateLumaSharpness(y: ByteArray, w: Int, h: Int): Float {
            if (w < 16 || h < 16) return 0f
            val step = max(4, min(w, h) / 160)
            var energy = 0.0
            var count = 0
            var row = step
            while (row < h - step) {
                val offset = row * w
                var col = step
                while (col < w - step) {
                    val idx = offset + col
                    val c = y[idx].toInt() and 0xFF
                    val r = y[idx + step].toInt() and 0xFF
                    val d = y[idx + step * w].toInt() and 0xFF
                    val dx = abs(c - r)
                    val dy = abs(c - d)
                    energy += (dx * dx + dy * dy).toDouble()
                    count++
                    col += step
                }
                row += step
            }
            return if (count > 0) (energy / count).toFloat() else 0f
        }
    }
}

object DeepSensorInspector {

    /**
     * Quét sâu mọi Camera ID công khai, Physical Sub-sensor IDs, Concurrent IDs (API 30+),
     * luồng Maximum Resolution cho cảm biến 50MP/108MP/200MP (API 31+), và FPS thực tế của
     * StreamConfigurationMap để không bỏ sót thông số cảm biến nào mà hệ điều hành cho phép.
     */
    fun scanAllSensors(context: Context, lastActivePhysicalId: String? = null): DeepSensorReport {
        val manager = context.applicationContext
            .getSystemService(Context.CAMERA_SERVICE) as CameraManager
        val logicalIds = runCatching { manager.cameraIdList.toList() }.getOrDefault(emptyList())
        val unreadable = mutableListOf<String>()

        val parentsById = linkedMapOf<String, MutableSet<String>>()
        val isLogicalMap = linkedMapOf<String, Boolean>()
        val charMap = linkedMapOf<String, CameraCharacteristics>()

        for (logicalId in logicalIds) {
            val c = runCatching { manager.getCameraCharacteristics(logicalId) }
                .onFailure { unreadable += logicalId }
                .getOrNull() ?: continue
            charMap[logicalId] = c
            isLogicalMap[logicalId] = true
            parentsById.getOrPut(logicalId) { linkedSetOf() }

            val physicalIds = runCatching { c.physicalCameraIds.toList().sorted() }
                .getOrDefault(emptyList())
            for (pid in physicalIds) {
                parentsById.getOrPut(pid) { linkedSetOf() }.add(logicalId)
                if (pid !in charMap) {
                    val pc = runCatching { manager.getCameraCharacteristics(pid) }
                        .onFailure { unreadable += pid }
                        .getOrNull()
                    if (pc != null) {
                        charMap[pid] = pc
                        isLogicalMap.putIfAbsent(pid, false)
                    }
                }
            }
        }

        val backEqs = charMap.values
            .filter { it.get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_BACK }
            .mapNotNull(::compute35mmEquivalent)
            .filter { it > 0f }
        val mainRefEq = backEqs.minByOrNull { abs(it - 26f) }

        val specsList = charMap.entries.map { (id, c) ->
            buildSpecs(
                id = id,
                isPhysicalOnly = isLogicalMap[id] != true,
                parentLogicalIds = parentsById[id]?.toList().orEmpty().sorted(),
                c = c,
                mainRefEq = mainRefEq
            )
        }

        val concurrentPairs = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            runCatching { manager.concurrentCameraIds.map { it.toSet() } }.getOrDefault(emptyList())
        } else {
            emptyList()
        }

        val notes = buildList {
            add("Đã quét ${logicalIds.size} Camera ID logic và hợp nhất ${specsList.size} cảm biến duy nhất.")
            add("Bao gồm kiểm tra SCALER_STREAM_CONFIGURATION_MAP_MAXIMUM_RESOLUTION (API 31+) để không bỏ sót chế độ full 50MP/108MP/200MP.")
            add("Lưu ý phần cứng: các cảm biến phụ (macro/depth/IR) bị firmware/HAL của hãng ẩn khỏi CameraManager.cameraIdList và chặn ở SELinux cameraserver thì ứng dụng thường không thể mở khoá nếu không có quyền hệ thống.")
        }

        return DeepSensorReport(
            deviceName = "${Build.MANUFACTURER} ${Build.MODEL}".trim(),
            sdkInt = Build.VERSION.SDK_INT,
            totalUniqueSensors = specsList.size,
            logicalCount = logicalIds.size,
            physicalOnlyCount = specsList.count { it.isPhysicalOnly },
            concurrentCameraPairs = concurrentPairs,
            sensors = specsList,
            unreadableIds = unreadable.distinct(),
            activePhysicalIdHint = lastActivePhysicalId,
            hardwareNotes = notes
        )
    }

    private fun buildSpecs(
        id: String,
        isPhysicalOnly: Boolean,
        parentLogicalIds: List<String>,
        c: CameraCharacteristics,
        mainRefEq: Float?
    ): DeepSensorSpecs {
        val facingInt = c.get(CameraCharacteristics.LENS_FACING)
        val facing = when (facingInt) {
            CameraCharacteristics.LENS_FACING_BACK -> "Sau"
            CameraCharacteristics.LENS_FACING_FRONT -> "Trước"
            CameraCharacteristics.LENS_FACING_EXTERNAL -> "Ngoài"
            else -> "Không rõ"
        }
        val focals = c.get(CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS)
            ?.toList().orEmpty()
        val apertures = c.get(CameraCharacteristics.LENS_INFO_AVAILABLE_APERTURES)
            ?.toList().orEmpty()
        val eq35 = compute35mmEquivalent(c)
        val role = classifyRole(facingInt, eq35, mainRefEq)

        val physSize = c.get(CameraCharacteristics.SENSOR_INFO_PHYSICAL_SIZE)
        val sensorSizeMm = physSize?.let {
            String.format(Locale.US, "%.2f × %.2f mm", it.width, it.height)
        } ?: "Không công bố"

        val stdPixels = c.get(CameraCharacteristics.SENSOR_INFO_PIXEL_ARRAY_SIZE)
        val stdPixelStr = stdPixels?.let { "${it.width} × ${it.height}" } ?: "Không công bố"

        val maxResPixels = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            c.get(CameraCharacteristics.SENSOR_INFO_PIXEL_ARRAY_SIZE_MAXIMUM_RESOLUTION)
                ?.let { "${it.width} × ${it.height}" }
        } else null

        val zoomRange = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            c.get(CameraCharacteristics.CONTROL_ZOOM_RATIO_RANGE)
                ?.let { "${it.lower}x..${it.upper}x" }
        } else null
        val isoRange = c.get(CameraCharacteristics.SENSOR_INFO_SENSITIVITY_RANGE)
            ?.let { "${it.lower}..${it.upper}" }
        val expRangeNs = c.get(CameraCharacteristics.SENSOR_INFO_EXPOSURE_TIME_RANGE)
            ?.let { "${it.lower}..${it.upper}" }

        val stdMap = c.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP)
        val maxResMap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            c.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP_MAXIMUM_RESOLUTION)
        } else null

        val maxJpeg = stdMap?.getOutputSizes(ImageFormat.JPEG)
            ?.maxByOrNull { it.width.toLong() * it.height.toLong() }
        val maxUltraJpeg = maxResMap?.getOutputSizes(ImageFormat.JPEG)
            ?.maxByOrNull { it.width.toLong() * it.height.toLong() }

        val yuvSizes = stdMap?.getOutputSizes(ImageFormat.YUV_420_888)?.toList().orEmpty()
        val maxYuv = yuvSizes.maxByOrNull { it.width.toLong() * it.height.toLong() }

        val maxYuvFps = if (stdMap != null && maxYuv != null) {
            val minDurNs = runCatching {
                stdMap.getOutputMinFrameDuration(ImageFormat.YUV_420_888, maxYuv)
            }.getOrDefault(0L)
            if (minDurNs > 0L) (1_000_000_000f / minDurNs.toFloat()) else 0f
        } else 0f

        val maxJpegFps = if (stdMap != null && maxJpeg != null) {
            val minDurNs = runCatching {
                stdMap.getOutputMinFrameDuration(ImageFormat.JPEG, maxJpeg)
            }.getOrDefault(0L)
            val stallNs = runCatching {
                stdMap.getOutputStallDuration(ImageFormat.JPEG, maxJpeg)
            }.getOrDefault(0L)
            val totalNs = max(minDurNs, stallNs)
            if (totalNs > 0L) (1_000_000_000f / totalNs.toFloat()) else 0f
        } else 0f

        val highSpeedModes = runCatching {
            stdMap?.highSpeedVideoSizes?.mapNotNull { sz ->
                val ranges = stdMap.getHighSpeedVideoFpsRangesFor(sz)
                    ?.joinToString(", ") { "${it.lower}-${it.upper}" } ?: return@mapNotNull null
                "${sz.width}x${sz.height}@[$ranges]"
            }.orEmpty()
        }.getOrDefault(emptyList())

        val fpsRanges = c.get(CameraCharacteristics.CONTROL_AE_AVAILABLE_TARGET_FPS_RANGES)
            ?.map { "${it.lower}..${it.upper}" }
            .orEmpty()

        val caps = c.get(CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES)?.toSet().orEmpty()
        val hwLevel = when (c.get(CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL)) {
            CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL_LEGACY -> "LEGACY"
            CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL_LIMITED -> "LIMITED"
            CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL_FULL -> "FULL"
            CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL_3 -> "LEVEL_3"
            CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL_EXTERNAL -> "EXTERNAL"
            else -> "UNKNOWN"
        }

        val supportsUltraHighRes = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_ULTRA_HIGH_RESOLUTION_SENSOR in caps
        } else false

        val physIds = runCatching { c.physicalCameraIds.toSet() }.getOrDefault(emptySet())

        return DeepSensorSpecs(
            id = id,
            isPhysicalOnly = isPhysicalOnly,
            parentLogicalIds = parentLogicalIds,
            facing = facing,
            lensRole = role,
            hardwareLevel = hwLevel,
            focalLengthsMm = focals,
            apertures = apertures,
            equivalent35mm = eq35,
            sensorSizeMm = sensorSizeMm,
            standardPixelArray = stdPixelStr,
            maxResolutionPixelArray = maxResPixels,
            zoomRatioRange = zoomRange,
            isoRange = isoRange,
            exposureRangeNs = expRangeNs,
            maxJpegSize = maxJpeg,
            maxUltraResJpegSize = maxUltraJpeg,
            maxYuvBurstSize = maxYuv,
            maxYuvBurstFps = maxYuvFps,
            maxJpegBurstFps = maxJpegFps,
            highSpeedModes = highSpeedModes,
            supportedFpsRanges = fpsRanges,
            supportsBurstCapture = CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_BURST_CAPTURE in caps,
            supportsZslReprocessing =
                CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_PRIVATE_REPROCESSING in caps ||
                    CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_YUV_REPROCESSING in caps,
            supportsRaw = CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_RAW in caps,
            supportsManualSensor = CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_MANUAL_SENSOR in caps,
            supportsUltraHighRes = supportsUltraHighRes,
            physicalSubSensorIds = physIds
        )
    }

    /**
     * Ghi nhận Physical Sensor ID thực sự hoạt động theo từng mức zoom (0.6x, 1x, 2x, 3x, 5x...)
     * từ TotalCaptureResult khi chạy preview thực tế.
     */
    class LivePhysicalSensorTracker {
        private val observedByPhysicalId = ConcurrentHashMap<String, Float>()

        fun onCaptureResult(result: CaptureResult) {
            val physId = result.get(CaptureResult.LOGICAL_MULTI_CAMERA_ACTIVE_PHYSICAL_ID) ?: return
            val focal = result.get(CaptureResult.LENS_FOCAL_LENGTH) ?: 0f
            observedByPhysicalId[physId] = focal
        }

        fun snapshotObservedSensors(): Map<String, Float> = HashMap(observedByPhysicalId)
    }

    private fun compute35mmEquivalent(c: CameraCharacteristics): Float? {
        val f = c.get(CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS)?.firstOrNull() ?: return null
        val s = c.get(CameraCharacteristics.SENSOR_INFO_PHYSICAL_SIZE) ?: return null
        val diag = hypot(s.width, s.height)
        if (f <= 0f || diag <= 0f) return null
        return f * 43.27f / diag
    }

    private fun classifyRole(facing: Int?, eq35: Float?, mainRef: Float?): String {
        if (facing == CameraCharacteristics.LENS_FACING_FRONT) return "Camera trước"
        if (facing == CameraCharacteristics.LENS_FACING_EXTERNAL) return "Camera ngoài"
        if (facing != CameraCharacteristics.LENS_FACING_BACK) return "Không xác định"
        if (eq35 == null || mainRef == null || mainRef <= 0f) return "Camera sau"
        val r = eq35 / mainRef
        return when {
            r < 0.78f -> "Ultra-wide"
            r > 1.25f -> "Telephoto"
            r in 0.88f..1.12f -> "Main / Wide"
            r < 1f -> "Góc rộng phụ"
            else -> "Tele trung"
        }
    }
}

/**
 * Bộ đệm vòng Zero-Shutter-Lag giữ sẵn N khung YUV gần nhất trong RAM.
 * Có thể gắn trực tiếp vào ImageAnalysis của CameraX (ingestImageProxy) hoặc Camera2 ImageReader.
 */
class ZslYuvRingBuffer(private val capacity: Int) {
    private val lock = ReentrantLock()
    private val ring = ArrayDeque<CompactYuvFrame>(capacity)

    fun push(frame: CompactYuvFrame) {
        lock.withLock {
            if (ring.size >= capacity) {
                ring.removeFirst()
            }
            ring.addLast(frame)
        }
    }

    fun ingestImageProxy(proxy: ImageProxy, iso: Int, exposureNs: Long) {
        if (proxy.format == ImageFormat.YUV_420_888) {
            push(CompactYuvFrame.fromImageProxy(proxy, iso, exposureNs))
        }
    }

    fun snapshotLatest(maxCount: Int): List<CompactYuvFrame> = lock.withLock {
        if (ring.isEmpty()) return emptyList()
        val takeCount = min(maxCount, ring.size)
        ring.toList().takeLast(takeCount)
    }

    fun clear() = lock.withLock { ring.clear() }
}

/**
 * Bộ cộng dồn YUV đa luồng (Streaming YUV Fusion) — tránh giữ 40–80 khung nén/thô cùng lúc
 * gây OOM, đồng thời căn chỉnh toàn cục + khử bóng ma theo ISO + tích luỹ chính xác Q8 (không banding).
 */
class StreamingYuvAccumulator(
    val width: Int,
    val height: Int,
    private val reference: CompactYuvFrame
) {
    private val pixelCount = width * height
    private val chromaWidth = reference.chromaWidth
    private val chromaHeight = reference.chromaHeight
    private val chromaCount = chromaWidth * chromaHeight

    private val ySum = LongArray(pixelCount)
    private val yWeightSum = IntArray(pixelCount)
    private val uSum = LongArray(chromaCount)
    private val vSum = LongArray(chromaCount)
    private val uvWeightSum = IntArray(chromaCount)

    private val refThumb: IntArray
    private val thumbW: Int
    private val thumbH: Int

    var mergedFrameCount = 1
        private set
    private val totalGhostChecks = AtomicLong(0L)
    private val rejectedGhostChecks = AtomicLong(0L)

    init {
        val baseWeight = 256
        for (i in 0 until pixelCount) {
            val yVal = reference.y[i].toInt() and 0xFF
            ySum[i] = yVal.toLong() * baseWeight
            yWeightSum[i] = baseWeight
        }
        for (i in 0 until chromaCount) {
            uSum[i] = (reference.u[i].toInt() and 0xFF).toLong() * baseWeight
            vSum[i] = (reference.v[i].toInt() and 0xFF).toLong() * baseWeight
            uvWeightSum[i] = baseWeight
        }
        val scale = min(1f, 160f / max(width, height).toFloat())
        thumbW = (width * scale).roundToInt().coerceAtLeast(32)
        thumbH = (height * scale).roundToInt().coerceAtLeast(32)
        refThumb = downsampleY(reference.y, width, height, thumbW, thumbH)
    }

    /**
     * Cộng dồn một khung YUV song song theo dải chẵn (64 dòng/dải) để hoàn tất trong ~10–20 ms.
     */
    fun accumulate(frame: CompactYuvFrame, executor: ExecutorService) {
        if (frame.width != width || frame.height != height) return
        val frameThumb = downsampleY(frame.y, width, height, thumbW, thumbH)
        val (dxThumb, dyThumb) = estimateGlobalShift(refThumb, frameThumb, thumbW, thumbH)
        val shiftX = ((dxThumb.toFloat() * width) / thumbW).roundToInt().coerceIn(-width / 12, width / 12)
        val shiftY = ((dyThumb.toFloat() * height) / thumbH).roundToInt().coerceIn(-height / 12, height / 12)

        val isoScale = sqrt((frame.iso / 100f).coerceIn(0.5f, 32f))
        val noiseSigma = (6.5f * isoScale).coerceIn(6f, 28f)
        val ghostCutoff = noiseSigma * 2.6f
        val chromaCutoff = ghostCutoff * 0.85f

        val refY = reference.y
        val curY = frame.y
        val refU = reference.u
        val curU = frame.u
        val curV = frame.v
        val cShiftX = shiftX / 2
        val cShiftY = shiftY / 2

        val stripeH = 64 // Bắt buộc là số chẵn để mỗi dải sở hữu vùng chroma không giao nhau
        val tasks = ArrayList<Callable<Unit>>()

        for (top in 0 until height step stripeH) {
            val bottom = min(height, top + stripeH)
            val cTop = top shr 1
            val cBottom = if (bottom >= height) chromaHeight else (bottom shr 1)
            tasks.add(Callable {
                var localChecks = 0L
                var localRejected = 0L

                for (y in top until bottom) {
                    val srcY = (y + shiftY).coerceIn(0, height - 1)
                    val dstRow = y * width
                    val srcRow = srcY * width
                    for (x in 0 until width) {
                        val srcX = (x + shiftX).coerceIn(0, width - 1)
                        val dstIdx = dstRow + x
                        val rVal = refY[dstIdx].toInt() and 0xFF
                        val cVal = curY[srcRow + srcX].toInt() and 0xFF
                        val diff = abs(cVal - rVal).toFloat()
                        localChecks++

                        val weight = if (diff <= noiseSigma) {
                            256
                        } else if (diff >= ghostCutoff) {
                            localRejected++
                            0
                        } else {
                            val t = 1f - ((diff - noiseSigma) / (ghostCutoff - noiseSigma))
                            (t * t * 256f).roundToInt().coerceIn(0, 256)
                        }

                        if (weight > 0) {
                            ySum[dstIdx] += cVal.toLong() * weight
                            yWeightSum[dstIdx] += weight
                        }
                    }
                }

                for (cy in cTop until cBottom) {
                    val srcCy = (cy + cShiftY).coerceIn(0, chromaHeight - 1)
                    val dstRow = cy * chromaWidth
                    val srcRow = srcCy * chromaWidth
                    for (cx in 0 until chromaWidth) {
                        val srcCx = (cx + cShiftX).coerceIn(0, chromaWidth - 1)
                        val dstIdx = dstRow + cx
                        val srcIdx = srcRow + srcCx
                        val du = abs((curU[srcIdx].toInt() and 0xFF) - (refU[dstIdx].toInt() and 0xFF)).toFloat()
                        if (du < chromaCutoff) {
                            val w = if (du <= noiseSigma) 256 else ((1f - du / chromaCutoff) * 256f).roundToInt().coerceIn(0, 256)
                            if (w > 0) {
                                uSum[dstIdx] += (curU[srcIdx].toInt() and 0xFF).toLong() * w
                                vSum[dstIdx] += (curV[srcIdx].toInt() and 0xFF).toLong() * w
                                uvWeightSum[dstIdx] += w
                            }
                        }
                    }
                }

                totalGhostChecks.addAndGet(localChecks)
                rejectedGhostChecks.addAndGet(localRejected)
                Unit
            })
        }

        executor.invokeAll(tasks).forEach { it.get() }
        mergedFrameCount++
    }

    fun ghostRejectionRatio(): Float {
        val checks = totalGhostChecks.get()
        return if (checks > 0L) rejectedGhostChecks.get().toFloat() / checks.toFloat() else 0f
    }

    fun renderFinalBitmap(
        executor: ExecutorService,
        sharpenStrength: Float = 0.28f
    ): Bitmap {
        val mergedY = IntArray(pixelCount)
        for (i in 0 until pixelCount) {
            val w = yWeightSum[i].coerceAtLeast(1)
            mergedY[i] = ((ySum[i] + (w shr 1)) / w).toInt().coerceIn(0, 255)
        }
        val mergedU = IntArray(chromaCount)
        val mergedV = IntArray(chromaCount)
        for (i in 0 until chromaCount) {
            val w = uvWeightSum[i].coerceAtLeast(1)
            mergedU[i] = ((uSum[i] + (w shr 1)) / w).toInt().coerceIn(0, 255)
            mergedV[i] = ((vSum[i] + (w shr 1)) / w).toInt().coerceIn(0, 255)
        }

        val argb = IntArray(pixelCount)
        val stripeH = 64
        val tasks = ArrayList<Callable<Unit>>()
        val sharp = sharpenStrength.coerceIn(0f, 0.8f)

        for (top in 0 until height step stripeH) {
            val bottom = min(height, top + stripeH)
            tasks.add(Callable {
                for (y in top until bottom) {
                    val rowOff = y * width
                    val upOff = max(0, y - 1) * width
                    val dnOff = min(height - 1, y + 1) * width
                    val cRowOff = (y shr 1) * chromaWidth

                    for (x in 0 until width) {
                        val idx = rowOff + x
                        val centerY = mergedY[idx]
                        val finalY = if (sharp > 0.01f && x in 1 until width - 1 && y in 1 until height - 1) {
                            val avgNbr = (
                                mergedY[idx - 1] + mergedY[idx + 1] +
                                    mergedY[upOff + x] + mergedY[dnOff + x]
                                ) shr 2
                            val detail = centerY - avgNbr
                            if (abs(detail) <= 3) centerY
                            else (centerY + detail * sharp).roundToInt().coerceIn(0, 255)
                        } else {
                            centerY
                        }

                        val cIdx = cRowOff + (x shr 1)
                        val u = mergedU[cIdx] - 128
                        val v = mergedV[cIdx] - 128

                        val r = (finalY + ((359 * v) shr 8)).coerceIn(0, 255)
                        val g = (finalY - ((88 * u + 183 * v) shr 8)).coerceIn(0, 255)
                        val b = (finalY + ((454 * u) shr 8)).coerceIn(0, 255)
                        argb[idx] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
                    }
                }
            })
        }
        executor.invokeAll(tasks).forEach { it.get() }

        return Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply {
            setPixels(argb, 0, width, 0, 0, width, height)
        }
    }

    companion object {
        /** Chọn khung sắc nét nhất làm gốc rồi khởi tạo bộ tích luỹ từ các khung đầu tiên. */
        fun fromInitialFrames(
            frames: List<CompactYuvFrame>,
            executor: ExecutorService
        ): StreamingYuvAccumulator? {
            if (frames.isEmpty()) return null
            val sharpest = frames.maxByOrNull { it.sharpnessScore } ?: frames.first()
            val acc = StreamingYuvAccumulator(sharpest.width, sharpest.height, sharpest)
            for (f in frames) {
                if (f !== sharpest) acc.accumulate(f, executor)
            }
            return acc
        }
    }

    private fun downsampleY(src: ByteArray, w: Int, h: Int, tw: Int, th: Int): IntArray {
        val out = IntArray(tw * th)
        for (ty in 0 until th) {
            val sy = (ty * h / th).coerceIn(0, h - 1) * w
            val dy = ty * tw
            for (tx in 0 until tw) {
                val sx = (tx * w / tw).coerceIn(0, w - 1)
                out[dy + tx] = src[sy + sx].toInt() and 0xFF
            }
        }
        return out
    }

    private fun estimateGlobalShift(ref: IntArray, cur: IntArray, w: Int, h: Int): Pair<Int, Int> {
        val maxShift = 6
        val border = maxShift + 2
        var bestDx = 0
        var bestDy = 0
        var bestErr = Long.MAX_VALUE
        for (dy in -maxShift..maxShift) {
            for (dx in -maxShift..maxShift) {
                var err = 0L
                var samples = 0
                var y = border
                while (y < h - border) {
                    var x = border
                    while (x < w - border - 1) {
                        val rIdx = y * w + x
                        val cIdx = (y + dy) * w + (x + dx)
                        val rg = abs(ref[rIdx] - ref[rIdx + 1]) + abs(ref[rIdx] - ref[rIdx + w])
                        val cg = abs(cur[cIdx] - cur[cIdx + 1]) + abs(cur[cIdx] - cur[cIdx + w])
                        err += abs(rg - cg)
                        samples++
                        x += 2
                    }
                    y += 2
                }
                if (samples > 0 && err < bestErr) {
                    bestErr = err
                    bestDx = dx
                    bestDy = dy
                }
            }
        }
        return bestDx to bestDy
    }
}

/**
 * Động cơ chụp liên tục tốc độ cao ở tầng Camera2 API (trực tiếp captureBurst trên YUV_420_888).
 */
class UltraFastBurstEngine(private val context: Context) {

    companion object {
        private const val TAG = "DEEP_BURST_ENGINE"
    }

    private val workerPool: ExecutorService = Executors.newFixedThreadPool(
        Runtime.getRuntime().availableProcessors().coerceIn(2, 8)
    )
    private var cameraThread: HandlerThread? = null
    private var cameraHandler: Handler? = null
    private var yuvReader: ImageReader? = null
    private var cameraDevice: CameraDevice? = null
    private var captureSession: CameraCaptureSession? = null
    private var currentCharacteristics: CameraCharacteristics? = null
    private var activePreviewSurface: Surface? = null
    private val zslBuffer = ZslYuvRingBuffer(capacity = 12)
    private val burstInProgress = AtomicBoolean(false)

    @Volatile
    var latestActivePhysicalId: String? = null
        private set

    @Volatile
    private var lastKnownIso: Int = 200

    @Volatile
    private var lastKnownExposureNs: Long = 10_000_000L

    fun updateExposureMetadata(iso: Int, exposureNs: Long) {
        if (iso > 0) lastKnownIso = iso
        if (exposureNs > 0L) lastKnownExposureNs = exposureNs
    }

    fun planBurst(
        cameraId: String,
        requestedFrames: Int,
        requestedWindowMs: Long,
        preferHighFpsOverMaxRes: Boolean = false
    ): BurstFeasibilityPlan {
        val manager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
        val c = manager.getCameraCharacteristics(cameraId)
        val map = c.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP)
            ?: error("StreamConfigurationMap không khả dụng cho camera $cameraId")

        val yuvSizes = map.getOutputSizes(ImageFormat.YUV_420_888)
            ?.filter { it.width > 0 && it.height > 0 }
            .orEmpty()
        require(yuvSizes.isNotEmpty()) { "Camera $cameraId không hỗ trợ YUV_420_888" }

        require(requestedFrames >= 2) { "Cần ít nhất 2 khung để ghép YUV burst" }
        val targetFpsNeeded = requestedFrames * 1000f / requestedWindowMs.coerceAtLeast(100L)
        // The accumulator holds fixed-point planes and a full ARGB output in memory.
        // Budget approximately 26 bytes/output pixel and keep it below 14% of the app heap.
        val maxSafePixels = (
            Runtime.getRuntime().maxMemory().toDouble() * 0.14 / 26.0
        ).toLong().coerceIn(1_000_000L, 6_000_000L)
        val memoryBoundedSizes = yuvSizes.filter {
            it.width.toLong() * it.height.toLong() <= maxSafePixels
        }.ifEmpty {
            listOf(yuvSizes.minByOrNull { it.width.toLong() * it.height.toLong() }!!)
        }
        val frameDurationBySize = memoryBoundedSizes.associateWith { size ->
            runCatching { map.getOutputMinFrameDuration(ImageFormat.YUV_420_888, size) }
                .getOrDefault(0L)
        }
        val requiredFrameDurationNs = (
            1_000_000_000.0 / targetFpsNeeded.coerceAtLeast(0.1f)
        ).toLong()
        val chosenSize = if (preferHighFpsOverMaxRes) {
            val meetingFps = memoryBoundedSizes.filter { size ->
                val duration = frameDurationBySize[size] ?: 0L
                duration > 0L && duration <= requiredFrameDurationNs
            }
            when {
                meetingFps.isNotEmpty() ->
                    meetingFps.maxByOrNull { it.width.toLong() * it.height.toLong() }!!
                frameDurationBySize.values.any { it > 0L } ->
                    memoryBoundedSizes.filter { (frameDurationBySize[it] ?: 0L) > 0L }
                        .minWithOrNull(
                            compareBy<Size> { frameDurationBySize[it] ?: Long.MAX_VALUE }
                                .thenBy { it.width.toLong() * it.height.toLong() }
                        )!!
                else -> memoryBoundedSizes.minByOrNull { it.width.toLong() * it.height.toLong() }!!
            }
        } else {
            memoryBoundedSizes.maxByOrNull { it.width.toLong() * it.height.toLong() }!!
        }
        val reportedDurationNs = frameDurationBySize[chosenSize] ?: 0L
        val fallbackFps = c.get(CameraCharacteristics.CONTROL_AE_AVAILABLE_TARGET_FPS_RANGES)
            ?.maxOfOrNull { it.upper }?.coerceIn(1, 240) ?: 30
        val minDurationNs = (reportedDurationNs.takeIf { it > 0L }
            ?: (1_000_000_000L / fallbackFps)).coerceAtLeast(1_000_000L)
        val sensorMaxFps = (1_000_000_000f / minDurationNs.toFloat()).coerceAtMost(240f)
        val minTotalMs = ((requestedFrames * minDurationNs) / 1_000_000L).coerceAtLeast(1L)

        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        am.getMemoryInfo(memInfo)
        val frameBytes = chosenSize.width.toLong() * chosenSize.height.toLong() * 3L / 2L
        val safeReaderSlots = ((memInfo.availMem * 0.08) / frameBytes.coerceAtLeast(1L))
            .toInt().coerceIn(4, 8)
        val useStreaming = requestedFrames > 10 || frameBytes * requestedFrames > memInfo.availMem * 0.25

        val achievable = minTotalMs <= (requestedWindowMs * 1.1f)
        val reason = if (achievable) {
            "Khả thi: ${chosenSize.width}x${chosenSize.height} đạt tối đa ~${"%.1f".format(Locale.US, sensorMaxFps)} FPS " +
                "(tối thiểu ~${minTotalMs}ms cho $requestedFrames khung)."
        } else {
            "Giới hạn phần cứng ở ${chosenSize.width}x${chosenSize.height}: cảm biến chỉ đọc tối đa " +
                "~${"%.1f".format(Locale.US, sensorMaxFps)} FPS (~${minTotalMs}ms cho $requestedFrames khung, vượt ${requestedWindowMs}ms). " +
                "Cần giảm độ phân giải luồng YUV hoặc giảm số khung."
        }

        return BurstFeasibilityPlan(
            requestedFrames = requestedFrames,
            requestedWindowMs = requestedWindowMs,
            chosenYuvSize = chosenSize,
            sensorMaxYuvFps = sensorMaxFps,
            estimatedMinDurationMs = minTotalMs,
            achievableInRequestedWindow = achievable,
            recommendedMaxImagesInReader = safeReaderSlots,
            useStreamingMerge = useStreaming,
            reason = reason
        )
    }

    @SuppressLint("MissingPermission")
    fun openSession(
        cameraId: String,
        previewSurface: Surface?,
        burstSize: Size,
        maxReaderImages: Int = 8,
        onReady: (Boolean, String) -> Unit
    ) {
        closeSession()
        val thread = HandlerThread("DeepBurstCamThread").apply { start() }
        val handler = Handler(thread.looper)
        cameraThread = thread
        cameraHandler = handler

        val manager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
        val chars = runCatching { manager.getCameraCharacteristics(cameraId) }.getOrNull()
        if (chars == null) {
            onReady(false, "Không đọc được CameraCharacteristics của $cameraId")
            return
        }
        currentCharacteristics = chars
        activePreviewSurface = previewSurface

        val reader = ImageReader.newInstance(
            burstSize.width,
            burstSize.height,
            ImageFormat.YUV_420_888,
            maxReaderImages.coerceIn(4, 24)
        )
        yuvReader = reader

        runCatching {
            manager.openCamera(cameraId, object : CameraDevice.StateCallback() {
                override fun onOpened(device: CameraDevice) {
                    cameraDevice = device
                    val outputs = buildList {
                        if (previewSurface != null) add(OutputConfiguration(previewSurface))
                        add(OutputConfiguration(reader.surface))
                    }
                    val sessionConfig = SessionConfiguration(
                        SessionConfiguration.SESSION_REGULAR,
                        outputs,
                        workerPool,
                        object : CameraCaptureSession.StateCallback() {
                            override fun onConfigured(session: CameraCaptureSession) {
                                captureSession = session
                                startPreviewRepeating(device, session, previewSurface)
                                onReady(true, "Session Camera2 sẵn sàng ở ${burstSize.width}x${burstSize.height}")
                            }

                            override fun onConfigureFailed(session: CameraCaptureSession) {
                                onReady(false, "CameraCaptureSession.onConfigureFailed")
                            }
                        }
                    )
                    runCatching { device.createCaptureSession(sessionConfig) }
                        .onFailure { onReady(false, "createCaptureSession thất bại: ${it.message}") }
                }

                override fun onDisconnected(device: CameraDevice) {
                    device.close()
                    cameraDevice = null
                }

                override fun onError(device: CameraDevice, error: Int) {
                    device.close()
                    cameraDevice = null
                    onReady(false, "CameraDevice error=$error")
                }
            }, handler)
        }.onFailure {
            onReady(false, "openCamera thất bại: ${it.message}")
        }
    }

    private fun startPreviewRepeating(
        device: CameraDevice,
        session: CameraCaptureSession,
        previewSurface: Surface?
    ) {
        if (previewSurface == null) return
        val req = device.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW).apply {
            addTarget(previewSurface)
            set(CaptureRequest.CONTROL_MODE, CaptureRequest.CONTROL_MODE_AUTO)
            set(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE)
            chooseBestHighFpsRange(currentCharacteristics)?.let {
                set(CaptureRequest.CONTROL_AE_TARGET_FPS_RANGE, it)
            }
        }.build()
        session.setRepeatingRequest(req, object : CameraCaptureSession.CaptureCallback() {
            override fun onCaptureCompleted(
                session: CameraCaptureSession,
                request: CaptureRequest,
                result: TotalCaptureResult
            ) {
                latestActivePhysicalId = result.get(CaptureResult.LOGICAL_MULTI_CAMERA_ACTIVE_PHYSICAL_ID)
                result.get(CaptureResult.SENSOR_SENSITIVITY)?.let { lastKnownIso = it }
                result.get(CaptureResult.SENSOR_EXPOSURE_TIME)?.let { lastKnownExposureNs = it }
            }
        }, cameraHandler)
    }

    /**
     * Chụp loạt siêu nhanh bằng Camera2 `captureBurst`:
     * - Luồng HAL callback chỉ copy gọn YUV + `img.close()` ngay lập tức.
     * - Luồng merge riêng chọn khung nét nhất trong nhóm đầu rồi cộng dồn song song đa nhân.
     * - Semaphore điều tiết hàng đợi in-flight tránh tràn `ImageReader.maxImages`.
     */
    fun captureAndMergeBurst(
        targetFrames: Int,
        timeoutMs: Long = 10_000L,
        preferredFps: Float? = null
    ): Pair<Bitmap?, BurstCaptureStats> {
        val device = cameraDevice ?: error("CameraDevice chưa mở")
        val session = captureSession ?: error("CameraCaptureSession chưa sẵn sàng")
        val reader = yuvReader ?: error("ImageReader chưa khởi tạo")
        val handler = cameraHandler ?: error("CameraHandler chưa khởi tạo")

        if (!burstInProgress.compareAndSet(false, true)) {
            error("Đang có một loạt chụp chạy")
        }

        val capturedMetaByTs = ConcurrentHashMap<Long, Pair<Int, Long>>()
        val timestamps = ArrayList<Long>(targetFrames)
        val inFlightLimit = reader.maxImages.coerceIn(2, 24)
        val frameQueue = LinkedBlockingQueue<CompactYuvFrame>(inFlightLimit + 2)
        val inFlightSlots = Semaphore(inFlightLimit)
        val doneLatch = CountDownLatch(1)
        val receivedCount = AtomicInteger(0)
        val failedCount = AtomicInteger(0)
        val stopConsumer = AtomicBoolean(false)
        var activePhysId: String? = latestActivePhysicalId
        var accumulator: StreamingYuvAccumulator? = null

        val consumerThread = Thread({
            val warmUpFrames = ArrayList<CompactYuvFrame>(3)
            val warmUpTarget = min(3, targetFrames)
            while (!stopConsumer.get() || frameQueue.isNotEmpty()) {
                val frame = frameQueue.poll(40, TimeUnit.MILLISECONDS) ?: continue
                if (accumulator == null) {
                    warmUpFrames.add(frame)
                    if (warmUpFrames.size >= warmUpTarget || stopConsumer.get()) {
                        val built = StreamingYuvAccumulator.fromInitialFrames(warmUpFrames, workerPool)
                        accumulator = built
                        val released = warmUpFrames.size
                        warmUpFrames.clear()
                        inFlightSlots.release(released)
                    }
                } else {
                    try {
                        accumulator!!.accumulate(frame, workerPool)
                    } finally {
                        inFlightSlots.release()
                    }
                }
            }
            if (accumulator == null && warmUpFrames.isNotEmpty()) {
                accumulator = StreamingYuvAccumulator.fromInitialFrames(warmUpFrames, workerPool)
                val released = warmUpFrames.size
                warmUpFrames.clear()
                inFlightSlots.release(released)
            }
        }, "DeepBurstMergeConsumer").apply { start() }

        val startNs = SystemClock.elapsedRealtimeNanos()

        reader.setOnImageAvailableListener({ r ->
            val img = r.acquireNextImage() ?: return@setOnImageAvailableListener
            var handedToConsumer = false
            try {
                if (receivedCount.get() < targetFrames) {
                    val meta = capturedMetaByTs.remove(img.timestamp)
                    val iso = meta?.first ?: lastKnownIso
                    val exp = meta?.second ?: lastKnownExposureNs
                    val frame = CompactYuvFrame.fromImage(img, iso, exp)
                    val queued = frameQueue.offer(frame)
                    if (queued) {
                        synchronized(timestamps) { timestamps.add(frame.timestampNs) }
                        handedToConsumer = true
                        val got = receivedCount.incrementAndGet()
                        if (got + failedCount.get() >= targetFrames) doneLatch.countDown()
                    } else {
                        val failed = failedCount.incrementAndGet()
                        if (receivedCount.get() + failed >= targetFrames) doneLatch.countDown()
                    }
                }
            } catch (t: Throwable) {
                val failed = failedCount.incrementAndGet()
                if (receivedCount.get() + failed >= targetFrames) doneLatch.countDown()
                Log.e(TAG, "Lỗi khi đọc khung YUV burst", t)
            } finally {
                img.close()
                if (!handedToConsumer) {
                    inFlightSlots.release()
                }
            }
        }, handler)

        try {
            val caps = currentCharacteristics
                ?.get(CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES)?.toSet().orEmpty()
            val supportsZslTemplate =
                CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_PRIVATE_REPROCESSING in caps ||
                    CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_YUV_REPROCESSING in caps
            val template = if (supportsZslTemplate) {
                CameraDevice.TEMPLATE_ZERO_SHUTTER_LAG
            } else {
                CameraDevice.TEMPLATE_STILL_CAPTURE
            }

            val bestFps = chooseBestHighFpsRange(currentCharacteristics, preferredFps)
            val capabilities = currentCharacteristics
                ?.get(CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES).orEmpty()
            val manualSensorAvailable =
                CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_MANUAL_SENSOR in capabilities
            val sensorIsoRange = currentCharacteristics
                ?.get(CameraCharacteristics.SENSOR_INFO_SENSITIVITY_RANGE)
            val sensorExposureRange = currentCharacteristics
                ?.get(CameraCharacteristics.SENSOR_INFO_EXPOSURE_TIME_RANGE)
            val safeIso = sensorIsoRange?.let {
                lastKnownIso.coerceIn(it.lower, it.upper)
            } ?: lastKnownIso.coerceIn(50, 12_800)
            val safeExposureNs = sensorExposureRange?.let {
                lastKnownExposureNs.coerceIn(it.lower, it.upper)
            } ?: lastKnownExposureNs.coerceAtLeast(1_000_000L)
            val desiredFrameDurationNs = preferredFps
                ?.takeIf { it.isFinite() && it > 0f }
                ?.let { (1_000_000_000.0 / it.toDouble()).toLong() }
                ?: safeExposureNs
            val maxSensorFrameDurationNs = currentCharacteristics
                ?.get(CameraCharacteristics.SENSOR_INFO_MAX_FRAME_DURATION)
                ?.takeIf { it > 0L } ?: Long.MAX_VALUE
            val safeFrameDurationNs = max(
                safeExposureNs,
                desiredFrameDurationNs.coerceAtMost(maxSensorFrameDurationNs)
            )
            val batchSize = min(inFlightLimit / 2, 4).coerceAtLeast(1)
            val deadlineNs = startNs + timeoutMs.coerceAtLeast(500L) * 1_000_000L
            var submitted = 0

            val cb = object : CameraCaptureSession.CaptureCallback() {
                override fun onCaptureCompleted(
                    session: CameraCaptureSession,
                    request: CaptureRequest,
                    result: TotalCaptureResult
                ) {
                    val ts = result.get(CaptureResult.SENSOR_TIMESTAMP) ?: return
                    val iso = result.get(CaptureResult.SENSOR_SENSITIVITY) ?: lastKnownIso
                    val exp = result.get(CaptureResult.SENSOR_EXPOSURE_TIME) ?: lastKnownExposureNs
                    lastKnownIso = iso
                    lastKnownExposureNs = exp
                    activePhysId = result.get(CaptureResult.LOGICAL_MULTI_CAMERA_ACTIVE_PHYSICAL_ID)
                        ?: activePhysId
                    if (capturedMetaByTs.size > 256) capturedMetaByTs.clear()
                    capturedMetaByTs[ts] = iso to exp
                }

                override fun onCaptureFailed(
                    session: CameraCaptureSession,
                    request: CaptureRequest,
                    failure: CaptureFailure
                ) {
                    Log.w(TAG, "Burst frame failed reason=${failure.reason}")
                    inFlightSlots.release()
                    val f = failedCount.incrementAndGet()
                    if (receivedCount.get() + f >= targetFrames) {
                        doneLatch.countDown()
                    }
                }
            }

            while (submitted < targetFrames) {
                val remWaitMs = ((deadlineNs - SystemClock.elapsedRealtimeNanos()) / 1_000_000L)
                if (remWaitMs <= 0L) break
                val countNow = min(batchSize, targetFrames - submitted)
                if (!inFlightSlots.tryAcquire(countNow, remWaitMs, TimeUnit.MILLISECONDS)) {
                    break
                }
                val requests = ArrayList<CaptureRequest>(countNow)
                for (i in 0 until countNow) {
                    val b = device.createCaptureRequest(template).apply {
                        addTarget(reader.surface)
                        set(CaptureRequest.CONTROL_MODE, CaptureRequest.CONTROL_MODE_AUTO)
                        if (manualSensorAvailable) {
                            // Carry forward the last live Camera2 exposure. Frame duration is never
                            // shorter than the exposure itself, so a slow night exposure is not faked.
                            set(CaptureRequest.CONTROL_AE_MODE, CaptureRequest.CONTROL_AE_MODE_OFF)
                            set(CaptureRequest.SENSOR_SENSITIVITY, safeIso)
                            set(CaptureRequest.SENSOR_EXPOSURE_TIME, safeExposureNs)
                            set(CaptureRequest.SENSOR_FRAME_DURATION, safeFrameDurationNs)
                        } else {
                            // Let AE converge where manual sensor requests are unavailable.
                            set(CaptureRequest.CONTROL_AE_MODE, CaptureRequest.CONTROL_AE_MODE_ON)
                            set(CaptureRequest.CONTROL_AE_LOCK, false)
                        }
                        set(CaptureRequest.CONTROL_AWB_LOCK, true)
                        set(CaptureRequest.FLASH_MODE, CaptureRequest.FLASH_MODE_OFF)
                        set(CaptureRequest.NOISE_REDUCTION_MODE, CaptureRequest.NOISE_REDUCTION_MODE_FAST)
                        set(CaptureRequest.EDGE_MODE, CaptureRequest.EDGE_MODE_FAST)
                        set(CaptureRequest.CONTROL_ENABLE_ZSL, true)
                        if (supportsZslTemplate) {
                            set(
                                CaptureRequest.CONTROL_CAPTURE_INTENT,
                                CaptureRequest.CONTROL_CAPTURE_INTENT_ZERO_SHUTTER_LAG
                            )
                        }
                        if (!manualSensorAvailable && bestFps != null) {
                            set(CaptureRequest.CONTROL_AE_TARGET_FPS_RANGE, bestFps)
                        }
                    }
                    requests.add(b.build())
                }
                try {
                    session.captureBurst(requests, cb, handler)
                    submitted += countNow
                } catch (e: Throwable) {
                    inFlightSlots.release(countNow)
                    throw e
                }
            }

            val remLatchMs = ((deadlineNs - SystemClock.elapsedRealtimeNanos()) / 1_000_000L).coerceAtLeast(100L)
            if (submitted > 0) {
                doneLatch.await(remLatchMs, TimeUnit.MILLISECONDS)
            }
            val captureEndNs = SystemClock.elapsedRealtimeNanos()
            val captureMs = ((captureEndNs - startNs) / 1_000_000L).coerceAtLeast(1L)

            stopConsumer.set(true)
            consumerThread.join(10_000L)

            val mergeStartNs = SystemClock.elapsedRealtimeNanos()
            val acc = accumulator
            val bitmap = acc?.renderFinalBitmap(workerPool)
            val mergeMs = ((SystemClock.elapsedRealtimeNanos() - mergeStartNs) / 1_000_000L).coerceAtLeast(0L)

            val tsCopy = synchronized(timestamps) { timestamps.sorted() }
            val intervals = if (tsCopy.size >= 2) {
                (1 until tsCopy.size).map { idx -> (tsCopy[idx] - tsCopy[idx - 1]) / 1_000_000f }
            } else emptyList()

            val fps = if (tsCopy.size >= 2) {
                val spanNs = (tsCopy.last() - tsCopy.first()).coerceAtLeast(1L)
                (tsCopy.size - 1) * 1_000_000_000f / spanNs.toFloat()
            } else {
                receivedCount.get() * 1000f / captureMs.toFloat()
            }

            return bitmap to BurstCaptureStats(
                capturedCount = receivedCount.get(),
                mergedCount = acc?.mergedFrameCount ?: 0,
                failedFrameCount = failedCount.get(),
                rejectedGhostPixelsRatio = acc?.ghostRejectionRatio() ?: 0f,
                captureElapsedMs = captureMs,
                mergeElapsedMs = mergeMs,
                achievedFps = fps,
                frameTimestampsNs = tsCopy,
                frameIntervalsMs = intervals,
                activePhysicalId = activePhysId
            )
        } finally {
            stopConsumer.set(true)
            reader.setOnImageAvailableListener(null, null)
            burstInProgress.set(false)
        }
    }

    /**
     * Chế độ Repeating-Burst không khoảng trễ giữa các lô (dành cho 4–16 khung như 8 tấm/1s):
     * Đẩy sensor bằng `setRepeatingRequest` liên tục ở FPS cao nhất rồi mới gộp sau khi thu xong.
     */
    fun captureFastBurstToMemory(
        targetFrames: Int = 8,
        timeoutMs: Long = 3_000L
    ): Pair<Bitmap?, BurstCaptureStats> {
        val device = cameraDevice ?: error("CameraDevice chưa mở")
        val session = captureSession ?: error("CameraCaptureSession chưa sẵn sàng")
        val reader = yuvReader ?: error("ImageReader chưa khởi tạo")
        val handler = cameraHandler ?: error("CameraHandler chưa khởi tạo")

        if (!burstInProgress.compareAndSet(false, true)) {
            error("Đang có một loạt chụp chạy")
        }

        val safeTarget = targetFrames.coerceIn(1, 24)
        val collected = ArrayList<CompactYuvFrame>(safeTarget)
        val capturedMetaByTs = ConcurrentHashMap<Long, Pair<Int, Long>>()
        val doneLatch = CountDownLatch(1)
        var activePhysId: String? = latestActivePhysicalId
        val startNs = SystemClock.elapsedRealtimeNanos()

        reader.setOnImageAvailableListener({ r ->
            val img = r.acquireNextImage() ?: return@setOnImageAvailableListener
            try {
                val done = synchronized(collected) { collected.size >= safeTarget }
                if (!done) {
                    val meta = capturedMetaByTs.remove(img.timestamp)
                    val frame = CompactYuvFrame.fromImage(
                        img,
                        meta?.first ?: lastKnownIso,
                        meta?.second ?: lastKnownExposureNs
                    )
                    val reached = synchronized(collected) {
                        if (collected.size < safeTarget) {
                            collected.add(frame)
                            collected.size >= safeTarget
                        } else false
                    }
                    if (reached) doneLatch.countDown()
                }
            } catch (t: Throwable) {
                Log.e(TAG, "Lỗi đọc repeating burst", t)
            } finally {
                img.close()
            }
        }, handler)

        try {
            val bestFps = chooseBestHighFpsRange(currentCharacteristics)
            val req = device.createCaptureRequest(CameraDevice.TEMPLATE_PREVIEW).apply {
                activePreviewSurface?.let { addTarget(it) }
                addTarget(reader.surface)
                set(CaptureRequest.CONTROL_MODE, CaptureRequest.CONTROL_MODE_AUTO)
                set(CaptureRequest.CONTROL_AE_LOCK, true)
                set(CaptureRequest.CONTROL_AWB_LOCK, true)
                set(CaptureRequest.FLASH_MODE, CaptureRequest.FLASH_MODE_OFF)
                set(CaptureRequest.NOISE_REDUCTION_MODE, CaptureRequest.NOISE_REDUCTION_MODE_FAST)
                set(CaptureRequest.EDGE_MODE, CaptureRequest.EDGE_MODE_FAST)
                if (bestFps != null) set(CaptureRequest.CONTROL_AE_TARGET_FPS_RANGE, bestFps)
            }.build()

            session.setRepeatingRequest(req, object : CameraCaptureSession.CaptureCallback() {
                override fun onCaptureCompleted(
                    session: CameraCaptureSession,
                    request: CaptureRequest,
                    result: TotalCaptureResult
                ) {
                    val ts = result.get(CaptureResult.SENSOR_TIMESTAMP) ?: return
                    val iso = result.get(CaptureResult.SENSOR_SENSITIVITY) ?: lastKnownIso
                    val exp = result.get(CaptureResult.SENSOR_EXPOSURE_TIME) ?: lastKnownExposureNs
                    lastKnownIso = iso
                    lastKnownExposureNs = exp
                    activePhysId = result.get(CaptureResult.LOGICAL_MULTI_CAMERA_ACTIVE_PHYSICAL_ID)
                        ?: activePhysId
                    if (capturedMetaByTs.size > 128) capturedMetaByTs.clear()
                    capturedMetaByTs[ts] = iso to exp
                }
            }, handler)

            doneLatch.await(timeoutMs.coerceAtLeast(300L), TimeUnit.MILLISECONDS)
            val captureMs = ((SystemClock.elapsedRealtimeNanos() - startNs) / 1_000_000L).coerceAtLeast(1L)

            // Trả preview về luồng bình thường ngay trước khi gộp ảnh
            runCatching {
                if (activePreviewSurface != null) startPreviewRepeating(device, session, activePreviewSurface)
                else session.stopRepeating()
            }

            val framesCopy = synchronized(collected) { collected.toList() }
            val mergeStartNs = SystemClock.elapsedRealtimeNanos()
            val acc = StreamingYuvAccumulator.fromInitialFrames(framesCopy, workerPool)
            val bitmap = acc?.renderFinalBitmap(workerPool)
            val mergeMs = ((SystemClock.elapsedRealtimeNanos() - mergeStartNs) / 1_000_000L).coerceAtLeast(0L)

            val tsCopy = framesCopy.map { it.timestampNs }.sorted()
            val intervals = if (tsCopy.size >= 2) {
                (1 until tsCopy.size).map { idx -> (tsCopy[idx] - tsCopy[idx - 1]) / 1_000_000f }
            } else emptyList()
            val fps = if (tsCopy.size >= 2) {
                val spanNs = (tsCopy.last() - tsCopy.first()).coerceAtLeast(1L)
                (tsCopy.size - 1) * 1_000_000_000f / spanNs.toFloat()
            } else framesCopy.size * 1000f / captureMs.toFloat()

            return bitmap to BurstCaptureStats(
                capturedCount = framesCopy.size,
                mergedCount = acc?.mergedFrameCount ?: 0,
                failedFrameCount = (failedCount.get() + (targetFrames - framesCopy.size - failedCount.get()).coerceAtLeast(0)),
                rejectedGhostPixelsRatio = acc?.ghostRejectionRatio() ?: 0f,
                captureElapsedMs = captureMs,
                mergeElapsedMs = mergeMs,
                achievedFps = fps,
                frameTimestampsNs = tsCopy,
                frameIntervalsMs = intervals,
                activePhysicalId = activePhysId
            )
        } finally {
            reader.setOnImageAvailableListener(null, null)
            burstInProgress.set(false)
        }
    }

    /**
     * Trả kết quả tức thì từ ZSL Ring Buffer (khi đang gắn với ImageAnalysis hoặc Preview YUV).
     */
    fun mergeFromZslBuffer(maxFrames: Int = 8): Bitmap? {
        val frames = zslBuffer.snapshotLatest(maxFrames)
        val acc = StreamingYuvAccumulator.fromInitialFrames(frames, workerPool) ?: return null
        return acc.renderFinalBitmap(workerPool)
    }

    fun zslBuffer(): ZslYuvRingBuffer = zslBuffer

    private fun chooseBestHighFpsRange(
        c: CameraCharacteristics?,
        preferredFps: Float? = null
    ): Range<Int>? {
        val ranges = c?.get(CameraCharacteristics.CONTROL_AE_AVAILABLE_TARGET_FPS_RANGES)
            ?.toList().orEmpty()
        if (ranges.isEmpty()) return null
        val requestedUpper = preferredFps
            ?.takeIf { it.isFinite() && it > 0f }
            ?.roundToInt()
            ?: return ranges.maxWithOrNull(
                compareBy<Range<Int>> { it.upper }.thenBy { it.lower }
            )
        val bounded = ranges.filter { it.upper <= requestedUpper }
        return bounded.maxWithOrNull(
            compareBy<Range<Int>> { it.upper }.thenBy { it.lower }
        ) ?: ranges.minWithOrNull(
            compareBy<Range<Int>> { kotlin.math.abs(it.upper - requestedUpper) }
                .thenBy { it.upper }
        )
    }

    fun closeSession() {
        runCatching { captureSession?.close() }
        captureSession = null
        runCatching { cameraDevice?.close() }
        cameraDevice = null
        runCatching { yuvReader?.close() }
        yuvReader = null
        activePreviewSurface = null
        runCatching { cameraThread?.quitSafely() }
        cameraThread = null
        cameraHandler = null
        zslBuffer.clear()
    }

    fun shutdown() {
        closeSession()
        workerPool.shutdownNow()
    }
}
