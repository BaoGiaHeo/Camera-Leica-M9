package com.example.camui

import android.view.View
import android.view.WindowManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.LocalTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import kotlinx.coroutines.delay

@Composable
internal fun LunaNovaBottomSheet(
    onDismiss: () -> Unit,
    nightShotEnabled: Boolean,
    nightShotDurationSeconds: Int,
    onNightShotDurationChange: (Int) -> Unit,
    onNightShotToggle: (Boolean) -> Unit,
    selectedMode: String,
    onSelectedModeChange: (String) -> Unit,
    modelStatus: String
) {
    val localView = LocalView.current
    val window = (localView.parent as? DialogWindowProvider)?.window
    var visible by remember { mutableStateOf(false) }
    var closeRequested by remember { mutableStateOf(false) }

    DisposableEffect(window) {
        val decor = window?.decorView
        val previous = decor?.systemUiVisibility ?: 0
        val flags = window?.attributes?.flags ?: 0
        window?.addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN)
        decor?.systemUiVisibility = previous or View.SYSTEM_UI_FLAG_FULLSCREEN or
            View.SYSTEM_UI_FLAG_LAYOUT_STABLE or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
        onDispose {
            decor?.systemUiVisibility = previous
            if (flags and WindowManager.LayoutParams.FLAG_FULLSCREEN == 0) {
                window?.clearFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN)
            }
        }
    }

    LaunchedEffect(Unit) { visible = true }

    fun animatedDismiss() {
        if (!visible || closeRequested) return
        closeRequested = true
        visible = false
    }

    LaunchedEffect(closeRequested) {
        if (closeRequested) {
            delay(250L)
            onDismiss()
        }
    }

    val novaActive = selectedMode == LunaNovaCapturePolicy.MODE_NOVA_1
    val modelIsReady = modelStatus.startsWith("READY", ignoreCase = true)
    val modelFailed = modelStatus.startsWith("ERROR", ignoreCase = true)
    val novaCardProgress by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(600, delayMillis = 140, easing = FastOutSlowInEasing),
        label = "novaCardRise"
    )
    val nightCardProgress by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(600, delayMillis = 240, easing = FastOutSlowInEasing),
        label = "nightCardRise"
    )
    val footerProgress by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(600, delayMillis = 340, easing = FastOutSlowInEasing),
        label = "novaFooterRise"
    )
    val framePulse = rememberInfiniteTransition(label = "novaFramePulse")
        .animateFloat(
            initialValue = 0.22f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(1_600, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "novaFramePulseAlpha"
        ).value

    CompositionLocalProvider(
        LocalTextStyle provides LocalTextStyle.current.copy(fontFamily = FujiHtmlTypography.condensed)
    ) {
        Dialog(
        onDismissRequest = { animatedDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(220, easing = FastOutSlowInEasing)) +
                scaleIn(
                    initialScale = 0.92f,
                    animationSpec = spring(dampingRatio = 0.72f, stiffness = 250f)
                ),
            exit = fadeOut(tween(190)) +
                scaleOut(targetScale = 0.94f, animationSpec = tween(190))
        ) {
            BoxWithConstraints(
                Modifier.fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(Color(0xFF173038), Color(0xFF0C171C), Color(0xFF070D11)),
                            radius = maxWidth.value.dp.value * 1.4f
                        )
                    )
                    .padding(18.dp),
                contentAlignment = Alignment.Center
            ) {
                val panelWidth = (maxWidth * 0.82f).coerceAtMost(1_020.dp)
                val panelHeight = (maxHeight * 0.84f).coerceAtMost(610.dp)
                val panelShape = RoundedCornerShape(32.dp)

                Column(
                    Modifier.width(panelWidth).height(panelHeight)
                        .shadow(28.dp, RoundedCornerShape(32.dp), clip = false)
                        .clip(panelShape)
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xF0244248), Color(0xF0112026), Color(0xF0081116))
                            )
                        )
                        .border(2.dp, Color(0xFF5FB8B8), panelShape)
                        .padding(horizontal = 26.dp, vertical = 23.dp),
                    verticalArrangement = Arrangement.spacedBy(15.dp)
                ) {
                    Row(
                        Modifier.fillMaxWidth().height(58.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                "LUNA NOVA",
                                color = Color(0xFFF3FAFA),
                                fontSize = 31.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 1.5.sp,
                                lineHeight = 32.sp
                            )
                            Text(
                                "NATIVE MULTI-FRAME ENGINE  ·  AI DETAIL RESTORATION",
                                color = Color(0xFF8FA3A6),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.3.sp,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Box(
                            Modifier.width(108.dp).height(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Brush.verticalGradient(listOf(Color(0xFF354E55), Color(0xFF1D3036))))
                                .border(1.5.dp, Color(0xFF58777F), RoundedCornerShape(12.dp))
                                .animaTClickable(onClick = { animatedDismiss() }),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "CLOSE  ×",
                                color = Color(0xFFE4F0F0),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 0.8.sp
                            )
                        }
                    }

                    Row(
                        Modifier.fillMaxWidth().weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        // NOVA 1 card: the native multi-frame engine is followed by
                        // lunanova.onnx for tile-based detail reconstruction/denoising.
                        Column(
                            Modifier.weight(1.58f).fillMaxHeight()
                                .graphicsLayer {
                                    alpha = novaCardProgress
                                    translationY = (1f - novaCardProgress) * 18.dp.toPx()
                                }
                                .clip(RoundedCornerShape(25.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(Color(0xFF1D484A), Color(0xFF143238), Color(0xFF10242B))
                                    )
                                )
                                .border(
                                    1.8.dp,
                                    if (novaActive) Color(0xFF65D6C9) else Color(0xFF2F6B6E),
                                    RoundedCornerShape(25.dp)
                                )
                                .padding(horizontal = 21.dp, vertical = 18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    "NOVA 1",
                                    color = Color.White,
                                    fontSize = 29.sp,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 0.6.sp
                                )
                                Spacer(Modifier.weight(1f))
                                StatusPill(
                                    text = if (novaActive) "ACTIVE" else "STANDBY",
                                    active = novaActive
                                )
                            }
                            Text(
                                "60MP JPEG  ·  TỐI ĐA 8 KHUNG",
                                color = Color(0xFFBCE4E1),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 0.8.sp
                            )
                            Text(
                                "Căn chỉnh chuyển động, loại bóng ma và hợp nhất nhiều khung bằng lõi Luna Nova 1. Sau khi hợp nhất, lunanova.onnx chạy AI tái tạo chi tiết và khử nhiễu trên ảnh kết quả.",
                                color = Color(0xFFDDEBEC),
                                fontSize = 13.sp,
                                lineHeight = 19.sp
                            )
                            Row(
                                Modifier.fillMaxWidth().padding(vertical = 1.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                repeat(8) { index ->
                                    Box(
                                        Modifier.weight(1f).height(22.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(
                                                if (novaActive || index < 3) Color(0xFF3FA9A1)
                                                else Color(0xFF244B4F)
                                            )
                                    )
                                }
                            }
                            Text(
                                "AI MODEL STATUS",
                                color = Color(0xFF8FA3A6),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 1.2.sp
                            )
                            Row(
                                Modifier.fillMaxWidth()
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(Color(0xAA071519))
                                    .border(
                                        1.dp,
                                        when {
                                            modelFailed -> Color(0xFFFF8B72)
                                            modelIsReady -> Color(0xFF53CDA9)
                                            else -> Color(0xFF55747A)
                                        },
                                        RoundedCornerShape(9.dp)
                                    )
                                    .padding(horizontal = 10.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    Modifier.size(8.dp).clip(CircleShape)
                                        .background(
                                            when {
                                                modelFailed -> Color(0xFFFF765F)
                                                modelIsReady -> Color(0xFF61E1B3)
                                                else -> Color(0xFFF0B34C)
                                            }
                                        )
                                )
                                Text(
                                    modelStatus,
                                    color = when {
                                        modelFailed -> Color(0xFFFFA18C)
                                        modelIsReady -> Color(0xFF8DE7C3)
                                        else -> Color(0xFFEBCB86)
                                    },
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FujiHtmlTypography.mono,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(start = 8.dp).weight(1f)
                                )
                            }
                            Spacer(Modifier.weight(1f))
                            Text(
                                "Không xuất ảnh upscale giả. Chỉ chấp nhận đầu ra khi khâu native và ONNX hoàn tất, đúng kích thước và xác minh thành công.",
                                color = Color(0xFF9FB2B6),
                                fontSize = 10.sp,
                                lineHeight = 15.sp
                            )
                            Box(
                                Modifier.fillMaxWidth().height(52.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        Brush.verticalGradient(
                                            if (novaActive) listOf(Color(0xFF2F7773), Color(0xFF1E4C4C))
                                            else listOf(Color(0xFF316E6D), Color(0xFF1C3D42))
                                        )
                                    )
                                    .border(1.dp, Color(0xFF8BD7CF), RoundedCornerShape(12.dp))
                                    .animaTClickable(enabled = !nightShotEnabled) {
                                        onSelectedModeChange(
                                            if (novaActive) LunaNovaCapturePolicy.MODE_OFF
                                            else LunaNovaCapturePolicy.MODE_NOVA_1
                                        )
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    when {
                                        nightShotEnabled -> "TẮT NIGHT SHOT ĐỂ CHỌN NOVA 1"
                                        novaActive -> "NOVA 1 · ACTIVE  ✓"
                                        else -> "ACTIVATE NOVA 1"
                                    },
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 0.6.sp,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }

                        // Night Shot has its own capture/fusion pipeline, then receives
                        // the same ONNX detail-restoration pass before the JPEG is published.
                        Column(
                            Modifier.weight(1f).fillMaxHeight()
                                .graphicsLayer {
                                    alpha = nightCardProgress
                                    translationY = (1f - nightCardProgress) * 18.dp.toPx()
                                }
                                .clip(RoundedCornerShape(23.dp))
                                .background(Color(0xEE0A151A))
                                .border(
                                    1.7.dp,
                                    if (nightShotEnabled) Color(0xFFF0A030) else Color(0xFF3A4A50),
                                    RoundedCornerShape(23.dp)
                                )
                                .padding(horizontal = 18.dp, vertical = 18.dp),
                            verticalArrangement = Arrangement.spacedBy(11.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    "NIGHT SHOT",
                                    color = if (nightShotEnabled) Color(0xFFF0A030) else Color.White,
                                    fontSize = 19.sp,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 0.5.sp
                                )
                                Spacer(Modifier.weight(1f))
                                StatusPill("AI", active = nightShotEnabled)
                            }
                            Text(
                                "CHỤP NHIỀU KHUNG  ·  NO HDR",
                                color = Color(0xFF9FB2B6),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 0.7.sp
                            )
                            Text(
                                "Night Shot giữ thuật toán căn chỉnh và fusion hiện có. Ảnh fusion sau đó tiếp tục qua lunanova.onnx để tái tạo chi tiết và khử nhiễu.",
                                color = Color(0xFFB9C6C8),
                                fontSize = 12.sp,
                                lineHeight = 18.sp
                            )
                            Spacer(Modifier.weight(1f))
                            Text(
                                "THỜI LƯỢNG",
                                color = Color(0xFF8FA3A6),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 1.sp
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(3, 5, 10).forEach { seconds ->
                                    val active = nightShotDurationSeconds == seconds
                                    Box(
                                        Modifier.weight(1f).height(39.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(
                                                if (active) Color(0xFF315F63) else Color(0xFF202B30)
                                            )
                                            .border(
                                                1.dp,
                                                if (active) Color(0xFF83D3D3) else Color(0xFF49575B),
                                                RoundedCornerShape(8.dp)
                                            )
                                            .animaTClickable { onNightShotDurationChange(seconds) },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            "${seconds}s",
                                            color = if (active) Color(0xFFB9F4E5) else Color.White,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Black
                                        )
                                    }
                                }
                            }
                            Box(
                                Modifier.fillMaxWidth().height(47.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (nightShotEnabled) Color(0xFF654326) else Color(0xFF243239)
                                    )
                                    .border(
                                        1.dp,
                                        if (nightShotEnabled) Color(0xFFF0B15F) else Color(0xFF79898B),
                                        RoundedCornerShape(10.dp)
                                    )
                                    .animaTClickable { onNightShotToggle(!nightShotEnabled) },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    if (nightShotEnabled) "TURN NIGHT SHOT OFF" else "TURN NIGHT SHOT ON",
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 0.4.sp
                                )
                            }
                        }
                    }

                    Row(
                        Modifier.fillMaxWidth().height(42.dp)
                            .graphicsLayer {
                                alpha = footerProgress
                                translationY = (1f - footerProgress) * 18.dp.toPx()
                            },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val novaToggleText = if (novaActive) "NOVA 1 ĐANG BẬT" else "NOVA 1 ĐANG TẮT"
                        Row(
                            Modifier.weight(1f)
                                .clip(RoundedCornerShape(11.dp))
                                .animaTClickable(enabled = !nightShotEnabled) {
                                    onSelectedModeChange(
                                        if (novaActive) LunaNovaCapturePolicy.MODE_OFF
                                        else LunaNovaCapturePolicy.MODE_NOVA_1
                                    )
                                }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(11.dp)
                        ) {
                            val thumbColor = if (novaActive) Color(0xFF9FF5D3) else Color(0xFF9A9EA4)
                            Box(
                                Modifier.width(68.dp).height(34.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(if (novaActive) Color(0xFF12352D) else Color(0xFF0D0E10))
                                    .border(
                                        1.5.dp,
                                        if (novaActive) Color(0xFF4ED9A0) else Color(0xFF6B777A),
                                        RoundedCornerShape(9.dp)
                                    ),
                                contentAlignment = if (novaActive) Alignment.CenterEnd else Alignment.CenterStart
                            ) {
                                Box(
                                    Modifier.padding(horizontal = 3.dp).size(27.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(Brush.linearGradient(listOf(Color.White, thumbColor)))
                                        .shadow(3.dp, RoundedCornerShape(6.dp))
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                Text(
                                    novaToggleText,
                                    color = if (nightShotEnabled) Color(0xFF848F92) else Color(0xFFDDEBEC),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Black
                                )
                                Text(
                                    "ONE MODEL · NOVA 1 · ONNX POST-PROCESS",
                                    color = Color(0xFF849A9E),
                                    fontSize = 9.sp,
                                    letterSpacing = 0.6.sp
                                )
                            }
                        }
                        Text(
                            "LUNANOVA.AI",
                            color = Color(0xFF94A8AC),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.3.sp
                        )
                    }
                }
            }
        }
    }
    }
}

@Composable
private fun StatusPill(text: String, active: Boolean) {
    Box(
        Modifier.clip(RoundedCornerShape(8.dp))
            .background(if (active) Color(0xFF19433E) else Color(0xFF202D31))
            .border(
                1.dp,
                if (active) Color(0xFF5BCBB8) else Color(0xFF42545A),
                RoundedCornerShape(8.dp)
            )
            .padding(horizontal = 9.dp, vertical = 5.dp)
    ) {
        Text(
            text,
            color = if (active) Color(0xFF86E7D3) else Color(0xFF9BAFB3),
            fontSize = 9.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 0.8.sp
        )
    }
}
