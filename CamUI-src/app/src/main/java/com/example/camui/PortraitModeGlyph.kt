package com.example.camui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

/** Hand-drawn Fuji-style portrait glyph: subject silhouette framed by soft bokeh. */
@Composable
internal fun PortraitModeGlyph() {
    val active = LocalContext.current
        .getSharedPreferences("fujifilm_settings", android.content.Context.MODE_PRIVATE)
        .getBoolean("portrait_mode_enabled", false)
    Canvas(Modifier.size(29.dp)) {
        val scale = size.minDimension / 32f
        fun p(value: Float) = value * scale
        val white = if (active) Color(0xFFFFFFFF) else Color(0xFFD8DEDD)
        val accent = if (active) Color(0xFF7AE5DA) else Color(0xFF9BA9A8)
        if (active) {
            drawRoundRect(
                color = accent.copy(alpha = 0.12f),
                topLeft = Offset(p(1f), p(1f)),
                size = Size(size.width - p(2f), size.height - p(2f)),
                cornerRadius = CornerRadius(p(5f))
            )
        }
        val stroke = p(1.75f)
        val left = p(2f)
        val top = p(2f)
        val right = size.width - p(2f)
        val bottom = size.height - p(2f)
        val corner = p(6f)
        listOf(
            Offset(left, top) to Offset(left + corner, top),
            Offset(left, top) to Offset(left, top + corner),
            Offset(right - corner, top) to Offset(right, top),
            Offset(right, top) to Offset(right, top + corner),
            Offset(left, bottom - corner) to Offset(left, bottom),
            Offset(left, bottom) to Offset(left + corner, bottom),
            Offset(right - corner, bottom) to Offset(right, bottom),
            Offset(right, bottom - corner) to Offset(right, bottom)
        ).forEach { (start, end) ->
            drawLine(accent, start, end, strokeWidth = stroke, cap = StrokeCap.Round)
        }
        drawCircle(white, radius = p(4.1f), center = Offset(p(13.2f), p(11.1f)))
        val shoulders = Path().apply {
            moveTo(p(5.8f), p(25.7f))
            cubicTo(p(6.2f), p(20.0f), p(9.1f), p(17.5f), p(13.2f), p(17.5f))
            cubicTo(p(17.3f), p(17.5f), p(20.2f), p(20.0f), p(20.6f), p(25.7f))
            cubicTo(p(16.7f), p(28.3f), p(9.7f), p(28.3f), p(5.8f), p(25.7f))
            close()
        }
        drawPath(shoulders, white)
        drawCircle(accent, radius = p(2.0f), center = Offset(p(24.8f), p(10.0f)))
        drawCircle(white.copy(alpha = 0.82f), radius = p(1.2f), center = Offset(p(25.3f), p(17.1f)))
        drawCircle(accent.copy(alpha = 0.72f), radius = p(1.45f), center = Offset(p(23.7f), p(23.4f)))
        drawRoundRect(
            color = accent.copy(alpha = 0.55f),
            topLeft = Offset(p(22.5f), p(4.0f)),
            size = Size(p(5.4f), p(2.0f)),
            cornerRadius = CornerRadius(p(1f)),
            style = Stroke(width = p(0.9f))
        )
    }
}
