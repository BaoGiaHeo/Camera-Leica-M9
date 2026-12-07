package com.example.camui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.State
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.zIndex
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/** Independent X-Pro 3 surface. It reuses the active CameraX preview and camera controls. */
@Composable
internal fun XPro3ModeUi(
    modifier: Modifier = Modifier,
    leather: Painter,
    logo: Painter,
    albumThumbnail: ImageBitmap?,
    preview: @Composable () -> Unit,
    shutterText: String,
    apertureText: String,
    isoText: String,
    kelvinText: String,
    evValue: Float,
    evMinimum: Float,
    evMaximum: Float,
    focusFraction: Float,
    focusText: String,
    zoomText: String,
    horizonRollDegrees: State<Float>,
    batteryPercent: Int,
    statsLines: List<String>,
    novaMode: String,
    focusReticleX: Float,
    focusReticleY: Float,
    focusReticleVisible: Boolean,
    focusStatus: Int,
    activeFilter: String,
    filterItems: List<Pair<String, String>>,
    selectedInterface: CameraInterfaceMode,
    interfaceMenuExpanded: Boolean,
    onInterfaceToggle: () -> Unit,
    onInterfaceSelect: (CameraInterfaceMode) -> Unit,
    onFlash: () -> Unit,
    flashText: String,
    onTimer: () -> Unit,
    nightShotActive: Boolean,
    onNightShot: () -> Unit,
    onGallery: () -> Unit,
    onSettings: () -> Unit,
    onReturnToStandard: () -> Unit,
    onShutter: () -> Unit,
    onShutterHoldStart: () -> Unit,
    onShutterHoldEnd: () -> Unit,
    onEvChange: (Float) -> Unit,
    onEvFinished: () -> Unit,
    onFocusChange: (Float) -> Unit,
    onFocusFinished: () -> Unit,
    onTapFocus: (Float, Float) -> Unit,
    onPinch: (Float) -> Unit,
    onNovaModeSelect: (String) -> Unit,
    onZoomFrame: (Int) -> Unit,
    onZoomFinished: () -> Unit,
    onFilterSelect: (String) -> Unit
) {
    val currentOnTapFocus by rememberUpdatedState(onTapFocus)
    val currentOnPinch by rememberUpdatedState(onPinch)
    BoxWithConstraints(modifier.fillMaxSize()) {
        // Fit the fixed camera-body design canvas uniformly to the available landscape bounds.
        // Scaling the local density keeps dp geometry and sp typography proportional on each device.
        val baseDensity = LocalDensity.current
        val uiContext = LocalContext.current
        // Use the locally bundled HTML-reference condensed family instead of a
        // platform fallback so typography stays consistent across device vendors.
        val xProUiFont = FujiHtmlTypography.condensed
        val configuration = LocalConfiguration.current
        val adaptiveScale = remember(maxWidth, maxHeight, configuration.smallestScreenWidthDp, configuration.densityDpi) {
            CameraUiAdaptiveScalePolicy.calculate(
                availableWidthDp = maxWidth.value,
                availableHeightDp = maxHeight.value,
                smallestScreenWidthDp = configuration.smallestScreenWidthDp,
                densityDpi = configuration.densityDpi,
                designWidthDp = 1288f,
                designHeightDp = 595f
            )
        }
        val designScale = adaptiveScale.geometryScale
        val designWidth = 1288.dp * designScale
        val designHeight = 595.dp * designScale
        val horizontalInset = (maxWidth - designWidth) / 2f
        val verticalInset = (maxHeight - designHeight) / 2f
        Box(Modifier.offset(horizontalInset, verticalInset).size(designWidth, designHeight)) {
            CompositionLocalProvider(
                LocalDensity provides Density(
                    density = baseDensity.density * designScale,
                    // Keep dp geometry fitted to the canvas, but let typography scale
                    // more gently so status text remains readable on dense phone screens.
                    fontScale = baseDensity.fontScale * (adaptiveScale.typographyScale / designScale)
                ),
                LocalTextStyle provides LocalTextStyle.current.copy(fontFamily = xProUiFont)
            ) {
                Box(Modifier.fillMaxSize()) {
                    fun px(value: Float): Dp = (value * (1288f / 1536f)).dp
                    fun py(value: Float): Dp = (value * (595f / 688f)).dp
                    val previewContainerWidth = px(748f)
                    val previewContainerHeight = py(536f)
                    val afReticleSize = py(76f)
                    fun spx(value: Float) = value.sp
                    var hudHidden by remember { mutableStateOf(false) }
                    var gridVisible by remember { mutableStateOf(true) }
                    var focusSliderActive by remember { mutableStateOf(false) }
                    var lunaMenuExpanded by remember { mutableStateOf(false) }
                    val watermarkPrefs = remember(uiContext) {
                        uiContext.getSharedPreferences("fujifilm_settings", android.content.Context.MODE_PRIVATE)
                    }
                    var watermarkEnabled by remember(uiContext) {
                        mutableStateOf(WatermarkPreferences.isEnabled(watermarkPrefs))
                    }

        // X-Pro 3 chassis: layered graphite alloy with restrained brushed-metal depth.
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    listOf(Color(0xFF080B0D), Color(0xFF161C20), Color(0xFF0A0D0F))
                )
            )
        )

        val bodyShape = RoundedCornerShape(34.dp)
        Box(
            Modifier.offset(px(79f), py(21f))
                .size(px(890f), py(636f))
                .shadow(14.dp, bodyShape, clip = false)
                .clip(bodyShape)
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF3C4549), Color(0xFF252D31), Color(0xFF151B1E))
                    )
                )
                .border(
                    1.dp,
                    Brush.linearGradient(listOf(Color(0xFF899398), Color(0xFF454E53), Color(0xFF7B858A))),
                    bodyShape
                )
        )

        // Separate right leather pod with beveled edge and grain only on this side.
        val leatherPodShape = RoundedCornerShape(22.dp)
        Box(
            Modifier.offset(px(972f), py(21f)).size(px(554f), py(636f))
                .shadow(11.dp, leatherPodShape, clip = false)
                .clip(leatherPodShape)
                .background(
                    Brush.verticalGradient(listOf(Color(0xFF242A2D), Color(0xFF121719), Color(0xFF080B0D)))
                )
                .border(1.dp, Brush.verticalGradient(listOf(Color(0xFF697478), Color(0xFF30383B))), leatherPodShape)
        ) {
            Image(leather, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            Box(
                Modifier.fillMaxSize().background(
                    Brush.verticalGradient(
                        listOf(Color.Black.copy(alpha = 0.05f), Color.Transparent, Color.Black.copy(alpha = 0.24f))
                    )
                )
            )
        }

        // Screen bezel: raised outer gray rim and deep black inner frame.
        val outerBezel = RoundedCornerShape(24.dp)
        Box(
            Modifier.offset(px(104f), py(46f)).size(px(764f), py(550f))
                .shadow(8.dp, outerBezel, clip = false)
                .clip(outerBezel)
                .background(
                    Brush.linearGradient(listOf(Color(0xFF778187), Color(0xFF30383C), Color(0xFF626D72)))
                )
                .border(
                    1.dp,
                    Brush.linearGradient(listOf(Color(0xFFB7C0C3), Color(0xFF515A5F), Color(0xFF9AA4A8))),
                    outerBezel
                )
        )
        val innerBezel = RoundedCornerShape(21.dp)
        Box(
            Modifier.offset(px(110f), py(52f)).size(px(758f), py(536f))
                .clip(innerBezel)
                .background(Brush.verticalGradient(listOf(Color(0xFF020405), Color(0xFF080C0E), Color(0xFF010203))))
                .border(1.dp, Color(0xFF667177).copy(alpha = 0.34f), innerBezel)
        )

        // Viewfinder dimensions match the reference inner screen.
        Box(
            Modifier.offset(px(114f), py(58f))
                .size(px(748f), py(536f))
                .clip(RoundedCornerShape(22.dp))
                .background(Color.Black)
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val primaryId = down.id
                        var lastPosition = down.position
                        var moved = false
                        var pinchDetected = false
                        var previousPinchDistance = 0f
                        while (true) {
                            val event = awaitPointerEvent()
                            val pressed = event.changes.filter { it.pressed }
                            if (pressed.size >= 2) {
                                val first = pressed[0].position
                                val second = pressed[1].position
                                val distance = hypot(first.x - second.x, first.y - second.y)
                                if (previousPinchDistance > 0f && distance > 0f) {
                                    val scaleDelta = (distance / previousPinchDistance).coerceIn(0.85f, 1.18f)
                                    if (kotlin.math.abs(scaleDelta - 1f) > 0.0001f) {
                                        currentOnPinch(scaleDelta)
                                    }
                                }
                                previousPinchDistance = distance
                                pinchDetected = true
                                event.changes.forEach { change ->
                                    if (change.pressed) change.consume()
                                }
                            } else {
                                val primary = event.changes.firstOrNull { it.id == primaryId } ?: break
                                if (primary.pressed) {
                                    lastPosition = primary.position
                                    val dx = lastPosition.x - down.position.x
                                    val dy = lastPosition.y - down.position.y
                                    if (hypot(dx, dy) > viewConfiguration.touchSlop) moved = true
                                    primary.consume()
                                } else {
                                    primary.consume()
                                    break
                                }
                            }
                        }
                        if (!pinchDetected && !moved) {
                            currentOnTapFocus(
                                (lastPosition.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f),
                                (lastPosition.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)
                            )
                        }
                    }
                }
        ) {
            preview()
            Canvas(Modifier.fillMaxSize()) {
                val grid = Color.White.copy(alpha = 0.28f)
                for (i in 1..2) {
                    val x = size.width * i / 3f
                    val y = size.height * i / 3f
                    if (gridVisible) {
                        drawLine(grid, Offset(x, 0f), Offset(x, size.height), 0.8.dp.toPx())
                        drawLine(grid, Offset(0f, y), Offset(size.width, y), 0.8.dp.toPx())
                    }
                }
                drawRect(
                    Color.White.copy(alpha = 0.96f),
                    topLeft = Offset(size.width * 0.115f, size.height * 0.19f),
                    size = Size(size.width * 0.77f, size.height * 0.62f),
                    style = Stroke(2.dp.toPx())
                )
                // Reuse the camera's filtered gravity/rotation-vector level sensor.
                // The gold bubble stays centered; the line rotates with actual device roll.
                val safeRoll = horizonRollDegrees.value.takeIf { it.isFinite() }?.coerceIn(-45f, 45f) ?: 0f
                val balanced = kotlin.math.abs(safeRoll) <= 0.5f
                val radians = Math.toRadians(-safeRoll.toDouble())
                val center = Offset(size.width * 0.5f, size.height * 0.5f)
                val halfSpan = size.width * 0.36f
                val dx = cos(radians).toFloat() * halfSpan
                val dy = sin(radians).toFloat() * halfSpan
                drawLine(
                    color = if (balanced) Color(0xFFE4C66D) else Color(0xFFD2AD5B),
                    start = Offset(center.x - dx, center.y - dy),
                    end = Offset(center.x + dx, center.y + dy),
                    strokeWidth = 1.15.dp.toPx()
                )
                drawCircle(Color(0xFF30291B).copy(alpha = 0.92f), radius = 4.1.dp.toPx(), center = center)
                drawCircle(Color(0xFFE8C96B), radius = 2.35.dp.toPx(), center = center)
            }
            AnimatedVisibility(
                visible = !hudHidden,
                modifier = Modifier.fillMaxSize(),
                enter = fadeIn(tween(180)),
                exit = fadeOut(tween(180))
            ) {
                FujiViewfinderHud(
                    modeLabel = "FUJIFILM X-PRO 3",
                    shutterText = shutterText,
                    apertureText = apertureText,
                    evText = String.format(Locale.US, "%+.1f", evValue),
                    isoText = isoText.removePrefix("ISO "),
                    kelvinText = kelvinText.removeSuffix("K"),
                    focusText = focusText,
                    filterText = activeFilter,
                    batteryPercent = batteryPercent,
                    temperatureText = statsLines.getOrNull(0) ?: "NHIỆT --",
                    timeText = statsLines.getOrNull(1) ?: "",
                    remainingText = statsLines.getOrNull(2) ?: "—",
                    flashText = if (nightShotActive) "☾ NIGHT SHOT" else flashText,
                    onFlash = onFlash,
                    evFraction = ((evValue - evMinimum) / (evMaximum - evMinimum).coerceAtLeast(0.01f)).coerceIn(0f, 1f),
                    showFocusSquare = false,
                    showExposureLadder = true,
                    modifier = Modifier.fillMaxSize()
                )
            }
            AnimatedVisibility(
                visible = focusReticleVisible,
                modifier = Modifier.offset(
                    x = previewContainerWidth * focusReticleX.coerceIn(0f, 1f) - afReticleSize / 2,
                    y = previewContainerHeight * focusReticleY.coerceIn(0f, 1f) - afReticleSize / 2
                ),
                enter = fadeIn(tween(150)) + scaleIn(initialScale = 0.58f, animationSpec = spring(dampingRatio = 0.34f, stiffness = 420f)),
                exit = fadeOut(tween(210)) + scaleOut(
                    targetScale = 0.58f,
                    animationSpec = spring(dampingRatio = 0.50f, stiffness = 460f)
                )
            ) {
                Canvas(Modifier.size(afReticleSize)) {
                    val stroke = size.minDimension * 0.03f
                    val arm = size.minDimension * 0.24f
                    val inset = size.minDimension * 0.075f
                    // The X-Pro touch-focus box remains yellow, matching the user's phone reference.
                    val color = Color(0xFFFFC85A)
                    val left = inset
                    val top = inset
                    val right = size.width - inset
                    val bottom = size.height - inset
                    drawLine(color, Offset(left, top), Offset(left + arm, top), stroke)
                    drawLine(color, Offset(left, top), Offset(left, top + arm), stroke)
                    drawLine(color, Offset(right - arm, top), Offset(right, top), stroke)
                    drawLine(color, Offset(right, top), Offset(right, top + arm), stroke)
                    drawLine(color, Offset(left, bottom - arm), Offset(left, bottom), stroke)
                    drawLine(color, Offset(left, bottom), Offset(left + arm, bottom), stroke)
                    drawLine(color, Offset(right - arm, bottom), Offset(right, bottom), stroke)
                    drawLine(color, Offset(right, bottom - arm), Offset(right, bottom), stroke)
                    // Match the standard-mode touch-focus reticle's four short center ticks.
                    val centerX = size.width * 0.5f
                    val centerY = size.height * 0.5f
                    val gap = size.minDimension * 0.19f
                    val tick = size.minDimension * 0.12f
                    drawLine(color, Offset(centerX - gap - tick, centerY), Offset(centerX - gap, centerY), stroke)
                    drawLine(color, Offset(centerX + gap, centerY), Offset(centerX + gap + tick, centerY), stroke)
                    drawLine(color, Offset(centerX, centerY - gap - tick), Offset(centerX, centerY - gap), stroke)
                    drawLine(color, Offset(centerX, centerY + gap), Offset(centerX, centerY + gap + tick), stroke)
                }
            }
        }

        // Left camera controls: flash, timer, HUD/frame and Night Shot.
        val leftKeySize = 45.dp
        XProRoundIconButton(
            "flash",
            Modifier.offset(px(20f), py(51f)).size(leftKeySize, 44.dp),
            onFlash
        )
        XProRoundIconButton(
            "timer",
            Modifier.offset(px(20f), py(114f)).size(leftKeySize, 44.dp),
            onTimer
        )
        XProRoundIconButton(
            "frame",
            Modifier.offset(px(20f), py(176f)).size(leftKeySize, 44.dp),
            onClick = { hudHidden = !hudHidden }
        )
        XProRoundIconButton(
            "night",
            Modifier.offset(px(20f), py(239f)).size(leftKeySize, 44.dp),
            onNightShot,
            active = nightShotActive
        )

        // The narrow right rail follows the supplied film-camera reference:
        // thumbnail, quick filter, live grid, then interface selector.
        val sideKeyWidth = px(76f)
        XProGalleryButton(
            Modifier.offset(px(884f), py(75f)).size(sideKeyWidth, py(96f)),
            albumThumbnail,
            onGallery
        )
        XProGridButton(
            modifier = Modifier.offset(px(884f), py(185f)).size(sideKeyWidth, py(98f)),
            enabled = gridVisible,
            onClick = { gridVisible = !gridVisible }
        )
        CameraInterfaceSwitcher(
            selected = selectedInterface,
            expanded = interfaceMenuExpanded,
            onToggle = onInterfaceToggle,
            onSelect = onInterfaceSelect,
            layout = CameraInterfaceSwitcherLayout.STANDARD_COLUMN,
            modifier = Modifier.offset(px(884f), py(296f)).size(sideKeyWidth, py(208f))
        )

        val plateShape = RoundedCornerShape(13.dp)
        Box(
            Modifier.offset(px(1008f), py(79f))
                .size(px(481f), py(245f))
                .shadow(9.dp, plateShape, clip = false)
                .clip(plateShape)
                .background(
                    Brush.verticalGradient(listOf(Color(0xFF343D42), Color(0xFF20272B), Color(0xFF13191C)))
                )
                .border(
                    1.dp,
                    Brush.linearGradient(listOf(Color(0xFF7E8B90), Color(0xFF3B464B), Color(0xFF67747A))),
                    plateShape
                )
                .padding(8.dp)
        ) {
            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Row(
                        Modifier.fillMaxWidth().height(54.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF252B2E))
                            .border(1.dp, Color(0xFF3C474B), RoundedCornerShape(8.dp))
                            .padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val modeLabel = when (novaMode) {
                            "nova1" -> "LUNA NOVA 1 · 60MP"
                            "raw" -> "RAW"
                            else -> "MẶC ĐỊNH"
                        }
                        Text(
                            modeLabel,
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 1,
                            softWrap = false,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Clip,
                            modifier = Modifier.weight(1.25f)
                        )
                        Text(
                            statsLines.getOrNull(0) ?: "NHIỆT PIN: --°C",
                            color = Color(0xFFF1F3F3),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1.15f)
                        )
                        Text(
                            statsLines.getOrNull(1) ?: "GIỜ: --",
                            color = Color(0xFFF1F3F3),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                            modifier = Modifier.weight(0.92f)
                        )
                        Text(
                            "PIN: " + batteryPercent.coerceIn(0, 100) + "%",
                            color = Color(0xFFF1F3F3),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.weight(0.72f)
                        )
                        Text(
                            statsLines.getOrNull(2) ?: "CÒN: -- ẢNH",
                            color = Color(0xFF86E5DF),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1.05f)
                        )
                    }
                Row(
                    Modifier.fillMaxWidth().weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    XProFilterDisplay(
                        activeFilter,
                        filterItems,
                        onFilterSelect,
                        Modifier.weight(1.90f).fillMaxHeight()
                    )
                    Column(
                        Modifier.weight(0.80f).height(66.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF252B2E))
                            .border(1.dp, Color(0xFF3C474B), RoundedCornerShape(8.dp))
                            .padding(horizontal = 8.dp, vertical = 7.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            Modifier.fillMaxWidth().animaTClickable { focusSliderActive = !focusSliderActive },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                if (focusSliderActive) "LẤY NÉT" else "EV",
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                if (focusSliderActive) focusText else String.format(Locale.US, "%.1f", evValue),
                                color = if (focusSliderActive) Color(0xFFFF7770) else Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                        val evFraction = ((evValue - evMinimum) /
                            (evMaximum - evMinimum).coerceAtLeast(0.01f)).coerceIn(0f, 1f)
                        XProEvTickRuler(
                            fraction = if (focusSliderActive) focusFraction else evFraction,
                            onChange = { fraction ->
                                if (focusSliderActive) onFocusChange(fraction)
                                else onEvChange(evMinimum + fraction * (evMaximum - evMinimum))
                            },
                            onFinished = {
                                if (focusSliderActive) onFocusFinished() else onEvFinished()
                            },
                            modifier = Modifier.fillMaxWidth().height(36.dp)
                        )
                    }
                }
            }
        }

        // Minimal X-Pro zoom keys keep the original tap and press-and-hold repeat semantics.
        val zoomKeyX = px(1202f)
        val zoomKeyY = py(326f)
        val zoomKeyHeight = py(68f)
        // Keep at least 12 logical device dp between the zoom keys even at minimum scale.
        val zoomKeyGap = maxOf(py(24f), 12.dp / designScale)
        XProMinimalZoomKey(
            label = "T",
            secondary = "PHÓNG TO",
            modifier = Modifier.offset(zoomKeyX, zoomKeyY).size(px(76f), zoomKeyHeight),
            onHold = { onZoomFrame(1) },
            onHoldEnd = onZoomFinished
        ) {
            onZoomFrame(1)
            onZoomFinished()
        }
        XProMinimalZoomKey(
            label = "W",
            secondary = "THU NHỎ",
            modifier = Modifier.offset(zoomKeyX, zoomKeyY + zoomKeyHeight + zoomKeyGap).size(px(76f), zoomKeyHeight),
            onHold = { onZoomFrame(-1) },
            onHoldEnd = onZoomFinished
        ) {
            onZoomFrame(-1)
            onZoomFinished()
        }

        // Watermark toggle from the X-Pro side control plate.
        XProWatermarkButton(
            enabled = watermarkEnabled,
            modifier = Modifier.offset(px(1445f), py(356f)).size(px(42f), py(42f)),
            onClick = {
                val next = !watermarkEnabled
                if (WatermarkPreferences.setEnabled(watermarkPrefs, next)) {
                    watermarkEnabled = next
                }
            }
        )
        // Match the default camera shutter's 88% chrome ring and concentric dark center.
        Box(
            Modifier.offset(px(1315f), py(436f)).size(px(170f), py(170f))
                .zIndex(12f)
                .pointerInput(onShutter, onShutterHoldStart, onShutterHoldEnd) {
                    detectTapGestures(onPress = {
                        var longPressTriggered = false
                        val hold = kotlinx.coroutines.CoroutineScope(kotlin.coroutines.coroutineContext).launch {
                            delay(420L)
                            longPressTriggered = true
                            onShutterHoldStart()
                        }
                        val released = tryAwaitRelease()
                        hold.cancel()
                        if (longPressTriggered) onShutterHoldEnd() else if (released) onShutter()
                    })
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(Modifier.size(px(152f))) {
                val c = center
                val rad = size.minDimension / 2f
                drawCircle(
                    Brush.verticalGradient(listOf(Color(0xFF5F696E), Color(0xFF242D31), Color(0xFF111619))),
                    rad,
                    c
                )
                drawCircle(
                    Brush.linearGradient(listOf(Color(0xFFB4BEC2), Color(0xFF6F7A7F), Color(0xFFD2D8DA))),
                    rad * 0.96f,
                    c,
                    style = Stroke(2.dp.toPx())
                )
                drawCircle(Brush.verticalGradient(listOf(Color(0xFF020405), Color(0xFF0D1215))), rad * 0.82f, c)
                drawCircle(
                    Brush.linearGradient(listOf(Color(0xFF5B666B), Color(0xFF252D31))),
                    rad * 0.72f,
                    c,
                    style = Stroke(1.dp.toPx())
                )
                drawCircle(Brush.verticalGradient(listOf(Color(0xFF222A2E), Color(0xFF080B0D))), rad * 0.69f, c)
                drawLine(
                    Color.White.copy(alpha = 0.18f),
                    Offset(c.x - rad * 0.35f, c.y - rad * 0.52f),
                    Offset(c.x + rad * 0.18f, c.y - rad * 0.52f),
                    1.dp.toPx(),
                    cap = androidx.compose.ui.graphics.StrokeCap.Round
                )
            }
        }
        XProNovaModeSelector(
            selectedMode = novaMode,
            expanded = lunaMenuExpanded,
            onToggle = { lunaMenuExpanded = !lunaMenuExpanded },
            onSelect = { selected -> onNovaModeSelect(selected); lunaMenuExpanded = false },
            modifier = Modifier.offset(px(1000f), py(559f)).size(px(282f), py(61f))
        )
        Box(
            Modifier.offset(px(1480f), py(28f)).size(px(42f), py(42f))
                .clip(RoundedCornerShape(10.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF424A4F), Color(0xFF1B2226))))
                .border(1.dp, Color(0xFF748086), RoundedCornerShape(10.dp))
                .animaTClickable(onClick = onSettings),
            contentAlignment = Alignment.Center
        ) {
            Text("⚙", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
        }
        Image(logo, contentDescription = "FUJIFILM",
            modifier = Modifier.offset(px(378f), py(614f)).size(px(286f), py(40f)),
            contentScale = ContentScale.Fit)
                }
            }
        }
    }
}

@Composable
private fun XProFilterDisplay(
    activeFilter: String,
    items: List<Pair<String, String>>,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val safeItems = remember(items) { items.ifEmpty { listOf("None" to "Mặc định") } }
    val activeIndex = safeItems.indexOfFirst { it.first == activeFilter }.coerceAtLeast(0)
    val currentName = safeItems[activeIndex].second
    var dragDistance by remember { mutableFloatStateOf(0f) }
    Column(
        modifier.clip(RoundedCornerShape(8.dp))
            .shadow(4.dp, RoundedCornerShape(8.dp), clip = false)
            .background(Brush.verticalGradient(listOf(Color(0xFFE9ECE8), Color(0xFFBFC8C3))))
            .border(1.dp, Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0xFF828D88))), RoundedCornerShape(8.dp))
            .padding(7.dp)
            .pointerInput(safeItems, activeIndex) {
                detectVerticalDragGestures(
                    onDragEnd = {
                        if (dragDistance < -18f) onSelect(safeItems[(activeIndex + 1).mod(safeItems.size)].first)
                        else if (dragDistance > 18f) onSelect(safeItems[(activeIndex - 1 + safeItems.size).mod(safeItems.size)].first)
                        dragDistance = 0f
                    },
                    onDragCancel = { dragDistance = 0f }
                ) { change, amount -> change.consume(); dragDistance += amount }
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Text("MÔ PHỎNG MÀU PHIM FUJIFILM", color = Color(0xFF323536), fontSize = 11.sp, fontWeight = FontWeight.Black)
        Box(
            Modifier.fillMaxWidth().weight(1f).padding(vertical = 5.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFFF4F6F2), Color(0xFFD4DAD6))))
                .border(1.dp, Color(0xFFADB7B1), RoundedCornerShape(5.dp)),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("CỔ ĐIỂN", color = Color(0xFF424646), fontSize = 13.sp, letterSpacing = 1.sp, fontWeight = FontWeight.Bold)
                AnimatedContent(
                    targetState = currentName,
                    transitionSpec = { fadeIn(tween(190)) togetherWith fadeOut(tween(145)) },
                    label = "xpro3-film-simulation-crossfade"
                ) { animatedName ->
                    Text(animatedName.uppercase(Locale.US), color = Color(0xFF17191A), fontSize = 18.sp,
                        fontWeight = FontWeight.Black, lineHeight = 17.sp, textAlign = TextAlign.Center)
                }
                Text(String.format(Locale.US, "%d/%d", activeIndex + 1, safeItems.size), color = Color(0xFF45494A), fontSize = 11.sp)
            }
        }
}
}

@Composable
private fun XProEvTickRuler(
    fraction: Float,
    onChange: (Float) -> Unit,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val currentOnChange by rememberUpdatedState(onChange)
    val currentOnFinished by rememberUpdatedState(onFinished)
    Box(
        modifier.clip(RoundedCornerShape(7.dp))
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    fun update(x: Float) {
                        val normalized = (x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                        currentOnChange(((normalized - 0.06f) / 0.88f).coerceIn(0f, 1f))
                    }
                    update(down.position.x)
                    down.consume()
                    var finished = false
                    while (!finished) {
                        val event = awaitPointerEvent(PointerEventPass.Main)
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        update(change.position.x)
                        change.consume()
                        if (!change.pressed) finished = true
                    }
                    currentOnFinished()
                }
            }
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val hh = size.height
            val radius = hh * 0.28f
            drawRoundRect(
                Brush.verticalGradient(listOf(Color(0xFF4A555A), Color(0xFF222A2E), Color(0xFF151B1E))),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(radius)
            )
            drawRoundRect(
                Color(0xFF7A7C80),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(radius),
                style = Stroke(hh * 0.06f)
            )
            for (i in 0..12) {
                val x = size.width * 0.06f + size.width * 0.88f * i / 12f
                val major = i % 2 == 0
                drawLine(
                    Color(0xFFDADADA),
                    Offset(x, hh * if (major) 0.22f else 0.34f),
                    Offset(x, hh * if (major) 0.78f else 0.66f),
                    hh * 0.06f
                )
            }
            val cursorX = size.width * (0.06f + 0.88f * fraction.coerceIn(0f, 1f))
            drawLine(
                Color.White,
                Offset(cursorX, hh * 0.06f),
                Offset(cursorX, hh * 0.94f),
                hh * 0.10f,
                cap = androidx.compose.ui.graphics.StrokeCap.Round
            )
        }
    }
}

@Composable
private fun XProMinimalZoomKey(
    label: String,
    secondary: String,
    modifier: Modifier,
    onHold: () -> Unit,
    onHoldEnd: () -> Unit,
    onClick: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val currentClick by rememberUpdatedState(onClick)
    val currentHold by rememberUpdatedState(onHold)
    val currentHoldEnd by rememberUpdatedState(onHoldEnd)
    val holdFired = remember { booleanArrayOf(false) }
    var pressed by remember { mutableStateOf(false) }
    Box(
        modifier.shadow(5.dp, RoundedCornerShape(9.dp), clip = false)
            .clip(RoundedCornerShape(9.dp))
            .background(
                Brush.verticalGradient(
                    if (pressed) listOf(Color(0xFF556166), Color(0xFF303A3E), Color(0xFF1B2326))
                    else listOf(Color(0xFF444F54), Color(0xFF222B2F), Color(0xFF12181B))
                )
            )
            .border(1.dp, Brush.linearGradient(listOf(Color(0xFF98A3A7), Color(0xFF657276))), RoundedCornerShape(9.dp))
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        pressed = true
                        holdFired[0] = false
                        val repeatJob = scope.launch {
                            delay(350L)
                            while (true) {
                                holdFired[0] = true
                                currentHold()
                                // Match the 30 Hz camera-command queue instead of waking on every display frame.
                                delay(CAMERA_ZOOM_HOLD_REPEAT_INTERVAL_MS)
                            }
                        }
                        try {
                            tryAwaitRelease()
                        } finally {
                            repeatJob.cancel()
                            if (holdFired[0]) currentHoldEnd()
                            pressed = false
                        }
                    },
                    onTap = { if (!holdFired[0]) currentClick() }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(label, color = Color(0xFFF2F5F5), fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
            Text(secondary, color = Color(0xFFA6B5B7), fontSize = 10.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.8.sp)
        }
    }
}

@Composable
private fun XProFocusModeToggle(active: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier.clip(CircleShape)
            .background(if (active) Color(0xFFE85B58) else Color(0xFF30383B))
            .border(1.dp, if (active) Color(0xFFFFB2AA) else Color(0xFF596367), CircleShape)
            .animaTClickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.fillMaxSize().padding(4.dp)) {
            if (active) {
                drawCircle(Color(0xFFFF514C).copy(alpha = 0.22f), radius = size.minDimension * 0.46f)
                drawCircle(Color(0xFFFFC0BA).copy(alpha = 0.42f), radius = size.minDimension * 0.37f, style = Stroke(1.1.dp.toPx()))
            } else {
                drawCircle(Color.Black.copy(alpha = 0.26f), radius = size.minDimension * 0.37f, style = Stroke(1.dp.toPx()))
            }
            drawCircle(Color.White.copy(alpha = if (active) 0.98f else 0.58f), radius = size.minDimension * 0.22f)
        }
    }
}

@Composable
private fun XProSliderTrack(
    fraction: Float,
    onChange: (Float) -> Unit,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val currentOnChange by rememberUpdatedState(onChange)
    val currentOnFinished by rememberUpdatedState(onFinished)
    Box(
        modifier.clip(RoundedCornerShape(50))
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val pointerId = down.id
                    fun update(x: Float) {
                        currentOnChange((x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f))
                    }
                    update(down.position.x)
                    down.consume()
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Main)
                        val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                        update(change.position.x)
                        change.consume()
                        if (!change.pressed) break
                    }
                    currentOnFinished()
                }
            },
        contentAlignment = Alignment.CenterStart
    ) {
        Canvas(Modifier.fillMaxSize()) {
            drawLine(Color(0xFF17191A), Offset(0f, size.height / 2f), Offset(size.width, size.height / 2f), 6.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
            drawLine(Color(0xFF9FA4A5), Offset(0f, size.height / 2f), Offset(size.width, size.height / 2f), 2.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
            val x = size.width * fraction.coerceIn(0f, 1f)
            drawCircle(Color(0xFF282B2D), 10.dp.toPx(), Offset(x, size.height / 2f + 1.dp.toPx()))
            drawCircle(Color(0xFFF0F2F2), 8.5.dp.toPx(), Offset(x, size.height / 2f))
            drawCircle(Color.White.copy(alpha = 0.65f), 3.dp.toPx(), Offset(x - 2.dp.toPx(), size.height / 2f - 2.dp.toPx()))
        }
    }
}


@Composable
private fun XProRoundIconButton(
    kind: String,
    modifier: Modifier,
    onClick: () -> Unit,
    active: Boolean = false
) {
    Box(
        modifier.shadow(6.dp, CircleShape, clip = false)
            .clip(CircleShape)
            .background(
                Brush.verticalGradient(
                    if (active) listOf(Color(0xFF6F5724), Color(0xFF352B18), Color(0xFF14110A))
                    else listOf(Color(0xFF586267), Color(0xFF293236), Color(0xFF141B1E))
                )
            )
            .border(
                1.dp,
                if (active) Color(0xFFFFD36D) else Color(0xFF8B989D),
                CircleShape
            )
            .animaTClickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.fillMaxSize().padding(2.dp)) {
            val edge = size.minDimension
            drawCircle(Color.White.copy(alpha = 0.42f), radius = edge * 0.46f, style = Stroke(1.dp.toPx()))
        }
        Canvas(Modifier.size(24.dp)) {
            val white = Color.White.copy(alpha = 0.96f)
            val stroke = 1.7.dp.toPx()
            val cx = size.width / 2f
            val cy = size.height / 2f
            when (kind) {
                "flash" -> {
                    val p = Path().apply {
                        moveTo(cx + size.width * 0.05f, size.height * 0.02f)
                        lineTo(cx - size.width * 0.30f, cy + size.height * 0.08f)
                        lineTo(cx - size.width * 0.02f, cy + size.height * 0.08f)
                        lineTo(cx - size.width * 0.12f, size.height * 0.96f)
                        lineTo(cx + size.width * 0.34f, cy - size.height * 0.10f)
                        lineTo(cx + size.width * 0.06f, cy - size.height * 0.10f)
                        close()
                    }
                    drawPath(p, white)
                }
                "timer" -> {
                    drawCircle(white, size.minDimension * 0.36f, Offset(cx, cy + 1.dp.toPx()), style = Stroke(stroke))
                    drawLine(white, Offset(cx, cy), Offset(cx, cy - size.height * 0.20f), stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round)
                    drawLine(white, Offset(cx, cy), Offset(cx + size.width * 0.17f, cy + size.height * 0.08f), stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round)
                    drawLine(white, Offset(cx, size.height * 0.05f), Offset(cx, 0f), stroke)
                    drawLine(white, Offset(cx - size.width * 0.13f, 0f), Offset(cx + size.width * 0.13f, 0f), stroke)
                }
                "night" -> {
                    drawCircle(white, size.minDimension * 0.34f, Offset(cx, cy), style = Stroke(stroke))
                    drawCircle(Color(0xFF293236), size.minDimension * 0.31f, Offset(cx + size.width * 0.12f, cy - size.height * 0.08f))
                    drawCircle(white, size.minDimension * 0.34f, Offset(cx, cy), style = Stroke(stroke))
                    drawCircle(Color(0xFF293236), size.minDimension * 0.29f, Offset(cx + size.width * 0.13f, cy - size.height * 0.08f))
                    drawCircle(white, 1.2.dp.toPx(), Offset(cx - size.width * 0.18f, cy + size.height * 0.16f))
                }
                "frame" -> {
                    val inset = size.width * 0.16f
                    val arm = size.width * 0.20f
                    val left = inset; val top = inset; val right = size.width - inset; val bottom = size.height - inset
                    listOf(
                        Offset(left, top) to Offset(left + arm, top), Offset(left, top) to Offset(left, top + arm),
                        Offset(right - arm, top) to Offset(right, top), Offset(right, top) to Offset(right, top + arm),
                        Offset(left, bottom) to Offset(left + arm, bottom), Offset(left, bottom - arm) to Offset(left, bottom),
                        Offset(right - arm, bottom) to Offset(right, bottom), Offset(right, bottom - arm) to Offset(right, bottom)
                    ).forEach { (a, b) -> drawLine(white, a, b, stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round) }
                }
            }
        }
    }
}

@Composable
private fun XProSideFilterButton(
    modifier: Modifier,
    activeFilter: String,
    onClick: () -> Unit
) {
    Box(
        modifier.shadow(5.dp, RoundedCornerShape(10.dp), clip = false)
            .clip(RoundedCornerShape(10.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFF485257), Color(0xFF242D31), Color(0xFF141A1D))))
            .border(1.dp, Color(0xFF68767B), RoundedCornerShape(10.dp))
            .animaTClickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Canvas(Modifier.size(33.dp)) {
                val color = Color(0xFFF5B81C)
                drawCircle(color, size.minDimension * 0.18f, Offset(size.width * 0.50f, size.height * 0.30f))
                drawCircle(color, size.minDimension * 0.18f, Offset(size.width * 0.30f, size.height * 0.67f))
                drawCircle(color, size.minDimension * 0.18f, Offset(size.width * 0.70f, size.height * 0.67f))
            }
            Text("BỘ LỌC", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center)
            Text(activeFilter.take(8).uppercase(Locale.US), color = Color(0xFFFFD36D), fontSize = 7.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        }
    }
}

@Composable
private fun XProGridButton(
    modifier: Modifier,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier.shadow(5.dp, RoundedCornerShape(10.dp), clip = false)
            .clip(RoundedCornerShape(10.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFF485257), Color(0xFF242D31), Color(0xFF141A1D))))
            .border(1.dp, if (enabled) Color(0xFFF5B81C) else Color(0xFF596468), RoundedCornerShape(10.dp))
            .animaTClickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.size(33.dp)) {
            val line = if (enabled) Color(0xFFF5B81C) else Color.White.copy(alpha = 0.58f)
            for (index in 1..2) {
                val p = size.width * index / 3f
                drawLine(line, Offset(p, 2.dp.toPx()), Offset(p, size.height - 2.dp.toPx()), 1.1.dp.toPx())
                drawLine(line, Offset(2.dp.toPx(), p), Offset(size.width - 2.dp.toPx(), p), 1.1.dp.toPx())
            }
        }
    }
}

@Composable
private fun XProWatermarkButton(
    enabled: Boolean,
    modifier: Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier.shadow(4.dp, CircleShape, clip = false)
            .clip(CircleShape)
            .background(Brush.radialGradient(listOf(Color(0xFF41484C), Color(0xFF121719))))
            .border(1.dp, if (enabled) Color(0xFFFFC85A) else Color(0xFF626D72), CircleShape)
            .animaTClickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier.size(16.dp).clip(CircleShape)
                .background(if (enabled) Color(0xFFFFC85A) else Color(0xFF6D7376))
        )
    }
}

@Composable
private fun XProMenuButton(modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier.shadow(5.dp, RoundedCornerShape(10.dp), clip = false)
            .clip(RoundedCornerShape(10.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFF485257), Color(0xFF242D31), Color(0xFF141A1D))))
            .border(1.dp, Brush.linearGradient(listOf(Color(0xFF9AA5A9), Color(0xFF596468))), RoundedCornerShape(10.dp))
            .animaTClickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.size(36.dp, 30.dp)) {
            for (i in 0..2) {
                val y = size.height * (0.18f + i * 0.32f)
                drawLine(Color.White, Offset(size.width * 0.12f, y), Offset(size.width * 0.88f, y),
                    3.0.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
            }
        }
    }
}

@Composable
private fun XProNovaModeSelector(
    selectedMode: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val label = when (selectedMode) {
        "nova1" -> "LUNA NOVA 1 · 60MP"
        "raw" -> "RAW"
        else -> "ORIGINAL"
    }
    Box(modifier, contentAlignment = Alignment.CenterStart) {
        AnimatedVisibility(
            visible = !expanded,
            enter = fadeIn(tween(120)) + scaleIn(
                initialScale = 0.72f,
                animationSpec = spring(dampingRatio = 0.42f, stiffness = 520f)
            ),
            exit = fadeOut(tween(90)) + scaleOut(
                targetScale = 0.74f,
                animationSpec = spring(dampingRatio = 0.46f, stiffness = 600f)
            )
        ) {
            Row(
                Modifier.fillMaxSize().clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF252B2E))
                    .border(1.dp, Color(0xFF596468), RoundedCornerShape(10.dp))
                    .animaTClickable(onClick = onToggle)
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier.padding(vertical = 5.dp)
                ) {
                    Text(
                        "CHẾ ĐỘ ẢNH",
                        color = Color.White.copy(alpha = 0.70f),
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                    Text(
                        label,
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                        softWrap = false,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Clip
                    )
                }
                Text("⌄", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Black)
            }
        }
        AnimatedVisibility(
            visible = expanded,
            enter = expandHorizontally(
                expandFrom = Alignment.CenterHorizontally,
                animationSpec = spring(dampingRatio = 0.40f, stiffness = 520f)
            ) + fadeIn(tween(90)) + scaleIn(
                initialScale = 0.72f,
                animationSpec = spring(dampingRatio = 0.40f, stiffness = 520f)
            ),
            exit = shrinkHorizontally(
                shrinkTowards = Alignment.CenterHorizontally,
                animationSpec = spring(dampingRatio = 0.48f, stiffness = 620f)
            ) + fadeOut(tween(100)) + scaleOut(targetScale = 0.76f)
        ) {
            Row(
                Modifier.fillMaxSize().clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF202629))
                    .border(1.dp, Color(0xFF596468), RoundedCornerShape(10.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf(
                    "nova1" to "NOVA 1\n60MP",
                    "raw" to "RAW",
                    "off" to "ORIGINAL"
                ).forEach { (mode, text) ->
                    Box(
                        Modifier.weight(1f).fillMaxHeight()
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                if (selectedMode == mode) Color(0xFF31585A)
                                else Color(0xFF2B3235)
                            )
                            .border(
                                1.dp,
                                if (selectedMode == mode) Color(0xFF91D3CC) else Color(0xFF566166),
                                RoundedCornerShape(8.dp)
                            )
                            .animaTClickable {
                                if (selectedMode == mode) onToggle() else onSelect(mode)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text,
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            textAlign = TextAlign.Center,
                            lineHeight = 12.sp,
                            maxLines = 2
                        )
                    }
                }
                Box(
                    Modifier.width(17.dp).fillMaxHeight()
                        .clip(RoundedCornerShape(7.dp))
                        .background(Color(0xFF30383B))
                        .border(1.dp, Color(0xFF596468), RoundedCornerShape(7.dp))
                        .animaTClickable(onClick = onToggle),
                    contentAlignment = Alignment.Center
                ) {
                    Text("⌃", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Black)
                }
            }
        }
    }
}

@Composable
private fun XProGalleryButton(modifier: Modifier, thumbnail: ImageBitmap?, onClick: () -> Unit) {
    Box(
        modifier.shadow(5.dp, RoundedCornerShape(10.dp), clip = false)
            .clip(RoundedCornerShape(10.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFF485257), Color(0xFF242D31), Color(0xFF141A1D))))
            .border(1.dp, Brush.linearGradient(listOf(Color(0xFF9AA5A9), Color(0xFF596468))), RoundedCornerShape(10.dp))
            .animaTClickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (thumbnail != null) {
            // Match the standard camera Album key: the latest capture fills the whole key.
            Image(
                thumbnail,
                contentDescription = "Ảnh vừa chụp",
                modifier = Modifier.fillMaxSize().padding(6.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .border(1.dp, Color(0xFFB9C4C5), RoundedCornerShape(7.dp)),
                contentScale = ContentScale.Crop
            )
        } else {
            Box(
                Modifier.fillMaxSize().padding(6.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(Color(0xFF30383B))
                    .border(1.dp, Color(0xFF596468), RoundedCornerShape(7.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text("▣", color = Color.White.copy(alpha = 0.92f), fontSize = 37.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun XProSquareButton(label: String, modifier: Modifier, onClick: () -> Unit, large: Boolean = false, accent: Boolean = false) {
    Box(
        modifier.clip(RoundedCornerShape(9.dp))
            .background(if (accent) Color(0xFF31585A) else Color(0xFF252B2E))
            .border(1.dp, if (accent) Color(0xFF91D3CC) else Color(0xFF596468), RoundedCornerShape(9.dp))
            .animaTClickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = Color.White, fontSize = if (large) 23.sp else 10.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, lineHeight = 13.sp)
    }
}

@Composable
private fun XProStandardButton(modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier.clip(RoundedCornerShape(9.dp))
            .background(Color(0xFF252B2E))
            .border(1.dp, Color(0xFF596468), RoundedCornerShape(9.dp))
            .animaTClickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        FujiIconGlyph("camera", Modifier.size(36.dp), Color.White.copy(alpha = 0.86f))
        Text("MÁY ẢNH", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun XProBatteryGlyph(percent: Int, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val stroke = 1.55.dp.toPx()
        val left = stroke + 0.5.dp.toPx()
        val top = 2.6.dp.toPx()
        val bodyWidth = size.width * 0.82f
        val bodyHeight = (size.height - top * 2f).coerceAtLeast(1f)
        val bodyCorner = androidx.compose.ui.geometry.CornerRadius(3.dp.toPx())
        val bodyTopLeft = Offset(left, top)
        val bodySize = Size(bodyWidth, bodyHeight)

        // A subtle drawn halo follows the battery silhouette; avoid View.shadow(), whose
        // rectangular layer produced a detached square shadow around this transparent glyph.
        drawRoundRect(
            color = Color.White.copy(alpha = 0.12f),
            topLeft = Offset(left - 1.dp.toPx(), top - 1.dp.toPx()),
            size = Size(bodyWidth + 2.dp.toPx(), bodyHeight + 2.dp.toPx()),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(4.dp.toPx()),
            style = Stroke(width = 2.8.dp.toPx())
        )
        drawRoundRect(
            color = Color(0xFF172126).copy(alpha = 0.62f),
            topLeft = bodyTopLeft,
            size = bodySize,
            cornerRadius = bodyCorner
        )
        val pad = 2.5.dp.toPx()
        val innerLeft = left + stroke + pad
        val innerTop = top + stroke + pad
        val innerWidth = (bodyWidth - 2f * (stroke + pad)).coerceAtLeast(0f)
        val innerHeight = (bodyHeight - 2f * (stroke + pad)).coerceAtLeast(0f)
        val fraction = percent.coerceIn(0, 100) / 100f
        val fillWidth = innerWidth * fraction
        if (fillWidth > 0f && innerHeight > 0f) {
            val fillColors = if (percent <= 15) {
                listOf(Color(0xFFFF9B91), Color(0xFFE84D50), Color(0xFFB92735))
            } else {
                listOf(Color.White, Color(0xFFE2F0F4), Color(0xFFB8CDD4))
            }
            drawRoundRect(
                brush = Brush.verticalGradient(fillColors, startY = innerTop, endY = innerTop + innerHeight),
                topLeft = Offset(innerLeft, innerTop),
                size = Size(fillWidth, innerHeight),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(1.6.dp.toPx())
            )
            drawLine(
                color = Color.White.copy(alpha = 0.50f),
                start = Offset(innerLeft + 1.dp.toPx(), innerTop + 0.7.dp.toPx()),
                end = Offset(innerLeft + (fillWidth - 1.dp.toPx()).coerceAtLeast(0f), innerTop + 0.7.dp.toPx()),
                strokeWidth = 0.75.dp.toPx()
            )
        }
        drawRoundRect(
            color = Color.White.copy(alpha = 0.94f),
            topLeft = bodyTopLeft,
            size = bodySize,
            cornerRadius = bodyCorner,
            style = Stroke(width = stroke)
        )
        val tipLeft = left + bodyWidth + 1.2.dp.toPx()
        val tipTop = top + bodyHeight * 0.30f
        val tipWidth = (size.width - tipLeft - 0.5.dp.toPx()).coerceAtLeast(0f)
        val tipHeight = bodyHeight * 0.40f
        drawRoundRect(
            brush = Brush.verticalGradient(
                listOf(Color.White, Color(0xFFDDE8EC)),
                startY = tipTop,
                endY = tipTop + tipHeight
            ),
            topLeft = Offset(tipLeft, tipTop),
            size = Size(tipWidth, tipHeight),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(0.8.dp.toPx())
        )
    }
}

@Composable
internal fun XPro3ModeGlyph(modifier: Modifier = Modifier) {
    Box(modifier.size(40.dp).clip(RoundedCornerShape(8.dp)).background(Color(0xFF252B2E)).border(1.dp, Color(0xFF596468), RoundedCornerShape(8.dp)), contentAlignment = Alignment.Center) {
        Text("X3", color = Color.White, fontWeight = FontWeight.Black, fontSize = 14.sp, letterSpacing = 1.sp)
    }
}
