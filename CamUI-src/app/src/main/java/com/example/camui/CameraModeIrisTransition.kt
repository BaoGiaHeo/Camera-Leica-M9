package com.example.camui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * HTML-reference iris wipe for camera interface changes. The gold-edged radial
 * lens grows to cover the old layout, the selected interface swaps under cover,
 * then the iris retracts to reveal the new layout. It stays a layer-only overlay.
 */
@Composable
internal fun CameraModeIrisTransition(
    message: String,
    irisVisible: Boolean,
    showTitle: Boolean,
    performanceMode: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val reducedMotion = AnimaT.isSystemReducedMotion(context)
    val duration = when {
        reducedMotion -> 1
        performanceMode -> 170
        else -> 305
    }
    val irisScale = animateFloatAsState(
        targetValue = if (irisVisible) 1.16f else 0f,
        animationSpec = if (reducedMotion) {
            tween(1)
        } else if (irisVisible) {
            tween(duration, easing = FastOutSlowInEasing)
        } else {
            tween(if (performanceMode) 150 else 350, easing = FastOutSlowInEasing)
        },
        label = "cameraInterfaceIris"
    )

    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val diagonalRadius = kotlin.math.sqrt(
                size.width * size.width + size.height * size.height
            ) * 0.5f
            val radius = (diagonalRadius * irisScale.value).coerceAtLeast(0.01f)
            if (irisScale.value > 0.002f) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF17191D), Color(0xFF050607), Color(0xFF030405)),
                        center = center,
                        radius = radius
                    ),
                    radius = radius,
                    center = center
                )
                drawCircle(
                    color = Color(0xFFF5B81C).copy(alpha = (0.88f * irisScale.value).coerceIn(0f, 0.88f)),
                    radius = radius,
                    center = center,
                    style = Stroke(width = 4.dp.toPx())
                )
                drawCircle(
                    color = Color(0xFFF5B81C).copy(alpha = (0.20f * irisScale.value).coerceIn(0f, 0.20f)),
                    radius = radius + 10.dp.toPx(),
                    center = center,
                    style = Stroke(width = 18.dp.toPx())
                )
            }
        }

        AnimatedVisibility(
            visible = showTitle,
            enter = fadeIn(tween(if (performanceMode) 80 else 160)) +
                scaleIn(
                    initialScale = 0.82f,
                    animationSpec = spring(dampingRatio = 0.48f, stiffness = 360f)
                ),
            exit = fadeOut(tween(if (performanceMode) 70 else 140)),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Text(
                message,
                color = Color.White,
                fontFamily = FujiHtmlTypography.condensed,
                fontSize = 22.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 2.7.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 28.dp)
            )
        }
    }
}
