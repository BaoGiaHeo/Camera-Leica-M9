package com.example.camui

import android.content.Context
import android.location.Geocoder
import android.content.ContentValues
import android.content.Intent
import android.provider.OpenableColumns
import android.widget.Toast
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.BitmapShader
import android.graphics.Shader
import android.graphics.Path
import android.graphics.LinearGradient
import android.graphics.Color as AndroidColor
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.RectF
import android.media.ExifInterface
import android.media.MediaPlayer
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.net.Uri
import android.provider.MediaStore
import android.provider.Settings
import android.content.ContentUris
import android.util.Size
import java.util.Locale
import kotlin.math.roundToInt
import kotlin.math.abs
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.Canvas as ComposeCanvas
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.core.content.ContextCompat
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.InputStream
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.util.UUID
import kotlin.math.roundToInt
import java.util.zip.ZipInputStream
import java.net.URL
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

@Composable
private fun FujiSliderCompat(
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>
) {
    FujiSlider(value = value, valueRange = valueRange, onValueChange = onValueChange)
}
@Composable
private fun GlassParameterSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Row(Modifier.fillMaxWidth().padding(top = 7.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = CamColors.TextColor, fontSize = 11.sp)
        Text(
            if (range.endInclusive > 2f) "%.1f".format(value) else "%.0f%%".format(value * 100f),
            color = CamColors.Sub, fontSize = 10.sp
        )
    }
    FujiSlider(value = value, valueRange = range, onValueChange = onValueChange)
}

@Composable
private fun LiquidGlassWatermarkPreview(
    template: String,
    refraction: Float,
    thickness: Float,
    dispersion: Float,
    blur: Float,
    roughness: Float,
    rim: Float,
    gloss: Float,
    corner: Float,
    gooey: Float,
    tint: String,
    brand: String = "fujifilm",
    modifier: Modifier = Modifier
) {
    val tintColor = when (tint) {
        "Milky" -> Color.White
        "Smoke" -> Color(0xFF171C25)
        else -> Color(0xFFD8E9F3)
    }
    Box(modifier.height(142.dp).clip(RoundedCornerShape(13.dp)).background(Color(0xFF263C43))) {
        ComposeCanvas(Modifier.fillMaxSize()) {
            drawRect(brush = Brush.linearGradient(listOf(
                Color(0xFF6F8790), Color(0xFF536D64), Color(0xFF263C43)
            )))
            drawCircle(Color(0xFFFFD79B), size.minDimension * 0.11f,
                Offset(size.width * 0.76f, size.height * 0.26f))
            drawOval(Color(0xFF667F62),
                topLeft = Offset(-size.width * 0.12f, size.height * 0.56f),
                size = androidx.compose.ui.geometry.Size(size.width * 0.8f, size.height * 0.55f))
            drawOval(Color(0xFF324C42),
                topLeft = Offset(size.width * 0.40f, size.height * 0.59f),
                size = androidx.compose.ui.geometry.Size(size.width * 0.82f, size.height * 0.58f))
        }
        val panelShape = RoundedCornerShape((12f + corner * 14f + gooey * 5f).dp)
        val accent = Color(cameraWatermarkBrandAccent(brand))
        val exampleModel = cameraWatermarkExampleModel(brand)
        Row(
            Modifier.align(Alignment.BottomCenter)
                .fillMaxWidth(0.93f)
                .padding(bottom = 9.dp)
                .clip(panelShape)
                .background(
                    Brush.linearGradient(
                        listOf(
                            Color.White.copy(alpha = 0.28f + gloss * 0.18f),
                            tintColor.copy(alpha = 0.12f + thickness * 0.12f),
                            Color(0xFFBBD9EA).copy(alpha = 0.08f + blur / 100f)
                        )
                    )
                )
                .border(
                    (0.7f + rim * 1.4f).dp,
                    Brush.linearGradient(listOf(
                        Color.White.copy(alpha = 0.45f + rim * 0.45f),
                        Color(0xFF72D8F5).copy(alpha = dispersion * 0.50f),
                        Color(0xFFFFA5C7).copy(alpha = dispersion * 0.38f),
                        Color.White.copy(alpha = 0.16f)
                    )),
                    panelShape
                )
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier.fillMaxWidth(0.315f).height(44.dp),
                contentAlignment = Alignment.Center
            ) {
                WatermarkBrandMark(
                    brand = brand,
                    modifier = Modifier.fillMaxWidth(0.88f).height(17.dp).padding(2.dp),
                    fallbackColor = accent
                )
            }
            Box(
                Modifier.width(1.dp).height(38.dp).background(accent.copy(alpha = 0.88f))
            )
            Column(
                Modifier.weight(1f).padding(start = 9.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    exampleModel,
                    color = Color.White.copy(alpha = 0.96f),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
                Text(
                    "ISO 100 · 1/250s · F2.8",
                    color = Color.White.copy(alpha = 0.90f),
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1
                )
            }
        }
        Text(
            "REFRACTION " + (refraction * 100f).toInt() +
                "  ·  BLUR " + blur.toInt() +
                "  ·  GRAIN " + (roughness * 100f).toInt(),
            color = Color.White.copy(alpha = 0.8f), fontSize = 7.sp,
            modifier = Modifier.align(Alignment.TopStart).padding(8.dp)
        )
    }
}

@Composable
fun ToolboxScreen(
    onBack: () -> Unit,
    showGrid: Boolean,
    onShowGrid: (Boolean) -> Unit,
    showHist: Boolean,
    onShowHist: (Boolean) -> Unit,
    focusPeaking: Boolean,
    onFocusPeaking: (Boolean) -> Unit,
    animationPerformanceMode: Boolean = false,
    onAnimationPerformanceModeChanged: (Boolean) -> Unit = {}
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("fujifilm_settings", Context.MODE_PRIVATE) }
    val presetStore = remember { context.getSharedPreferences("fujifilm_camera_presets", Context.MODE_PRIVATE) }
    val filmRecipeStore = remember { context.getSharedPreferences("fujifilm_film_recipes", Context.MODE_PRIVATE) }
    var presetUiRevision by remember { mutableStateOf(0) }
    val presetKeys = remember {
        listOf(
            "capture_ratio_index", "camera_zoom_ratio", "camera_flash_mode", "camera_timer_seconds",
            "camera_metering_index", "camera_mode",
            "selected_filter", "image_quality", "noise_reduction", "hdr_enabled",
            "nightshot_mode", "nightshot_duration_seconds", "star_trails_exposure_seconds",
            "milky_way_stack_enabled", "raw_capture_mode",
            "uhd_capture_enabled", "fhd_capture_enabled", "uhd_plus_capture_enabled",
            "burst_capture_mode_enabled", "hdr_bracketing_enabled", "focus_bracketing_enabled",
            "viewfinder_histogram_enabled",
            "viewfinder_focus_peaking_enabled", "viewfinder_rgb_histogram_enabled",
            "viewfinder_zebra_enabled", "viewfinder_level_enabled",
            "face_tracking_enabled", "hud_auto_hide_enabled", "lens_correction_enabled",
            "pro_manual_exposure_enabled", "pro_manual_iso_enabled",
            "pro_manual_shutter_enabled", "pro_manual_wb_enabled",
            "pro_manual_iso", "pro_manual_shutter_ns", "pro_manual_wb_kelvin",
            "pro_manual_focus", "pro_hud_show_ev", "pro_hud_show_shutter",
            "pro_hud_show_iso", "pro_hud_show_focus", "pro_hud_show_white_balance"
        )
    }
    fun saveCameraPreset(slot: String) {
        val values = prefs.all
        val editor = presetStore.edit()
        presetKeys.forEach { key ->
            val storedKey = "$slot.$key"
            when (val value = values[key]) {
                is Boolean -> editor.putBoolean(storedKey, value)
                is Int -> editor.putInt(storedKey, value)
                is Long -> editor.putLong(storedKey, value)
                is Float -> editor.putFloat(storedKey, value)
                is String -> editor.putString(storedKey, value)
                is Set<*> -> editor.putStringSet(storedKey, value.filterIsInstance<String>().toSet())
                null -> editor.remove(storedKey)
            }
        }
        editor.putBoolean("$slot.exists", true)
            .putString("$slot.name", "Preset $slot")
            .putLong("$slot.saved_at", System.currentTimeMillis())
            .apply()
        presetUiRevision++
        Toast.makeText(context, "Đã lưu Camera Preset $slot", Toast.LENGTH_SHORT).show()
    }
    fun loadCameraPreset(slot: String) {
        if (!presetStore.getBoolean("$slot.exists", false)) {
            Toast.makeText(context, "Preset $slot chưa được lưu", Toast.LENGTH_SHORT).show()
            return
        }
        val saved = presetStore.all
        val editor = prefs.edit()
        presetKeys.forEach { key ->
            when (val value = saved["$slot.$key"]) {
                is Boolean -> editor.putBoolean(key, value)
                is Int -> editor.putInt(key, value)
                is Long -> editor.putLong(key, value)
                is Float -> editor.putFloat(key, value)
                is String -> editor.putString(key, value)
                is Set<*> -> editor.putStringSet(key, value.filterIsInstance<String>().toSet())
                null -> editor.remove(key)
            }
        }
        editor.apply()
        Toast.makeText(context, "Đã nạp Camera Preset $slot · cấu hình chụp đã khôi phục", Toast.LENGTH_LONG).show()
        onBack()
    }
    var retroLcdEnabled by remember { mutableStateOf(prefs.getBoolean("lcd_texture_overlay_enabled", false)) }
    var zebraEnabled by remember { mutableStateOf(prefs.getBoolean("viewfinder_zebra_enabled", false)) }
    var rgbHistogramEnabled by remember { mutableStateOf(prefs.getBoolean("viewfinder_rgb_histogram_enabled", false)) }
    var levelEnabled by remember { mutableStateOf(prefs.getBoolean("viewfinder_level_enabled", true)) }
    var proHudShowEv by remember { mutableStateOf(prefs.getBoolean("pro_hud_show_ev", true)) }
    var proHudShowShutter by remember { mutableStateOf(prefs.getBoolean("pro_hud_show_shutter", true)) }
    var proHudShowIso by remember { mutableStateOf(prefs.getBoolean("pro_hud_show_iso", true)) }
    var proHudShowFocus by remember { mutableStateOf(prefs.getBoolean("pro_hud_show_focus", true)) }
    var proHudShowWhiteBalance by remember { mutableStateOf(prefs.getBoolean("pro_hud_show_white_balance", true)) }
    var hdrBracketMode by remember { mutableStateOf(prefs.getBoolean("hdr_bracketing_enabled", false)) }
    var focusBracketMode by remember { mutableStateOf(prefs.getBoolean("focus_bracketing_enabled", false)) }
    var faceTrackingEnabled by remember { mutableStateOf(prefs.getBoolean("face_tracking_enabled", false)) }
    var filmHighlight by remember { mutableStateOf(prefs.getFloat("film_custom_highlight", 0f).coerceIn(-1f, 1f)) }
    var filmShadow by remember { mutableStateOf(prefs.getFloat("film_custom_shadow", 0f).coerceIn(-1f, 1f)) }
    var filmColorChrome by remember { mutableStateOf(prefs.getFloat("film_custom_color_chrome", 0f).coerceIn(0f, 1f)) }
    var filmSharpness by remember { mutableStateOf(prefs.getFloat("film_custom_sharpness", 0f).coerceIn(0f, 1f)) }
    var filmNoiseReduction by remember { mutableStateOf(prefs.getFloat("film_custom_noise_reduction", 0f).coerceIn(0f, 1f)) }
    var filmGrain by remember { mutableStateOf(prefs.getFloat("film_custom_grain", 0f).coerceIn(0f, 1f)) }
    var filmTemperature by remember { mutableStateOf(prefs.getFloat("film_custom_temperature", 0f).coerceIn(-1f, 1f)) }
    var filmTone by remember { mutableStateOf(prefs.getFloat("film_custom_tone", 0f).coerceIn(-1f, 1f)) }
    var filmSaturation by remember { mutableStateOf(prefs.getFloat("film_custom_saturation", 1f).coerceIn(0.5f, 1.5f)) }

    val filmRecipeKeys = remember {
        listOf(
            "film_custom_highlight", "film_custom_shadow", "film_custom_color_chrome",
            "film_custom_sharpness", "film_custom_noise_reduction",
            "film_custom_grain", "film_custom_temperature", "film_custom_tone", "film_custom_saturation",
            "selected_filter"
        )
    }
    fun saveFilmRecipe(slot: String) {
        val editor = filmRecipeStore.edit()
        filmRecipeKeys.forEach { key ->
            when (key) {
                "film_custom_highlight" -> editor.putFloat("$slot.$key", filmHighlight)
                "film_custom_shadow" -> editor.putFloat("$slot.$key", filmShadow)
                "film_custom_color_chrome" -> editor.putFloat("$slot.$key", filmColorChrome)
                "film_custom_sharpness" -> editor.putFloat("$slot.$key", filmSharpness)
                "film_custom_noise_reduction" -> editor.putFloat("$slot.$key", filmNoiseReduction)
                "film_custom_grain" -> editor.putFloat("$slot.$key", filmGrain)
                "film_custom_temperature" -> editor.putFloat("$slot.$key", filmTemperature)
                "film_custom_tone" -> editor.putFloat("$slot.$key", filmTone)
                "film_custom_saturation" -> editor.putFloat("$slot.$key", filmSaturation)
                "selected_filter" -> editor.putString("$slot.$key", prefs.getString(key, "None") ?: "None")
            }
        }
        editor.putBoolean("$slot.exists", true)
            .putLong("$slot.saved_at", System.currentTimeMillis())
            .apply()
        Toast.makeText(context, "Đã lưu Film Recipe $slot", Toast.LENGTH_SHORT).show()
    }
    fun loadFilmRecipe(slot: String) {
        if (!filmRecipeStore.getBoolean("$slot.exists", false)) {
            Toast.makeText(context, "Film Recipe $slot chưa được lưu", Toast.LENGTH_SHORT).show()
            return
        }
        val values = filmRecipeStore
        filmHighlight = values.getFloat("$slot.film_custom_highlight", 0f).coerceIn(-1f, 1f)
        filmShadow = values.getFloat("$slot.film_custom_shadow", 0f).coerceIn(-1f, 1f)
        filmColorChrome = values.getFloat("$slot.film_custom_color_chrome", 0f).coerceIn(0f, 1f)
        filmSharpness = values.getFloat("$slot.film_custom_sharpness", 0f).coerceIn(0f, 1f)
        filmNoiseReduction = values.getFloat("$slot.film_custom_noise_reduction", 0f).coerceIn(0f, 1f)
        filmGrain = values.getFloat("$slot.film_custom_grain", 0f).coerceIn(0f, 1f)
        filmTemperature = values.getFloat("$slot.film_custom_temperature", 0f).coerceIn(-1f, 1f)
        filmTone = values.getFloat("$slot.film_custom_tone", 0f).coerceIn(-1f, 1f)
        filmSaturation = values.getFloat("$slot.film_custom_saturation", 1f).coerceIn(0.5f, 1.5f)
        val selected = values.getString("$slot.selected_filter", "None") ?: "None"
        prefs.edit()
            .putFloat("film_custom_highlight", filmHighlight)
            .putFloat("film_custom_shadow", filmShadow)
            .putFloat("film_custom_color_chrome", filmColorChrome)
            .putFloat("film_custom_sharpness", filmSharpness)
            .putFloat("film_custom_noise_reduction", filmNoiseReduction)
            .putFloat("film_custom_grain", filmGrain)
            .putFloat("film_custom_temperature", filmTemperature)
            .putFloat("film_custom_tone", filmTone)
            .putFloat("film_custom_saturation", filmSaturation)
            .putString("selected_filter", selected)
            .apply()
        Toast.makeText(context, "Đã nạp Film Recipe $slot", Toast.LENGTH_SHORT).show()
    }
    var lensCorrectionEnabled by remember { mutableStateOf(prefs.getBoolean("lens_correction_enabled", true)) }
    var shutterSound by remember { mutableStateOf(prefs.getBoolean("shutter_sound_enabled", true)) }
    // Sound selection was removed: use one fixed bundled default, with only the on/off switch.
    LaunchedEffect(Unit) {
        prefs.edit()
            .remove("watermark_show_model")
            .remove("shutter_effect")
            .remove("shutter_sound_uri")
            .putString("shutter_sound_asset", "classic")
            .apply()
    }

    FujiPanel(title = "SETTINGS · MENU", breadcrumb = "TOOLBOX", modifier = Modifier.fillMaxSize(), onBack = onBack) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(Modifier.weight(1f).padding(end = 4.dp)) {
        UtilitySectionTitle("Viewfinder overlays")
        ToolToggle(
            stringResource(R.string.retro_lcd_texture_title),
            stringResource(R.string.retro_lcd_texture_description),
            "film",
            retroLcdEnabled
        ) {
            retroLcdEnabled = it
            prefs.edit().putBoolean("lcd_texture_overlay_enabled", it).apply()
        }
        UtilitySectionTitle("Pro HUD elements")
        ToolToggle("EV display", "Hiện hoặc ẩn thông số bù phơi sáng trong hàng Pro HUD.",
            "sliders", proHudShowEv) {
            proHudShowEv = it
            prefs.edit().putBoolean("pro_hud_show_ev", it).apply()
        }
        ToolToggle("Shutter display", "Hiện hoặc ẩn tốc độ màn trập trong hàng Pro HUD.",
            "sliders", proHudShowShutter) {
            proHudShowShutter = it
            prefs.edit().putBoolean("pro_hud_show_shutter", it).apply()
        }
        ToolToggle("ISO display", "Hiện hoặc ẩn độ nhạy ISO trong hàng Pro HUD.",
            "sliders", proHudShowIso) {
            proHudShowIso = it
            prefs.edit().putBoolean("pro_hud_show_iso", it).apply()
        }
        ToolToggle("Focus display", "Hiện hoặc ẩn trạng thái lấy nét trong hàng Pro HUD.",
            "sliders", proHudShowFocus) {
            proHudShowFocus = it
            prefs.edit().putBoolean("pro_hud_show_focus", it).apply()
        }
        ToolToggle("White balance display", "Hiện hoặc ẩn nhiệt độ màu / cân bằng trắng trong hàng Pro HUD.",
            "sliders", proHudShowWhiteBalance) {
            proHudShowWhiteBalance = it
            prefs.edit().putBoolean("pro_hud_show_white_balance", it).apply()
        }
        // Grid composition is fixed by camera mode: X-Pro 3 owns its 3x3 overlay,
        // while the standard camera viewfinder remains clean. No user grid controls here.
        LaunchedEffect(Unit) {
            prefs.edit()
                .remove("grid_overlay_mode")
                .remove("grid_overlay_color")
                .remove("grid_overlay_opacity")
                .putBoolean("viewfinder_grid_enabled", false)
                .apply()
        }
        ToolToggle("Histogram", "Live luminance histogram", "histogram", showHist, onShowHist)
        ToolToggle("RGB Histogram", "Biểu đồ phân bố kênh đỏ, lục và lam từ khung preview.", "histogram", rgbHistogramEnabled) {
            rgbHistogramEnabled = it
            prefs.edit().putBoolean("viewfinder_rgb_histogram_enabled", it).apply()
        }
        ToolToggle("Focus Peaking", "Highlight high-contrast focus edges", "sliders",
            focusPeaking, onFocusPeaking)
        ToolToggle("Smart Focus Tracking", "Ưu tiên khuôn mặt khi Camera2/HAL công bố face detection; tự đưa AF về vùng mặt.",
            "sliders", faceTrackingEnabled) {
            faceTrackingEnabled = it
            prefs.edit()
                .putBoolean("face_tracking_enabled", it)
                .putString("face_tracking_mode", if (it) "face_eye" else "off")
                .apply()
        }
        ToolToggle(
            "Animation Performance Mode",
            "Giảm trượt/scale khi máy nóng hoặc khi bật thủ công; Android tự kích hoạt khi nhiệt độ đạt mức trung bình.",
            "sliders",
            animationPerformanceMode,
            onAnimationPerformanceModeChanged
        )
        ToolToggle("Lens Correction", "Yêu cầu Camera2/HAL hiệu chỉnh méo hình, viền màu và tối góc bằng các chế độ công khai nếu ống kính hỗ trợ; không tự bịa dữ liệu lens profile.",
            "sliders", lensCorrectionEnabled) {
            lensCorrectionEnabled = it
            prefs.edit().putBoolean("lens_correction_enabled", it).apply()
        }
        ToolToggle("Zebra Warning", "Đánh dấu vùng sáng gần cháy sáng trên kính ngắm (không ảnh hưởng ảnh lưu).",
            "warning", zebraEnabled) {
            zebraEnabled = it
            prefs.edit().putBoolean("viewfinder_zebra_enabled", it).apply()
        }
        ToolToggle("Camera Level & Horizon", "Đo độ nghiêng bằng cảm biến thiết bị và hiển thị đường chân trời trong kính ngắm.",
            "sliders", levelEnabled) {
            levelEnabled = it
            prefs.edit().putBoolean("viewfinder_level_enabled", it).apply()
        }
        ToolToggle("HDR Bracketing", "Chụp 3 khung JPEG với EV thấp / chuẩn / cao nếu camera công bố dải phơi sáng.",
            "histogram", hdrBracketMode) {
            hdrBracketMode = it
            if (it) focusBracketMode = false
            prefs.edit()
                .putBoolean("hdr_bracketing_enabled", it)
                .putBoolean("focus_bracketing_enabled", if (it) false else focusBracketMode)
                .apply()
        }
        ToolToggle("Focus Bracketing", "Chụp 5 khoảng nét từ gần đến vô cực khi ống kính hỗ trợ lấy nét thủ công.",
            "sliders", focusBracketMode) {
            focusBracketMode = it
            if (it) hdrBracketMode = false
            prefs.edit()
                .putBoolean("focus_bracketing_enabled", it)
                .putBoolean("hdr_bracketing_enabled", if (it) false else hdrBracketMode)
                .apply()
        }
        UtilitySectionTitle("Camera Presets")
        Text("Lưu và nạp nhanh tỉ lệ, zoom, EV, bộ lọc, HDR, NightShotMode, RAW và cấu hình Luna Nova 1.",
            color = CamColors.Sub, fontSize = 11.sp,
            modifier = Modifier.padding(bottom = 8.dp))
        listOf("A", "B", "C").forEach { slot ->
            val savedName = presetStore.getString("$slot.name", "Trống") ?: "Trống"
            val savedAt = presetStore.getLong("$slot.saved_at", 0L)
            val timeLabel = if (savedAt > 0L) {
                java.text.SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()).format(java.util.Date(savedAt))
            } else "Chưa lưu"
            Row(
                Modifier.fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .shadow(5.dp, RoundedCornerShape(8.dp))
                    .clip(RoundedCornerShape(8.dp))
                    .background(Brush.verticalGradient(listOf(FujiDepthTokens.keyTop, FujiDepthTokens.keyBottom)))
                    .border(1.dp, FujiDepthTokens.highlight.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(Modifier.weight(1f)) {
                    Text("$savedName · $timeLabel", color = CamColors.TextColor,
                        fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
                FujiKey("LƯU", onClick = { saveCameraPreset(slot) }, modifier = Modifier.width(52.dp))
                FujiKey("NẠP", onClick = { loadCameraPreset(slot) }, enabled = presetStore.getBoolean("$slot.exists", false), modifier = Modifier.width(52.dp))
            }
        }
        // Read the revision so the slot labels refresh immediately after saving.
        if (presetUiRevision < 0) Text(" ", fontSize = 1.sp)
            }
                Column(Modifier.weight(1f).padding(start = 4.dp)) {
        Spacer(Modifier.height(12.dp))
        Column(
            Modifier.fillMaxWidth()
                .shadow(9.dp, RoundedCornerShape(12.dp))
                .clip(RoundedCornerShape(12.dp))
                .background(Brush.verticalGradient(listOf(FujiDepthTokens.keyTop, FujiDepthTokens.inset, FujiDepthTokens.bodyBottom)))
                .border(1.dp, FujiDepthTokens.highlight.copy(alpha = 0.78f), RoundedCornerShape(12.dp))
                .padding(12.dp)
        ) {
            UtilitySectionTitle("Film Simulation Customizer")
            Text("Điều chỉnh này được áp dụng giống nhau trong preview bộ lọc và ảnh JPEG sau chụp.",
                color = CamColors.Sub, fontSize = 11.sp,
                modifier = Modifier.padding(top = 4.dp, bottom = 10.dp))
            Column(Modifier.fillMaxWidth()) {
            Text("Highlight · ${String.format(Locale.US, "%+.2f", filmHighlight)}",
                color = CamColors.Sub, fontSize = 12.sp)
            FujiSliderCompat(filmHighlight, {
                filmHighlight = it
                prefs.edit().putFloat("film_custom_highlight", it).apply()
            }, valueRange = -1f..1f)
            Text("Shadow · ${String.format(Locale.US, "%+.2f", filmShadow)}",
                color = CamColors.Sub, fontSize = 12.sp)
            FujiSliderCompat(filmShadow, {
                filmShadow = it
                prefs.edit().putFloat("film_custom_shadow", it).apply()
            }, valueRange = -1f..1f)
            Text("Color Chrome · ${String.format(Locale.US, "%.2f", filmColorChrome)}",
                color = CamColors.Sub, fontSize = 12.sp)
            FujiSliderCompat(filmColorChrome, {
                filmColorChrome = it
                prefs.edit().putFloat("film_custom_color_chrome", it).apply()
            }, valueRange = 0f..1f)
            Text("${localizedUiText(context, "Sharpness")} · ${String.format(Locale.US, "%.2f", filmSharpness)}",
                color = CamColors.Sub, fontSize = 12.sp)
            FujiSliderCompat(filmSharpness, {
                filmSharpness = it
                prefs.edit().putFloat("film_custom_sharpness", it).apply()
            }, valueRange = 0f..1f)
            Text("${localizedUiText(context, "Noise reduction")} · ${String.format(Locale.US, "%.2f", filmNoiseReduction)}",
                color = CamColors.Sub, fontSize = 12.sp)
            FujiSliderCompat(filmNoiseReduction, {
                filmNoiseReduction = it
                prefs.edit().putFloat("film_custom_noise_reduction", it).apply()
            }, valueRange = 0f..1f)
            Text("${localizedUiText(context, "Grain")} · ${localizedUiText(context, when {
                filmGrain < 0.15f -> "Off"
                filmGrain < 0.6f -> "Weak"
                else -> "Strong"
            })}",
                color = CamColors.Sub, fontSize = 12.sp)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(
                    "Off" to 0f,
                    "Weak" to 0.35f,
                    "Strong" to 0.75f
                ).forEach { (label, value) ->
                    Chip(
                        localizedUiText(context, label),
                        kotlin.math.abs(filmGrain - value) < 0.08f,
                        {
                            filmGrain = value
                            prefs.edit().putFloat("film_custom_grain", value).apply()
                        },
                        Modifier.weight(1f)
                    )
                }
            }
            Text("Color Temperature · ${String.format(Locale.US, "%+.2f", filmTemperature)}",
                color = CamColors.Sub, fontSize = 12.sp)
            FujiSliderCompat(filmTemperature, {
                filmTemperature = it
                prefs.edit().putFloat("film_custom_temperature", it).apply()
            }, valueRange = -1f..1f)
            Text("Color Tone · ${String.format(Locale.US, "%+.2f", filmTone)}  (Green ↔ Magenta)", color = CamColors.Sub, fontSize = 12.sp)
            FujiSliderCompat(filmTone, {
                filmTone = it
                prefs.edit().putFloat("film_custom_tone", it).apply()
            }, valueRange = -1f..1f)
            Text("Saturation · ${String.format(Locale.US, "%.2f", filmSaturation)}",
                color = CamColors.Sub, fontSize = 12.sp)
            FujiSliderCompat(filmSaturation, {
                filmSaturation = it
                prefs.edit().putFloat("film_custom_saturation", it).apply()
            }, valueRange = 0.5f..1.5f)
            FujiKey("RESET RECIPE", onClick = {
                filmHighlight = 0f
                filmShadow = 0f
                filmColorChrome = 0f
                filmSharpness = 0f
                filmNoiseReduction = 0f
                filmGrain = 0f
                filmTemperature = 0f
                filmTone = 0f
                filmSaturation = 1f
                prefs.edit()
                    .putFloat("film_custom_highlight", 0f)
                    .putFloat("film_custom_shadow", 0f)
                    .putFloat("film_custom_color_chrome", 0f)
                    .putFloat("film_custom_sharpness", 0f)
                    .putFloat("film_custom_noise_reduction", 0f)
                    .putFloat("film_custom_grain", 0f)
                    .putFloat("film_custom_temperature", 0f)
                    .putFloat("film_custom_tone", 0f)
                    .putFloat("film_custom_saturation", 1f)
                    .apply()
            }, modifier = Modifier.fillMaxWidth())
            }
            UtilitySectionTitle("Saved Film Recipes")
            listOf("A", "B", "C").forEach { slot ->
                val savedAt = filmRecipeStore.getLong("$slot.saved_at", 0L)
                val savedLabel = if (filmRecipeStore.getBoolean("$slot.exists", false)) {
                    java.text.SimpleDateFormat("dd/MM HH:mm", Locale.getDefault())
                        .format(java.util.Date(savedAt))
                } else "Trống"
                Row(
                    Modifier.fillMaxWidth()
                        .padding(vertical = 3.dp)
                        .shadow(4.dp, RoundedCornerShape(8.dp))
                        .clip(RoundedCornerShape(8.dp))
                        .background(Brush.verticalGradient(listOf(FujiDepthTokens.keyTop, FujiDepthTokens.keyBottom)))
                        .border(1.dp, FujiDepthTokens.highlight.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Recipe $slot · $savedLabel", color = CamColors.Sub,
                        fontSize = 11.sp, modifier = Modifier.weight(1f))
                    FujiKey("LƯU", onClick = { saveFilmRecipe(slot) }, modifier = Modifier.width(52.dp))
                    FujiKey("NẠP", onClick = { loadFilmRecipe(slot) }, enabled = filmRecipeStore.getBoolean("$slot.exists", false), modifier = Modifier.width(52.dp))
                }
            }
        }
        UtilitySectionTitle(localizedUiText(context, "Shutter sound"))
        ToolToggle("Âm thanh màn trập", "Bật/tắt âm thanh chụp mặc định.",
            "sliders", shutterSound) {
            shutterSound = it
            prefs.edit().putBoolean("shutter_sound_enabled", it).apply()
        }

            }
        }
        }
    }
}


internal val watermarkStudioLayouts = listOf(
    "bar" to "BAR",
    "caption" to "CAPTION",
    "gallery" to "GALLERY",
    "black" to "BLACK",
    "dot_light" to "DOT LIGHT",
    "dot_dark" to "DOT DARK",
    "split" to "SPLIT",
    "palette" to "PALETTE"
)

private data class WatermarkLayoutResource(val id: String, val title: Int, val description: Int)

private val watermarkStudioLayoutResources = listOf(
    WatermarkLayoutResource("bar", R.string.watermark_layout_bar, R.string.watermark_layout_bar_description),
    WatermarkLayoutResource("caption", R.string.watermark_layout_caption, R.string.watermark_layout_caption_description),
    WatermarkLayoutResource("gallery", R.string.watermark_layout_gallery, R.string.watermark_layout_gallery_description),
    WatermarkLayoutResource("black", R.string.watermark_layout_black, R.string.watermark_layout_black_description),
    WatermarkLayoutResource("dot_light", R.string.watermark_layout_dot_light, R.string.watermark_layout_dot_light_description),
    WatermarkLayoutResource("dot_dark", R.string.watermark_layout_dot_dark, R.string.watermark_layout_dot_dark_description),
    WatermarkLayoutResource("split", R.string.watermark_layout_split, R.string.watermark_layout_split_description),
    WatermarkLayoutResource("palette", R.string.watermark_layout_palette, R.string.watermark_layout_palette_description)
)

/**
 * The studio preview uses the production applyCameraWatermark() renderer on a
 * temporary MediaStore copy of the latest app photo. The source photo is never
 * modified; the temporary row is deleted after the preview bitmap has been decoded.
 */
private suspend fun renderWatermarkStudioPreview(context: Context): ImageBitmap? = withContext(Dispatchers.IO) {
    val resolver = context.contentResolver
    val sourceUri = runCatching {
        resolver.query(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            arrayOf(MediaStore.Images.Media._ID),
            "${MediaStore.Images.Media.RELATIVE_PATH} LIKE ? AND ${MediaStore.Images.Media.MIME_TYPE} = ? AND ${MediaStore.Images.Media.RELATIVE_PATH} NOT LIKE ?",
            arrayOf(
                "Pictures/FujifilmMode/%",
                "image/jpeg",
                "Pictures/FujifilmMode/.WatermarkStudio/%"
            ),
            "${MediaStore.Images.Media.DATE_ADDED} DESC"
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                ContentUris.withAppendedId(
                    MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                    cursor.getLong(0)
                )
            } else null
        }
    }.getOrNull() ?: return@withContext null

    val previewUri = runCatching {
        resolver.insert(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, ".wmstudio_preview_${UUID.randomUUID()}.jpg")
                put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/FujifilmMode/.WatermarkStudio/")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
        )
    }.getOrNull() ?: return@withContext null

    try {
        val copied = runCatching {
            resolver.openInputStream(sourceUri)?.use { input ->
// JPEG_INTERMEDIATE_ALLOWLIST: normalization, Watermark Studio preview, or original backup intermediate; camera final export is ImageSink.
                resolver.openOutputStream(previewUri, "wt")?.use { output ->
                    input.copyTo(output)
                    true
                } ?: false
            } ?: false
        }.getOrDefault(false)
        if (!copied) return@withContext null

        val prefs = context.getSharedPreferences("fujifilm_settings", Context.MODE_PRIVATE)
        if (WatermarkPreferences.isEnabled(prefs)) {
            applyCameraWatermark(context, previewUri, "", "", "", "", preservePhotoAspectRatio = true)
        }
        resolver.update(
            previewUri,
            ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) },
            null,
            null
        )
        decodeUprightBitmap(context, previewUri, maxDimension = 1600)?.asImageBitmap()
    } catch (failure: Throwable) {
        android.util.Log.w("FUJI_WATERMARK_STUDIO", "Could not render temporary watermark preview", failure)
        null
    } finally {
        runCatching { resolver.delete(previewUri, null, null) }
    }
}

@Composable
fun WatermarkStudioScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("fujifilm_settings", Context.MODE_PRIVATE) }
    var layout by remember {
        mutableStateOf(
            WatermarkLayoutType.preferenceValue(
                WatermarkLayoutType.fromPreference(prefs.getString("watermark_template", "modern"))
            )
        )
    }
    var appearance by remember {
        val legacyInvert = prefs.getBoolean("watermark_invert", false)
        val mappingEnabled = prefs.getBoolean("watermark_appearance_mapping_v1", false)
        val storedStyle = prefs.getString("watermark_style", null)
        val initial = if (mappingEnabled) {
            storedStyle?.takeIf { it in setOf("White", "Black", "Auto", "LiquidGlass") }
                ?: if (legacyInvert) "Black" else "White"
        } else if (legacyInvert) {
            "Black"
        } else {
            "White"
        }
        mutableStateOf(initial)
    }
    var logoSize by remember {
        mutableStateOf(prefs.getString("watermark_logo_size", "M")?.takeIf { it in setOf("S", "M", "L") } ?: "M")
    }
    var showDate by remember { mutableStateOf(prefs.getBoolean("watermark_show_time", true)) }
    var showSpecs by remember { mutableStateOf(prefs.getBoolean("watermark_show_specs", true)) }
    var showLocation by remember { mutableStateOf(prefs.getBoolean("watermark_show_location", true)) }
    var showCameraName by remember { mutableStateOf(prefs.getBoolean("watermark_show_camera_name", true)) }
    var showLens by remember { mutableStateOf(prefs.getBoolean("watermark_show_lens", true)) }
    var showFocal by remember { mutableStateOf(prefs.getBoolean("watermark_show_focal", true)) }
    var showAperture by remember { mutableStateOf(prefs.getBoolean("watermark_show_aperture", true)) }
    var showShutter by remember { mutableStateOf(prefs.getBoolean("watermark_show_shutter", true)) }
    var showIso by remember { mutableStateOf(prefs.getBoolean("watermark_show_iso", true)) }
    var showEv by remember { mutableStateOf(prefs.getBoolean("watermark_show_ev", true)) }
    var showFilter by remember { mutableStateOf(prefs.getBoolean("watermark_show_filter", false)) }
    var showNightLabel by remember { mutableStateOf(prefs.getBoolean("watermark_show_night", true)) }
    var showCopyright by remember { mutableStateOf(prefs.getBoolean("watermark_show_copyright", false)) }
    var showMegapixels by remember { mutableStateOf(prefs.getBoolean("watermark_show_megapixels", true)) }
    var watermarkEnabled by remember { mutableStateOf(WatermarkPreferences.isEnabled(prefs)) }
    var customModel by remember { mutableStateOf(prefs.getString("watermark_custom_model", "") ?: "") }
    var customLocation by remember { mutableStateOf(prefs.getString("watermark_custom_location", "") ?: "") }
    var customCopyright by remember { mutableStateOf(prefs.getString("watermark_custom_copyright", "") ?: "") }
    var preview by remember { mutableStateOf<ImageBitmap?>(null) }
    var previewLoading by remember { mutableStateOf(false) }
    var previewRevision by remember { mutableStateOf(0) }
    LaunchedEffect(
        layout, appearance, logoSize, showDate, showSpecs, showLocation, showCameraName,
        showLens, showFocal, showAperture, showShutter, showIso, showEv, showFilter,
        showNightLabel, showCopyright, showMegapixels, watermarkEnabled, customModel,
        customLocation, customCopyright, previewRevision
    ) {
        prefs.edit()
            .putString("watermark_template", layout)
            .putString("watermark_style", appearance)
            .putBoolean(
                "watermark_invert",
                watermarkAppearanceInvert(appearance, prefs.getBoolean("watermark_invert", false))
            )
            .putBoolean("watermark_appearance_mapping_v1", true)
            .putString("watermark_logo_size", logoSize)
            .putBoolean("watermark_show_time", showDate)
            .putBoolean("watermark_show_specs", showSpecs)
            .putBoolean("watermark_show_location", showLocation)
            .putBoolean("watermark_show_camera_name", showCameraName)
            .putBoolean("watermark_show_lens", showLens)
            .putBoolean("watermark_show_focal", showFocal)
            .putBoolean("watermark_show_aperture", showAperture)
            .putBoolean("watermark_show_shutter", showShutter)
            .putBoolean("watermark_show_iso", showIso)
            .putBoolean("watermark_show_ev", showEv)
            .putBoolean("watermark_show_filter", showFilter)
            .putBoolean("watermark_show_night", showNightLabel)
            .putBoolean("watermark_show_copyright", showCopyright)
            .putBoolean("watermark_show_megapixels", showMegapixels)
            .putBoolean("watermark_enabled", watermarkEnabled)
            .putString("watermark_custom_model", customModel.trim())
            .putString("watermark_custom_location", customLocation.trim())
            .putString("watermark_custom_copyright", customCopyright.trim())
            .apply()
        previewLoading = true
        try {
            delay(220L)
            preview = renderWatermarkStudioPreview(context)
        } finally {
            previewLoading = false
        }
    }

    FujiPanel(title = stringResource(R.string.watermark_studio_title), modifier = Modifier.fillMaxSize(), onBack = onBack) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            UtilitySectionTitle(stringResource(R.string.watermark_studio_preview))
            Box(
                Modifier.fillMaxWidth()
                    .heightIn(min = 170.dp, max = 300.dp)
                    .shadow(10.dp, RoundedCornerShape(12.dp))
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(FujiDepthTokens.keyTop, FujiDepthTokens.inset, Color(0xFF070809))
                        )
                    )
                    .border(1.dp, FujiDepthTokens.highlight, RoundedCornerShape(12.dp))
                    .padding(5.dp),
                contentAlignment = Alignment.Center
            ) {
                Crossfade(
                    targetState = preview,
                    animationSpec = tween(durationMillis = 250),
                    label = "Watermark Studio preview"
                ) { image ->
                    if (image != null) {
                        Image(
                            image,
                            stringResource(R.string.watermark_studio_preview_content_description),
                            Modifier.fillMaxWidth().heightIn(min = 160.dp, max = 285.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .border(1.dp, FujiDepthTokens.highlight.copy(alpha = 0.8f), RoundedCornerShape(8.dp)),
                            contentScale = ContentScale.Fit
                        )
                    } else {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            FujiIconGlyph("image", Modifier.size(34.dp), FujiSkin.lcdGreen)
                            Text(
                                stringResource(R.string.watermark_studio_no_photo),
                                color = Color.White,
                                fontSize = 10.sp
                            )
                        }
                    }
                }
                if (previewLoading) {
                    Text(stringResource(R.string.watermark_studio_rendering), color = FujiSkin.orange, fontSize = 9.sp,
                        modifier = Modifier.align(Alignment.TopEnd).padding(8.dp))
                }
            }
            Text(
                stringResource(R.string.watermark_studio_preview_note),
                color = Color(0xFF8FA3A0), fontSize = 9.sp, lineHeight = 12.sp
            )
            AnimatedVisibility(
                visible = showLocation,
                enter = fadeIn(animationSpec = tween(250)),
                exit = fadeOut(animationSpec = tween(250))
            ) {
                Text(
                    stringResource(R.string.watermark_studio_location_auto_note),
                    color = CamColors.Sub,
                    fontSize = 9.sp
                )
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                FujiKey(stringResource(R.string.watermark_studio_refresh), onClick = { previewRevision++ }, modifier = Modifier.weight(1f))
                FujiKey(stringResource(R.string.watermark_studio_shuffle), onClick = {
                    val alternatives = watermarkStudioLayouts.map { it.first }.filter { it != layout }
                    layout = alternatives.random()
                }, modifier = Modifier.weight(1f))
                FujiKey(stringResource(R.string.watermark_studio_apply), onClick = {
                    watermarkEnabled = true
                    prefs.edit()
                        .putString("watermark_template", layout)
                        .putString("watermark_style", appearance)
                        .putBoolean(
                            "watermark_invert",
                            watermarkAppearanceInvert(appearance, prefs.getBoolean("watermark_invert", false))
                        )
                        .putBoolean("watermark_appearance_mapping_v1", true)
                        .putString("watermark_logo_size", logoSize)
                        .putBoolean("watermark_show_time", showDate)
                        .putBoolean("watermark_show_specs", showSpecs)
                        .putBoolean("watermark_show_location", showLocation)
                        .putBoolean("watermark_show_camera_name", showCameraName)
                        .putBoolean("watermark_show_lens", showLens)
                        .putBoolean("watermark_show_focal", showFocal)
                        .putBoolean("watermark_show_aperture", showAperture)
                        .putBoolean("watermark_show_shutter", showShutter)
                        .putBoolean("watermark_show_iso", showIso)
                        .putBoolean("watermark_show_ev", showEv)
                        .putBoolean("watermark_show_filter", showFilter)
                        .putBoolean("watermark_show_night", showNightLabel)
                        .putBoolean("watermark_show_copyright", showCopyright)
                        .putBoolean("watermark_show_megapixels", showMegapixels)
                        .putBoolean("watermark_enabled", true)
                        .putString("watermark_custom_model", customModel.trim())
                        .putString("watermark_custom_location", customLocation.trim())
                        .putString("watermark_custom_copyright", customCopyright.trim())
                        .apply()
                    onBack()
                }, modifier = Modifier.weight(1f))
            }
            UtilitySectionTitle(stringResource(R.string.watermark_studio_layouts))
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                watermarkStudioLayoutResources.forEach { item ->
                    FujiChip(
                        stringResource(item.title),
                        layout == item.id,
                        { layout = item.id }
                    )
                }
            }
            UtilitySectionTitle(stringResource(R.string.watermark_studio_appearance))
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(
                    "White" to stringResource(R.string.watermark_studio_light),
                    "Black" to stringResource(R.string.watermark_studio_dark),
                    "Auto" to stringResource(R.string.watermark_studio_auto),
                    "LiquidGlass" to stringResource(R.string.watermark_studio_glass)
                ).forEach { (value, label) ->
                    FujiChip(label, appearance == value, { appearance = value })
                }
            }
            UtilitySectionTitle(stringResource(R.string.watermark_studio_logo_size))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("S", "M", "L").forEach { value ->
                    FujiChip(value, logoSize == value, { logoSize = value })
                }
            }
            UtilitySectionTitle(stringResource(R.string.watermark_studio_fields))
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FujiChip(stringResource(R.string.watermark_field_camera_name), showCameraName, { showCameraName = !showCameraName })
                FujiChip(stringResource(R.string.watermark_field_lens), showLens, { showLens = !showLens })
                FujiChip(stringResource(R.string.watermark_field_focal), showFocal, { showFocal = !showFocal })
                FujiChip(stringResource(R.string.watermark_field_aperture), showAperture, { showAperture = !showAperture })
                FujiChip(stringResource(R.string.watermark_field_shutter), showShutter, { showShutter = !showShutter })
                FujiChip(stringResource(R.string.watermark_field_iso), showIso, { showIso = !showIso })
                FujiChip(stringResource(R.string.watermark_field_ev), showEv, { showEv = !showEv })
            }
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FujiChip(stringResource(if (showDate) R.string.watermark_studio_date_on else R.string.watermark_studio_date_off), showDate, { showDate = !showDate })
                FujiChip(stringResource(if (showLocation) R.string.watermark_studio_location_on else R.string.watermark_studio_location_off), showLocation, { showLocation = !showLocation })
                FujiChip(stringResource(R.string.watermark_field_filter), showFilter, { showFilter = !showFilter })
                FujiChip(stringResource(R.string.watermark_field_night), showNightLabel, { showNightLabel = !showNightLabel })
                FujiChip(stringResource(R.string.watermark_field_copyright), showCopyright, { showCopyright = !showCopyright })
                FujiChip(stringResource(R.string.watermark_field_megapixels), showMegapixels, { showMegapixels = !showMegapixels })
                FujiChip(stringResource(if (showSpecs) R.string.watermark_studio_exif_on else R.string.watermark_studio_exif_off), showSpecs, { showSpecs = !showSpecs })
            }
            AnimatedVisibility(
                visible = showCameraName,
                enter = fadeIn(animationSpec = tween(250)),
                exit = fadeOut(animationSpec = tween(250))
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(stringResource(R.string.watermark_studio_device_name), color = FujiSkin.lcdGreen, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    FujiSearchField(
                        value = customModel,
                        onValueChange = { customModel = it },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = stringResource(R.string.watermark_studio_model_placeholder)
                    )
                }
            }
            AnimatedVisibility(
                visible = showCopyright,
                enter = fadeIn(animationSpec = tween(250)),
                exit = fadeOut(animationSpec = tween(250))
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(stringResource(R.string.watermark_field_copyright), color = FujiSkin.lcdGreen, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    FujiSearchField(
                        value = customCopyright,
                        onValueChange = { customCopyright = it },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = stringResource(R.string.watermark_studio_copyright_placeholder)
                    )
                }
            }
            Text(stringResource(R.string.watermark_studio_location), color = FujiSkin.lcdGreen, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            AnimatedVisibility(
                visible = showLocation,
                enter = fadeIn(animationSpec = tween(250)),
                exit = fadeOut(animationSpec = tween(250))
            ) {
                FujiSearchField(
                    value = customLocation,
                    onValueChange = { customLocation = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = stringResource(R.string.watermark_studio_location_placeholder)
                )
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FujiChip(stringResource(R.string.watermark_studio_enabled), watermarkEnabled, { watermarkEnabled = true })
                FujiChip(stringResource(R.string.watermark_studio_disabled), !watermarkEnabled, { watermarkEnabled = false })
            }
            Text(
                stringResource(R.string.watermark_studio_output_note),
                color = CamColors.Sub, fontSize = 9.sp
            )
        }
    }
}


@Composable
private fun UtilitySectionTitle(title: String) {
    Row(
        Modifier.fillMaxWidth().padding(top = 5.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Box(Modifier.width(3.dp).height(13.dp).clip(RoundedCornerShape(2.dp)).background(FujiSkin.orange))
        Text(
            title.uppercase(),
            color = Color(0xFFEAF2F1),
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.55.sp,
            maxLines = 1,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
        )
        Spacer(Modifier.weight(1f))
        Box(Modifier.width(34.dp).height(1.dp).background(Brush.horizontalGradient(listOf(FujiDepthTokens.highlight, Color.Transparent))))
    }
}

private val cameraWatermarkBrands = listOf(
    "fujifilm" to "Fujifilm",
    "sony" to "Sony",
    "nikon" to "Nikon",
    "canon" to "Canon",
    "leica" to "Leica",
    "panasonic" to "LUMIX",
    "ricoh" to "RICOH",
    "hasselblad" to "Hasselblad",
    "kodak" to "Kodak",
    "zeiss" to "ZEISS",
    "gopro" to "GoPro",
    "dji" to "DJI",
    "insta360" to "Insta360"
)

private fun cameraWatermarkBrandTitle(brand: String): String = when (brand.lowercase()) {
    "sony" -> "SONY"
    "nikon" -> "NIKON"
    "canon" -> "Canon"
    "leica" -> "LEICA"
    "panasonic" -> "LUMIX"
    "ricoh" -> "RICOH"
    "hasselblad" -> "HASSELBLAD"
    "kodak" -> "KODAK"
    "zeiss" -> "ZEISS"
    "gopro" -> "GoPro"
    "dji" -> "DJI"
    "insta360" -> "Insta360"
    else -> "FUJIFILM"
}

private fun cameraWatermarkBrandAccent(brand: String): Int = when (brand.lowercase()) {
    "sony" -> AndroidColor.rgb(65, 78, 91)
    "nikon" -> AndroidColor.rgb(255, 210, 0)
    "canon" -> AndroidColor.rgb(205, 0, 34)
    "leica" -> AndroidColor.rgb(220, 20, 35)
    "panasonic" -> AndroidColor.rgb(0, 66, 125)
    "ricoh" -> AndroidColor.rgb(218, 25, 35)
    "hasselblad" -> AndroidColor.rgb(137, 105, 45)
    "kodak" -> AndroidColor.rgb(205, 26, 34)
    "zeiss" -> AndroidColor.rgb(0, 128, 184)
    "gopro" -> AndroidColor.rgb(0, 174, 239)
    "dji" -> AndroidColor.rgb(46, 54, 62)
    "insta360" -> AndroidColor.rgb(35, 174, 145)
    else -> AndroidColor.rgb(0, 91, 145)
}

private fun cameraWatermarkBrandLogoResource(brand: String, light: Boolean = false): Int? = when (brand.lowercase()) {
    "sony" -> R.drawable.sony_wordmark
    "nikon" -> R.drawable.nikon_wordmark
    "canon" -> R.drawable.canon_wordmark
    "fujifilm" -> if (light) R.drawable.fujifilm_logo_white else R.drawable.fujifilm_logo
    "gopro" -> if (light) R.drawable.gopro_wordmark_white else R.drawable.gopro_wordmark
    "hasselblad" -> R.drawable.hasselblad_wordmark
    "insta360" -> R.drawable.insta360_wordmark
    "kodak" -> R.drawable.kodak_wordmark
    "panasonic", "lumix" -> R.drawable.lumix_wordmark
    "zeiss" -> R.drawable.zeiss_wordmark
    "dji" -> R.drawable.dji_wordmark
    else -> null
}

private fun cameraWatermarkExampleModel(brand: String): String = when (brand.lowercase()) {
    "sony" -> "ILCE-7M4"
    "nikon" -> "Z8"
    "canon" -> "EOS R5"
    "leica" -> "M11"
    "panasonic" -> "LUMIX S5II"
    "ricoh" -> "GR III"
    "hasselblad" -> "X2D 100C"
    "kodak" -> "PIXPRO"
    "zeiss" -> "ZX1"
    "gopro" -> "HERO"
    "dji" -> "Osmo"
    "insta360" -> "X4"
    else -> "X-T5"
}

@Composable
private fun WatermarkBrandMark(
    brand: String,
    frameStyle: String = "White",
    modifier: Modifier = Modifier,
    fallbackColor: Color = Color.Unspecified
) {
    val logoResource = cameraWatermarkBrandLogoResource(brand, frameStyle == "Black")
    if (brand.equals("fujifilm", ignoreCase = true)) {
        // Fujifilm's dedicated signature is an aperture symbol, never a
        // FUJIFILM wordmark. Keep the glyph proportional in both 4:3/3:4 previews.
        ComposeCanvas(modifier) {
            val tint = if (frameStyle == "Black") Color.White else Color(0xFF202124)
            val markHeight = size.height.coerceAtLeast(1f)
            val centerX = markHeight * 0.48f
            val centerY = size.height * 0.5f
            val radius = markHeight * 0.38f
            drawCircle(tint, radius, Offset(centerX, centerY), style = Stroke(markHeight * 0.055f))
            for (index in 0 until 6) {
                val angle = Math.toRadians(index * 60.0)
                val inner = radius * 0.10f
                val outer = radius * 0.78f
                drawLine(
                    tint,
                    Offset(
                        centerX + kotlin.math.cos(angle).toFloat() * inner,
                        centerY + kotlin.math.sin(angle).toFloat() * inner
                    ),
                    Offset(
                        centerX + kotlin.math.cos(angle).toFloat() * outer,
                        centerY + kotlin.math.sin(angle).toFloat() * outer
                    ),
                    strokeWidth = markHeight * 0.045f
                )
            }
            drawCircle(tint, markHeight * 0.07f, Offset(centerX, centerY))
            val lineStart = markHeight * 1.10f
            val lineEnd = size.width - markHeight * 0.10f
            val gap = markHeight * 0.22f
            if (lineEnd > lineStart) {
                drawLine(tint, Offset(lineStart, centerY - gap), Offset(lineEnd, centerY - gap), markHeight * 0.05f)
                drawLine(tint, Offset(lineStart, centerY), Offset(lineEnd - markHeight * 0.18f, centerY), markHeight * 0.05f)
                drawLine(tint, Offset(lineStart, centerY + gap), Offset(lineEnd - markHeight * 0.36f, centerY + gap), markHeight * 0.05f)
            }
        }
    } else if (logoResource != null) {
        Image(
            painter = painterResource(id = logoResource),
            contentDescription = "${cameraWatermarkBrandTitle(brand)} watermark wordmark",
            modifier = modifier,
            contentScale = ContentScale.Fit
        )
    } else {
        Box(modifier, contentAlignment = Alignment.Center) {
            Text(
                text = cameraWatermarkBrandTitle(brand),
                color = if (fallbackColor == Color.Unspecified) Color(cameraWatermarkBrandAccent(brand)) else fallbackColor,
                fontSize = 8.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun WatermarkTemplateCard(
    id: String,
    title: String,
    subtitle: String,
    brand: String,
    frameStyle: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val previewModel = cameraWatermarkExampleModel(brand)
    val brandAccent = Color(cameraWatermarkBrandAccent(brand))
    Column(
        modifier.background(if (selected) Color(0xFF25312F) else FujiSkin.lcd)
            .border(width = if (selected) 1.5.dp else 0.7.dp, color = if (selected) FujiSkin.orange else Color(0xFF344247))
            .animaTClickable(onClick = onClick)
            .padding(7.dp)
    ) {
        Box(
            Modifier.fillMaxWidth().height(88.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFF475550))
        ) {
            val panelColor = when (id) {
                "dark", "film" -> Color(0xFF121416)
                "vintage" -> Color(0xFFECE3CF)
                "polaroid" -> Color(0xFFFAF9F5)
                "gallery" -> Color(0xFFF3F1EC)
                "frosted" -> Color.White.copy(alpha = 0.24f)
                else -> when (frameStyle) {
                    "White" -> Color.White
                    "Black" -> Color.Black
                    "LiquidGlass" -> Color.White.copy(alpha = 0.20f)
                    else -> Color.Transparent
                }
            }
            val textColor = when (id) {
                "dark", "film" -> Color.White
                "vintage" -> Color(0xFF4B3A29)
                "polaroid", "gallery" -> Color(0xFF222222)
                else -> if (frameStyle == "White") Color.Black else Color.White
            }
            val frameColor = when (frameStyle) {
                "Black" -> Color.Black
                "Transparent" -> Color.Transparent
                else -> Color.White
            }
            ComposeCanvas(Modifier.fillMaxSize()) {
                drawRect(Color(0xFF697A70))
                drawCircle(Color(0xFFFFD8A0), size.minDimension * 0.13f,
                    Offset(size.width * 0.76f, size.height * 0.28f))
                drawLine(Color(0xFF526A59), Offset(0f, size.height * 0.64f),
                    Offset(size.width, size.height * 0.52f), strokeWidth = size.height * 0.25f)
                drawLine(Color(0xFF31483E), Offset(0f, size.height * 0.82f),
                    Offset(size.width, size.height * 0.72f), strokeWidth = size.height * 0.32f)
            }
            if (id == "minimal") {
                Text(
                    "$previewModel · 35mm · F2.8 · 1/250s · ISO 100",
                    color = textColor, fontSize = 6.sp, maxLines = 1,
                    modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                        .padding(5.dp).background(panelColor, RoundedCornerShape(4.dp))
                        .padding(horizontal = 6.dp, vertical = 7.dp)
                )
            } else if (id == "simple") {
                Column(
                    Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(5.dp)
                        .background(panelColor, RoundedCornerShape(5.dp)).padding(5.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    WatermarkBrandMark(
                        brand = brand,
                        frameStyle = frameStyle,
                        modifier = Modifier.width(58.dp).height(12.dp),
                        fallbackColor = brandAccent
                    )
                    Text("$previewModel", color = textColor, fontSize = 6.sp,
                        fontWeight = FontWeight.SemiBold, maxLines = 1)
                }
            } else if (id == "datestamp") {
                Text(
                    "24 11 17",
                    color = Color(0xFFFF9637), fontSize = 8.sp,
                    fontWeight = FontWeight.Bold, maxLines = 1,
                    modifier = Modifier.align(Alignment.BottomEnd).padding(6.dp)
                        .background(Color.Black.copy(alpha = 0.25f), RoundedCornerShape(3.dp))
                        .padding(horizontal = 5.dp, vertical = 3.dp)
                )
            } else if (id == "micro") {
                Text(
                    "$previewModel · 35mm F2.8 · 1/250s · ISO 100",
                    color = textColor, fontSize = 5.3.sp, maxLines = 1,
                    modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(5.dp)
                        .background(panelColor, RoundedCornerShape(3.dp))
                        .padding(horizontal = 5.dp, vertical = 4.dp)
                )
            } else {
                Row(
                    Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(5.dp)
                        .background(panelColor, RoundedCornerShape(5.dp))
                        .padding(horizontal = 7.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(Modifier.weight(0.56f), verticalAlignment = Alignment.CenterVertically) {
                        WatermarkBrandMark(
                            brand = brand,
                            frameStyle = frameStyle,
                            modifier = Modifier.weight(0.38f).height(15.dp).padding(2.dp),
                            fallbackColor = brandAccent
                        )
                        Column(
                            Modifier.weight(0.62f).padding(start = 3.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(previewModel, color = textColor,
                                fontSize = 5.9.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                            Text("FE 24–70mm", color = textColor.copy(alpha = 0.82f),
                                fontSize = 5.4.sp, maxLines = 1)
                        }
                    }
                    Box(
                        Modifier.padding(horizontal = 4.dp).width(1.dp).height(28.dp)
                            .background(brandAccent.copy(alpha = if (frameStyle == "Transparent") 0.95f else 0.72f))
                    )
                    Column(Modifier.weight(0.44f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("35mm · F2.8 · 1/250s · ISO 100", color = textColor,
                            fontSize = 5.7.sp, fontWeight = FontWeight.Medium, maxLines = 1)
                        Text("2026.11.17", color = textColor.copy(alpha = 0.82f),
                            fontSize = 5.5.sp, maxLines = 1)
                    }
                }
            }
        }
        Text(title, color = if (selected) FujiSkin.orange else Color.White,
            fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(top = 6.dp))
        Text(subtitle, color = CamColors.Sub, fontSize = 9.sp,
            modifier = Modifier.padding(top = 1.dp))
    }
}

/**
 * Reads the legacy MediaStore rotation only as a fallback when JPEG EXIF is neutral.
 * CameraX writes the authoritative EXIF orientation; never apply both rotations.
 */
private fun readMediaStoreRotation(context: Context, uri: Uri): Int {
    return runCatching {
        context.contentResolver.query(
            uri, arrayOf(MediaStore.Images.Media.ORIENTATION), null, null, null
        )?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getInt(0) else 0
        } ?: 0
    }.getOrDefault(0).let { ((it % 360) + 360) % 360 }
}

private fun readExifOrientation(context: Context, uri: Uri): Int {
    return runCatching {
        context.contentResolver.openFileDescriptor(uri, "r")?.use { descriptor ->
            ExifInterface(descriptor.fileDescriptor).getAttributeInt(
                ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL
            )
        }
    }.getOrNull() ?: ExifInterface.ORIENTATION_NORMAL
}

/**
 * Returns the authoritative pixel-orientation transform. Some camera HALs leave JPEG EXIF
 * neutral and publish the rotation through MediaStore instead; treat both sources identically.
 */
private fun readEffectiveImageOrientation(context: Context, uri: Uri): Int {
    val exif = readExifOrientation(context, uri)
    if (exif != ExifInterface.ORIENTATION_NORMAL && exif != ExifInterface.ORIENTATION_UNDEFINED) {
        return exif
    }
    return when (readMediaStoreRotation(context, uri)) {
        90 -> ExifInterface.ORIENTATION_ROTATE_90
        180 -> ExifInterface.ORIENTATION_ROTATE_180
        270 -> ExifInterface.ORIENTATION_ROTATE_270
        else -> ExifInterface.ORIENTATION_NORMAL
    }
}

/**
 * Decodes a JPEG with orientation applied to pixels. The output dimensions and pixels
 * therefore agree, independent of the viewer or MediaStore thumbnail implementation.
 */
fun decodeUprightBitmap(context: Context, uri: Uri, maxDimension: Int = 0): Bitmap? {
    val orientation = readEffectiveImageOrientation(context, uri)

    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    context.contentResolver.openInputStream(uri)?.use { input ->
        BitmapFactory.decodeStream(input, null, bounds)
    }
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    var sampleSize = 1
    if (maxDimension > 0) {
        while (maxOf(bounds.outWidth, bounds.outHeight) / sampleSize > maxDimension) {
            sampleSize *= 2
        }
    }
    val decoded = context.contentResolver.openInputStream(uri)?.use { input ->
        BitmapFactory.Options().let { options ->
            options.inPreferredConfig = Bitmap.Config.ARGB_8888
            options.inMutable = true
            options.inSampleSize = sampleSize
            BitmapFactory.decodeStream(input, null, options)
        }
    } ?: return null

    val matrix = Matrix()
    when (orientation) {
        ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
        ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
        ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
        ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.preScale(-1f, 1f)
        ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.preScale(1f, -1f)
        ExifInterface.ORIENTATION_TRANSPOSE -> {
            matrix.postRotate(90f)
            matrix.postScale(-1f, 1f)
        }
        ExifInterface.ORIENTATION_TRANSVERSE -> {
            matrix.postRotate(270f)
            matrix.postScale(-1f, 1f)
        }
    }
    return if (orientation == ExifInterface.ORIENTATION_NORMAL ||
        orientation == ExifInterface.ORIENTATION_UNDEFINED) decoded
    else Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
}

private fun decodeRawPixelBitmap(context: Context, uri: Uri): Bitmap? {
    val options = BitmapFactory.Options().apply {
        inPreferredConfig = Bitmap.Config.ARGB_8888
        inMutable = true
    }
    return context.contentResolver.openInputStream(uri)?.use { input ->
        BitmapFactory.decodeStream(input, null, options)
    }
}

/** RGB_565 watermark surface halves the working-set size on high-resolution multi-frame images. */
private fun decodeWatermarkPixelBitmap(context: Context, uri: Uri): Bitmap? {
    val options = BitmapFactory.Options().apply {
        inPreferredConfig = Bitmap.Config.RGB_565
        inMutable = true
        inDither = true
    }
    return context.contentResolver.openInputStream(uri)?.use { input ->
        BitmapFactory.decodeStream(input, null, options)
    }
}

private fun setMediaStoreOrientationUpright(context: Context, uri: Uri) {
    runCatching {
        context.contentResolver.update(
            uri,
            ContentValues().apply { put(MediaStore.Images.Media.ORIENTATION, 0) },
            null,
            null
        )
    }
}

/**
 * Physically writes the JPEG in its final upright pixel orientation before any look or watermark.
 *
 * Prefer the orientation actually stored by the JPEG/MediaStore. Only when both are neutral do
 * we use CameraX's sensor-relative rotation, which includes the active camera's SENSOR_ORIENTATION
 * and the frozen display target rotation. No width-vs-height 90-degree guess is made here.
 */
private data class CaptureOrientationCandidate(
    val source: String,
    val degrees: Int,
    val flipHorizontal: Boolean,
    val aspectError: Float
)

private fun aspectErrorAfterRotation(
    width: Int,
    height: Int,
    degrees: Int,
    expectedAspectRatio: Float
): Float {
    val swapsAxes = ((degrees % 180) + 180) % 180 != 0
    val outputWidth = if (swapsAxes) height else width
    val outputHeight = if (swapsAxes) width else height
    // Only the portrait/landscape axis matters for orientation. Telephoto sensors
    // can have a different native crop (e.g. 16:9) from the main camera; do not
    // misclassify a correctly oriented frame because its aspect ratio differs.
    val expectedLandscape = expectedAspectRatio > 1f
    val actualLandscape = outputWidth > outputHeight
    if (outputWidth == outputHeight) return 0.5f
    return if (expectedLandscape == actualLandscape) 0f else 1f
}

private fun writeUprightExifMetadata(
    context: Context,
    uri: Uri,
    width: Int,
    height: Int
): Boolean {
    return runCatching {
        val descriptor = context.contentResolver.openFileDescriptor(uri, "rw")
            ?: return@runCatching false
        descriptor.use {
            ExifInterface(it.fileDescriptor).apply {
                setAttribute(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL.toString())
                setAttribute(ExifInterface.TAG_THUMBNAIL_ORIENTATION, ExifInterface.ORIENTATION_NORMAL.toString())
                setAttribute(ExifInterface.TAG_PIXEL_X_DIMENSION, width.toString())
                setAttribute(ExifInterface.TAG_PIXEL_Y_DIMENSION, height.toString())
                setAttribute(ExifInterface.TAG_IMAGE_WIDTH, width.toString())
                setAttribute(ExifInterface.TAG_IMAGE_LENGTH, height.toString())
                saveAttributes()
            }
        }
        true
    }.onFailure {
        android.util.Log.e("FUJI_ORIENTATION", "Could not write upright EXIF dimensions", it)
    }.getOrDefault(false)
}

/**
 * Finalize the JPEG after pixels, filters and watermark are complete.
 * Synchronize EXIF pixel dimensions and MediaStore's cached dimensions/orientation,
 * then publish the MediaStore row so gallery apps index the final file, not the
 * temporary camera JPEG metadata.
 */
/**
 * Publish a CameraX JPEG_R file without decoding or recompressing it.
 * Re-encoding through BitmapFactory/Bitmap.compress would discard its Ultra HDR gain map.
 * Keep the EXIF orientation supplied by CameraX and only publish MediaStore metadata.
 */
fun publishUltraHdrCapture(context: Context, uri: Uri): Boolean {
    return runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { input ->
            BitmapFactory.decodeStream(input, null, bounds)
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching false

        val exifOrientation = context.contentResolver.openFileDescriptor(uri, "r")?.use { descriptor ->
            ExifInterface(descriptor.fileDescriptor).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
        } ?: ExifInterface.ORIENTATION_NORMAL
        val rotationDegrees = when (exifOrientation) {
            ExifInterface.ORIENTATION_ROTATE_90,
            ExifInterface.ORIENTATION_TRANSPOSE -> 90
            ExifInterface.ORIENTATION_ROTATE_180,
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> 180
            ExifInterface.ORIENTATION_ROTATE_270,
            ExifInterface.ORIENTATION_TRANSVERSE -> 270
            else -> 0
        }
        val published = context.contentResolver.update(
            uri,
            ContentValues().apply {
                put(MediaStore.Images.Media.ORIENTATION, rotationDegrees)
                put(MediaStore.Images.Media.WIDTH, bounds.outWidth)
                put(MediaStore.Images.Media.HEIGHT, bounds.outHeight)
                put(MediaStore.Images.Media.IS_PENDING, 0)
            },
            null,
            null
        ) > 0
        android.util.Log.d(
            "FUJI_ULTRA_HDR",
            "published=$published, exifOrientation=$exifOrientation, rotation=$rotationDegrees, pixels=${bounds.outWidth}x${bounds.outHeight}; gain map bytes preserved"
        )
        published
    }.onFailure {
        android.util.Log.e("FUJI_ULTRA_HDR", "Could not publish original JPEG_R capture", it)
    }.getOrDefault(false)
}

fun finalizeCapturedImageMetadata(context: Context, uri: Uri): Boolean {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    context.contentResolver.openInputStream(uri)?.use { input ->
        BitmapFactory.decodeStream(input, null, bounds)
    }
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return false

    val exifOk = writeUprightExifMetadata(context, uri, bounds.outWidth, bounds.outHeight)
    val orientationAndPublishOk = runCatching {
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.ORIENTATION, 0)
            put(MediaStore.Images.Media.IS_PENDING, 0)
        }
        context.contentResolver.update(uri, values, null, null) > 0
    }.getOrDefault(false)

    // WIDTH/HEIGHT are maintained by MediaStore on some Android builds. Update them
    // explicitly where supported; EXIF dimensions above remain the portable fallback.
    runCatching {
        context.contentResolver.update(
            uri,
            ContentValues().apply {
                put(MediaStore.Images.Media.WIDTH, bounds.outWidth)
                put(MediaStore.Images.Media.HEIGHT, bounds.outHeight)
            },
            null,
            null
        )
    }

    android.util.Log.d(
        "FUJI_ORIENTATION",
        "published=" + orientationAndPublishOk + ", exif=" + exifOk +
            ", finalPixels=" + bounds.outWidth + "x" + bounds.outHeight
    )
    return exifOk && orientationAndPublishOk
}

/**
 * Normalize capture orientation only. Portrait framing is applied later by
 * PhotoOutputResolution with a direct center crop; Landscape preserves the complete frame.
 *
 * The JPEG may already contain correctly oriented landscape pixels while its EXIF tag
 * still requests a 90/270-degree turn. In that case, the pixel aspect ratio is the
 * decisive evidence: keep the pixels as-is and clear the stale orientation metadata.
 * EXIF and CameraX rotations are alternatives; they are never added together.
 */
fun normalizeCapturedImage(
    context: Context,
    uri: Uri,
    fallbackRotationDegrees: Int = 0,
    expectedAspectRatio: Float = 1f,
    forceCameraXWhenMetadataNeutral: Boolean = false
): Boolean {
    return runCatching {
        val rawBitmap = decodeRawPixelBitmap(context, uri) ?: return@runCatching false
        val safeExpectedAspect = expectedAspectRatio.takeIf { it.isFinite() && it > 0f } ?: 1f
        val cameraXDegrees = ((fallbackRotationDegrees % 360) + 360) % 360

        val exifOrientation = runCatching {
            context.contentResolver.openFileDescriptor(uri, "r")?.use { descriptor ->
                ExifInterface(descriptor.fileDescriptor).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL
                )
            }
        }.getOrNull() ?: ExifInterface.ORIENTATION_NORMAL

        // EXIF 5/7 are mirrored transpose variants. Standard mapping: transpose=90,
        // transverse=270, matching the rotation-plus-mirror mapping used by the decoder.
        val exifDegrees = when (exifOrientation) {
            ExifInterface.ORIENTATION_ROTATE_90,
            ExifInterface.ORIENTATION_TRANSPOSE -> 90
            ExifInterface.ORIENTATION_ROTATE_180,
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> 180
            ExifInterface.ORIENTATION_ROTATE_270,
            ExifInterface.ORIENTATION_TRANSVERSE -> 270
            else -> 0
        }
        val exifFlipped = exifOrientation == ExifInterface.ORIENTATION_FLIP_HORIZONTAL ||
            exifOrientation == ExifInterface.ORIENTATION_FLIP_VERTICAL ||
            exifOrientation == ExifInterface.ORIENTATION_TRANSPOSE ||
            exifOrientation == ExifInterface.ORIENTATION_TRANSVERSE
        val hasExifTransform = exifOrientation != ExifInterface.ORIENTATION_NORMAL &&
            exifOrientation != ExifInterface.ORIENTATION_UNDEFINED

        val mediaStoreDegrees = if (hasExifTransform) 0 else readMediaStoreRotation(context, uri)
        val metadataCandidate = when {
            hasExifTransform -> CaptureOrientationCandidate(
                "EXIF", exifDegrees, exifFlipped,
                aspectErrorAfterRotation(rawBitmap.width, rawBitmap.height, exifDegrees, safeExpectedAspect)
            )
            mediaStoreDegrees != 0 -> CaptureOrientationCandidate(
                "MediaStore", mediaStoreDegrees, false,
                aspectErrorAfterRotation(rawBitmap.width, rawBitmap.height, mediaStoreDegrees, safeExpectedAspect)
            )
            else -> null
        }
        val rawCandidate = CaptureOrientationCandidate(
            "Raw pixels", 0, false,
            aspectErrorAfterRotation(rawBitmap.width, rawBitmap.height, 0, safeExpectedAspect)
        )
        val cameraCandidate = CaptureOrientationCandidate(
            "CameraX", cameraXDegrees, false,
            aspectErrorAfterRotation(rawBitmap.width, rawBitmap.height, cameraXDegrees, safeExpectedAspect)
        )

        val aspectTolerance = 0.06f
        val preferCameraXFallback = CaptureOrientationPolicy.shouldUseCameraXRotationWhenMetadataNeutral(
            forceCameraXWhenMetadataNeutral = forceCameraXWhenMetadataNeutral,
            hasExifTransform = hasExifTransform,
            mediaStoreDegrees = mediaStoreDegrees,
            cameraXDegrees = cameraXDegrees,
            cameraXAspectError = cameraCandidate.aspectError,
            rawAspectError = rawCandidate.aspectError,
            aspectTolerance = aspectTolerance
        )
        val selected = when (CaptureOrientationPolicy.chooseSource(
            metadataAvailable = metadataCandidate != null,
            metadataAspectError = metadataCandidate?.aspectError ?: Float.POSITIVE_INFINITY,
            preferCameraXWhenMetadataNeutral = preferCameraXFallback,
            cameraXAspectError = cameraCandidate.aspectError,
            rawAspectError = rawCandidate.aspectError,
            aspectTolerance = aspectTolerance
        )) {
            CaptureOrientationSource.METADATA -> checkNotNull(metadataCandidate)
            CaptureOrientationSource.CAMERAX -> cameraCandidate
            CaptureOrientationSource.RAW_PIXELS -> rawCandidate
        }
        android.util.Log.i(
            "FUJI_ORIENTATION",
            "NORMALIZE source=${selected.source} degrees=${selected.degrees} raw=${rawBitmap.width}x${rawBitmap.height} " +
                "exif=$exifOrientation mediaStore=$mediaStoreDegrees cameraX=$cameraXDegrees expectedAspect=$safeExpectedAspect " +
                "forceCameraFallback=$forceCameraXWhenMetadataNeutral"
        )

        val matrix = Matrix().apply {
            if (selected.flipHorizontal) preScale(-1f, 1f)
            if (selected.degrees != 0) postRotate(selected.degrees.toFloat())
        }
        val orientedBitmap = if (selected.degrees == 0 && !selected.flipHorizontal) {
            rawBitmap
        } else {
            Bitmap.createBitmap(rawBitmap, 0, 0, rawBitmap.width, rawBitmap.height, matrix, true)
        }
        val finalBitmap = orientedBitmap
        try {
// JPEG_INTERMEDIATE_ALLOWLIST: normalization, Watermark Studio preview, or original backup intermediate; camera final export is ImageSink.
            val outputWritten = context.contentResolver.openOutputStream(uri, "wt")?.use { output ->
// JPEG_INTERMEDIATE_ALLOWLIST: normalization, Watermark Studio preview, or original backup intermediate; camera final export is ImageSink.
                finalBitmap.compress(Bitmap.CompressFormat.JPEG, 98, output)
            } ?: false
            if (!outputWritten) return@runCatching false

            val exifWritten = writeUprightExifMetadata(
                context, uri, finalBitmap.width, finalBitmap.height
            )
            setMediaStoreOrientationUpright(context, uri)

            // Do not trust the in-memory dimensions or a successful EXIF write alone.
            // Reopen the exact saved JPEG that the gallery will read and prove that its
            // pixel geometry matches the requested physical capture orientation.
            val storedBounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            val storedReadable = runCatching {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    BitmapFactory.decodeStream(input, null, storedBounds)
                }
                storedBounds.outWidth > 0 && storedBounds.outHeight > 0
            }.getOrDefault(false)
            val storedOrientation = context.contentResolver.openFileDescriptor(uri, "r")?.use { descriptor ->
                ExifInterface(descriptor.fileDescriptor).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_UNDEFINED
                )
            } ?: ExifInterface.ORIENTATION_UNDEFINED
            val finalAspect = finalBitmap.width.toFloat() / finalBitmap.height.coerceAtLeast(1)
            val storedOrientationVerified = storedReadable &&
                CaptureOrientationPolicy.isVerifiedUprightOutput(
                    width = storedBounds.outWidth,
                    height = storedBounds.outHeight,
                    orientationIsNormal = storedOrientation == ExifInterface.ORIENTATION_NORMAL,
                    expectedWidthOverHeight = safeExpectedAspect,
                    aspectTolerance = aspectTolerance
                )
            val orientationVerified = exifWritten && storedOrientationVerified &&
                storedBounds.outWidth == finalBitmap.width &&
                storedBounds.outHeight == finalBitmap.height
            android.util.Log.i(
                "FUJI_ORIENTATION",
                "NORMALIZE_VERIFY source=" + selected.source + ", degrees=" + selected.degrees +
                    ", raw=" + rawBitmap.width + "x" + rawBitmap.height +
                    ", oriented=" + orientedBitmap.width + "x" + orientedBitmap.height +
                    ", memoryFinal=" + finalBitmap.width + "x" + finalBitmap.height +
                    ", stored=" + storedBounds.outWidth + "x" + storedBounds.outHeight +
                    ", expectedWidthOverHeight=" + safeExpectedAspect +
                    ", memoryAspect=" + finalAspect +
                    ", exif=" + storedOrientation +
                    ", exifWritten=" + exifWritten +
                    ", storedReadable=" + storedReadable +
                    ", verified=" + orientationVerified
            )
            orientationVerified
        } finally {
            if (finalBitmap !== orientedBitmap && !finalBitmap.isRecycled) finalBitmap.recycle()
            if (orientedBitmap !== rawBitmap && !orientedBitmap.isRecycled) orientedBitmap.recycle()
            if (!rawBitmap.isRecycled) rawBitmap.recycle()
        }
    }.onFailure {
        android.util.Log.e("FUJI_ORIENTATION", "normalizeCapturedImage failed", it)
    }.getOrDefault(false)
}

internal data class CubeLut(
    val size: Int,
    val domainMin: FloatArray,
    val domainMax: FloatArray,
    val values: FloatArray,
    val oneDSize: Int = 0,
    val oneDValues: FloatArray = FloatArray(0),
    /** Canon's raw binary files use R-fastest ordering; standard .cube files use B-fastest. */
    val redFastest: Boolean = false
) {
    private fun value(red: Int, green: Int, blue: Int, channel: Int): Float {
        val voxel = if (redFastest) {
            (blue * size + green) * size + red
        } else {
            (red * size + green) * size + blue
        }
        return values[voxel * 3 + channel]
    }

    /**
     * Allocation-free sampler for row/tile image processing. The optional 1D shaper
     * is applied before the 3D stage. The 3D volume uses six-case tetrahedral
     * interpolation; callers reuse the supplied output buffer across pixels.
     */
    fun sampleInto(red: Float, green: Float, blue: Float, output: FloatArray) {
        require(output.size >= 3) { "LUT output buffer must have at least three channels." }
        var inputRed = red.coerceIn(0f, 1f)
        var inputGreen = green.coerceIn(0f, 1f)
        var inputBlue = blue.coerceIn(0f, 1f)

        if (oneDSize >= 2) {
            val redPosition = inputRed * (oneDSize - 1)
            val redLow = redPosition.toInt().coerceIn(0, oneDSize - 1)
            val redHigh = (redLow + 1).coerceAtMost(oneDSize - 1)
            val redT = redPosition - redLow
            inputRed = (oneDValues[redLow * 3] +
                (oneDValues[redHigh * 3] - oneDValues[redLow * 3]) * redT).coerceIn(0f, 1f)

            val greenPosition = inputGreen * (oneDSize - 1)
            val greenLow = greenPosition.toInt().coerceIn(0, oneDSize - 1)
            val greenHigh = (greenLow + 1).coerceAtMost(oneDSize - 1)
            val greenT = greenPosition - greenLow
            inputGreen = (oneDValues[greenLow * 3 + 1] +
                (oneDValues[greenHigh * 3 + 1] - oneDValues[greenLow * 3 + 1]) * greenT).coerceIn(0f, 1f)

            val bluePosition = inputBlue * (oneDSize - 1)
            val blueLow = bluePosition.toInt().coerceIn(0, oneDSize - 1)
            val blueHigh = (blueLow + 1).coerceAtMost(oneDSize - 1)
            val blueT = bluePosition - blueLow
            inputBlue = (oneDValues[blueLow * 3 + 2] +
                (oneDValues[blueHigh * 3 + 2] - oneDValues[blueLow * 3 + 2]) * blueT).coerceIn(0f, 1f)
        }

        if (size < 2) {
            output[0] = inputRed
            output[1] = inputGreen
            output[2] = inputBlue
            return
        }

        val redSpan = (domainMax[0] - domainMin[0]).coerceAtLeast(0.00001f)
        val greenSpan = (domainMax[1] - domainMin[1]).coerceAtLeast(0.00001f)
        val blueSpan = (domainMax[2] - domainMin[2]).coerceAtLeast(0.00001f)
        val redPosition = ((inputRed - domainMin[0]) / redSpan).coerceIn(0f, 1f) * (size - 1)
        val greenPosition = ((inputGreen - domainMin[1]) / greenSpan).coerceIn(0f, 1f) * (size - 1)
        val bluePosition = ((inputBlue - domainMin[2]) / blueSpan).coerceIn(0f, 1f) * (size - 1)

        val r0 = redPosition.toInt().coerceIn(0, size - 1)
        val g0 = greenPosition.toInt().coerceIn(0, size - 1)
        val b0 = bluePosition.toInt().coerceIn(0, size - 1)
        val rt = (redPosition - r0).coerceIn(0f, 1f)
        val gt = (greenPosition - g0).coerceIn(0f, 1f)
        val bt = (bluePosition - b0).coerceIn(0f, 1f)
        val r1 = (r0 + 1).coerceAtMost(size - 1)
        val g1 = (g0 + 1).coerceAtMost(size - 1)
        val b1 = (b0 + 1).coerceAtMost(size - 1)

        for (channel in 0..2) {
            val c000 = value(r0, g0, b0, channel)
            val c100 = value(r1, g0, b0, channel)
            val c010 = value(r0, g1, b0, channel)
            val c001 = value(r0, g0, b1, channel)
            val c110 = value(r1, g1, b0, channel)
            val c101 = value(r1, g0, b1, channel)
            val c011 = value(r0, g1, b1, channel)
            val c111 = value(r1, g1, b1, channel)

            val result = when {
                rt >= gt && gt >= bt ->
                    c000 + rt * (c100 - c000) + gt * (c110 - c100) + bt * (c111 - c110)
                rt >= bt && bt > gt ->
                    c000 + rt * (c100 - c000) + bt * (c101 - c100) + gt * (c111 - c101)
                bt > rt && rt >= gt ->
                    c000 + bt * (c001 - c000) + rt * (c101 - c001) + gt * (c111 - c101)
                gt > rt && rt >= bt ->
                    c000 + gt * (c010 - c000) + rt * (c110 - c010) + bt * (c111 - c110)
                gt >= bt && bt > rt ->
                    c000 + gt * (c010 - c000) + bt * (c011 - c010) + rt * (c111 - c011)
                else ->
                    c000 + bt * (c001 - c000) + gt * (c011 - c001) + rt * (c111 - c011)
            }
            output[channel] = result.coerceIn(0f, 1f)
        }
    }

    fun sample(red: Float, green: Float, blue: Float): Triple<Float, Float, Float> {
        val output = FloatArray(3)
        sampleInto(red, green, blue, output)
        return Triple(output[0], output[1], output[2])
    }
}

/**
 * Reads standard .cube 1D/3D data in two passes so a 129^3 file does not allocate
 * millions of small FloatArray objects. Standard .cube ordering has blue varying fastest.
 */
/**
 * Reads a square 3D LUT atlas PNG. Supported layouts are 16^3 in a 4x4 tile grid
 * (64x64) and 64^3 in an 8x8 tile grid (512x512). Atlas pixels become the same
 * B-fastest CubeLut volume used by .cube and binary imports.
 */
internal fun parsePngLutAtlas(bytes: ByteArray): CubeLut? {
    if (bytes.isEmpty() || bytes.size > 8 * 1024 * 1024) return null
    val bounds = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
    android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
    val size = when {
        bounds.outWidth == 64 && bounds.outHeight == 64 -> 16
        bounds.outWidth == 512 && bounds.outHeight == 512 -> 64
        else -> return null
    }
    val columns = kotlin.math.ceil(kotlin.math.sqrt(size.toDouble())).toInt()
    val atlas = android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        ?: return null
    try {
        if (atlas.width != columns * size || atlas.height != columns * size) return null
        val pixels = IntArray(atlas.width * atlas.height)
        atlas.getPixels(pixels, 0, atlas.width, 0, 0, atlas.width, atlas.height)
        val values = FloatArray(size * size * size * 3)
        for (red in 0 until size) {
            for (green in 0 until size) {
                for (blue in 0 until size) {
                    val tileX = blue % columns
                    val tileY = blue / columns
                    val x = tileX * size + red
                    val y = tileY * size + green
                    val pixel = pixels[y * atlas.width + x]
                    val index = ((red * size + green) * size + blue) * 3
                    values[index] = android.graphics.Color.red(pixel) / 255f
                    values[index + 1] = android.graphics.Color.green(pixel) / 255f
                    values[index + 2] = android.graphics.Color.blue(pixel) / 255f
                }
            }
        }
        return CubeLut(
            size = size,
            domainMin = floatArrayOf(0f, 0f, 0f),
            domainMax = floatArrayOf(1f, 1f, 1f),
            values = values
        )
    } catch (_: Throwable) {
        return null
    } finally {
        atlas.recycle()
    }
}

internal fun parseCubeLutText(text: String): CubeLut? {
    return runCatching {
        if (text.length > 96 * 1024 * 1024) return@runCatching null
        var size3d = 0
        var size1d = 0
        val min = floatArrayOf(0f, 0f, 0f)
        val max = floatArrayOf(1f, 1f, 1f)
        var declared = false

        text.lineSequence().forEach { raw ->
            val line = raw.substringBefore("#").trim()
            if (line.isEmpty()) return@forEach
            val parts = line.split(Regex("\\s+"))
            when (parts.firstOrNull()) {
                "TITLE" -> Unit
                "LUT_1D_SIZE" -> size1d = parts.getOrNull(1)?.toIntOrNull() ?: 0
                "LUT_3D_SIZE" -> {
                    size3d = parts.getOrNull(1)?.toIntOrNull() ?: 0
                    declared = true
                }
                "DOMAIN_MIN" -> {
                    require(parts.size >= 4) { "DOMAIN_MIN requires three components." }
                    for (i in 0..2) min[i] = parts[i + 1].toFloat()
                }
                "DOMAIN_MAX" -> {
                    require(parts.size >= 4) { "DOMAIN_MAX requires three components." }
                    for (i in 0..2) max[i] = parts[i + 1].toFloat()
                }
            }
        }

        require(size3d == 0 || size3d in 2..129) { "LUT_3D_SIZE must be 2..129." }
        require(size1d == 0 || size1d in 2..65536) { "LUT_1D_SIZE must be 2..65536." }
        require(size3d > 0 || size1d > 0) { "No LUT_1D_SIZE or LUT_3D_SIZE header found." }
        require((0..2).all { min[it].isFinite() && max[it].isFinite() && max[it] > min[it] }) {
            "LUT domain must contain finite increasing ranges."
        }
        if (size3d > 0) require(declared) { "Missing LUT_3D_SIZE." }

        val expected1d = size1d
        val expected3d = if (size3d > 0) size3d * size3d * size3d else 0
        val totalRows = expected1d + expected3d
        val values = FloatArray(totalRows * 3)
        var rowIndex = 0

        text.lineSequence().forEach { raw ->
            val line = raw.substringBefore("#").trim()
            if (line.isEmpty()) return@forEach
            val first = line.firstOrNull()
            if (first == null || first.isLetter() || first == '_' ) return@forEach
            val parts = line.split(Regex("\\s+"))
            require(parts.size == 3) { "Each LUT data row must have exactly three components." }
            val r = parts[0].toFloat()
            val g = parts[1].toFloat()
            val b = parts[2].toFloat()
            require(r.isFinite() && g.isFinite() && b.isFinite()) { "LUT contains NaN or infinity." }
            require(rowIndex < totalRows) { "LUT contains more rows than declared." }
            val offset = rowIndex * 3
            values[offset] = r
            values[offset + 1] = g
            values[offset + 2] = b
            rowIndex++
        }
        require(rowIndex == totalRows) {
            "LUT row count mismatch: expected $totalRows, received $rowIndex."
        }

        val oneDValueCount = expected1d * 3
        val oneDValues = if (oneDValueCount > 0) values.copyOfRange(0, oneDValueCount) else FloatArray(0)
        val threeDValues = if (expected3d > 0) values.copyOfRange(oneDValueCount, values.size) else FloatArray(0)
        CubeLut(
            size = size3d,
            domainMin = min,
            domainMax = max,
            values = threeDValues,
            oneDSize = size1d,
            oneDValues = oneDValues,
            redFastest = false
        )
    }.getOrNull()
}

/**
 * Canon catalog LUTs are raw RGB8 33x33x33 volumes (the same byte layout used by
 * WebGL RGB8 3D textures). Red is the fastest-varying lattice axis, matching CubeLut.value().
 */
private const val CANON_LUT_SIZE = 33
private const val CANON_LUT_BYTE_COUNT = CANON_LUT_SIZE * CANON_LUT_SIZE * CANON_LUT_SIZE * 3

/**
 * Original camera-look archive format: CLU1 magic, big-endian grid size,
 * three DOMAIN_MIN and three DOMAIN_MAX float32 values, then big-endian RGB float32 voxels.
 * The supplied lattice is R-fastest, matching the existing CubeLut sampler mode for Canon.
 */
internal fun parseClu1BinaryLut(bytes: ByteArray): CubeLut? {
    if (bytes.size < 32 || bytes[0] != 0x43.toByte() ||
        bytes[1] != 0x4C.toByte() || bytes[2] != 0x55.toByte() || bytes[3] != 0x31.toByte()
    ) return null
    return runCatching {
        val buffer = java.nio.ByteBuffer.wrap(bytes).order(java.nio.ByteOrder.BIG_ENDIAN)
        buffer.position(4)
        val size = buffer.int
        require(size in 2..65) { "Unsupported CLU1 grid size: $size" }
        val domainMin = FloatArray(3) { buffer.float }
        val domainMax = FloatArray(3) { buffer.float }
        require(domainMin.all { it.isFinite() } && domainMax.all { it.isFinite() }) {
            "CLU1 domain contains non-finite values."
        }
        require((0..2).all { domainMax[it] > domainMin[it] }) {
            "CLU1 domain range is invalid."
        }
        val expectedBytes = 32L + size.toLong() * size * size * 3L * 4L
        require(expectedBytes == bytes.size.toLong()) {
            "CLU1 payload length mismatch: expected=$expectedBytes actual=${bytes.size}"
        }
        val values = FloatArray(size * size * size * 3) { buffer.float }
        require(values.all { it.isFinite() && it in -0.05f..1.05f }) {
            "CLU1 LUT contains invalid or out-of-range RGB values."
        }
        CubeLut(
            size = size,
            domainMin = domainMin,
            domainMax = domainMax,
            values = values,
            redFastest = true
        )
    }.getOrNull()
}

/**
 * The supplied film pack stores 33^3 and 65^3 RGB float32 LUTs in little-endian
 * binary. Its companion shader describes the lattice as LUT[R][G][B], with B
 * varying fastest in the flattened RGB triplets, matching standard .cube order.
 */
internal fun parseFloatBinaryLut(bytes: ByteArray): CubeLut? {
    val size = when (bytes.size) {
        33 * 33 * 33 * 3 * 4 -> 33
        65 * 65 * 65 * 3 * 4 -> 65
        else -> return null
    }
    return runCatching {
        val buffer = java.nio.ByteBuffer.wrap(bytes)
            .order(java.nio.ByteOrder.LITTLE_ENDIAN)
        val values = FloatArray(bytes.size / 4) { buffer.float }
        require(values.all { it.isFinite() && it in -0.05f..1.05f }) {
            "Binary LUT contains invalid or out-of-range float values."
        }
        CubeLut(
            size = size,
            domainMin = floatArrayOf(0f, 0f, 0f),
            domainMax = floatArrayOf(1f, 1f, 1f),
            values = values,
            redFastest = false
        )
    }.getOrNull()
}

private fun parseAnyBinaryLut(bytes: ByteArray): CubeLut? =
    parseClu1BinaryLut(bytes) ?: parseFloatBinaryLut(bytes) ?: parseCanonBinaryLut(bytes)

private fun parseCanonBinaryLut(bytes: ByteArray): CubeLut? {
    if (bytes.size != CANON_LUT_BYTE_COUNT) return null
    val values = FloatArray(bytes.size) { index ->
        (bytes[index].toInt() and 0xFF) / 255f
    }
    return CubeLut(
        size = CANON_LUT_SIZE,
        domainMin = floatArrayOf(0f, 0f, 0f),
        domainMax = floatArrayOf(1f, 1f, 1f),
        values = values,
        redFastest = true
    )
}

private data class LutImportEntry(
    val name: String,
    val category: String,
    val stagedFile: File
)

/** Custom LUTs remain in app-private storage; source document permissions are not needed after import. */
data class CustomCameraLut(
    val id: String,
    val name: String,
    val category: String = "Custom LUT"
)

private const val CUSTOM_CAMERA_LUT_PREFIX = "camera_lut:"
private const val CUSTOM_CAMERA_LUT_IDS = "camera_lut_ids"
private const val ACTIVE_CAMERA_LUT_IDS = "active_camera_lut_ids"
private const val CUSTOM_CAMERA_LUT_CATALOG_REVISION = "camera_lut_catalog_revision"
private const val MAX_LUT_INPUT_BYTES = 256L * 1024L * 1024L
private const val MAX_LUT_ENTRY_BYTES = 8 * 1024 * 1024
private const val MAX_LUT_ARCHIVE_ENTRIES = 1500
private const val MAX_LUT_EXPANDED_BYTES = 320L * 1024L * 1024L
private const val MAX_LUTS_PER_IMPORT = 700
private val customCameraLutCache = LinkedHashMap<String, CubeLut>()
private const val BUILT_IN_CAMERA_LUT_PACK_ASSET = "camera_lut_pack.zip"
private const val BUILT_IN_CAMERA_LUT_CACHE_DIRECTORY = "camera_luts_builtin_v1"
private const val BUILT_IN_CAMERA_LUT_MAX_ENTRY_BYTES = 8 * 1024 * 1024
private val builtInCameraLutExtractionLock = Any()
private const val SUPPLIED_CAMERA_LOOK_LUT_PACK_ASSET = "camera_look_lut_pack.aes"
private const val SUPPLIED_CAMERA_LOOK_LUT_AAD = "FujiFilmMode|CameraLookLutPack|4.5.0|v1"
private val SUPPLIED_CAMERA_LOOK_LUT_KEY = byteArrayOf(
    0x1f, 0x56, 0x34, 0x43, 0x82.toByte(), 0xd8.toByte(), 0x49, 0x79,
    0x91.toByte(), 0x32, 0x23, 0xbd.toByte(), 0xc7.toByte(), 0x8e.toByte(), 0xa5.toByte(), 0x9e.toByte(),
    0x3e, 0xaf.toByte(), 0x71, 0x36, 0x1e, 0x6e, 0x9c.toByte(), 0xb2.toByte(),
    0x70, 0x26, 0x92.toByte(), 0x43, 0x68, 0xda.toByte(), 0xe8.toByte(), 0xe8.toByte()
)

private object SuppliedCameraLookLutPack {
    private const val MAGIC = "FJLT1"
    private const val NONCE_BYTES = 12
    private const val MAX_PACK_BYTES = 24 * 1024 * 1024
    @Volatile private var decryptedZip: ByteArray? = null
    private val lock = Any()

    private fun openDecryptedPack(context: Context): ByteArray? {
        decryptedZip?.let { return it }
        synchronized(lock) {
            decryptedZip?.let { return it }
            val encrypted = runCatching {
                context.assets.open(SUPPLIED_CAMERA_LOOK_LUT_PACK_ASSET).use { input ->
                    val output = ByteArrayOutputStream()
                    val buffer = ByteArray(64 * 1024)
                    var total = 0
                    while (true) {
                        val count = input.read(buffer)
                        if (count < 0) break
                        if (count == 0) continue
                        total += count
                        require(total <= MAX_PACK_BYTES) { "Encrypted camera-look pack exceeds size limit." }
                        output.write(buffer, 0, count)
                    }
                    output.toByteArray()
                }
            }.onFailure {
                android.util.Log.e("FUJI_FILTER", "Missing or unreadable supplied camera-look LUT asset", it)
            }.getOrNull() ?: return null

            if (encrypted.size <= MAGIC.length + NONCE_BYTES + 16 ||
                String(encrypted, 0, MAGIC.length, StandardCharsets.US_ASCII) != MAGIC
            ) {
                android.util.Log.e("FUJI_FILTER", "Supplied camera-look LUT asset has an invalid header.")
                return null
            }
            return runCatching {
                val nonce = encrypted.copyOfRange(MAGIC.length, MAGIC.length + NONCE_BYTES)
                val cipherText = encrypted.copyOfRange(MAGIC.length + NONCE_BYTES, encrypted.size)
                val cipher = Cipher.getInstance("AES/GCM/NoPadding")
                cipher.init(
                    Cipher.DECRYPT_MODE,
                    SecretKeySpec(SUPPLIED_CAMERA_LOOK_LUT_KEY, "AES"),
                    GCMParameterSpec(128, nonce)
                )
                cipher.updateAAD(SUPPLIED_CAMERA_LOOK_LUT_AAD.toByteArray(StandardCharsets.UTF_8))
                cipher.doFinal(cipherText).also { decryptedZip = it }
            }.onFailure {
                android.util.Log.e("FUJI_FILTER", "Supplied camera-look LUT authentication/decryption failed.", it)
            }.getOrNull()
        }
    }

    private fun installedToneLutFile(context: Context, lutIndex: Int): File =
        File(context.filesDir, "licensed_camera_assets/1_LUT/assets/cameralook/tone-$lutIndex.lut")

    fun isAvailable(context: Context): Boolean {
        val installed = (0..22).all { installedToneLutFile(context, it).isFile }
        return installed || openDecryptedPack(context) != null
    }

    fun read(context: Context, lutIndex: Int): CubeLut? {
        if (lutIndex !in 0..22) return null
        val installedFile = installedToneLutFile(context, lutIndex)
        if (installedFile.isFile) {
            return runCatching { parseClu1BinaryLut(installedFile.readBytes()) }
                .onFailure {
                    android.util.Log.e("FUJI_FILTER", "Installed CLU1 LUT is invalid index=$lutIndex", it)
                }.getOrNull()
        }
        val pack = openDecryptedPack(context) ?: return null
        val wantedEntry = "tone-$lutIndex.lut"
        var parsed: CubeLut? = null
        return runCatching {
            ZipInputStream(ByteArrayInputStream(pack)).use { zip ->
                while (true) {
                    val entry = zip.nextEntry ?: break
                    if (entry.isDirectory || entry.name != wantedEntry) {
                        zip.closeEntry()
                        continue
                    }
                    val bytes = readBoundedLutBytes(zip, 512 * 1024)
                    parsed = parseClu1BinaryLut(bytes)
                        ?: error("Supplied LUT $wantedEntry is not a valid CLU1 table.")
                    zip.closeEntry()
                    break
                }
            }
            requireNotNull(parsed) { "Supplied LUT entry not found: $wantedEntry" }
        }.onFailure {
            android.util.Log.e("FUJI_FILTER", "Could not load supplied camera LUT index=$lutIndex", it)
        }.getOrNull()
    }
}


internal fun hasSuppliedCameraLookLutPack(context: Context): Boolean =
    SuppliedCameraLookLutPack.isAvailable(context)

private val builtInCameraLutsByPath = builtInCameraLutDefinitions.associateBy { it.archivePath }

/** True only when the bundled 41-look ZIP payload is actually present in the APK assets. */
internal fun hasBuiltInCameraLutPack(context: Context): Boolean =
    runCatching {
        context.assets.open(BUILT_IN_CAMERA_LUT_PACK_ASSET).use { it.read() >= 0 }
    }.getOrDefault(false)

private fun builtInCameraLutCacheDirectory(context: Context): File =
    File(context.cacheDir, BUILT_IN_CAMERA_LUT_CACHE_DIRECTORY)

private fun builtInCameraLutCacheFile(context: Context, id: String): File? {
    if (builtInCameraLutDefinition(id) == null) return null
    return File(builtInCameraLutCacheDirectory(context), "$id.lut")
}

/**
 * Extracts the 41 verified LUT entries in a single ZIP pass. Only catalogued paths are
 * written; archive traversal paths and unknown assets are ignored. Each entry is bounded
 * and parsed before it becomes visible in the cache.
 */
private fun ensureBuiltInCameraLutsExtracted(context: Context): Boolean {
    val destination = builtInCameraLutCacheDirectory(context)
    val requiredFiles = builtInCameraLutDefinitions.mapNotNull { definition ->
        builtInCameraLutCacheFile(context, definition.id)
    }
    if (requiredFiles.size == 41 && requiredFiles.all { it.isFile && it.length() > 0L }) return true

    synchronized(builtInCameraLutExtractionLock) {
        if (requiredFiles.size == 41 && requiredFiles.all { it.isFile && it.length() > 0L }) return true
        val staging = File(context.cacheDir, "$BUILT_IN_CAMERA_LUT_CACHE_DIRECTORY.tmp")
        runCatching { staging.deleteRecursively() }
        if (!staging.mkdirs()) {
            android.util.Log.e("FUJI_FILTER", "Cannot create built-in LUT staging directory")
            return false
        }

        val extractedIds = HashSet<String>(41)
        val result = runCatching {
            context.assets.open(BUILT_IN_CAMERA_LUT_PACK_ASSET).use { assetInput ->
                ZipInputStream(assetInput).use { zip ->
                    while (true) {
                        val entry = zip.nextEntry ?: break
                        if (entry.isDirectory) {
                            zip.closeEntry()
                            continue
                        }
                        val definition = builtInCameraLutsByPath[entry.name]
                        if (definition == null) {
                            zip.closeEntry()
                            continue
                        }
                        val bytes = readBoundedLutBytes(zip, BUILT_IN_CAMERA_LUT_MAX_ENTRY_BYTES)
                        val lut = when (definition.archivePath.substringAfterLast('.', "").lowercase(Locale.ROOT)) {
                            "bin" -> parseAnyBinaryLut(bytes)
                            "cube" -> parseCubeLutText(String(bytes, StandardCharsets.UTF_8))
                            else -> null
                        } ?: error("Invalid built-in LUT asset: ${definition.archivePath}")
                        require(lut.size >= 2) { "Built-in LUT has no 3D volume: ${definition.archivePath}" }
                        File(staging, definition.id + ".lut").writeBytes(bytes)
                        extractedIds.add(definition.id)
                        zip.closeEntry()
                    }
                }
            }
            check(extractedIds.size == 41 && extractedIds.size == builtInCameraLutDefinitions.size) {
                "Built-in LUT pack incomplete: extracted ${extractedIds.size}/41 entries"
            }
            File(staging, "catalog.version").writeText("1\n41\n", Charsets.US_ASCII)
            runCatching { destination.deleteRecursively() }
            check(staging.renameTo(destination)) { "Could not publish the built-in LUT cache" }
            android.util.Log.i("FUJI_FILTER", "BUILT_IN_LUT_PACK_READY count=41 source=$BUILT_IN_CAMERA_LUT_PACK_ASSET")
            true
        }.onFailure {
            android.util.Log.e("FUJI_FILTER", "Built-in LUT pack extraction failed", it)
        }.getOrDefault(false)

        if (!result) runCatching { staging.deleteRecursively() }
        return result
    }
}


private data class LutImportBudget(var entries: Int = 0, var expandedBytes: Long = 0L)

internal data class LicensedCameraAssetPackImportResult(
    val installedFiles: Int,
    val expandedBytes: Long,
    val importedPngLuts: Int,
    val excludedHdrLutCount: Int,
    val cameraRecipeCount: Int,
    val watermarkTemplateCount: Int,
    val processorLibraryCount: Int,
    val modelAssetCount: Int,
    val parameterAssetCount: Int,
    val nativeAbi: String
)

private const val LICENSED_CAMERA_PACK_MAX_ENTRIES = 4000
private const val LICENSED_CAMERA_PACK_MAX_EXPANDED_BYTES = 680L * 1024L * 1024L
private const val LICENSED_CAMERA_PACK_MAX_FILE_BYTES = 48L * 1024L * 1024L
private const val LICENSED_CAMERA_PACK_MAX_COMPRESSED_BYTES = 400L * 1024L * 1024L

/**
 * Installs the four licensed resource groups into app-private storage without copying
 * vendor binaries into jniLibs or loading unverified JNI entry points. Valid 3D PNG
 * atlases are also registered with the existing CubeLut live-preview/export pipeline.
 * Non-PNG LUT assets, recipe metadata, model files, native libraries, watermark configs,
 * fonts, notices and provenance are retained byte-for-byte under licensed_camera_assets.
 */
internal fun installLicensedCameraAssetPack(
    context: Context,
    uri: Uri
): LicensedCameraAssetPackImportResult {
    val input = context.contentResolver.openInputStream(uri)
        ?: error("Cannot open licensed resource ZIP.")
    return installLicensedCameraAssetPack(context, input)
}

/** Shared hardened installer entry point for app-bundled and document-provider ZIP streams. */
internal fun installLicensedCameraAssetPack(
    context: Context,
    rawInput: InputStream
): LicensedCameraAssetPackImportResult {
    val allowedRoots = setOf("1_LUT", "2_BO_LOC", "3_XU_LY_BO_LOC", "4_WATERMARK")
    val staging = File(context.filesDir, "licensed_camera_assets.staging-${UUID.randomUUID()}")
    val active = File(context.filesDir, "licensed_camera_assets")
    val backup = File(context.filesDir, "licensed_camera_assets.previous")
    val rootCounts = mutableMapOf<String, Int>()
    val pngCandidates = ArrayList<String>()
    var fileCount = 0
    var expandedBytes = 0L
    var recipeCount = 0
    var watermarkCount = 0
    var processorLibraryCount = 0
    var modelAssetCount = 0
    var parameterAssetCount = 0
    var seenRoots = HashSet<String>()
    var published = false
    check(staging.mkdirs()) { "Cannot create licensed asset staging directory." }

    return try {
        rawInput.use { source ->
            ZipInputStream(source.buffered()).use { zip ->
                while (true) {
                    val entry = zip.nextEntry ?: break
                    fileCount += 1
                    require(fileCount <= LICENSED_CAMERA_PACK_MAX_ENTRIES) {
                        "Licensed resource pack has too many entries ($fileCount)."
                    }
                    val normalized = entry.name.replace('\\', '/')
                    require(!normalized.startsWith('/') && !normalized.contains(':')) {
                        "Unsafe absolute ZIP path: ${entry.name}"
                    }
                    val segments = normalized.split('/').filter { it.isNotEmpty() }
                    require(segments.isNotEmpty() && segments.none { it == "." || it == ".." }) {
                        "Unsafe ZIP path: ${entry.name}"
                    }
                    val root = segments.first()
                    if (root !in allowedRoots) {
                        zip.closeEntry()
                        continue
                    }
                    seenRoots.add(root)
                    if (entry.isDirectory) {
                        zip.closeEntry()
                        continue
                    }

                    val destination = File(staging, normalized)
                    val canonicalRoot = staging.canonicalFile
                    val canonicalDestination = destination.canonicalFile
                    require(canonicalDestination.path.startsWith(canonicalRoot.path + File.separator)) {
                        "ZIP entry escapes the staging directory."
                    }
                    destination.parentFile?.let { parent ->
                        require(parent.isDirectory || parent.mkdirs()) {
                            "Cannot create asset directory: ${parent.name}"
                        }
                    }

                    var entryBytes = 0L
                    destination.outputStream().buffered().use { output ->
                        val buffer = ByteArray(64 * 1024)
                        while (true) {
                            val count = zip.read(buffer)
                            if (count < 0) break
                            if (count == 0) continue
                            entryBytes += count
                            expandedBytes += count
                            require(entryBytes <= LICENSED_CAMERA_PACK_MAX_FILE_BYTES) {
                                "Resource file is too large: ${entry.name}"
                            }
                            require(expandedBytes <= LICENSED_CAMERA_PACK_MAX_EXPANDED_BYTES) {
                                "Expanded licensed resource pack exceeds the 680 MiB safety limit."
                            }
                            output.write(buffer, 0, count)
                        }
                    }
                    rootCounts[root] = (rootCounts[root] ?: 0) + 1
                    val relative = normalized.removePrefix("$root/")
                    when {
                        root == "2_BO_LOC" && normalized.endsWith("/recipes/") -> Unit
                        root == "2_BO_LOC" && normalized.contains("/recipes/") && normalized.endsWith(".json") ->
                            recipeCount += 1
                        root == "4_WATERMARK" && normalized.startsWith("4_WATERMARK/assets/watermarks/") &&
                            normalized.endsWith("/meta.json") -> watermarkCount += 1
                        root == "3_XU_LY_BO_LOC" && normalized.endsWith(".so") -> processorLibraryCount += 1
                        root == "4_WATERMARK" && normalized.startsWith("4_WATERMARK/lib/") &&
                            normalized.endsWith(".so") -> processorLibraryCount += 1
                        root == "3_XU_LY_BO_LOC" && normalized.substringAfterLast('.').lowercase(Locale.ROOT)
                            in setOf("minn", "onnx", "m9w") -> modelAssetCount += 1
                        root == "3_XU_LY_BO_LOC" && normalized.endsWith(".bin", ignoreCase = true) ->
                            parameterAssetCount += 1
                    }
                    if (root == "1_LUT" &&
                        normalized.startsWith("1_LUT/res/raw/lut_") &&
                        normalized.endsWith(".png", ignoreCase = true)
                    ) {
                        pngCandidates.add(normalized)
                    }
                    zip.closeEntry()
                }
            }
        }

        require(seenRoots.containsAll(allowedRoots)) {
            "This ZIP is not the complete licensed pack. Expected all four groups: 1_LUT, 2_BO_LOC, 3_XU_LY_BO_LOC and 4_WATERMARK."
        }
        val catalog = File(staging, "2_BO_LOC/assets/baibian/imported/catalog.json")
        require(catalog.isFile && recipeCount >= 250) {
            "The 296-entry camera filter recipe catalog is missing or incomplete."
        }
        require(File(staging, "1_LUT/assets/cameralook/tone-0.lut").isFile) {
            "The 23-table CLU1 film-look pack is missing."
        }
        require(watermarkCount >= 80) {
            "The watermark template catalog is incomplete ($watermarkCount metadata files)."
        }

        // Publish atomically so a failed or interrupted installation never replaces a
        // previously valid licensed resource pack.
        runCatching { backup.deleteRecursively() }
        if (active.exists()) {
            check(active.renameTo(backup)) { "Cannot stage the previous resource pack for replacement." }
        }
        if (!staging.renameTo(active)) {
            if (backup.exists()) backup.renameTo(active)
            error("Cannot publish the licensed resource pack.")
        }
        published = true

        // Validate every CLU1 table before the new pack is considered installed.
        val toneLutFiles = (0..22).map { index ->
            File(active, "1_LUT/assets/cameralook/tone-$index.lut")
        }
        require(toneLutFiles.all { file ->
            file.isFile && file.length() <= MAX_LUT_ENTRY_BYTES &&
                runCatching { parseClu1BinaryLut(file.readBytes()) != null }.getOrDefault(false)
        }) {
            "The licensed pack must contain all 23 valid CLU1 LUT tables."
        }

        val lutDirectory = File(context.filesDir, "camera_luts").apply {
            check(isDirectory || mkdirs()) { "Cannot create custom LUT storage." }
        }
        val contentPrefs = context.getSharedPreferences("fujifilm_contents", Context.MODE_PRIVATE)
        val allIds = contentPrefs.getStringSet(CUSTOM_CAMERA_LUT_IDS, emptySet()).orEmpty().toMutableSet()
        val activeIds = contentPrefs.getStringSet(ACTIVE_CAMERA_LUT_IDS, emptySet()).orEmpty().toMutableSet()
        val editor = contentPrefs.edit()
        val existingSources = allIds.mapNotNull { id ->
            contentPrefs.getString("camera_lut_source_file_" + id, null)?.let { it to id }
        }.toMap()
        var importedPngLuts = 0
        var excludedHdrLutCount = 0
        val cameraPreferences = context.getSharedPreferences("fujifilm_settings", Context.MODE_PRIVATE)
        val selectedFilterBeforeImport = cameraPreferences.getString("selected_filter", "None")
        var selectedHdrFilterWasRemoved = false

        // Remove any previously imported HDR source as well as excluding it from this
        // archive. This prevents a stale HDR LUT from remaining selectable after re-import.
        existingSources.filterKeys { LicensedLutImportPolicy.isHdrLutSourcePath(it) }.forEach { (_, id) ->
            allIds.remove(id)
            activeIds.remove(id)
            editor.remove("camera_lut_name_" + id)
                .remove("camera_lut_category_" + id)
                .remove("camera_lut_source_file_" + id)
                .remove("camera_lut_sha256_" + id)
            File(lutDirectory, "$id.cube").delete()
            if (selectedFilterBeforeImport == CUSTOM_CAMERA_LUT_PREFIX + id) {
                selectedHdrFilterWasRemoved = true
            }
        }

        pngCandidates.forEach { relative ->
            if (LicensedLutImportPolicy.isHdrLutSourcePath(relative)) {
                excludedHdrLutCount += 1
                android.util.Log.i("FUJI_FILTER", "NO_HDR_POLICY excluded LUT source: $relative")
                return@forEach
            }
            val sourceFile = File(active, relative)
            val bytes = runCatching {
                if (sourceFile.length() !in 1..MAX_LUT_ENTRY_BYTES.toLong()) return@forEach
                sourceFile.readBytes()
            }.getOrNull() ?: return@forEach
            if (parsePngLutAtlas(bytes) == null) return@forEach

            val name = englishLutDisplayName(sourceFile.nameWithoutExtension)
                .ifBlank { "Imported LUT" }.take(100)
            val category = catalogLutCategory(relative)
            // Keep the stable ID for an already imported source path. Re-importing an
            // updated licensed ZIP must replace its LUT bytes, not silently keep stale data.
            val id = existingSources[relative] ?: UUID.randomUUID().toString()
            val target = File(lutDirectory, "$id.cube")
            val temporary = File(lutDirectory, "$id.tmp")
            val sourceHash = cameraLutSha256(bytes)
            val existingHash = contentPrefs.getString("camera_lut_sha256_" + id, null)
                ?: target.takeIf { it.isFile }?.let {
                    runCatching { cameraLutSha256(it.readBytes()) }.getOrNull()
                }
            if (existingHash != sourceHash) {
                temporary.writeBytes(bytes)
                if (!temporary.renameTo(target)) {
                    temporary.copyTo(target, overwrite = true)
                    temporary.delete()
                }
            }
            val isNewSource = relative !in existingSources
            allIds.add(id)
            // Preserve a user's explicit off/on choice on re-import. Newly added verified
            // sRGB LUTs are activated; Log-domain LUTs are never placed in the sRGB list.
            val requiresLogInput = category.startsWith("RAW/Log", ignoreCase = true)
            if (requiresLogInput) {
                activeIds.remove(id)
            } else if (isNewSource) {
                activeIds.add(id)
            }
            editor.putString("camera_lut_name_" + id, name)
            editor.putString("camera_lut_category_" + id, category)
            editor.putString("camera_lut_source_file_" + id, relative)
            editor.putString("camera_lut_sha256_" + id, sourceHash)
            importedPngLuts += 1
        }
        editor.putStringSet(CUSTOM_CAMERA_LUT_IDS, allIds)
            .putStringSet(ACTIVE_CAMERA_LUT_IDS, activeIds)
            .putInt(CUSTOM_CAMERA_LUT_CATALOG_REVISION, contentPrefs.getInt(CUSTOM_CAMERA_LUT_CATALOG_REVISION, 0) + 1)
            .putBoolean(LICENSED_PNG_LUT_ACTIVATION_MIGRATION, true)
            .apply()
        if (selectedHdrFilterWasRemoved) {
            cameraPreferences.edit().putString("selected_filter", "None").apply()
        }

        synchronized(customCameraLutCache) { customCameraLutCache.clear() }
        CameraLutPreviewEffect.invalidatePreparedCache()
        runCatching { backup.deleteRecursively() }
        android.util.Log.i(
            "FUJI_FILTER",
            "LICENSED_RESOURCE_PACK_READY files=$fileCount pngLuts=$importedPngLuts hdrExcluded=$excludedHdrLutCount recipes=$recipeCount watermarks=$watermarkCount nativeLibs=$processorLibraryCount models=$modelAssetCount bytes=$expandedBytes"
        )
        LicensedCameraAssetPackImportResult(
            installedFiles = rootCounts.values.sum(),
            expandedBytes = expandedBytes,
            importedPngLuts = importedPngLuts,
            excludedHdrLutCount = excludedHdrLutCount,
            cameraRecipeCount = recipeCount,
            watermarkTemplateCount = watermarkCount,
            processorLibraryCount = processorLibraryCount,
            modelAssetCount = modelAssetCount,
            parameterAssetCount = parameterAssetCount,
            nativeAbi = "arm64-v8a + ARM DSP modules"
        )
    } catch (failure: Throwable) {
        runCatching { staging.deleteRecursively() }
        if (published) {
            runCatching { active.deleteRecursively() }
            if (backup.exists()) {
                val restored = backup.renameTo(active)
                if (!restored) android.util.Log.e(
                    "FUJI_FILTER",
                    "Could not restore previous licensed resource pack after install failure."
                )
            }
        }
        throw failure
    }
}

private fun cameraLutSha256(bytes: ByteArray): String =
    MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { byte ->
        "%02x".format(byte.toInt() and 0xFF)
    }

private fun readBoundedLutBytes(input: InputStream, maxBytes: Int): ByteArray {
    val output = ByteArrayOutputStream()
    val buffer = ByteArray(8192)
    var total = 0
    while (true) {
        val count = input.read(buffer)
        if (count < 0) break
        if (count == 0) continue
        total += count
        require(total <= maxBytes) { "Tệp LUT vượt quá giới hạn dung lượng cho phép." }
        output.write(buffer, 0, count)
    }
    return output.toByteArray()
}

private fun copyBoundedLutFile(input: InputStream, destination: File, maxBytes: Long): Long {
    destination.outputStream().buffered().use { output ->
        val buffer = ByteArray(64 * 1024)
        var total = 0L
        while (true) {
            val count = input.read(buffer)
            if (count < 0) break
            if (count == 0) continue
            total += count
            require(total <= maxBytes) { "Gói LUT vượt quá giới hạn dung lượng cho phép." }
            output.write(buffer, 0, count)
        }
        output.flush()
        return total
    }
}

internal fun englishLutDisplayName(name: String): String {
    val trimmed = name.trim()
    return when (trimmed) {
        "哈苏 经典" -> "Hasselblad Classic"
        "哈苏 鲜艳" -> "Hasselblad Vivid"
        "富士 标准" -> "Fujifilm Standard"
        "富士 经典正片" -> "Fujifilm Classic Positive"
        "徕卡 CLS 胶片质感" -> "Leica CLS Film Look"
        "柯达 Ultramax 400" -> "Kodak Ultramax 400"
        "奶茶色静物" -> "Milk Tea Still Life"
        "lut_cc" -> "Fujifilm CC"
        "lut_nc" -> "Fujifilm NC"
        else -> {
            val toneIndex = Regex("tone[-_](\\d+)", RegexOption.IGNORE_CASE)
                .matchEntire(trimmed)?.groupValues?.getOrNull(1)?.toIntOrNull()
            if (toneIndex != null) {
                "Tone LUT " + (toneIndex + 1).toString().padStart(2, '0')
            } else {
                val normalized = trimmed.removePrefix("lut_")
                    .replace(Regex("^aiscene[_-]?", RegexOption.IGNORE_CASE), "AI Scene ")
                    .replace('_', ' ')
                val words = normalized.split(Regex("\\s+")).filter { it.isNotBlank() }
                val abbreviations = setOf("ai", "cc", "nc", "hdr", "sdr", "ccd", "vlog", "log", "brs", "chr", "cls", "cnt", "etn", "tel")
                words.joinToString(" ") { word ->
                    if (word.lowercase(Locale.ROOT) in abbreviations) word.uppercase(Locale.ROOT)
                    else word.lowercase(Locale.ROOT).replaceFirstChar { it.titlecase(Locale.ROOT) }
                }
            }
        }
    }
}

internal fun catalogLutCategory(path: String): String {
    val normalized = path.replace('\\', '/')
    val parts = normalized.split('/').filter { it.isNotBlank() }
    val lower = normalized.lowercase(Locale.ROOT)
    val fileStem = parts.lastOrNull().orEmpty().substringBeforeLast('.').lowercase(Locale.ROOT)

    // The archive has 247 structurally valid PNG LUT atlases under res/raw.
    // One HDR conversion atlas is excluded by LicensedLutImportPolicy, leaving
    // 246 eligible sources under the NO-HDR policy. Only explicit Fujifilm
    // CC/NC profiles may appear in Half Mode; generic AI-scene LUTs stay excluded.
    if (fileStem in setOf("lut_cc", "lut_nc") ||
        fileStem.startsWith("lut_fuji_") ||
        fileStem.startsWith("lut_fujifilm_") ||
        normalized.contains("/富士/")
    ) return "Fujifilm"

    val folder = parts.firstOrNull {
        it.matches(Regex("\\d{2}_[A-Za-z0-9_-]+"))
    }?.substringAfter('_')?.replace('_', ' ')
    if (folder != null) return "Canon · $folder"

    val logInput = listOf(
        "v-log", "vlog", "s-log", "slog", "n-log", "nlog",
        "f-log", "flog", "logc", "cineon", "c-log", "clog",
        "bmd film", "blackmagic film", "cinealta", "venice"
    ).any { lower.contains(it) }
    if (logInput || lower.contains("cinema / log") || lower.contains("cinema_log")) {
        return "Cinema / Log"
    }
    if (normalized.contains("奶茶")) return "Creative"

    fun hasFolder(vararg names: String): Boolean =
        parts.any { part -> names.any { it.equals(part.trim(), ignoreCase = true) } }

    return when {
        hasFolder("Fujifilm", "FujiFilm") || normalized.contains("富士") -> "Fujifilm"
        hasFolder("Leica") || normalized.contains("徕卡") -> "Leica"
        hasFolder("Panasonic", "Panasonic Lumix", "Lumix") -> "Panasonic Lumix"
        hasFolder("Sony") -> "Sony"
        hasFolder("Hald CLUT", "HaldCLUT", "Hald_CLUT") || lower.contains("hald-clut") -> "Hald CLUT"
        hasFolder("Kodak") || normalized.contains("柯达") -> "Kodak"
        hasFolder("Hasselblad") || normalized.contains("哈苏") -> "Hasselblad"
        hasFolder("Nikon") -> "Nikon"
        hasFolder("Arri", "ARRI") -> "Cinema / Log"
        hasFolder("RED") -> "Cinema / Log"
        hasFolder("Other", "Khác") -> "Other"
        else -> "Other"
    }
}
private fun scanLutZip(
    archive: InputStream,
    depth: Int,
    budget: LutImportBudget,
    stagingDirectory: File
): List<LutImportEntry> {
    require(depth <= 3) { "ZIP LUT lồng quá nhiều cấp." }
    val found = ArrayList<LutImportEntry>()
    ZipInputStream(archive).use { zip ->
        while (true) {
            val entry = zip.nextEntry ?: break
            budget.entries += 1
            require(budget.entries <= MAX_LUT_ARCHIVE_ENTRIES) {
                "ZIP chứa quá nhiều tệp."
            }
            if (!entry.isDirectory) {
                if (LicensedLutImportPolicy.isHdrLutSourcePath(entry.name)) {
                    android.util.Log.i("FUJI_FILTER", "NO_HDR_POLICY skipped manual ZIP LUT: " + entry.name)
                    zip.closeEntry()
                    continue
                }
                val extension = entry.name.substringAfterLast('.', "").lowercase()
                // The supplied APK asset pack includes ONNX models, native libraries,
                // shaders and non-LUT style data. Ignore them before allocating memory.
                val isLutPng = extension == "png" &&
                    entry.name.substringAfterLast('/').startsWith("lut_", ignoreCase = true)
                if (extension !in setOf("zip", "cube", "bin", "lut") && !isLutPng) {
                    zip.closeEntry()
                    continue
                }
                val bytes = readBoundedLutBytes(zip, MAX_LUT_ENTRY_BYTES)
                budget.expandedBytes += bytes.size.toLong()
                require(budget.expandedBytes <= MAX_LUT_EXPANDED_BYTES) {
                    "Dung lượng giải nén ZIP vượt giới hạn an toàn."
                }
                val innerName = englishLutDisplayName(
                    entry.name.substringAfterLast('/').substringBeforeLast('.')
                        .ifBlank { "Imported LUT" }
                )
                val category = catalogLutCategory(entry.name)
                when (extension) {
                    "zip" -> found.addAll(
                        scanLutZip(
                            ByteArrayInputStream(bytes),
                            depth + 1,
                            budget,
                            stagingDirectory
                        )
                    )
                    "cube" -> {
                        require(parseCubeLutText(String(bytes, StandardCharsets.UTF_8)) != null) {
                            "Tệp .cube bên trong ZIP không đúng định dạng LUT 3D."
                        }
                        val staged = File(stagingDirectory, UUID.randomUUID().toString() + ".tmp")
                        staged.writeBytes(bytes)
                        found.add(LutImportEntry(innerName, category, staged))
                    }
                    "bin", "lut" -> {
                        // .bin/.lut can also hold non-LUT data. Stage only recognised 3D LUTs.
                        if (parseAnyBinaryLut(bytes) != null) {
                            val staged = File(stagingDirectory, UUID.randomUUID().toString() + ".tmp")
                            staged.writeBytes(bytes)
                            found.add(LutImportEntry(innerName, category, staged))
                        }
                    }
                    "png" -> {
                        // Only named LUT atlas textures are candidates; previews and masks are skipped.
                        if (parsePngLutAtlas(bytes) != null) {
                            val staged = File(stagingDirectory, UUID.randomUUID().toString() + ".tmp")
                            staged.writeBytes(bytes)
                            found.add(LutImportEntry(innerName, category, staged))
                        }
                    }
                }
            }
            zip.closeEntry()
            require(found.size <= MAX_LUTS_PER_IMPORT) {
                "Gói LUT vượt quá $MAX_LUTS_PER_IMPORT bộ lọc."
            }
        }
    }
    return found
}
private const val LICENSED_PNG_LUT_ACTIVATION_MIGRATION = "licensed_png_lut_activation_v2"
private const val NO_HDR_CAMERA_LUT_MIGRATION = "no_hdr_camera_lut_migration_v1"

private fun customCameraLutFile(context: Context, id: String): File? {
    if (!id.matches(Regex("[a-f0-9-]{36}"))) return null
    return File(File(context.filesDir, "camera_luts"), id + ".cube")
}

/**
 * Remove legacy custom HDR LUTs once, including entries imported before the global
 * NO-HDR policy was enforced. This prevents a previously-selected HDR LUT from
 * surviving an app upgrade and remaining selectable from the manual LUT manager.
 */
private fun migrateNoHdrCameraLuts(context: Context) {
    val prefs = context.getSharedPreferences("fujifilm_contents", Context.MODE_PRIVATE)
    if (prefs.getBoolean(NO_HDR_CAMERA_LUT_MIGRATION, false)) return

    val ids = prefs.getStringSet(CUSTOM_CAMERA_LUT_IDS, emptySet()).orEmpty().toMutableSet()
    val activeIds = prefs.getStringSet(ACTIVE_CAMERA_LUT_IDS, emptySet()).orEmpty().toMutableSet()
    val cameraPrefs = context.getSharedPreferences("fujifilm_settings", Context.MODE_PRIVATE)
    val selected = cameraPrefs.getString("selected_filter", "None")
    val editor = prefs.edit()
    var removed = 0
    ids.toList().forEach { id ->
        val source = prefs.getString("camera_lut_source_file_" + id, "").orEmpty()
        val name = prefs.getString("camera_lut_name_" + id, "").orEmpty()
        val category = prefs.getString("camera_lut_category_" + id, "").orEmpty()
        if (listOf(source, name, category).any(LicensedLutImportPolicy::isHdrLutSourcePath)) {
            ids.remove(id)
            activeIds.remove(id)
            editor.remove("camera_lut_name_" + id)
                .remove("camera_lut_category_" + id)
                .remove("camera_lut_source_file_" + id)
                .remove("camera_lut_sha256_" + id)
            customCameraLutFile(context, id)?.delete()
            if (selected == customCameraLutPreset(id)) {
                cameraPrefs.edit().putString("selected_filter", "None").apply()
            }
            removed += 1
        }
    }
    editor.putStringSet(CUSTOM_CAMERA_LUT_IDS, ids)
        .putStringSet(ACTIVE_CAMERA_LUT_IDS, activeIds)
        .putBoolean(NO_HDR_CAMERA_LUT_MIGRATION, true)
        .apply()
    if (removed > 0) {
        synchronized(customCameraLutCache) { customCameraLutCache.clear() }
        CameraLutPreviewEffect.invalidatePreparedCache()
    }
    android.util.Log.i("FUJI_FILTER", "NO_HDR_CUSTOM_LUT_MIGRATION removed=$removed")
}

/**
 * One-time upgrade migration for packages installed by the earlier 6.6.8 importer.
 * All verified PNG atlases except Log-domain tables become selectable. The migration
 * writes a version flag so a user's later manual off/on choices remain respected.
 */
private fun migrateLicensedPngLutActivation(context: Context) {
    val prefs = context.getSharedPreferences("fujifilm_contents", Context.MODE_PRIVATE)
    if (prefs.getBoolean(LICENSED_PNG_LUT_ACTIVATION_MIGRATION, false)) return

    val allIds = prefs.getStringSet(CUSTOM_CAMERA_LUT_IDS, emptySet()).orEmpty()
    val activeIds = prefs.getStringSet(ACTIVE_CAMERA_LUT_IDS, emptySet()).orEmpty().toMutableSet()
    var activated = 0
    allIds.forEach { id ->
        val source = prefs.getString("camera_lut_source_file_" + id, null).orEmpty()
        val category = prefs.getString("camera_lut_category_" + id, "").orEmpty()
        if (source.startsWith("1_LUT/res/raw/lut_", ignoreCase = true) &&
            !category.startsWith("RAW/Log", ignoreCase = true) &&
            customCameraLutFile(context, id)?.isFile == true &&
            activeIds.add(id)
        ) {
            activated += 1
        }
    }
    prefs.edit()
        .putStringSet(ACTIVE_CAMERA_LUT_IDS, activeIds)
        .putBoolean(LICENSED_PNG_LUT_ACTIVATION_MIGRATION, true)
        .apply()
    android.util.Log.i("FUJI_FILTER", "LICENSED_PNG_LUT_MIGRATION activated=$activated")
}

fun loadCustomCameraLuts(context: Context, activeOnly: Boolean = false): List<CustomCameraLut> {
    migrateNoHdrCameraLuts(context)
    migrateLicensedPngLutActivation(context)
    val prefs = context.getSharedPreferences("fujifilm_contents", Context.MODE_PRIVATE)
    val allIds = prefs.getStringSet(CUSTOM_CAMERA_LUT_IDS, emptySet()).orEmpty()
    val activeIds = prefs.getStringSet(ACTIVE_CAMERA_LUT_IDS, emptySet()).orEmpty()
    val ids = if (activeOnly) allIds.intersect(activeIds) else allIds
    return ids.mapNotNull { id ->
        val file = customCameraLutFile(context, id) ?: return@mapNotNull null
        if (!file.isFile) return@mapNotNull null
        val name = prefs.getString("camera_lut_name_" + id, null)
            ?: englishLutDisplayName(file.nameWithoutExtension)
        val category = prefs.getString("camera_lut_category_" + id, "Custom LUT")
            ?: "Custom LUT"
        CustomCameraLut(id, name, category)
    }.sortedBy { it.name.lowercase() }
}

fun activeCustomCameraLutIds(context: Context): Set<String> {
    return context.getSharedPreferences("fujifilm_contents", Context.MODE_PRIVATE)
        .getStringSet(ACTIVE_CAMERA_LUT_IDS, emptySet()).orEmpty().toSet()
}

fun customCameraLutPreset(id: String): String = CUSTOM_CAMERA_LUT_PREFIX + id

private fun customCameraLutId(preset: String): String? {
    if (!preset.startsWith(CUSTOM_CAMERA_LUT_PREFIX)) return null
    val id = preset.removePrefix(CUSTOM_CAMERA_LUT_PREFIX)
    return id.takeIf { it.matches(Regex("[a-f0-9-]{36}")) }
}

fun cameraLookDisplayName(context: Context, preset: String): String {
    suppliedCameraLookLutId(preset)?.let { id ->
        return builtInCameraLookDefinition(id)?.name ?: "Camera look"
    }
    builtInCameraLookId(preset)?.let { id ->
        return builtInCameraLookDefinition(id)?.name ?: "Film look"
    }
    builtInCameraLutId(preset)?.let { id ->
        return builtInCameraLutDefinition(id)?.name ?: "Built-in LUT"
    }
    val id = customCameraLutId(preset) ?: return preset
    return loadCustomCameraLuts(context).firstOrNull { it.id == id }?.name ?: "Imported LUT"
}

fun setCustomCameraLutActive(context: Context, id: String, active: Boolean) {
    if (customCameraLutFile(context, id) == null) return
    val prefs = context.getSharedPreferences("fujifilm_contents", Context.MODE_PRIVATE)
    val ids = prefs.getStringSet(ACTIVE_CAMERA_LUT_IDS, emptySet()).orEmpty().toMutableSet()
    val changed = if (active) ids.add(id) else ids.remove(id)
    if (changed) {
        prefs.edit()
            .putStringSet(ACTIVE_CAMERA_LUT_IDS, ids)
            .putInt(CUSTOM_CAMERA_LUT_CATALOG_REVISION, prefs.getInt(CUSTOM_CAMERA_LUT_CATALOG_REVISION, 0) + 1)
            .apply()
    }
}

fun deleteCustomCameraLut(context: Context, id: String) {
    val file = customCameraLutFile(context, id) ?: return
    val prefs = context.getSharedPreferences("fujifilm_contents", Context.MODE_PRIVATE)
    val ids = prefs.getStringSet(CUSTOM_CAMERA_LUT_IDS, emptySet()).orEmpty().toMutableSet()
    val activeIds = prefs.getStringSet(ACTIVE_CAMERA_LUT_IDS, emptySet()).orEmpty().toMutableSet()
    ids.remove(id)
    activeIds.remove(id)
    prefs.edit()
        .putStringSet(CUSTOM_CAMERA_LUT_IDS, ids)
        .putStringSet(ACTIVE_CAMERA_LUT_IDS, activeIds)
        .putInt(CUSTOM_CAMERA_LUT_CATALOG_REVISION, prefs.getInt(CUSTOM_CAMERA_LUT_CATALOG_REVISION, 0) + 1)
        .remove("camera_lut_name_" + id)
        .remove("camera_lut_category_" + id)
        .remove("camera_lut_source_file_" + id)
        .remove("camera_lut_sha256_" + id)
        .apply()
    file.delete()
    synchronized(customCameraLutCache) { customCameraLutCache.remove(id) }
    CameraLutPreviewEffect.invalidatePreparedCache()
    val cameraPrefs = context.getSharedPreferences("fujifilm_settings", Context.MODE_PRIVATE)
    if (cameraPrefs.getString("selected_filter", "None") == customCameraLutPreset(id)) {
        cameraPrefs.edit().putString("selected_filter", "None").apply()
    }
}

fun importCustomCameraLuts(context: Context, uri: Uri): List<CustomCameraLut> {
    val displayName = documentDisplayName(context, uri)
    val extension = displayName.substringAfterLast('.', "").lowercase()
    require(!LicensedLutImportPolicy.isHdrLutSourcePath(displayName)) {
        "HDR LUTs are disabled by the NO-HDR policy."
    }
    val input = context.contentResolver.openInputStream(uri)
        ?: error("Không thể mở tệp LUT đã chọn.")
    val stagingDirectory = File(
        context.cacheDir,
        "lut-import-" + UUID.randomUUID().toString()
    ).apply { check(mkdirs()) { "Không thể tạo thư mục nhập LUT tạm." } }

    try {
        val budget = LutImportBudget()
        val entries = when (extension) {
            "cube", "bin", "lut", "png" -> {
                val bytes = input.use { readBoundedLutBytes(it, MAX_LUT_ENTRY_BYTES) }
                val name = englishLutDisplayName(displayName.substringBeforeLast('.'))
                val category = catalogLutCategory(displayName)
                when (extension) {
                    "cube" -> require(parseCubeLutText(String(bytes, StandardCharsets.UTF_8)) != null) {
                        "Tệp .cube không hợp lệ hoặc không phải LUT 3D."
                    }
                    "bin", "lut" -> require(parseAnyBinaryLut(bytes) != null) {
                        "Unsupported binary LUT. Expected CLU1, float32 RGB 33^3/65^3 or Canon RGB8 33^3."
                    }
                    "png" -> {
                        require(displayName.substringAfterLast('/').startsWith("lut_", ignoreCase = true)) {
                            "Only named LUT atlas PNG files can be imported."
                        }
                        require(parsePngLutAtlas(bytes) != null) {
                            "PNG is not a valid 16^3 (64x64) or 64^3 (512x512) LUT atlas."
                        }
                    }
                }
                val staged = File(stagingDirectory, UUID.randomUUID().toString() + ".tmp")
                staged.writeBytes(bytes)
                listOf(LutImportEntry(name, category, staged))
            }
            "zip" -> {
                val stagedArchive = File(stagingDirectory, "source.zip")
                input.use { copyBoundedLutFile(it, stagedArchive, MAX_LUT_INPUT_BYTES) }
                scanLutZip(stagedArchive.inputStream(), 0, budget, stagingDirectory)
            }
            else -> error("Supports .cube, .bin/.lut CLU1 or RGB LUTs, PNG 16^3/64^3 atlases, and ZIP packs.")
        }
        require(entries.isNotEmpty()) {
            "Không tìm thấy LUT .cube, .bin, .lut hoặc PNG atlas hợp lệ bên trong ZIP."
        }

        val directory = File(context.filesDir, "camera_luts").apply { mkdirs() }
        val prefs = context.getSharedPreferences("fujifilm_contents", Context.MODE_PRIVATE)
        val ids = prefs.getStringSet(CUSTOM_CAMERA_LUT_IDS, emptySet()).orEmpty().toMutableSet()
        val activeIds = prefs.getStringSet(ACTIVE_CAMERA_LUT_IDS, emptySet())
            .orEmpty().toMutableSet()
        val imported = ArrayList<CustomCameraLut>(entries.size)
        val editor = prefs.edit()

        entries.forEach { entry ->
            val id = UUID.randomUUID().toString()
            val safeName = entry.name.substringAfterLast('/').substringAfterLast('\\')
                .ifBlank { "Imported LUT" }.take(100)
            val target = File(directory, id + ".cube")
            val temporary = File(directory, id + ".tmp")
            entry.stagedFile.copyTo(temporary, overwrite = true)
            if (!temporary.renameTo(target)) {
                temporary.copyTo(target, overwrite = true)
                temporary.delete()
            }
            ids.add(id)
            activeIds.add(id)
            val lut = CustomCameraLut(id, safeName, entry.category)
            imported.add(lut)
            editor.putString("camera_lut_name_" + id, lut.name)
            editor.putString("camera_lut_category_" + id, lut.category)
        }

        editor.putStringSet(CUSTOM_CAMERA_LUT_IDS, ids)
            .putStringSet(ACTIVE_CAMERA_LUT_IDS, activeIds)
            .putInt(CUSTOM_CAMERA_LUT_CATALOG_REVISION, prefs.getInt(CUSTOM_CAMERA_LUT_CATALOG_REVISION, 0) + 1)
            .apply()
        return imported
    } finally {
        stagingDirectory.deleteRecursively()
    }
}
// Built-in looks and imported custom looks share the same CubeLut sampler and pixel pipeline.

internal data class LegacyCameraLookRecipe(
    val saturation: Float = 1f,
    val contrast: Float = 1f,
    val warmth: Float = 0f,
    val tint: Float = 0f,
    val fade: Float = 0f,
    val blueShadow: Float = 0f,
    val greenBias: Float = 0f,
    val monochrome: Boolean = false
)

/**
 * App-authored approximations for the 46 legacy film looks. They are generated from
 * compact color recipes, so the selectable catalog does not depend on a missing ZIP.
 * These are creative looks, not claims of pixel-identical camera manufacturer profiles.
 */
internal fun legacyCameraLookRecipe(definition: BuiltInCameraLookPresetDefinition): LegacyCameraLookRecipe {
    val name = definition.name.lowercase(Locale.ROOT)
    val category = definition.categoryId
    val mono = category == "bw" || name.contains("acros") || name.contains("mono") ||
        name.contains("tri-x") || name.contains("t-max")
    // App-authored recipes translated from the supplied still-camera filter descriptions.
    // Portra 160 already exists in the catalog; replace its recipe instead of duplicating it.
    val suppliedRecipe = when (name) {
        "provia" -> LegacyCameraLookRecipe(1.10f, 1.15f, 0.015f, 0f, 0.005f, 0f, 0f, false)
        "astia" -> LegacyCameraLookRecipe(0.97f, 1.02f, 0.045f, 0.012f, 0.035f, -0.015f, 0.01f, false)
        "pro neg std" -> LegacyCameraLookRecipe(0.86f, 0.94f, 0.025f, 0.02f, 0.045f, 0.015f, 0.015f, false)
        "pro neg hi" -> LegacyCameraLookRecipe(1.04f, 1.17f, 0.035f, 0.01f, 0.02f, 0.025f, 0f, false)
        "reala ace" -> LegacyCameraLookRecipe(1.16f, 1.16f, 0.025f, 0f, 0.005f, 0.035f, 0f, false)
        "nostalgic neg" -> LegacyCameraLookRecipe(0.96f, 1.04f, 0.17f, 0.065f, 0.08f, 0.025f, 0.035f, false)
        "portra 400" -> LegacyCameraLookRecipe(0.90f, 0.94f, 0.16f, 0.025f, 0.085f, -0.025f, 0.01f, false)
        "portra 800" -> LegacyCameraLookRecipe(0.94f, 0.98f, 0.20f, 0.035f, 0.095f, -0.035f, 0.015f, false)
        "kodak portra 400" -> LegacyCameraLookRecipe(0.92f, 0.96f, 0.19f, 0.03f, 0.075f, -0.03f, 0.01f, false)
        "gold 200" -> LegacyCameraLookRecipe(1.20f, 1.18f, 0.24f, 0.02f, 0.025f, -0.035f, 0.01f, false)
        "kodak gold" -> LegacyCameraLookRecipe(1.18f, 1.16f, 0.25f, 0.025f, 0.025f, -0.04f, 0.01f, false)
        "colorplus 200" -> LegacyCameraLookRecipe(1.12f, 1.10f, 0.13f, 0.015f, 0.04f, -0.01f, 0.005f, false)
        "vision3 250d" -> LegacyCameraLookRecipe(0.96f, 1.05f, 0.07f, 0.025f, 0.045f, 0.035f, 0.01f, false)
        "vision3 500t" -> LegacyCameraLookRecipe(0.92f, 1.10f, -0.20f, -0.025f, 0.035f, 0.25f, 0f, false)
        "leica natural" -> LegacyCameraLookRecipe(1.04f, 1.05f, 0.01f, 0f, 0.005f, 0f, 0f, false)
        "hasselblad hncs" -> LegacyCameraLookRecipe(1.16f, 1.15f, 0.015f, 0f, 0f, 0.015f, 0f, false)
        "zeiss cool" -> LegacyCameraLookRecipe(1.00f, 1.12f, -0.20f, -0.025f, 0.02f, 0.24f, 0f, false)
        "zeiss warm" -> LegacyCameraLookRecipe(1.12f, 1.12f, 0.22f, 0.025f, 0.015f, -0.045f, 0.005f, false)
        "sony s-cinetone" -> LegacyCameraLookRecipe(0.99f, 1.10f, 0.055f, 0.015f, 0.065f, 0.025f, 0f, false)
        "sony s-log3" -> LegacyCameraLookRecipe(0.78f, 0.82f, 0.01f, 0.01f, 0.15f, 0.055f, 0f, false)
        "cine tone" -> LegacyCameraLookRecipe(0.98f, 1.10f, 0.055f, 0.02f, 0.075f, 0.045f, 0f, false)
        "cinematic log" -> LegacyCameraLookRecipe(0.80f, 0.86f, 0.035f, 0.02f, 0.16f, 0.07f, 0f, false)
        "fuji 400" -> LegacyCameraLookRecipe(1.08f, 1.08f, 0.12f, 0.025f, 0.035f, -0.01f, 0.01f, false)
        "portra 160" -> LegacyCameraLookRecipe(0.88f, 0.92f, 0.18f, 0.02f, 0.085f, 0.01f, 0f, false)
        "fujifilm cc ii" -> LegacyCameraLookRecipe(0.79f, 1.06f, 0.08f, 0.03f, 0.055f, 0.09f, 0.035f, false)
        "pearl glow" -> LegacyCameraLookRecipe(0.98f, 0.92f, 0.10f, 0.02f, 0.17f, -0.02f, 0f, false)
        "pocket" -> LegacyCameraLookRecipe(1.16f, 1.06f, 0.025f, -0.015f, 0f, 0f, 0f, false)
        "fujifilm nn" -> LegacyCameraLookRecipe(0.84f, 0.94f, 0.17f, 0.085f, 0.075f, 0.03f, 0.035f, false)
        "fujifilm nc" -> LegacyCameraLookRecipe(1.13f, 1.09f, 0.04f, -0.015f, 0.015f, 0.015f, 0f, false)
        "ricoh positive film" -> LegacyCameraLookRecipe(1.17f, 1.15f, 0.075f, -0.01f, 0f, 0f, 0f, false)
        "ricoh negative film" -> LegacyCameraLookRecipe(0.85f, 0.90f, 0.075f, 0.025f, 0.105f, 0.025f, 0f, false)
        "all-round 400" -> LegacyCameraLookRecipe(1.01f, 1.025f, 0.015f, 0f, 0.035f, 0.01f, 0f, false)
        "hasselblad blue" -> LegacyCameraLookRecipe(0.94f, 1.035f, -0.075f, -0.025f, 0.025f, 0.28f, 0f, false)
        "kodak 5207" -> LegacyCameraLookRecipe(1.04f, 1.08f, 0.22f, 0.035f, 0.045f, -0.04f, 0.015f, false)
        "fujifilm cc" -> LegacyCameraLookRecipe(0.77f, 1.10f, 0.055f, 0.05f, 0.06f, 0.12f, 0.035f, false)
        "800t cool tone" -> LegacyCameraLookRecipe(1.00f, 1.085f, -0.24f, -0.035f, 0.025f, 0.31f, 0f, false)
        "fujifilm c200" -> LegacyCameraLookRecipe(1.04f, 0.985f, 0.11f, 0.025f, 0.04f, -0.015f, 0.015f, false)
        "g7x ii" -> LegacyCameraLookRecipe(1.12f, 1.055f, 0.035f, -0.01f, 0.015f, 0f, 0f, false)
        "kodak 5219" -> LegacyCameraLookRecipe(0.95f, 0.96f, 0.18f, 0.025f, 0.085f, -0.035f, 0f, false)
        "classic u" -> LegacyCameraLookRecipe(0.93f, 0.965f, 0.17f, 0.035f, 0.08f, -0.025f, 0.015f, false)
        "g12" -> LegacyCameraLookRecipe(1.08f, 1.09f, 0.045f, -0.025f, 0.045f, 0f, 0f, false)
        "kodak positive 64" -> LegacyCameraLookRecipe(1.16f, 1.20f, 0.20f, 0.015f, 0.015f, -0.045f, 0f, false)
        "hasselblad blue ii" -> LegacyCameraLookRecipe(1.02f, 1.085f, 0.015f, -0.045f, 0.02f, 0.34f, 0f, false)
        "panasonic s9 warm tone" -> LegacyCameraLookRecipe(0.97f, 0.985f, 0.26f, 0.035f, 0.06f, -0.065f, 0.01f, false)
        "ricoh gr iii" -> LegacyCameraLookRecipe(0.88f, 1.16f, 0.015f, 0f, 0.035f, 0.10f, 0f, false)
        "sigma bf" -> LegacyCameraLookRecipe(1.09f, 1.07f, 0.015f, -0.01f, 0.01f, 0f, 0f, false)
        "high-contrast monochrome" -> LegacyCameraLookRecipe(0f, 1.42f, 0f, 0f, 0f, 0.04f, 0f, true)
        "brown fade" -> LegacyCameraLookRecipe(0.78f, 0.88f, 0.28f, 0.05f, 0.19f, -0.08f, 0.025f, false)
        "blue monochrome" -> LegacyCameraLookRecipe(0f, 1.12f, -0.14f, -0.04f, 0.04f, 0.28f, 0f, true)
        "dream blossom" -> LegacyCameraLookRecipe(1.08f, 0.92f, 0.16f, 0.03f, 0.15f, -0.025f, 0.035f, false)
        "distinct" -> LegacyCameraLookRecipe(1.24f, 1.20f, 0.025f, -0.01f, 0f, 0.015f, 0f, false)
        "black & gold" -> LegacyCameraLookRecipe(0.88f, 1.32f, 0.24f, 0.02f, 0.025f, -0.12f, -0.04f, false)
        "cool white" -> LegacyCameraLookRecipe(0.92f, 1.03f, -0.16f, 0.02f, 0.025f, 0.12f, 0f, false)
        "original portrait" -> LegacyCameraLookRecipe(0.96f, 0.94f, 0.08f, 0.01f, 0.06f, 0f, 0f, false)
        "classic" -> LegacyCameraLookRecipe(0.90f, 1.06f, 0.10f, 0.025f, 0.08f, -0.015f, 0.015f, false)
        "crimson glow" -> LegacyCameraLookRecipe(1.10f, 1.13f, 0.16f, 0.14f, 0.045f, -0.04f, 0.06f, false)
        "distant mountain teal" -> LegacyCameraLookRecipe(0.88f, 1.06f, -0.08f, -0.06f, 0.08f, 0.32f, -0.035f, false)
        "neutral" -> LegacyCameraLookRecipe(0.98f, 0.98f, 0f, 0f, 0.015f, 0f, 0f, false)
        "cream" -> LegacyCameraLookRecipe(0.90f, 0.92f, 0.18f, 0.025f, 0.12f, -0.06f, 0.01f, false)
        "clean white" -> LegacyCameraLookRecipe(0.97f, 1.04f, 0.035f, 0.01f, 0f, 0f, 0f, false)
        "bright shine" -> LegacyCameraLookRecipe(1.10f, 1.08f, 0.10f, 0.015f, 0f, -0.01f, 0f, false)
        "fresh" -> LegacyCameraLookRecipe(1.04f, 1.02f, -0.035f, 0.025f, 0.025f, 0.03f, 0.025f, false)
        "clarity" -> LegacyCameraLookRecipe(1.03f, 1.26f, 0f, 0f, 0f, 0f, 0f, false)
        "korean film" -> LegacyCameraLookRecipe(0.91f, 0.96f, 0.12f, 0.045f, 0.10f, -0.025f, 0.025f, false)
        "besson" -> LegacyCameraLookRecipe(0.90f, 1.08f, 0.08f, 0.035f, 0.08f, 0.015f, 0.015f, false)
        "freehand brushwork" -> LegacyCameraLookRecipe(1.06f, 1.12f, 0.08f, 0.015f, 0.035f, 0.02f, 0f, false)
        "high contrast" -> LegacyCameraLookRecipe(1.04f, 1.34f, 0f, 0f, 0f, 0f, 0f, false)
        "high texture" -> LegacyCameraLookRecipe(0.97f, 1.18f, 0.015f, 0f, 0.015f, 0.02f, 0f, false)
        "reversal" -> LegacyCameraLookRecipe(1.20f, 1.22f, 0.16f, 0.015f, 0f, -0.025f, 0f, false)
        "monsoon" -> LegacyCameraLookRecipe(0.90f, 0.98f, -0.04f, -0.015f, 0.10f, 0.14f, 0.025f, false)
        "kyoto" -> LegacyCameraLookRecipe(0.92f, 1.03f, 0.16f, 0.02f, 0.12f, -0.07f, 0.02f, false)
        "relaxed" -> LegacyCameraLookRecipe(0.88f, 0.90f, 0.10f, 0.01f, 0.15f, -0.01f, 0.01f, false)
        "old alley" -> LegacyCameraLookRecipe(0.84f, 1.08f, 0.12f, 0.035f, 0.12f, 0.09f, 0.04f, false)
        else -> null
    }
    if (suppliedRecipe != null) return reinforceSubtleLegacyLook(definition, suppliedRecipe)
    val saturation = when {
        mono -> 0f
        name.contains("velvia") || name.contains("ektar") || name.contains("vivid") -> 1.44f
        name.contains("classic chrome") -> 0.76f
        name.contains("classic neg") || name.contains("chrome") -> 0.82f
        name.contains("eterna") || name.contains("soft log") || name.contains("s-log") -> 0.72f
        name.contains("portra") || name.contains("400h") || name.contains("astia") -> 0.88f
        name.contains("kodachrome") || name.contains("cross") -> 1.24f
        category == "basic" -> if (name == "natural") 0.96f else 1.18f
        name.contains("agfa") -> 1.14f
        else -> 1.02f
    }
    val contrast = when {
        name.contains("bleach") -> 1.30f
        name.contains("tri-x") || name.contains("street") -> 1.24f
        name.contains("eterna") || name.contains("soft log") || name.contains("s-log") -> 0.80f
        name.contains("portra") || name.contains("400h") || name.contains("astia") -> 0.90f
        name.contains("velvia") || name.contains("ektar") || name.contains("vivid") -> 1.18f
        name.contains("classic chrome") -> 1.12f
        name.contains("classic neg") -> 1.10f
        else -> 1.0f
    }
    val warmth = when {
        name.contains("gold") || name.contains("portra") || name.contains("warm") ||
            name.contains("nostalgic") || name.contains("positive") -> 0.30f
        name.contains("800t") || name.contains("cool") || name.contains("s-cinetone") -> -0.25f
        name.contains("kodachrome") || name.contains("ektachrome") -> 0.16f
        else -> 0f
    }
    val tint = when {
        name.contains("agfa") || name.contains("classic neg") || name.contains("nostalgic") -> 0.14f
        name.contains("magenta") || name.contains("leica") -> -0.08f
        else -> 0f
    }
    val fade = when {
        name.contains("eterna") || name.contains("soft log") || name.contains("s-log") -> 0.14f
        name.contains("classic chrome") -> 0.055f
        name.contains("portra") -> 0.05f
        else -> 0f
    }
    val blueShadow = when {
        name.contains("800t") || name.contains("cool") || name.contains("cinematic") -> 0.22f
        name.contains("gold") || name.contains("warm") -> -0.06f
        else -> 0f
    }
    return reinforceSubtleLegacyLook(
        definition,
        LegacyCameraLookRecipe(
            saturation = saturation, contrast = contrast, warmth = warmth, tint = tint,
            fade = fade, blueShadow = blueShadow,
            greenBias = if (name.contains("agfa")) 0.08f else 0f,
            monochrome = mono
        )
    )
}

private fun reinforceSubtleLegacyLook(definition: BuiltInCameraLookPresetDefinition, recipe: LegacyCameraLookRecipe): LegacyCameraLookRecipe {
    if (recipe.monochrome) return recipe
    val name = definition.name.lowercase(Locale.ROOT)
    val intentionallySoftOrNeutral = listOf("portra", "400h", "astia", "eterna", "soft log", "s-log", "cinematic log", "pearl glow", "neutral", "natural", "cream", "relaxed", "original portrait", "classic chrome", "classic neg").any { name.contains(it) }
    if (intentionallySoftOrNeutral || recipe.saturation !in 0.94f..1.16f || recipe.contrast !in 0.92f..1.13f) return recipe
    return recipe.copy(saturation = (recipe.saturation * 1.12f).coerceIn(0.70f, 1.30f), contrast = (recipe.contrast + 0.12f).coerceIn(0.75f, 1.30f))
}

private fun createLegacyCameraLookLut(definition: BuiltInCameraLookPresetDefinition): CubeLut {
    val recipe = legacyCameraLookRecipe(definition)
    val size = 33
    val values = FloatArray(size * size * size * 3)
    var index = 0
    for (redIndex in 0 until size) {
        val inputRed = redIndex.toFloat() / (size - 1)
        for (greenIndex in 0 until size) {
            val inputGreen = greenIndex.toFloat() / (size - 1)
            for (blueIndex in 0 until size) {
                val inputBlue = blueIndex.toFloat() / (size - 1)
                val luma = (0.2126f * inputRed + 0.7152f * inputGreen + 0.0722f * inputBlue)
                    .coerceIn(0f, 1f)
                var r = luma + (inputRed - luma) * recipe.saturation
                var g = luma + (inputGreen - luma) * recipe.saturation
                var b = luma + (inputBlue - luma) * recipe.saturation
                r = (r - 0.5f) * recipe.contrast + 0.5f
                g = (g - 0.5f) * recipe.contrast + 0.5f
                b = (b - 0.5f) * recipe.contrast + 0.5f
                val lift = recipe.fade * (1f - luma)
                r += recipe.warmth * 0.055f + lift
                g += recipe.tint * 0.035f + recipe.greenBias * 0.025f + lift * 0.72f
                b -= recipe.warmth * 0.060f
                b += recipe.blueShadow * (1f - luma) * 0.055f + lift * 0.52f
                val highlightWeight = ((luma - 0.58f) / 0.42f).coerceIn(0f, 1f)
                r += recipe.warmth * highlightWeight * 0.018f
                b -= recipe.warmth * highlightWeight * 0.018f
                values[index++] = r.coerceIn(0f, 1f)
                values[index++] = g.coerceIn(0f, 1f)
                values[index++] = b.coerceIn(0f, 1f)
            }
        }
    }
    return CubeLut(
        size = size,
        domainMin = floatArrayOf(0f, 0f, 0f),
        domainMax = floatArrayOf(1f, 1f, 1f),
        values = values,
        redFastest = false
    )
}

// Built-in looks and imported custom looks share the same CubeLut sampler and pixel pipeline.
internal fun readCameraLookLut(context: Context, preset: String): CubeLut? {
    val suppliedId = suppliedCameraLookLutId(preset)
    val legacyId = builtInCameraLookId(preset)
    val builtInId = builtInCameraLutId(preset)
    val customId = customCameraLutId(preset)
    val cacheKey = when {
        suppliedId != null -> "supplied:$suppliedId"
        legacyId != null -> "legacy:$legacyId"
        builtInId != null -> "builtin:$builtInId"
        customId != null -> customId
        else -> return null
    }
    synchronized(customCameraLutCache) {
        customCameraLutCache[cacheKey]?.let { return it }
    }

    val parsed = if (suppliedId != null) {
        val lutIndex = suppliedCameraLookLutIndex(suppliedId) ?: return null
        SuppliedCameraLookLutPack.read(context, lutIndex) ?: return null
    } else if (legacyId != null) {
        val definition = builtInCameraLookDefinition(legacyId) ?: return null
        createLegacyCameraLookLut(definition)
    } else {
        val file = if (builtInId != null) {
            if (!ensureBuiltInCameraLutsExtracted(context)) return null
            builtInCameraLutCacheFile(context, builtInId)
        } else {
            customCameraLutFile(context, customId!!)
        } ?: return null

        runCatching {
            val bytes = file.readBytes()
            parseAnyBinaryLut(bytes)
                ?: parseCubeLutText(String(bytes, StandardCharsets.UTF_8))
                ?: parsePngLutAtlas(bytes)
        }.onFailure {
            android.util.Log.e("FUJI_FILTER", "Could not parse camera LUT id=$cacheKey", it)
        }.getOrNull() ?: return null
    }

    synchronized(customCameraLutCache) {
        if (customCameraLutCache.size >= 8) {
            val oldest = customCameraLutCache.keys.firstOrNull()
            if (oldest != null) customCameraLutCache.remove(oldest)
        }
        customCameraLutCache[cacheKey] = parsed
    }
    return parsed
}

private fun clamp8(value: Float): Int = value.toInt().coerceIn(0, 255)

/** Converts normalized RGB to normalized HSL without allocating per pixel. */
private fun rgbToHsl(red: Float, green: Float, blue: Float, out: FloatArray) {
    val maximum = maxOf(red, green, blue)
    val minimum = minOf(red, green, blue)
    val delta = maximum - minimum
    val lightness = (maximum + minimum) * 0.5f
    var hue = 0f
    var saturation = 0f
    if (delta > 0.000001f) {
        saturation = delta / (1f - kotlin.math.abs(2f * lightness - 1f)).coerceAtLeast(0.000001f)
        hue = when (maximum) {
            red -> ((green - blue) / delta) % 6f
            green -> (blue - red) / delta + 2f
            else -> (red - green) / delta + 4f
        } / 6f
        if (hue < 0f) hue += 1f
    }
    out[0] = hue
    out[1] = saturation.coerceIn(0f, 1f)
    out[2] = lightness.coerceIn(0f, 1f)
}

/** Converts normalized HSL back to normalized RGB without allocating per pixel. */
private fun hslToRgb(hue: Float, saturation: Float, lightness: Float, out: FloatArray) {
    val chroma = (1f - kotlin.math.abs(2f * lightness - 1f)) * saturation
    val h6 = ((hue % 1f + 1f) % 1f) * 6f
    val x = chroma * (1f - kotlin.math.abs((h6 % 2f) - 1f))
    val sector = h6.toInt().coerceIn(0, 5)
    var red = 0f
    var green = 0f
    var blue = 0f
    when (sector) {
        0 -> { red = chroma; green = x }
        1 -> { red = x; green = chroma }
        2 -> { green = chroma; blue = x }
        3 -> { green = x; blue = chroma }
        4 -> { red = x; blue = chroma }
        else -> { red = chroma; blue = x }
    }
    val match = lightness - chroma * 0.5f
    out[0] = (red + match).coerceIn(0f, 1f)
    out[1] = (green + match).coerceIn(0f, 1f)
    out[2] = (blue + match).coerceIn(0f, 1f)
}


/** Shared per-sample LUT → tone → color adjustment stage used by still and GPU preview. */
private fun applyColorPipelinePixel(
    red: Float,
    green: Float,
    blue: Float,
    cube: CubeLut?,
    params: ColorPipelineParams,
    exposureMultiplier: Float,
    lutSample: FloatArray,
    output: FloatArray
) {
    if (cube != null) {
        cube.sampleInto(red, green, blue, lutSample)
    } else {
        lutSample[0] = red
        lutSample[1] = green
        lutSample[2] = blue
    }

    val intensity = params.intensity
    var r = red + (lutSample[0] - red) * intensity
    var g = green + (lutSample[1] - green) * intensity
    var b = blue + (lutSample[2] - blue) * intensity

    // The vertical Tone Pad axis is exposure in EV with a high-luminance roll-off.
    val lumaBeforeExposure = (0.2126f * r + 0.7152f * g + 0.0722f * b).coerceIn(0f, 1f)
    val highlightRollOff = ((lumaBeforeExposure - 0.55f) / 0.45f).coerceIn(0f, 1f)
    val appliedExposure = 1f + (exposureMultiplier - 1f) * (1f - 0.75f * highlightRollOff)
    r *= appliedExposure
    g *= appliedExposure
    b *= appliedExposure

    // The horizontal Tone Pad axis maps faded ↔ rich to saturation and contrast.
    val toneLuma = (0.2126f * r + 0.7152f * g + 0.0722f * b).coerceIn(0f, 1f)
    val toneSaturation = 1f + params.toneX * 0.50f
    val toneContrast = 1f + params.toneX * 0.18f
    r = (toneLuma + (r - toneLuma) * toneSaturation - 0.5f) * toneContrast + 0.5f
    g = (toneLuma + (g - toneLuma) * toneSaturation - 0.5f) * toneContrast + 0.5f
    b = (toneLuma + (b - toneLuma) * toneSaturation - 0.5f) * toneContrast + 0.5f

    val luma = (0.2126f * r + 0.7152f * g + 0.0722f * b).coerceIn(0f, 1f)
    val highlightWeight = ((luma - 0.55f) / 0.45f).coerceIn(0f, 1f)
    val shadowWeight = ((0.45f - luma) / 0.45f).coerceIn(0f, 1f)
    val tonalShift = params.highlights * highlightWeight * 0.12f +
        params.shadows * shadowWeight * 0.12f
    r += tonalShift
    g += tonalShift
    b += tonalShift

    val chromeLuma = (0.2126f * r + 0.7152f * g + 0.0722f * b).coerceIn(0f, 1f)
    val chroma = maxOf(
        kotlin.math.abs(r - chromeLuma),
        kotlin.math.abs(g - chromeLuma),
        kotlin.math.abs(b - chromeLuma)
    )
    val chromeFactor = 1f + params.colorChrome * (0.05f + chroma * 0.18f)
    r = chromeLuma + (r - chromeLuma) * chromeFactor
    g = chromeLuma + (g - chromeLuma) * chromeFactor
    b = chromeLuma + (b - chromeLuma) * chromeFactor

    output[0] = r.coerceIn(0f, 1f)
    output[1] = g.coerceIn(0f, 1f)
    output[2] = b.coerceIn(0f, 1f)
}

private fun applyCameraLookPixels(
    context: Context,
    bitmap: Bitmap,
    preset: String,
    cube: CubeLut?
): Boolean {
    if (
        (customCameraLutId(preset) != null ||
            builtInCameraLutId(preset) != null ||
            builtInCameraLookId(preset) != null ||
            suppliedCameraLookLutId(preset) != null) && cube == null
    ) return false

    val params = ColorPipelineParams.from(context, preset)
    // ToneY is constant for the entire still. Calculate its EV multiplier once,
    // rather than running the relatively expensive double-precision pow() for each
    // pixel (millions of times on a full-resolution JPEG). This preserves the exact
    // same Float result and does not change the tone/LUT algorithm.
    val exposureMultiplier = Math.pow(2.0, params.toneY.toDouble()).toFloat()
    val width = bitmap.width
    val height = bitmap.height
    val radius = params.spatialRadius(width, height)
    val ringSize = radius * 2 + 1

    // Cache the LUT/tone/color result for each source pixel once. The previous
    // implementation recalculated that same sample for centre/north/south/west/east
    // up to five times per output pixel. Keeping transformed RGB rows in a small ring
    // preserves the identical edge-aware neighbourhood equation while avoiding the
    // repeated 3D LUT interpolation that made saved filtered photos slow.
    val rawRows = Array(ringSize) { IntArray(width) }
    val redRows = Array(ringSize) { FloatArray(width) }
    val greenRows = Array(ringSize) { FloatArray(width) }
    val blueRows = Array(ringSize) { FloatArray(width) }
    val outputRow = IntArray(width)
    val lutSample = FloatArray(3)
    val transformed = FloatArray(3)

    fun loadTransformedRow(slot: Int, sourceY: Int) {
        val raw = rawRows[slot]
        bitmap.getPixels(raw, 0, width, 0, sourceY, width, 1)
        val reds = redRows[slot]
        val greens = greenRows[slot]
        val blues = blueRows[slot]
        for (x in 0 until width) {
            val pixel = raw[x]
            applyColorPipelinePixel(
                AndroidColor.red(pixel) / 255f,
                AndroidColor.green(pixel) / 255f,
                AndroidColor.blue(pixel) / 255f,
                cube,
                params,
                exposureMultiplier,
                lutSample,
                transformed
            )
            reds[x] = transformed[0]
            greens[x] = transformed[1]
            blues[x] = transformed[2]
        }
    }

    for (slot in 0 until ringSize) {
        loadTransformedRow(slot, (slot - radius).coerceIn(0, height - 1))
    }

    for (y in 0 until height) {
        val northRed = redRows[0]
        val northGreen = greenRows[0]
        val northBlue = blueRows[0]
        val centerRed = redRows[radius]
        val centerGreen = greenRows[radius]
        val centerBlue = blueRows[radius]
        val southRed = redRows[ringSize - 1]
        val southGreen = greenRows[ringSize - 1]
        val southBlue = blueRows[ringSize - 1]
        val rawCenter = rawRows[radius]

        for (x in 0 until width) {
            val left = (x - radius).coerceAtLeast(0)
            val right = (x + radius).coerceAtMost(width - 1)
            val centerR = centerRed[x]
            val centerG = centerGreen[x]
            val centerB = centerBlue[x]

            val averageRed = (
                centerR * 4f + northRed[x] + southRed[x] + centerRed[left] + centerRed[right]
            ) * 0.125f
            val averageGreen = (
                centerG * 4f + northGreen[x] + southGreen[x] + centerGreen[left] + centerGreen[right]
            ) * 0.125f
            val averageBlue = (
                centerB * 4f + northBlue[x] + southBlue[x] + centerBlue[left] + centerBlue[right]
            ) * 0.125f

            val resultRed = centerR + (averageRed - centerR) * params.noiseReduction +
                (centerR - averageRed) * params.sharpness * 0.85f
            val resultGreen = centerG + (averageGreen - centerG) * params.noiseReduction +
                (centerG - averageGreen) * params.sharpness * 0.85f
            val resultBlue = centerB + (averageBlue - centerB) * params.noiseReduction +
                (centerB - averageBlue) * params.sharpness * 0.85f

            outputRow[x] = AndroidColor.argb(
                AndroidColor.alpha(rawCenter[x]),
                clamp8(resultRed.coerceIn(0f, 1f) * 255f),
                clamp8(resultGreen.coerceIn(0f, 1f) * 255f),
                clamp8(resultBlue.coerceIn(0f, 1f) * 255f)
            )
        }
        bitmap.setPixels(outputRow, 0, width, 0, y, width, 1)

        if (y < height - 1) {
            val recycledRaw = rawRows[0]
            for (slot in 0 until ringSize - 1) rawRows[slot] = rawRows[slot + 1]
            rawRows[ringSize - 1] = recycledRaw

            val recycledRed = redRows[0]
            val recycledGreen = greenRows[0]
            val recycledBlue = blueRows[0]
            for (slot in 0 until ringSize - 1) {
                redRows[slot] = redRows[slot + 1]
                greenRows[slot] = greenRows[slot + 1]
                blueRows[slot] = blueRows[slot + 1]
            }
            redRows[ringSize - 1] = recycledRed
            greenRows[ringSize - 1] = recycledGreen
            blueRows[ringSize - 1] = recycledBlue
            loadTransformedRow(ringSize - 1, (y + radius + 1).coerceAtMost(height - 1))
        }
    }
    return true
}

/**
 * Render the exact same bundled profile/pixel transform used by saved-photo processing.
 * The filter picker uses a shared source bitmap, so switching presets never compounds filters.
 */
fun renderCameraLookPreview(
    context: Context,
    source: Bitmap,
    preset: String,
    maxDimension: Int = 180
): Bitmap? {
    return runCatching {
        val maxSide = maxOf(source.width, source.height).coerceAtLeast(1)
        val scale = minOf(1f, maxDimension.toFloat() / maxSide)
        val scaled = if (scale < 0.999f) {
            Bitmap.createScaledBitmap(
                source,
                (source.width * scale).toInt().coerceAtLeast(1),
                (source.height * scale).toInt().coerceAtLeast(1),
                true
            )
        } else source
        val output = scaled.copy(Bitmap.Config.ARGB_8888, true) ?: return@runCatching null
        if (scaled !== source) scaled.recycle()
        val cube = readCameraLookLut(context, preset)
        if (!applyCameraLookPixels(context, output, preset, cube)) {
            output.recycle()
            return@runCatching null
        }
        output
    }.getOrNull()
}

/** A built-in color-rich reference scene is shown until the first unfiltered capture is available. */
fun createFilmLookPreviewSample(context: Context): Bitmap {
    val width = 480
    val height = 300
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    paint.shader = LinearGradient(
        0f, 0f, 0f, height.toFloat(),
        intArrayOf(AndroidColor.rgb(111, 168, 205), AndroidColor.rgb(233, 202, 161), AndroidColor.rgb(245, 220, 180)),
        null, Shader.TileMode.CLAMP
    )
    canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
    paint.shader = null

    paint.color = AndroidColor.rgb(255, 226, 163)
    canvas.drawCircle(385f, 64f, 29f, paint)

    val distant = Path().apply {
        moveTo(0f, 190f); lineTo(74f, 92f); lineTo(130f, 173f)
        lineTo(213f, 80f); lineTo(305f, 185f); lineTo(390f, 112f)
        lineTo(480f, 186f); lineTo(480f, 300f); lineTo(0f, 300f); close()
    }
    paint.color = AndroidColor.rgb(113, 125, 139)
    canvas.drawPath(distant, paint)
    val near = Path().apply {
        moveTo(0f, 222f); lineTo(115f, 148f); lineTo(208f, 224f)
        lineTo(324f, 143f); lineTo(480f, 229f); lineTo(480f, 300f); lineTo(0f, 300f); close()
    }
    paint.color = AndroidColor.rgb(82, 119, 91)
    canvas.drawPath(near, paint)

    paint.shader = LinearGradient(0f, 218f, 0f, 300f,
        AndroidColor.rgb(83, 125, 83), AndroidColor.rgb(38, 75, 58), Shader.TileMode.CLAMP)
    canvas.drawRect(0f, 218f, width.toFloat(), height.toFloat(), paint)
    paint.shader = null

    // Colorful still-life subject: skin tones, fabric, flowers, foliage and warm highlights.
    paint.color = AndroidColor.rgb(203, 145, 100)
    canvas.drawCircle(218f, 177f, 28f, paint)
    paint.color = AndroidColor.rgb(58, 89, 116)
    canvas.drawRoundRect(RectF(178f, 204f, 260f, 300f), 15f, 15f, paint)
    paint.color = AndroidColor.rgb(231, 190, 145)
    canvas.drawOval(RectF(203f, 165f, 230f, 190f), paint)
    paint.color = AndroidColor.rgb(59, 45, 42)
    canvas.drawOval(RectF(197f, 149f, 240f, 173f), paint)

    paint.color = AndroidColor.rgb(168, 78, 58)
    canvas.drawRoundRect(RectF(55f, 208f, 115f, 270f), 8f, 8f, paint)
    paint.color = AndroidColor.rgb(231, 178, 100)
    canvas.drawRect(62f, 216f, 108f, 228f, paint)
    paint.color = AndroidColor.rgb(78, 112, 73)
    canvas.drawRect(330f, 205f, 338f, 270f, paint)
    paint.color = AndroidColor.rgb(55, 98, 65)
    canvas.drawCircle(334f, 183f, 35f, paint)
    paint.color = AndroidColor.rgb(231, 142, 105)
    canvas.drawCircle(315f, 178f, 10f, paint)
    paint.color = AndroidColor.rgb(247, 210, 120)
    canvas.drawCircle(350f, 158f, 11f, paint)
    paint.color = AndroidColor.rgb(217, 226, 205)
    canvas.drawRect(12f, 18f, 104f, 42f, paint)
    paint.color = AndroidColor.rgb(40, 47, 50)
    paint.textSize = 14f
    paint.typeface = FujiTypography.androidTypeface(context)
    canvas.drawText("FUJI FILM LOOK", 19f, 35f, paint)
    return bitmap
}

private val watermarkExifTags = listOf(
    "ImageDescription", "Make", "Model", "Software", "DateTime", "Artist", "Copyright",
    "ExposureTime", "FNumber", "ExposureProgram", "SpectralSensitivity", "ISOSpeedRatings",
    "SensitivityType", "StandardOutputSensitivity", "RecommendedExposureIndex",
    "PhotographicSensitivity", "ExifVersion", "DateTimeOriginal", "DateTimeDigitized",
    "ComponentsConfiguration", "CompressedBitsPerPixel", "ShutterSpeedValue", "ApertureValue",
    "BrightnessValue", "ExposureBiasValue", "MaxApertureValue", "SubjectDistance", "MeteringMode",
    "LightSource", "Flash", "FocalLength", "SubjectArea", "UserComment", "SubSecTime",
    "SubSecTimeOriginal", "SubSecTimeDigitized", "FlashpixVersion", "ColorSpace",
    "FocalLengthIn35mmFilm", "SceneType", "CustomRendered", "ExposureMode", "WhiteBalance",
    "DigitalZoomRatio", "SceneCaptureType", "GainControl", "Contrast", "Saturation", "Sharpness",
    "SubjectDistanceRange", "ImageUniqueID", "CameraOwnerName", "BodySerialNumber",
    "LensSpecification", "LensMake", "LensModel", "LensSerialNumber",
    "GPSVersionID", "GPSLatitudeRef", "GPSLatitude", "GPSLongitudeRef", "GPSLongitude",
    "GPSAltitudeRef", "GPSAltitude", "GPSTimeStamp", "GPSSatellites", "GPSStatus",
    "GPSMeasureMode", "GPSDOP", "GPSSpeedRef", "GPSSpeed", "GPSTrackRef", "GPSTrack",
    "GPSImgDirectionRef", "GPSImgDirection", "GPSMapDatum", "GPSDestLatitudeRef",
    "GPSDestLatitude", "GPSDestLongitudeRef", "GPSDestLongitude", "GPSDestBearingRef",
    "GPSDestBearing", "GPSDestDistanceRef", "GPSDestDistance", "GPSProcessingMethod",
    "GPSAreaInformation", "GPSDateStamp", "GPSDifferential", "GPSHPositioningError"
)

private fun readImageExifAttributes(context: Context, uri: Uri): Map<String, String> {
    return runCatching {
        context.contentResolver.openInputStream(uri)?.use { input ->
            val exif = ExifInterface(input)
            watermarkExifTags.mapNotNull { tag ->
                exif.getAttribute(tag)?.takeIf { it.isNotBlank() }?.let { tag to it }
            }.toMap()
        }.orEmpty()
    }.onFailure {
        android.util.Log.w("FUJI_EXIF", "Could not read source EXIF attributes", it)
    }.getOrDefault(emptyMap())
}

/** Reapply source EXIF after JPEG recompression; pixel dimensions and orientation follow new pixels. */
private fun restoreImageExifAttributes(
    context: Context,
    uri: Uri,
    attributes: Map<String, String>,
    width: Int,
    height: Int
): Boolean {
    return runCatching {
        val descriptor = context.contentResolver.openFileDescriptor(uri, "rw")
            ?: return@runCatching false
        descriptor.use {
            ExifInterface(it.fileDescriptor).apply {
                attributes.forEach { (tag, value) ->
                    runCatching { setAttribute(tag, value) }
                        .onFailure { failure ->
                            android.util.Log.d("FUJI_EXIF", "Skipped unsupported EXIF tag $tag", failure)
                        }
                }
                setAttribute(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL.toString())
                setAttribute(ExifInterface.TAG_THUMBNAIL_ORIENTATION, ExifInterface.ORIENTATION_NORMAL.toString())
                setAttribute(ExifInterface.TAG_PIXEL_X_DIMENSION, width.toString())
                setAttribute(ExifInterface.TAG_PIXEL_Y_DIMENSION, height.toString())
                setAttribute(ExifInterface.TAG_IMAGE_WIDTH, width.toString())
                setAttribute(ExifInterface.TAG_IMAGE_LENGTH, height.toString())
                saveAttributes()
            }
        }
        true
    }.onFailure {
        android.util.Log.e("FUJI_EXIF", "Could not restore source EXIF attributes", it)
    }.getOrDefault(false)
}

fun applyCameraLook(context: Context, uri: Uri): Boolean {
    return WatermarkFinalizer.ensure(
        context = context,
        uri = uri,
        focal = "",
        aperture = "",
        shutter = "",
        iso = "",
        captureTimestampMillis = System.currentTimeMillis()
    )
}
private fun readWatermarkMarketName(): String? = runCatching {
    val properties = Class.forName("android.os.SystemProperties")
    val get = properties.getMethod("get", String::class.java)
    (get.invoke(null, "ro.product.marketname") as? String)?.trim()?.takeIf { it.isNotBlank() }
}.getOrNull()

private fun watermarkOpticalBaseline(paint: Paint, centerY: Float): Float {
    val capBounds = android.graphics.Rect()
    paint.getTextBounds("H", 0, 1, capBounds)
    val capHeight = (-capBounds.top).toFloat().coerceAtLeast(paint.textSize * 0.5f)
    return watermarkBaselineFromCapHeight(centerY, capHeight)
}

private fun parseWatermarkExifNumber(value: String?): Double? {
    val raw = value?.trim()?.takeIf { it.isNotBlank() } ?: return null
    return runCatching {
        if ('/' in raw) {
            val parts = raw.split('/', limit = 2)
            parts[0].toDouble() / parts[1].toDouble()
        } else raw.toDouble()
    }.getOrNull()?.takeIf { it.isFinite() }
}

private fun formatWatermarkDms(latitude: Double, longitude: Double): String {
    fun part(value: Double, positive: String, negative: String): String {
        val absolute = kotlin.math.abs(value)
        val degrees = absolute.toInt()
        val minutes = (((absolute - degrees) * 60.0).toInt()).coerceIn(0, 59)
        val hemisphere = if (value < 0.0) negative else positive
        return String.format(Locale.US, "%d°%02d'%s", degrees, minutes, hemisphere)
    }
    return part(latitude, "N", "S") + " " + part(longitude, "E", "W")
}

private fun watermarkLocationFromExif(
    context: Context,
    attributes: Map<String, String>,
    preferences: android.content.SharedPreferences
): Pair<String, String> {
    val decimal = formatWatermarkGpsCoordinates(attributes)
    val values = decimal?.split(',')?.map { it.trim().toDoubleOrNull() }
    val latitude = values?.getOrNull(0)
    val longitude = values?.getOrNull(1)
    val coordinates = if (latitude != null && longitude != null) {
        formatWatermarkDms(latitude, longitude)
    } else ""
    val place = if (latitude != null && longitude != null && Geocoder.isPresent()) {
        runCatching {
            @Suppress("DEPRECATION")
            Geocoder(context, Locale.getDefault()).getFromLocation(latitude, longitude, 1)
                ?.firstOrNull()
                ?.let { address ->
                    address.locality ?: address.subAdminArea ?: address.adminArea ?: address.subLocality
                }
                ?.trim()
                ?.takeIf { it.isNotBlank() }
        }.onFailure {
            android.util.Log.d("FUJI_WATERMARK_GPS", "Reverse geocoding unavailable; use EXIF coordinates", it)
        }.getOrNull().orEmpty()
    } else ""
    val customPlace = preferences.getString("watermark_custom_location", "")?.trim().orEmpty()
    return (place.ifBlank { customPlace }.ifBlank { coordinates }) to coordinates
}

private fun duplicateOriginalWatermarkSource(context: Context, uri: Uri): Uri? {
    val resolver = context.contentResolver
    var displayName = "FujiFilm_original_" + System.currentTimeMillis() + ".jpg"
    var relativePath: String? = null
    var mimeType = "image/jpeg"
    runCatching {
        resolver.query(
            uri,
            arrayOf(MediaStore.Images.Media.DISPLAY_NAME, MediaStore.Images.Media.RELATIVE_PATH, MediaStore.Images.Media.MIME_TYPE),
            null, null, null
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIndex = cursor.getColumnIndex(MediaStore.Images.Media.DISPLAY_NAME)
                val pathIndex = cursor.getColumnIndex(MediaStore.Images.Media.RELATIVE_PATH)
                val mimeIndex = cursor.getColumnIndex(MediaStore.Images.Media.MIME_TYPE)
                if (nameIndex >= 0) {
                    val originalName = cursor.getString(nameIndex)?.trim().orEmpty()
                    if (originalName.isNotBlank()) {
                        val extension = originalName.substringAfterLast('.', "jpg")
                        val stem = originalName.substringBeforeLast('.', originalName)
                        displayName = stem + "_original." + extension
                    }
                }
                if (pathIndex >= 0) relativePath = cursor.getString(pathIndex)
                if (mimeIndex >= 0) mimeType = cursor.getString(mimeIndex)?.takeIf { it.isNotBlank() } ?: mimeType
            }
        }
    }
    val values = ContentValues().apply {
        put(MediaStore.Images.Media.DISPLAY_NAME, displayName)
        put(MediaStore.Images.Media.MIME_TYPE, mimeType)
        if (android.os.Build.VERSION.SDK_INT >= 29 && !relativePath.isNullOrBlank()) {
            put(MediaStore.Images.Media.RELATIVE_PATH, relativePath)
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }
    }
    val copyUri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return null
    return runCatching {
        val input = resolver.openInputStream(uri) ?: error("Could not read original source photo")
        // JPEG_INTERMEDIATE_ALLOWLIST: deliberate untouched-original preservation copy; the processed capture itself is published through ImageSink.
        val output = resolver.openOutputStream(copyUri, "w") ?: error("Could not create original photo copy")
        input.use { source -> output.use { destination -> source.copyTo(destination) } }
        if (android.os.Build.VERSION.SDK_INT >= 29) {
            resolver.update(
                copyUri,
                ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) },
                null, null
            )
        }
        android.util.Log.i("FUJI_WATERMARK", "ORIGINAL_COPY_SAVED uri=" + copyUri + " name=" + displayName)
        copyUri
    }.getOrElse {
        resolver.delete(copyUri, null, null)
        android.util.Log.e("FUJI_WATERMARK", "Could not preserve original photo; watermark write cancelled", it)
        null
    }
}

/**
 * Check room for large Bitmap pixel buffers against system memory, not Runtime.maxMemory().
 * Since Android 8.0 the pixel buffers are native allocations and are not represented by
 * the Java heap limit.
 */
internal fun hasWatermarkSystemMemoryHeadroom(
    requiredBytes: Long,
    availableBytes: Long,
    lowMemoryThresholdBytes: Long,
    lowMemory: Boolean
): Boolean {
    if (requiredBytes <= 0L || lowMemory || availableBytes <= lowMemoryThresholdBytes) return false
    return availableBytes - lowMemoryThresholdBytes >= requiredBytes
}

fun applyCameraWatermark(
    context: Context,
    uri: Uri,
    focal: String,
    aperture: String,
    shutter: String,
    iso: String,
    preservePhotoAspectRatio: Boolean = true,
    onStageDuration: ((String, Long) -> Unit)? = null,
    applyFilter: Boolean = true,
    captureTimestampMillis: Long = System.currentTimeMillis(),
    forceSkipWatermark: Boolean = false,
    onFilterCommitted: ((Boolean) -> Unit)? = null,
    filterPresetOverride: String? = null
): Boolean {
    val preferences = context.getSharedPreferences("fujifilm_settings", Context.MODE_PRIVATE)
    val watermarkEnabled = !forceSkipWatermark && WatermarkPreferences.isEnabled(preferences)
    val filterPreset = filterPresetOverride
        ?: preferences.getString("selected_filter", "None")
        ?: "None"
    val nightShotTonePadActive = isNightShotTonePadEnabled(
        nightShotMode = preferences.getString("nightshot_mode", "off"),
        storedEnabled = preferences.getBoolean("nightshot_tone_pad_enabled", false),
        cameraMode = preferences.getString("camera_mode", "Pro"),
        lunaNovaMode = preferences.getString("lunanova_mode", "off")
    )
    val toneOnlyRequested = nightShotTonePadActive && run {
        val padIntensity = preferences.getFloat("nightshot_tone_pad_intensity", 1f).coerceIn(0f, 1f)
        val toneX = preferences.getFloat("nightshot_tone_pad_x", 0f).coerceIn(-1f, 1f) * padIntensity
        val toneY = preferences.getFloat("nightshot_tone_pad_y", 0f).coerceIn(-1f, 1f) * padIntensity
        kotlin.math.abs(toneX) > 0.001f || kotlin.math.abs(toneY) > 0.001f
    }
    val filterRequested = applyFilter &&
        (!isNeutralFilmLookPreset(filterPreset) || toneOnlyRequested)
    if (!watermarkEnabled && !filterRequested) {
        val sourceExifForSkip = readImageExifAttributes(context, uri)
        val originalBounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        val boundsReadable = runCatching {
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, originalBounds)
            }
        }.isSuccess
        check(boundsReadable && originalBounds.outWidth > 0 && originalBounds.outHeight > 0) {
            "Không đọc được kích thước ảnh để xác nhận watermark đã tắt có chủ ý"
        }
        val skipped = WatermarkStage.intentionallySkipped(
            uri = uri,
            sourceExif = sourceExifForSkip,
            width = originalBounds.outWidth,
            height = originalBounds.outHeight
        )
        val skipResult = ImageSink.write(context, skipped, onStageDuration)
        android.util.Log.i(
            "FUJI_WATERMARK",
            "WATERMARK_SKIPPED_INTENTIONALLY uri=$uri marker=${skipResult.marker}"
        )
        return skipResult.written && skipResult.marker == "FM-WM=0"
    }
    val filterCube = if (!applyFilter || isNeutralFilmLookPreset(filterPreset)) {
        null
    } else {
        readCameraLookLut(context, filterPreset)
    }
    if (applyFilter && !isNeutralFilmLookPreset(filterPreset) &&
        customCameraLutId(filterPreset) != null && filterCube == null
    ) {
        android.util.Log.e("FUJI_FILTER", "Missing LUT for final photo export: $filterPreset")
        return false
    }
    val sourceExif = readImageExifAttributes(context, uri)
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    val boundsRead = runCatching {
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
    }.isSuccess
    if (!boundsRead || bounds.outWidth <= 0 || bounds.outHeight <= 0) {
        android.util.Log.e("FUJI_WATERMARK", "SOURCE_DIMENSIONS_INVALID uri=" + uri)
        return false
    }

    val customName = preferences.getString("watermark_custom_model", "")?.trim().orEmpty()
    val exifMake = sourceExif[ExifInterface.TAG_MAKE]?.trim()?.takeIf { it.isNotBlank() }
        ?: android.os.Build.MANUFACTURER
    val exifModel = sourceExif[ExifInterface.TAG_MODEL]?.trim()?.takeIf { it.isNotBlank() }
        ?: android.os.Build.MODEL
    val cameraName = resolveWatermarkDeviceName(
        customName = customName,
        marketName = readWatermarkMarketName(),
        globalDeviceName = runCatching {
            Settings.Global.getString(context.contentResolver, Settings.Global.DEVICE_NAME)
        }.getOrNull(),
        manufacturer = exifMake,
        model = exifModel
    )

    val trueFocal = parseWatermarkExifNumber(sourceExif[ExifInterface.TAG_FOCAL_LENGTH])
        ?.let { String.format(Locale.US, "%.1fmm", it) }
        ?: focal.trim().takeIf { it.isNotBlank() }?.let { if (it.endsWith("mm", true)) it else it + "mm" }.orEmpty()
    val focal35 = sourceExif["FocalLengthIn35mmFilm"]?.toIntOrNull()
        ?.takeIf { it > 0 }?.let { it.toString() + "mm" } ?: trueFocal
    val fNumber = parseWatermarkExifNumber(sourceExif[ExifInterface.TAG_F_NUMBER])
        ?.let { "f/" + String.format(Locale.US, "%.1f", it) }
        ?: aperture.trim().takeIf { it.isNotBlank() }?.let {
            if (it.startsWith("f/", true)) it else "f/" + it.removePrefix("F")
        }.orEmpty()
    val shutterValue = WatermarkShutterFormatter.format(
        exifExposureTime = sourceExif[ExifInterface.TAG_EXPOSURE_TIME],
        cameraShutter = shutter
    )
    val isoRaw = sourceExif["PhotographicSensitivity"]
        ?: sourceExif[ExifInterface.TAG_ISO_SPEED_RATINGS]
        ?: iso
    val isoNumber = isoRaw.substringBefore(',').trim().toIntOrNull()
    val isoLabel = isoNumber?.let { "ISO " + it }
        ?: iso.trim().takeIf { it.isNotBlank() }?.let { if (it.startsWith("ISO", true)) it else "ISO " + it }.orEmpty()

    // The watermark clock is frozen at the shutter press, not at the end of a long stack render.
    val capturedDate = java.util.Date(captureTimestampMillis)
    val dateText = java.text.SimpleDateFormat("yyyy.MM.dd", Locale.US).format(capturedDate)
    val timeText = java.text.SimpleDateFormat("HH:mm", Locale.US).format(capturedDate)
    val location = watermarkLocationFromExif(context, sourceExif, preferences)

    val filterRaw = filterPreset.trim().ifBlank { "None" }
    val standardFilter = isNeutralFilmLookPreset(filterRaw)
    val filterName = if (standardFilter) "" else filterRaw
    val filterCategory = when {
        filterRaw.contains("classic", true) || filterRaw.contains("negative", true) -> "Classic"
        filterRaw.contains("mono", true) || filterRaw.contains("black", true) -> "Monochrome"
        else -> "Fujifilm"
    }
    val filterBadge = when {
        filterRaw.contains("classic negative", true) || filterRaw.contains("classic neg", true) -> "CLASSIC\nNEG."
        filterRaw.contains("classic chrome", true) -> "CLASSIC\nCHROME"
        filterRaw.contains("provia", true) -> "PROVIA"
        filterRaw.contains("velvia", true) -> "VELVIA"
        else -> filterRaw.uppercase(Locale.ROOT).take(16)
    }

    val legacyLocationEnabled = preferences.getBoolean("watermark_show_location", true)
    val fields = WatermarkFieldVisibility(
        cameraName = preferences.getBoolean("watermark_field_name", preferences.getBoolean("watermark_show_camera_name", true)),
        lens = preferences.getBoolean("watermark_field_lens", preferences.getBoolean("watermark_show_lens", true)),
        focalLength = preferences.getBoolean("watermark_field_focal", preferences.getBoolean("watermark_show_focal", true)),
        aperture = preferences.getBoolean("watermark_field_aperture", preferences.getBoolean("watermark_show_aperture", true)),
        shutter = preferences.getBoolean("watermark_field_shutter", preferences.getBoolean("watermark_show_shutter", true)),
        iso = preferences.getBoolean("watermark_field_iso", preferences.getBoolean("watermark_show_iso", true)),
        date = preferences.getBoolean("watermark_field_date", preferences.getBoolean("watermark_show_time", true)),
        time = preferences.getBoolean("watermark_field_clock", false),
        location = preferences.getBoolean("watermark_field_location", legacyLocationEnabled),
        filter = preferences.getBoolean("watermark_field_filter", true)
    )
    val storedWatermarkLayout = preferences.getString("watermark_template", "bar")
    val effectiveWatermarkLayout = WatermarkLayoutType.fromPreference(storedWatermarkLayout)
    if (storedWatermarkLayout?.lowercase() in setOf("black", "e", "lcd_osd")) {
        preferences.edit()
            .putString("watermark_template", WatermarkLayoutType.preferenceValue(WatermarkLayoutType.BAR))
            .apply()
    }
    val settings = WatermarkLayoutSettings(
        layout = effectiveWatermarkLayout,
        sizeStep = preferences.getInt("watermark_size_step", 0).coerceIn(-2, 2),
        invert = resolveWatermarkAppearanceInvert(
            appearance = preferences.getString("watermark_style", null),
            legacyInvert = preferences.getBoolean("watermark_invert", false),
            appearanceMappingEnabled = preferences.getBoolean("watermark_appearance_mapping_v1", false)
        ),
        fields = fields,
        locationEnabled = preferences.getBoolean("watermark_location_enabled", legacyLocationEnabled),
        locationMode = preferences.getString("watermark_location_mode", "PLACE") ?: "PLACE",
        useTrueFocalLength = preferences.getBoolean("watermark_use_true_focal", false),
        customCameraName = customName,
        saveMode = preferences.getString("watermark_save_mode", "watermarked") ?: "watermarked",
    )
    val metadata = WatermarkPhotoMetadata(
        cameraName = cameraName,
        lensName = sourceExif["LensModel"]?.trim()?.takeIf { it.isNotBlank() }
            ?: when {
                (sourceExif["FocalLengthIn35mmFilm"]?.toIntOrNull() ?: 35) <= 20 -> "Ultra-wide"
                (sourceExif["FocalLengthIn35mmFilm"]?.toIntOrNull() ?: 35) >= 70 -> "Tele"
                else -> "Main"
            },
        focal35mm = focal35,
        trueFocalLength = trueFocal,
        aperture = fNumber,
        shutter = shutterValue,
        iso = isoLabel,
        date = dateText,
        time = timeText,
        location = location.first,
        coordinates = location.second,
        filterName = filterName,
        filterCategory = filterCategory,
        filterBadge = filterBadge,
        customText = if (preferences.getBoolean("watermark_show_copyright", false)) {
            preferences.getString("watermark_custom_copyright", "").orEmpty().trim()
        } else ""
    )

    val licensedTemplateKey = preferences.getString("watermark_licensed_template_key", "")?.trim().orEmpty()
    val selectedLicensedTemplate = if (watermarkEnabled && licensedTemplateKey.isNotBlank()) {
        loadLicensedWatermarkCatalog(context).firstOrNull { it.key == licensedTemplateKey }
            ?: return false
    } else null
    val licensedRenderPlan = selectedLicensedTemplate?.let { template ->
        LicensedWatermarkRenderer.prepare(
            context = context,
            template = template,
            sourceWidth = bounds.outWidth,
            sourceHeight = bounds.outHeight,
            metadata = metadata,
            settings = settings
        ) ?: return false
    }

    return runCatching {
        val sourcePixels = bounds.outWidth.toLong() * bounds.outHeight.toLong()
        // Both decoded source and rendered output use RGB_565 on the high-resolution path.
        // On Android 8+ bitmap pixel buffers live in native memory, not the Java heap.
        // Runtime.maxMemory() is therefore not a valid rejection gate for these allocations.
        val nativeGeometry = if (licensedRenderPlan == null) {
            WatermarkGeometry.build(bounds.outWidth, bounds.outHeight, settings, metadata)
        } else null
        val outputWidth = licensedRenderPlan?.canvasWidth ?: nativeGeometry!!.canvasWidth
        val outputHeight = licensedRenderPlan?.canvasHeight ?: nativeGeometry!!.canvasHeight
        val sourceBitmapBytes = sourcePixels * 2L
        val outputBitmapBytes = outputWidth.toLong() * outputHeight.toLong() * 2L
        val rendererReserveBytes = 32L * 1024L * 1024L
        val requiredWatermarkBytes = sourceBitmapBytes + outputBitmapBytes + rendererReserveBytes
        val runtime = Runtime.getRuntime()
        val usedJavaHeapBytes = (runtime.totalMemory() - runtime.freeMemory()).coerceAtLeast(0L)
        val javaHeapLimitBytes = runtime.maxMemory().coerceAtLeast(0L)
        val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as? android.app.ActivityManager
        val systemMemoryInfo = android.app.ActivityManager.MemoryInfo()
        val hasSystemMemorySnapshot = activityManager?.let { manager ->
            runCatching {
                manager.getMemoryInfo(systemMemoryInfo)
                true
            }.getOrDefault(false)
        } ?: false
        val systemAvailableBytes = if (hasSystemMemorySnapshot) systemMemoryInfo.availMem else -1L
        val systemThresholdBytes = if (hasSystemMemorySnapshot) systemMemoryInfo.threshold else 0L
        val nativeHeapAllocatedBytes = android.os.Debug.getNativeHeapAllocatedSize()
        val nativeHeapFreeBytes = android.os.Debug.getNativeHeapFreeSize()
        val enoughSystemMemory = !hasSystemMemorySnapshot || hasWatermarkSystemMemoryHeadroom(
            requiredBytes = requiredWatermarkBytes,
            availableBytes = systemAvailableBytes,
            lowMemoryThresholdBytes = systemThresholdBytes,
            lowMemory = systemMemoryInfo.lowMemory
        )
        android.util.Log.i(
            "FUJI_WATERMARK",
            "MEMORY_PREFLIGHT source=${bounds.outWidth}x${bounds.outHeight} " +
                "canvas=" + outputWidth + "x" + outputHeight + " template=" + licensedTemplateKey + " " +
                "sourceBytes=$sourceBitmapBytes outputBytes=$outputBitmapBytes " +
                "reserveBytes=$rendererReserveBytes requiredBytes=$requiredWatermarkBytes " +
                "javaHeapUsed=$usedJavaHeapBytes javaHeapLimit=$javaHeapLimitBytes " +
                "systemAvail=$systemAvailableBytes systemThreshold=$systemThresholdBytes " +
                "systemLowMemory=${systemMemoryInfo.lowMemory} nativeHeapAllocated=$nativeHeapAllocatedBytes " +
                "nativeHeapFree=$nativeHeapFreeBytes"
        )
        require(enoughSystemMemory) {
            "Not enough free system memory to render watermark safely: required=$requiredWatermarkBytes " +
                "systemAvailable=$systemAvailableBytes threshold=$systemThresholdBytes " +
                "lowMemory=${systemMemoryInfo.lowMemory} nativeHeapAllocated=$nativeHeapAllocatedBytes " +
                "source=${bounds.outWidth}x${bounds.outHeight} canvas=" + outputWidth + "x" + outputHeight
        }

        val originalCopy = if (watermarkEnabled && settings.saveMode.equals("both", true)) {
            duplicateOriginalWatermarkSource(context, uri)
                ?: error("Original backup could not be saved; source image has not been overwritten")
        } else null

        val sourceBitmap = decodeWatermarkPixelBitmap(context, uri)
            ?: error("Could not decode original photo for watermark")
        var outputBitmap: Bitmap? = null
        try {
            val hadGainMap = android.os.Build.VERSION.SDK_INT >= 34 &&
                runCatching { sourceBitmap.hasGainmap() }.getOrDefault(false)
            if (hadGainMap) {
                android.util.Log.w(
                    "FUJI_WATERMARK",
                    "ULTRA_HDR_GAINMAP_NOT_PRESERVED: output is standard JPEG SDR; original backup=" + (originalCopy != null)
                )
            }
            var filterDurationMs = -1L
            val filterApplied = if (filterRequested) {
                val filterStartedAtMs = android.os.SystemClock.elapsedRealtime()
                val applied = applyCameraLookPixels(context, sourceBitmap, filterPreset, filterCube)
                filterDurationMs = android.os.SystemClock.elapsedRealtime() - filterStartedAtMs
                check(applied) { "Selected film look could not be applied to the final photo" }
                true
            } else false
            if (filterRequested) onStageDuration?.invoke("Bộ lọc", filterDurationMs)
            var watermarkDrawDurationMs = -1L
            if (watermarkEnabled) {
                val watermarkDrawStartedAtMs = android.os.SystemClock.elapsedRealtime()
                outputBitmap = if (selectedLicensedTemplate != null) {
                    LicensedWatermarkRenderer.render(
                        context = context,
                        source = sourceBitmap,
                        template = selectedLicensedTemplate,
                        metadata = metadata,
                        settings = settings
                    ).bitmap
                } else {
                    WatermarkRenderer.render(context, sourceBitmap, settings, metadata)
                }
                watermarkDrawDurationMs = android.os.SystemClock.elapsedRealtime() - watermarkDrawStartedAtMs
                onStageDuration?.invoke("Watermark", watermarkDrawDurationMs)
            }
            val finalBitmap = outputBitmap ?: sourceBitmap
            val outWidth = finalBitmap.width
            val outHeight = finalBitmap.height
            val geometry = nativeGeometry ?: WatermarkGeometry.build(
                sourceBitmap.width, sourceBitmap.height, settings, metadata
            )
            val verificationRect = licensedRenderPlan?.verificationRect
                ?: (geometry.footerRect ?: geometry.cardRect ?: geometry.metadataRect)
                    ?.let { rect ->
                        android.graphics.Rect(
                            rect.left.toInt().coerceAtLeast(0),
                            rect.top.toInt().coerceAtLeast(0),
                            rect.right.toInt().coerceAtMost(outWidth),
                            rect.bottom.toInt().coerceAtMost(outHeight)
                        )
                    }
            val watermarkBackgroundColor = licensedRenderPlan?.verificationBackgroundColor
                ?: watermarkVerificationBackgroundColor(settings.layout, settings.invert)
            // The final JPEG may include a footer or outer margin. Persist the exact
            // source-photo rectangle so multi-frame output can budget megapixels for the
            // photograph itself while accounting separately for the added watermark canvas.
            val photoSourceRect = licensedRenderPlan?.photoContentRect ?: android.graphics.Rect(
                geometry.photoRect.left.roundToInt(),
                geometry.photoRect.top.roundToInt(),
                geometry.photoRect.right.roundToInt(),
                geometry.photoRect.bottom.roundToInt()
            )
            val photoContentRect = android.graphics.Rect(
                photoSourceRect.left.coerceIn(0, outWidth - 1),
                photoSourceRect.top.coerceIn(0, outHeight - 1),
                photoSourceRect.right.coerceIn(1, outWidth),
                photoSourceRect.bottom.coerceIn(1, outHeight)
            )
            check(photoContentRect.width() >= 2 && photoContentRect.height() >= 2) {
                "Watermark photo-content rectangle is invalid"
            }
            val frame = if (watermarkEnabled) {
                WatermarkStage.printed(
                    uri,
                    finalBitmap,
                    sourceExif,
                    verificationRect,
                    watermarkBackgroundColor,
                    unwatermarkedBitmap = sourceBitmap,
                    photoContentRegion = photoContentRect
                )
            } else {
                WatermarkStage.filteredWithoutWatermark(uri, finalBitmap, sourceExif)
            }
            val sinkResult = ImageSink.write(context, frame, onStageDuration)
            check(sinkResult.written) { "ImageSink could not publish the final photo" }
            // The filter is committed once ImageSink has published these exact pixels.
            // A later watermark-marker/pixel verification failure must not cause the
            // finalizer to re-apply the same LUT to an already-filtered merged image.
            onFilterCommitted?.invoke(filterApplied)
            check(sinkResult.marker == if (watermarkEnabled) "FM-WM=1" else "FM-WM=0") {
                "ImageSink watermark marker does not match the selected preference"
            }
            if (watermarkEnabled && !sinkResult.watermarkPrinted) {
                CaptureDiagnostics.recordWarning(
                    context,
                    "CẢNH BÁO ĐỎ: EXIF marker tồn tại nhưng chưa xác minh được vùng pixel watermark"
                )
                return@runCatching false
            }
            android.util.Log.i(
                "FUJI_WATERMARK",
                "FINAL_EXPORT watermarkEnabled=$watermarkEnabled filter=$filterPreset filterApplied=$filterApplied " +
                    "watermarkMarker=${sinkResult.marker} layout=" + (licensedTemplateKey.ifBlank { settings.layout.id }) +
                    " original=" + bounds.outWidth + "x" + bounds.outHeight +
                    " output=" + outWidth + "x" + outHeight +
                    " ratio=" + outWidth + ":" + outHeight + " verificationBackground=" + String.format(Locale.US, "#%08X", watermarkBackgroundColor) +
                    " captureTimestamp=$captureTimestampMillis saveMode=" + settings.saveMode +
                    " GPS_EXIF_PRESERVED=" + sourceExif.containsKey(ExifInterface.TAG_GPS_LATITUDE)
            )
            sinkResult.written && (!watermarkEnabled || sinkResult.watermarkPrinted)
        } finally {
            outputBitmap?.takeIf { !it.isRecycled }?.recycle()
            sourceBitmap.takeIf { !it.isRecycled }?.recycle()
        }
    }.onFailure {
        android.util.Log.e("FUJI_WATERMARK", "Saira A-E watermark rendering failed", it)
        CaptureDiagnostics.recordWarning(
            context,
            "Watermark/Filter export failed: ${it.javaClass.simpleName}: ${it.message ?: "no detail"}"
        )
    }.getOrDefault(false)
}

private fun sampleBitmapColor(bitmap: Bitmap, rect: RectF): Int {
    val left = rect.left.toInt().coerceIn(0, bitmap.width - 1)
    val top = rect.top.toInt().coerceIn(0, bitmap.height - 1)
    val right = rect.right.toInt().coerceIn(left + 1, bitmap.width)
    val bottom = rect.bottom.toInt().coerceIn(top + 1, bitmap.height)
    var count = 0
    var red = 0L
    var green = 0L
    var blue = 0L
    for (row in 0 until 8) {
        val y = top + (bottom - top - 1) * row / 7
        for (column in 0 until 8) {
            val x = left + (right - left - 1) * column / 7
            val color = bitmap.getPixel(x, y)
            red += AndroidColor.red(color)
            green += AndroidColor.green(color)
            blue += AndroidColor.blue(color)
            count++
        }
    }
    return AndroidColor.rgb((red / count).toInt(), (green / count).toInt(), (blue / count).toInt())
}

private fun sampleBitmapLuminance(bitmap: Bitmap): Float {
    val width = bitmap.width
    val height = bitmap.height
    var total = 0f
    var count = 0
    for (row in 1..7) {
        for (column in 1..7) {
            val x = (width * column / 8).coerceIn(0, width - 1)
            val y = (height * row / 8).coerceIn(0, height - 1)
            val pixel = bitmap.getPixel(x, y)
            total += (AndroidColor.red(pixel) * 0.2126f +
                AndroidColor.green(pixel) * 0.7152f +
                AndroidColor.blue(pixel) * 0.0722f) / 255f
            count++
        }
    }
    return if (count == 0) 0.5f else total / count
}

/** Fast separable box blur on a small watermark panel crop, never on the full photo. */
private fun applyWatermarkBoxBlur(bitmap: Bitmap, radius: Int, passes: Int) {
    if (radius <= 0 || bitmap.width < 2 || bitmap.height < 2) return
    val width = bitmap.width
    val height = bitmap.height
    var source = IntArray(width * height)
    var temporary = IntArray(width * height)
    bitmap.getPixels(source, 0, width, 0, 0, width, height)
    repeat(passes.coerceIn(1, 3)) {
        for (y in 0 until height) {
            var a = 0
            var r = 0
            var g = 0
            var b = 0
            val diameter = radius * 2 + 1
            for (offset in -radius..radius) {
                val pixel = source[y * width + offset.coerceIn(0, width - 1)]
                a += AndroidColor.alpha(pixel)
                r += AndroidColor.red(pixel)
                g += AndroidColor.green(pixel)
                b += AndroidColor.blue(pixel)
            }
            for (x in 0 until width) {
                temporary[y * width + x] = AndroidColor.argb(
                    a / diameter, r / diameter, g / diameter, b / diameter
                )
                val remove = source[y * width + (x - radius).coerceIn(0, width - 1)]
                val add = source[y * width + (x + radius + 1).coerceIn(0, width - 1)]
                a += AndroidColor.alpha(add) - AndroidColor.alpha(remove)
                r += AndroidColor.red(add) - AndroidColor.red(remove)
                g += AndroidColor.green(add) - AndroidColor.green(remove)
                b += AndroidColor.blue(add) - AndroidColor.blue(remove)
            }
        }
        for (x in 0 until width) {
            var a = 0
            var r = 0
            var g = 0
            var b = 0
            val diameter = radius * 2 + 1
            for (offset in -radius..radius) {
                val pixel = temporary[offset.coerceIn(0, height - 1) * width + x]
                a += AndroidColor.alpha(pixel)
                r += AndroidColor.red(pixel)
                g += AndroidColor.green(pixel)
                b += AndroidColor.blue(pixel)
            }
            for (y in 0 until height) {
                source[y * width + x] = AndroidColor.argb(
                    a / diameter, r / diameter, g / diameter, b / diameter
                )
                val remove = temporary[(y - radius).coerceIn(0, height - 1) * width + x]
                val add = temporary[(y + radius + 1).coerceIn(0, height - 1) * width + x]
                a += AndroidColor.alpha(add) - AndroidColor.alpha(remove)
                r += AndroidColor.red(add) - AndroidColor.red(remove)
                g += AndroidColor.green(add) - AndroidColor.green(remove)
                b += AndroidColor.blue(add) - AndroidColor.blue(remove)
            }
        }
        val swap = source
        source = temporary
        temporary = swap
    }
    bitmap.setPixels(source, 0, width, 0, 0, width, height)
}

@Composable
fun ContentManagementScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var luts by remember { mutableStateOf(loadCustomCameraLuts(context)) }
    var licensedRecipes by remember { mutableStateOf(loadLicensedCameraRecipeCatalog(context)) }
    var lutSearch by remember { mutableStateOf("") }
    var showRecipeCatalog by remember { mutableStateOf(false) }
    var activeLutIds by remember { mutableStateOf(activeCustomCameraLutIds(context)) }
    var pendingDeleteLut by remember { mutableStateOf<CustomCameraLut?>(null) }
    var isImportingLut by remember { mutableStateOf(false) }
    var isInstallingLicensedPack by remember { mutableStateOf(false) }

    val licensedPackPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            isInstallingLicensedPack = true
            try {
                val result = withContext(Dispatchers.IO) {
                    installLicensedCameraAssetPack(context, uri)
                }
                luts = loadCustomCameraLuts(context)
                licensedRecipes = loadLicensedCameraRecipeCatalog(context)
                activeLutIds = activeCustomCameraLutIds(context)
                Toast.makeText(
                    context,
                    "Installed " + result.importedPngLuts + " PNG LUTs · " +
                        result.excludedHdrLutCount + " HDR LUTs skipped · " +
                        result.cameraRecipeCount + " recipes · " +
                        result.watermarkTemplateCount + " watermark templates · " +
                        result.processorLibraryCount + " vendor libraries stored (not loaded) · " +
                        result.modelAssetCount + " model files stored (not activated) · " +
                        result.parameterAssetCount + " parameter files · " +
                        result.nativeAbi,
                    Toast.LENGTH_LONG
                ).show()
            } catch (failure: Throwable) {
                Toast.makeText(
                    context,
                    "Licensed pack install failed: " + (failure.message ?: "unknown error"),
                    Toast.LENGTH_LONG
                ).show()
            } finally {
                isInstallingLicensedPack = false
            }
        }
    }

    val lutPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            isImportingLut = true
            try {
                val imported = withContext(Dispatchers.IO) { importCustomCameraLuts(context, uri) }
                luts = loadCustomCameraLuts(context)
                activeLutIds = activeCustomCameraLutIds(context)
                Toast.makeText(
                    context,
                    "Đã nhập " + imported.size + " LUT. Chọn Add để bật từng bộ lọc.",
                    Toast.LENGTH_LONG
                ).show()
            } catch (failure: Throwable) {
                Toast.makeText(
                    context,
                    "Import LUT thất bại: " + (failure.message ?: "không rõ lỗi"),
                    Toast.LENGTH_LONG
                ).show()
            } finally {
                isImportingLut = false
            }
        }
    }

    FujiPanel(
        title = "SETTINGS · MENU",
        breadcrumb = "LUT",
        modifier = Modifier.fillMaxSize(),
        onBack = onBack
    ) {
        Column(
            Modifier.fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Text("LUT MANAGER", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            Text(
                "Nhập LUT .cube, LUT Canon RGB 33x33x33 (.bin), hoặc ZIP chứa tối đa 700 LUT .cube/.bin. Hỗ trợ ZIP lồng. LUT Log được giữ riêng, không áp nhầm lên JPEG sRGB.",
                color = FujiSkin.muted,
                fontSize = 10.sp
            )
            FujiSearchField(
                value = lutSearch,
                onValueChange = { lutSearch = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = "Tìm LUT theo tên hoặc nhóm"
            )
            FujiKey(
                if (isInstallingLicensedPack) "INSTALLING LICENSED PACK…" else "+ INSTALL FULL LICENSED FILTER / WATERMARK PACK",
                onClick = {
                    licensedPackPicker.launch(arrayOf("application/zip", "application/octet-stream", "*/*"))
                },
                enabled = !isInstallingLicensedPack && !isImportingLut,
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                "Installs all four licensed groups in private app storage. Verified PNG/CLU1 LUTs use the existing live-preview and photo-export pipeline. Vendor .so/model files are preserved for research and are not loaded by the camera.",
                color = FujiSkin.muted,
                fontSize = 9.sp
            )
            FujiKey(
                if (isImportingLut) "ĐANG NHẬP LUT…" else "+ IMPORT LUT",
                onClick = { lutPicker.launch(arrayOf("*/*")) },
                enabled = !isImportingLut && !isInstallingLicensedPack,
                modifier = Modifier.fillMaxWidth()
            )
            if (luts.isEmpty()) {
                EmptyNote("Chưa có LUT nào. Hỗ trợ .cube, Canon RGB .bin và ZIP chứa nhiều LUT.")
            } else {
                val matchingLuts = luts.filter {
                    lutSearch.isBlank() ||
                        it.name.contains(lutSearch.trim(), ignoreCase = true) ||
                        it.category.contains(lutSearch.trim(), ignoreCase = true)
                }
                Text(
                    "Hiển thị \${matchingLuts.size.coerceAtMost(100)} / \${matchingLuts.size} LUT khớp · Tổng \${luts.size}",
                    color = FujiSkin.muted,
                    fontSize = 9.sp,
                    modifier = Modifier.padding(vertical = 4.dp)
                )
                matchingLuts.take(100).forEach { entry ->
                    val active = activeLutIds.contains(entry.id)
                    Column(
                        Modifier.fillMaxWidth()
                            .background(FujiSkin.lcd)
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(entry.name, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                Text(
                                    (if (active) "Đã thêm · " else "Chưa thêm · ") + entry.category,
                                    color = FujiSkin.muted,
                                    fontSize = 8.sp
                                )
                            }
                            FujiSwitch(checked = active, onCheckedChange = {
                                setCustomCameraLutActive(context, entry.id, it)
                                activeLutIds = activeCustomCameraLutIds(context)
                            })
                            FujiKey(
                                "X",
                                onClick = { pendingDeleteLut = entry },
                                modifier = Modifier.width(34.dp).padding(start = 4.dp)
                            )
                        }
                        Box(
                            Modifier.fillMaxWidth().padding(top = 4.dp)
                                .height(0.6.dp).background(Color(0xFF2A383B))
                        )
                    }
                }
            }

            FujiKey(
                if (showRecipeCatalog) "HIDE LICENSED RECIPE CATALOG" else "BROWSE LICENSED RECIPE CATALOG · " + licensedRecipes.size,
                onClick = { showRecipeCatalog = !showRecipeCatalog },
                modifier = Modifier.fillMaxWidth()
            )
            if (showRecipeCatalog) {
                Text(
                    "Baibian recipe definitions and their preview references. A recipe is marked reference-only until its own native transform has a verified app adapter; the working PNG/CLU1 LUTs remain separately selectable above.",
                    color = FujiSkin.muted,
                    fontSize = 9.sp
                )
                val matchingRecipes = licensedRecipes.filter { entry ->
                    lutSearch.isBlank() ||
                        entry.displayName.contains(lutSearch.trim(), ignoreCase = true) ||
                        entry.category.contains(lutSearch.trim(), ignoreCase = true) ||
                        entry.groups.any { it.contains(lutSearch.trim(), ignoreCase = true) } ||
                        entry.sourceName.contains(lutSearch.trim(), ignoreCase = true) ||
                        entry.id.toString().contains(lutSearch.trim())
                }
                Text(
                    "Showing " + matchingRecipes.size.coerceAtMost(100) + " / " + matchingRecipes.size +
                        " matches · " + licensedRecipes.size + " recipes · " +
                        licensedRecipes.count { it.hasEffectParameters } + " with vendor parameters",
                    color = FujiSkin.muted,
                    fontSize = 9.sp
                )
                matchingRecipes.take(100).forEach { recipe ->
                    Column(
                        Modifier.fillMaxWidth()
                            .background(FujiSkin.lcd)
                            .padding(horizontal = 8.dp, vertical = 7.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                recipe.displayName,
                                color = Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f)
                            )
                            Text("#" + recipe.id, color = FujiSkin.muted, fontSize = 8.sp)
                        }
                        Text(
                            recipe.category + " · " + recipe.groups.joinToString(" / "),
                            color = FujiSkin.lcdGreen,
                            fontSize = 8.sp
                        )
                        Text(
                            recipe.scene + if (recipe.camera.isNotBlank()) " · " + recipe.camera else "",
                            color = FujiSkin.muted,
                            fontSize = 8.sp
                        )
                        Text(
                            recipe.processingStatus,
                            color = Color(0xFFFFC36D),
                            fontSize = 8.sp
                        )
                    }
                }
                if (matchingRecipes.size > 100) {
                    Text(
                        "Use search to narrow the remaining " + (matchingRecipes.size - 100) + " recipes.",
                        color = FujiSkin.muted,
                        fontSize = 8.sp
                    )
                }
            }
        }
    }

    pendingDeleteLut?.let { entry ->
        Dialog(onDismissRequest = { pendingDeleteLut = null }) {
            FujiPanel(title = "DELETE LUT", modifier = Modifier.width(340.dp)) {
                Text("Xóa LUT?", color = Color.White, fontWeight = FontWeight.Bold)
                Text(
                    "Bạn có chắc chắn muốn xóa LUT \"" + entry.name + "\"? LUT này cũng sẽ bị gỡ khỏi mục Bộ lọc.",
                    color = FujiSkin.muted,
                    fontSize = 10.sp,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FujiKey("HỦY", onClick = { pendingDeleteLut = null }, modifier = Modifier.weight(1f))
                    FujiKey("XÓA", onClick = {
                        deleteCustomCameraLut(context, entry.id)
                        luts = loadCustomCameraLuts(context)
                        activeLutIds = activeCustomCameraLutIds(context)
                        pendingDeleteLut = null
                    }, modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

private fun documentDisplayName(context: Context, uri: Uri): String {
    return runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null }
    }.getOrNull() ?: uri.lastPathSegment?.substringAfterLast('/') ?: uri.toString()
}

@Composable
private fun PageHeader(title: String, onBack: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title.uppercase(), color = FujiSkin.lcdGreen, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
        FujiKey("DISP/BACK", onClick = onBack, modifier = Modifier.width(82.dp))
    }
}

@Composable
private fun ToolToggle(
    title: String,
    description: String,
    icon: String,
    checked: Boolean,
    onChecked: (Boolean) -> Unit
) {
    val cardShape = RoundedCornerShape(9.dp)
    Row(
        Modifier.fillMaxWidth()
            .padding(bottom = 8.dp)
            .shadow(7.dp, cardShape)
            .clip(cardShape)
            .background(Brush.verticalGradient(listOf(FujiDepthTokens.keyTop, FujiDepthTokens.keyBottom)))
            .border(1.dp, FujiDepthTokens.highlight.copy(alpha = 0.78f), cardShape)
            .padding(horizontal = 11.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            Modifier.size(30.dp).clip(RoundedCornerShape(6.dp))
                .background(FujiDepthTokens.inset)
                .border(1.dp, FujiDepthTokens.highlight.copy(alpha = 0.55f), RoundedCornerShape(6.dp)),
            contentAlignment = Alignment.Center
        ) { FujiIconGlyph(icon, Modifier.size(17.dp), FujiSkin.orange) }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, color = Color(0xFFEAF2F1), fontWeight = FontWeight.SemiBold, fontSize = 11.sp, maxLines = 1)
            Text(
                description,
                color = Color(0xFF8FA3A0),
                fontSize = 9.sp,
                lineHeight = 12.sp,
                maxLines = 2,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )
        }
        FujiSwitch(checked = checked, onCheckedChange = onChecked)
    }
}

@Composable
private fun EmptyNote(text: String) {
    Text(text, color = FujiSkin.muted, fontSize = 10.sp, modifier = Modifier.padding(vertical = 8.dp))
}


