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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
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
    lunaMode: String,
    focusReticleX: Float,
    focusReticleY: Float,
    focusReticleVisible: Boolean,
    focusStatus: Int,
    activeFilter: String,
    filterItems: List<Pair<String, String>>,
    onFlash: () -> Unit,
    onTimer: () -> Unit,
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
    onLunaModeSelect: (String) -> Unit,
    onZoomFrame: (Int) -> Unit,
    onZoomFinished: () -> Unit,
    onFilterSelect: (String) -> Unit
) {
    BoxWithConstraints(modifier.fillMaxSize()) {
        // Fit the fixed camera-body design canvas uniformly to the available landscape bounds.
        // Scaling the local density keeps dp geometry and sp typography proportional on each device.
        val baseDensity = LocalDensity.current
        val designScale = minOf(maxWidth / 1536.dp, maxHeight / 688.dp).coerceAtLeast(0.25f)
        val designWidth = 1536.dp * designScale
        val designHeight = 688.dp * designScale
        val horizontalInset = (maxWidth - designWidth) / 2f
        val verticalInset = (maxHeight - designHeight) / 2f
        Box(Modifier.offset(horizontalInset, verticalInset).size(designWidth, designHeight)) {
            CompositionLocalProvider(
                LocalDensity provides Density(
                    density = baseDensity.density * designScale,
                    fontScale = baseDensity.fontScale
                )
            ) {
                Box(Modifier.fillMaxSize()) {
                    fun px(value: Float): Dp = value.dp
                    fun py(value: Float): Dp = value.dp
                    val previewContainerWidth = px(748f)
                    val previewContainerHeight = py(552f)
                    val afReticleSize = py(66f)
                    fun spx(value: Float) = value.sp
                    var hudHidden by remember { mutableStateOf(false) }
                    var focusSliderActive by remember { mutableStateOf(false) }
                    var lunaMenuExpanded by remember { mutableStateOf(false) }

        // Only the exterior canvas changes to a glossy graphite finish.
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    listOf(Color(0xFF565B5F), Color(0xFF373C40), Color(0xFF202427), Color(0xFF121619))
                )
            )
        )
        Box(
            Modifier.fillMaxSize().background(
                Brush.linearGradient(
                    listOf(Color.White.copy(alpha = 0.17f), Color.Transparent, Color.Black.copy(alpha = 0.34f))
                )
            )
        )

        val bodyShape = RoundedCornerShape(34.dp)
        Box(
            Modifier.offset(px(84f), py(15f))
                .size(px(884f), py(658f))
                .shadow(16.dp, bodyShape)
                .clip(bodyShape)
                .background(Brush.verticalGradient(listOf(Color(0xFF414344), Color(0xFF222526), Color(0xFF111314))))
                .border(1.2.dp, Color(0xFF777D80).copy(alpha = 0.70f), bodyShape)
        ) {
            // Smooth graphite finish on the left camera body; no leather overlay.
            Box(Modifier.fillMaxSize().background(
                Brush.verticalGradient(listOf(Color(0xFF303335), Color(0xFF191C1E), Color(0xFF0B0D0E)))
            ))
            Box(
                Modifier.fillMaxSize().background(
                    Brush.linearGradient(
                        listOf(
                            Color.White.copy(alpha = 0.12f),
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.16f)
                        )
                    )
                )
            )
            Canvas(Modifier.fillMaxSize()) {
                drawRoundRect(
                    Color.White.copy(alpha = 0.12f),
                    topLeft = Offset(1.dp.toPx(), 1.dp.toPx()),
                    size = Size(size.width - 2.dp.toPx(), size.height - 2.dp.toPx()),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(34.dp.toPx()),
                    style = Stroke(0.8.dp.toPx())
                )
                // Fine top-edge sheen and dark lower seam give the leather body depth
                // without blurring or tinting the original grain.
                drawLine(
                    Color.White.copy(alpha = 0.075f),
                    Offset(24.dp.toPx(), 2.dp.toPx()),
                    Offset(size.width - 24.dp.toPx(), 2.dp.toPx()),
                    1.dp.toPx()
                )
                drawLine(
                    Color.Black.copy(alpha = 0.26f),
                    Offset(24.dp.toPx(), size.height - 2.dp.toPx()),
                    Offset(size.width - 24.dp.toPx(), size.height - 2.dp.toPx()),
                    1.2.dp.toPx()
                )
            }
        }

        // Separate right leather pod with beveled edge and grain only on this side.
        val leatherPodShape = RoundedCornerShape(34.dp)
        Box(
            Modifier.offset(px(972f), py(20f)).size(px(554f), py(647f))
                .shadow(18.dp, leatherPodShape).clip(leatherPodShape)
                .background(Brush.verticalGradient(listOf(Color(0xFF25282A), Color(0xFF101214))))
                .border(1.4.dp, Color(0xFF697174), leatherPodShape)
        ) {
            Image(leather, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            Box(Modifier.fillMaxSize().background(Brush.linearGradient(
                listOf(Color.White.copy(alpha = 0.09f), Color.Transparent, Color.Black.copy(alpha = 0.20f))
            )))
            Canvas(Modifier.fillMaxSize()) {
                drawRoundRect(Color.White.copy(alpha = 0.13f), topLeft = Offset(1.dp.toPx(), 1.dp.toPx()),
                    size = Size(size.width - 2.dp.toPx(), size.height - 2.dp.toPx()),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(34.dp.toPx()), style = Stroke(0.8.dp.toPx()))
                drawLine(Color.White.copy(alpha = 0.10f), Offset(25.dp.toPx(), 2.dp.toPx()), Offset(size.width - 25.dp.toPx(), 2.dp.toPx()), 1.dp.toPx())
                drawLine(Color.Black.copy(alpha = 0.35f), Offset(25.dp.toPx(), size.height - 2.dp.toPx()), Offset(size.width - 25.dp.toPx(), size.height - 2.dp.toPx()), 1.3.dp.toPx())
            }
        }

        // Screen bezel: raised outer gray rim and deep black inner frame.
        val outerBezel = RoundedCornerShape(31.dp)
        Box(
            Modifier.offset(px(104f), py(40f)).size(px(770f), py(574f))
                .shadow(12.dp, outerBezel).clip(outerBezel)
                .background(Brush.verticalGradient(listOf(Color(0xFF34383A), Color(0xFF151719), Color(0xFF050607))))
                .border(2.dp, Color(0xFF626A6E), outerBezel)
        )
        val innerBezel = RoundedCornerShape(27.dp)
        Box(
            Modifier.offset(px(110f), py(46f)).size(px(758f), py(562f))
                .clip(innerBezel).background(Color(0xFF030405))
                .border(2.dp, Color(0xFF090B0D), innerBezel)
        )

        // Viewfinder dimensions match the reference inner screen.
        Box(
            Modifier.offset(px(114f), py(50f))
                .size(px(748f), py(552f))
                .clip(RoundedCornerShape(22.dp))
                .background(Color.Black)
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
            Canvas(Modifier.fillMaxSize()) {
                val grid = Color.White.copy(alpha = 0.28f)
                for (i in 1..2) {
                    val x = size.width * i / 3f
                    val y = size.height * i / 3f
                    drawLine(grid, Offset(x, 0f), Offset(x, size.height), 0.8.dp.toPx())
                    drawLine(grid, Offset(0f, y), Offset(size.width, y), 0.8.dp.toPx())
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
                Box(Modifier.fillMaxSize()) {
                    val hudTextStyle = TextStyle(shadow = Shadow(
                    color = Color.Black.copy(alpha = 0.96f), offset = Offset(0f, 1.6f), blurRadius = 3.5f
                ))
                Text(
                    "FUJIFILM X-Pro 3 MODE",
                    color = Color.White,
                    fontSize = spx(11f),
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.45.sp,
                    style = hudTextStyle,
                    modifier = Modifier.align(Alignment.TopStart).padding(start = px(36f), top = py(5f))
                )
                XProBatteryGlyph(
                    batteryPercent,
                    Modifier.align(Alignment.TopEnd)
                        .padding(end = px(100f), top = py(31f))
                        .size(px(42f), py(21f))
                        .graphicsLayer {
                            shadowElevation = 3.dp.toPx()
                            shape = RoundedCornerShape(3.dp)
                            clip = false
                            ambientShadowColor = Color.Black
                            spotShadowColor = Color.Black
                        }
                )
                Row(
                    Modifier.align(Alignment.BottomCenter).padding(start = px(28f), end = px(28f), bottom = py(53f)),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(px(10f))
                ) {
                    Text("EV: ${String.format(Locale.US, "%.1f", evValue)}", color = Color.White,
                        fontSize = spx(11f), fontWeight = FontWeight.Bold, style = hudTextStyle)
                    Text(shutterText, color = Color.White, fontSize = spx(11f),
                        fontWeight = FontWeight.Bold, style = hudTextStyle)
                    Text(isoText.removePrefix("ISO ").let { "ISO $it" }, color = Color.White,
                        fontSize = spx(11f), fontWeight = FontWeight.Bold, style = hudTextStyle)
                    Text("WB: $kelvinText", color = Color.White, fontSize = spx(10f),
                        fontWeight = FontWeight.SemiBold, style = hudTextStyle)
                    Text(
                        "DR400 | " + java.text.SimpleDateFormat("dd/MM/yyyy  |  HH:mm:ss", Locale.getDefault()).format(java.util.Date()),
                        color = Color.White, fontSize = spx(9f), fontWeight = FontWeight.SemiBold,
                        style = hudTextStyle, maxLines = 1
                    )
                    }
                }
            }
            AnimatedVisibility(
                visible = focusReticleVisible,
                modifier = Modifier.offset(
                    x = previewContainerWidth * focusReticleX.coerceIn(0f, 1f) - afReticleSize / 2,
                    y = previewContainerHeight * focusReticleY.coerceIn(0f, 1f) - afReticleSize / 2
                ),
                enter = fadeIn(tween(120)) + scaleIn(initialScale = 1.34f, animationSpec = spring(dampingRatio = 0.42f, stiffness = 480f)),
                exit = fadeOut(tween(220)) + scaleOut(targetScale = 0.82f, animationSpec = tween(200))
            ) {
                Canvas(Modifier.size(afReticleSize)) {
                    val stroke = size.minDimension * 0.03f
                    val arm = size.minDimension * 0.24f
                    val inset = size.minDimension * 0.075f
                    val color = when {
                        focusStatus < 0 -> Color(0xFFFF6262)
                        focusStatus > 0 -> Color(0xFF70E69B)
                        else -> Color(0xFFFFC85A)
                    }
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

        XProRoundIconButton("flash", Modifier.offset(px(20f), py(38f)).size(px(48f), py(48f)), onFlash)
        XProRoundIconButton("timer", Modifier.offset(px(20f), py(101f)).size(px(48f), py(48f)), onTimer)
        XProRoundIconButton("frame", Modifier.offset(px(20f), py(164f)).size(px(48f), py(48f))) { hudHidden = !hudHidden }

        // Shift the three hardware keys slightly right and extend their vertical rhythm.
        XProGalleryButton(Modifier.offset(px(884f), py(66f)).size(px(76f), py(93f)), albumThumbnail, onGallery)
        XProMenuButton(Modifier.offset(px(884f), py(174f)).size(px(76f), py(139f)), onSettings)
        XProStandardButton(Modifier.offset(px(884f), py(326f)).size(px(76f), py(70f)), onReturnToStandard)

        val plateShape = RoundedCornerShape(18.dp)
        Box(
            Modifier.offset(px(1002f), py(77f))
                .size(px(491f), py(252f))
                .shadow(7.dp, plateShape)
                .clip(plateShape)
                .background(Brush.verticalGradient(listOf(Color(0xFF777A7B), Color(0xFF3B3E3F), Color(0xFF555859))))
                .border(0.8.dp, Color(0xFFBCC1C2).copy(alpha = 0.72f), plateShape)
                .padding(8.dp)
        ) {
            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                AnimatedVisibility(
                    visible = !hudHidden,
                    modifier = Modifier.fillMaxWidth(),
                    enter = fadeIn(tween(180)),
                    exit = fadeOut(tween(180))
                ) {
                    Row(
                        Modifier.fillMaxWidth().height(50.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(Color(0xFF242729))
                            .border(1.dp, Color(0xFF101314), RoundedCornerShape(9.dp))
                            .padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val modeLabel = when (lunaMode) {
                            "luna20" -> "LUNADREAM 2.0"
                            "luna10" -> "LUNADREAM 1.0"
                            "raw" -> "RAW"
                            else -> "ORIGINAL"
                        }
                        Text(
                            modeLabel,
                            color = Color.White,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 1,
                            softWrap = false,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Clip,
                            modifier = Modifier.weight(1.25f)
                        )
                        Text(
                            statsLines.getOrNull(0) ?: "NHIỆT PIN: --°C",
                            color = Color(0xFFF1F3F3),
                            fontSize = 8.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1.15f)
                        )
                        Text(
                            statsLines.getOrNull(1) ?: "GIỜ: --",
                            color = Color(0xFFF1F3F3),
                            fontSize = 8.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                            modifier = Modifier.weight(0.92f)
                        )
                        Text(
                            "PIN: " + batteryPercent.coerceIn(0, 100) + "%",
                            color = Color(0xFFF1F3F3),
                            fontSize = 8.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.weight(0.72f)
                        )
                        Text(
                            statsLines.getOrNull(2) ?: "CÒN: -- ẢNH",
                            color = Color(0xFF86E5DF),
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1.05f)
                        )
                    }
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
                        Modifier.weight(1.78f).fillMaxHeight()
                    )
                    Column(
                        Modifier.weight(0.92f).fillMaxHeight()
                            .clip(RoundedCornerShape(9.dp))
                            .background(Color(0xFF242729))
                            .border(1.dp, Color(0xFF101314), RoundedCornerShape(9.dp))
                            .padding(horizontal = 8.dp, vertical = 7.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                if (focusSliderActive) "FOCUS" else "EV",
                                color = Color.White,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                if (focusSliderActive) focusText else String.format(Locale.US, "%.1f", evValue),
                                color = if (focusSliderActive) Color(0xFFFF7770) else Color.White,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                        if (focusSliderActive) {
                            XProSliderTrack(
                                fraction = focusFraction,
                                onChange = onFocusChange,
                                onFinished = onFocusFinished,
                                modifier = Modifier.fillMaxWidth().height(42.dp)
                            )
                        } else {
                            val evFraction = ((evValue - evMinimum) /
                                (evMaximum - evMinimum).coerceAtLeast(0.01f)).coerceIn(0f, 1f)
                            XProEvTickRuler(
                                fraction = evFraction,
                                onChange = { fraction -> onEvChange(evMinimum + fraction * (evMaximum - evMinimum)) },
                                onFinished = onEvFinished,
                                modifier = Modifier.fillMaxWidth().height(42.dp)
                            )
                        }
                    }
                }
            }
        }

        // Reuse the default camera's W/T keys and hold-repeat input behavior.
        FujiCameraKey(
            "T",
            Modifier.offset(px(1210f), py(360f)).size(px(60f), py(56f)),
            secondary = "VÀO",
            onHold = { onZoomFrame(1) },
            onHoldEnd = onZoomFinished
        ) {
            onZoomFrame(1)
            onZoomFinished()
        }
        FujiCameraKey(
            "W",
            Modifier.offset(px(1210f), py(423f)).size(px(60f), py(56f)),
            secondary = "RA",
            onHold = { onZoomFrame(-1) },
            onHoldEnd = onZoomFinished
        ) {
            onZoomFrame(-1)
            onZoomFinished()
        }

        // The focus-mode toggle now sits beside the shutter, leaving the EV track clear.
        XProFocusModeToggle(
            active = focusSliderActive,
            modifier = Modifier.offset(px(1450f), py(400f)).size(px(30f), py(30f)),
            onClick = { focusSliderActive = !focusSliderActive }
        )
        // Match the default camera shutter's 88% chrome ring and concentric dark center.
        Box(
            Modifier.offset(px(1300f), py(426f)).size(px(200f), py(200f))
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
            Canvas(Modifier.fillMaxSize(0.88f)) {
                val c = center
                val rad = size.minDimension / 2f
                drawCircle(Color(0x66000000), rad, c + Offset(0f, rad * 0.05f))
                drawCircle(
                    Brush.sweepGradient(
                        listOf(
                            Color(0xFF8E9094), Color(0xFFF2F2F2), Color(0xFF55575A),
                            Color(0xFFE8E8E8), Color(0xFF6C6E71), Color(0xFFF2F2F2),
                            Color(0xFF8E9094)
                        ), c
                    ),
                    rad * 0.98f, c
                )
                drawCircle(Color(0xFF17181A), rad * 0.88f, c)
                drawCircle(Color(0xFF3A3B3E), rad * 0.80f, c, style = Stroke(rad * 0.035f))
                drawCircle(
                    Brush.radialGradient(listOf(Color(0xFF151617), Color(0xFF040405)), c, rad * 0.7f),
                    rad * 0.70f, c
                )
            }
        }
        XProLunaModeSelector(
            selectedMode = lunaMode, expanded = lunaMenuExpanded,
            onToggle = { lunaMenuExpanded = !lunaMenuExpanded },
            onSelect = { selected -> onLunaModeSelect(selected); lunaMenuExpanded = false },
            modifier = Modifier.offset(px(1000f), py(566f)).size(px(284f), py(64f))
        )
        Image(logo, contentDescription = "FUJIFILM",
            modifier = Modifier.offset(px(420f), py(627f)).size(px(210f), py(34f)),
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
    val safeItems = remember(items) { items.ifEmpty { listOf("None" to "Original") } }
    val activeIndex = safeItems.indexOfFirst { it.first == activeFilter }.coerceAtLeast(0)
    val currentName = safeItems[activeIndex].second
    var dragDistance by remember { mutableFloatStateOf(0f) }
    Column(
        modifier.clip(RoundedCornerShape(10.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFFB7B9B7), Color(0xFFD4D5D1), Color(0xFF9FA29F))))
            .border(1.dp, Color(0xFF303435), RoundedCornerShape(10.dp))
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
        Text("FUJIFILM FILM SIMULATION", color = Color(0xFF323536), fontSize = 7.sp, fontWeight = FontWeight.Black)
        Box(
            Modifier.fillMaxWidth().weight(1f).padding(vertical = 5.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(Brush.linearGradient(listOf(Color(0xFFE8E8E3), Color(0xFFB8BCB8))))
                .border(1.dp, Color(0xFF6C7070), RoundedCornerShape(6.dp)),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("CLASSIC", color = Color(0xFF424646), fontSize = 10.sp, letterSpacing = 1.sp, fontWeight = FontWeight.Bold)
                AnimatedContent(
                    targetState = currentName,
                    transitionSpec = { fadeIn(tween(190)) togetherWith fadeOut(tween(145)) },
                    label = "xpro3-film-simulation-crossfade"
                ) { animatedName ->
                    Text(animatedName.uppercase(Locale.US), color = Color(0xFF17191A), fontSize = 14.sp,
                        fontWeight = FontWeight.Black, lineHeight = 17.sp, textAlign = TextAlign.Center)
                }
                Text(String.format(Locale.US, "%d/%d", activeIndex + 1, safeItems.size), color = Color(0xFF45494A), fontSize = 8.sp)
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
                Brush.verticalGradient(listOf(Color(0xFF454749), Color(0xFF212223))),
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
private fun XProFocusModeToggle(active: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier.shadow(if (active) 10.dp else 2.dp, CircleShape).clip(CircleShape)
            .background(Brush.radialGradient(
                if (active) listOf(Color(0xFFFFA09A), Color(0xFFE02F35), Color(0xFF71161C))
                else listOf(Color(0xFF79383B), Color(0xFF35191B), Color(0xFF181011))
            ))
            .border(1.dp, if (active) Color(0xFFFFB8B2) else Color(0xFF82494B), CircleShape)
            .clickable(onClick = onClick),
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
private fun XProRoundIconButton(kind: String, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier.shadow(11.dp, CircleShape).clip(CircleShape)
            .background(Brush.verticalGradient(listOf(Color(0xFF737C80), Color(0xFF394144), Color(0xFF181D1F), Color(0xFF050708))))
            .border(1.5.dp, Brush.verticalGradient(listOf(Color(0xFFE0E4E5), Color(0xFF737D81), Color(0xFF343B3E))), CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.fillMaxSize().padding(2.dp)) {
            val edge = size.minDimension
            drawCircle(Color.Black.copy(alpha = 0.42f), radius = edge * 0.47f, style = Stroke(1.15.dp.toPx()))
            drawArc(
                color = Color.White.copy(alpha = 0.28f),
                startAngle = 205f,
                sweepAngle = 128f,
                useCenter = false,
                style = Stroke(1.15.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
            )
        }
        Canvas(Modifier.size(20.dp)) {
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
private fun XProMenuButton(modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier.shadow(8.dp, RoundedCornerShape(14.dp)).clip(RoundedCornerShape(14.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFF596064), Color(0xFF202426), Color(0xFF07090A))))
            .border(1.dp, Color(0xFF9CA4A7), RoundedCornerShape(14.dp)).clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.size(24.dp, 20.dp)) {
            for (i in 0..2) {
                val y = size.height * (0.18f + i * 0.32f)
                drawLine(Color.White, Offset(size.width * 0.12f, y), Offset(size.width * 0.88f, y),
                    2.2.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
            }
        }
    }
}

@Composable
private fun XProLunaModeSelector(
    selectedMode: String, expanded: Boolean, onToggle: () -> Unit, onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val label = when (selectedMode) {
        "luna20" -> "LUNADREAM 2.0"
        "luna10" -> "LUNADREAM 1.0"
        "raw" -> "RAW"
        else -> "ORIGINAL"
    }
    Box(modifier, contentAlignment = Alignment.CenterStart) {
        AnimatedVisibility(
            visible = !expanded,
            enter = fadeIn(tween(120)) + scaleIn(initialScale = 0.72f, animationSpec = spring(dampingRatio = 0.42f, stiffness = 520f)),
            exit = fadeOut(tween(90)) + scaleOut(targetScale = 0.74f, animationSpec = spring(dampingRatio = 0.46f, stiffness = 600f))
        ) {
            Row(
                Modifier.fillMaxSize().shadow(9.dp, RoundedCornerShape(16.dp)).clip(RoundedCornerShape(16.dp))
                    .background(Brush.verticalGradient(listOf(Color(0xFF697174), Color(0xFF202426), Color(0xFF090B0C))))
                    .border(1.2.dp, Color(0xFFB1B8BA), RoundedCornerShape(16.dp))
                    .clickable(onClick = onToggle).padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier.padding(vertical = 5.dp)
                ) {
                    Text("IMAGE MODE", color = Color.White.copy(alpha = 0.70f), fontSize = 7.5.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    Text(label, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Black,
                        maxLines = 1, softWrap = false, overflow = androidx.compose.ui.text.style.TextOverflow.Clip)
                }
                Text("⌄", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Black)
            }
        }
        AnimatedVisibility(
            visible = expanded,
            enter = expandHorizontally(expandFrom = Alignment.CenterHorizontally, animationSpec = spring(dampingRatio = 0.40f, stiffness = 520f)) +
                fadeIn(tween(90)) + scaleIn(initialScale = 0.72f, animationSpec = spring(dampingRatio = 0.40f, stiffness = 520f)),
            exit = shrinkHorizontally(shrinkTowards = Alignment.CenterHorizontally, animationSpec = spring(dampingRatio = 0.48f, stiffness = 620f)) +
                fadeOut(tween(100)) + scaleOut(targetScale = 0.76f)
        ) {
            Row(
                Modifier.fillMaxSize().shadow(9.dp, RoundedCornerShape(16.dp)).clip(RoundedCornerShape(16.dp))
                    .background(Brush.verticalGradient(listOf(Color(0xFF596064), Color(0xFF161A1C), Color(0xFF07090A))))
                    .border(1.2.dp, Color(0xFF9CA4A7), RoundedCornerShape(16.dp)).padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically
            ) {
                listOf(
                    "luna20" to "LUNA\nDREAM 2.0",
                    "luna10" to "LUNA\nDREAM 1.0",
                    "raw" to "RAW",
                    "off" to "ORIGINAL"
                ).forEach { (mode, text) ->
                    Box(
                        Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(10.dp))
                            .background(if (selectedMode == mode) Brush.verticalGradient(listOf(Color(0xFF41656A), Color(0xFF183338))) else Brush.verticalGradient(listOf(Color(0xFF393E40), Color(0xFF151819))))
                            .border(1.dp, if (selectedMode == mode) Color(0xFF8BE4E5) else Color(0xFF555E61), RoundedCornerShape(10.dp))
                            .clickable {
                                if (selectedMode == mode) onToggle() else onSelect(mode)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text, color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center, lineHeight = 9.5.sp, maxLines = 2)
                    }
                }
                Box(
                    Modifier.width(17.dp).fillMaxHeight()
                        .clip(RoundedCornerShape(7.dp))
                        .background(Brush.verticalGradient(listOf(Color(0xFF464C4F), Color(0xFF171B1D))))
                        .border(1.dp, Color(0xFF657074), RoundedCornerShape(7.dp))
                        .clickable(onClick = onToggle),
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
        modifier.shadow(8.dp, RoundedCornerShape(14.dp)).clip(RoundedCornerShape(14.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFF4B4E50), Color(0xFF111314), Color(0xFF050606))))
            .border(1.dp, Color(0xFF8C9497), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (thumbnail != null) {
            // Match the standard camera Album key: the latest capture fills the whole key.
            Image(
                thumbnail,
                contentDescription = "Ảnh vừa chụp",
                modifier = Modifier.fillMaxSize().padding(6.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .border(1.dp, Color.White.copy(alpha = 0.72f), RoundedCornerShape(10.dp)),
                contentScale = ContentScale.Crop
            )
        } else {
            Box(
                Modifier.fillMaxSize().padding(6.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF272C2E))
                    .border(1.dp, Color.White.copy(alpha = 0.66f), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text("▣", color = Color.White.copy(alpha = 0.92f), fontSize = 25.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun XProSquareButton(label: String, modifier: Modifier, onClick: () -> Unit, large: Boolean = false, accent: Boolean = false) {
    Box(
        modifier.shadow(7.dp, RoundedCornerShape(14.dp)).clip(RoundedCornerShape(14.dp))
            .background(if (accent) Brush.verticalGradient(listOf(Color(0xFF315E5A), Color(0xFF152D2C))) else Brush.verticalGradient(listOf(Color(0xFF4B4E50), Color(0xFF111314), Color(0xFF050606))))
            .border(1.dp, if (accent) Color(0xFF75E2D7) else Color(0xFF747B7E), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = Color.White, fontSize = if (large) 23.sp else 10.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, lineHeight = 13.sp)
    }
}

@Composable
private fun XProStandardButton(modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier.shadow(7.dp, RoundedCornerShape(14.dp))
            .clip(RoundedCornerShape(14.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFF4B4E50), Color(0xFF111314), Color(0xFF050606))))
            .border(1.dp, Color(0xFF747B7E), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        FujiIconGlyph("camera", Modifier.size(22.dp), Color.White.copy(alpha = 0.86f))
        Text("CAMERA", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun XProBatteryGlyph(percent: Int, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        drawRoundRect(Color.White, topLeft = Offset(0f, 1.dp.toPx()), size = Size(size.width * 0.86f, size.height - 2.dp.toPx()), cornerRadius = androidx.compose.ui.geometry.CornerRadius(3.dp.toPx()), style = Stroke(1.7.dp.toPx()))
        drawRect(Color.White, topLeft = Offset(size.width * 0.9f, size.height * 0.31f), size = Size(size.width * 0.1f, size.height * 0.38f))
        val fraction = percent.coerceIn(0, 100) / 100f
        drawRoundRect(if (percent <= 15) Color(0xFFFF6B62) else Color.White, topLeft = Offset(3.dp.toPx(), 4.dp.toPx()), size = Size((size.width * 0.78f - 4.dp.toPx()) * fraction, size.height - 8.dp.toPx()), cornerRadius = androidx.compose.ui.geometry.CornerRadius(1.dp.toPx()))
    }
}

@Composable
internal fun XPro3ModeGlyph(modifier: Modifier = Modifier) {
    Box(modifier.size(40.dp).clip(RoundedCornerShape(9.dp)).background(Brush.verticalGradient(listOf(Color(0xFF505456), Color(0xFF171A1C)))).border(1.dp, Color(0xFF899195), RoundedCornerShape(9.dp)), contentAlignment = Alignment.Center) {
        Text("X3", color = Color.White, fontWeight = FontWeight.Black, fontSize = 14.sp, letterSpacing = 1.sp)
    }
}
