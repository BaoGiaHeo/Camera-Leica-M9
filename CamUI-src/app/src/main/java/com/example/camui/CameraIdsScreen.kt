package com.example.camui

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CaptureRequest
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

/**
 * Read-only Camera2 inventory adapted from vibhorSrv/CameraIDs (MIT).
 * All discovery is delegated to CameraHardwareScanner: public IDs, logical-camera
 * physical IDs, and a bounded numeric OEM probe. The scanner never opens a camera,
 * issues capture requests, or uses root/hidden-API reflection.
 */
internal data class CameraIdRecord(
    val cameraId: String,
    val source: String = "Không công bố",
    val parentId: String? = null,
    val standaloneAccess: String = "Chưa xác minh",
    val facing: String = "Không công bố",
    val hardwareLevel: String = "Không công bố",
    val focalLengths: List<String> = emptyList(),
    val apertures: List<String> = emptyList(),
    val sensorSize: String = "Không công bố",
    val pixelArray: String = "Không công bố",
    val pixelSizeMicrometers: String = "Không công bố",
    val angleOfView: String = "Không công bố",
    val equivalent35mm: String = "Không công bố",
    val flash: String = "Không công bố",
    val aeModes: List<String> = emptyList(),
    val rawSizes: List<String> = emptyList(),
    val physicalCameraIds: List<String> = emptyList(),
    val capabilities: List<String> = emptyList(),
    val error: String? = null
) {
    fun toReportText(): String = buildString {
        appendLine("Camera ID: " + cameraId)
        appendLine("Source: " + source)
        parentId?.let { appendLine("Logical parent: " + it) }
        appendLine("Standalone access: " + standaloneAccess)
        appendLine("Facing: " + facing)
        appendLine("Hardware level: " + hardwareLevel)
        appendLine("Focal length: " + focalLengths.joinToString(", ").ifBlank { "Không công bố" })
        appendLine("Aperture: " + apertures.joinToString(", ").ifBlank { "Không công bố" })
        appendLine("Sensor size: " + sensorSize)
        appendLine("Pixel array: " + pixelArray)
        appendLine("Pixel size: " + pixelSizeMicrometers)
        appendLine("Diagonal angle of view: " + angleOfView)
        appendLine("35mm equivalent (horizontal estimate): " + equivalent35mm)
        appendLine("Flash: " + flash)
        appendLine("AE modes: " + aeModes.joinToString(", ").ifBlank { "Không công bố" })
        appendLine("RAW_SENSOR outputs: " + rawSizes.joinToString(", ").ifBlank { "Không công bố" })
        appendLine("Physical camera IDs: " + physicalCameraIds.joinToString(", ").ifBlank { "Không công bố" })
        appendLine("Capabilities: " + capabilities.joinToString(", ").ifBlank { "Không công bố" })
        error?.let { appendLine("Read error: " + it) }
    }.trimEnd()
}

internal data class CameraIdScanResult(
    val records: List<CameraIdRecord>,
    val error: String? = null,
    val publicIdCount: Int = records.size,
    val physicalIdCount: Int = 0,
    val numericProbeRange: String = "0..511",
    val numericProbeAttempts: Int = 0,
    val numericProbeFoundIds: List<String> = emptyList(),
    val unreadableIds: List<String> = emptyList(),
    val limitations: List<String> = emptyList(),
    val concurrentCameraSets: List<String> = emptyList()
) {
    val uniqueIdCount: Int get() = records.map { it.cameraId }.distinct().size
}

internal fun cameraIdScanReport(result: CameraIdScanResult): String = buildString {
    appendLine("FUJIFILM MODE — CAMERA ID REPORT")
    appendLine("Nguồn: Camera2 public + physical + bounded OEM numeric probe · read-only")
    appendLine("Camera ID công khai: ${result.publicIdCount}")
    appendLine("Physical ID phát hiện (unique): ${result.physicalIdCount}")
    appendLine("ID duy nhất: ${result.uniqueIdCount}")
    appendLine("Tổng entry/quan hệ cha-con: ${result.records.size}")
    appendLine("Quét số: ${result.numericProbeRange} · đã thử ${result.numericProbeAttempts} · tìm thấy ${result.numericProbeFoundIds.size}")
    if (result.numericProbeFoundIds.isNotEmpty()) {
        appendLine("ID dò sâu: ${result.numericProbeFoundIds.joinToString()}")
    }
    if (result.unreadableIds.isNotEmpty()) {
        appendLine("ID đã biết nhưng không đọc được: ${result.unreadableIds.joinToString()}")
    }
    result.error?.let { appendLine("Lỗi quét: " + it) }
    result.records.forEachIndexed { index, record ->
        appendLine()
        appendLine("[${index + 1}]")
        appendLine(record.toReportText())
    }
    result.limitations.forEach { appendLine("LIMIT: " + it) }
    if (result.concurrentCameraSets.isNotEmpty()) {
        appendLine("Concurrent camera ID sets:")
        result.concurrentCameraSets.forEach { appendLine("  " + it) }
    }
}.trimEnd()

internal object CameraIdScanner {
    fun scan(context: Context): CameraIdScanResult {
        return try {
            val hardware = CameraHardwareScanner.scan(
                context = context,
                numericProbeRange = CameraIdDeepProbePolicy.DEFAULT_RANGE
            )
            val records = hardware.entries.map { entry ->
                CameraIdRecord(
                    cameraId = entry.id,
                    source = entry.source,
                    parentId = entry.parentId,
                    standaloneAccess = entry.standaloneAccess,
                    facing = entry.facing,
                    hardwareLevel = entry.hardwareLevel,
                    focalLengths = entry.focalLengths
                        .takeIf { it.isNotBlank() && it != "Không công bố" }
                        ?.let(::listOf).orEmpty(),
                    apertures = entry.apertures
                        .takeIf { it.isNotBlank() && it != "Không công bố" }
                        ?.let(::listOf).orEmpty(),
                    sensorSize = entry.sensorSizeMm,
                    pixelArray = entry.sensorPixels,
                    pixelSizeMicrometers = entry.pixelSizeMicrometers?.let {
                        String.format(Locale.US, "%.2f µm", it)
                    } ?: "Không công bố",
                    angleOfView = entry.diagonalAngleOfViewDegrees?.let {
                        String.format(Locale.US, "%.1f°", it)
                    } ?: "Không công bố",
                    equivalent35mm = entry.equivalent35mm?.let {
                        String.format(Locale.US, "%.1f mm", it)
                    } ?: "Không công bố",
                    flash = if (entry.hasFlash) "Có" else "Không / không công bố",
                    aeModes = entry.autoExposureModes,
                    rawSizes = entry.rawSizes.ifEmpty { listOf(entry.rawMax) },
                    physicalCameraIds = entry.physicalIds,
                    capabilities = entry.capabilities,
                    error = null
                )
            }
            CameraIdScanResult(
                records = records,
                error = hardware.publicListError,
                publicIdCount = hardware.publicIdCount,
                physicalIdCount = hardware.physicalIdCount,
                numericProbeRange = hardware.numericProbeRange,
                numericProbeAttempts = hardware.numericProbeAttempts,
                numericProbeFoundIds = hardware.numericProbeFoundIds,
                unreadableIds = hardware.unreadableIds,
                limitations = hardware.limitations,
                concurrentCameraSets = hardware.concurrentCameraSets
            )
        } catch (failure: SecurityException) {
            CameraIdScanResult(emptyList(), "Không đủ quyền CAMERA: " + failure.message.orEmpty())
        } catch (failure: Exception) {
            CameraIdScanResult(
                emptyList(),
                failure.javaClass.simpleName + ": " + failure.message.orEmpty()
            )
        }
    }
}

private fun cameraFacingLabel(value: Int?): String = when (value) {
    CameraCharacteristics.LENS_FACING_BACK -> "BACK (sau)"
    CameraCharacteristics.LENS_FACING_FRONT -> "FRONT (trước)"
    CameraCharacteristics.LENS_FACING_EXTERNAL -> "EXTERNAL (ngoài)"
    else -> "UNKNOWN / không công bố"
}

private fun cameraHardwareLevelLabel(value: Int?): String = when (value) {
    CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL_LEGACY -> "LEGACY"
    CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL_LIMITED -> "LIMITED"
    CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL_FULL -> "FULL"
    CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL_3 -> "LEVEL_3"
    CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL_EXTERNAL -> "EXTERNAL"
    else -> "UNKNOWN / không công bố"
}

private fun cameraAeModeLabel(value: Int): String = when (value) {
    CaptureRequest.CONTROL_AE_MODE_OFF -> "OFF"
    CaptureRequest.CONTROL_AE_MODE_ON -> "ON"
    CaptureRequest.CONTROL_AE_MODE_ON_AUTO_FLASH -> "ON_AUTO_FLASH"
    CaptureRequest.CONTROL_AE_MODE_ON_ALWAYS_FLASH -> "ON_ALWAYS_FLASH"
    CaptureRequest.CONTROL_AE_MODE_ON_AUTO_FLASH_REDEYE -> "ON_AUTO_FLASH_REDEYE"
    else -> "AE_" + value
}

private fun cameraCapabilityLabel(value: Int): String = when (value) {
    CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_BACKWARD_COMPATIBLE -> "BACKWARD_COMPATIBLE"
    CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_MANUAL_SENSOR -> "MANUAL_SENSOR"
    CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_MANUAL_POST_PROCESSING -> "MANUAL_POST_PROCESSING"
    CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_RAW -> "RAW"
    CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_PRIVATE_REPROCESSING -> "PRIVATE_REPROCESSING"
    CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_READ_SENSOR_SETTINGS -> "READ_SENSOR_SETTINGS"
    CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_BURST_CAPTURE -> "BURST_CAPTURE"
    CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_YUV_REPROCESSING -> "YUV_REPROCESSING"
    CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_DEPTH_OUTPUT -> "DEPTH_OUTPUT"
    CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_LOGICAL_MULTI_CAMERA -> "LOGICAL_MULTI_CAMERA"
    else -> "CAPABILITY_" + value
}

@Composable
fun CameraIdsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var scanResult by remember { mutableStateOf<CameraIdScanResult?>(null) }
    var scanning by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
        if (!granted) {
            Toast.makeText(context, "Cần quyền Camera để đọc thông tin Camera2.", Toast.LENGTH_LONG).show()
        }
    }

    fun refresh() {
        if (!hasCameraPermission) return
        scope.launch {
            scanning = true
            scanResult = withContext(Dispatchers.IO) { CameraIdScanner.scan(context) }
            scanning = false
        }
    }

    LaunchedEffect(hasCameraPermission) {
        if (hasCameraPermission) refresh()
    }

    val report = scanResult?.let(::cameraIdScanReport).orEmpty()
    val records = scanResult?.records.orEmpty()

    Column(
        Modifier.fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF282D30), Color(0xFF111517))))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            Modifier.fillMaxWidth().height(52.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            CameraIdAction("QUAY LẠI", Modifier, onBack)
            Column(Modifier.weight(1f)) {
                Text("CAMERA ID SCANNER", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Black)
                Text(
                    "CAMERA2 + PHYSICAL + OEM DEEP PROBE · READ ONLY",
                    color = Color(0xFF83DCD7),
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.7.sp
                )
            }
            CameraIdAction("QUÉT LẠI", Modifier, ::refresh, enabled = hasCameraPermission && !scanning)
            CameraIdAction("SAO CHÉP", Modifier, {
                if (report.isNotBlank()) {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    clipboard?.setPrimaryClip(ClipData.newPlainText("Camera ID report", report))
                    Toast.makeText(context, "Đã sao chép báo cáo Camera ID.", Toast.LENGTH_SHORT).show()
                }
            }, enabled = report.isNotBlank() && !scanning)
            CameraIdAction("CHIA SẺ", Modifier, {
                if (report.isNotBlank()) {
                    val send = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_SUBJECT, "FujiFilm Mode — Camera ID report")
                        putExtra(Intent.EXTRA_TEXT, report)
                    }
                    context.startActivity(Intent.createChooser(send, "Chia sẻ Camera ID"))
                }
            }, enabled = report.isNotBlank() && !scanning)
        }

        if (!hasCameraPermission) {
            CameraIdInfoPanel {
                Text("Chưa có quyền CAMERA", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text(
                    "Android yêu cầu quyền CAMERA để đọc danh sách Camera2. Công cụ chỉ đọc thông số, không chụp ảnh hay đổi camera đang hoạt động.",
                    color = Color(0xFFB9C2C5),
                    fontSize = 10.sp
                )
                CameraIdAction("CẤP QUYỀN CAMERA", Modifier, {
                    permissionLauncher.launch(Manifest.permission.CAMERA)
                })
            }
        } else if (scanning) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    CircularProgressIndicator(color = Color(0xFF70DCD5), modifier = Modifier.size(34.dp), strokeWidth = 3.dp)
                    Text("ĐANG ĐỌC CAMERA2 + DÒ OEM 0–511...", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                }
            }
        } else {
            CameraIdInfoPanel {
                Text(
                    "ID DUY NHẤT ĐỌC ĐƯỢC: ${scanResult?.uniqueIdCount ?: 0}",
                    color = Color(0xFF83E4DD),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black
                )
                Text(
                    "Public: ${scanResult?.publicIdCount ?: 0} · Physical: ${scanResult?.physicalIdCount ?: 0} · Probe: ${scanResult?.numericProbeFoundIds?.size ?: 0} ID mới từ dải 0–511.",
                    color = Color(0xFFB8C2C4),
                    fontSize = 9.sp
                )
                scanResult?.error?.let {
                    Text(it, color = Color(0xFFFF8C82), fontSize = 10.sp)
                }
            }
            if (records.isEmpty()) {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text(
                        scanResult?.error ?: "Không đọc được Camera ID qua Camera2 và dải dò sâu OEM.",
                        color = Color(0xFFB8C2C4),
                        fontSize = 11.sp
                    )
                }
            } else {
                LazyColumn(
                    Modifier.weight(1f).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(records, key = { "${it.cameraId}:${it.parentId.orEmpty()}" }) { record ->
                        CameraIdRecordCard(record)
                    }
                }
            }
        }

        Text(
            "Camera2 HAL/Android + OEM deep probe · CameraIDs by Vibhor Srivastava · MIT License",
            color = Color(0xFF7F8B8F),
            fontSize = 8.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun CameraIdAction(
    label: String,
    modifier: Modifier,
    onClick: () -> Unit,
    enabled: Boolean = true
) {
    val shape = RoundedCornerShape(8.dp)
    Box(
        modifier.height(38.dp)
            .clip(shape)
            .background(
                if (enabled) Brush.verticalGradient(listOf(Color(0xFF3D4C4D), Color(0xFF1B282A)))
                else Brush.verticalGradient(listOf(Color(0xFF303638), Color(0xFF202527)))
            )
            .border(1.dp, if (enabled) Color(0xFF6D9998) else Color(0xFF485052), shape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            color = if (enabled) Color.White else Color(0xFF778184),
            fontSize = 8.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

@Composable
private fun CameraIdInfoPanel(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF202629))
            .border(1.dp, Color(0xFF4A6668), RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp),
        content = content
    )
}

@Composable
private fun CameraIdRecordCard(record: CameraIdRecord) {
    Column(
        Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFF30383A), Color(0xFF1A2022))))
            .border(1.dp, Color(0xFF58676A), RoundedCornerShape(12.dp))
            .padding(11.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text("CAMERA ID = ${record.cameraId}", color = Color.White, fontWeight = FontWeight.Black, fontSize = 12.sp)
        Text(record.source, color = Color(0xFF83E4DD), fontSize = 9.sp, fontWeight = FontWeight.Bold)
        record.parentId?.let { Text("Logical parent: " + it, color = Color(0xFFC4CDCF), fontSize = 9.sp) }
        Text("Mở độc lập: " + record.standaloneAccess, color = Color(0xFFFFD28B), fontSize = 9.sp)
        Text(
            "Facing: ${record.facing}    ·    Hardware: ${record.hardwareLevel}",
            color = Color(0xFF83E4DD),
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold
        )
        CameraIdDetail("Tiêu cự", record.focalLengths)
        CameraIdDetail("Khẩu độ", record.apertures)
        CameraIdDetail("Cảm biến", listOf(record.sensorSize, record.pixelArray, record.pixelSizeMicrometers))
        CameraIdDetail("35mm / góc nhìn", listOf(record.equivalent35mm, record.angleOfView))
        CameraIdDetail("Flash / AE", listOf(record.flash) + record.aeModes)
        CameraIdDetail("RAW_SENSOR", record.rawSizes)
        CameraIdDetail("Physical IDs", record.physicalCameraIds)
        CameraIdDetail("Capabilities", record.capabilities)
        record.error?.let { Text("Lỗi đọc ID này: " + it, color = Color(0xFFFF8D85), fontSize = 9.sp) }
    }
}

@Composable
private fun CameraIdDetail(label: String, values: List<String>) {
    Text(
        "$label: ${values.filter { it.isNotBlank() }.ifEmpty { listOf("—") }.joinToString(" · ")}",
        color = Color(0xFFC4CDCF),
        fontSize = 9.sp
    )
}
