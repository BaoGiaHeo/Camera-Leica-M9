package com.example.camui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.graphicsLayer
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

internal object XHalfPalette {
    val ink = Color(0xFF121212)
    val charcoal = Color(0xFF1B1D1E)
    val panelTop = Color(0xFF3A3D3E)
    val panelBottom = Color(0xFF222526)
    val silver = Color(0xFFD9DEDE)
    val mutedSilver = Color(0xFF92999A)
    val fujiGold = Color(0xFFFFC107)
    val lcd = Color(0xFFAEB88A)
    val lcdInk = Color(0xFF242B1D)
}

@Composable
internal fun XHalfTopBar(
    filmMode: Boolean,
    onFilmMode: () -> Unit,
    onPlay: () -> Unit,
    onSettings: () -> Unit,
    onExit: () -> Unit,
    albumThumbnail: ImageBitmap? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier.fillMaxWidth().height(56.dp)
            .shadow(7.dp, RoundedCornerShape(bottomStart = 15.dp, bottomEnd = 15.dp), clip = false)
            .background(Brush.verticalGradient(listOf(Color(0xFFE0E1DD), Color(0xFFBFC3C0))))
            .border(1.dp, Color.White.copy(alpha = 0.62f), RoundedCornerShape(bottomStart = 15.dp, bottomEnd = 15.dp))
            .padding(horizontal = 12.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            Modifier.weight(1f).clip(RoundedCornerShape(8.dp)).clickable(onClick = onExit)
                .padding(horizontal = 8.dp, vertical = 3.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Text("FUJIFILM", color = Color(0xFF292E2D), fontSize = 12.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
            Text("X HALF", color = Color(0xFF4E5552), fontSize = 8.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            XHalfTopButton("FILM MODE", active = filmMode, modifier = Modifier.widthIn(min = 104.dp), onClick = onFilmMode)
            XHalfPlayButton(thumbnail = albumThumbnail, onClick = onPlay)
            XHalfTopButton("SETTING", active = false, modifier = Modifier.widthIn(min = 104.dp), onClick = onSettings)
        }
    }
}

@Composable
private fun XHalfPlayButton(
    thumbnail: ImageBitmap?,
    onClick: () -> Unit
) {
    Row(
        Modifier.widthIn(min = 96.dp).height(46.dp)
            .shadow(4.dp, RoundedCornerShape(12.dp), clip = false)
            .clip(RoundedCornerShape(12.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFF4B5050), Color(0xFF252A2B))))
            .border(1.dp, Color(0xFF9CA6A5).copy(alpha = 0.75f), RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        AnimatedContent(
            targetState = thumbnail,
            transitionSpec = {
                (slideInVertically(tween(240)) { it / 2 } + fadeIn(tween(180))) togetherWith
                    (slideOutVertically(tween(170)) { -it / 3 } + fadeOut(tween(140)))
            },
            label = "xhalf-play-thumbnail"
        ) { image ->
            if (image == null) {
                Box(
                    Modifier.size(25.dp).clip(RoundedCornerShape(4.dp))
                        .background(Color(0xFF121717))
                        .border(1.dp, Color(0xFF737E79), RoundedCornerShape(4.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text("▶", color = Color(0xFFDDE3DF), fontSize = 10.sp, fontWeight = FontWeight.Black)
                }
            } else {
                androidx.compose.foundation.Image(
                    bitmap = image,
                    contentDescription = "Latest captured photo",
                    contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                    modifier = Modifier.size(25.dp).clip(RoundedCornerShape(4.dp))
                        .border(1.dp, Color.White.copy(alpha = 0.85f), RoundedCornerShape(4.dp))
                )
            }
        }
        Text("PLAY", color = Color(0xFFF2F3EF), fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.55.sp)
        Box(
            Modifier.size(8.dp).background(Color(0xFF101212), CircleShape)
                .border(1.dp, Color(0xFF626A68), CircleShape)
        )
    }
}

@Composable
internal fun XHalfTopButton(
    label: String,
    active: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 700f),
        label = "xhalf-top-button-scale"
    )
    Row(
        modifier.height(46.dp).then(modifier)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .shadow(if (pressed) 1.dp else 4.dp, RoundedCornerShape(12.dp), clip = false)
            .clip(RoundedCornerShape(12.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFF4B5050), Color(0xFF252A2B))))
            .border(1.dp, Color(0xFF9CA6A5).copy(alpha = 0.75f), RoundedCornerShape(12.dp))
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Text(
            label,
            color = Color(0xFFF2F3EF),
            fontSize = 13.sp,
            fontWeight = if (active || pressed) FontWeight.Black else FontWeight.Bold,
            letterSpacing = 0.55.sp,
            maxLines = 1,
            overflow = TextOverflow.Clip
        )
        Spacer(Modifier.width(8.dp))
        Box(
            Modifier.size(8.dp).shadow(if (active) 4.dp else 0.dp, CircleShape)
                .background(if (active) XHalfPalette.fujiGold else Color(0xFF101212), CircleShape)
                .border(1.dp, if (active) Color(0xFFFFE6A1) else Color(0xFF626A68), CircleShape)
        )
    }
}

@Composable
internal fun XHalfFilmRollPanel(
    countText: String,
    verticalLabel: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier.fillMaxSize()
            .shadow(12.dp, RoundedCornerShape(20.dp), clip = false)
            .clip(RoundedCornerShape(20.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFF4C5151), Color(0xFF252A2B), Color(0xFF171A1B))))
            .border(1.dp, Color(0xFF9BA1A0), RoundedCornerShape(20.dp))
            .padding(horizontal = 7.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        FilmPerforationRail(Modifier.width(13.dp).fillMaxHeight())
        Column(
            Modifier.weight(1f).fillMaxHeight()
                .clip(RoundedCornerShape(10.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF080A0A), Color(0xFF171A1A), Color(0xFF050606))))
                .border(1.dp, Color(0xFF3F4645), RoundedCornerShape(10.dp))
                .padding(vertical = 9.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                countText,
                color = Color(0xFFF0F1EC),
                fontSize = 11.sp,
                fontWeight = FontWeight.Black,
                maxLines = 1,
                softWrap = false
            )
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text(
                    verticalLabel.uppercase(),
                    color = Color(0xFFE1E5E0),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.2.sp,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.graphicsLayer(rotationZ = 90f)
                )
            }
            Text("36 EXP", color = Color(0xFF858D89), fontSize = 8.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
        }
        FilmPerforationRail(Modifier.width(13.dp).fillMaxHeight())
    }
}

@Composable
private fun FilmPerforationRail(modifier: Modifier = Modifier) {
    Column(
        modifier,
        verticalArrangement = Arrangement.SpaceEvenly,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        repeat(9) {
            Box(
                Modifier.width(9.dp).height(14.dp)
                    .shadow(1.dp, RoundedCornerShape(3.dp))
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color(0xFF050606))
                    .border(1.dp, Color(0xFF565D5B), RoundedCornerShape(3.dp))
            )
        }
    }
}

@Composable
internal fun XHalfRightRail(
    filmMode: Boolean,
    timerSeconds: Int,
    focusStatus: Int,
    onTimer: () -> Unit,
    onShutter: () -> Unit,
    modifier: Modifier = Modifier,
    shutterEnabled: Boolean = true
) {
    Column(
        modifier.fillMaxSize()
            .shadow(12.dp, RoundedCornerShape(19.dp), clip = false)
            .clip(RoundedCornerShape(19.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFF3B4141), Color(0xFF252A2B), Color(0xFF15191A))))
            .border(1.dp, Color(0xFF747D7C), RoundedCornerShape(19.dp))
            .padding(horizontal = 10.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(9.dp))
                .background(Color(0xFF080A0B))
                .border(1.dp, Color(0xFF737C7B), RoundedCornerShape(9.dp))
                .padding(horizontal = 7.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("FUJIFILM", color = Color(0xFFBFC6C4), fontSize = 8.sp, fontWeight = FontWeight.Black, letterSpacing = 1.25.sp)
            Text(
                if (filmMode) "X HALF FILM MODE" else "X HALF MODE",
                color = Color.White,
                fontSize = 10.sp,
                fontWeight = FontWeight.Black,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Clip
            )
        }
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("TIMER", color = Color(0xFFABB4B1), fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
            XHalfTimerControl(timerSeconds = timerSeconds, onClick = onTimer)
        }
        Spacer(Modifier.weight(1f))
        FocusStatusLamp(focusStatus = focusStatus)
        Text("SHUTTER", color = Color(0xFFB9C0BE), fontSize = 9.sp, fontWeight = FontWeight.Black, letterSpacing = 1.4.sp)
        XHalfShutterButton(enabled = shutterEnabled, onClick = onShutter)
        Text("RELEASE", color = Color(0xFF828C89), fontSize = 8.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
    }
}

@Composable
internal fun XHalfTimerControl(timerSeconds: Int, onClick: () -> Unit) {
    val text = when (timerSeconds) {
        2 -> "2s"
        5 -> "5s"
        10 -> "10s"
        else -> "OFF"
    }
    XHalfTopButton(label = text, active = timerSeconds > 0, modifier = Modifier.fillMaxWidth().height(44.dp), onClick = onClick)
}

@Composable
internal fun XHalfShutterButton(enabled: Boolean = true, onClick: () -> Unit) {
    val haptic = LocalHapticFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.95f else 1f,
        animationSpec = spring(dampingRatio = 0.52f, stiffness = 620f),
        label = "xhalf-shutter-press"
    )
    Box(
        Modifier.size(94.dp).graphicsLayer { scaleX = scale; scaleY = scale }
            .shadow(if (pressed) 2.dp else 10.dp, CircleShape, clip = false)
            .clip(CircleShape)
            .background(Brush.verticalGradient(listOf(Color(0xFFE5E8E4), Color(0xFF7E8784), Color(0xFF333A39))))
            .border(1.5.dp, Color(0xFFE1E7E4), CircleShape)
            .clickable(
                enabled = enabled,
                interactionSource = interaction,
                indication = null
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onClick()
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier.size(76.dp).shadow(3.dp, CircleShape)
                .clip(CircleShape)
                .background(Brush.verticalGradient(listOf(Color(0xFF3D4442), Color(0xFF111515))))
                .border(1.dp, Color(0xFF101414), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Box(
                Modifier.size(57.dp).shadow(2.dp, CircleShape)
                    .clip(CircleShape)
                    .background(Brush.radialGradient(listOf(Color(0xFF707A76), Color(0xFF303836), Color(0xFF171D1B))))
                    .border(1.dp, Color(0xFF9CA5A0), CircleShape)
            )
            Box(
                Modifier.fillMaxWidth(0.60f).height(12.dp).align(Alignment.TopCenter)
                    .padding(top = 1.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.42f), Color.White.copy(alpha = 0.02f))))
            )
        }
    }
}

@Composable
internal fun FocusStatusLamp(focusStatus: Int) {
    val blink by androidx.compose.animation.core.rememberInfiniteTransition(label = "focus-lamp")
        .animateFloat(
            initialValue = 0.25f,
            targetValue = 1f,
            animationSpec = androidx.compose.animation.core.infiniteRepeatable(
                animation = androidx.compose.animation.core.tween(520),
                repeatMode = androidx.compose.animation.core.RepeatMode.Reverse
            ),
            label = "focus-lamp-blink"
        )
    val alpha = when (focusStatus) {
        1 -> 1f
        0 -> blink
        else -> 0.16f
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
        Box(
            Modifier.size(12.dp).shadow(if (focusStatus >= 0) 6.dp else 0.dp, CircleShape)
                .background(XHalfPalette.fujiGold.copy(alpha = alpha), CircleShape)
                .border(1.dp, Color(0xFF776333), CircleShape)
        )
        Text(
            when (focusStatus) { 1 -> "FOCUSED"; 0 -> "FOCUSING"; else -> "AF READY" },
            color = Color(0xFFCED4D1),
            fontSize = 8.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.8.sp
        )
    }
}

@Composable
internal fun XHalfVerticalControl(
    title: String,
    valueText: String,
    fraction: Float,
    auto: Boolean,
    enabled: Boolean,
    onValueChange: (Float) -> Unit,
    onAuto: () -> Unit,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier.fillMaxHeight().clip(RoundedCornerShape(12.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFF303536), Color(0xFF191E1F))))
            .border(1.dp, Color(0xFF626C6B), RoundedCornerShape(12.dp))
            .padding(horizontal = 6.dp, vertical = 7.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(title, color = Color(0xFFD7DEDB), fontSize = 10.sp, fontWeight = FontWeight.Black, letterSpacing = 0.8.sp)
        BoxWithConstraints(
            Modifier.weight(1f).fillMaxWidth().padding(top = 7.dp, bottom = 5.dp)
                .pointerInput(onValueChange, onFinished) {
                    fun fractionAt(y: Float): Float {
                        val top = 18.dp.toPx()
                        val bottom = (size.height - 18.dp.toPx()).coerceAtLeast(top + 1f)
                        return ((bottom - y) / (bottom - top)).coerceIn(0f, 1f)
                    }
                    detectTapGestures { point ->
                        onValueChange(fractionAt(point.y))
                        onFinished()
                    }
                }
                .pointerInput(onValueChange, onFinished) {
                    fun fractionAt(y: Float): Float {
                        val top = 18.dp.toPx()
                        val bottom = (size.height - 18.dp.toPx()).coerceAtLeast(top + 1f)
                        return ((bottom - y) / (bottom - top)).coerceIn(0f, 1f)
                    }
                    detectDragGestures(
                        onDragEnd = onFinished,
                        onDragCancel = onFinished
                    ) { change, _ ->
                        onValueChange(fractionAt(change.position.y))
                        change.consume()
                    }
                }
        ) {
            val safe = fraction.coerceIn(0f, 1f)
            Canvas(Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val top = 18.dp.toPx()
                val bottom = size.height - 18.dp.toPx()
                drawLine(Color(0xFF0A0C0C), Offset(cx, top), Offset(cx, bottom), 8.dp.toPx(), cap = StrokeCap.Round)
                drawLine(Color(0xFF727B79), Offset(cx, top), Offset(cx, bottom), 5.dp.toPx(), cap = StrokeCap.Round)
                repeat(9) { i ->
                    val y = top + (bottom - top) * i / 8f
                    val tick = if (i % 2 == 0) 10.dp.toPx() else 6.dp.toPx()
                    drawLine(Color(0xFFB5BDB9).copy(alpha = 0.66f), Offset(cx - tick, y), Offset(cx - 3.dp.toPx(), y), 1.dp.toPx())
                    drawLine(Color(0xFFB5BDB9).copy(alpha = 0.66f), Offset(cx + 3.dp.toPx(), y), Offset(cx + tick, y), 1.dp.toPx())
                }
                val knobY = bottom - (bottom - top) * safe
                drawLine(XHalfPalette.fujiGold.copy(alpha = 0.82f), Offset(cx, bottom), Offset(cx, knobY), 5.dp.toPx(), cap = StrokeCap.Round)
            }
            val knobTravel = (maxHeight - 38.dp).coerceAtLeast(0.dp)
            val knobY = knobTravel * (1f - safe)
            Box(
                Modifier.align(Alignment.TopCenter).offset(y = knobY).size(38.dp)
                    .shadow(7.dp, CircleShape)
                    .clip(CircleShape)
                    .background(Brush.verticalGradient(listOf(Color(0xFFF2F4F0), Color(0xFF777F7C), Color(0xFF303635))))
                    .border(1.dp, Color(0xFFD9DFDC), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Box(Modifier.width(23.dp).height(6.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.46f)))
            }
            Spacer(Modifier.fillMaxWidth().height(1.dp))
        }
        Text(
            valueText,
            color = if (auto) Color(0xFFBAC3BF) else Color.White,
            fontSize = 11.sp,
            fontWeight = FontWeight.Black,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Clip
        )
        XHalfAutoButton(enabled = enabled, active = auto, onClick = onAuto, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
internal fun XHalfAutoButton(
    enabled: Boolean,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier.height(44.dp)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier.fillMaxWidth().height(30.dp).clip(RoundedCornerShape(7.dp))
                .background(
                    if (active) Brush.verticalGradient(listOf(Color(0xFF626F68), Color(0xFF303A35)))
                    else Brush.verticalGradient(listOf(Color(0xFF4B5251), Color(0xFF272D2C)))
                )
                .border(1.dp, if (active) Color(0xFFC7D4CB) else Color(0xFF707A77), RoundedCornerShape(7.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                "AUTO",
                color = if (enabled) Color.White else Color(0xFF68706D),
                fontSize = 9.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 0.8.sp
            )
        }
    }
}

@Composable
internal fun XHalfHorizontalControl(
    title: String,
    valueText: String,
    fraction: Float,
    auto: Boolean = false,
    showAuto: Boolean = false,
    onValueChange: (Float) -> Unit,
    onFinished: () -> Unit,
    onAuto: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Row(
        modifier.height(52.dp).clip(RoundedCornerShape(11.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFFD7DAD5), Color(0xFF9CA39F))))
            .border(1.dp, Color(0xFFF1F2EE), RoundedCornerShape(11.dp))
            .padding(horizontal = 9.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Column(Modifier.width(42.dp), verticalArrangement = Arrangement.Center) {
            Text(title, color = Color(0xFF202625), fontSize = 9.sp, fontWeight = FontWeight.Black)
            Text(valueText, color = Color(0xFF3B4441), fontSize = 9.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
        }
        XHalfHorizontalTrack(
            fraction = fraction,
            onValueChange = onValueChange,
            onFinished = onFinished,
            modifier = Modifier.weight(1f).height(42.dp)
        )
        if (showAuto) {
            XHalfAutoButton(enabled = true, active = auto, onClick = onAuto, modifier = Modifier.width(48.dp))
        }
    }
}

@Composable
private fun XHalfHorizontalTrack(
    fraction: Float,
    onValueChange: (Float) -> Unit,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(
        modifier.pointerInput(onValueChange) {
            detectTapGestures { point ->
                onValueChange((point.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f))
                onFinished()
            }
        }.pointerInput(onValueChange) {
            detectDragGestures(
                onDragEnd = onFinished,
                onDragCancel = onFinished
            ) { change, _ ->
                onValueChange((change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f))
                change.consume()
            }
        }
    ) {
        val safe = fraction.coerceIn(0f, 1f)
        Canvas(Modifier.fillMaxSize()) {
            val cy = size.height / 2f
            val left = 12.dp.toPx()
            val right = size.width - 12.dp.toPx()
            drawLine(Color(0xFF626B68), Offset(left, cy), Offset(right, cy), 6.dp.toPx(), cap = StrokeCap.Round)
            drawLine(Color(0xFF313936), Offset(left, cy), Offset(right, cy), 2.dp.toPx(), cap = StrokeCap.Round)
            repeat(13) { i ->
                val x = left + (right - left) * i / 12f
                val h = if (i % 3 == 0) 14.dp.toPx() else 7.dp.toPx()
                drawLine(Color(0xFF454D4A), Offset(x, cy - h / 2f), Offset(x, cy + h / 2f), 1.dp.toPx())
            }
            val x = left + (right - left) * safe
            drawLine(XHalfPalette.fujiGold, Offset(left, cy), Offset(x, cy), 4.dp.toPx(), cap = StrokeCap.Round)
        }
        val travel = (maxWidth - 28.dp).coerceAtLeast(0.dp)
        Box(
            Modifier.align(Alignment.CenterStart).offset(x = travel * safe).size(28.dp)
                .shadow(4.dp, CircleShape)
                .clip(CircleShape)
                .background(Brush.verticalGradient(listOf(Color.White, Color(0xFF9DA6A1), Color(0xFF3C4541))))
                .border(1.dp, Color(0xFFF6F7F4), CircleShape)
        )
    }
}

@Composable
internal fun XHalfGridOverlay(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val stroke = 1.dp.toPx()
        val color = Color.White.copy(alpha = 0.40f)
        for (i in 1..2) {
            val x = size.width * i / 3f
            val y = size.height * i / 3f
            drawLine(color, Offset(x, 0f), Offset(x, size.height), stroke)
            drawLine(color, Offset(0f, y), Offset(size.width, y), stroke)
        }
    }
}

@Composable
internal fun XHalfBatteryIndicator(percent: Int, modifier: Modifier = Modifier) {
    val safe = percent.coerceIn(0, 100)
    val color = when {
        safe < 10 -> Color(0xFFFF5050)
        safe < 20 -> Color(0xFFFFD36B)
        else -> Color.White
    }
    Row(
        modifier.clip(RoundedCornerShape(5.dp))
            .background(Color(0x99000000))
            .padding(horizontal = 7.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(Modifier.width(20.dp).height(10.dp).border(1.dp, color, RoundedCornerShape(2.dp)).padding(2.dp)) {
            Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(1.dp)) {
                repeat(3) { i ->
                    val threshold = (i + 1) * 25
                    Box(
                        Modifier.weight(1f).fillMaxHeight()
                            .background(if (safe >= threshold) color else color.copy(alpha = 0.18f))
                    )
                }
            }
        }
        Text("${safe}%", color = color, fontSize = 9.sp, fontWeight = FontWeight.Bold)
    }
}
