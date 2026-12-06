package com.example.camui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties

enum class CameraInterfaceMode(
    val preferenceValue: String,
    val label: String,
    val fullLabel: String
) {
    STANDARD("standard", "STANDARD", "STANDARD"),
    X_PRO_3("xpro3", "X-PRO 3", "X-PRO 3"),
    X_HALF("xhalf", "X HALF", "Fujifilm X Half Mode"),
    X_HALF_FILM("xhalf_film", "X HALF FILM", "Fujifilm X Half Film Mode");

    companion object {
        fun fromPreference(value: String?): CameraInterfaceMode? =
            values().firstOrNull { it.preferenceValue == value }
    }
}

internal enum class CameraInterfaceSwitcherLayout {
    STANDARD_COLUMN,
    HALF_PANEL
}

private enum class InterfaceMenuPlacement {
    LEFT_OF_ANCHOR,
    BELOW_ANCHOR
}

private class InterfaceMenuPositionProvider(
    private val placement: InterfaceMenuPlacement
) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize
    ): IntOffset {
        val margin = 8
        val maxX = (windowSize.width - popupContentSize.width - margin).coerceAtLeast(margin)
        val maxY = (windowSize.height - popupContentSize.height - margin).coerceAtLeast(margin)

        val x = when (placement) {
            InterfaceMenuPlacement.LEFT_OF_ANCHOR -> {
                val left = anchorBounds.left - popupContentSize.width - margin
                val right = anchorBounds.right + margin
                when {
                    left >= margin -> left
                    right <= maxX -> right
                    else -> (windowSize.width - popupContentSize.width) / 2
                }
            }
            InterfaceMenuPlacement.BELOW_ANCHOR -> {
                val leftAligned = anchorBounds.left
                val rightAligned = anchorBounds.right - popupContentSize.width
                when {
                    leftAligned + popupContentSize.width <= windowSize.width - margin -> leftAligned
                    rightAligned >= margin -> rightAligned
                    else -> (windowSize.width - popupContentSize.width) / 2
                }
            }
        }.coerceIn(margin, maxX)

        val y = when (placement) {
            InterfaceMenuPlacement.LEFT_OF_ANCHOR -> {
                (anchorBounds.bottom - popupContentSize.height).coerceIn(margin, maxY)
            }
            InterfaceMenuPlacement.BELOW_ANCHOR -> {
                val below = anchorBounds.bottom + margin
                val above = anchorBounds.top - popupContentSize.height - margin
                when {
                    below <= maxY -> below
                    above >= margin -> above
                    else -> (windowSize.height - popupContentSize.height) / 2
                }
            }
        }.coerceIn(margin, maxY)

        return IntOffset(x, y)
    }
}

/**
 * One shared selector for all four camera interfaces.
 *
 * STANDARD_COLUMN is the narrow vertical hardware-key position between the
 * viewfinder and right control panel. HALF_PANEL is the horizontal black pill
 * placed inside the X Half right rail.
 */
@Composable
internal fun CameraInterfaceSwitcher(
    selected: CameraInterfaceMode,
    expanded: Boolean,
    onToggle: () -> Unit,
    onSelect: (CameraInterfaceMode) -> Unit,
    modifier: Modifier = Modifier,
    layout: CameraInterfaceSwitcherLayout = CameraInterfaceSwitcherLayout.STANDARD_COLUMN,
    onDismiss: () -> Unit = onToggle
) {
    val placement = when (layout) {
        CameraInterfaceSwitcherLayout.STANDARD_COLUMN -> InterfaceMenuPlacement.LEFT_OF_ANCHOR
        CameraInterfaceSwitcherLayout.HALF_PANEL -> InterfaceMenuPlacement.BELOW_ANCHOR
    }
    val popupPositionProvider = remember(layout) {
        InterfaceMenuPositionProvider(placement)
    }
    var popupMounted by remember { mutableStateOf(expanded) }
    var popupVisible by remember { mutableStateOf(expanded) }
    LaunchedEffect(expanded) {
        if (expanded) {
            popupMounted = true
            popupVisible = true
        } else if (popupMounted) {
            popupVisible = false
            kotlinx.coroutines.delay(200L)
            if (!expanded) popupMounted = false
        }
    }

    BoxWithConstraints(modifier) {
        when (layout) {
            CameraInterfaceSwitcherLayout.STANDARD_COLUMN -> {
                StandardInterfaceKey(
                    selected = selected,
                    onSelect = onSelect,
                    onOpenMenu = onToggle
                )
            }
            CameraInterfaceSwitcherLayout.HALF_PANEL -> {
                HalfInterfaceKey(selected = selected, onClick = onToggle)
            }
        }

        if (popupMounted) {
            val menuWidth = if (layout == CameraInterfaceSwitcherLayout.HALF_PANEL) {
                maxWidth
            } else {
                206.dp
            }
            Popup(
                popupPositionProvider = popupPositionProvider,
                onDismissRequest = onDismiss,
                properties = PopupProperties(
                    focusable = true,
                    dismissOnBackPress = true,
                    dismissOnClickOutside = true,
                    clippingEnabled = true
                )
            ) {
                Box(Modifier.width(menuWidth).height(206.dp)) {
                    AnimatedVisibility(
                        visible = popupVisible,
                        modifier = Modifier.fillMaxSize(),
                        enter = fadeIn(tween(200)) + scaleIn(
                            initialScale = 0.96f,
                            animationSpec = tween(200, easing = FastOutSlowInEasing)
                        ),
                        exit = fadeOut(tween(200)) + scaleOut(
                            targetScale = 0.96f,
                            animationSpec = tween(200, easing = FastOutSlowInEasing)
                        )
                    ) {
                        InterfaceMenu(
                            selected = selected,
                            width = menuWidth,
                            onSelect = onSelect
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StandardInterfaceKey(
    selected: CameraInterfaceMode,
    onSelect: (CameraInterfaceMode) -> Unit,
    onOpenMenu: () -> Unit
) {
    val xp3Selected = selected == CameraInterfaceMode.X_PRO_3
    val segmentOffset by animateFloatAsState(
        targetValue = if (xp3Selected) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.48f, stiffness = 430f),
        label = "standardPro3Thumb"
    )
    val shape = RoundedCornerShape(10.dp)

    BoxWithConstraints(
        Modifier.fillMaxSize()
            .shadow(9.dp, shape, clip = false)
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF3B4043), Color(0xFF24282B), Color(0xFF15191B))
                )
            )
            .border(1.dp, Color(0xFF899396).copy(alpha = 0.92f), shape)
            .padding(5.dp)
    ) {
        val segmentHeight = ((maxHeight - 22.dp) / 2f).coerceAtLeast(30.dp)
        val thumbHeight = (segmentHeight - 4.dp).coerceAtLeast(26.dp)
        val thumbTravel = segmentHeight
        Box(
            Modifier.fillMaxWidth()
                .height(thumbHeight)
                .offset(y = 2.dp + thumbTravel * segmentOffset)
                .shadow(7.dp, RoundedCornerShape(8.dp), clip = false)
                .clip(RoundedCornerShape(8.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFFFFD47A), Color(0xFFE99524), Color(0xFFB96B12))
                    )
                )
                .border(1.dp, Color(0xFFFFE3A4), RoundedCornerShape(8.dp))
        )

        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Top) {
            InterfaceSegment(
                title = "STD",
                subtitle = "THƯỜNG",
                selected = selected == CameraInterfaceMode.STANDARD,
                modifier = Modifier.fillMaxWidth().height(segmentHeight),
                onClick = { onSelect(CameraInterfaceMode.STANDARD) }
            )
            InterfaceSegment(
                title = "PRO 3",
                subtitle = "X-PRO",
                selected = selected == CameraInterfaceMode.X_PRO_3,
                modifier = Modifier.fillMaxWidth().height(segmentHeight),
                onClick = { onSelect(CameraInterfaceMode.X_PRO_3) }
            )
            Box(
                Modifier.fillMaxWidth().weight(1f)
                    .clip(RoundedCornerShape(6.dp))
                    .animaTClickable(onClick = onOpenMenu),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "⋯",
                    color = Color(0xFF9AA3A7),
                    fontSize = 17.sp,
                    lineHeight = 17.sp,
                    fontWeight = FontWeight.Black
                )
            }
        }
    }
}

@Composable
private fun InterfaceSegment(
    title: String,
    subtitle: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .animaTClickable(onClick = onClick)
            .padding(horizontal = 2.dp, vertical = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            title,
            color = if (selected) Color(0xFF2B1700) else Color(0xFFAEB7BA),
            fontFamily = FujiHtmlTypography.condensed,
            fontSize = 14.sp,
            fontWeight = FontWeight.Black,
            fontFamily = FujiHtmlTypography.condensed,
            letterSpacing = 0.7.sp,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            subtitle,
            color = if (selected) Color(0xFF54300C) else Color(0xFF788286),
            fontFamily = FujiHtmlTypography.condensed,
            fontSize = 7.sp,
            fontWeight = FontWeight.Black,
            fontFamily = FujiHtmlTypography.condensed,
            letterSpacing = 1.2.sp,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun HalfInterfaceKey(
    selected: CameraInterfaceMode,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(8.dp)
    Row(
        Modifier.fillMaxSize()
            .shadow(8.dp, shape, clip = false)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(Color(0xFF323638), Color(0xFF111516))))
            .border(1.dp, Color(0xFF6E797C).copy(alpha = 0.94f), shape)
            .animaTClickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Text(
            selected.fullLabel,
            color = Color.White,
            fontFamily = FujiHtmlTypography.condensed,
            fontSize = 11.sp,
            fontWeight = FontWeight.Black,
            fontFamily = FujiHtmlTypography.condensed,
            textAlign = TextAlign.Center,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Text(
            "⌄",
            color = Color.White,
            fontSize = 15.sp,
            fontWeight = FontWeight.Black,
            modifier = Modifier.padding(start = 7.dp)
        )
    }
}

@Composable
private fun InterfaceMenu(
    selected: CameraInterfaceMode,
    width: androidx.compose.ui.unit.Dp,
    onSelect: (CameraInterfaceMode) -> Unit
) {
    val shape = RoundedCornerShape(12.dp)
    Column(
        Modifier.width(width)
            .shadow(18.dp, shape, clip = false)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(Color(0xF03A4143), Color(0xF0161B1D))))
            .border(1.dp, Color(0xFF879295), shape)
            .padding(6.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        CameraInterfaceMode.values().forEach { option ->
            val active = option == selected
            Row(
                Modifier.fillMaxWidth().height(44.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                        if (active) Brush.verticalGradient(
                            listOf(Color(0xFF4A4433), Color(0xFF30291D))
                        ) else Brush.verticalGradient(
                            listOf(Color(0xFF303739), Color(0xFF202628))
                        )
                    )
                    .border(
                        width = 1.dp,
                        color = if (active) Color(0xFFFFC857) else Color(0xFF596467),
                        shape = RoundedCornerShape(8.dp)
                    )
                    .animaTClickable { onSelect(option) }
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    option.label,
                    color = if (active) Color(0xFFFFC857) else Color.White,
                    fontFamily = FujiHtmlTypography.condensed,
                    fontSize = 12.sp,
                    fontWeight = if (active) FontWeight.Black else FontWeight.Bold,
                    fontFamily = FujiHtmlTypography.condensed,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (active) {
                    Box(
                        Modifier.padding(start = 6.dp).width(6.dp).height(6.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Color(0xFFFFC857))
                    )
                }
            }
        }
    }
}
