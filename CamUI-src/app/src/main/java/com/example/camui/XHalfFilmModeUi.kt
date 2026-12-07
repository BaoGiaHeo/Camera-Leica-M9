package com.example.camui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

@Composable
internal fun XHalfFilmModeUi(
    modifier: Modifier = Modifier,
    remainingShots: Int,
    capturedFrames: Int,
    batteryPercent: Int,
    isoValue: Int,
    fNumber: String,
    manualFocusMode: Boolean,
    focusStatus: Int,
    focusFraction: Float,
    maximumFocusDiopters: Float,
    watermarkEnabled: Boolean,
    captureFlashVisible: Boolean,
    flashText: String,
    onFlash: () -> Unit,
    onWatermarkToggle: () -> Unit,
    onToggleFocusMode: () -> Unit,
    onSelectDistance: (Float) -> Unit,
    onFocusChange: (Float) -> Unit,
    onFocusFinished: () -> Unit
) {
    var clockNow by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1_000L)
            clockNow = System.currentTimeMillis()
        }
    }
    val timeText = remember(clockNow) { SimpleDateFormat("HH:mm:ss", Locale.US).format(Date(clockNow)) }
    val dateText = remember(clockNow) { SimpleDateFormat("dd''MM yyyy", Locale.US).format(Date(clockNow)) }
    val stopFractions = remember(maximumFocusDiopters) {
        XHalfModePolicy.FILM_FOCUS_METERS.map {
            XHalfModePolicy.focusFractionForDistance(it, maximumFocusDiopters)
        }
    }
    val activeDistanceStop = nearestStopIndex(focusFraction, stopFractions)
    val distanceIcons = listOf("●", "◉", "●●", "⌁")
    val distanceLabels = listOf("NEAR", "PORTRAIT", "GROUP", "LAND")

    CompositionLocalProvider(
        LocalTextStyle provides LocalTextStyle.current.copy(fontFamily = FujiHtmlTypography.condensed)
    ) {
        Box(
        modifier.fillMaxSize()
            .clip(RoundedCornerShape(3.dp))
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF050607), Color(0xFF111415), Color(0xFF060808))
                )
            )
    ) {
        // The parent X-Half host keeps one PreviewView attached behind this opaque HUD.
        // Do not create a second AndroidView while AnimatedContent changes interfaces.
        Box(
            Modifier.fillMaxSize()
                .background(
                    Brush.linearGradient(
                        listOf(Color.White.copy(alpha = 0.045f), Color.Transparent, Color.Transparent)
                    )
                )
        )
        XHalfFilmLcdPanel(
            remainingShots = remainingShots,
            capturedFrames = capturedFrames,
            batteryPercent = batteryPercent,
            isoValue = isoValue,
            fNumber = fNumber,
            timeText = timeText,
            dateText = dateText,
            flashText = flashText,
            onFlash = onFlash,
            modifier = Modifier.offset(18.dp, 20.dp).size(292.dp, 114.dp)
        )

        XHalfAfMfSwitch(
            manual = manualFocusMode,
            enabled = maximumFocusDiopters > 0f,
            onToggle = onToggleFocusMode,
            modifier = Modifier.offset(22.dp, 158.dp).size(123.dp, 62.dp)
        )
        // Small AF status lens beside the AF/MF rocker.
        XHalfFocusStatusIndicator(
            focusStatus = focusStatus,
            modifier = Modifier.offset(151.dp, 176.dp).size(25.dp)
        )

        Box(
            Modifier.offset(217.dp, 158.dp).size(72.dp)
                .shadow(5.dp, CircleShape, clip = false)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(Color(0xFF343638), Color(0xFF17191A), Color(0xFF070809))
                    )
                )
                .border(1.dp, Color(0xFF606469), CircleShape)
                .animaTClickable(onClick = onWatermarkToggle),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    Modifier.size(18.dp).clip(CircleShape)
                        .background(if (watermarkEnabled) Color(0xFFF5B81C) else Color(0xFF6D6510))
                        .then(
                            if (watermarkEnabled) Modifier.border(
                                1.dp, Color(0xFFFFE4A1), CircleShape
                            ) else Modifier
                        )
                        .shadow(if (watermarkEnabled) 8.dp else 0.dp, CircleShape)
                )
                Text(
                    "DATE",
                    color = if (watermarkEnabled) Color(0xFFFFD66D) else Color(0xFF929A96),
                    fontSize = 8.sp,
                    fontFamily = FujiHtmlTypography.filter,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.6.sp,
                    maxLines = 1
                )
            }
        }

        Row(
            Modifier.offset(20.dp, 224.dp).size(288.dp, 46.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            distanceIcons.forEachIndexed { index, icon ->
                val selected = manualFocusMode && activeDistanceStop == index
                Column(
                    Modifier.size(44.dp, 46.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(
                            Brush.verticalGradient(
                                if (selected) listOf(Color(0xFF343A38), Color(0xFF171B1A))
                                else listOf(Color(0xFF242829), Color(0xFF0D1011))
                            )
                        )
                        .border(
                            1.dp,
                            if (selected) XHalfPalette.fujiGold else Color(0xFF4D5558),
                            RoundedCornerShape(7.dp)
                        )
                        .animaTClickable(enabled = maximumFocusDiopters > 0f) {
                            onSelectDistance(XHalfModePolicy.FILM_FOCUS_METERS[index])
                        }
                        .padding(vertical = 2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        icon,
                        color = if (selected) Color(0xFFFFD66D) else Color(0xFFD7DCDA),
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1
                    )
                    Text(
                        distanceLabels[index],
                        color = if (selected) Color(0xFFFFD66D) else Color(0xFF929A96),
                        fontSize = 6.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.2.sp,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }

        XHalfFilmFocusTrack(
            fraction = focusFraction,
            stopFractions = stopFractions,
            manual = manualFocusMode,
            onValueChange = onFocusChange,
            onFinished = onFocusFinished,
            modifier = Modifier.offset(18.dp, 276.dp).size(292.dp, 128.dp)
        )

        Text(
            if (manualFocusMode) "MF · FOUR SNAP DISTANCES" else "AF · AUTO FOCUS",
            color = if (manualFocusMode) Color(0xFFFFD36A) else Color(0xFFAEB6B2),
            fontSize = 8.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 0.7.sp,
            modifier = Modifier.offset(18.dp, 424.dp)
        )

        androidx.compose.animation.AnimatedVisibility(
            visible = captureFlashVisible,
            enter = androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(25)),
            exit = androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(145)),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(Modifier.fillMaxSize().background(Color.White.copy(alpha = 0.30f)))
        }
    }
    }
}

@Composable
private fun XHalfFilmLcdPanel(
    remainingShots: Int,
    capturedFrames: Int,
    batteryPercent: Int,
    isoValue: Int,
    fNumber: String,
    timeText: String,
    dateText: String,
    flashText: String,
    onFlash: () -> Unit,
    modifier: Modifier = Modifier
) {
    val remainingText = XHalfModePolicy.formatRemainingFrames(remainingShots)
    val frameText = XHalfModePolicy.formatFilmFrameCounter(capturedFrames)
    val battery = batteryPercent.coerceIn(0, 100)
    Column(
        modifier.shadow(8.dp, RoundedCornerShape(16.dp), clip = false)
            .clip(RoundedCornerShape(16.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFFC0C99E), Color(0xFFA5B18A), Color(0xFF899572))))
            .border(1.dp, Color(0xFFE3E9CB), RoundedCornerShape(16.dp))
            .padding(12.dp)
    ) {
        // LCD glass and recessed inner bezel.
        Box(
            Modifier.fillMaxSize().clip(RoundedCornerShape(9.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFFB4BE91), Color(0xFF9EA97D))))
                .border(1.dp, Color(0xFF65704F).copy(alpha = 0.52f), RoundedCornerShape(9.dp))
                .padding(horizontal = 10.dp, vertical = 7.dp)
        ) {
            Column(Modifier.fillMaxSize()) {
                Row(
                    Modifier.fillMaxWidth().weight(0.42f),
                    verticalAlignment = Alignment.Top
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            LcdBatteryBars(battery)
                            Text("ISO ${isoValue.takeIf { it > 0 } ?: 100}", color = XHalfPalette.lcdInk, fontSize = 12.sp, fontWeight = FontWeight.Black, fontFamily = FujiHtmlTypography.lcd)
                        }
                        Text("BATTERY", color = XHalfPalette.lcdInk.copy(alpha = 0.66f), fontSize = 7.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                        Row(
                            Modifier.clip(RoundedCornerShape(4.dp))
                                .animaTClickable(onClick = onFlash)
                                .padding(horizontal = 3.dp, vertical = 1.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text("⚡︎", color = XHalfPalette.lcdInk, fontSize = 11.sp, fontWeight = FontWeight.Black)
                            Text(
                                flashText.removePrefix("FLASH ").uppercase(Locale.US),
                                color = XHalfPalette.lcdInk,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = FujiHtmlTypography.lcd,
                                maxLines = 1
                            )
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    Column(
                        Modifier.width(96.dp).padding(end = 2.dp),
                        horizontalAlignment = Alignment.End
                    ) {
                        Text("REMAIN", color = XHalfPalette.lcdInk.copy(alpha = 0.70f), fontSize = 7.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                        LcdSevenSegmentText(
                            value = remainingText,
                            color = XHalfPalette.lcdInk,
                            digitWidth = if (remainingText.length >= 4) 16.dp else 19.dp,
                            digitHeight = if (remainingText.length >= 4) 26.dp else 31.dp,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                Row(
                    Modifier.fillMaxWidth().weight(0.58f),
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column(
                        Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            fNumber.takeIf { it.isNotBlank() } ?: "F2.8",
                            color = XHalfPalette.lcdInk,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = FujiHtmlTypography.lcd
                        )
                        Text(timeText, color = XHalfPalette.lcdInk, fontSize = 12.sp, fontWeight = FontWeight.Bold, fontFamily = FujiHtmlTypography.lcd)
                        Text(dateText, color = XHalfPalette.lcdInk.copy(alpha = 0.82f), fontSize = 9.sp, fontWeight = FontWeight.Bold, fontFamily = FujiHtmlTypography.lcd)
                    }
                    Box(
                        Modifier.size(76.dp).shadow(2.dp, RoundedCornerShape(8.dp))
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF9EAA7A))
                            .border(1.dp, Color(0xFF505A3D).copy(alpha = 0.8f), RoundedCornerShape(8.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        AnimatedContent(
                            targetState = frameText,
                            transitionSpec = {
                                (slideInVertically(tween(210)) { height -> height } + fadeIn(tween(160))) togetherWith
                                    (slideOutVertically(tween(180)) { height -> -height } + fadeOut(tween(140)))
                            },
                            label = "film-frame-flip"
                        ) { target ->
                            LcdSevenSegmentText(
                                value = target,
                                color = XHalfPalette.lcdInk,
                                digitWidth = 27.dp,
                                digitHeight = 41.dp
                            )
                        }
                    }
                }
            }
            Box(
                Modifier.fillMaxSize().background(
                    Brush.linearGradient(
                        listOf(Color.White.copy(alpha = 0.12f), Color.Transparent, Color.Transparent)
                    )
                )
            )
        }
    }
}

@Composable
private fun LcdSevenSegmentText(
    value: String,
    color: Color,
    digitWidth: androidx.compose.ui.unit.Dp,
    digitHeight: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier
) {
    Row(
        modifier,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        value.forEach { character ->
            when {
                character in '0'..'9' -> {
                    Canvas(Modifier.width(digitWidth).height(digitHeight)) {
                        val bar = (size.width * 0.13f).coerceAtLeast(1.dp.toPx())
                        val left = bar
                        val right = size.width - bar
                        val top = bar
                        val middle = size.height / 2f
                        val bottom = size.height - bar
                        val segments = listOf(
                            Offset(left, top) to Offset(right, top),        // A
                            Offset(right, top) to Offset(right, middle),    // B
                            Offset(right, middle) to Offset(right, bottom),  // C
                            Offset(left, bottom) to Offset(right, bottom),  // D
                            Offset(left, middle) to Offset(left, bottom),   // E
                            Offset(left, top) to Offset(left, middle),      // F
                            Offset(left, middle) to Offset(right, middle)   // G
                        )
                        val active = when (character) {
                            '0' -> setOf(0, 1, 2, 3, 4, 5)
                            '1' -> setOf(1, 2)
                            '2' -> setOf(0, 1, 6, 4, 3)
                            '3' -> setOf(0, 1, 6, 2, 3)
                            '4' -> setOf(5, 6, 1, 2)
                            '5' -> setOf(0, 5, 6, 2, 3)
                            '6' -> setOf(0, 5, 6, 4, 3, 2)
                            '7' -> setOf(0, 1, 2)
                            '8' -> setOf(0, 1, 2, 3, 4, 5, 6)
                            else -> setOf(0, 1, 2, 3, 5, 6)
                        }
                        segments.forEachIndexed { segmentIndex, segment ->
                            drawLine(
                                color = color.copy(alpha = if (segmentIndex in active) 0.88f else 0.08f),
                                start = segment.first,
                                end = segment.second,
                                strokeWidth = bar,
                                cap = StrokeCap.Round
                            )
                        }
                    }
                }
                character == '.' -> {
                    Box(
                        Modifier.width(5.dp).height(6.dp),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        Box(Modifier.size(4.dp).background(color.copy(alpha = 0.9f), CircleShape))
                    }
                }
                else -> {
                    Text(
                        character.toString(),
                        color = color,
                        fontSize = (digitHeight.value * 0.62f).sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = FujiHtmlTypography.lcd,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

@Composable
private fun LcdBatteryBars(percent: Int) {
    val active = when {
        percent < 10 -> 1
        percent < 20 -> 2
        else -> 3
    }
    Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.Bottom) {
        repeat(3) { index ->
            Box(
                Modifier.width(6.dp).height((7 + index * 3).dp)
                    .background(
                        if (index < active) XHalfPalette.lcdInk
                        else XHalfPalette.lcdInk.copy(alpha = 0.12f),
                        RoundedCornerShape(1.dp)
                    )
            )
        }
    }
}

@Composable
private fun XHalfAfMfSwitch(
    manual: Boolean,
    enabled: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    Row(
        modifier.clip(RoundedCornerShape(10.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFF2E3433), Color(0xFF151A19))))
            .border(1.dp, Color(0xFF68716E), RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("AF", color = if (!manual) Color.White else Color(0xFF8C9691), fontSize = 11.sp, fontWeight = FontWeight.Black)
        BoxWithConstraints(
            Modifier.weight(1f).height(44.dp)
                .animaTClickable(enabled = enabled) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onToggle()
                },
            contentAlignment = Alignment.CenterStart
        ) {
            Box(
                Modifier.fillMaxWidth().height(30.dp).clip(CircleShape)
                    .background(Color(0xFF0B0E0D))
                    .border(1.dp, Color(0xFF59625F), CircleShape)
            )
            val knobX by animateDpAsState(
                targetValue = if (manual) (maxWidth - 28.dp).coerceAtLeast(2.dp) else 2.dp,
                animationSpec = androidx.compose.animation.core.tween(180),
                label = "xhalf-af-mf-knob"
            )
            Box(
                Modifier.align(Alignment.CenterStart).offset(x = knobX).size(25.dp)
                    .shadow(4.dp, CircleShape)
                    .clip(CircleShape)
                    .background(Brush.verticalGradient(listOf(Color(0xFFD8DDD8), Color(0xFF535B57))))
                    .border(1.dp, Color(0xFFEEF0EA), CircleShape)
            )
        }
        Text("MF", color = if (manual) XHalfPalette.fujiGold else Color(0xFF8C9691), fontSize = 11.sp, fontWeight = FontWeight.Black)
    }
}

@Composable
private fun XHalfDistanceModeButton(
    label: String,
    icon: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier.height(55.dp).clip(RoundedCornerShape(8.dp))
            .animaTClickable(enabled = enabled, onClick = onClick)
            .graphicsLayer { alpha = if (enabled) 1f else 0.38f }
            .background(if (selected) Color(0xFF323A37) else Color(0xFF171D1B))
            .border(1.dp, if (selected) Color(0xFFFFD05E) else Color(0xFF49534E), RoundedCornerShape(8.dp))
            .padding(horizontal = 3.dp, vertical = 3.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(icon, color = if (selected) Color.White else Color(0xFFB8C0BC), fontSize = 19.sp, fontWeight = FontWeight.Black)
        Text(label, color = if (selected) Color(0xFFF0D18A) else Color(0xFF8D9691), fontSize = 7.sp, fontWeight = FontWeight.Black, maxLines = 1)
        Box(Modifier.size(5.dp).background(if (selected) XHalfPalette.fujiGold else Color.Transparent, CircleShape))
    }
}

@Composable
private fun XHalfFilmFocusTrack(
    fraction: Float,
    stopFractions: List<Float>,
    manual: Boolean,
    onValueChange: (Float) -> Unit,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val currentOnValueChange by rememberUpdatedState(onValueChange)
    val currentOnFinished by rememberUpdatedState(onFinished)
    Column(
        modifier.clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF090C0B))
            .border(1.dp, Color(0xFF515A56), RoundedCornerShape(10.dp))
            .padding(horizontal = 9.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        val animatedFraction by animateFloatAsState(
            targetValue = fraction.coerceIn(0f, 1f),
            animationSpec = androidx.compose.animation.core.tween(170),
            label = "xhalf-film-focus-stop"
        )
        BoxWithConstraints(
            Modifier.fillMaxWidth().weight(1f)
                .pointerInput(manual) {
                    if (manual) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val thumbRadius = 28.dp.toPx()
                            val travel = (size.width - thumbRadius * 2f).coerceAtLeast(1f)
                            fun update(x: Float) {
                                currentOnValueChange(((x - thumbRadius) / travel).coerceIn(0f, 1f))
                            }
                            update(down.position.x)
                            down.consume()
                            var finished = false
                            while (!finished) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                if (change.pressed) {
                                    update(change.position.x)
                                    change.consume()
                                } else {
                                    change.consume()
                                    finished = true
                                }
                            }
                            currentOnFinished()
                        }
                    }
                }
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val cy = size.height / 2f
                val left = 28.dp.toPx()
                val right = size.width - 28.dp.toPx()
                drawLine(Color(0xFF030505), Offset(left, cy), Offset(right, cy), 12.dp.toPx(), cap = StrokeCap.Round)
                drawLine(Color(0xFF333A37), Offset(left, cy), Offset(right, cy), 7.dp.toPx(), cap = StrokeCap.Round)
                repeat(41) { index ->
                    val x = left + (right - left) * index / 40f
                    val major = index % 10 == 0
                    val h = if (major) 18.dp.toPx() else 8.dp.toPx()
                    drawLine(Color(0xFFD6DCD7).copy(alpha = if (major) 0.88f else 0.34f), Offset(x, cy - h / 2), Offset(x, cy + h / 2), if (major) 1.4.dp.toPx() else 0.8.dp.toPx())
                }
                stopFractions.forEach { stop ->
                    val x = left + (right - left) * stop.coerceIn(0f, 1f)
                    drawLine(XHalfPalette.fujiGold, Offset(x, cy - 16.dp.toPx()), Offset(x, cy + 16.dp.toPx()), 1.dp.toPx())
                }
            }
            val x = (maxWidth - 56.dp).coerceAtLeast(0.dp) * animatedFraction
            Box(
                Modifier.align(Alignment.CenterStart).offset(x = x).size(width = 56.dp, height = 48.dp)
                    .shadow(7.dp, RoundedCornerShape(12.dp))
                    .clip(RoundedCornerShape(12.dp))
                    .background(Brush.verticalGradient(listOf(Color(0xFFE6E9E3), Color(0xFF8B9590), Color(0xFF424A46))))
                    .border(1.dp, Color(0xFFF3F4F0), RoundedCornerShape(12.dp))
            ) {
                Box(Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp)).background(Color.White.copy(alpha = 0.44f)))
            }
        }
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("m", color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.Black)
            XHalfModePolicy.FILM_FOCUS_METERS.forEach { value ->
                Text(
                    if (value % 1f == 0f) value.toInt().toString() else value.toString(),
                    color = Color.White,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("ft", color = XHalfPalette.fujiGold, fontSize = 8.sp, fontWeight = FontWeight.Black)
            XHalfModePolicy.FILM_FOCUS_FEET_LABELS.forEach { value ->
                Text(value, color = XHalfPalette.fujiGold, fontSize = 9.sp, fontWeight = FontWeight.Bold)
            }
        }
        Text(
            if (manual) "MANUAL FOCUS  ·  FREE ADJUSTMENT" else "AF ACTIVE  ·  SWITCH TO MF TO ADJUST",
            color = if (manual) Color(0xFFB8C3BC) else Color(0xFF8B9490),
            fontSize = 7.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.7.sp,
            maxLines = 1
        )
    }
}

private fun nearestStopIndex(value: Float, stops: List<Float>): Int {
    if (stops.isEmpty()) return 0
    return stops.indices.minByOrNull { index -> abs(stops[index] - value) } ?: 0
}

@Composable
private fun XHalfFocusStatusIndicator(
    focusStatus: Int,
    modifier: Modifier = Modifier
) {
    val focusing = focusStatus > 0
    val failed = focusStatus < 0
    val alpha by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (focusing) 0.35f else 1f,
        animationSpec = if (focusing) {
            androidx.compose.animation.core.infiniteRepeatable(
                androidx.compose.animation.core.tween(420),
                repeatMode = androidx.compose.animation.core.RepeatMode.Reverse
            )
        } else androidx.compose.animation.core.tween(120),
        label = "xhalf-af-led"
    )
    Box(
        modifier.shadow(4.dp, CircleShape, clip = false)
            .clip(CircleShape)
            .background(Color(0xFF171D1A))
            .border(1.dp, Color(0xFF77817B), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier.size(11.dp).clip(CircleShape)
                .background(
                    when {
                        failed -> Color(0xFF555A57)
                        focusing -> Color(0xFFFFC107).copy(alpha = alpha)
                        else -> Color(0xFF525D56)
                    }
                )
                .border(1.dp, Color.White.copy(alpha = 0.55f), CircleShape)
        )
    }
}
