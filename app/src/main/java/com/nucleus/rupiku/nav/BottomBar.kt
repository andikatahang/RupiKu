package com.nucleus.rupiku.nav

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.nucleus.rupiku.ui.components.squishyPress
import com.nucleus.rupiku.ui.theme.RupiKuColors
import com.nucleus.rupiku.ui.theme.RupiKuText
import com.nucleus.rupiku.ui.theme.RupiKuTokens
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/** Empat tab utama RupiKu dalam kapsul Split Pill + dengan ikon solid/garis minimalis. */
enum class BottomTab(val pattern: String, val route: String, val label: String) {
    HOME(Routes.HOME, Routes.HOME, "Beranda"),
    ACTIVITY(Routes.ACTIVITY, Routes.activity(), "Aktivitas"),
    BUDGET(Routes.BUDGET, Routes.BUDGET, "Budget"),
    MORE(Routes.MORE, Routes.MORE, "Lainnya"),
}

fun NavController.navigateToTab(tab: BottomTab) {
    if (currentDestination?.route == tab.pattern) return
    if (tab == BottomTab.HOME && popBackStack(Routes.HOME, inclusive = false, saveState = true)) return
    navigate(tab.route) {
        popUpTo(Routes.HOME) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

private val PillHeight = 62.dp
private val DetachedFabSize = 58.dp
private val DragHoverIndicatorColor = Color(0xFFE4E5E9)

@Composable
fun RupiKuBottomBar(
    current: BottomTab,
    onSelect: (BottomTab) -> Unit,
    onAdd: () -> Unit,
    modifier: Modifier = Modifier,
    onFabPositioned: (centerInRoot: Offset, radiusPx: Float) -> Unit = { _, _ -> },
) {
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val latestOnSelect by rememberUpdatedState(onSelect)
    val latestCurrent by rememberUpdatedState(current)

    var isDragging by remember { mutableStateOf(false) }
    var initializedWidthPx by remember { mutableFloatStateOf(0f) }
    val indicatorLeftAnim = remember { Animatable(0f) }

    val indicatorScale by animateFloatAsState(
        targetValue = if (isDragging) 1.04f else 1f,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMedium),
        label = "nav_indicator_scale",
    )
    val indicatorColor by animateColorAsState(
        targetValue = if (isDragging) DragHoverIndicatorColor else RupiKuColors.Segment,
        animationSpec = tween(150),
        label = "nav_indicator_color",
    )
    val indicatorShadow by animateDpAsState(
        targetValue = if (isDragging) 6.dp else 0.dp,
        animationSpec = tween(150),
        label = "nav_indicator_shadow",
    )

    Row(
        modifier
            .navigationBarsPadding()
            .padding(start = RupiKuTokens.Space.Lg, end = RupiKuTokens.Space.Lg, bottom = RupiKuTokens.Space.Md)
            .fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Left pill: 4 contiguous tabs with uninterrupted drag-hover sliding indicator
        BoxWithConstraints(
            Modifier
                .weight(1f)
                .height(PillHeight)
                .shadow(
                    elevation = 14.dp,
                    shape = CircleShape,
                    ambientColor = RupiKuColors.Ink.copy(alpha = 0.08f),
                    spotColor = RupiKuColors.Ink.copy(alpha = 0.10f),
                )
                .clip(CircleShape)
                .background(RupiKuColors.White)
                .border(1.dp, RupiKuColors.Line, CircleShape)
                .padding(6.dp),
        ) {
            val innerWidthPx = with(density) { maxWidth.toPx() }
            val count = BottomTab.entries.size
            val slotWidthPx = (innerWidthPx / count).coerceAtLeast(1f)
            val slotWidthDp = with(density) { slotWidthPx.toDp() }
            val maxLeftPx = (innerWidthPx - slotWidthPx).coerceAtLeast(0f)
            val targetLeftPx = (current.ordinal * slotWidthPx).coerceIn(0f, maxLeftPx)

            fun tabForX(xPx: Float): BottomTab {
                val index = (xPx / slotWidthPx).toInt().coerceIn(0, count - 1)
                return BottomTab.entries[index]
            }

            LaunchedEffect(current, isDragging, innerWidthPx) {
                if (!isDragging && innerWidthPx > 0f) {
                    if (initializedWidthPx != innerWidthPx) {
                        initializedWidthPx = innerWidthPx
                        indicatorLeftAnim.snapTo(targetLeftPx)
                    } else {
                        indicatorLeftAnim.animateTo(
                            targetValue = targetLeftPx,
                            animationSpec = spring(
                                dampingRatio = 0.78f,
                                stiffness = Spring.StiffnessMedium,
                            ),
                        )
                    }
                }
            }

            Box(
                Modifier
                    .fillMaxSize()
                    .pointerInput(innerWidthPx) {
                        var pointerX = 0f
                        var lastSelected = latestCurrent
                        detectHorizontalDragGestures(
                            onDragStart = { startOffset ->
                                isDragging = true
                                pointerX = startOffset.x.coerceIn(0f, innerWidthPx)
                                lastSelected = latestCurrent
                                val left = (pointerX - slotWidthPx / 2f).coerceIn(0f, maxLeftPx)
                                scope.launch { indicatorLeftAnim.snapTo(left) }
                                val target = tabForX(pointerX)
                                if (target != lastSelected) {
                                    lastSelected = target
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    latestOnSelect(target)
                                }
                            },
                            onHorizontalDrag = { change, dragAmount ->
                                change.consume()
                                pointerX = (pointerX + dragAmount).coerceIn(0f, innerWidthPx)
                                val left = (pointerX - slotWidthPx / 2f).coerceIn(0f, maxLeftPx)
                                scope.launch { indicatorLeftAnim.snapTo(left) }
                                val target = tabForX(pointerX)
                                if (target != lastSelected) {
                                    lastSelected = target
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    latestOnSelect(target)
                                }
                            },
                            onDragEnd = { isDragging = false },
                            onDragCancel = { isDragging = false },
                        )
                    },
            ) {
                // Soft tonal sliding pill indicator
                Box(
                    Modifier
                        .align(Alignment.CenterStart)
                        .offset { IntOffset(indicatorLeftAnim.value.roundToInt(), 0) }
                        .width(slotWidthDp)
                        .fillMaxHeight()
                        .graphicsLayer {
                            scaleX = indicatorScale
                            scaleY = indicatorScale
                        }
                        .shadow(
                            elevation = indicatorShadow,
                            shape = CircleShape,
                            ambientColor = RupiKuColors.Ink.copy(alpha = 0.12f),
                            spotColor = RupiKuColors.Ink.copy(alpha = 0.12f),
                        )
                        .clip(CircleShape)
                        .background(indicatorColor)
                        .border(1.dp, RupiKuColors.Ink.copy(alpha = 0.04f), CircleShape),
                )

                Row(
                    Modifier
                        .fillMaxSize()
                        .selectableGroup(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BottomTab.entries.forEach { tab ->
                        TabItem(
                            tab = tab,
                            selected = tab == current,
                            hovered = tab == current && isDragging,
                            onClick = { onSelect(tab) },
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                        )
                    }
                }
            }
        }

        // Right detached circular '+' button
        val fabInteraction = remember { MutableInteractionSource() }
        Box(
            Modifier
                .size(DetachedFabSize)
                .onGloballyPositioned { coords ->
                    val radius = coords.size.width / 2f
                    if (radius > 0f) onFabPositioned(coords.boundsInRoot().center, radius)
                }
                .squishyPress(fabInteraction, isCircle = true)
                .shadow(
                    elevation = 14.dp,
                    shape = CircleShape,
                    ambientColor = RupiKuColors.Ink.copy(alpha = 0.22f),
                    spotColor = RupiKuColors.Ink.copy(alpha = 0.22f),
                )
                .clip(CircleShape)
                .background(RupiKuColors.Ink)
                .semantics { contentDescription = "Catat transaksi" }
                .clickable(
                    interactionSource = fabInteraction,
                    indication = null,
                    role = Role.Button,
                    onClickLabel = "Catat transaksi",
                    onClick = onAdd,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.size(22.dp)) {
                val u = size.minDimension / 24f
                val strokeWidth = 2.4f * u
                drawLine(
                    color = RupiKuColors.White,
                    start = Offset(12f * u, 5f * u),
                    end = Offset(12f * u, 19f * u),
                    strokeWidth = strokeWidth,
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color = RupiKuColors.White,
                    start = Offset(5f * u, 12f * u),
                    end = Offset(19f * u, 12f * u),
                    strokeWidth = strokeWidth,
                    cap = StrokeCap.Round,
                )
            }
        }
    }
}

@Composable
private fun TabItem(
    tab: BottomTab,
    selected: Boolean,
    hovered: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val contentColor by animateColorAsState(
        targetValue = if (selected) RupiKuColors.Ink else RupiKuColors.Placeholder,
        animationSpec = tween(160),
        label = "nav_tab_color",
    )
    val itemScale by animateFloatAsState(
        targetValue = if (hovered) 1.05f else 1f,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMedium),
        label = "nav_tab_hover_scale",
    )

    Column(
        modifier
            .clip(CircleShape)
            .selectable(selected = selected, role = Role.Tab, onClick = onClick)
            .graphicsLayer {
                scaleX = itemScale
                scaleY = itemScale
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
    ) {
        SimpleTabIcon(
            tab = tab,
            active = selected,
            color = contentColor,
            modifier = Modifier.size(19.dp),
        )
        Text(
            tab.label,
            style = RupiKuText.Small12.copy(
                fontSize = 10.sp,
                lineHeight = 12.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            ),
            color = contentColor,
            maxLines = 1,
        )
    }
}

/** Ikon minimalis: solid tegas saat aktif, garis tipis saat nonaktif. */
@Composable
private fun SimpleTabIcon(
    tab: BottomTab,
    active: Boolean,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier) {
        val u = size.minDimension / 24f
        val stroke = Stroke(width = 1.75f * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
        when (tab) {
            BottomTab.HOME -> drawHomeIcon(u, active, color, stroke)
            BottomTab.ACTIVITY -> drawActivityIcon(u, active, color, stroke)
            BottomTab.BUDGET -> drawBudgetIcon(u, active, color, stroke)
            BottomTab.MORE -> drawMoreIcon(u, active, color, stroke)
        }
    }
}

private fun DrawScope.drawHomeIcon(u: Float, active: Boolean, color: Color, stroke: Stroke) {
    val path = Path().apply {
        moveTo(3.8f * u, 10.5f * u)
        lineTo(12f * u, 3.8f * u)
        lineTo(20.2f * u, 10.5f * u)
        lineTo(20.2f * u, 19f * u)
        quadraticTo(20.2f * u, 20.6f * u, 18.6f * u, 20.6f * u)
        lineTo(15f * u, 20.6f * u)
        lineTo(15f * u, 15.2f * u)
        quadraticTo(15f * u, 14.2f * u, 14f * u, 14.2f * u)
        lineTo(10f * u, 14.2f * u)
        quadraticTo(9f * u, 14.2f * u, 9f * u, 15.2f * u)
        lineTo(9f * u, 20.6f * u)
        lineTo(5.4f * u, 20.6f * u)
        quadraticTo(3.8f * u, 20.6f * u, 3.8f * u, 19f * u)
        close()
    }
    if (active) {
        drawPath(path, color = color)
    } else {
        drawPath(path, color = color, style = stroke)
    }
}

private fun DrawScope.drawActivityIcon(u: Float, active: Boolean, color: Color, stroke: Stroke) {
    val topLeft = Offset(4.5f * u, 3.5f * u)
    val rectSize = Size(15f * u, 17f * u)
    val radius = CornerRadius(3f * u, 3f * u)
    if (active) {
        drawRoundRect(color = color, topLeft = topLeft, size = rectSize, cornerRadius = radius)
        val lineColor = RupiKuColors.White
        val lineWidth = 1.9f * u
        drawLine(lineColor, Offset(8.5f * u, 9f * u), Offset(15.5f * u, 9f * u), lineWidth, StrokeCap.Round)
        drawLine(lineColor, Offset(8.5f * u, 13f * u), Offset(15.5f * u, 13f * u), lineWidth, StrokeCap.Round)
        drawLine(lineColor, Offset(8.5f * u, 17f * u), Offset(13f * u, 17f * u), lineWidth, StrokeCap.Round)
    } else {
        drawRoundRect(color = color, topLeft = topLeft, size = rectSize, cornerRadius = radius, style = stroke)
        drawLine(color, Offset(8.5f * u, 9f * u), Offset(15.5f * u, 9f * u), stroke.width, StrokeCap.Round)
        drawLine(color, Offset(8.5f * u, 13f * u), Offset(15.5f * u, 13f * u), stroke.width, StrokeCap.Round)
        drawLine(color, Offset(8.5f * u, 17f * u), Offset(13f * u, 17f * u), stroke.width, StrokeCap.Round)
    }
}

private fun DrawScope.drawBudgetIcon(u: Float, active: Boolean, color: Color, stroke: Stroke) {
    val radius = 8.5f * u
    val topLeft = Offset(12f * u - radius, 12f * u - radius)
    val arcSize = Size(radius * 2f, radius * 2f)
    if (active) {
        drawArc(
            color = color,
            startAngle = 0f,
            sweepAngle = 270f,
            useCenter = true,
            topLeft = topLeft,
            size = arcSize,
        )
        val wedgeOffset = Offset(1.4f * u, -1.4f * u)
        drawArc(
            color = color.copy(alpha = 0.50f),
            startAngle = -90f,
            sweepAngle = 90f,
            useCenter = true,
            topLeft = topLeft + wedgeOffset,
            size = arcSize,
        )
    } else {
        drawCircle(color = color, radius = radius, center = Offset(12f * u, 12f * u), style = stroke)
        drawLine(color, Offset(12f * u, 3.5f * u), Offset(12f * u, 12f * u), stroke.width, StrokeCap.Round)
        drawLine(color, Offset(12f * u, 12f * u), Offset(20.5f * u, 12f * u), stroke.width, StrokeCap.Round)
    }
}

private fun DrawScope.drawMoreIcon(u: Float, active: Boolean, color: Color, stroke: Stroke) {
    val tileSize = Size(6.6f * u, 6.6f * u)
    val radius = CornerRadius(2f * u, 2f * u)
    val origins = arrayOf(
        Offset(4f * u, 4f * u),
        Offset(13.4f * u, 4f * u),
        Offset(4f * u, 13.4f * u),
        Offset(13.4f * u, 13.4f * u),
    )
    for (origin in origins) {
        if (active) {
            drawRoundRect(color = color, topLeft = origin, size = tileSize, cornerRadius = radius)
        } else {
            drawRoundRect(color = color, topLeft = origin, size = tileSize, cornerRadius = radius, style = stroke)
        }
    }
}
