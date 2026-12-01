package com.example.camui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

/** Independent X-Pro 3 surface. It reuses the active CameraX preview and camera controls. */
@Composable
internal fun XPro3ModeUi(
    modifier: Modifier = Modifier,
    leather: Painter,
    logo: Painter,
    albumThumbnail: ImageBitmap?,
    preview: @Composable () -> Unit,
    shutterText: String,
    shutterFraction: Float,
    isoText: String,
    isoFraction: Float,
    kelvinText: String,
    kelvinFraction: Float,
    evValue: Float,
    evMinimum: Float,
    evMaximum: Float,
    focusFraction: Float,
    focusText: String,
    zoomText: String,
    batteryPercent: Int,
    afLocked: Boolean,
    hudHidden: Boolean,
    activeFilter: String,
    filterItems: List<Pair<String, String>>,
    onFlash: () -> Unit,
    onTimer: () -> Unit,
    onNight: () -> Unit,
    onHud: () -> Unit,
    onGallery: () -> Unit,
    onSettings: () -> Unit,
    onAfLock: () -> Unit,
    onReturnToStandard: () -> Unit,
    onShutter: () -> Unit,
    onShutterHoldStart: () -> Unit,
    onShutterHoldEnd: () -> Unit,
    onShutterFraction: (Float) -> Unit,
    onShutterAuto: () -> Unit,
    onIsoFraction: (Float) -> Unit,
    onIsoAuto: () -> Unit,
    onKelvinFraction: (Float) -> Unit,
    onKelvinAuto: () -> Unit,
    onSensorFinished: () -> Unit,
    onEvChange: (Float) -> Unit,
    onEvFinished: () -> Unit,
    onFocusChange: (Float) -> Unit,
    onFocusAuto: () -> Unit,
    onFocusFinished: () -> Unit,
    onZoomFrame: (Int) -> Unit,
    onZoomFinished: () -> Unit,
    onFilterSelect: (String) -> Unit
) {
    BoxWithConstraints(modifier.fillMaxSize()) {
        val sx = maxWidth.value / 1536f
        val sy = maxHeight.value / 688f
        fun px(value: Float): Dp = (value * sx).dp
        fun py(value: Float): Dp = (value * sy).dp
        fun spx(value: Float) = (value * ((sx + sy) / 2f)).coerceAtLeast(0.75f).sp
        var zoomHoldDirection by remember { mutableIntStateOf(0) }

        LaunchedEffect(zoomHoldDirection) {
            val direction = zoomHoldDirection
            if (direction != 0) {
                while (zoomHoldDirection == direction) {
                    onZoomFrame(direction)
                    delay(16L)
                }
            }
        }

        // The outer background stays matte black; leather is reserved for the right pod.
        Box(Modifier.fillMaxSize().background(Color(0xFF08090B)))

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
                drawLine(
                    Color(0xFFC8AB70).copy(alpha = 0.76f),
                    Offset(size.width * 0.09f, size.height * 0.50f),
                    Offset(size.width * 0.91f, size.height * 0.50f),
                    0.8.dp.toPx()
                )
            }
            if (!hudHidden) {
                val hudTextStyle = TextStyle(shadow = Shadow(
                    color = Color.Black.copy(alpha = 0.92f),
                    offset = Offset(0f, 2f),
                    blurRadius = 4f
                ))
                Row(
                    Modifier.align(Alignment.BottomStart).padding(start = px(17f), bottom = py(13f)),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(px(11f))
                ) {
                    XProBatteryGlyph(batteryPercent, Modifier.size(px(46f), py(22f)).graphicsLayer {
                        shadowElevation = 5.dp.toPx()
                        shape = RoundedCornerShape(3.dp)
                        clip = false
                        ambientShadowColor = Color.Black
                        spotShadowColor = Color.Black
                    })
                    Text("EV : ${String.format(Locale.US, "%.1f", evValue)}", color = Color.White,
                        fontSize = spx(13f), fontWeight = FontWeight.SemiBold, style = hudTextStyle)
                    Text(shutterText, color = Color.White, fontSize = spx(13f), fontWeight = FontWeight.Bold, style = hudTextStyle)
                    Text(isoText, color = Color.White, fontSize = spx(13f), fontWeight = FontWeight.Bold, style = hudTextStyle)
                    Text("DR400  |  " + java.text.SimpleDateFormat("dd/MM/yyyy  |  HH:mm:ss", Locale.getDefault()).format(java.util.Date()),
                        color = Color.White, fontSize = spx(11f), fontWeight = FontWeight.SemiBold, style = hudTextStyle)
                }
            }
            XProVerticalFocusSlider(
                fraction = focusFraction,
                onChange = onFocusChange,
                onFinished = onFocusFinished,
                modifier = Modifier.align(Alignment.CenterEnd)
                    .padding(end = px(13f))
                    .width(px(23f))
                    .height(py(188f))
            )
            Box(
                Modifier.align(Alignment.BottomEnd)
                    .padding(end = px(4f), bottom = py(7f))
                    .clip(RoundedCornerShape(5.dp))
                    .background(Color.Black.copy(alpha = 0.42f))
                    .clickable(onClick = onFocusAuto)
                    .padding(horizontal = px(6f), vertical = py(3f))
            ) {
                Text("AUTO", color = Color.White.copy(alpha = 0.65f), fontSize = spx(9f), fontWeight = FontWeight.Bold)
            }
            Text(focusText, color = Color.White.copy(alpha = 0.75f), fontSize = spx(8f),
                modifier = Modifier.align(Alignment.CenterEnd).padding(end = px(8f), top = py(220f)))
        }

        XProRoundButton("ϟ", "FLASH", Modifier.offset(px(20f), py(35f)).size(px(50f), py(48f)), onFlash)
        XProRoundButton("TMR", "TIMER", Modifier.offset(px(20f), py(88f)).size(px(50f), py(48f)), onTimer)
        XProRoundButton(if (hudHidden) "HUD" else "□", "FRAME", Modifier.offset(px(20f), py(141f)).size(px(50f), py(48f)), onHud)
        XProRoundButton("☾", "NIGHT", Modifier.offset(px(20f), py(194f)).size(px(50f), py(48f)), onNight)

        XProGalleryButton(Modifier.offset(px(876f), py(65f)).size(px(76f), py(94f)), albumThumbnail, onGallery)
        XProSquareButton("Q", Modifier.offset(px(876f), py(179f)).size(px(76f), py(110f)), onSettings, large = true)
        XProFocusLockButton(Modifier.offset(px(876f), py(359f)).size(px(76f), py(89f)), afLocked, onAfLock)
        XProStandardButton(Modifier.offset(px(876f), py(468f)).size(px(76f), py(109f)), onReturnToStandard)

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
            Box(Modifier.fillMaxSize().padding(2.dp).border(0.8.dp, Color.White.copy(alpha = 0.13f), plateShape))
            Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                XProFilterDisplay(activeFilter, filterItems, onFilterSelect, Modifier.weight(1.04f).fillMaxHeight())
                Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    XProHorizontalControl("SS", shutterText, shutterFraction, onShutterFraction, onShutterAuto, onSensorFinished)
                    XProHorizontalControl("ISO", isoText, isoFraction, onIsoFraction, onIsoAuto, onSensorFinished)
                    XProHorizontalControl("K", kelvinText, kelvinFraction, onKelvinFraction, onKelvinAuto, onSensorFinished)
                    XProEvControl(evValue, evMinimum, evMaximum, onEvChange, onEvFinished)
                }
            }
        }

        // Reference-style four-way MENU/OK navigation pad.
        val dialShape = CircleShape
        Box(
            Modifier.offset(px(1027f), py(378f)).size(px(250f), py(250f))
                .shadow(14.dp, dialShape).clip(dialShape)
                .background(Brush.verticalGradient(listOf(Color(0xFF65696B), Color(0xFF202426), Color(0xFF090B0C))))
                .border(4.dp, Color(0xFF9AA0A2), dialShape)
                .clickable(onClick = onSettings),
            contentAlignment = Alignment.Center
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val cx = w / 2f
                val cy = h / 2f
                val armBrush = Brush.verticalGradient(listOf(Color(0xFF484D50), Color(0xFF171A1C)))
                val armW = w * 0.40f
                val armH = h * 0.28f
                val corner = androidx.compose.ui.geometry.CornerRadius(18.dp.toPx())
                drawRoundRect(armBrush, Offset(cx - armW / 2f, h * 0.035f), Size(armW, armH), corner)
                drawRoundRect(armBrush, Offset(cx - armW / 2f, h * 0.685f), Size(armW, armH), corner)
                drawRoundRect(armBrush, Offset(w * 0.035f, cy - armH / 2f), Size(armH, armW), corner)
                drawRoundRect(armBrush, Offset(w * 0.685f, cy - armH / 2f), Size(armH, armW), corner)
                drawCircle(Color(0xFF070809), w * 0.245f, Offset(cx, cy))
                drawCircle(Color(0xFF73797C), w * 0.245f, Offset(cx, cy), style = Stroke(2.dp.toPx()))
            }
            Box(Modifier.size(px(112f)).shadow(7.dp, CircleShape).clip(CircleShape)
                .background(Brush.verticalGradient(listOf(Color(0xFF34383A), Color(0xFF0A0C0D))))
                .border(2.dp, Color(0xFF676F72), CircleShape), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Text("MENU", color = Color.White, fontSize = spx(15f), fontWeight = FontWeight.Black)
                    Text("OK", color = Color.White, fontSize = spx(15f), fontWeight = FontWeight.Black)
                }
            }
        }

        // Preserve the existing W/T zoom action as two compact metal keys.
        XProZoomButton("W", Modifier.offset(px(1316f), py(350f)).size(px(48f), py(48f)), -1, { zoomHoldDirection = it }, onZoomFinished)
        XProZoomButton("T", Modifier.offset(px(1380f), py(350f)).size(px(48f), py(48f)), 1, { zoomHoldDirection = it }, onZoomFinished)
        Text(zoomText, color = Color.White.copy(alpha = 0.82f), fontSize = spx(10f),
            modifier = Modifier.offset(px(1310f), py(405f)).width(px(184f)), textAlign = TextAlign.Center)

        // Dedicated shutter sits to the right of the MENU/OK dial.
        Box(
            Modifier.offset(px(1308f), py(438f)).size(px(184f), py(184f))
                .shadow(16.dp, CircleShape).clip(CircleShape)
                .background(Brush.verticalGradient(listOf(Color(0xFF777D80), Color(0xFF24282A), Color(0xFF060708))))
                .border(4.dp, Color(0xFFB6BBBD), CircleShape)
                .padding(9.dp).clip(CircleShape)
                .background(Brush.verticalGradient(listOf(Color(0xFF24282A), Color(0xFF060708))))
                .border(1.5.dp, Color.White.copy(alpha = 0.22f), CircleShape)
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
            Box(Modifier.fillMaxSize(0.72f).clip(CircleShape)
                .background(Brush.verticalGradient(listOf(Color(0xFF34393B), Color(0xFF111415))))
                .border(1.5.dp, Color.White.copy(alpha = 0.34f), CircleShape))
        }
        Image(logo, contentDescription = "FUJIFILM",
            modifier = Modifier.offset(px(420f), py(606f)).size(px(210f), py(42f)),
            contentScale = ContentScale.Fit)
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
        Text("SWIPE UP / DOWN", color = Color(0xFF3E4242), fontSize = 7.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun ColumnScope.XProHorizontalControl(
    label: String,
    value: String,
    fraction: Float,
    onChange: (Float) -> Unit,
    onAuto: () -> Unit,
    onFinished: () -> Unit
) {
    Row(Modifier.fillMaxWidth().weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(label, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.width(27.dp))
        XProSliderTrack(fraction, onChange, onFinished, Modifier.weight(1f).height(23.dp))
        Text(value.removePrefix("ISO ").take(5), color = Color.White, fontSize = 8.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.End, modifier = Modifier.width(35.dp))
        XProAutoKey(onAuto, Modifier.width(46.dp).height(25.dp))
    }
}

@Composable
private fun ColumnScope.XProEvControl(
    value: Float,
    minimum: Float,
    maximum: Float,
    onChange: (Float) -> Unit,
    onFinished: () -> Unit
) {
    val fraction = ((value - minimum) / (maximum - minimum).coerceAtLeast(0.01f)).coerceIn(0f, 1f)
    Row(Modifier.fillMaxWidth().weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        Text("EV", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.width(27.dp))
        Text("−", color = Color.White, fontSize = 11.sp)
        XProSliderTrack(fraction, { position -> onChange(minimum + position * (maximum - minimum)) }, onFinished, Modifier.weight(1f).height(23.dp))
        Text("+", color = Color.White, fontSize = 11.sp)
        Text(String.format(Locale.US, "%.1f", value), color = Color.White, fontSize = 9.sp, textAlign = TextAlign.End, modifier = Modifier.width(30.dp))
    }
}

@Composable
private fun XProSliderTrack(fraction: Float, onChange: (Float) -> Unit, onFinished: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier.clip(RoundedCornerShape(50))
            .pointerInput(onChange, onFinished) {
                detectHorizontalDragGestures(
                    onDragStart = { start -> onChange((start.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)) },
                    onDragEnd = onFinished,
                    onDragCancel = onFinished
                ) { change, _ -> change.consume(); onChange((change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)) }
            }
            .pointerInput(onChange, onFinished) {
                detectTapGestures { onChange((it.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)); onFinished() }
            },
        contentAlignment = Alignment.CenterStart
    ) {
        Canvas(Modifier.fillMaxSize()) {
            drawLine(Color(0xFF17191A), Offset(0f, size.height / 2f), Offset(size.width, size.height / 2f), 5.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
            drawLine(Color(0xFF9FA4A5), Offset(0f, size.height / 2f), Offset(size.width, size.height / 2f), 2.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
            val x = size.width * fraction.coerceIn(0f, 1f)
            drawCircle(Color(0xFF282B2D), 10.dp.toPx(), Offset(x, size.height / 2f + 1.dp.toPx()))
            drawCircle(Color(0xFFF0F2F2), 8.dp.toPx(), Offset(x, size.height / 2f))
        }
    }
}

@Composable
private fun XProAutoKey(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(modifier.clip(RoundedCornerShape(7.dp)).background(Color(0xFF23343A)).border(1.dp, Color(0xFF50777D), RoundedCornerShape(7.dp)).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Text("AUTO", color = Color(0xFF97E8E7), fontSize = 8.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun XProVerticalFocusSlider(fraction: Float, onChange: (Float) -> Unit, onFinished: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier.pointerInput(onChange, onFinished) {
            detectVerticalDragGestures(
                onDragStart = { start -> onChange((1f - start.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)) },
                onDragEnd = onFinished,
                onDragCancel = onFinished
            ) { change, _ -> change.consume(); onChange((1f - change.position.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)) }
        }.pointerInput(onChange, onFinished) {
            detectTapGestures { onChange((1f - it.y / size.height.coerceAtLeast(1)).coerceIn(0f, 1f)); onFinished() }
        },
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val x = size.width / 2f
            drawLine(Color.White.copy(alpha = 0.65f), Offset(x, 4.dp.toPx()), Offset(x, size.height - 4.dp.toPx()), 3.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
            val y = size.height * (1f - fraction.coerceIn(0f, 1f))
            drawCircle(Color(0xFF25292B), 9.dp.toPx(), Offset(x, y + 1.dp.toPx()))
            drawCircle(Color.White, 7.dp.toPx(), Offset(x, y))
        }
    }
}

@Composable
private fun XProRoundButton(label: String, description: String, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier.shadow(6.dp, CircleShape).clip(CircleShape).background(Brush.verticalGradient(listOf(Color(0xFF404447), Color(0xFF101214))))
            .border(1.dp, Color(0xFF8B9396), CircleShape).clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center
    ) {
        Text(label, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Black)
        Text(description, color = Color.White.copy(alpha = 0.68f), fontSize = 6.sp, fontWeight = FontWeight.Bold)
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
            Image(thumbnail, contentDescription = "Ảnh vừa chụp", modifier = Modifier.fillMaxSize().padding(4.dp).clip(RoundedCornerShape(10.dp)), contentScale = ContentScale.Crop)
        } else {
            Text("Gallery", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun XProFocusLockButton(modifier: Modifier, locked: Boolean, onClick: () -> Unit) {
    Box(
        modifier.shadow(8.dp, RoundedCornerShape(14.dp)).clip(RoundedCornerShape(14.dp))
            .background(Brush.verticalGradient(if (locked) listOf(Color(0xFF315E5A), Color(0xFF101F20)) else listOf(Color(0xFF4B4E50), Color(0xFF111314), Color(0xFF050606))))
            .border(1.dp, if (locked) Color(0xFF75E2D7) else Color(0xFF8C9497), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.size(30.dp)) {
            drawRoundRect(Color.White.copy(alpha = 0.92f), topLeft = Offset(size.width * 0.12f, size.height * 0.12f),
                size = Size(size.width * 0.76f, size.height * 0.76f), cornerRadius = androidx.compose.ui.geometry.CornerRadius(3.dp.toPx()), style = Stroke(2.dp.toPx()))
            drawCircle(if (locked) Color(0xFF75E2D7) else Color(0xFF8AA5A2), size.minDimension * 0.16f, Offset(size.width / 2f, size.height / 2f))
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
        FujiIconGlyph("camera", Modifier.size(28.dp), Color.White.copy(alpha = 0.82f))
        Text("STD", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        Text("UI MODE", color = Color.White.copy(alpha = 0.78f), fontSize = 7.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun XProZoomButton(label: String, modifier: Modifier, direction: Int, onDirection: (Int) -> Unit, onFinished: () -> Unit) {
    Box(
        modifier.shadow(8.dp, CircleShape).clip(CircleShape)
            .background(Brush.verticalGradient(listOf(Color(0xFF54595B), Color(0xFF16191B))))
            .border(2.dp, Color(0xFFBABFC1), CircleShape)
            .pointerInput(direction, onDirection, onFinished) {
                detectTapGestures(onPress = {
                    onDirection(direction)
                    tryAwaitRelease()
                    onDirection(0)
                    onFinished()
                })
            },
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Black)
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
