package com.example.camui

import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Environment
import android.os.StatFs
import android.text.format.Formatter
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

private data class ActivationDeviceSnapshot(
    val usedBytes: Long,
    val freeBytes: Long,
    val totalBytes: Long,
    val batteryPercent: Int?,
    val charging: Boolean
)

private fun readActivationDeviceSnapshot(context: android.content.Context): ActivationDeviceSnapshot {
    val storage = runCatching {
        val stats = StatFs(Environment.getDataDirectory().absolutePath)
        val total = stats.totalBytes.coerceAtLeast(0L)
        val free = stats.availableBytes.coerceAtLeast(0L).coerceAtMost(total)
        ActivationDeviceSnapshot(
            usedBytes = (total - free).coerceAtLeast(0L),
            freeBytes = free,
            totalBytes = total,
            batteryPercent = null,
            charging = false
        )
    }.getOrElse {
        ActivationDeviceSnapshot(0L, 0L, 0L, null, false)
    }

    val batteryIntent = runCatching {
        context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    }.getOrNull()
    val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
    val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
    val percent = if (level >= 0 && scale > 0) {
        ((level * 100f) / scale).toInt().coerceIn(0, 100)
    } else {
        val manager = context.getSystemService(android.content.Context.BATTERY_SERVICE) as? BatteryManager
        manager?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
            ?.takeIf { it in 0..100 }
    }
    val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
    val plugged = batteryIntent?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0
    val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
        status == BatteryManager.BATTERY_STATUS_FULL || plugged != 0

    return storage.copy(batteryPercent = percent, charging = charging)
}

@Composable
internal fun ActivationScreen(onComplete: () -> Unit) {
    val context = LocalContext.current
    var step by remember { mutableIntStateOf(0) }
    var selectedLanguage by remember { mutableStateOf(AppLanguageManager.currentLanguage) }
    val device = remember(context) { readActivationDeviceSnapshot(context) }
    val orange = FujiSkin.orange
    val border = Color(0xFF465154)
    val panel = Color(0xFF111719)
    val muted = Color(0xFF9CA7AA)
    val warning = Color(0xFFFF4A3D)

    BackHandler(enabled = step > 0) {
        step = 0
    }

    LaunchedEffect(step) {
        if (step == 1) {
            delay(2_500L)
            if (step == 1) step = 2
        }
    }

    val used = Formatter.formatFileSize(context, device.usedBytes)
    val free = Formatter.formatFileSize(context, device.freeBytes)
    val total = Formatter.formatFileSize(context, device.totalBytes)
    val battery = device.batteryPercent?.let { "$it%" } ?: "--"
    val lowStorage = device.totalBytes > 0L && device.freeBytes < 1L * 1024L * 1024L * 1024L
    val lowBattery = !device.charging && (device.batteryPercent ?: 100) < 20

    Box(
        Modifier.fillMaxSize()
            .background(Brush.radialGradient(listOf(FujiDepthTokens.screenCenter, FujiDepthTokens.screenEdge)))
            .padding(18.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            Modifier.fillMaxWidth().widthIn(max = 920.dp)
                .shadow(14.dp, RoundedCornerShape(14.dp))
                .clip(RoundedCornerShape(14.dp))
                .background(Brush.verticalGradient(listOf(FujiDepthTokens.bodyTop, Color(0xFF1A1D1F), FujiDepthTokens.bodyBottom)))
                .border(1.dp, FujiDepthTokens.highlight, RoundedCornerShape(14.dp))
                .padding(horizontal = 22.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                stringResource(R.string.app_name),
                color = Color(0xFFF2F3F2),
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp,
                fontFamily = FujiTypography.uiFont
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                repeat(3) { index ->
                    Box(
                        Modifier.size(7.dp)
                            .background(if (index == step) orange else Color(0xFF394347), CircleShape)
                    )
                }
            }
            Box(
                Modifier.fillMaxWidth().weight(1f)
                    .shadow(6.dp, RoundedCornerShape(10.dp))
                    .clip(RoundedCornerShape(10.dp))
                    .background(FujiDepthTokens.inset)
                    .border(1.dp, FujiDepthTokens.highlight.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
                    .clickable(enabled = step == 1) { step = 2 }
                    .padding(horizontal = 24.dp, vertical = 14.dp),
                contentAlignment = Alignment.Center
            ) {
                when (step) {
                    0 -> Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            stringResource(R.string.activation_step_language),
                            color = Color.White,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FujiTypography.uiFont
                        )
                        Text(
                            stringResource(R.string.activation_language_description),
                            color = muted,
                            fontSize = 12.sp,
                            fontFamily = FujiTypography.uiFont
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            ActivationChoice(
                                label = stringResource(R.string.language_english),
                                selected = selectedLanguage == "en",
                                onClick = {
                                    selectedLanguage = "en"
                                    AppLanguageManager.setLanguage(context, "en")
                                    step = 1
                                }
                            )
                            ActivationChoice(
                                label = stringResource(R.string.language_vietnamese),
                                selected = selectedLanguage == "vi",
                                onClick = {
                                    selectedLanguage = "vi"
                                    AppLanguageManager.setLanguage(context, "vi")
                                    step = 1
                                }
                            )
                        }
                    }
                    1 -> Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            stringResource(R.string.activation_step_storage),
                            color = Color.White,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FujiTypography.uiFont
                        )
                        Text(
                            stringResource(
                                R.string.activation_storage_stats,
                                used,
                                free,
                                total
                            ),
                            color = Color(0xFFF2F2F2),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = FujiTypography.uiFont
                        )
                        Text(
                            stringResource(R.string.activation_battery_value, battery) +
                                if (device.charging) "  ⚡" else "",
                            color = if (lowBattery) warning else Color(0xFFF2F2F2),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FujiTypography.uiFont
                        )
                        if (lowStorage) {
                            Text(
                                stringResource(R.string.activation_storage_warning),
                                color = warning,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FujiTypography.uiFont
                            )
                        }
                        if (lowBattery) {
                            Text(
                                stringResource(R.string.activation_battery_warning),
                                color = warning,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FujiTypography.uiFont
                            )
                        }
                        Text(
                            stringResource(R.string.activation_storage_continue),
                            color = orange,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = FujiTypography.uiFont
                        )
                    }
                    else -> Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            stringResource(R.string.activation_step_publisher),
                            color = Color.White,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FujiTypography.uiFont
                        )
                        Text(
                            stringResource(R.string.activation_publisher),
                            color = orange,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FujiTypography.uiFont
                        )
                    }
                }
            }
            if (step == 2) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ActivationAction(
                        label = stringResource(R.string.activation_back),
                        selected = false,
                        onClick = { step = 0 }
                    )
                    ActivationAction(
                        label = stringResource(R.string.activation_ok),
                        selected = true,
                        onClick = onComplete
                    )
                }
            } else {
                Spacer(Modifier.size(1.dp))
            }
        }
    }
}

@Composable
private fun ActivationChoice(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.widthIn(min = 150.dp)
            .shadow(if (selected) 8.dp else 3.dp, RoundedCornerShape(9.dp))
            .clip(RoundedCornerShape(9.dp))
            .background(
                Brush.verticalGradient(
                    if (selected) listOf(Color(0xFF69431F), Color(0xFF241A10))
                    else listOf(FujiDepthTokens.keyTop, FujiDepthTokens.keyBottom)
                ),
                RoundedCornerShape(9.dp)
            )
            .border(1.dp, if (selected) FujiSkin.orange else FujiDepthTokens.highlight, RoundedCornerShape(9.dp))
            .clickable(onClick = onClick).padding(horizontal = 18.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            color = if (selected) FujiSkin.orange else Color.White,
            fontWeight = FontWeight.Bold,
            fontFamily = FujiTypography.uiFont
        )
    }
}

@Composable
private fun ActivationAction(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.widthIn(min = 84.dp)
            .shadow(if (selected) 7.dp else 2.dp, RoundedCornerShape(8.dp))
            .clip(RoundedCornerShape(8.dp))
            .background(
                Brush.verticalGradient(
                    if (selected) listOf(Color(0xFF69431F), Color(0xFF241A10))
                    else listOf(FujiDepthTokens.keyTop, FujiDepthTokens.keyBottom)
                )
            )
            .border(1.dp, if (selected) FujiSkin.orange else FujiDepthTokens.highlight, RoundedCornerShape(8.dp))
            .clickable(onClick = onClick).padding(horizontal = 18.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            color = if (selected) FujiSkin.orange else Color.White,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FujiTypography.uiFont
        )
    }
}
