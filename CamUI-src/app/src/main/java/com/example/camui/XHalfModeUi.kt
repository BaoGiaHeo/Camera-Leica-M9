package com.example.camui

import android.graphics.Typeface
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.cos

/**
 * Independent Fujifilm X Half surface.
 *
 * This screen deliberately has no zoom label, zoom slider, W/T buttons, pinch handler,
 * or zoom callback. The host also clamps the camera graph to 1x while this UI is active.
 */
@Composable
internal fun XHalfModeUi(
    modifier: Modifier = Modifier,
    filmMode: Boolean = false,
    previewLandscape: Boolean = false,
    selectedInterface: CameraInterfaceMode,
    interfaceMenuExpanded: Boolean,
    onInterfaceToggle: () -> Unit,
    onInterfaceSelect: (CameraInterfaceMode) -> Unit,
    albumThumbnail: ImageBitmap?,
    preview: @Composable () -> Unit,
    shutterText: String,
    isoText: String,
    evValue: Float,
    batteryPercent: Int,
    statsLines: List<String>,
    activeFilter: String,
    filterItems: List<Pair<String, String>>,
    onFlash: () -> Unit,
    onTimer: () -> Unit,
    onGallery: () -> Unit,
    onSettings: () -> Unit,
    onReturnToStandard: () -> Unit,
    onShutter: () -> Unit,
    onFilterSelect: (String) -> Unit,
    onTapFocus: (Float, Float) -> Unit,
) {
    val context = LocalContext.current
    val font = remember(context) { FontFamily(Typeface.create("sans-serif", Typeface.NORMAL)) }
    var filterListExpanded by remember { mutableStateOf(true) }

    BoxWithConstraints(modifier.fillMaxSize()) {
        val baseDensity = androidx.compose.ui.platform.LocalDensity.current
        val configuration = androidx.compose.ui.platform.LocalConfiguration.current
        val adaptiveScale = CameraUiAdaptiveScalePolicy.calculate(
            availableWidthDp = maxWidth.value,
            availableHeightDp = maxHeight.value,
            smallestScreenWidthDp = configuration.smallestScreenWidthDp,
            densityDpi = configuration.densityDpi,
            designWidthDp = 1536f,
            designHeightDp = 688f
        )
        val scale = adaptiveScale.geometryScale
        val canvasWidth = 1536.dp * scale
        val canvasHeight = 688.dp * scale
        val insetX = (maxWidth - canvasWidth) / 2f
        val insetY = (maxHeight - canvasHeight) / 2f

        Box(
            Modifier.offset(insetX, insetY).size(canvasWidth, canvasHeight)
        ) {
            androidx.compose.runtime.CompositionLocalProvider(
                androidx.compose.ui.platform.LocalDensity provides androidx.compose.ui.unit.Density(
                    density = baseDensity.density * scale,
                    fontScale = baseDensity.fontScale * (adaptiveScale.typographyScale / scale)
                )
            ) {
                Box(Modifier.fillMaxSize()) {
            Box(
                Modifier.fillMaxSize()
                    .background(Brush.verticalGradient(listOf(Color(0xFF080B0C), Color(0xFF1B2021), Color(0xFF07090A))))
            )
            val bodyShape = RoundedCornerShape(32.dp)
            Box(
                Modifier.offset(42.dp, 18.dp).size(1450.dp, 652.dp)
                    .shadow(16.dp, bodyShape, clip = false)
                    .clip(bodyShape)
                    .background(
                        Brush.verticalGradient(listOf(Color(0xFF4D5150), Color(0xFF303535), Color(0xFF1A2020)))
                    )
                    .border(1.2.dp, Color(0xFF9EA5A1), bodyShape)
            )

            // Rear LCD: wide frame on the left and a dedicated exposure/filter rail on the right.
            val screenShape = RoundedCornerShape(22.dp)
            Box(
                Modifier.offset(76.dp, 47.dp).size(1010.dp, 558.dp)
                    .shadow(8.dp, screenShape, clip = false)
                    .clip(screenShape)
                    .background(Color.Black)
                    .border(7.dp, Color(0xFF252A29), screenShape)
            ) {
                // The app body stays landscape; the film frame follows the physical grip.
                // Portrait grip shows 3:4, landscape grip shows the reciprocal 4:3 window.
                Box(
                    Modifier.fillMaxHeight()
                        .aspectRatio(XHalfModePolicy.previewWidthOverHeight(previewLandscape))
                        .align(Alignment.Center)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.Black)
                        .border(1.dp, Color(0xFF69716D), RoundedCornerShape(16.dp))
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
                    Box(
                        Modifier.fillMaxSize().background(
                            Brush.verticalGradient(
                                listOf(Color.Black.copy(alpha = 0.18f), Color.Transparent, Color.Black.copy(alpha = 0.12f))
                            )
                        )
                    )
                }
                Column(
                    Modifier.align(Alignment.TopStart).padding(start = 24.dp, top = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text("FUJIFILM", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Black, letterSpacing = 1.7.sp)
                    Text("X HALF  ·  VERTICAL FORMAT", color = Color.White.copy(alpha = 0.82f), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                }
                Row(
                    Modifier.align(Alignment.BottomStart).fillMaxWidth()
                        .background(Color(0x9A0B1010))
                        .padding(horizontal = 22.dp, vertical = 13.dp),
                    horizontalArrangement = Arrangement.spacedBy(26.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(shutterText, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text(isoText, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Text("EV ${String.format(java.util.Locale.US, "%+.1f", evValue)}", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.weight(1f))
                    Text("${batteryPercent.coerceIn(0, 100)}%", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                }
            }

            Column(
                Modifier.offset(1114.dp, 54.dp).size(332.dp, 554.dp)
                    .clip(RoundedCornerShape(19.dp))
                    .background(Brush.verticalGradient(listOf(Color(0xFF39403E), Color(0xFF1F2524), Color(0xFF121716))))
                    .border(1.dp, Color(0xFF7B8580), RoundedCornerShape(19.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(if (filmMode) "X HALF FILM" else "X HALF", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                        Text(if (filmMode) "FILM CAMERA MODE" else "CAMERA MODE", color = Color(0xFFB7C1BC), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    }
                    Text("${batteryPercent.coerceIn(0, 100)}%", color = Color(0xFFE8ECE9), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                CameraInterfaceSwitcher(
                    selected = selectedInterface,
                    expanded = interfaceMenuExpanded,
                    onToggle = onInterfaceToggle,
                    onSelect = onInterfaceSelect,
                    layout = CameraInterfaceSwitcherLayout.HALF_PANEL,
                    modifier = Modifier.fillMaxWidth().height(44.dp)
                )
                Box(
                    Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.20f))
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    XHalfActionChip("FLASH", Modifier.weight(1f), onFlash)
                    XHalfActionChip("TIMER", Modifier.weight(1f), onTimer)
                }
                Box(
                    Modifier.fillMaxWidth().height(38.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF222A27))
                        .border(1.dp, Color(0xFF596660), RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "1× FIXED  ·  FUJIFILM FILM LOOKS ONLY",
                        color = Color(0xFFD8E0DA),
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.55.sp
                    )
                }
                Column(
                    Modifier.fillMaxWidth().weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF171D1C))
                        .border(1.dp, Color(0xFF4C5752), RoundedCornerShape(12.dp))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(5.dp))
                            .clickable { filterListExpanded = !filterListExpanded }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "FILM SIMULATION",
                            color = Color(0xFFCBD4CE),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.sp,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            if (filterListExpanded) "−" else "+",
                            color = Color(0xFFE8E7DA),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                    Text(
                        if (activeFilter == "None") "ORIGINAL" else cameraLookDisplayName(context, activeFilter).uppercase(),
                        color = Color(0xFFE8E7DA),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 2
                    )
                    Spacer(Modifier.height(2.dp))
                    AnimatedVisibility(
                        visible = filterListExpanded,
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        enter = fadeIn(tween(180)),
                        exit = fadeOut(tween(140))
                    ) {
                        LazyFilterChoices(
                            items = filterItems,
                            activeFilter = activeFilter,
                            onSelect = onFilterSelect,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    XHalfActionChip("ALBUM", Modifier.weight(1f), onGallery)
                    XHalfActionChip("SETTINGS", Modifier.weight(1f), onSettings)
                }
                Box(
                    Modifier.fillMaxWidth().height(48.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(Color(0xFF4A5350))
                        .border(1.dp, Color(0xFFAAB4AE), RoundedCornerShape(11.dp))
                        .clickable(onClick = onReturnToStandard),
                    contentAlignment = Alignment.Center
                ) {
                    Text("EXIT X HALF", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Black, letterSpacing = 0.8.sp)
                }
                Row(
                    Modifier.fillMaxWidth().height(74.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier.size(66.dp).shadow(7.dp, CircleShape, clip = false)
                            .clip(CircleShape)
                            .background(Brush.verticalGradient(listOf(Color(0xFFE3E5D9), Color(0xFFA9B0A5))))
                            .border(2.dp, Color(0xFF252C29), CircleShape)
                            .clickable(onClick = onShutter),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            Modifier.size(49.dp).clip(CircleShape)
                                .background(Brush.verticalGradient(listOf(Color(0xFFFAFAF2), Color(0xFFCED4C8))))
                                .border(1.dp, Color(0xFF68736C), CircleShape)
                        )
                    }
                }
            }

            // X Half's vertical orientation cue. No zoom state or zoom controls are present.
            Box(
                Modifier.align(Alignment.BottomCenter).padding(bottom = 7.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xAA101615))
                    .padding(horizontal = 12.dp, vertical = 5.dp)
            ) {
                Text("FUJIFILM X HALF", color = Color(0xFFDDE4DF), fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
            }
                }
            }
        }
    }
}

@Composable
private fun XHalfActionChip(label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier.height(37.dp).clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF2C3431))
            .border(1.dp, Color(0xFF68736D), RoundedCornerShape(8.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Black, letterSpacing = 0.6.sp)
    }
}

@Composable
private fun LazyFilterChoices(
    items: List<Pair<String, String>>,
    activeFilter: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        items.forEach { (id, name) ->
            val active = id == activeFilter
            Box(
                Modifier.fillMaxWidth().height(28.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (active) Color(0xFF495A50) else Color(0xFF242B28))
                    .border(1.dp, if (active) Color(0xFFC8D5C9) else Color(0xFF3F4B45), RoundedCornerShape(6.dp))
                    .clickable { onSelect(id) }
                    .padding(horizontal = 8.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Text(
                    name,
                    color = Color(0xFFE3E8E2),
                    fontSize = 9.sp,
                    fontWeight = if (active) FontWeight.Black else FontWeight.Medium,
                    maxLines = 1
                )
            }
        }
    }
}
