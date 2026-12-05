package com.example.camui

import android.view.View
import android.view.WindowManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider

@Composable
internal fun LunaNovaBottomSheet(
    onDismiss: () -> Unit,
    nightShotEnabled: Boolean,
    nightShotDurationSeconds: Int,
    onNightShotDurationChange: (Int) -> Unit,
    onNightShotToggle: (Boolean) -> Unit,
    selectedMode: String,
    onSelectedModeChange: (String) -> Unit
) {
    val localView = LocalView.current
    val window = (localView.parent as? DialogWindowProvider)?.window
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

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        AnimatedVisibility(
            visible = true,
            enter = fadeIn(tween(170)) + scaleIn(initialScale = 0.94f, animationSpec = spring(dampingRatio = 0.72f)),
            exit = fadeOut(tween(130)) + scaleOut(targetScale = 0.96f)
        ) {
            BoxWithConstraints(
                Modifier.fillMaxSize()
                    .background(Brush.linearGradient(listOf(Color(0xFF060A0C), Color(0xFF132229), Color(0xFF050809))))
                    .padding(26.dp)
            ) {
                val panelWidth = (maxWidth * 0.78f).coerceAtMost(980.dp)
                val panelHeight = (maxHeight * 0.82f).coerceAtMost(560.dp)
                Column(
                    Modifier.width(panelWidth).height(panelHeight).align(Alignment.Center)
                        .shadow(20.dp, RoundedCornerShape(22.dp), clip = false)
                        .clip(RoundedCornerShape(22.dp))
                        .background(Brush.verticalGradient(listOf(Color(0xFF14252A), Color(0xFF0A1318))))
                        .border(1.5.dp, Color(0xFF63B9B9), RoundedCornerShape(22.dp))
                        .padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("LUNA NOVA", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Black, letterSpacing = 1.2.sp)
                            Text("NATIVE MULTI-FRAME ENGINE", color = Color(0xFF9BAFB3), fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.3.sp)
                        }
                        Box(
                            Modifier.width(104.dp).height(42.dp).clip(RoundedCornerShape(9.dp))
                                .background(Color(0xFF26383D)).border(1.dp, Color(0xFF6D858B), RoundedCornerShape(9.dp))
                                .clickable(onClick = onDismiss),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("CLOSE", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Black)
                        }
                    }

                    Box(
                        Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(16.dp))
                            .background(Brush.linearGradient(listOf(Color(0xFF17373B), Color(0xFF12232A), Color(0xFF0D171C))))
                            .border(1.dp, Color(0xFF3D7778), RoundedCornerShape(16.dp))
                            .padding(18.dp)
                    ) {
                        Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                            Column(
                                Modifier.weight(1.15f).fillMaxHeight(),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text("NOVA 1", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Black)
                                Text(
                                    "60MP JPEG · tối đa 8 khung · căn chỉnh chuyển động · loại bóng ma · khử nhiễu · phục hồi chi tiết",
                                    color = Color(0xFFD2DEDF), fontSize = 13.sp, lineHeight = 19.sp
                                )
                                Spacer(Modifier.weight(1f))
                                Text(
                                    "60MP là kích thước pixel JPEG đầu ra sau xử lý tile. Engine ghép ở độ phân giải khung nguồn; resampling không tạo thêm chi tiết cảm biến.",
                                    color = Color(0xFF9FB2B6), fontSize = 10.sp, lineHeight = 15.sp
                                )
                                Box(
                                    Modifier.fillMaxWidth().height(54.dp)
                                        .clip(RoundedCornerShape(11.dp))
                                        .background(if (selectedMode == LunaNovaCapturePolicy.MODE_NOVA_1) Color(0xFF3F7777) else Color(0xFF26383D))
                                        .border(1.dp, Color(0xFF8CC9C7), RoundedCornerShape(11.dp))
                                        .clickable {
                                            onSelectedModeChange(
                                                if (selectedMode == LunaNovaCapturePolicy.MODE_NOVA_1) {
                                                    LunaNovaCapturePolicy.MODE_OFF
                                                } else LunaNovaCapturePolicy.MODE_NOVA_1
                                            )
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        if (selectedMode == LunaNovaCapturePolicy.MODE_NOVA_1) "NOVA 1 · ACTIVE" else "ACTIVATE NOVA 1",
                                        color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Black
                                    )
                                }
                            }
                            Column(
                                Modifier.weight(0.85f).fillMaxHeight()
                                    .clip(RoundedCornerShape(13.dp))
                                    .background(Color(0xAA0A1519))
                                    .border(1.dp, Color(0xFF3D5157), RoundedCornerShape(13.dp))
                                    .padding(15.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text("NIGHT SHOT", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Black)
                                Text("Chế độ chụp đêm riêng với pipeline độc lập, không dùng Nova 1. Chọn thời lượng bên dưới.", color = Color(0xFFAFC0C3), fontSize = 11.sp, lineHeight = 16.sp)
                                Spacer(Modifier.weight(1f))
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf(3, 5, 10).forEach { seconds ->
                                        Box(
                                            Modifier.weight(1f).height(36.dp).clip(RoundedCornerShape(7.dp))
                                                .background(if (nightShotDurationSeconds == seconds) Color(0xFF326A70) else Color(0xFF202B30))
                                                .border(1.dp, if (nightShotDurationSeconds == seconds) Color(0xFF83D3D3) else Color(0xFF49575B), RoundedCornerShape(7.dp))
                                                .clickable { onNightShotDurationChange(seconds) },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text("${seconds}s", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                                Box(
                                    Modifier.fillMaxWidth().height(42.dp).clip(RoundedCornerShape(9.dp))
                                        .background(if (nightShotEnabled) Color(0xFF72564A) else Color(0xFF243239))
                                        .border(1.dp, Color(0xFF79898B), RoundedCornerShape(9.dp))
                                        .clickable { onNightShotToggle(!nightShotEnabled) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(if (nightShotEnabled) "TURN NIGHT SHOT OFF" else "TURN NIGHT SHOT ON", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Black)
                                }
                            }
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        Text(
                            "LunaDream has been replaced by Luna Nova 1",
                            color = Color(0xFF94A8AC), fontSize = 10.sp, fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}
