package com.example.camui

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.ui.draw.graphicsLayer
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.util.Locale

@Composable
internal fun XHalfModeUi(
    modifier: Modifier = Modifier,
    leather: Painter,
    albumThumbnail: ImageBitmap?,
    preview: @Composable () -> Unit,
    shutterText: String,
    isoText: String,
    kelvinText: String,
    shutterFraction: Float,
    isoFraction: Float,
    kelvinFraction: Float,
    shutterAuto: Boolean,
    isoAuto: Boolean,
    kelvinAuto: Boolean,
    evValue: Float,
    evMinimum: Float,
    evMaximum: Float,
    focusFraction: Float,
    focusAuto: Boolean,
    batteryPercent: Int,
    remainingShots: Int,
    capturedFrameUri: String?,
    fNumber: String,
    actualIso: Int,
    maximumFocusDiopters: Float,
    manualFocusMode: Boolean,
    focusStatus: Int,
    timerSeconds: Int,
    activeFilter: String,
    filterItems: List<Pair<String, String>>,
    onTimer: () -> Unit,
    onGallery: () -> Unit,
    onSettings: () -> Unit,
    onReturnToStandard: () -> Unit,
    onShutter: () -> Unit,
    onFilterSelect: (String) -> Unit,
    onTapFocus: (Float, Float) -> Unit,
    onShutterFraction: (Float) -> Unit,
    onIsoFraction: (Float) -> Unit,
    onKelvinFraction: (Float) -> Unit,
    onShutterAuto: () -> Unit,
    onIsoAuto: () -> Unit,
    onKelvinAuto: () -> Unit,
    onSensorFinished: () -> Unit,
    onEvChange: (Float) -> Unit,
    onEvFinished: () -> Unit,
    onFocusChange: (Float) -> Unit,
    onFocusFinished: () -> Unit,
    onFocusAuto: () -> Unit,
    onFocusModeToggle: () -> Unit
) {
    val context = LocalContext.current
    val modePrefs = remember(context) { context.getSharedPreferences("xhalf_mode_ui", Context.MODE_PRIVATE) }
    var filmMode by remember(modePrefs) { mutableStateOf(modePrefs.getBoolean("film_mode_enabled", false)) }
    var transitionTarget by remember { mutableStateOf<Boolean?>(null) }
    var transitionVisible by remember { mutableStateOf(false) }
    var transitionTitleVisible by remember { mutableStateOf(false) }
    var filmFrameCount by remember(modePrefs) {
        mutableIntStateOf(modePrefs.getInt("film_frames_captured", 0).coerceIn(0, XHalfModePolicy.FILM_ROLL_FRAMES))
    }
    var lastCountedUri by remember { mutableStateOf(capturedFrameUri) }
    var captureFlashVisible by remember { mutableStateOf(false) }

    LaunchedEffect(filmMode) { modePrefs.edit().putBoolean("film_mode_enabled", filmMode).apply() }
    LaunchedEffect(filmFrameCount) { modePrefs.edit().putInt("film_frames_captured", filmFrameCount).apply() }
    LaunchedEffect(capturedFrameUri) {
        val latest = capturedFrameUri
        if (latest != null && latest != lastCountedUri) {
            lastCountedUri = latest
            if (filmMode && filmFrameCount < XHalfModePolicy.FILM_ROLL_FRAMES) {
                filmFrameCount = (filmFrameCount + 1).coerceAtMost(XHalfModePolicy.FILM_ROLL_FRAMES)
            }
            captureFlashVisible = true
            delay(72L)
            captureFlashVisible = false
        }
    }
    LaunchedEffect(transitionTarget) {
        val target = transitionTarget ?: return@LaunchedEffect
        transitionVisible = true
        transitionTitleVisible = false
        delay(45L)
        transitionTitleVisible = true
        delay(660L)
        filmMode = target
        transitionTitleVisible = false
        delay(250L)
        transitionVisible = false
        transitionTarget = null
    }

    val filmLooks = remember(filterItems) { filterItems.filter { it.first != "None" } }
    val activeIndex = filmLooks.indexOfFirst { it.first == activeFilter }.let { if (it < 0) 0 else it + 1 }
    val activeName = filterItems.firstOrNull { it.first == activeFilter }?.second ?: "CC"
    val verticalFilterLabel = when {
        activeFilter == "None" -> "ORIGINAL"
        activeFilter.contains("classic_chrome", ignoreCase = true) ||
            activeName.equals("Classic Chrome", ignoreCase = true) -> "Fujifilm CC"
        activeFilter.contains("classic_neg", ignoreCase = true) ||
            activeName.contains("Classic Neg", ignoreCase = true) -> "Fujifilm CN"
        activeFilter.contains("nostalgic_neg", ignoreCase = true) ||
            activeName.contains("Nostalgic Neg", ignoreCase = true) -> "Fujifilm NN"
        activeName.contains("fuji", ignoreCase = true) -> activeName
        else -> "Fujifilm ${activeName.take(8)}"
    }
    val rollCount = if (filmMode) {
        "${XHalfModePolicy.remainingFilmFrames(filmFrameCount)}/${XHalfModePolicy.FILM_ROLL_FRAMES}"
    } else {
        "${activeIndex.toString().padStart(2, '0')}/${filmLooks.size.toString().padStart(2, '0')}"
    }

    Box(modifier.fillMaxSize().background(XHalfPalette.ink)) {
        Image(
            painter = leather,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize().graphicsLayer { alpha = 0.68f }
        )
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xC90A0C0C), Color(0x68101212), Color(0xE6090B0B)))))
        Box(Modifier.fillMaxSize().background(Brush.radialGradient(listOf(Color.Transparent, Color(0xB9000000)), radius = 1_200f)))

        Column(Modifier.fillMaxSize().padding(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            XHalfTopBar(
                filmMode = filmMode,
                onFilmMode = { if (transitionTarget == null) transitionTarget = !filmMode },
                onPlay = onGallery,
                onSettings = onSettings,
                onExit = onReturnToStandard,
                albumThumbnail = albumThumbnail
            )
            Row(
                Modifier.fillMaxSize().weight(1f),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                XHalfFilmRollPanel(
                    countText = rollCount,
                    verticalLabel = if (filmMode) "FUJIFILM FILM" else verticalFilterLabel,
                    modifier = Modifier.weight(0.14f).fillMaxHeight()
                )
                if (filmMode) {
                    XHalfFilmModeUi(
                        modifier = Modifier.weight(0.68f).fillMaxHeight(),
                        preview = preview,
                        remainingShots = remainingShots,
                        capturedFrames = filmFrameCount,
                        batteryPercent = batteryPercent,
                        isoValue = actualIso.takeIf { it > 0 } ?: 100,
                        fNumber = fNumber,
                        manualFocusMode = manualFocusMode,
                        focusStatus = focusStatus,
                        focusFraction = focusFraction,
                        maximumFocusDiopters = maximumFocusDiopters,
                        onToggleFocusMode = onFocusModeToggle,
                        onSelectDistance = { distance ->
                            onFocusChange(XHalfModePolicy.focusFractionForDistance(distance, maximumFocusDiopters))
                            onFocusFinished()
                        },
                        onFocusChange = onFocusChange,
                        onFocusFinished = onFocusFinished
                    )
                } else {
                    XHalfClassicModeUi(
                        modifier = Modifier.weight(0.68f).fillMaxHeight(),
                        preview = preview,
                        shutterText = shutterText,
                        isoText = isoText,
                        kelvinText = kelvinText,
                        shutterFraction = shutterFraction,
                        isoFraction = isoFraction,
                        kelvinFraction = kelvinFraction,
                        shutterAuto = shutterAuto,
                        isoAuto = isoAuto,
                        kelvinAuto = kelvinAuto,
                        evValue = evValue,
                        evMinimum = evMinimum,
                        evMaximum = evMaximum,
                        focusFraction = focusFraction,
                        focusAuto = focusAuto,
                        batteryPercent = batteryPercent,
                        onTapFocus = onTapFocus,
                        onShutterFraction = onShutterFraction,
                        onIsoFraction = onIsoFraction,
                        onKelvinFraction = onKelvinFraction,
                        onShutterAuto = onShutterAuto,
                        onIsoAuto = onIsoAuto,
                        onKelvinAuto = onKelvinAuto,
                        onSensorFinished = onSensorFinished,
                        onEvChange = onEvChange,
                        onEvFinished = onEvFinished,
                        onFocusChange = onFocusChange,
                        onFocusFinished = onFocusFinished,
                        onFocusAuto = onFocusAuto,
                        onFilterNext = {
                            if (filterItems.isNotEmpty()) {
                                val current = filterItems.indexOfFirst { it.first == activeFilter }
                                onFilterSelect(filterItems[(current + 1).mod(filterItems.size)].first)
                            }
                        }
                    )
                }
                XHalfRightRail(
                    filmMode = filmMode,
                    timerSeconds = timerSeconds,
                    focusStatus = focusStatus,
                    onTimer = onTimer,
                    onShutter = onShutter,
                    modifier = Modifier.weight(0.18f).fillMaxHeight()
                )
            }
        }

        AnimatedVisibility(
            visible = captureFlashVisible,
            enter = fadeIn(tween(35)),
            exit = fadeOut(tween(160)),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(Modifier.fillMaxSize().background(Color.White.copy(alpha = 0.32f)))
        }

        AnimatedVisibility(
            visible = transitionVisible,
            enter = fadeIn(tween(250)),
            exit = fadeOut(tween(250)),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(Modifier.fillMaxSize().background(Color.Black), contentAlignment = Alignment.Center) {
                AnimatedVisibility(visible = transitionTitleVisible, enter = fadeIn(tween(250)), exit = fadeOut(tween(250))) {
                    Text(
                        if (transitionTarget == true) "X HALF FILM MODE" else "X HALF MODE",
                        color = Color(0xFFF4F4F0),
                        fontSize = 22.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 2.5.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 24.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun XHalfClassicModeUi(
    modifier: Modifier,
    preview: @Composable () -> Unit,
    shutterText: String,
    isoText: String,
    kelvinText: String,
    shutterFraction: Float,
    isoFraction: Float,
    kelvinFraction: Float,
    shutterAuto: Boolean,
    isoAuto: Boolean,
    kelvinAuto: Boolean,
    evValue: Float,
    evMinimum: Float,
    evMaximum: Float,
    focusFraction: Float,
    focusAuto: Boolean,
    batteryPercent: Int,
    onTapFocus: (Float, Float) -> Unit,
    onShutterFraction: (Float) -> Unit,
    onIsoFraction: (Float) -> Unit,
    onKelvinFraction: (Float) -> Unit,
    onShutterAuto: () -> Unit,
    onIsoAuto: () -> Unit,
    onKelvinAuto: () -> Unit,
    onSensorFinished: () -> Unit,
    onEvChange: (Float) -> Unit,
    onEvFinished: () -> Unit,
    onFocusChange: (Float) -> Unit,
    onFocusFinished: () -> Unit,
    onFocusAuto: () -> Unit,
    onFilterNext: () -> Unit
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(0.46f).fillMaxHeight(), contentAlignment = Alignment.Center) {
                BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    val viewfinderWidth = minOf(
                        maxWidth,
                        maxHeight * XHalfModePolicy.PREVIEW_WIDTH_OVER_HEIGHT
                    )
                    val viewfinderHeight = viewfinderWidth / XHalfModePolicy.PREVIEW_WIDTH_OVER_HEIGHT
                    Box(
                        Modifier.width(viewfinderWidth).height(viewfinderHeight)
                            .shadow(13.dp, RoundedCornerShape(9.dp), clip = false)
                            .clip(RoundedCornerShape(9.dp)).background(Color.Black)
                            .border(6.dp, Color(0xFF090C0D), RoundedCornerShape(9.dp)).padding(2.dp)
                    ) {
                        Box(
                            Modifier.fillMaxSize().clip(RoundedCornerShape(5.dp))
                                .pointerInput(onTapFocus) {
                                    detectTapGestures { point ->
                                        onTapFocus(
                                            (point.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f),
                                            (point.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                                        )
                                    }
                                }
                        ) {
                            preview()
                            var showGrid by remember { mutableStateOf(true) }
                            if (showGrid) XHalfGridOverlay(Modifier.fillMaxSize())
                            XHalfBatteryIndicator(batteryPercent, Modifier.align(Alignment.TopEnd).padding(7.dp))
                            Box(
                                Modifier.align(Alignment.BottomStart).fillMaxWidth()
                                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xE9000000))))
                                    .padding(horizontal = 8.dp, vertical = 7.dp)
                            ) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(shutterText, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Black)
                                    Text(isoText.removePrefix("ISO "), color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Black)
                                    Text(kelvinText, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Black)
                                }
                            }
                            Box(
                                Modifier.align(Alignment.TopStart).padding(6.dp)
                                    .widthIn(min = 48.dp).heightIn(min = 44.dp)
                                    .clip(RoundedCornerShape(5.dp)).background(Color(0x99070A09))
                                    .border(1.dp, Color.White.copy(alpha = 0.34f), RoundedCornerShape(5.dp))
                                    .clickable { showGrid = !showGrid }.padding(horizontal = 8.dp, vertical = 5.dp)
                            ) {
                                Text(if (showGrid) "GRID ON" else "GRID OFF", color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.Black, maxLines = 1)
                            }
                            Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Color.White.copy(alpha = 0.08f), Color.Transparent, Color.Transparent))))
                        }
                    }
                }
            }
            Column(Modifier.weight(0.54f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    XHalfVerticalControl(
                        "SHUTTER", shutterText, shutterFraction, shutterAuto, true,
                        onShutterFraction, onShutterAuto, onSensorFinished, Modifier.weight(1f)
                    )
                    XHalfVerticalControl(
                        "ISO", isoText.removePrefix("ISO "), isoFraction, isoAuto, true,
                        onIsoFraction, onIsoAuto, onSensorFinished, Modifier.weight(1f)
                    )
                    XHalfVerticalControl(
                        "WB", kelvinText, kelvinFraction, kelvinAuto, true,
                        onKelvinFraction, onKelvinAuto, onSensorFinished, Modifier.weight(1f)
                    )
                }
            }
        }
        Row(Modifier.fillMaxWidth().height(54.dp), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            XHalfHorizontalControl(
                title = "EV",
                valueText = String.format(Locale.US, "%+.1f", evValue),
                fraction = ((evValue - evMinimum) / (evMaximum - evMinimum).coerceAtLeast(0.01f)).coerceIn(0f, 1f),
                onValueChange = { onEvChange(evMinimum + it * (evMaximum - evMinimum)) },
                onFinished = onEvFinished,
                modifier = Modifier.weight(1f)
            )
            XHalfHorizontalControl(
                title = "FOCUS",
                valueText = String.format(Locale.US, "%.2f", focusFraction),
                fraction = focusFraction,
                auto = focusAuto,
                showAuto = true,
                onValueChange = onFocusChange,
                onFinished = onFocusFinished,
                onAuto = onFocusAuto,
                modifier = Modifier.weight(1f)
            )
            Box(
                Modifier.weight(0.25f).fillMaxHeight().clip(RoundedCornerShape(11.dp))
                    .background(Brush.verticalGradient(listOf(Color(0xFF363C3B), Color(0xFF1C2221))))
                    .border(1.dp, Color(0xFF6E7774), RoundedCornerShape(11.dp))
                    .clickable(onClick = onFilterNext).padding(horizontal = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text("NEXT LOOK", color = Color(0xFFDCE2DE), fontSize = 9.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center)
            }
        }
    }
}
