package com.example.camui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.provider.MediaStore
import android.os.Build
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun WatermarkPanelScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences("fujifilm_settings", Context.MODE_PRIVATE) }
    var enabled by remember { mutableStateOf(WatermarkPreferences.isEnabled(prefs)) }
    var layout by remember {
        mutableStateOf(
            WatermarkLayoutType.fromPreference(prefs.getString("watermark_template", "bar"))
                .let { if (it == WatermarkLayoutType.BLACK) WatermarkLayoutType.BAR else it }
        )
    }
    var invert by remember { mutableStateOf(prefs.getBoolean("watermark_invert", false)) }
    var sizeStep by remember { mutableStateOf(prefs.getInt("watermark_size_step", 0).coerceIn(-2, 2)) }
    var fields by remember {
        mutableStateOf(
            WatermarkFieldVisibility(
                cameraName = prefs.getBoolean("watermark_field_name", true),
                lens = prefs.getBoolean("watermark_field_lens", true),
                focalLength = prefs.getBoolean("watermark_field_focal", true),
                aperture = prefs.getBoolean("watermark_field_aperture", true),
                shutter = prefs.getBoolean("watermark_field_shutter", true),
                iso = prefs.getBoolean("watermark_field_iso", true),
                date = prefs.getBoolean("watermark_field_date", true),
                time = prefs.getBoolean("watermark_field_clock", false),
                location = prefs.getBoolean("watermark_field_location", true),
                filter = prefs.getBoolean("watermark_field_filter", true)
            )
        )
    }
    var locationEnabled by remember { mutableStateOf(prefs.getBoolean("watermark_location_enabled", true)) }
    var locationMode by remember { mutableStateOf(prefs.getString("watermark_location_mode", "PLACE") ?: "PLACE") }
    var trueFocal by remember { mutableStateOf(prefs.getBoolean("watermark_use_true_focal", false)) }
    val defaultModel = remember(context) {
        resolveWatermarkDeviceName(
            customName = null, marketName = null, globalDeviceName = null,
            manufacturer = Build.MANUFACTURER, model = Build.MODEL
        )
    }
    var customModel by remember(prefs, defaultModel) {
        mutableStateOf(
            (prefs.getString("watermark_custom_model", "") ?: "").takeIf { it.isNotBlank() }
                ?: defaultModel
        )
    }
    var saveMode by remember { mutableStateOf(prefs.getString("watermark_save_mode", "watermarked") ?: "watermarked") }
    var sourceBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }

    val settings = WatermarkLayoutSettings(
        layout = layout,
        sizeStep = sizeStep,
        invert = invert,
        fields = fields,
        locationEnabled = locationEnabled,
        locationMode = locationMode,
        useTrueFocalLength = trueFocal,
        customCameraName = customModel,
        saveMode = saveMode
    )
    val previewMetadata = WatermarkPhotoMetadata(
        cameraName = customModel.trim().ifBlank { defaultModel },
        lensName = "Main",
        focal35mm = "35mm",
        trueFocalLength = "23mm",
        aperture = "f/2.0",
        shutter = "1/125s",
        iso = "ISO 400",
        date = "2024.12.16",
        time = "14:32",
        location = "Winnipeg",
        coordinates = "49°53'N 97°08'W",
        filterName = "CLASSIC NEG.",
        filterCategory = "Classic",
        filterBadge = "CLASSIC\nNEG."
    )

    LaunchedEffect(Unit) {
        sourceBitmap = loadWatermarkPreviewPhoto(context)
    }
    LaunchedEffect(sourceBitmap, settings, customModel) {
        val source = sourceBitmap ?: return@LaunchedEffect
        val metadata = previewMetadata.copy(
            cameraName = customModel.trim()
        )
        val rendered = withContext(Dispatchers.IO) {
            WatermarkRenderer.renderPreview(context, source, settings, metadata, 1600)
        }
        val previous = previewBitmap
        previewBitmap = rendered
        if (previous != null && previous !== rendered && !previous.isRecycled) previous.recycle()
    }
    SideEffect {
        prefs.edit()
            .putString("watermark_template", WatermarkLayoutType.preferenceValue(layout))
            .putBoolean("watermark_invert", invert)
            .putInt("watermark_size_step", sizeStep)
            .putBoolean("watermark_field_name", fields.cameraName)
            .putBoolean("watermark_field_lens", fields.lens)
            .putBoolean("watermark_field_focal", fields.focalLength)
            .putBoolean("watermark_field_aperture", fields.aperture)
            .putBoolean("watermark_field_shutter", fields.shutter)
            .putBoolean("watermark_field_iso", fields.iso)
            .putBoolean("watermark_field_date", fields.date)
            .putBoolean("watermark_field_clock", fields.time)
            .putBoolean("watermark_field_location", fields.location)
            .putBoolean("watermark_field_filter", fields.filter)
            .putBoolean("watermark_location_enabled", locationEnabled)
            .putString("watermark_location_mode", locationMode)
            .putBoolean("watermark_use_true_focal", trueFocal)
            .putString("watermark_custom_model", customModel)
            .putString("watermark_save_mode", saveMode)
            .remove("watermark_story_916")
            .apply()
    }
    DisposableEffect(Unit) {
        onDispose {
            previewBitmap?.takeIf { !it.isRecycled }?.recycle()
            sourceBitmap?.takeIf { !it.isRecycled }?.recycle()
        }
    }

    FujiPanel(
        title = stringResource(R.string.watermark_panel_title),
        breadcrumb = stringResource(R.string.watermark_panel_breadcrumb),
        modifier = Modifier.fillMaxSize(),
        onBack = onBack,
        showHeader = false,
        showFooter = false,
        showFrame = false
    ) {
        Column(
            Modifier.fillMaxSize()
                .clip(RoundedCornerShape(12.dp))
                .background(Brush.verticalGradient(listOf(
                    ComposeColor(0xFF111719), ComposeColor(0xFF090D0F), ComposeColor(0xFF101518)
                )))
                .border(1.dp, ComposeColor(0xFF36454B), RoundedCornerShape(12.dp))
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                Modifier.fillMaxWidth().height(46.dp)
                    .shadow(7.dp, RoundedCornerShape(10.dp))
                    .clip(RoundedCornerShape(9.dp))
                    .background(Brush.horizontalGradient(listOf(
                        ComposeColor(0xFF273238), ComposeColor(0xFF151D21), ComposeColor(0xFF202A2E)
                    )))
                    .border(1.dp, ComposeColor(0xFF4B5B61), RoundedCornerShape(9.dp))
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
                    Text(
                        "FUJIFILM SIGNATURE STUDIO",
                        color = ComposeColor(0xFFF2F5F3),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.25.sp
                    )
                    Text(
                        "LIVE PREVIEW  ·  4:3  ·  VERSION 5.0.2",
                        color = ComposeColor(0xFF91A3A8),
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    )
                }
                FujiKey("QUAY LẠI", onClick = onBack, modifier = Modifier.width(94.dp).height(30.dp))
            }
            Row(
                Modifier.fillMaxWidth().weight(1f),
                horizontalArrangement = Arrangement.spacedBy(9.dp)
            ) {
            Column(
                Modifier.weight(1.05f).fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    stringResource(R.string.watermark_preview),
                    color = FujiSkin.muted,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold
                )
                Box(
                    Modifier.fillMaxHeight().weight(1f).aspectRatio(4f / 3f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Brush.verticalGradient(listOf(
                            ComposeColor(0xFF080A0C), ComposeColor(0xFF15191D), ComposeColor(0xFF090A0C)
                        )))
                        .border(1.dp, ComposeColor(0xFF465159), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    previewBitmap?.let {
                        Image(
                            bitmap = it.asImageBitmap(),
                            contentDescription = stringResource(R.string.watermark_preview),
                            modifier = Modifier.fillMaxSize(0.96f)
                                .shadow(12.dp, RoundedCornerShape(7.dp))
                                .clip(RoundedCornerShape(7.dp))
                                .border(1.dp, ComposeColor(0xFF68747B), RoundedCornerShape(7.dp)),
                            contentScale = ContentScale.Fit
                        )
                    } ?: Text(
                        stringResource(R.string.watermark_preview_loading),
                        color = ComposeColor.White,
                        fontSize = 10.sp
                    )
                }
            }
            Column(
                Modifier.weight(0.95f).fillMaxHeight()
                    .shadow(10.dp, RoundedCornerShape(14.dp))
                    .clip(RoundedCornerShape(14.dp))
                    .background(Brush.verticalGradient(listOf(
                        ComposeColor(0xFF202428), ComposeColor(0xFF15191C), ComposeColor(0xFF0D1012)
                    )))
                    .border(1.dp, ComposeColor(0xFF465159), RoundedCornerShape(14.dp))
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.watermark_enabled), color = ComposeColor.White, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.weight(1f))
                    Switch(checked = enabled, onCheckedChange = { next ->
                        enabled = next
                        if (!WatermarkPreferences.setEnabled(prefs, next)) {
                            android.util.Log.e("FUJI_WATERMARK", "Could not persist watermark_enabled=$next")
                        }
                    })
                    Text(
                        if (enabled) stringResource(R.string.watermark_status_on) else stringResource(R.string.watermark_status_off),
                        color = if (enabled) ComposeColor(0xFF55D58A) else FujiSkin.muted,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(stringResource(R.string.watermark_layout), color = FujiSkin.muted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    WatermarkLayoutType.values().filterNot { it == WatermarkLayoutType.BLACK }.forEach { item ->
                        val selected = layout == item
                        Button(
                            onClick = { layout = item },
                            modifier = Modifier.animateContentSize(tween(250)),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = stringResource(item.watermarkLayoutString()),
                                fontSize = 9.sp,
                                color = if (selected) ComposeColor.White else ComposeColor(0xFFD0D0D0)
                            )
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.watermark_invert), color = ComposeColor.White, fontSize = 10.sp)
                    Spacer(Modifier.weight(1f))
                    Switch(checked = invert, onCheckedChange = { invert = it })
                }
                Text(
                    stringResource(R.string.watermark_size_value, sizeStep),
                    color = ComposeColor.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Slider(
                    value = sizeStep.toFloat(),
                    onValueChange = { sizeStep = it.toInt().coerceIn(-2, 2) },
                    valueRange = -2f..2f,
                    steps = 3
                )
                Text(stringResource(R.string.watermark_fields), color = FujiSkin.muted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    WatermarkFieldRow(stringResource(R.string.watermark_field_model), fields.cameraName) { fields = fields.copy(cameraName = it) }
                    WatermarkFieldRow(stringResource(R.string.watermark_field_lens), fields.lens) { fields = fields.copy(lens = it) }
                    WatermarkFieldRow(stringResource(R.string.watermark_field_focal), fields.focalLength) { fields = fields.copy(focalLength = it) }
                    WatermarkFieldRow(stringResource(R.string.watermark_field_aperture), fields.aperture) { fields = fields.copy(aperture = it) }
                    WatermarkFieldRow(stringResource(R.string.watermark_field_shutter), fields.shutter) { fields = fields.copy(shutter = it) }
                    WatermarkFieldRow(stringResource(R.string.watermark_field_iso), fields.iso) { fields = fields.copy(iso = it) }
                    WatermarkFieldRow(stringResource(R.string.watermark_field_date), fields.date) { fields = fields.copy(date = it) }
                    WatermarkFieldRow(stringResource(R.string.watermark_field_time), fields.time) { fields = fields.copy(time = it) }
                    WatermarkFieldRow(stringResource(R.string.watermark_field_location), fields.location) { fields = fields.copy(location = it) }
                    WatermarkFieldRow(stringResource(R.string.watermark_field_filter), fields.filter) { fields = fields.copy(filter = it) }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.watermark_location), color = ComposeColor.White, fontSize = 10.sp)
                    Spacer(Modifier.weight(1f))
                    Switch(checked = locationEnabled, onCheckedChange = { locationEnabled = it })
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    WatermarkChoice(
                        selected = locationMode == "PLACE",
                        label = stringResource(R.string.watermark_location_place),
                        onClick = { locationMode = "PLACE" }
                    )
                    WatermarkChoice(
                        selected = locationMode == "COORDS",
                        label = stringResource(R.string.watermark_location_coords),
                        onClick = { locationMode = "COORDS" }
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.watermark_true_focal), color = ComposeColor.White, fontSize = 10.sp)
                    Spacer(Modifier.weight(1f))
                    Switch(checked = trueFocal, onCheckedChange = { trueFocal = it })
                }
                Text(stringResource(R.string.watermark_camera_name), color = ComposeColor.White, fontSize = 10.sp)
                TextField(
                    value = customModel,
                    onValueChange = { customModel = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text(stringResource(R.string.watermark_camera_name_hint)) },
                    colors = TextFieldDefaults.colors(
                        focusedTextColor = ComposeColor.White,
                        unfocusedTextColor = ComposeColor.White,
                        focusedContainerColor = ComposeColor(0xFF20282A),
                        unfocusedContainerColor = ComposeColor(0xFF20282A)
                    )
                )
                Text(stringResource(R.string.watermark_save_mode), color = ComposeColor.White, fontSize = 10.sp)
                WatermarkChoice(
                    selected = saveMode == "watermarked",
                    label = stringResource(R.string.watermark_save_only),
                    onClick = { saveMode = "watermarked" }
                )
                WatermarkChoice(
                    selected = saveMode == "both",
                    label = stringResource(R.string.watermark_save_both),
                    onClick = { saveMode = "both" }
                )
                Button(
                    onClick = {
                        enabled = true
                        layout = WatermarkLayoutType.BAR
                        invert = false
                        sizeStep = 0
                        fields = WatermarkFieldVisibility()
                        locationEnabled = true
                        locationMode = "PLACE"
                        trueFocal = false
                        customModel = defaultModel
                        saveMode = "watermarked"
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(stringResource(R.string.watermark_reset))
                }
            }
        }
    }
}

}

@Composable
private fun WatermarkFieldRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(7.dp))
            .background(ComposeColor(0xFF11191D))
            .border(1.dp, ComposeColor(0xFF2E3C42), RoundedCornerShape(7.dp))
            .padding(start = 10.dp, top = 1.dp, end = 5.dp, bottom = 1.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = ComposeColor(0xFFE1E7E5), fontSize = 9.sp, modifier = Modifier.weight(1f))
        Checkbox(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun WatermarkChoice(selected: Boolean, label: String, onClick: () -> Unit) {
    val shape = RoundedCornerShape(7.dp)
    Box(
        Modifier.shadow(if (selected) 5.dp else 1.dp, shape)
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    if (selected) listOf(ComposeColor(0xFF76502B), ComposeColor(0xFF3E2B1B))
                    else listOf(ComposeColor(0xFF293237), ComposeColor(0xFF151D21))
                )
            )
            .border(1.dp, if (selected) ComposeColor(0xFFFFB24A) else ComposeColor(0xFF465159), shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            color = if (selected) ComposeColor(0xFFFFE0B4) else ComposeColor(0xFFD0D8D8),
            fontSize = 8.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

private fun WatermarkLayoutType.watermarkLayoutString(): Int = when (this) {
    WatermarkLayoutType.BAR -> R.string.watermark_layout_bar
    WatermarkLayoutType.CAPTION -> R.string.watermark_layout_caption
    WatermarkLayoutType.GALLERY -> R.string.watermark_layout_gallery
    WatermarkLayoutType.BLACK -> R.string.watermark_layout_black
    WatermarkLayoutType.DOT_LIGHT -> R.string.watermark_layout_dot_light
    WatermarkLayoutType.DOT_DARK -> R.string.watermark_layout_dot_dark
    WatermarkLayoutType.SPLIT -> R.string.watermark_layout_split
    WatermarkLayoutType.PALETTE -> R.string.watermark_layout_palette
}

private suspend fun loadWatermarkPreviewPhoto(context: Context): Bitmap = withContext(Dispatchers.IO) {
    val uri = runCatching {
        context.contentResolver.query(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            arrayOf(MediaStore.Images.Media._ID),
            null,
            null,
            MediaStore.Images.Media.DATE_ADDED + " DESC"
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                val id = cursor.getLong(cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID))
                android.content.ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, id)
            } else null
        }
    }.getOrNull()
    val latest = uri?.let {
        runCatching {
            context.contentResolver.openInputStream(it)?.use { stream ->
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                stream.mark(Int.MAX_VALUE)
                BitmapFactory.decodeStream(stream, null, bounds)
                val maxSide = maxOf(bounds.outWidth, bounds.outHeight)
                var sample = 1
                while (maxSide / sample > 1600) sample *= 2
                val options = BitmapFactory.Options().apply {
                    inSampleSize = sample
                    inPreferredConfig = Bitmap.Config.RGB_565
                }
                context.contentResolver.openInputStream(it)?.use { input -> BitmapFactory.decodeStream(input, null, options) }
            }
        }.getOrNull()
    }
    latest?.let { bitmap ->
        val targetRatio = 4f / 3f
        val ratio = bitmap.width.toFloat() / bitmap.height.coerceAtLeast(1)
        val cropWidth: Int
        val cropHeight: Int
        if (ratio > targetRatio) {
            cropHeight = bitmap.height
            cropWidth = (cropHeight * targetRatio).roundToInt().coerceIn(1, bitmap.width)
        } else {
            cropWidth = bitmap.width
            cropHeight = (cropWidth / targetRatio).roundToInt().coerceIn(1, bitmap.height)
        }
        if (cropWidth == bitmap.width && cropHeight == bitmap.height) bitmap
        else Bitmap.createBitmap(
            bitmap, (bitmap.width - cropWidth) / 2, (bitmap.height - cropHeight) / 2,
            cropWidth, cropHeight
        ).also { if (!bitmap.isRecycled) bitmap.recycle() }
    } ?: Bitmap.createBitmap(960, 720, Bitmap.Config.RGB_565).also { bitmap ->
        Canvas(bitmap).drawColor(Color.rgb(8, 9, 11))
    }
}
