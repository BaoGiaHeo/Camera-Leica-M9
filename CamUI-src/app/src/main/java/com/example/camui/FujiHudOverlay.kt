package com.example.camui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale

/**
 * Reference-matched X-Half/Standard HUD overlay. It is a Compose-only layer:
 * it never reparents or transforms the CameraX PreviewView itself.
 */
@Composable
internal fun FujiViewfinderHud(
    modeLabel: String,
    shutterText: String,
    apertureText: String,
    evText: String,
    isoText: String,
    kelvinText: String,
    focusText: String,
    filterText: String,
    batteryPercent: Int,
    temperatureText: String,
    timeText: String,
    remainingText: String,
    flashText: String,
    onFlash: () -> Unit,
    evFraction: Float,
    showFocusSquare: Boolean = true,
    showExposureLadder: Boolean = false,
    modifier: Modifier = Modifier
) {
    val hudShadow = TextStyle(
        shadow = androidx.compose.ui.graphics.Shadow(
            color = Color.Black.copy(alpha = 0.96f),
            offset = Offset(0f, 1.5f),
            blurRadius = 3.5f
        )
    )
    Box(modifier.fillMaxSize()) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawRect(
                brush = Brush.verticalGradient(
                    0f to Color.Transparent,
                    0.66f to Color.Transparent,
                    1f to Color.Black.copy(alpha = 0.74f)
                )
            )
            val meterLeft = 4.dp.toPx()
            val meterTop = 48.dp.toPx()
            val meterHeight = (h - 132.dp.toPx()).coerceAtLeast(30.dp.toPx())
            val meterWidth = 5.dp.toPx()
            drawRoundRect(
                color = Color.White.copy(alpha = 0.28f),
                topLeft = Offset(meterLeft, meterTop),
                size = androidx.compose.ui.geometry.Size(meterWidth, meterHeight),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(meterWidth)
            )
            val fill = evFraction.coerceIn(0f, 1f)
            drawRoundRect(
                brush = Brush.verticalGradient(
                    listOf(Color(0xFF3BBF72), Color(0xFFF5B81C), Color(0xFFE35B42))
                ),
                topLeft = Offset(meterLeft, meterTop + meterHeight * (1f - fill)),
                size = androidx.compose.ui.geometry.Size(meterWidth, (meterHeight * fill).coerceAtLeast(1f)),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(meterWidth)
            )
            val gaugeHeight = 3.dp.toPx()
            drawRect(
                brush = Brush.horizontalGradient(
                    listOf(Color(0xFF2F78DE), Color(0xFF5BB9F3), Color(0xFF174A91))
                ),
                topLeft = Offset(0f, h - gaugeHeight),
                size = androidx.compose.ui.geometry.Size(w, gaugeHeight)
            )
            if (showFocusSquare) {
                val side = minOf(w * 0.25f, 92.dp.toPx())
                val left = (w - side) * 0.5f
                val top = (h - side) * 0.5f
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.94f),
                    topLeft = Offset(left, top),
                    size = androidx.compose.ui.geometry.Size(side, side),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(1.5.dp.toPx()),
                    style = Stroke(width = 1.5.dp.toPx())
                )
            }
        }
        Row(
            Modifier.align(Alignment.TopStart).padding(start = 12.dp, top = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                modeLabel,
                color = Color.White,
                fontFamily = FujiHtmlTypography.osd,
                fontSize = 17.sp,
                fontWeight = FontWeight.Normal,
                style = hudShadow,
                maxLines = 1
            )
            Text(
                "AF",
                color = Color.White,
                fontFamily = FujiHtmlTypography.condensed,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color.Black.copy(alpha = 0.52f))
                    .padding(horizontal = 5.dp, vertical = 1.dp)
            )
        }
        Column(
            Modifier.align(Alignment.TopEnd).padding(end = 10.dp, top = 10.dp),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(
                    Modifier.size(30.dp, 13.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(Color.Black.copy(alpha = 0.46f))
                ) {
                    Box(
                        Modifier.padding(2.dp).fillMaxWidth()
                            .clip(RoundedCornerShape(2.dp))
                            .background(Color.White.copy(alpha = 0.18f))
                    ) {
                        Box(
                            Modifier.fillMaxWidth(batteryPercent.coerceIn(0, 100) / 100f)
                                .background(
                                    if (batteryPercent <= 15) Color(0xFFFF795D)
                                    else Color(0xFF9FE2B6)
                                )
                        )
                    }
                }
                Text(
                    batteryPercent.coerceIn(0, 100).toString() + "%",
                    color = Color.White,
                    fontFamily = FujiHtmlTypography.osd,
                    fontSize = 13.sp,
                    style = hudShadow
                )
            }
            Text(
                temperatureText,
                color = Color.White,
                fontFamily = FujiHtmlTypography.osd,
                fontSize = 11.sp,
                style = hudShadow,
                maxLines = 1
            )
            Box(
                Modifier.clip(RoundedCornerShape(5.dp))
                    .background(Color.Black.copy(alpha = 0.56f))
                    .clickable(onClick = onFlash)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    flashText,
                    color = Color(0xFFFFC77A),
                    fontFamily = FujiHtmlTypography.filter,
                    fontSize = 11.sp,
                    style = hudShadow,
                    maxLines = 1
                )
            }
        }
        if (showExposureLadder) {
            Box(
                Modifier.align(Alignment.CenterStart)
                    .padding(start = 8.dp)
                    .size(width = 43.dp, height = 180.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color.Black.copy(alpha = 0.42f))
                    .padding(horizontal = 6.dp, vertical = 5.dp)
            ) {
                Column(
                    Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.Start
                ) {
                    Text("±", color = Color.White, fontFamily = FujiHtmlTypography.condensed, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    listOf("+3", "+2", "+1", "0", "−1", "−2", "−3").forEach { step ->
                        Text(step, color = Color.White.copy(alpha = 0.88f), fontFamily = FujiHtmlTypography.osd, fontSize = 10.sp, maxLines = 1)
                    }
                }
                Canvas(Modifier.fillMaxSize()) {
                    val y = size.height * (1f - evFraction.coerceIn(0f, 1f))
                    drawLine(
                        Color.White,
                        Offset(0f, y),
                        Offset(size.width, y),
                        strokeWidth = 2.dp.toPx()
                    )
                }
            }
        }
        Text(
            timeText,
            color = Color.White.copy(alpha = 0.92f),
            fontFamily = FujiHtmlTypography.osd,
            fontSize = 11.sp,
            style = hudShadow,
            modifier = Modifier.align(Alignment.TopStart).padding(start = 12.dp, top = 34.dp)
        )
        Column(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.30f), Color.Black.copy(alpha = 0.84f))
                    )
                )
                .padding(start = 12.dp, end = 12.dp, top = 22.dp, bottom = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                HudReadout("SS", shutterText)
                HudReadout("F", apertureText)
                HudReadout("EV", evText)
                HudReadout("ISO", isoText)
                HudReadout("K", kelvinText)
            }
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    filterText,
                    color = Color.White,
                    fontFamily = FujiHtmlTypography.filter,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                    style = hudShadow
                )
                Text(
                    focusText,
                    color = Color(0xFFFFC77A),
                    fontFamily = FujiHtmlTypography.osd,
                    fontSize = 11.sp,
                    maxLines = 1,
                    style = hudShadow
                )
                Text(
                    remainingText,
                    color = Color(0xFF86E5DF),
                    fontFamily = FujiHtmlTypography.osd,
                    fontSize = 11.sp,
                    maxLines = 1,
                    style = hudShadow
                )
            }
        }
    }
}

@Composable
private fun HudReadout(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
        Text(
            label,
            color = Color(0xFFF6A45A),
            fontFamily = FujiHtmlTypography.condensed,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
        Text(
            value,
            color = Color.White,
            fontFamily = FujiHtmlTypography.osd,
            fontSize = 16.sp,
            fontWeight = FontWeight.Normal,
            maxLines = 1
        )
    }
}

/**
 * Standard CameraUi adapter. CameraUi.kt is generated from the compressed Fuji
 * reference archive during preBuild, so the adapter keeps the new HUD outside
 * that generated source and is called by the generator's stable HUD insertion point.
 */
@Composable
internal fun FujiStandardHud(
    state: CameraUiState,
    onFlash: () -> Unit
) {
    val evRange = (state.evMax - state.evMin).coerceAtLeast(0.01f)
    val filterName = state.filterRows.firstOrNull { it.first == state.activeFilterId }?.second
        ?: state.activeFilterId
    FujiViewfinderHud(
        modeLabel = "STANDARD",
        shutterText = state.ss.value,
        apertureText = state.fNumber,
        evText = if (state.ev == 0f) "±0.0" else String.format(Locale.US, "%+.1f", state.ev),
        isoText = state.iso.value.removePrefix("ISO").trim(),
        kelvinText = state.kelvin.removeSuffix("K"),
        focusText = state.focusText,
        filterText = filterName,
        batteryPercent = state.batteryPct,
        temperatureText = "NHIỆT ${state.tempC}°C",
        timeText = state.cameraSummary.getOrNull(1) ?: "",
        remainingText = state.cameraSummary.getOrNull(2) ?: "—",
        flashText = when {
            state.torchEnabled -> "LED ON"
            state.flashPulseEnabled -> "FLASH AUTO"
            else -> "FLASH OFF"
        },
        onFlash = onFlash,
        evFraction = ((state.ev - state.evMin) / evRange).coerceIn(0f, 1f),
        showFocusSquare = false,
        showExposureLadder = true,
        modifier = Modifier.fillMaxSize()
    )
}
