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
    val rollFooter = if (isFilmInterface) "FILM ROLL · FILTER" else "FILTER CATALOG"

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
                    // Textured camera body and thin perimeter frame from the supplied HTML reference.
                    Image(
                        painter = leather,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().graphicsLayer { alpha = 0.78f }
                    )
                    Box(
                        Modifier.fillMaxSize().background(
                            Brush.verticalGradient(
                                listOf(Color(0xEA090B0A), Color(0x82121614), Color(0xF0090B0A))
                            )
                        )
                    )
                    Box(
                        Modifier.fillMaxSize().background(
                            Brush.radialGradient(
                                listOf(Color.Transparent, Color(0xB9000000)),
                                radius = 1_060f
                            )
                        )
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
                        Row(
                            Modifier.offset(747.dp, 82.dp).size(152.dp, 335.dp),
                            horizontalArrangement = Arrangement.spacedBy(1.dp)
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
                            modifier = Modifier.offset(744.dp, 431.dp).size(156.dp, 43.dp)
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
                            modifier = Modifier.offset(744.dp, 478.dp).size(156.dp, 43.dp)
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
    Row(
        Modifier.fillMaxWidth().height(54.dp)
            .shadow(5.dp, RoundedCornerShape(11.dp), clip = false)
            .clip(RoundedCornerShape(11.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFFE1E4DF), Color(0xFF9AA19C))))
            .border(1.dp, Color(0xFFF5F6F2), RoundedCornerShape(11.dp))
            .padding(horizontal = 13.dp).padding(top = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
            Text(
                "FUJIFILM",
                color = Color(0xFF222725),
                fontSize = 18.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.8.sp
            )
            Text(
                "X HALF CAMERA",
                color = Color(0xFF4B5550),
                fontSize = 8.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.4.sp
            )
        }
        XHalfTopBarButton("FILM MODE", selected = filmMode, onClick = onFilmMode)
        XHalfTopBarButton("PLAY", selected = false, onClick = onPlay)
        XHalfTopBarButton("SETTING", selected = false, onClick = onSettings)
    }
}

@Composable
private fun XHalfTopBarButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    thumbnail: ImageBitmap? = null
) {
    val haptic = LocalHapticFeedback.current
    var pressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = tween(90),
        label = "xhalf-top-button-scale"
    )
    val shape = RoundedCornerShape(10.dp)
    Row(
        Modifier.width(112.dp).height(29.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .shadow(if (pressed) 1.dp else 4.dp, shape, clip = false)
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    if (selected) listOf(Color(0xFF525D57), Color(0xFF242B28))
                    else listOf(Color(0xFF404846), Color(0xFF202624))
                )
            )
            .border(1.dp, Color(0xFF8A9590), shape)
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
            }
            .padding(horizontal = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (label == "PLAY" && thumbnail != null) {
            Image(
                bitmap = thumbnail,
                contentDescription = "Latest photo",
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(25.dp).clip(RoundedCornerShape(4.dp))
            )
        }
        Text(
            label,
            color = Color.White,
            fontSize = 12.5.sp,
            fontWeight = if (selected) FontWeight.Black else FontWeight.Bold,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Box(
            Modifier.size(7.dp)
                .clip(CircleShape)
                .background(if (selected) XHalfPalette.fujiGold else Color(0xFF101513))
                .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape)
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
    val latestFilterStep by rememberUpdatedState(onFilterStep)
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier.shadow(9.dp, shape, clip = false)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(Color(0xFF454B49), Color(0xFF222826), Color(0xFF141917))))
            .border(1.dp, Color(0xFF89928D), shape)
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            countText,
            color = Color(0xFFF1F3EF),
            fontSize = 13.sp,
            fontWeight = FontWeight.Black,
            fontFamily = FujiHtmlTypography.osd,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            "FUJIFILM",
            color = Color(0xFFBFC8C2),
            fontSize = 7.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FujiHtmlTypography.condensed,
            letterSpacing = 0.7.sp,
            maxLines = 1
        )
        Spacer(Modifier.height(8.dp))
        Row(
            Modifier.fillMaxWidth().weight(1f)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFF080B0A))
                .border(1.dp, Color(0xFF555E59), RoundedCornerShape(10.dp))
                .animaTClickable(onClick = { latestFilterStep(1) })
                .pointerInput(Unit) {
                    var accumulatedDragPx = 0f
                    val thresholdPx = 42.dp.toPx()
                    detectDragGestures(
                        onDragEnd = { accumulatedDragPx = 0f },
                        onDragCancel = { accumulatedDragPx = 0f }
                    ) { change, dragAmount ->
                        accumulatedDragPx += dragAmount.y
                        if (kotlin.math.abs(accumulatedDragPx) >= thresholdPx) {
                            // Swipe up = next look; swipe down = previous look.
                            latestFilterStep(if (accumulatedDragPx < 0f) 1 else -1)
                            accumulatedDragPx = 0f
                        }
                        change.consume()
                    }
                }
                .padding(horizontal = 4.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            XHalfPerforationRail()
            Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.Center) {
                Text(
                    verticalLabel,
                    color = Color(0xFFF0F2EE),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = FujiHtmlTypography.filter,
                    letterSpacing = 1.sp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.graphicsLayer { rotationZ = 90f }
                )
            }
            XHalfPerforationRail()
        }
        Spacer(Modifier.height(7.dp))
        // The HTML (4) cartridge adds a live color bar above the blue film edge.
        Box(
            Modifier.fillMaxWidth().height(4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(
                    Brush.horizontalGradient(
                        listOf(Color(0xFF2FBF3A), Color(0xFF1B5FD9), Color(0xFF0B2A6B))
                    )
                )
        )
        Spacer(Modifier.height(4.dp))
        Text(
            footerLabel,
            color = XHalfPalette.fujiGold,
            fontSize = 8.sp,
            fontWeight = FontWeight.Black,
            fontFamily = FujiHtmlTypography.filter,
            letterSpacing = 0.8.sp
        )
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
    val shape = RoundedCornerShape(12.dp)
    Column(
        modifier.clip(shape)
            .background(Brush.verticalGradient(listOf(Color(0xFF242B28), Color(0xFF0C110F))))
            .border(1.dp, Color(0xFF59645D), shape)
            .padding(horizontal = 7.dp, vertical = 7.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            title,
            color = Color(0xFFB9C4BD),
            fontSize = 9.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 0.6.sp,
            maxLines = 1
        )
        Text(
            valueText,
            color = Color.White,
            fontSize = 12.sp,
            fontWeight = FontWeight.Black,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
        BoxWithConstraints(
            Modifier.fillMaxWidth().weight(1f)
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val radius = 20.dp.toPx()
                        val travel = (size.height - radius * 2f).coerceAtLeast(1f)
                        fun update(y: Float) {
                            currentOnValueChange((1f - (y - radius) / travel).coerceIn(0f, 1f))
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
                val top = 12.dp.toPx()
                val bottom = size.height - 12.dp.toPx()
                drawLine(Color(0xFF050706), Offset(x, top), Offset(x, bottom), 9.dp.toPx(), StrokeCap.Round)
                drawLine(Color(0xFF555F58), Offset(x, top), Offset(x, bottom), 5.5.dp.toPx(), StrokeCap.Round)
                repeat(17) { tick ->
                    val y = top + (bottom - top) * tick / 16f
                    val major = tick % 4 == 0
                    val len = if (major) 12.dp.toPx() else 6.dp.toPx()
                    drawLine(
                        Color.White.copy(alpha = if (major) 0.75f else 0.30f),
                        Offset(x - len, y),
                        Offset(x + len, y),
                        if (major) 1.2.dp.toPx() else 0.8.dp.toPx()
                    )
                }
            }
            val thumbY = (maxHeight - 40.dp).coerceAtLeast(0.dp) * (1f - fraction.coerceIn(0f, 1f))
            Box(
                Modifier.align(Alignment.TopCenter).offset(y = thumbY).size(40.dp)
                    .shadow(7.dp, CircleShape, clip = false)
                    .clip(CircleShape)
                    .background(Brush.verticalGradient(listOf(Color(0xFFE6EBE5), Color(0xFF89958C), Color(0xFF303A33))))
                    .border(1.dp, Color(0xFFF5F7F3), CircleShape)
            )
        }
        Box(
            Modifier.fillMaxWidth().height(44.dp)
                .animaTClickable {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onAuto()
                    onFinished()
                },
            contentAlignment = Alignment.Center
        ) {
            Box(
                Modifier.fillMaxWidth().height(28.dp).clip(RoundedCornerShape(7.dp))
                    .background(if (auto) Color(0xFF657168) else Color(0xFF151B18))
                    .border(1.dp, if (auto) Color(0xFFD1DAD1) else Color(0xFF4F5A53), RoundedCornerShape(7.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "AUTO",
                    color = if (auto) Color.White else Color(0xFFAAB4AD),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Black
                )
            }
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
    val haptic = LocalHapticFeedback.current
    val currentOnValueChange by rememberUpdatedState(onValueChange)
    val currentOnFinished by rememberUpdatedState(onFinished)
    Column(
        modifier.clip(RoundedCornerShape(10.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFF9DA59F), Color(0xFF5E6962))))
            .border(1.dp, Color(0xFFD2D8D2), RoundedCornerShape(10.dp))
            .padding(horizontal = 8.dp, vertical = 5.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(title, color = Color(0xFF18201B), fontSize = 9.sp, fontWeight = FontWeight.Black)
            Spacer(Modifier.weight(1f))
            Text(valueText, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Black, maxLines = 1)
        }
        Row(
            Modifier.fillMaxWidth().weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            BoxWithConstraints(
                Modifier.weight(1f).height(30.dp)
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val thumbRadius = 11.dp.toPx()
                            val travel = (size.width - thumbRadius * 2f).coerceAtLeast(1f)
                            fun update(x: Float) {
                                currentOnValueChange(((x - thumbRadius) / travel).coerceIn(0f, 1f))
                            }
                            update(down.position.x)
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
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
                    val y = size.height / 2f
                    val left = 12.dp.toPx()
                    val right = size.width - 12.dp.toPx()
                    drawLine(Color(0xFF202922), Offset(left, y), Offset(right, y), 6.dp.toPx(), StrokeCap.Round)
                    drawLine(Color(0xFFDAE0DA), Offset(left, y), Offset(right, y), 2.dp.toPx(), StrokeCap.Round)
                    repeat(13) { tick ->
                        val x = left + (right - left) * tick / 12f
                        val major = tick % 3 == 0
                        val len = if (major) 10.dp.toPx() else 5.dp.toPx()
                        drawLine(Color(0xFF1A211C), Offset(x, y - len / 2), Offset(x, y + len / 2), 1.dp.toPx())
                    }
                }
                val thumbX = (maxWidth - 22.dp).coerceAtLeast(0.dp) * fraction.coerceIn(0f, 1f)
                Box(
                    Modifier.align(Alignment.CenterStart).offset(x = thumbX).size(22.dp)
                        .shadow(4.dp, CircleShape)
                        .clip(CircleShape)
                        .background(Brush.verticalGradient(listOf(Color.White, Color(0xFF8B9690))))
                        .border(1.dp, Color(0xFF48544C), CircleShape)
                )
            }
            if (showAuto) {
                Box(
                    Modifier.width(54.dp).height(40.dp)
                        .animaTClickable {
                            onAuto()
                            onFinished()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        Modifier.fillMaxWidth().height(27.dp).clip(RoundedCornerShape(6.dp))
                            .background(if (auto) Color(0xFF48594D) else Color(0xFF29312C))
                            .border(1.dp, Color(0xFFE1E6E0).copy(alpha = 0.4f), RoundedCornerShape(6.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("AUTO", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Black)
                    }
                }
            }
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
