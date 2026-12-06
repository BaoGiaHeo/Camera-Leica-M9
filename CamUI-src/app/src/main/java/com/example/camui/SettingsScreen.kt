package com.example.camui

import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.Canvas
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.content.res.Configuration
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.ImageCapture
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text as MaterialText
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Slider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

private data class SettingItem(
    val icon: String,
    val title: String,
    val subtitle: String,
    val titleResource: Int
)
private val settingItems = listOf(
    SettingItem("tab_01", "Công cụ hỗ trợ", "Cân bằng · Nét đỉnh · Biểu đồ", R.string.settings_tab_assistive_tools),
    SettingItem("tab_02", "Lấy nét & Ống kính", "Camera · Ống kính · Cảm biến", R.string.settings_tab_focus_lens),
    SettingItem("tab_03", "Chụp & Chất lượng", "Tỉ lệ · Chất lượng ảnh · Watermark", R.string.settings_tab_capture_quality),
    SettingItem("tab_04", "Setup", "Flash · Hẹn giờ · HDR · RAW · Preview FPS", R.string.settings_tab_photo_mode),
    SettingItem("tab_05", "Chụp đêm", "Night Shot · Phơi sáng dài · Star Trails", R.string.settings_tab_nightshot),
    SettingItem("tab_06", "Hiển thị / Giao diện", "Zoom · LCD · Nút chụp · Bố cục", R.string.settings_tab_display),
    SettingItem("tab_09", "Giới thiệu", "FujiFilm Mode · thông tin phiên bản", R.string.settings_tab_about),
)

@Composable
fun SettingsScreen(
    onBack: () -> Unit, ratioIdx: Int, onRatio: (Int) -> Unit,
    showGrid: Boolean, onShowGrid: (Boolean) -> Unit,
    showHist: Boolean, onShowHist: (Boolean) -> Unit,
    focusPeaking: Boolean, onFocusPeaking: (Boolean) -> Unit,
    onOpenToolbox: () -> Unit = {},
    onOpenContentsManagement: () -> Unit = {},
    onReplayActivation: () -> Unit = {},
    onOpenWatermarkPanel: () -> Unit = {},
    onOpenCameraIds: () -> Unit = {},
    performanceMode: Boolean = false,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showCaptureDiagnostics by remember { mutableStateOf(false) }
    var selectedCategory by remember { mutableStateOf("Chụp & Chất lượng") }
    var previousCategory by remember { mutableStateOf("Chụp & Chất lượng") }
    var categoryBeforeBackup by remember { mutableStateOf("Chụp & Chất lượng") }
    val displayVersionName = BuildConfig.VERSION_NAME
        .replace(Regex("(?i)dream.*$"), "")
        .trim()
    val localizedSettingItems = settingItems.map { item ->
        if (item.icon == "tab_09") {
            item.copy(
                subtitle = stringResource(
                    R.string.fujifilm_mode_version,
                    displayVersionName
                )
            )
        } else {
            item
        }
    }
    val visibleSettingItems = localizedSettingItems
    val activeIndex = visibleSettingItems.indexOfFirst { it.title == selectedCategory }.coerceAtLeast(0) + 1
    fun displayTabLabel(item: SettingItem): String = item.title
    val screenConfig = LocalConfiguration.current
    val sx = screenConfig.screenWidthDp.toFloat() / 1846f
    val sy = screenConfig.screenHeightDp.toFloat() / 852f
    val tabLabelColor = Color(0xFFEAF2F1)
    val outerSurface = FujiDepthTokens.bodyTop
    val innerSurface = FujiDepthTokens.inset
    val tabIcon: (SettingItem) -> String = { item ->
        when (item.icon) {
            "tab_01" -> "wrench"
            "tab_02" -> "af"
            "tab_03" -> "camera"
            "tab_04" -> "flash"
            "tab_05" -> "moon"
            "tab_06" -> "display"
            else -> "settings"
        }
    }
    val tabWidth: (SettingItem) -> androidx.compose.ui.unit.Dp = { item ->
        when (item.icon) {
            "tab_01" -> 188.dp
            "tab_02" -> 214.dp
            "tab_03" -> 198.dp
            "tab_04" -> 150.dp
            "tab_05" -> 168.dp
            "tab_06" -> 210.dp
            else -> 156.dp
        }
    }
    CompositionLocalProvider(
        LocalTextStyle provides LocalTextStyle.current.copy(fontFamily = FujiHtmlTypography.condensed)
    ) {
        Box(
        Modifier.fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xFF16201F), Color(0xFF0A0D0F), Color(0xFF07080A))
                )
            )
            .padding(16.dp)
    ) {
        Column(
            Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                Modifier.fillMaxWidth().height(85.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FujiCameraKey(
                    "Quay Lại",
                    modifier = Modifier.width(225.dp).height(85.dp),
                    icon = "back",
                    horizontalContent = true,
                    scale = 1.0f
                ) { onBack() }
                Row(
                    Modifier.weight(1f).fillMaxHeight().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    visibleSettingItems.forEach { item ->
                        val selected = selectedCategory == item.title
                        val label = displayTabLabel(item)
                        val tabShape = RoundedCornerShape(9.dp)
                        Column(
                            Modifier.width(tabWidth(item)).height(85.dp)
                                .shadow(if (selected) 9.dp else 1.dp, tabShape)
                                .clip(tabShape)
                                .background(
                                    if (selected) Brush.verticalGradient(listOf(Color(0xFF69431F), Color(0xFF241A10)))
                                    else Brush.verticalGradient(listOf(FujiDepthTokens.keyTop, FujiDepthTokens.keyBottom))
                                )
                                .border(
                                    if (selected) 1.7.dp else 1.dp,
                                    if (selected) FujiSkin.orange else Color(0xFF596367),
                                    tabShape
                                )
                                .animaTClickable {
                                    if (selectedCategory != item.title) {
                                        previousCategory = selectedCategory
                                        selectedCategory = item.title
                                    }
                                },
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                Modifier.fillMaxWidth().weight(1f).padding(horizontal = 18.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                FujiIconGlyph(
                                    tabIcon(item),
                                    Modifier.size(24.dp),
                                    if (selected) Color(0xFF7FF0C8) else Color(0xFFD0D6D8)
                                )
                                Text(
                                    label,
                                    color = if (selected) Color(0xFF9CF4F1) else Color(0xFFE4E7E8),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                )
                            }
                            Box(
                                Modifier.fillMaxWidth().height(4.dp)
                                    .background(
                                        if (selected) Brush.horizontalGradient(
                                            listOf(Color(0xFFF0A030), Color(0xFF4FD8E0), Color(0xFF4ED9A0))
                                        ) else Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
                                    )
                            )
                        }
                    }
                }
            }

            Box(
                Modifier.weight(1f).fillMaxWidth()
                    .shadow(22.dp, RoundedCornerShape(38.dp), clip = false)
                    .clip(RoundedCornerShape(38.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFF303438), Color(0xFF202427), Color(0xFF111619))
                        )
                    )
                    .border(2.dp, Color(0xFF858D92), RoundedCornerShape(38.dp))
                    .padding(18.dp)
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    val gap = 19.dp.toPx()
                    var y = 0f
                    while (y < size.height) {
                        drawLine(
                            Color.White.copy(alpha = 0.018f),
                            Offset(size.width * 0.03f, y),
                            Offset(size.width * 0.97f, y),
                            0.4.dp.toPx()
                        )
                        y += gap
                    }
                    drawCircle(
                        Color(0xFF54DCE4).copy(alpha = 0.035f),
                        size.minDimension * 0.22f,
                        Offset(size.width * 0.80f, size.height * 0.22f)
                    )
                }
                key(selectedCategory) {
                    val detailAlpha = remember { Animatable(0f) }
                    LaunchedEffect(performanceMode) {
                        if (AnimaT.isSystemReducedMotion(context)) {
                            detailAlpha.snapTo(1f)
                        } else {
                            detailAlpha.animateTo(
                                1f,
                                tween(if (performanceMode) 110 else 260)
                            )
                        }
                    }
                    SettingsDetailPage(
                        title = selectedCategory,
                        onBack = {},
                        ratioIdx = ratioIdx,
                        onRatio = onRatio,
                        showGrid = showGrid,
                        onShowGrid = onShowGrid,
                        showHist = showHist,
                        onShowHist = onShowHist,
                        focusPeaking = focusPeaking,
                        onFocusPeaking = onFocusPeaking,
                        embedded = true,
                        modifier = Modifier.fillMaxSize()
                            .clip(RoundedCornerShape(24.dp))
                            .background(Color(0xFF0B0C0E))
                            .border(2.dp, Color(0xFFD3D7DC), RoundedCornerShape(24.dp))
                            .padding(12.dp)
                            .graphicsLayer {
                            // A short layer-only rise/fade keeps tab changes polished without
                            // relaying out the detailed settings tree on every animation frame.
                            alpha = detailAlpha.value
                            translationY = (1f - detailAlpha.value) * 5.dp.toPx()
                        },
                        onOpenBackup = {
                            categoryBeforeBackup = selectedCategory
                            selectedCategory = "Sao lưu & Khôi phục"
                        },
                        onOpenToolbox = onOpenToolbox,
                        onOpenContentsManagement = onOpenContentsManagement,
                        onReplayActivation = onReplayActivation,
                        onOpenWatermarkPanel = onOpenWatermarkPanel,
                        onOpenCameraIds = onOpenCameraIds,
                        onOpenDiagnostics = { showCaptureDiagnostics = true }
                    )
                }
            }
                    }
                }
    }
    if (showCaptureDiagnostics) {
        CaptureDiagnosticsDialog(onDismiss = { showCaptureDiagnostics = false })
    }
}

@Composable
private fun SettingsGroupRow(
    title: String,
    value: String,
    icon: String,
    onClick: () -> Unit,
    description: String? = null
) {
    Column(
        Modifier.fillMaxWidth().padding(vertical = 6.dp)
            .shadow(9.dp, RoundedCornerShape(22.dp))
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.verticalGradient(listOf(Color(0xFF34373B), Color(0xFF222428)))
            )
            .border(1.5.dp, Color(0xFFCFD3D8), RoundedCornerShape(22.dp))
            .animaTClickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                Modifier.size(36.dp).clip(RoundedCornerShape(9.dp))
                    .background(Color(0xFF1B3036))
                    .border(1.dp, Color(0xFF66868A), RoundedCornerShape(9.dp)),
                contentAlignment = Alignment.Center
            ) { FujiIconGlyph(icon, Modifier.size(20.dp), FujiSkin.lcdGreen) }
            Column(Modifier.weight(1f)) {
                Text(title, color = Color(0xFFE8F0EF), fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                if (description != null) {
                    Text(description, color = CamColors.Sub, fontSize = 11.sp, lineHeight = 15.sp)
                }
            }
            Text(value, color = FujiSkin.lcdGreen, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Text("›", color = FujiSkin.lcdGreen, fontSize = 21.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun SettingsDetailPage(
    title: String,
    onBack: () -> Unit,
    ratioIdx: Int,
    onRatio: (Int) -> Unit,
    showGrid: Boolean,
    onShowGrid: (Boolean) -> Unit,
    showHist: Boolean,
    onShowHist: (Boolean) -> Unit,
    focusPeaking: Boolean,
    onFocusPeaking: (Boolean) -> Unit,
    embedded: Boolean = false,
    modifier: Modifier = Modifier,
    onOpenBackup: () -> Unit = {},
    onOpenToolbox: () -> Unit = {},
    onOpenContentsManagement: () -> Unit = {},
    onReplayActivation: () -> Unit = {},
    onOpenWatermarkPanel: () -> Unit = {},
    onOpenCameraIds: () -> Unit = {},
    onOpenDiagnostics: () -> Unit = {}
) {
    val context = LocalContext.current
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val prefs = remember { context.getSharedPreferences("fujifilm_settings", Context.MODE_PRIVATE) }
    val xHalfModeEnabled = remember {
        prefs.getBoolean("xhalf_mode_enabled", false) || prefs.getBoolean("half_mode_enabled", false)
    }
    var afAreaSize by remember {
        mutableStateOf(CameraAfAreaSize.fromPreference(prefs.getString("af_area_size", "l")).preferenceValue)
    }
    var faceTrackingMode by remember {
        mutableStateOf(
            prefs.getString(
                "face_tracking_mode",
                if (prefs.contains("face_tracking_enabled") && !prefs.getBoolean("face_tracking_enabled", true)) "off" else "face_eye"
            )?.takeIf { it in setOf("off", "face", "face_eye") } ?: "face_eye"
        )
    }
    var imageQuality by remember { mutableStateOf(prefs.getString("image_quality", "Best") ?: "Best") }
    var rawCaptureMode by remember {
        mutableStateOf(
            when (prefs.getString("raw_capture_mode", "jpeg") ?: "jpeg") {
                "raw_plus", "raw_dream", "raw" -> "raw"
                else -> "jpeg"
            }
        )
    }
    var hdr by remember { mutableStateOf(prefs.getBoolean("hdr_enabled", prefs.getBoolean("hdr_coming_soon", false))) }
    var torchEnabled by remember {
        mutableStateOf(prefs.getInt("camera_flash_mode", ImageCapture.FLASH_MODE_OFF) == ImageCapture.FLASH_MODE_ON)
    }
    var captureTimerSeconds by remember {
        mutableIntStateOf(prefs.getInt("camera_timer_seconds", 0).coerceIn(0, 10))
    }
var nightShotMode by remember {
        mutableStateOf(if (xHalfModeEnabled) "off" else prefs.getString("nightshot_mode", "off") ?: "off")
    }
    var nightShotDurationSeconds by remember {
        mutableIntStateOf(prefs.getInt("nightshot_duration_seconds", 5).let { if (it in listOf(3, 5, 10)) it else 5 })
    }
    var starTrailExposureSeconds by remember {
        mutableStateOf(prefs.getInt("star_trails_exposure_seconds", 4).coerceIn(1, 8))
    }
    var milkyWayNightShotEnabled by remember {
        mutableStateOf(!xHalfModeEnabled && prefs.getBoolean("milky_way_stack_enabled", false))
    }
    LaunchedEffect(xHalfModeEnabled) {
        if (xHalfModeEnabled) {
            nightShotMode = "off"
            milkyWayNightShotEnabled = false
            prefs.edit()
                .putString("nightshot_mode", "off")
                .putString("lunanova_mode", LunaNovaCapturePolicy.MODE_OFF)
                .putBoolean("milky_way_stack_enabled", false)
                .apply()
        }
    }
    var lcdTextureEnabled by remember { mutableStateOf(prefs.getBoolean("lcd_texture_overlay_enabled", false)) }
    var simpleUiMode by remember { mutableStateOf(prefs.getBoolean("simple_ui_mode_enabled", false)) }
    var leftHandedLayout by remember { mutableStateOf(prefs.getBoolean("left_handed_layout_enabled", false)) }
    var zoomButtonsMode by remember {
        mutableStateOf(prefs.getString("zoom_buttons_mode", "standard")?.takeIf { it == "standard" || it == "swapped" } ?: "standard")
    }
    var pixelScaleMode by remember {
        mutableStateOf(prefs.getString("osd_pixel_mode", "fine")?.takeIf { it in setOf("fine", "medium", "chunky") } ?: "fine")
    }
    var shutterButtonColor by remember { mutableStateOf(prefs.getString("shutter_button_color", "#FFD9DBDD") ?: "#FFD9DBDD") }
    var shutterButtonImageUri by remember { mutableStateOf(prefs.getString("shutter_button_image_uri", null)) }
    var shutterSoundEnabled by remember { mutableStateOf(prefs.getBoolean("shutter_sound_enabled", true)) }
    var hapticFeedbackEnabled by remember { mutableStateOf(prefs.getBoolean("haptic_feedback_enabled", true)) }
    var interfaceSoundEnabled by remember { mutableStateOf(prefs.getBoolean("ui_sound_enabled", true)) }
    var soundMasterVolume by remember { mutableIntStateOf(prefs.getInt("sound_master_volume", 85).coerceIn(0, 100)) }
    val shutterImagePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            shutterButtonImageUri = uri.toString()
            prefs.edit().putString("shutter_button_image_uri", uri.toString()).apply()
        }
    }
    var bootSoundUri by remember { mutableStateOf(prefs.getString("boot_sound_uri", null)) }
    var bootSoundName by remember { mutableStateOf(prefs.getString("boot_sound_name", null) ?: "Chưa chọn âm thanh") }
    var bootSoundDurationMs by remember { mutableIntStateOf(prefs.getInt("boot_sound_duration_ms", 0).coerceIn(0, 5_000)) }
    val bootSoundPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val durationMs = runCatching {
                android.media.MediaMetadataRetriever().let { retriever ->
                    try {
                        retriever.setDataSource(context, uri)
                        retriever.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_DURATION)
                            ?.toLongOrNull() ?: 0L
                    } finally {
                        retriever.release()
                    }
                }
            }.getOrDefault(0L)
            if (durationMs <= 0L) {
                android.widget.Toast.makeText(context, "Không đọc được thời lượng âm thanh này.", android.widget.Toast.LENGTH_LONG).show()
            } else {
                runCatching {
                    context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                val displayName = runCatching {
                    context.contentResolver.query(
                        uri,
                        arrayOf(android.provider.OpenableColumns.DISPLAY_NAME),
                        null,
                        null,
                        null
                    )?.use { cursor ->
                        if (cursor.moveToFirst()) cursor.getString(0) else null
                    }
                }.getOrNull()?.takeIf { it.isNotBlank() } ?: "Boot sound"
                bootSoundUri = uri.toString()
                bootSoundName = displayName
                bootSoundDurationMs = durationMs.coerceAtMost(5_000L).toInt()
                prefs.edit()
                    .putString("boot_sound_uri", uri.toString())
                    .putString("boot_sound_name", displayName)
                    .putInt("boot_sound_duration_ms", bootSoundDurationMs)
                    .apply()
                android.widget.Toast.makeText(
                    context,
                    if (durationMs > 5_000L) "Đã chọn âm thanh; chỉ phát 5 giây đầu." else "Đã chọn âm thanh boot.",
                    android.widget.Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    FujiPanel(
        title = title,
        modifier = modifier.fillMaxSize(),
        onBack = onBack,
        embedded = embedded
    ) {
        val detailScrollState = rememberScrollState()
        val groupIcon = when (title) {
            "Công cụ hỗ trợ" -> "wrench"
            "Lấy nét & Ống kính" -> "af"
            "Chụp & Chất lượng" -> "camera"
            "Setup" -> "flash"
            "Chụp đêm" -> "moon"
            "Hiển thị / Giao diện", "Appearance" -> "display"
            else -> "settings"
        }
        Column(
            Modifier.fillMaxSize().padding(3.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(FujiDepthTokens.inset.copy(alpha = 0.96f))
                .border(1.dp, FujiDepthTokens.highlight.copy(alpha = 0.65f), RoundedCornerShape(12.dp))
                .padding(horizontal = 11.dp, vertical = 8.dp)
        ) {
            Row(
                Modifier.fillMaxWidth().padding(bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FujiIconGlyph(groupIcon, Modifier.size(18.dp), FujiSkin.lcdGreen)
                Text(
                    title.uppercase(Locale.ROOT),
                    color = Color(0xFFECF4F2),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.weight(1f))
                Box(Modifier.width(26.dp).height(2.dp).background(
                    Brush.horizontalGradient(listOf(Color(0xFF47D9DF), Color.Transparent))
                ))
            }
            Box(Modifier.weight(1f).fillMaxWidth()) {
                Column(
                    Modifier.fillMaxSize()
                        .verticalScroll(detailScrollState)
                        .padding(end = 9.dp)
                        .padding(horizontal = if (isLandscape) 12.dp else 7.dp, vertical = 4.dp)
                ) {
                    when (title) {
            "Công cụ hỗ trợ" -> {
                Text("Các lớp phủ màn ngắm được thiết lập trong Hộp công cụ.",
                    color = CamColors.Sub, fontSize = 12.sp, modifier = Modifier.padding(bottom = 12.dp))
                SettingsGroupRow("Hộp công cụ", "MỞ", "sliders", onClick = onOpenToolbox, description = "Cân bằng · Biểu đồ · Nét đỉnh · HUD")
                SettingsGroupRow("Quản lý LUT", "MỞ", "film", onClick = onOpenContentsManagement, description = "Nhập và quản lý LUT")
                SettingsGroupRow("Nhật ký chẩn đoán", "MỞ", "display", onClick = onOpenDiagnostics, description = "30 lần chụp gần nhất · xuất tệp TXT")
            }
            "Lấy nét & Ống kính" -> {
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    SettingsGroupRow(
                        "Camera ID & thông số",
                        "MỞ",
                        "camera",
                        onClick = onOpenCameraIds,
                        description = "Camera2 · ID hệ thống · cảm biến · RAW · camera logic/vật lý"
                    )
                    Text(
                        stringResource(R.string.af_area_size_title),
                        color = FujiSkin.lcdGreen,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        stringResource(R.string.af_area_size_description),
                        color = CamColors.Sub,
                        fontSize = 10.sp
                    )
                    Row(
                        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            "s" to R.string.af_area_size_small,
                            "m" to R.string.af_area_size_medium,
                            "l" to R.string.af_area_size_large
                        ).forEach { (value, labelRes) ->
                            FujiChip(
                                stringResource(labelRes),
                                afAreaSize == value,
                                {
                                    afAreaSize = value
                                    prefs.edit().putString("af_area_size", value).apply()
                                },
                                Modifier.weight(1f)
                            )
                        }
                    }
                    Text(
                        stringResource(R.string.face_tracking_section_title),
                        color = FujiSkin.lcdGreen,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        stringResource(R.string.face_tracking_section_description),
                        color = CamColors.Sub,
                        fontSize = 10.sp
                    )
                    Row(
                        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            "off" to R.string.face_tracking_off,
                            "face" to R.string.face_tracking_face,
                            "face_eye" to R.string.face_tracking_face_eye
                        ).forEach { (value, labelRes) ->
                            FujiChip(
                                stringResource(labelRes),
                                faceTrackingMode == value,
                                {
                                    faceTrackingMode = value
                                    prefs.edit()
                                        .putString("face_tracking_mode", value)
                                        .putBoolean("face_tracking_enabled", value != "off")
                                        .apply()
                                },
                                Modifier.weight(1f)
                            )
                        }
                    }
                    Text(
                        stringResource(R.string.face_tracking_hardware_note),
                        color = CamColors.Sub,
                        fontSize = 9.sp
                    )
                    CameraHardwareScannerPanel()
                }
            }
            "Chụp & Chất lượng" -> {
                Text("Chất lượng ảnh", color = CamColors.TextColor, fontWeight = FontWeight.SemiBold)
                Text("Tốt nhất sử dụng mức nén JPEG cao nhất; độ phân giải thực tế phụ thuộc độ phân giải mà Camera2/CameraX cung cấp cho camera đang chọn.",
                    color = CamColors.Sub, fontSize = 11.sp, modifier = Modifier.padding(top = 5.dp, bottom = 9.dp))
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    listOf(
                        "Thấp" to "Low",
                        "Vừa" to "Medium",
                        "Cao" to "High",
                        "Tốt nhất" to "Best"
                    ).forEach { (label, storedValue) ->
                        FujiChip(label, imageQuality == storedValue, {
                            imageQuality = storedValue
                            prefs.edit().putString("image_quality", storedValue).apply()
                        }, Modifier.width(75.dp))
                    }
                }
                Text("Ảnh được lưu vào Pictures/FujifilmMode.",
                    color = CamColors.Sub, fontSize = 11.sp, modifier = Modifier.padding(top = 14.dp))
                SettingsGroupRow("Watermark Studio", "MỞ", "camera", onClick = onOpenWatermarkPanel,
                    description = "Canvas xem trước chính xác · khung ảnh · thông số · logo · bố cục")
                SettingsGroupRow("Sao lưu & Khôi phục", "SAO LƯU", "settings", onClick = onOpenBackup,
                    description = "Lưu hoặc nạp lại các thiết lập camera")
            }
            "Hiển thị / Giao diện", "Appearance" -> {
                Text(
                    stringResource(R.string.zoom_controls_section),
                    color = FujiSkin.lcdGreen,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    letterSpacing = 1.sp
                )
                Text(stringResource(R.string.zoom_buttons_label), color = CamColors.TextColor, fontSize = 11.sp,
                    modifier = Modifier.padding(top = 7.dp))
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    FujiChip(stringResource(R.string.zoom_buttons_standard), zoomButtonsMode == "standard", {
                        zoomButtonsMode = "standard"
                        prefs.edit().putString("zoom_buttons_mode", "standard").apply()
                    })
                    FujiChip(stringResource(R.string.zoom_buttons_swapped), zoomButtonsMode == "swapped", {
                        zoomButtonsMode = "swapped"
                        prefs.edit().putString("zoom_buttons_mode", "swapped").apply()
                    })
                }
                Text(stringResource(R.string.osd_pixel_scale_title), color = FujiSkin.lcdGreen,
                    fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 8.dp))
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    listOf(
                        "fine" to R.string.osd_pixel_fine,
                        "medium" to R.string.osd_pixel_medium,
                        "chunky" to R.string.osd_pixel_chunky
                    ).forEach { (value, label) ->
                        FujiChip(stringResource(label), pixelScaleMode == value, {
                            pixelScaleMode = value
                            prefs.edit().putString("osd_pixel_mode", value).apply()
                        })
                    }
                }
                SettingsSwitch(
                    "LCD texture",
                    "Scanline overlay chỉ hiển thị trên preview, không lưu vào ảnh.",
                    lcdTextureEnabled
                ) {
                    lcdTextureEnabled = it
                    prefs.edit().putBoolean("lcd_texture_overlay_enabled", it).apply()
                }
                SettingsSwitch(
                    "Simple mode",
                    "Giảm texture và hiệu ứng để tiết kiệm GPU trên máy yếu.",
                    simpleUiMode
                ) {
                    simpleUiMode = it
                    prefs.edit().putBoolean("simple_ui_mode_enabled", it).apply()
                }
                SettingsSwitch(
                    "Left-hand layout",
                    "Đảo vị trí cụm chế độ và cụm nút/dial.",
                    leftHandedLayout
                ) {
                    leftHandedLayout = it
                    prefs.edit().putBoolean("left_handed_layout_enabled", it).apply()
                }
                Text("Custom shutter button", color = FujiSkin.lcdGreen, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                Text("Đổi màu nút chụp hoặc dùng ảnh PNG/JPG làm mặt nút.",
                    color = CamColors.Sub, fontSize = 11.sp, modifier = Modifier.padding(top = 5.dp, bottom = 9.dp))
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    listOf(
                        "Silver Classic" to "#FFD9DBDD",
                        "Black" to "#FF17191A",
                        "Chrome · Orange" to "#FFE8442B",
                        "Soft Release" to "#FFAEB7BA"
                    ).forEach { (label, hex) ->
                        FujiChip(
                            label,
                            shutterButtonColor == hex && shutterButtonImageUri == null,
                            {
                                shutterButtonColor = hex
                                shutterButtonImageUri = null
                                prefs.edit().putString("shutter_button_color", hex).remove("shutter_button_image_uri").apply()
                                CamColors.Shutter = Color(android.graphics.Color.parseColor(hex))
                            },
                            Modifier
                        )
                    }
                }
                FujiListRow(
                    title = if (shutterButtonImageUri == null) "Import ảnh cho nút chụp" else "Đổi ảnh nút chụp",
                    value = "PNG / JPG",
                    onClick = { shutterImagePicker.launch(arrayOf("image/*")) }
                )
                if (shutterButtonImageUri != null) {
                    Text("Đã chọn ảnh cho nút chụp.",
                        color = CamColors.Sub, fontSize = 11.sp, modifier = Modifier.padding(top = 5.dp))
                    Text("Dùng nút màu", color = FujiSkin.orange, fontSize = 12.sp,
                        modifier = Modifier.animaTClickable {
                            shutterButtonImageUri = null
                            prefs.edit().remove("shutter_button_image_uri").apply()
                        }.padding(vertical = 7.dp))
                }
            }
            "Sound & Haptic" -> {
                Text(
                    stringResource(R.string.sound_master_volume, soundMasterVolume),
                    color = CamColors.TextColor,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 11.sp
                )
                Slider(
                    value = soundMasterVolume.toFloat(),
                    onValueChange = {
                        soundMasterVolume = it.roundToInt().coerceIn(0, 100)
                        prefs.edit().putInt("sound_master_volume", soundMasterVolume).apply()
                        CameraSoundEngine.configure(context, soundMasterVolume)
                    },
                    valueRange = 0f..100f,
                    steps = 19
                )
                Text(
                    "CAMERA FEEDBACK",
                    color = FujiSkin.lcdGreen,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    letterSpacing = 1.sp
                )
                SettingsSwitch(
                    stringResource(R.string.sound_shutter_title),
                    stringResource(R.string.sound_shutter_description),
                    shutterSoundEnabled
                ) {
                    shutterSoundEnabled = it
                    prefs.edit().putBoolean("shutter_sound_enabled", it).apply()
                }
                SettingsSwitch(
                    stringResource(R.string.sound_ui_title),
                    stringResource(R.string.sound_ui_description),
                    interfaceSoundEnabled
                ) {
                    interfaceSoundEnabled = it
                    prefs.edit().putBoolean("ui_sound_enabled", it).apply()
                }
                SettingsSwitch(
                    stringResource(R.string.sound_haptic_title),
                    stringResource(R.string.sound_haptic_description),
                    hapticFeedbackEnabled
                ) {
                    hapticFeedbackEnabled = it
                    prefs.edit().putBoolean("haptic_feedback_enabled", it).apply()
                }
                Text(
                    stringResource(R.string.sound_pcm_note),
                    color = FujiSkin.muted,
                    fontSize = 9.sp,
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
            "Sao lưu & Khôi phục" -> {
                BackupRestorePanel(onRestoreComplete = {
                    onRatio(prefs.getInt("capture_ratio_index", 1).coerceIn(0, 4))
                    onShowGrid(prefs.getBoolean("viewfinder_grid_enabled", true))
                    onShowHist(prefs.getBoolean("viewfinder_histogram_enabled", true))
                    onFocusPeaking(prefs.getBoolean("viewfinder_focus_peaking_enabled", false))
                    AppLanguageManager.initialize(context)
                })
            }
            "Chụp đêm" -> {
                Text(
                    "Chế độ chụp đêm",
                    color = CamColors.TextColor,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    if (xHalfModeEnabled) {
                        "Night Shot và Star Trails không khả dụng trong X Half. Giao diện này chỉ dùng chụp đơn và film simulation Fujifilm."
                    } else {
                        "Night Shot chụp liên tiếp theo thời lượng đã chọn ở mục tiêu 8 FPS khi camera hỗ trợ; sau đó căn chỉnh và ghép để giảm nhiễu, tăng sáng có kiểm soát. Tốc độ thực tế phụ thuộc cảm biến và thời gian phơi sáng."
                    },
                    color = CamColors.Sub,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(top = 5.dp, bottom = 12.dp)
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        "Tắt" to "off",
                        "Night Shot · Nhiều khung" to "night",
                        "Phơi sáng lâu · Star Trails" to "star_trails"
                    ).forEach { (label, value) ->
                        Row(
                            Modifier.fillMaxWidth().background(FujiSkin.lcd).border(1.dp, Color(0xFF344247))
                                .then(
                                    if (xHalfModeEnabled && value != "off") Modifier
                                    else Modifier.animaTClickable {
                                        nightShotMode = value
                                        prefs.edit().putString("nightshot_mode", value).apply()
                                    }
                                )
                                .padding(horizontal = 14.dp, vertical = 13.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    label,
                                    color = if (nightShotMode == value) FujiSkin.orange else Color.White,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    when (value) {
                                        "night" -> "AE bình thường · EV 0 · căn khung và gộp nhiều ảnh"
                                        "star_trails" -> "Phơi sáng 1–8 giây mỗi khung trên máy hỗ trợ; nhấn chụp lần nữa để dừng rồi ghép vệt sao"
                                        else -> "Chụp ảnh bình thường"
                                    },
                                    color = CamColors.Sub,
                                    fontSize = 10.sp,
                                    modifier = Modifier.padding(top = 3.dp)
                                )
                            }
                            Text(
                                if (nightShotMode == value) "✓" else "○",
                                color = if (nightShotMode == value) FujiSkin.orange else CamColors.Sub,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                if (nightShotMode == "night") {
                    Spacer(Modifier.padding(5.dp))
                    Text("CHẾ ĐỘ CHỤP NHANH", color = FujiSkin.lcdGreen, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Text(
                        "Night Shot tự chụp liên tiếp trong ${nightShotDurationSeconds} giây, mục tiêu 8 FPS khi camera hỗ trợ. Số khung thực tế phụ thuộc cảm biến, thời gian phơi sáng và giới hạn HAL.",
                        color = CamColors.Sub,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(top = 4.dp, bottom = 8.dp)
                    )
                }
                if (nightShotMode == "night") {
                    Spacer(Modifier.padding(5.dp))
                    Text("Thời lượng chụp Night Shot", color = CamColors.TextColor, fontWeight = FontWeight.SemiBold)
                    Row(
                        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        listOf(3, 5, 10).forEach { seconds ->
                            FujiChip(
                                "${seconds}s",
                                nightShotDurationSeconds == seconds,
                                {
                                    nightShotDurationSeconds = seconds
                                    prefs.edit().putInt("nightshot_duration_seconds", seconds).apply()
                                },
                                Modifier.width(72.dp)
                            )
                        }
                    }
                }
                if (nightShotMode == "night") {
                    Spacer(Modifier.padding(5.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(3.dp))
                            .background(FujiSkin.lcd).border(1.dp, Color(0xFF344247), RoundedCornerShape(3.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text("Dải Ngân Hà", color = CamColors.TextColor, fontWeight = FontWeight.SemiBold)
                            Text(
                                "Bật để dùng nhánh căn chỉnh và ghép khung bầu trời trong Night Shot. Tắt mặc định; không hoạt động ở Pro thường.",
                                color = CamColors.Sub, fontSize = 10.sp,
                                modifier = Modifier.padding(top = 3.dp)
                            )
                        }
                        FujiSwitch(
                            checked = milkyWayNightShotEnabled,
                            onCheckedChange = {
                                milkyWayNightShotEnabled = it
                                prefs.edit().putBoolean("milky_way_stack_enabled", it).apply()
                            }
                        )
                    }
                }
                if (nightShotMode == "star_trails") {
                    Spacer(Modifier.padding(5.dp))
                    Text("Thời gian mỗi khung", color = CamColors.TextColor, fontWeight = FontWeight.SemiBold)
                    Text(
                        "Mỗi khung dùng màn trập 1, 2, 4 hoặc 8 giây, ISO 800 và lấy nét vô cực khi camera hỗ trợ MANUAL_SENSOR. Máy không hỗ trợ sẽ báo rõ và dùng AE tự động; không giả lập thời gian phơi sáng.",
                        color = CamColors.Sub,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(top = 4.dp, bottom = 8.dp)
                    )
                    Row(
                        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        listOf(1, 2, 4, 8).forEach { seconds ->
                            FujiChip(
                                "$seconds giây",
                                starTrailExposureSeconds == seconds,
                                {
                                    starTrailExposureSeconds = seconds
                                    prefs.edit().putInt("star_trails_exposure_seconds", seconds).apply()
                                },
                                Modifier.width(82.dp)
                            )
                        }
                    }
                    Text(
                        "Dùng tripod, tắt flash và hướng máy vào bầu trời. Nhấn nút chụp lần nữa để dừng sau khung hiện tại; ứng dụng sẽ ghép các vị trí sao sáng thành vệt dài. Chỉ tự dừng sớm khi bộ nhớ tạm gần đầy.",
                        color = CamColors.Sub,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(top = 10.dp)
                    )
                }
            }
            "Setup" -> {
                SectionTitle("ĐÈN LED / FLASH")
                SettingsSwitch(
                    "Đèn trợ sáng liên tục",
                    "Dùng đèn LED để chiếu sáng khi ngắm; đèn không nháy tại thời điểm màn trập chụp.",
                    torchEnabled
                ) { enabled ->
                    torchEnabled = enabled
                    prefs.edit()
                        .putInt(
                            "camera_flash_mode",
                            if (enabled) ImageCapture.FLASH_MODE_ON else ImageCapture.FLASH_MODE_OFF
                        )
                        .putString("camera_illumination_mode", if (enabled) "continuous" else "off")
                        .apply()
                }
                Spacer(Modifier.height(8.dp))
                SectionTitle("HẸN GIỜ CHỤP")
                Text("Hẹn giờ áp dụng cho Pro/JPEG thường; Night Shot và Star Trails giữ quy trình chụp riêng.",
                    color = CamColors.Sub, fontSize = 10.sp, lineHeight = 14.sp)
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(0, 3, 5, 10).forEach { seconds ->
                        FujiChip(
                            if (seconds == 0) "Tắt" else "$seconds giây",
                            captureTimerSeconds == seconds,
                            {
                                captureTimerSeconds = seconds
                                prefs.edit().putInt("camera_timer_seconds", seconds).apply()
                            },
                            Modifier.width(72.dp)
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                SectionTitle("ÂM THANH BOOT")
                Text(
                    "Chọn MP3 hoặc định dạng audio Android hỗ trợ. Âm thanh phát khi mở app; thời lượng boot tối đa 5 giây.",
                    color = CamColors.Sub,
                    fontSize = 10.sp,
                    lineHeight = 14.sp,
                    modifier = Modifier.padding(bottom = 7.dp)
                )
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FujiChip(
                        "CHỌN ÂM THANH",
                        bootSoundUri != null,
                        { bootSoundPicker.launch(arrayOf("audio/*")) },
                        Modifier.width(132.dp)
                    )
                    if (bootSoundUri != null) {
                        FujiChip(
                            "XÓA",
                            false,
                            {
                                bootSoundUri = null
                                bootSoundName = "Chưa chọn âm thanh"
                                bootSoundDurationMs = 0
                                prefs.edit()
                                    .remove("boot_sound_uri")
                                    .remove("boot_sound_name")
                                    .remove("boot_sound_duration_ms")
                                    .apply()
                            },
                            Modifier.width(64.dp)
                        )
                    }
                }
                Text(
                    if (bootSoundUri == null) bootSoundName else
                        bootSoundName + " · " + String.format(Locale.US, "%.1f giây", bootSoundDurationMs / 1_000f),
                    color = CamColors.TextColor,
                    fontSize = 10.sp,
                    modifier = Modifier.padding(top = 6.dp, bottom = 4.dp)
                )
                Spacer(Modifier.height(8.dp))
                SectionTitle(stringResource(R.string.preview_fps_title))
                Text(
                    "Preview camera yêu cầu 30 FPS. Nếu tổ hợp camera/độ phân giải không hỗ trợ, hệ thống dùng mức gần nhất thực sự được công bố; giao diện vẫn yêu cầu Hz màn hình cao nhất.",
                    color = CamColors.Sub,
                    fontSize = 11.sp,
                    lineHeight = 15.sp,
                    modifier = Modifier.padding(top = 5.dp, bottom = 9.dp)
                )
                Text("30 FPS", color = CamColors.TextColor, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                SectionTitle("Chất lượng chụp")
                SettingsSwitch(
                    "Ánh xạ tông HDR",
                    "Engine HDR tone mapping độc lập. Nova 1 không dùng HDR hoặc bracketed exposure; mục tiêu JPEG 60MP của Nova được xử lý trong pipeline riêng.",
                    hdr
                ) {
                    hdr = it
                    prefs.edit()
                        .putBoolean("hdr_enabled", it)
                        .putBoolean("hdr_coming_soon", false)
                        .apply()
                }
                Spacer(Modifier.height(8.dp))
                SectionTitle("Chụp RAW")
                Text(
                    "RAW lưu DNG gốc theo dữ liệu cảm biến. Luna Nova 1 là chế độ JPEG đa khung riêng với mục tiêu 60MP; Nova không xử lý RAW hoặc RAW+JPEG. Khi Nova 1 đang bật, hãy chuyển định dạng chụp về JPEG. Nếu định dạng hoặc chế độ không tương thích, ứng dụng báo lỗi thay vì tự chuyển sang bộ xử lý khác.",
                    color = CamColors.Sub, fontSize = 10.sp, lineHeight = 14.sp,
                    modifier = Modifier.padding(top = 5.dp, bottom = 9.dp)
                )
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    listOf("JPEG" to "jpeg", "RAW" to "raw").forEach { (label, value) ->
                        FujiChip(label, rawCaptureMode == value, {
                            rawCaptureMode = value
                            prefs.edit().putString("raw_capture_mode", value).apply()
                        }, Modifier.width(92.dp))
                    }
                }
            }
            else -> {
                Text("FujiFilm Mode", color = CamColors.TextColor, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                Text("Người làm App: Baoaka06", color = CamColors.TextColor, fontSize = 14.sp,
                    modifier = Modifier.padding(top = 18.dp))
                Text("TikTok: @baoaka06", color = FujiSkin.orange, fontSize = 14.sp,
                    modifier = Modifier.padding(top = 8.dp).animaTClickable {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.tiktok.com/@baoaka06")))
                        }
                    })
                Text("Phiên bản ${BuildConfig.VERSION_NAME} · Bản dựng ${BuildConfig.VERSION_CODE}", color = CamColors.Sub, fontSize = 12.sp,
                    modifier = Modifier.padding(top = 18.dp))
                val activeRefreshRate = runCatching {
                    @Suppress("DEPRECATION")
                    (context.getSystemService(Context.WINDOW_SERVICE) as android.view.WindowManager)
                        .defaultDisplay.refreshRate
                }.getOrDefault(60f)
                Text("${localizedUiText(context, "Tần số làm tươi")} ~ ${activeRefreshRate.toInt()}Hz", color = CamColors.Sub, fontSize = 12.sp,
                    modifier = Modifier.padding(top = 5.dp))
            }
        }
    }
                Canvas(Modifier.align(Alignment.CenterEnd).fillMaxHeight().width(3.dp)) {
                    drawRoundRect(
                        Color(0xFF26373B),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.width / 2f)
                    )
                    if (detailScrollState.maxValue > 0) {
                        val fraction = (size.height / (size.height + detailScrollState.maxValue.toFloat()))
                            .coerceIn(0.08f, 1f)
                        val thumbHeight = (size.height * fraction).coerceAtLeast(18.dp.toPx())
                        val top = (size.height - thumbHeight) *
                            (detailScrollState.value.toFloat() / detailScrollState.maxValue).coerceIn(0f, 1f)
                        drawRoundRect(
                            Color(0xFF63E5E8),
                            topLeft = Offset(0f, top),
                            size = androidx.compose.ui.geometry.Size(size.width, thumbHeight),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.width / 2f)
                        )
                    } else {
                        drawRoundRect(
                            Color(0xFF63E5E8),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.width / 2f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CameraHardwareScannerPanel() {
    val context = LocalContext.current
    var refreshToken by remember { mutableStateOf(0) }
    var report by remember { mutableStateOf<CameraHardwareReport?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(false) }

    LaunchedEffect(refreshToken) {
        loading = true
        val result = withContext(Dispatchers.IO) {
            runCatching { CameraHardwareScanner.scan(context) }
        }
        report = result.getOrNull()
        errorMessage = result.exceptionOrNull()?.message
        loading = false
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            "Quét Camera2, Physical Camera ẩn, dò ID OEM số 0–511 và vendor metadata. Chỉ đọc metadata, không mở camera.",
            color = CamColors.Sub,
            fontSize = 12.sp
        )
        FujiChip(
            if (loading) "ĐANG QUÉT CAMERA…" else "QUÉT LẠI PHẦN CỨNG CAMERA",
            false,
            { if (!loading) refreshToken++ },
            Modifier.fillMaxWidth()
        )

        if (loading && report == null) {
            Text("Đang đọc CameraCharacteristics…", color = CamColors.Sub, fontSize = 12.sp)
        }

        errorMessage?.let {
            InfoCard("Không thể hoàn tất quét", "Camera2 access") {
                Text(it, color = CamColors.Sub, fontSize = 11.sp)
            }
        }

        report?.let { scan ->
            InfoCard(
                "Camera Hardware Scanner",
                "${scan.manufacturer} ${scan.model} · Android API ${scan.androidSdk}"
            ) {
                InfoLine("Camera ID công khai", scan.publicIdCount.toString())
                InfoLine("Physical ID (unique)", scan.physicalIdCount.toString())
                InfoLine("Quét sâu numeric ID", scan.numericProbeRange)
                InfoLine("Lượt dò ID chưa công bố", scan.numericProbeAttempts.toString())
                InfoLine("ID mới đọc được bằng probe", scan.numericProbeFoundIds.size.toString())
                InfoLine("ID có metadata nhưng không nằm trong list", scan.entries.count { it.id !in scan.logicalIds }.toString())
                InfoLine("ID duy nhất đã đọc", scan.entries.map { it.id }.distinct().size.toString())
                InfoLine("Tổng entry/quan hệ cha-con", scan.entries.size.toString())
                InfoLine("Vendor metadata keys", scan.vendorMetadataKeys.size.toString())
                InfoLine("Nhóm camera chạy đồng thời", scan.concurrentCameraSetCount.toString())
                InfoLine("ID không đọc được", scan.unreadableIds.size.toString())
                if (scan.unreadableIds.isNotEmpty()) {
                    Text(
                        "Không đọc được: " + scan.unreadableIds.joinToString(),
                        color = CamColors.Sub,
                        fontSize = 10.sp
                    )
                }
            }

            if (scan.entries.isEmpty()) {
                InfoCard("Chưa tìm thấy camera", "Camera2") {
                    Text(
                        "Không có Camera ID nào được hệ thống công khai cho ứng dụng. Hãy kiểm tra quyền Camera và thử quét lại.",
                        color = CamColors.Sub,
                        fontSize = 11.sp
                    )
                }
            } else {
                scan.entries.forEach { camera ->
                    InfoCard(
                        "Camera ID ${camera.id}",
                        "${camera.lensRole} · ${camera.source}"
                    ) {
                        InfoLine("Nguồn phát hiện", camera.source)
                        InfoLine("Quyền mở độc lập", camera.standaloneAccess)
                        InfoLine("Hướng", camera.facing)
                        InfoLine("Tiêu cự", camera.focalLengths)
                        InfoLine(
                            "Tương đương 35mm",
                            camera.equivalent35mm?.let {
                                String.format(java.util.Locale.US, "%.1f mm", it)
                            } ?: "Không công bố"
                        )
                        InfoLine(
                            "Lấy nét gần nhất",
                            camera.minimumFocusDistanceDiopter?.takeIf { it > 0f }?.let {
                                String.format(java.util.Locale.US, "%.1f D · ~%.1f cm", it, 100f / it)
                            } ?: "Không công bố / không manual focus"
                        )
                        InfoLine("Sensor pixel array", camera.sensorPixels)
                        InfoLine("Sensor active array", camera.activeArray)
                        InfoLine("Kích thước cảm biến", camera.sensorSizeMm)
                        InfoLine("Khẩu độ", camera.apertures)
                        InfoLine("Dải ISO", camera.isoRange)
                        InfoLine("Thời gian phơi sáng", camera.exposureRange)
                        InfoLine("Bù sáng AE", camera.evRange)
                        InfoLine("JPEG lớn nhất", camera.jpegMax)
                        InfoLine("RAW_SENSOR lớn nhất", camera.rawMax)
                        InfoLine("Đèn flash", if (camera.hasFlash) "Có" else "Không / không công bố")
                        InfoLine("OIS", if (camera.hasOis) "Có" else "Không / không công bố")
                        InfoLine("Hardware level", camera.hardwareLevel)
                        InfoLine("Capabilities", camera.capabilities.joinToString().ifBlank { "Không công bố" })
                        InfoLine("AF modes", camera.autofocusModes.joinToString().ifBlank { "Không công bố" })
                        InfoLine("AE modes", camera.autoExposureModes.joinToString().ifBlank { "Không công bố" })
                        InfoLine("AWB modes", camera.whiteBalanceModes.joinToString().ifBlank { "Không công bố" })
                        InfoLine(
                            "Zoom số tối đa",
                            camera.maxDigitalZoom?.let {
                                String.format(java.util.Locale.US, "%.1fx", it)
                            } ?: "Không công bố"
                        )
                        if (camera.parentId != null) {
                            InfoLine("Logical parent", camera.parentId)
                        }
                        if (camera.physicalIds.isNotEmpty()) {
                            InfoLine("Physical children", camera.physicalIds.joinToString())
                        }
                        if (camera.vendorMetadataKeys.isNotEmpty()) {
                            Text(
                                "Vendor keys: " + camera.vendorMetadataKeys.take(8).joinToString(),
                                color = CamColors.Sub,
                                fontSize = 10.sp,
                                modifier = Modifier.padding(top = 5.dp)
                            )
                        }
                    }
                }
            }

            InfoCard(
                "Vendor metadata mở rộng",
                "Key riêng của OEM được HAL công bố trên camera truy cập được"
            ) {
                if (scan.vendorMetadataKeys.isEmpty()) {
                    Text(
                        "Không có vendor key ngoài namespace Android được công bố trong metadata đọc được.",
                        color = CamColors.Sub,
                        fontSize = 11.sp
                    )
                } else {
                    scan.vendorMetadataKeys.take(30).forEach {
                        Text(it, color = CamColors.TextColor, fontSize = 10.sp)
                    }
                    if (scan.vendorMetadataKeys.size > 30) {
                        Text(
                            "Còn ${scan.vendorMetadataKeys.size - 30} key khác.",
                            color = CamColors.Sub,
                            fontSize = 10.sp
                        )
                    }
                }
            }

            InfoCard(
                "Camera ID OEM không công khai",
                "Kết quả dò sâu và giới hạn còn lại"
            ) {
                Text(
                    "Đã thử ${scan.numericProbeAttempts} ID số trong dải ${scan.numericProbeRange}; tìm được ${scan.numericProbeFoundIds.size} ID mà getCameraCharacteristics() thực sự trả metadata. Kết quả này là dò thử theo quy ước ID số của một số OEM, không bảo đảm bao phủ ID dạng chuỗi hoặc ID bị camera service chặn hoàn toàn.",
                    color = CamColors.Sub,
                    fontSize = 11.sp
                )
                if (scan.numericProbeFoundIds.isNotEmpty()) {
                    InfoLine("ID tìm thấy", scan.numericProbeFoundIds.joinToString())
                }
                Text(
                    "Physical ID ẩn được đọc khi Logical Camera công bố physicalCameraIds. Android API 29+ cho phép đọc characteristics của physical ID ẩn, nhưng không cho mở nó độc lập nếu không xuất hiện trong cameraIdList.",
                    color = CamColors.Sub,
                    fontSize = 11.sp
                )
                Text(
                    "Để đối chiếu thêm ở tầng camera service từ máy tính đã bật USB debugging, chạy: adb shell dumpsys media.camera. Đây là chẩn đoán bên ngoài ứng dụng; nội dung phụ thuộc ROM/HAL và không đồng nghĩa mọi ID đều mở được.",
                    color = CamColors.Sub,
                    fontSize = 11.sp
                )
                if (scan.concurrentCameraSets.isNotEmpty()) {
                    Text("Concurrent ID sets:", color = CamColors.TextColor, fontSize = 10.sp)
                    scan.concurrentCameraSets.forEach {
                        Text(it, color = CamColors.Sub, fontSize = 10.sp)
                    }
                }
                scan.limitations.forEach {
                    Text(it, color = CamColors.Sub, fontSize = 10.sp)
                }
            }
        }
    }
}

@Composable
private fun InfoCard(title: String, subtitle: String, content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(10.dp)
    Column(
        Modifier.fillMaxWidth()
            .padding(bottom = 9.dp)
            .shadow(7.dp, shape)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(FujiDepthTokens.keyTop, FujiDepthTokens.inset)))
            .border(1.dp, FujiDepthTokens.highlight.copy(alpha = 0.72f), shape)
            .padding(12.dp)
    ) {
        Text(title, color = Color(0xFFEAF2F1), fontWeight = FontWeight.SemiBold, fontSize = 11.sp)
        Text(
            subtitle,
            color = Color(0xFF8FA3A0),
            fontSize = 9.sp,
            lineHeight = 12.sp,
            modifier = Modifier.padding(top = 3.dp, bottom = 8.dp)
        )
        content()
    }
}

@Composable
private fun InfoLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = CamColors.Sub, fontSize = 11.sp, modifier = Modifier.weight(1f))
        Text(value, color = Color.White, fontSize = 11.sp, modifier = Modifier.padding(start = 8.dp))
    }
}

@Composable
private fun SettingsSwitch(title: String, subtitle: String, checked: Boolean, onChecked: (Boolean) -> Unit) {
    val shape = RoundedCornerShape(22.dp)
    Row(
        Modifier.fillMaxWidth()
            .padding(vertical = 6.dp)
            .shadow(8.dp, shape)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(Color(0xFF34373B), Color(0xFF222428))))
            .border(1.5.dp, Color(0xFFCFD3D8), shape)
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                title,
                color = Color(0xFFEAF2F1),
                fontWeight = FontWeight.SemiBold,
                fontSize = 17.sp,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )
            Text(
                subtitle,
                color = Color(0xFF8FA3A0),
                fontSize = 13.sp,
                lineHeight = 18.sp,
                maxLines = 3,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )
        }
        FujiSwitch(checked = checked, onCheckedChange = onChecked)
    }
}

@Composable
private fun SectionTitle(text: String) {
    Row(
        Modifier.fillMaxWidth().padding(start = 4.dp, top = 18.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Box(Modifier.width(4.dp).height(22.dp).background(Color(0xFFF0A030), RoundedCornerShape(2.dp)))
        Text(
            text.uppercase(Locale.ROOT),
            color = Color(0xFFEAF2F1),
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.8.sp
        )
        Spacer(Modifier.weight(1f))
        Box(Modifier.width(34.dp).height(1.dp).background(Brush.horizontalGradient(listOf(FujiDepthTokens.highlight, Color.Transparent))))
    }
}

@Composable
private fun SettingCard(item: SettingItem, onClick: () -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    Column(
        Modifier.fillMaxWidth()
            .padding(vertical = 5.dp)
            .shadow(8.dp, shape)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(Color(0xFF34373B), Color(0xFF222428))))
            .border(1.5.dp, Color(0xFFCFD3D8), shape)
            .animaTClickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(item.title.uppercase(), color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f))
            Text(">", color = FujiSkin.lcdGreen, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
        Text(item.subtitle, color = FujiSkin.muted, fontSize = 11.sp, modifier = Modifier.padding(top = 7.dp))
    }
}
