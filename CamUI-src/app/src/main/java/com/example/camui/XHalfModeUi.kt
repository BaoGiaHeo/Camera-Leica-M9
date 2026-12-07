package com.example.camui

import android.content.Context
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.util.Locale

internal object XHalfPalette {
    val ink = Color(0xFF121514)
    val panel = Color(0xFF242A28)
    val edge = Color(0xFF68716D)
    val text = Color(0xFFF2F4F1)
    val fujiGold = Color(0xFFFFC107)
    val lcdInk = Color(0xFF303B27)
}

@Composable
internal fun XHalfModeUi(
    modifier: Modifier = Modifier,
    leather: Painter,
    filmMode: Boolean,
    previewLandscape: Boolean = false,
    selectedInterface: CameraInterfaceMode,
    interfaceMenuExpanded: Boolean,
    onInterfaceToggle: () -> Unit,
    onInterfaceSelect: (CameraInterfaceMode) -> Unit,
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
    statsLines: List<String>,
    flashText: String,
    onFlash: () -> Unit,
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
    val modePrefs = remember(context) {
        context.getSharedPreferences("xhalf_mode_ui", Context.MODE_PRIVATE)
    }
    val watermarkPrefs = remember(context) {
        context.getSharedPreferences("fujifilm_settings", Context.MODE_PRIVATE)
    }
    var watermarkEnabled by remember(context) {
        mutableStateOf(WatermarkPreferences.isEnabled(watermarkPrefs))
    }
    var filmFrameCount by remember(modePrefs) {
        mutableIntStateOf(
            modePrefs.getInt("film_frames_captured", 0)
                .coerceIn(0, XHalfModePolicy.FILM_ROLL_FRAMES)
        )
    }
    var lastCountedUri by remember { mutableStateOf(capturedFrameUri) }
    var captureFlashVisible by remember { mutableStateOf(false) }
    val isFilmInterface = selectedInterface == CameraInterfaceMode.X_HALF_FILM

    LaunchedEffect(filmFrameCount) {
        modePrefs.edit().putInt("film_frames_captured", filmFrameCount).apply()
    }
    LaunchedEffect(capturedFrameUri) {
        val latest = capturedFrameUri
        if (latest != null && latest != lastCountedUri) {
            lastCountedUri = latest
            if (isFilmInterface && filmFrameCount < XHalfModePolicy.FILM_ROLL_FRAMES) {
                filmFrameCount = (filmFrameCount + 1).coerceAtMost(XHalfModePolicy.FILM_ROLL_FRAMES)
            }
            captureFlashVisible = true
            delay(75L)
            captureFlashVisible = false
        }
    }

    val filterPosition = XHalfModePolicy.filterPosition(filterItems, activeFilter)
    val filterCount = XHalfModePolicy.filterCount(filterItems)
    val activeName = filterItems.firstOrNull { it.first == activeFilter }?.second ?: "CC"
    val verticalFilterLabel = when {
        activeFilter == "None" -> "ORIGINAL"
        activeName.contains("classic chrome", ignoreCase = true) -> "FUJIFILM CC"
        activeName.contains("classic neg", ignoreCase = true) -> "FUJIFILM CN"
        activeName.contains("nostalgic neg", ignoreCase = true) -> "FUJIFILM NN"
        activeName.contains("fuji", ignoreCase = true) -> activeName.uppercase(Locale.US)
        else -> "FUJIFILM " + activeName.take(10).uppercase(Locale.US)
    }
    // The cartridge counter is the filter index in both Half interfaces. Remaining
    // exposures are shown separately in the Film LCD, never in place of filter count.
    val rollCount = "${filterPosition.toString().padStart(2, '0')}/${filterCount.toString().padStart(2, '0')}"
    val rollFooter = "$remainingShots FRAMES"

    CompositionLocalProvider(
        LocalTextStyle provides LocalTextStyle.current.copy(fontFamily = FujiHtmlTypography.condensed)
    ) {
        BoxWithConstraints(modifier.fillMaxSize()) {
        val baseDensity = LocalDensity.current
        val configuration = LocalConfiguration.current
        val adaptiveScale = CameraUiAdaptiveScalePolicy.calculate(
            availableWidthDp = maxWidth.value,
            availableHeightDp = maxHeight.value,
            smallestScreenWidthDp = configuration.smallestScreenWidthDp,
            densityDpi = configuration.densityDpi,
            designWidthDp = 1288f,
            designHeightDp = 595f
        )
        val scale = adaptiveScale.geometryScale
        val canvasWidth = 1288.dp * scale
        val canvasHeight = 595.dp * scale
        val insetX = (maxWidth - canvasWidth) / 2f
        val insetY = (maxHeight - canvasHeight) / 2f

        Box(Modifier.offset(insetX, insetY).size(canvasWidth, canvasHeight)) {
            androidx.compose.runtime.CompositionLocalProvider(
                androidx.compose.ui.platform.LocalDensity provides androidx.compose.ui.unit.Density(
                    density = baseDensity.density * scale,
                    fontScale = baseDensity.fontScale * (adaptiveScale.typographyScale / scale)
                )
            ) {
                Box(Modifier.fillMaxSize()) {
                    // HTML #st body: graphite base, restrained grain and metallic light sweep.
                    Box(Modifier.fillMaxSize().background(Color(0xFF1A1B1C)))
                    Image(
                        painter = leather,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().graphicsLayer { alpha = 0.16f }
                    )
                    Box(
                        Modifier.fillMaxSize().background(
                            Brush.linearGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.White.copy(alpha = 0.10f),
                                    Color.Transparent
                                )
                            )
                        )
                    )
                    Box(
                        Modifier.fillMaxSize().drawWithContent {
                            drawContent()
                            drawRect(
                                Brush.radialGradient(
                                    colors = listOf(Color.White.copy(alpha = 0.08f), Color.Transparent),
                                    center = Offset(size.width * 0.25f, 0f),
                                    radius = size.width * 0.92f
                                )
                            )
                        }
                    )
                    val bodyShape = RoundedCornerShape(14.dp)
                    Box(
                        Modifier.fillMaxSize().padding(3.dp)
                            .shadow(15.dp, bodyShape, clip = false)
                            .border(1.dp, Color(0xFF9BA39E).copy(alpha = 0.72f), bodyShape)
                    )
                    Canvas(Modifier.fillMaxSize()) {
                        drawRoundRect(
                            color = Color.White.copy(alpha = 0.10f),
                            topLeft = Offset(12.dp.toPx(), 62.dp.toPx()),
                            size = androidx.compose.ui.geometry.Size(
                                size.width - 24.dp.toPx(),
                                size.height - 74.dp.toPx()
                            ),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(10.dp.toPx()),
                            style = androidx.compose.ui.graphics.drawscope.Stroke(1.dp.toPx())
                        )
                    }

                    Box(Modifier.fillMaxWidth().height(55.dp)) {
                        XHalfTopBar(
                            filmMode = isFilmInterface,
                            albumThumbnail = albumThumbnail,
                            onFilmMode = {
                                onInterfaceSelect(
                                    if (isFilmInterface) CameraInterfaceMode.X_HALF
                                    else CameraInterfaceMode.X_HALF_FILM
                                )
                            },
                            onPlay = onGallery,
                            onSettings = onSettings
                        )
                    }

                    XHalfFilmRollPanel(
                        countText = rollCount,
                        verticalLabel = verticalFilterLabel,
                        footerLabel = rollFooter,
                        onFilterStep = { direction ->
                            if (filterItems.isNotEmpty()) {
                                val current = filterItems.indexOfFirst { it.first == activeFilter }
                                val next = ((if (current < 0) 0 else current) + direction)
                                    .mod(filterItems.size)
                                onFilterSelect(filterItems[next].first)
                            }
                        },
                        modifier = Modifier.offset(139.dp, 152.dp).size(136.dp, 333.dp)
                    )

                    // Bezel + viewfinder use the exact screen proportions from the reference.
                    Box(
                        Modifier.offset(332.dp, 66.dp).size(383.dp, 496.dp)
                            .shadow(9.dp, RoundedCornerShape(6.dp), clip = false)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xFF2D2E30))
                            .border(1.dp, Color.White.copy(alpha = 0.11f), RoundedCornerShape(6.dp))
                    )
                    Box(
                        Modifier.offset(358.dp, 82.dp).size(330.dp, 466.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(Color.Black)
                            .border(4.dp, Color.Black, RoundedCornerShape(3.dp))
                    ) {
                        // One stable AndroidView owner across both Half interfaces. AnimatedContent
                        // below animates only Compose HUD layers, never a second PreviewView host.
                        Box(
                            Modifier.fillMaxSize().pointerInput(onTapFocus) {
                                detectTapGestures { point ->
                                    onTapFocus(
                                        (point.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f),
                                        (point.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                                    )
                                }
                            }
                        ) {
                            preview()
                        }
                        AnimatedContent(
                            targetState = isFilmInterface,
                            transitionSpec = {
                                fadeIn(tween(180, easing = FastOutSlowInEasing)) togetherWith
                                    fadeOut(tween(145, easing = FastOutSlowInEasing))
                            },
                            label = "xhalf-reference-screen-content"
                        ) { showFilmUi ->
                            if (showFilmUi) {
                                XHalfFilmModeUi(
                                    modifier = Modifier.fillMaxSize(),
                                    remainingShots = remainingShots,
                                    capturedFrames = filmFrameCount,
                                    batteryPercent = batteryPercent,
                                    isoValue = actualIso.takeIf { it > 0 } ?: 100,
                                    fNumber = fNumber,
                                    manualFocusMode = manualFocusMode,
                                    focusStatus = focusStatus,
                                    focusFraction = focusFraction,
                                    maximumFocusDiopters = maximumFocusDiopters,
                                    watermarkEnabled = watermarkEnabled,
                                    captureFlashVisible = captureFlashVisible,
                                    flashText = flashText,
                                    onFlash = onFlash,
                                    onWatermarkToggle = {
                                        val next = !watermarkEnabled
                                        if (WatermarkPreferences.setEnabled(watermarkPrefs, next)) {
                                            watermarkEnabled = next
                                        }
                                    },
                                    onToggleFocusMode = onFocusModeToggle,
                                    onSelectDistance = { distance ->
                                        onFocusChange(
                                            XHalfModePolicy.focusFractionForDistance(
                                                distance,
                                                maximumFocusDiopters
                                            )
                                        )
                                        onFocusFinished()
                                    },
                                    onFocusChange = onFocusChange,
                                    onFocusFinished = onFocusFinished
                                )
                            } else {
                                Box(Modifier.fillMaxSize()) {
                                    FujiViewfinderHud(
                                        modeLabel = "X HALF",
                                        shutterText = shutterText,
                                        apertureText = fNumber,
                                        evText = String.format(Locale.US, "%+.1f", evValue),
                                        isoText = isoText.removePrefix("ISO "),
                                        kelvinText = kelvinText.removeSuffix("K"),
                                        focusText = if (focusAuto) "AF · AUTO" else "MF · " + String.format(Locale.US, "%.1f", focusFraction),
                                        filterText = "FILTER · $activeName",
                                        batteryPercent = batteryPercent,
                                        temperatureText = statsLines.getOrNull(0) ?: "NHIỆT --",
                                        timeText = statsLines.getOrNull(1) ?: "",
                                        remainingText = statsLines.getOrNull(2) ?: "$remainingShots LEFT",
                                        flashText = flashText,
                                        onFlash = onFlash,
                                        evFraction = ((evValue - evMinimum) / (evMaximum - evMinimum).coerceAtLeast(0.01f)).coerceIn(0f, 1f),
                                        showFocusSquare = true,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    }
                                    androidx.compose.animation.AnimatedVisibility(
                                        visible = captureFlashVisible,
                                        enter = fadeIn(tween(25)),
                                        exit = fadeOut(tween(145)),
                                        modifier = Modifier.fillMaxSize()
                                    ) {
                                        Box(Modifier.fillMaxSize().background(Color.White.copy(alpha = 0.30f)))
                                    }
                                }
                            }
                        }
                    }

                    if (!isFilmInterface) {
                        Box(
                            Modifier.offset(734.dp, 70.dp).size(178.dp, 490.dp)
                                .clip(RoundedCornerShape(26.dp))
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color(0xFF242628), Color(0xFF111314))
                                    )
                                )
                                .border(1.dp, Color(0xFF555A60), RoundedCornerShape(26.dp))
                        )
                        // Recessed inner slider panel from the HTML #sv block.
                        Box(
                            Modifier.offset(747.dp, 76.dp).size(149.dp, 472.dp)
                                .clip(RoundedCornerShape(26.dp))
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color(0xFF050506), Color(0xFF0F1011))
                                    )
                                )
                                .border(0.7.dp, Color.White.copy(alpha = 0.06f), RoundedCornerShape(26.dp))
                        )
                        Row(
                            Modifier.offset(740.dp, 76.dp).size(157.dp, 335.dp),
                            horizontalArrangement = Arrangement.spacedBy(3.5.dp)
                        ) {
                            XHalfVerticalControl(
                                title = "SHUTTER",
                                valueText = shutterText,
                                fraction = shutterFraction,
                                auto = shutterAuto,
                                onValueChange = onShutterFraction,
                                onAuto = onShutterAuto,
                                onFinished = onSensorFinished,
                                modifier = Modifier.weight(1f).fillMaxHeight()
                            )
                            XHalfVerticalControl(
                                title = "ISO",
                                valueText = isoText.removePrefix("ISO "),
                                fraction = isoFraction,
                                auto = isoAuto,
                                onValueChange = onIsoFraction,
                                onAuto = onIsoAuto,
                                onFinished = onSensorFinished,
                                modifier = Modifier.weight(1f).fillMaxHeight()
                            )
                            XHalfVerticalControl(
                                title = "WB",
                                valueText = kelvinText,
                                fraction = kelvinFraction,
                                auto = kelvinAuto,
                                onValueChange = onKelvinFraction,
                                onAuto = onKelvinAuto,
                                onFinished = onSensorFinished,
                                modifier = Modifier.weight(1f).fillMaxHeight()
                            )
                        }
                        XHalfHorizontalControl(
                            title = "EV",
                            valueText = String.format(Locale.US, "%+.1f", evValue),
                            fraction = ((evValue - evMinimum) / (evMaximum - evMinimum).coerceAtLeast(0.01f)).coerceIn(0f, 1f),
                            onValueChange = { onEvChange(evMinimum + it * (evMaximum - evMinimum)) },
                            onFinished = onEvFinished,
                            modifier = Modifier.offset(757.dp, 440.dp).size(127.dp, 31.dp)
                        )
                        XHalfHorizontalControl(
                            title = "FOCUS",
                            valueText = String.format(Locale.US, "%.1f", focusFraction),
                            fraction = focusFraction,
                            auto = focusAuto,
                            showAuto = true,
                            onValueChange = onFocusChange,
                            onFinished = onFocusFinished,
                            onAuto = onFocusAuto,
                            modifier = Modifier.offset(757.dp, 478.dp).size(127.dp, 31.dp)
                        )
                    }

                    CameraInterfaceSwitcher(
                        selected = selectedInterface,
                        expanded = interfaceMenuExpanded,
                        onToggle = onInterfaceToggle,
                        onSelect = onInterfaceSelect,
                        layout = CameraInterfaceSwitcherLayout.HALF_PANEL,
                        modifier = Modifier.offset(1069.dp, 75.dp).size(170.dp, 36.dp)
                    )
                    Box(
                        Modifier.offset(1093.dp, 235.dp).size(73.dp, 23.dp)
                            .shadow(3.dp, RoundedCornerShape(4.dp))
                            .clip(RoundedCornerShape(4.dp))
                            .background(Brush.verticalGradient(listOf(Color(0xFF8A8C90), Color(0xFF5F6165))))
                            .border(1.dp, Color.White.copy(alpha = 0.24f), RoundedCornerShape(4.dp))
                            .animaTClickable(onClick = onTimer),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "TMR " + when (timerSeconds) {
                                2 -> "2s"
                                5 -> "5s"
                                10 -> "10s"
                                else -> "OFF"
                            },
                            color = Color(0xFF17191B),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 1
                        )
                    }
                    XHalfShutterButton(
                        onClick = onShutter,
                        modifier = Modifier.offset(937.dp, 274.dp).size(190.dp)
                    )

                    Text(
                        "SHUTTER",
                        color = Color(0xFFDAE0DB),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.1.sp,
                        modifier = Modifier.offset(995.dp, 472.dp)
                    )

                }
            }
        }
    }

}
@Composable
private fun XHalfTopBar(
    filmMode: Boolean,
    albumThumbnail: ImageBitmap?,
    onFilmMode: () -> Unit,
    onPlay: () -> Unit,
    onSettings: () -> Unit
) {
    Box(
        Modifier.fillMaxWidth().height(55.dp)
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFFFFFFFF),
                        Color(0xFFE6E9EC),
                        Color(0xFFBCC1C8),
                        Color(0xFFD2D6DB),
                        Color(0xFFF1F3F5),
                        Color(0xFFA7ACB3)
                    )
                )
            )
            .drawWithContent {
                drawContent()
                val spacing = 3.dp.toPx()
                var x = 2.dp.toPx()
                while (x < size.width) {
                    drawLine(
                        Color.Black.copy(alpha = 0.035f),
                        Offset(x, 0f),
                        Offset(x, size.height),
                        0.65.dp.toPx()
                    )
                    x += spacing
                }
                drawLine(
                    Color(0xFF5D6168),
                    Offset(0f, size.height - 0.7.dp.toPx()),
                    Offset(size.width, size.height - 0.7.dp.toPx()),
                    0.7.dp.toPx()
                )
            }
    ) {
        Text(
            "FUJIFILM",
            color = Color(0xFF1A1B1D),
            fontSize = 23.sp,
            fontWeight = FontWeight.Medium,
            letterSpacing = 1.84.sp,
            modifier = Modifier.offset(25.dp, 7.dp)
        )
        Text(
            "X HALF CAMERA",
            color = Color(0xFF4A4D53),
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Normal,
            letterSpacing = 1.47.sp,
            modifier = Modifier.offset(25.dp, 34.dp)
        )
        Row(
            Modifier.align(Alignment.TopEnd).padding(end = 42.dp).offset(y = 17.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            XHalfTopBarButton("FILM MODE", selected = filmMode, onClick = onFilmMode, albumThumbnail = albumThumbnail)
            XHalfTopBarButton("PLAY", selected = false, onClick = onPlay, albumThumbnail = albumThumbnail)
            XHalfTopBarButton("SETTING", selected = false, onClick = onSettings, albumThumbnail = albumThumbnail)
        }
    }
}

@Composable
private fun XHalfTopBarButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    albumThumbnail: ImageBitmap? = null
) {
    val haptic = LocalHapticFeedback.current
    var pressed by remember { mutableStateOf(false) }
    val width = when (label) {
        "FILM MODE" -> 120.dp
        "PLAY" -> 68.dp
        else -> 94.dp
    }
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.98f else 1f,
        animationSpec = tween(85),
        label = "xhalf-top-button-scale"
    )
    val shape = RoundedCornerShape(8.dp)
    Box(
        Modifier.width(width).height(29.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .shadow(if (pressed) 1.dp else 2.dp, shape, clip = false)
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF55575C), Color(0xFF26272A), Color(0xFF121314))
                )
            )
            .border(0.7.dp, Color.White.copy(alpha = 0.24f), shape)
            .pointerInput(onClick) {
                detectTapGestures(onPress = {
                    pressed = true
                    val released = tryAwaitRelease()
                    if (released) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onClick()
                    }
                    pressed = false
                })
            },
        contentAlignment = Alignment.CenterStart
    ) {
        Text(
            label,
            color = Color.White,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(start = 12.dp, end = 28.dp)
        )
        Box(
            Modifier.align(Alignment.CenterEnd).padding(end = 11.dp).size(7.dp)
                .clip(CircleShape)
                .background(if (selected) XHalfPalette.fujiGold else Color(0xFF090909))
                .border(0.5.dp, Color(0xFF555555), CircleShape)
        )
    }
}

@Composable
private fun XHalfFilmRollPanel(
    countText: String,
    verticalLabel: String,
    footerLabel: String,
    onFilterStep: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val currentOnFilterStep by rememberUpdatedState(onFilterStep)
    val shape = RoundedCornerShape(7.dp)
    Box(
        modifier
            .shadow(9.dp, shape, clip = false)
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF323336), Color(0xFF18191B))
                )
            )
            .border(1.dp, Color.Black.copy(alpha = 0.55f), shape)
    ) {
        Box(
            Modifier.offset(16.dp, 19.dp).size(100.dp, 298.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF050506), Color(0xFF0F1011))
                    )
                )
                .border(1.dp, Color.White.copy(alpha = 0.07f), RoundedCornerShape(22.dp))
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        var lastY = down.position.y
                        var accumulated = 0f
                        down.consume()
                        var finished = false
                        while (!finished) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (change.pressed) {
                                accumulated += change.position.y - lastY
                                lastY = change.position.y
                                if (kotlin.math.abs(accumulated) >= 42.dp.toPx()) {
                                    currentOnFilterStep(if (accumulated < 0f) 1 else -1)
                                    accumulated = 0f
                                }
                                change.consume()
                            } else {
                                change.consume()
                                finished = true
                            }
                        }
                    }
                }
        ) {
            Text(
                countText,
                color = Color(0xFFF2F3F4),
                fontSize = 15.sp,
                lineHeight = 17.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = FujiHtmlTypography.condensed,
                maxLines = 1,
                modifier = Modifier.offset(12.dp, 9.dp)
            )
            Box(
                Modifier.offset(y = 34.dp).fillMaxWidth().height(238.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    verticalLabel,
                    color = Color(0xFFF2F3F4),
                    fontSize = 37.sp,
                    lineHeight = 40.sp,
                    fontWeight = FontWeight.Medium,
                    fontFamily = FujiHtmlTypography.filter,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Clip,
                    modifier = Modifier.graphicsLayer { rotationZ = 90f }
                )
            }
            Text(
                footerLabel,
                color = XHalfPalette.fujiGold,
                fontSize = 11.sp,
                lineHeight = 13.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = FujiHtmlTypography.filter,
                letterSpacing = 0.6.sp,
                maxLines = 1,
                modifier = Modifier.align(Alignment.BottomCenter).offset(y = (-8).dp)
            )
        }
    }
}

@Composable
private fun XHalfPerforationRail() {
    Column(
        Modifier.width(12.dp).fillMaxHeight(),
        verticalArrangement = Arrangement.SpaceEvenly,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        repeat(13) {
            Box(
                Modifier.width(8.dp).height(5.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color(0xFFB5BDB7).copy(alpha = 0.86f))
                    .border(0.5.dp, Color(0xFF515A55), RoundedCornerShape(2.dp))
            )
        }
    }
}

@Composable
private fun XHalfRightRail(
    selectedInterface: CameraInterfaceMode,
    interfaceMenuExpanded: Boolean,
    timerSeconds: Int,
    onInterfaceToggle: () -> Unit,
    onInterfaceSelect: (CameraInterfaceMode) -> Unit,
    onTimer: () -> Unit,
    onShutter: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier.clip(RoundedCornerShape(17.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFF3B4240), Color(0xFF1C2220), Color(0xFF121715))))
            .border(1.dp, Color(0xFF77817B), RoundedCornerShape(17.dp))
            .padding(9.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(13.dp)
    ) {
        CameraInterfaceSwitcher(
            selected = selectedInterface,
            expanded = interfaceMenuExpanded,
            onToggle = onInterfaceToggle,
            onSelect = onInterfaceSelect,
            layout = CameraInterfaceSwitcherLayout.HALF_PANEL,
            modifier = Modifier.fillMaxWidth().height(48.dp)
        )
        Box(
            Modifier.fillMaxWidth().height(58.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF303835), Color(0xFF111715))))
                .border(1.dp, Color(0xFF69736D), RoundedCornerShape(10.dp))
                .animaTClickable(onClick = onTimer),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text("TIMER", color = Color(0xFFAEB8B2), fontSize = 8.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                Text(
                    when (timerSeconds) {
                        2 -> "2s"
                        5 -> "5s"
                        10 -> "10s"
                        else -> "OFF"
                    },
                    color = Color.White,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Black
                )
            }
        }
        Spacer(Modifier.weight(1f))
        XHalfShutterButton(onClick = onShutter, modifier = Modifier.size(94.dp))
        Text(
            "SHUTTER",
            color = Color(0xFFDAE0DB),
            fontSize = 9.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 1.1.sp
        )
        Spacer(Modifier.weight(0.2f))
    }
}

@Composable
private fun XHalfShutterButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    var pressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.95f else 1f,
        animationSpec = tween(85, easing = FastOutSlowInEasing),
        label = "xhalf-shutter-scale"
    )
    val elevation by animateDpAsState(
        targetValue = if (pressed) 2.dp else 10.dp,
        animationSpec = tween(90),
        label = "xhalf-shutter-shadow"
    )
    val outer = RoundedCornerShape(50)
    Box(
        modifier.graphicsLayer { scaleX = scale; scaleY = scale }
            .shadow(elevation, CircleShape, clip = false)
            .clip(CircleShape)
            .background(Brush.verticalGradient(listOf(Color(0xFFDCE2DC), Color(0xFF828D85), Color(0xFF303934))))
            .border(1.dp, Color(0xFFE8EDE8), CircleShape)
            .pointerInput(onClick) {
                detectTapGestures(
                    onPress = {
                        pressed = true
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        val released = tryAwaitRelease()
                        if (released) onClick()
                        pressed = false
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier.fillMaxSize(0.84f)
                .clip(CircleShape)
                .background(Brush.verticalGradient(listOf(Color(0xFF292F2C), Color(0xFF090D0B))))
                .border(1.dp, Color(0xFF0A0E0C), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Box(
                Modifier.fillMaxSize(0.78f)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            listOf(Color(0xFF8E9991), Color(0xFF3C4540), Color(0xFF151B18))
                        )
                    )
                    .border(1.dp, Color(0xFF9DA79F).copy(alpha = 0.65f), CircleShape)
            )
            Box(
                Modifier.align(Alignment.TopCenter).fillMaxWidth(0.56f).height(12.dp)
                    .clip(RoundedCornerShape(bottomStart = 100.dp, bottomEnd = 100.dp))
                    .background(Color.White.copy(alpha = if (pressed) 0.08f else 0.24f))
            )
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
    onFocusAuto: () -> Unit
) {
    var showGrid by remember { mutableStateOf(true) }
    Column(
        modifier.clip(RoundedCornerShape(16.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFF343B38), Color(0xFF1A211E))))
            .border(1.dp, Color(0xFF69756F), RoundedCornerShape(16.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            Modifier.fillMaxWidth().weight(1f),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.weight(0.46f).fillMaxHeight(), contentAlignment = Alignment.Center) {
                BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    // Keep the live viewfinder portrait 3:4 while the app canvas and HUD stay landscape.
                    val viewfinderWidth = minOf(maxWidth, maxHeight * XHalfModePolicy.PREVIEW_WIDTH_OVER_HEIGHT)
                    val viewfinderHeight = viewfinderWidth / XHalfModePolicy.PREVIEW_WIDTH_OVER_HEIGHT
                    Box(
                        Modifier.width(viewfinderWidth).height(viewfinderHeight)
                            .shadow(14.dp, RoundedCornerShape(9.dp), clip = false)
                            .clip(RoundedCornerShape(9.dp))
                            .background(Color.Black)
                            .border(6.dp, Color(0xFF090C0D), RoundedCornerShape(9.dp))
                            .padding(2.dp)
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
                            if (showGrid) XHalfGridOverlay(Modifier.fillMaxSize())
                            XHalfBatteryIndicator(
                                batteryPercent,
                                Modifier.align(Alignment.TopEnd).padding(8.dp)
                            )
                            Box(
                                Modifier.align(Alignment.BottomStart).fillMaxWidth()
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(Color.Transparent, Color(0xE9000000))
                                        )
                                    )
                                    .padding(horizontal = 9.dp, vertical = 8.dp)
                            ) {
                                Row(
                                    Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        shutterText,
                                        color = Color.White,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Black,
                                        maxLines = 1
                                    )
                                    Text(
                                        isoText.removePrefix("ISO "),
                                        color = Color.White,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Black,
                                        maxLines = 1
                                    )
                                    Text(
                                        kelvinText,
                                        color = Color.White,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Black,
                                        maxLines = 1
                                    )
                                }
                            }
                            Box(
                                Modifier.align(Alignment.TopStart).padding(6.dp)
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(Color(0x99070A09))
                                    .border(1.dp, Color.White.copy(alpha = 0.34f), RoundedCornerShape(5.dp))
                                    .animaTClickable { showGrid = !showGrid }
                                    .padding(horizontal = 8.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    if (showGrid) "GRID ON" else "GRID OFF",
                                    color = Color.White,
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Black,
                                    maxLines = 1
                                )
                            }
                            Box(
                                Modifier.fillMaxSize().background(
                                    Brush.linearGradient(
                                        listOf(Color.White.copy(alpha = 0.08f), Color.Transparent, Color.Transparent)
                                    )
                                )
                            )
                        }
                    }
                }
            }
            Row(
                Modifier.weight(0.54f).fillMaxHeight(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                XHalfVerticalControl(
                    title = "SHUTTER",
                    valueText = shutterText,
                    fraction = shutterFraction,
                    auto = shutterAuto,
                    onValueChange = onShutterFraction,
                    onAuto = onShutterAuto,
                    onFinished = onSensorFinished,
                    modifier = Modifier.weight(1f)
                )
                XHalfVerticalControl(
                    title = "ISO",
                    valueText = isoText.removePrefix("ISO "),
                    fraction = isoFraction,
                    auto = isoAuto,
                    onValueChange = onIsoFraction,
                    onAuto = onIsoAuto,
                    onFinished = onSensorFinished,
                    modifier = Modifier.weight(1f)
                )
                XHalfVerticalControl(
                    title = "WB",
                    valueText = kelvinText,
                    fraction = kelvinFraction,
                    auto = kelvinAuto,
                    onValueChange = onKelvinFraction,
                    onAuto = onKelvinAuto,
                    onFinished = onSensorFinished,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        Row(
            Modifier.fillMaxWidth().height(62.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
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
        }
    }
}

@Composable
private fun XHalfVerticalControl(
    title: String,
    valueText: String,
    fraction: Float,
    auto: Boolean,
    onValueChange: (Float) -> Unit,
    onAuto: () -> Unit,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val currentOnValueChange by rememberUpdatedState(onValueChange)
    val currentOnFinished by rememberUpdatedState(onFinished)
    Box(modifier.width(50.dp).height(335.dp)) {
        BoxWithConstraints(
            Modifier.offset(y = 12.dp).width(50.dp).height(312.dp)
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val thumbRadius = 10.dp.toPx()
                        val travel = (size.height - thumbRadius * 2f).coerceAtLeast(1f)
                        fun update(y: Float) {
                            currentOnValueChange((1f - (y - thumbRadius) / travel).coerceIn(0f, 1f))
                        }
                        update(down.position.y)
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        down.consume()
                        var finished = false
                        while (!finished) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (change.pressed) {
                                update(change.position.y)
                                change.consume()
                            } else {
                                change.consume()
                                finished = true
                            }
                        }
                        currentOnFinished()
                    }
                },
            contentAlignment = Alignment.TopCenter
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val x = size.width / 2f
                drawLine(
                    Brush.verticalGradient(listOf(Color.White, Color(0xFF9AA0A6))),
                    Offset(x, 0f),
                    Offset(x, size.height),
                    2.dp.toPx(),
                    StrokeCap.Round
                )
                var y = 0f
                val tickSpacing = 26.dp.toPx()
                while (y <= size.height) {
                    drawLine(
                        Color.White.copy(alpha = 0.40f),
                        Offset(x - 13.dp.toPx(), y),
                        Offset(x + 13.dp.toPx(), y),
                        1.dp.toPx()
                    )
                    y += tickSpacing
                }
            }
            val thumbY = (maxHeight - 20.dp).coerceAtLeast(0.dp) * (1f - fraction.coerceIn(0f, 1f))
            Box(
                Modifier.align(Alignment.TopCenter).offset(y = thumbY).size(20.dp)
                    .shadow(4.dp, CircleShape)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            listOf(Color.White, Color(0xFFD4D8DD), Color(0xFF7E848C))
                        )
                    )
                    .border(0.6.dp, Color(0xFF33383D), CircleShape)
            )
        }
        Column(
            Modifier.offset(y = 330.dp).fillMaxWidth().height(30.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            Text(
                valueText,
                color = Color(0xFFF0F2F3),
                fontSize = 10.5.sp,
                lineHeight = 12.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Clip
            )
            Text(
                "AUTO",
                color = if (auto) Color(0xFFB57A00) else Color(0xFF888888),
                fontSize = 9.5.sp,
                lineHeight = 11.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                modifier = Modifier.animaTClickable {
                    onAuto()
                    currentOnFinished()
                }
            )
        }
    }
}

@Composable
private fun XHalfHorizontalControl(
    title: String,
    valueText: String,
    fraction: Float,
    onValueChange: (Float) -> Unit,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
    auto: Boolean = false,
    showAuto: Boolean = false,
    onAuto: () -> Unit = {}
) {
    val currentOnValueChange by rememberUpdatedState(onValueChange)
    val currentOnFinished by rememberUpdatedState(onFinished)
    Box(
        modifier.clip(RoundedCornerShape(7.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFFF2F3F5), Color(0xFFB9BEC5))))
            .border(1.dp, Color(0xFF777D84), RoundedCornerShape(7.dp))
            .shadow(2.dp, RoundedCornerShape(7.dp), clip = false)
    ) {
        Text(
            "$title: $valueText",
            color = Color(0xFF1C1D1F),
            fontSize = 9.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.align(Alignment.TopStart).offset(6.dp, 2.dp)
        )
        if (showAuto) {
            Text(
                "AUTO",
                color = if (auto) Color(0xFFB57A00) else Color(0xFF777D84),
                fontSize = 9.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                modifier = Modifier.align(Alignment.TopEnd).offset((-6).dp, 2.dp)
                    .animaTClickable {
                        onAuto()
                        currentOnFinished()
                    }
            )
        }
        BoxWithConstraints(
            Modifier.align(Alignment.TopStart).offset(8.dp, 13.dp)
                .width(111.dp).height(16.dp)
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        fun update(x: Float) {
                            currentOnValueChange((x / size.width.coerceAtLeast(1f)).coerceIn(0f, 1f))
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
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val spacing = 10.4.dp.toPx()
                val count = (size.width / spacing).toInt() + 1
                repeat(count) { index ->
                    val x = index * spacing
                    if (x <= size.width) {
                        drawLine(
                            Color(0xFF333333),
                            Offset(x, 3.dp.toPx()),
                            Offset(x, 13.dp.toPx()),
                            1.5.dp.toPx()
                        )
                    }
                }
            }
            val thumbX = maxWidth * fraction.coerceIn(0f, 1f) - 3.5.dp
            Box(
                Modifier.align(Alignment.CenterStart).offset(x = thumbX)
                    .size(width = 7.dp, height = 16.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color(0xFF8D939B), Color.White, Color(0xFF8D939B))
                        )
                    )
            )
        }
    }
}

@Composable
private fun XHalfGridOverlay(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val grid = Color.White.copy(alpha = 0.40f)
        for (index in 1..2) {
            val x = size.width * index / 3f
            val y = size.height * index / 3f
            drawLine(grid, Offset(x, 0f), Offset(x, size.height), 0.85.dp.toPx())
            drawLine(grid, Offset(0f, y), Offset(size.width, y), 0.85.dp.toPx())
        }
    }
}

@Composable
internal fun XHalfBatteryIndicator(
    batteryPercent: Int,
    modifier: Modifier = Modifier
) {
    val value = batteryPercent.coerceIn(0, 100)
    val fill = when {
        value < 10 -> Color(0xFFFF4B4B)
        value < 20 -> Color(0xFFFFC107)
        else -> Color.White
    }
    Row(
        modifier.clip(RoundedCornerShape(5.dp))
            .background(Color(0x99060A08))
            .border(1.dp, Color.White.copy(alpha = 0.42f), RoundedCornerShape(5.dp))
            .padding(horizontal = 6.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Canvas(Modifier.width(24.dp).height(12.dp)) {
            val bodyW = size.width * 0.88f
            drawRoundRect(Color.White.copy(alpha = 0.90f), size = androidx.compose.ui.geometry.Size(bodyW, size.height), cornerRadius = androidx.compose.ui.geometry.CornerRadius(2.dp.toPx()))
            drawRect(fill, topLeft = Offset(2.dp.toPx(), 2.dp.toPx()), size = androidx.compose.ui.geometry.Size((bodyW - 4.dp.toPx()) * value / 100f, size.height - 4.dp.toPx()))
            drawRoundRect(Color.White, topLeft = Offset(bodyW + 1.dp.toPx(), size.height * 0.28f), size = androidx.compose.ui.geometry.Size(size.width - bodyW - 1.dp.toPx(), size.height * 0.44f), cornerRadius = androidx.compose.ui.geometry.CornerRadius(1.dp.toPx()))
        }
        Text(
            "$value%",
            color = fill,
            fontSize = 9.sp,
            fontWeight = FontWeight.Black,
            maxLines = 1
        )
    }
}
