package com.example.camui

import android.content.Context
import android.graphics.ImageFormat
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.hardware.camera2.CameraMetadata
import android.os.Build
import java.util.Locale
import kotlin.math.abs
import kotlin.math.atan
import kotlin.math.hypot

/**
 * Best-effort inventory of every camera ID that Android exposes to this application.
 *
 * This intentionally uses supported Camera2 APIs only. OEM-private IDs that the camera
 * service/firmware does not publish to third-party applications cannot be enumerated by
 * an ordinary app; those are reported as an access limitation, never fabricated.
 */
data class CameraHardwareEntry(
    val id: String,
    val source: String,
    val parentId: String?,
    /** Whether the ID is publicly listed, physical-only, or only found by numeric probing. */
    val standaloneAccess: String,
    val facing: String,
    val lensRole: String,
    val focalLengths: String,
    val equivalent35mm: Float?,
    val minimumFocusDistanceDiopter: Float?,
    val sensorPixels: String,
    val sensorSizeMm: String,
    val pixelSizeMicrometers: Float?,
    val diagonalAngleOfViewDegrees: Float?,
    val jpegSizes: List<String>,
    val rawSizes: List<String>,
    val activeArray: String,
    val apertures: String,
    val isoRange: String,
    val exposureRange: String,
    val evRange: String,
    val hasFlash: Boolean,
    val hasOis: Boolean,
    val capabilities: List<String>,
    val autofocusModes: List<String>,
    val autoExposureModes: List<String>,
    val whiteBalanceModes: List<String>,
    val jpegMax: String,
    val rawMax: String,
    val hardwareLevel: String,
    val maxDigitalZoom: Float?,
    val physicalIds: List<String>,
    val vendorMetadataKeys: List<String>
)

data class CameraHardwareReport(
    val manufacturer: String,
    val model: String,
    val androidSdk: Int,
    val logicalIds: List<String>,
    val physicalIdCount: Int,
    val entries: List<CameraHardwareEntry>,
    val publicListError: String?,
    val unreadableIds: List<String>,
    val concurrentCameraSetCount: Int,
    val vendorMetadataKeys: List<String>,
    val limitations: List<String>,
    val numericProbeRange: String,
    val numericProbeAttempts: Int,
    val numericProbeFoundIds: List<String>,
    val concurrentCameraSets: List<String>
) {
    val publicIdCount: Int get() = logicalIds.size
}

object CameraHardwareScanner {

    /**
     * Full read-only discovery:
     * 1) all public CameraManager IDs,
     * 2) all logical-camera physical IDs (including IDs hidden from cameraIdList),
     * 3) optional best-effort numeric OEM probe (0..511 by default).
     *
     * Numeric probing calls only getCameraCharacteristics(). It never opens a camera,
     * creates a capture session, or touches the active CameraX graph.
     */
    fun scan(
        context: Context,
        numericProbeRange: IntRange = CameraIdDeepProbePolicy.DEFAULT_RANGE
    ): CameraHardwareReport {
        val manager = context.applicationContext
            .getSystemService(Context.CAMERA_SERVICE) as CameraManager

        val publicListResult = runCatching { manager.cameraIdList.toList().distinct() }
        val publicIds = publicListResult.getOrElse { emptyList() }
        val publicListError = publicListResult.exceptionOrNull()?.let {
            it.javaClass.simpleName + ": " + it.message.orEmpty()
        }
        val publicIdSet = publicIds.toSet()
        val unreadableIds = linkedSetOf<String>()
        val rawEntries = mutableListOf<RawEntry>()
        val rawEntryKeys = linkedSetOf<Pair<String, String?>>()
        val allVendorKeys = linkedSetOf<String>()
        val discoveredPhysicalIds = linkedSetOf<String>()
        val numericProbeFoundIds = linkedSetOf<String>()
        val numericProbeAttempts = linkedSetOf<String>()

        fun addRawEntry(
            id: String,
            source: String,
            parentId: String?,
            characteristics: CameraCharacteristics,
            physicalIds: List<String>
        ) {
            if (rawEntryKeys.add(id to parentId)) {
                rawEntries += RawEntry(
                    id = id,
                    source = source,
                    parentId = parentId,
                    characteristics = characteristics,
                    physicalIds = physicalIds
                )
            }
        }

        fun readPhysicalChildren(parentId: String, characteristics: CameraCharacteristics) {
            val physicalIds = runCatching {
                characteristics.physicalCameraIds.toList().distinct().sorted()
            }.getOrDefault(emptyList())

            for (physicalId in physicalIds) {
                discoveredPhysicalIds += physicalId
                // If this physical camera is also a public ID, its standalone entry is already
                // scanned in pass 1. Keep the parent-to-child relationship without a duplicate card.
                if (physicalId in publicIdSet) continue
                if ((physicalId to parentId) in rawEntryKeys) continue

                val physicalCharacteristics = runCatching {
                    manager.getCameraCharacteristics(physicalId)
                }.getOrElse {
                    unreadableIds += physicalId
                    null
                } ?: continue

                val childPhysicalIds = runCatching {
                    physicalCharacteristics.physicalCameraIds.toList().distinct().sorted()
                }.getOrDefault(emptyList())

                addRawEntry(
                    id = physicalId,
                    source = if (physicalId in publicIdSet) {
                        "Physical ID đồng thời xuất hiện trong cameraIdList"
                    } else {
                        "Physical ID ẩn lấy từ Logical Camera"
                    },
                    parentId = parentId,
                    characteristics = physicalCharacteristics,
                    physicalIds = childPhysicalIds
                )
            }
        }

        // Pass 1: the authoritative public list returned by Android.
        for (cameraId in publicIds) {
            val characteristics = runCatching {
                manager.getCameraCharacteristics(cameraId)
            }.getOrElse {
                unreadableIds += cameraId
                null
            } ?: continue

            val physicalIds = runCatching {
                characteristics.physicalCameraIds.toList().distinct().sorted()
            }.getOrDefault(emptyList())

            addRawEntry(
                id = cameraId,
                source = "Camera ID công khai · CameraManager.cameraIdList",
                parentId = null,
                characteristics = characteristics,
                physicalIds = physicalIds
            )
            readPhysicalChildren(cameraId, characteristics)
        }

        // Pass 2: OEM numeric IDs not listed publicly and not already known as physical IDs.
        // This is deliberately a bounded heuristic, never a fabricated-ID fallback.
        val safeRange = CameraIdDeepProbePolicy.sanitizeRange(numericProbeRange)
        for (candidateNumber in safeRange) {
            val candidateId = candidateNumber.toString()
            if (!CameraIdDeepProbePolicy.shouldProbe(
                    candidateId = candidateId,
                    publicIds = publicIdSet,
                    discoveredPhysicalIds = discoveredPhysicalIds,
                    alreadyProbedIds = numericProbeAttempts
                )
            ) {
                continue
            }
            numericProbeAttempts += candidateId

            val characteristics = runCatching {
                manager.getCameraCharacteristics(candidateId)
            }.getOrNull() ?: continue

            numericProbeFoundIds += candidateId
            val physicalIds = runCatching {
                characteristics.physicalCameraIds.toList().distinct().sorted()
            }.getOrDefault(emptyList())

            addRawEntry(
                id = candidateId,
                source = "ID phát hiện bằng quét sâu OEM · không nằm trong cameraIdList",
                parentId = null,
                characteristics = characteristics,
                physicalIds = physicalIds
            )
            // A probed ID may itself be a logical camera on some vendor implementations.
            readPhysicalChildren(candidateId, characteristics)
        }

        val backCameraEquivalents = rawEntries
            .mapNotNull { raw ->
                val facing = runCatching {
                    raw.characteristics.get(CameraCharacteristics.LENS_FACING)
                }.getOrNull()
                if (facing == CameraCharacteristics.LENS_FACING_BACK) {
                    runCatching { equivalent35mm(raw.characteristics) }.getOrNull()
                } else {
                    null
                }
            }
            .filter { it.isFinite() && it > 0f }

        // A typical main-camera equivalent is near 24–28 mm. Pick the disclosed rear lens
        // closest to 26 mm as the reference; role labels remain heuristic, not OEM truth.
        val mainReference = backCameraEquivalents.minByOrNull { abs(it - 26f) }

        val entries = rawEntries
            .distinctBy { it.id to it.parentId }
            .mapNotNull { raw ->
                try {
                    val c = raw.characteristics
                val vendorKeys = runCatching { c.keys.map { it.name } }
                    .getOrDefault(emptyList())
                    .filter(::looksLikeVendorKey)
                    .distinct()
                    .sorted()
                allVendorKeys += vendorKeys

                val facingValue = c.get(CameraCharacteristics.LENS_FACING)
                val facing = when (facingValue) {
                    CameraCharacteristics.LENS_FACING_BACK -> "Sau"
                    CameraCharacteristics.LENS_FACING_FRONT -> "Trước"
                    CameraCharacteristics.LENS_FACING_EXTERNAL -> "Ngoài"
                    else -> "Không rõ"
                }
                val equivalent = equivalent35mm(c)
                val minimumFocusDistance = c.get(CameraCharacteristics.LENS_INFO_MINIMUM_FOCUS_DISTANCE)
                val role = classifyLensRole(facingValue, equivalent, mainReference, minimumFocusDistance)
                val focal = c.get(CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS)
                    ?.joinToString(" / ") { String.format(Locale.US, "%.1f mm", it) }
                    ?: "Không công bố"
                val sensor = c.get(CameraCharacteristics.SENSOR_INFO_PHYSICAL_SIZE)
                val pixels = c.get(CameraCharacteristics.SENSOR_INFO_PIXEL_ARRAY_SIZE)
                val firstFocalLength = c.get(CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS)
                    ?.firstOrNull()?.takeIf { it.isFinite() && it > 0f }
                val pixelSizeMicrometers = if (sensor != null && pixels != null && pixels.width > 0) {
                    sensor.width * 1000f / pixels.width
                } else null
                val diagonalAngleOfViewDegrees = if (sensor != null && firstFocalLength != null) {
                    Math.toDegrees(
                        2.0 * atan(hypot(sensor.width, sensor.height).toDouble() /
                            (2.0 * firstFocalLength.toDouble()))
                    ).toFloat()
                } else null
                val activeArray = c.get(CameraCharacteristics.SENSOR_INFO_ACTIVE_ARRAY_SIZE)
                val apertures = c.get(CameraCharacteristics.LENS_INFO_AVAILABLE_APERTURES)
                val isoRange = c.get(CameraCharacteristics.SENSOR_INFO_SENSITIVITY_RANGE)
                val exposureRange = c.get(CameraCharacteristics.SENSOR_INFO_EXPOSURE_TIME_RANGE)
                val evRange = c.get(CameraCharacteristics.CONTROL_AE_COMPENSATION_RANGE)
                val evStep = c.get(CameraCharacteristics.CONTROL_AE_COMPENSATION_STEP)
                val streamMap = c.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP)
                val capabilities = c.get(CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES)
                    ?.asSequence()
                    ?.mapNotNull(::cameraCapabilityLabel)
                    ?.toList()
                    .orEmpty()
                val autofocusModes = cameraModeLabels(
                    c.get(CameraCharacteristics.CONTROL_AF_AVAILABLE_MODES),
                    mapOf(
                        CameraMetadata.CONTROL_AF_MODE_OFF to "OFF",
                        CameraMetadata.CONTROL_AF_MODE_AUTO to "AUTO",
                        CameraMetadata.CONTROL_AF_MODE_MACRO to "MACRO",
                        CameraMetadata.CONTROL_AF_MODE_CONTINUOUS_VIDEO to "CONTINUOUS_VIDEO",
                        CameraMetadata.CONTROL_AF_MODE_CONTINUOUS_PICTURE to "CONTINUOUS_PICTURE",
                        CameraMetadata.CONTROL_AF_MODE_EDOF to "EDOF"
                    )
                )
                val autoExposureModes = cameraModeLabels(
                    c.get(CameraCharacteristics.CONTROL_AE_AVAILABLE_MODES),
                    mapOf(
                        CameraMetadata.CONTROL_AE_MODE_OFF to "OFF",
                        CameraMetadata.CONTROL_AE_MODE_ON to "ON",
                        CameraMetadata.CONTROL_AE_MODE_ON_AUTO_FLASH to "AUTO_FLASH",
                        CameraMetadata.CONTROL_AE_MODE_ON_ALWAYS_FLASH to "ALWAYS_FLASH",
                        CameraMetadata.CONTROL_AE_MODE_ON_AUTO_FLASH_REDEYE to "AUTO_FLASH_REDEYE",
                        CameraMetadata.CONTROL_AE_MODE_ON_EXTERNAL_FLASH to "EXTERNAL_FLASH"
                    )
                )
                val whiteBalanceModes = cameraModeLabels(
                    c.get(CameraCharacteristics.CONTROL_AWB_AVAILABLE_MODES),
                    mapOf(
                        CameraMetadata.CONTROL_AWB_MODE_OFF to "OFF",
                        CameraMetadata.CONTROL_AWB_MODE_AUTO to "AUTO",
                        CameraMetadata.CONTROL_AWB_MODE_INCANDESCENT to "INCANDESCENT",
                        CameraMetadata.CONTROL_AWB_MODE_FLUORESCENT to "FLUORESCENT",
                        CameraMetadata.CONTROL_AWB_MODE_WARM_FLUORESCENT to "WARM_FLUORESCENT",
                        CameraMetadata.CONTROL_AWB_MODE_DAYLIGHT to "DAYLIGHT",
                        CameraMetadata.CONTROL_AWB_MODE_CLOUDY_DAYLIGHT to "CLOUDY_DAYLIGHT",
                        CameraMetadata.CONTROL_AWB_MODE_TWILIGHT to "TWILIGHT",
                        CameraMetadata.CONTROL_AWB_MODE_SHADE to "SHADE"
                    )
                )
                val oisModes = c.get(CameraCharacteristics.LENS_INFO_AVAILABLE_OPTICAL_STABILIZATION)
                val hasOis = oisModes?.contains(
                    CameraMetadata.LENS_OPTICAL_STABILIZATION_MODE_ON
                ) == true
                val jpegSizes = runCatching {
                    streamMap?.getOutputSizes(ImageFormat.JPEG)
                        ?.sortedByDescending { it.width.toLong() * it.height.toLong() }
                        ?.take(12)
                        ?.map { "${it.width} × ${it.height}" }
                }.getOrNull().orEmpty()
                val rawSizes = runCatching {
                    streamMap?.getOutputSizes(ImageFormat.RAW_SENSOR)
                        ?.sortedByDescending { it.width.toLong() * it.height.toLong() }
                        ?.take(12)
                        ?.map { "${it.width} × ${it.height}" }
                }.getOrNull().orEmpty()
                val jpeg = jpegSizes.firstOrNull() ?: "Không công bố"
                val rawMaxSize = rawSizes.firstOrNull() ?: "Không công bố"
                val hardware = when (
                    c.get(CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL)
                ) {
                    CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL_LEGACY -> "LEGACY"
                    CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL_LIMITED -> "LIMITED"
                    CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL_FULL -> "FULL"
                    CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL_3 -> "LEVEL_3"
                    CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL_EXTERNAL -> "EXTERNAL"
                    else -> "UNKNOWN"
                }
                val standaloneAccess = CameraIdDeepProbePolicy.accessDescription(
                    id = raw.id,
                    source = raw.source,
                    parentId = raw.parentId,
                    publicIds = publicIdSet
                )

                CameraHardwareEntry(
                    id = raw.id,
                    source = raw.source,
                    parentId = raw.parentId,
                    standaloneAccess = standaloneAccess,
                    facing = facing,
                    lensRole = role,
                    focalLengths = focal,
                    equivalent35mm = equivalent,
                    minimumFocusDistanceDiopter = minimumFocusDistance,
                    sensorPixels = pixels?.let { "${it.width} × ${it.height}" } ?: "Không công bố",
                    sensorSizeMm = sensor?.let {
                        String.format(Locale.US, "%.2f × %.2f mm", it.width, it.height)
                    } ?: "Không công bố",
                    pixelSizeMicrometers = pixelSizeMicrometers,
                    diagonalAngleOfViewDegrees = diagonalAngleOfViewDegrees,
                    jpegSizes = jpegSizes,
                    rawSizes = rawSizes,
                    activeArray = activeArray?.let {
                        "${it.left},${it.top}–${it.right},${it.bottom} · ${it.width()} × ${it.height()}"
                    } ?: "Không công bố",
                    apertures = apertures?.takeIf { it.isNotEmpty() }?.joinToString(" / ") {
                        String.format(Locale.US, "f/%.1f", it)
                    } ?: "Không công bố",
                    isoRange = isoRange?.let { "${it.lower}–${it.upper}" } ?: "Không công bố",
                    exposureRange = exposureRange?.let {
                        String.format(Locale.US, "%.6fs–%.3fs", it.lower / 1e9, it.upper / 1e9)
                    } ?: "Không công bố",
                    evRange = evRange?.let {
                        val step = evStep?.toFloat()
                        if (step != null) "${it.lower}–${it.upper} · bước ${String.format(Locale.US, "%.2f", step)} EV"
                        else "${it.lower}–${it.upper}"
                    } ?: "Không công bố",
                    hasFlash = c.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true,
                    hasOis = hasOis,
                    capabilities = capabilities,
                    autofocusModes = autofocusModes,
                    autoExposureModes = autoExposureModes,
                    whiteBalanceModes = whiteBalanceModes,
                    jpegMax = jpeg,
                    rawMax = rawMaxSize,
                    hardwareLevel = hardware,
                    maxDigitalZoom = c.get(CameraCharacteristics.SCALER_AVAILABLE_MAX_DIGITAL_ZOOM),
                    physicalIds = raw.physicalIds,
                    vendorMetadataKeys = vendorKeys
                    )
                } catch (failure: Exception) {
                    unreadableIds += raw.id
                    null
                }
            }

        val concurrentSets = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            runCatching {
                manager.concurrentCameraIds.map { ids -> ids.sorted().joinToString(" + ") }.sorted()
            }.getOrDefault(emptyList())
        } else {
            emptyList()
        }

        val limitations = buildList {
            add(
                "CameraManager.cameraIdList là nguồn ID độc lập chính thức. Logical Camera được mở rộng bằng " +
                    "CameraCharacteristics.physicalCameraIds; trên Android 10/API 29+, physical ID ẩn vẫn có thể " +
                    "đọc characteristics nhưng không được mở độc lập nếu không nằm trong cameraIdList."
            )
            add(
                "Quét sâu số 0..511 là dò thử OEM không được Android bảo đảm. ID chỉ được nhận khi " +
                    "getCameraCharacteristics() thực sự trả metadata; không tự tạo ID từ số đoán."
            )
            add(
                "ID OEM ẩn dạng chuỗi không số và không được liên kết trong physicalCameraIds không thể " +
                    "tự liệt kê bằng Camera2 SDK công khai. Vendor metadata keys không phải danh sách Camera ID."
            )
            add(
                "Không mở camera trong quá trình quét. Khả năng mở độc lập của ID không công khai chưa được thử."
            )
            publicListError?.let { add("Không đọc được CameraManager.cameraIdList: $it") }
            if (unreadableIds.isNotEmpty()) {
                add("Không đọc được characteristics của: ${unreadableIds.joinToString()}.")
            }
        }

        return CameraHardwareReport(
            manufacturer = Build.MANUFACTURER.orEmpty(),
            model = Build.MODEL.orEmpty(),
            androidSdk = Build.VERSION.SDK_INT,
            logicalIds = publicIds,
            physicalIdCount = discoveredPhysicalIds.size,
            entries = entries,
            publicListError = publicListError,
            unreadableIds = unreadableIds.toList(),
            concurrentCameraSetCount = concurrentSets.size,
            vendorMetadataKeys = allVendorKeys.toList().sorted(),
            limitations = limitations,
            numericProbeRange = if (safeRange.isEmpty()) "Tắt" else "${safeRange.first}..${safeRange.last}",
            numericProbeAttempts = numericProbeAttempts.size,
            numericProbeFoundIds = numericProbeFoundIds.toList().sortedBy { it.toIntOrNull() },
            concurrentCameraSets = concurrentSets
        )
    }

    private data class RawEntry(
        val id: String,
        val source: String,
        val parentId: String?,
        val characteristics: CameraCharacteristics,
        val physicalIds: List<String>
    )

    private fun equivalent35mm(characteristics: CameraCharacteristics): Float? {
        val focal = characteristics
            .get(CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS)
            ?.firstOrNull()
            ?: return null
        val sensor = characteristics.get(CameraCharacteristics.SENSOR_INFO_PHYSICAL_SIZE)
            ?: return null
        val diagonal = hypot(sensor.width, sensor.height)
        if (focal <= 0f || diagonal <= 0f) return null
        return focal * 43.27f / diagonal
    }

    private fun classifyLensRole(
        facing: Int?,
        equivalent35: Float?,
        mainReference: Float?,
        minimumFocusDistanceDiopter: Float?
    ): String {
        if (facing == CameraCharacteristics.LENS_FACING_FRONT) return "Camera trước"
        if (facing == CameraCharacteristics.LENS_FACING_EXTERNAL) return "Camera ngoài"
        if (facing != CameraCharacteristics.LENS_FACING_BACK) return "Chưa xác định"
        if (equivalent35 == null || mainReference == null || mainReference <= 0f) {
            return "Camera sau · chưa đủ dữ liệu tiêu cự"
        }
        val ratio = equivalent35 / mainReference
        // Camera2 provides optical metadata but no reliable OEM-independent role label.
        return when {
            ratio < 0.78f -> "Ultra-wide"
            ratio > 1.25f -> "Telephoto"
            ratio in 0.88f..1.12f -> "Main / Wide"
            ratio < 1f -> "Góc rộng phụ"
            else -> "Tele / tiêu cự dài"
        }
    }

    private fun cameraModeLabels(values: IntArray?, labels: Map<Int, String>): List<String> =
        values?.asSequence()
            ?.mapNotNull { labels[it] }
            ?.distinct()
            ?.toList()
            .orEmpty()

    private fun cameraCapabilityLabel(value: Int): String? = when (value) {
        CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_BACKWARD_COMPATIBLE -> "BACKWARD_COMPATIBLE"
        CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_MANUAL_SENSOR -> "MANUAL_SENSOR"
        CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_MANUAL_POST_PROCESSING -> "MANUAL_POST_PROCESSING"
        CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_RAW -> "RAW"
        CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_BURST_CAPTURE -> "BURST_CAPTURE"
        CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_LOGICAL_MULTI_CAMERA -> "LOGICAL_MULTI_CAMERA"
        CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_DEPTH_OUTPUT -> "DEPTH_OUTPUT"
        CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_CONSTRAINED_HIGH_SPEED_VIDEO -> "HIGH_SPEED_VIDEO"
        else -> null
    }

    private fun looksLikeVendorKey(name: String): Boolean {
        val normalized = name.lowercase(Locale.US)
        return !normalized.startsWith("android.") &&
            (normalized.contains('.') || normalized.contains("vendor") ||
                normalized.contains("xiaomi") || normalized.contains("qti") ||
                normalized.contains("samsung") || normalized.contains("oplus"))
    }
}
