package com.example.camui

import android.Manifest
import android.annotation.SuppressLint
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.ImageFormat
import android.hardware.camera2.CameraCaptureSession
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraDevice
import android.hardware.camera2.CameraManager
import android.hardware.camera2.CameraMetadata
import android.hardware.camera2.CaptureFailure
import android.hardware.camera2.CaptureRequest
import android.hardware.camera2.params.OutputConfiguration
import android.hardware.camera2.params.SessionConfiguration
import android.media.ImageReader
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.provider.MediaStore
import android.util.Size
import android.view.Surface
import androidx.camera.camera2.interop.Camera2CameraInfo
import androidx.camera.core.Camera
import androidx.camera.core.CameraInfo
import androidx.core.content.ContextCompat
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executor
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Central Camera2 inventory and ID bridge.
 *
 * Android only exposes IDs that the camera service permits this app to inspect. Numeric
 * probing is best-effort; it does not bypass SELinux, vendor permissions, or HAL policy.
 */
enum class CameraKitSource { LISTED, PHYSICAL, PROBED_HIDDEN }

data class CamInfo(
    val id: String,
    val source: CameraKitSource,
    val facing: String,
    val isLogical: Boolean,
    val physicalIds: Set<String>,
    val parentLogicalId: String?,
    val focalLengths: List<Float>,
    val sensorMm: String,
    val maxJpeg: Size?,
    internal val characteristics: CameraCharacteristics
)

data class CameraScanResult(
    val cameras: List<CamInfo>,
    val publicIds: List<String>,
    val publicListError: String?,
    val unreadableIds: List<String>,
    val numericProbeAttempts: Int,
    val numericProbeFoundIds: List<String>,
    val numericProbeRange: IntRange,
    val concurrentCameraSets: List<Set<String>>
)

object CameraEnumerator {
    private val characteristicsCache = ConcurrentHashMap<String, CameraCharacteristics>()

    /** User-facing API matching CameraKit sample: public + physical + bounded numeric probing. */
    fun scan(ctx: Context, probeMax: Int = 127): List<CamInfo> =
        scanDetailed(ctx, 0..probeMax.coerceAtLeast(-1)).cameras

    /** Shared full result used by the camera pipeline and hardware diagnostics. Call from IO. */
    fun scanDetailed(
        ctx: Context,
        probeRange: IntRange = CameraIdDeepProbePolicy.DEFAULT_RANGE
    ): CameraScanResult {
        val appContext = ctx.applicationContext
        val manager = appContext.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
            ?: return CameraScanResult(emptyList(), emptyList(), "CameraManager unavailable",
                emptyList(), 0, emptyList(), IntRange.EMPTY, emptyList())

        if (ContextCompat.checkSelfPermission(appContext, Manifest.permission.CAMERA) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return CameraScanResult(emptyList(), emptyList(), "CAMERA permission not granted",
                emptyList(), 0, emptyList(), IntRange.EMPTY, emptyList())
        }

        val listedResult = runCatching { manager.cameraIdList.toList().distinct() }
        val listed = listedResult.getOrElse { emptyList() }
        val publicError = listedResult.exceptionOrNull()?.let {
            "${it.javaClass.simpleName}: ${it.message.orEmpty()}"
        }
        val unreadable = linkedSetOf<String>()
        val out = linkedMapOf<Pair<String, String?>, CamInfo>()
        val physicalIds = linkedSetOf<String>()
        val probed = linkedSetOf<String>()
        val attempts = linkedSetOf<String>()

        fun add(id: String, source: CameraKitSource, parent: String?) {
            val key = id to parent
            if (out.containsKey(key)) return
            val characteristics = runCatching {
                manager.getCameraCharacteristics(id)
            }.onFailure {
                unreadable += id
            }.getOrNull() ?: return
            characteristicsCache[id] = characteristics

            val capabilities = characteristics.get(
                CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES
            ) ?: intArrayOf()
            val physical = runCatching { characteristics.physicalCameraIds.toSet() }
                .getOrDefault(emptySet())
            val sensor = characteristics.get(CameraCharacteristics.SENSOR_INFO_PHYSICAL_SIZE)
            val jpeg = runCatching {
                characteristics.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP)
                    ?.getOutputSizes(ImageFormat.JPEG)
                    ?.filter { it.width > 0 && it.height > 0 }
                    ?.maxByOrNull { it.width.toLong() * it.height.toLong() }
            }.getOrNull()

            out[key] = CamInfo(
                id = id,
                source = source,
                facing = when (characteristics.get(CameraCharacteristics.LENS_FACING)) {
                    CameraCharacteristics.LENS_FACING_FRONT -> "FRONT"
                    CameraCharacteristics.LENS_FACING_BACK -> "BACK"
                    else -> "EXTERNAL"
                },
                isLogical = capabilities.contains(
                    CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_LOGICAL_MULTI_CAMERA
                ) || physical.isNotEmpty(),
                physicalIds = physical,
                parentLogicalId = parent,
                focalLengths = characteristics.get(
                    CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS
                )?.toList().orEmpty(),
                sensorMm = sensor?.let {
                    String.format(java.util.Locale.US, "%.2fx%.2f", it.width, it.height)
                } ?: "?",
                maxJpeg = jpeg,
                characteristics = characteristics
            )
        }

        // Pass 1: Android's authoritative public camera list.
        listed.forEach { add(it, CameraKitSource.LISTED, null) }

        // Pass 2: physical members published by logical cameras.
        out.values.filter { it.parentLogicalId == null }.toList().forEach { logical ->
            logical.physicalIds.forEach { id ->
                physicalIds += id
                add(id, CameraKitSource.PHYSICAL, logical.id)
            }
        }

        // Pass 3: bounded OEM numeric probe. A match is accepted only when the HAL returns
        // real CameraCharacteristics. IDs already public or known as physical are not retried.
        val safeRange = CameraIdDeepProbePolicy.sanitizeRange(probeRange)
        for (number in safeRange) {
            val candidate = number.toString()
            if (candidate in listed || candidate in physicalIds || candidate in attempts) continue
            attempts += candidate
            val before = out.size
            add(candidate, CameraKitSource.PROBED_HIDDEN, null)
            if (out.size > before) probed += candidate
        }

        // A newly found hidden logical ID may itself disclose physical children.
        out.values.filter {
            it.parentLogicalId == null && it.source == CameraKitSource.PROBED_HIDDEN
        }.toList().forEach { logical ->
            logical.physicalIds.forEach { id ->
                physicalIds += id
                add(id, CameraKitSource.PHYSICAL, logical.id)
            }
        }

        val concurrent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            runCatching { manager.concurrentCameraIds.map { it.toSet() } }.getOrDefault(emptyList())
        } else emptyList()

        return CameraScanResult(
            cameras = out.values.toList(),
            publicIds = listed,
            publicListError = publicError,
            unreadableIds = unreadable.toList(),
            numericProbeAttempts = attempts.size,
            numericProbeFoundIds = probed.toList(),
            numericProbeRange = safeRange,
            concurrentCameraSets = concurrent
        )
    }

    fun characteristics(context: Context, id: String?): CameraCharacteristics? {
        if (id.isNullOrBlank()) return null
        characteristicsCache[id]?.let { return it }
        val manager = context.applicationContext
            .getSystemService(Context.CAMERA_SERVICE) as? CameraManager ?: return null
        return runCatching { manager.getCameraCharacteristics(id) }
            .onFailure {
                android.util.Log.w("FUJI_CAMERA_KIT", "Cannot read characteristics for discovered ID", it)
            }
            .getOrNull()
            ?.also { characteristicsCache[id] = it }
    }

    fun requireCharacteristics(context: Context, id: String): CameraCharacteristics =
        characteristics(context, id)
            ?: throw IllegalStateException("Không đọc được CameraCharacteristics của ID $id")

    fun <T> characteristic(
        context: Context,
        id: String?,
        key: CameraCharacteristics.Key<T>
    ): T? = characteristics(context, id)?.get(key)
}

/** The only CameraX-to-Camera2 ID bridge used by the app. */
object CameraKit {
    fun cameraIdOf(info: CameraInfo): String? =
        runCatching { Camera2CameraInfo.from(info).cameraId }.getOrNull()

    fun cameraIdOf(camera: Camera): String? = cameraIdOf(camera.cameraInfo)
}

/**
 * Optional direct Camera2 JPEG capture helper from the supplied CameraKit design.
 * The app's normal shutter remains on its existing CameraX/post-processing path so filters,
 * licensed watermarking, and computational pipelines are not bypassed.
 */
class Cam2Capture(private val ctx: Context, private val info: CamInfo) {
    private val manager = ctx.applicationContext
        .getSystemService(Context.CAMERA_SERVICE) as CameraManager
    private val thread = HandlerThread("FujiCam2-${info.id}").apply { start() }
    private val handler = Handler(thread.looper)
    private val executor = Executor { command -> handler.post(command) }
    private val closed = AtomicBoolean(false)

    @Volatile private var device: CameraDevice? = null
    @Volatile private var session: CameraCaptureSession? = null
    @Volatile private var reader: ImageReader? = null
    @Volatile private var pending: ((ByteArray) -> Unit)? = null
    @Volatile private var pendingError: ((String) -> Unit)? = null

    private val openId: String get() = info.parentLogicalId ?: info.id
    private val physicalId: String? get() =
        info.id.takeIf { info.parentLogicalId != null }

    @SuppressLint("MissingPermission")
    fun open(
        previewSurface: Surface?,
        onReady: () -> Unit,
        fail: (String) -> Unit
    ) {
        if (closed.get()) return fail("Camera session đã đóng")
        if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.CAMERA) !=
            PackageManager.PERMISSION_GRANTED
        ) return fail("Thiếu quyền CAMERA")

        try {
            manager.openCamera(openId, object : CameraDevice.StateCallback() {
                override fun onOpened(camera: CameraDevice) {
                    if (closed.get()) {
                        camera.close()
                        return
                    }
                    device = camera
                    startSession(camera, previewSurface, onReady, fail)
                }

                override fun onDisconnected(camera: CameraDevice) {
                    camera.close()
                    if (device === camera) device = null
                    fail("Camera ${info.id} đã ngắt kết nối")
                }

                override fun onError(camera: CameraDevice, error: Int) {
                    camera.close()
                    if (device === camera) device = null
                    fail("Mở camera ${info.id} lỗi, mã $error")
                }
            }, handler)
        } catch (failure: Exception) {
            fail("Không mở được camera ${info.id}: ${failure.message ?: failure.javaClass.simpleName}")
        }
    }

    private fun startSession(
        camera: CameraDevice,
        previewSurface: Surface?,
        onReady: () -> Unit,
        fail: (String) -> Unit
    ) {
        val size = info.maxJpeg ?: run {
            fail("Camera ${info.id} không công bố kích thước JPEG")
            close()
            return
        }
        val imageReader = runCatching {
            ImageReader.newInstance(size.width, size.height, ImageFormat.JPEG, 2)
        }.getOrElse {
            fail("Không tạo được ImageReader cho camera ${info.id}: ${it.message}")
            close()
            return
        }
        imageReader.setOnImageAvailableListener({ source ->
            var readFailure: Throwable? = null
            val jpeg = runCatching {
                source.acquireNextImage()?.use { image ->
                    val buffer = image.planes.firstOrNull()?.buffer
                        ?: error("JPEG plane không hợp lệ")
                    ByteArray(buffer.remaining()).also { bytes -> buffer.get(bytes) }
                } ?: error("ImageReader không trả về JPEG")
            }.onFailure {
                readFailure = it
                android.util.Log.w("FUJI_CAMERA_KIT", "JPEG read failed for ${info.id}", it)
            }.getOrNull()
            val callback = pending
            val errorCallback = pendingError
            pending = null
            pendingError = null
            if (jpeg != null) {
                callback?.invoke(jpeg)
            } else {
                errorCallback?.invoke("Đọc JPEG thất bại: ${readFailure?.message ?: "không có dữ liệu"}")
            }
        }, handler)
        reader = imageReader

        val outputSurfaces = listOfNotNull(previewSurface, imageReader.surface)
        val outputConfigurations = outputSurfaces.map { surface ->
            OutputConfiguration(surface).also { config ->
                physicalId?.let { id -> config.setPhysicalCameraId(id) }
            }
        }
        val sessionConfig = SessionConfiguration(
            SessionConfiguration.SESSION_REGULAR,
            outputConfigurations,
            executor,
            object : CameraCaptureSession.StateCallback() {
                override fun onConfigured(configured: CameraCaptureSession) {
                    if (closed.get()) {
                        configured.close()
                        return
                    }
                    session = configured
                    runCatching {
                        if (previewSurface != null) {
                            val previewRequest = camera.createCaptureRequest(
                                CameraDevice.TEMPLATE_PREVIEW
                            ).apply {
                                addTarget(previewSurface)
                                set(
                                    CaptureRequest.CONTROL_AF_MODE,
                                    CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE
                                )
                                set(CaptureRequest.CONTROL_AE_MODE, CaptureRequest.CONTROL_AE_MODE_ON)
                            }.build()
                            configured.setRepeatingRequest(previewRequest, null, handler)
                        }
                        onReady()
                    }.onFailure {
                        fail("Không khởi động được camera ${info.id}: ${it.message}")
                        close()
                    }
                }

                override fun onConfigureFailed(configured: CameraCaptureSession) {
                    configured.close()
                    fail("Tạo capture session thất bại (camera ${info.id})")
                    close()
                }
            }
        )
        camera.createCaptureSession(sessionConfig)
    }

    /** displayRotation must be 0, 90, 180, or 270. JPEG quality is set to the HAL maximum. */
    fun capture(
        displayRotation: Int,
        onJpeg: (ByteArray) -> Unit,
        onError: (String) -> Unit = {}
    ) {
        handler.post {
            val camera = device
            val activeSession = session
            val imageReader = reader
            if (closed.get() || camera == null || activeSession == null || imageReader == null) {
                onError("Camera ${info.id} chưa sẵn sàng")
                return@post
            }
            if (pending != null) {
                onError("Camera ${info.id} đang có ảnh chờ xử lý")
                return@post
            }

            val characteristics = CameraEnumerator.characteristics(ctx, openId)
                ?: info.characteristics
            val sensorOrientation = characteristics.get(
                CameraCharacteristics.SENSOR_ORIENTATION
            ) ?: 0
            val front = characteristics.get(CameraCharacteristics.LENS_FACING) ==
                CameraCharacteristics.LENS_FACING_FRONT
            val rotation = ((displayRotation % 360) + 360) % 360
            val jpegOrientation = if (front) {
                (sensorOrientation + rotation + 360) % 360
            } else {
                (sensorOrientation - rotation + 360) % 360
            }

            pending = onJpeg
            pendingError = onError
            try {
                val request = camera.createCaptureRequest(
                    CameraDevice.TEMPLATE_STILL_CAPTURE
                ).apply {
                    addTarget(imageReader.surface)
                    set(CaptureRequest.CONTROL_MODE, CaptureRequest.CONTROL_MODE_AUTO)
                    set(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE)
                    set(CaptureRequest.CONTROL_AE_MODE, CaptureRequest.CONTROL_AE_MODE_ON)
                    set(CaptureRequest.JPEG_QUALITY, 100.toByte())
                    set(CaptureRequest.JPEG_THUMBNAIL_QUALITY, 100.toByte())
                    set(CaptureRequest.JPEG_ORIENTATION, jpegOrientation)

                    val noiseModes = characteristics.get(
                        CameraCharacteristics.NOISE_REDUCTION_AVAILABLE_NOISE_REDUCTION_MODES
                    )
                    if (noiseModes?.contains(CaptureRequest.NOISE_REDUCTION_MODE_HIGH_QUALITY) == true) {
                        set(CaptureRequest.NOISE_REDUCTION_MODE, CaptureRequest.NOISE_REDUCTION_MODE_HIGH_QUALITY)
                    }
                    val edgeModes = characteristics.get(
                        CameraCharacteristics.EDGE_AVAILABLE_EDGE_MODES
                    )
                    if (edgeModes?.contains(CaptureRequest.EDGE_MODE_HIGH_QUALITY) == true) {
                        set(CaptureRequest.EDGE_MODE, CaptureRequest.EDGE_MODE_HIGH_QUALITY)
                    }
                }.build()
                activeSession.capture(request, object : CameraCaptureSession.CaptureCallback() {
                    override fun onCaptureFailed(
                        session: CameraCaptureSession,
                        request: CaptureRequest,
                        failure: CaptureFailure
                    ) {
                        val error = pendingError
                        pending = null
                        pendingError = null
                        error?.invoke("Camera2 capture thất bại: ${failure.reason}")
                    }
                }, handler)
            } catch (failure: Exception) {
                pending = null
                pendingError = null
                onError("Không chụp được camera ${info.id}: ${failure.message}")
            }
        }
    }

    fun close() {
        if (!closed.compareAndSet(false, true)) return
        handler.post {
            pending = null
            pendingError = null
            runCatching { session?.stopRepeating() }
            runCatching { session?.abortCaptures() }
            runCatching { session?.close() }
            runCatching { device?.close() }
            runCatching { reader?.close() }
            session = null
            device = null
            reader = null
            thread.quitSafely()
        }
    }
}

object CameraSaver {
    /** Writes the HAL-produced JPEG bytes directly to MediaStore without Bitmap re-encoding. */
    fun saveJpeg(ctx: Context, jpeg: ByteArray, name: String): Uri? {
        if (jpeg.isEmpty()) return null
        val safeName = name.substringAfterLast('/').substringAfterLast('\\')
            .removeSuffix(".jpg").removeSuffix(".JPG").ifBlank { "FUJIFILM_${System.currentTimeMillis()}" }
        val resolver = ctx.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, "$safeName.jpg")
            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/FujifilmMode/XHalf")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
        }
        val uri = runCatching {
            resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
        }.getOrNull() ?: return null

        return runCatching {
            val output = resolver.openOutputStream(uri, "w")
                ?: error("Không mở được output stream")
            output.use { it.write(jpeg); it.flush() }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val published = ContentValues().apply {
                    put(MediaStore.Images.Media.IS_PENDING, 0)
                }
                check(resolver.update(uri, published, null, null) > 0) {
                    "Không thể publish JPEG vào MediaStore"
                }
            }
            uri
        }.getOrElse {
            runCatching { resolver.delete(uri, null, null) }
            android.util.Log.e("FUJI_CAMERA_KIT", "Cannot save JPEG", it)
            null
        }
    }
}
