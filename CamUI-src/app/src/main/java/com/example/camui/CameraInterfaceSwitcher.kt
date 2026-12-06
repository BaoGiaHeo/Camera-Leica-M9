package com.example.camui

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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

internal enum class CameraInterfaceMode(val preferenceValue: String, val label: String) {
    STANDARD("standard", "STANDARD"),
    X_PRO_3("xpro3", "X-PRO 3"),
    X_HALF("xhalf", "X HALF")
}

@Composable
internal fun CameraInterfaceSwitcher(
    selected: CameraInterfaceMode,
    expanded: Boolean,
    onToggle: () -> Unit,
    onSelect: (CameraInterfaceMode) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier,
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Box(
            Modifier
                .shadow(8.dp, RoundedCornerShape(10.dp), clip = false)
                .clip(RoundedCornerShape(10.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF3F494D), Color(0xFF151B1E))))
                .border(1.dp, Color(0xFF9AA7AB).copy(alpha = 0.72f), RoundedCornerShape(10.dp))
                .clickable(onClick = onToggle)
                .padding(horizontal = 13.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "INTERFACE",
                    color = Color(0xFFBEC9CC),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.1.sp
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    selected.label,
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Black
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    if (expanded) "⌃" else "⌄",
                    color = Color.White,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Black
                )
            }
        }

        AnimatedVisibility(
            visible = expanded,
            enter = fadeIn(tween(140)) + scaleIn(
                initialScale = 0.82f,
                animationSpec = spring(dampingRatio = 0.48f, stiffness = 500f)
            ),
            exit = fadeOut(tween(110)) + scaleOut(
                targetScale = 0.86f,
                animationSpec = spring(dampingRatio = 0.62f, stiffness = 620f)
            )
        ) {
            Row(
                Modifier
                    .shadow(14.dp, RoundedCornerShape(13.dp), clip = false)
                    .clip(RoundedCornerShape(13.dp))
                    .background(Brush.verticalGradient(listOf(Color(0xF02C363A), Color(0xF0101518))))
                    .border(1.dp, Color(0xFF829095), RoundedCornerShape(13.dp))
                    .padding(6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(CameraInterfaceMode.X_PRO_3, CameraInterfaceMode.X_HALF).forEach { option ->
                    val active = selected == option
                    Column(
                        Modifier
                            .size(width = 104.dp, height = 54.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(
                                if (active) Brush.verticalGradient(
                                    listOf(Color(0xFF526469), Color(0xFF2C3A3F))
                                ) else Brush.verticalGradient(
                                    listOf(Color(0xFF252F33), Color(0xFF161D20))
                                )
                            )
                            .border(
                                1.dp,
                                if (active) Color(0xFFE0E7E8) else Color(0xFF59676B),
                                RoundedCornerShape(9.dp)
                            )
                            .clickable { onSelect(option) }
                            .padding(horizontal = 9.dp, vertical = 7.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            option.label,
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Black,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            if (active) "ACTIVE" else "SELECT",
                            color = if (active) Color(0xFFBFEAE4) else Color(0xFFA9B5B8),
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp
                        )
                    }
                }
            }
        }
    }
}
