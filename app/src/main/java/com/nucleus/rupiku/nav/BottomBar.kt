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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.nucleus.rupiku.ui.theme.RupiKuColors
import com.nucleus.rupiku.ui.theme.RupiKuText
import com.nucleus.rupiku.ui.theme.RupiKuTokens
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

/** Empat tab utama RupiKu dengan ikon duotone glassmorphism. */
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

@Composable
fun RupiKuBottomBar(
    current: BottomTab,
    onSelect: (BottomTab) -> Unit,
    onAdd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val latestOnSelect by rememberUpdatedState(onSelect)
    val latestCurrent by rememberUpdatedState(current)

    val barShape = RoundedCornerShape(RupiKuTokens.Radius.Xl)
    val pillShape = RoundedCornerShape(RupiKuTokens.Radius.Lg)
    val barBrush = Brush.verticalGradient(listOf(RupiKuColors.NavBarTop, RupiKuColors.NavBarBottom))
    val barBorderBrush = Brush.verticalGradient(listOf(RupiKuColors.NavBarBorderTop, RupiKuColors.NavBarBorderBottom))
    val pillBackground = Brush.linearGradient(listOf(RupiKuColors.NavPillTop, RupiKuColors.NavPillBottom))
    val pillBorder = Brush.verticalGradient(listOf(RupiKuColors.NavPillBorder, RupiKuColors.BlueLight.copy(alpha = 0.22f)))
    val fabBrush = Brush.linearGradient(
        colors = listOf(RupiKuColors.BlueDark.copy(alpha = 0.94f), RupiKuColors.BlueLight.copy(alpha = 0.88f)),
    )
    val fabBorderBrush = Brush.linearGradient(
        colors = listOf(Color.White.copy(alpha = 0.65f), RupiKuColors.GlowLight.copy(alpha = 0.32f)),
    )

    var isDragging by remember { mutableStateOf(false) }
    var dragOverCenter by remember { mutableStateOf(false) }
    var initializedWidthPx by remember { mutableFloatStateOf(0f) }
    val pillCenterAnim = remember { Animatable(0f) }

    val pillScale by animateFloatAsState(
        targetValue = if (isDragging) 1.07f else 1f,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMedium),
        label = "nav_pill_scale",
    )
    val fabOffsetY by animateDpAsState(
        targetValue = if (dragOverCenter) (-18).dp else (-14).dp,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMedium),
        label = "nav_fab_lift",
    )
    val fabScale by animateFloatAsState(
        targetValue = if (dragOverCenter) 0.93f else 1f,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMedium),
        label = "nav_fab_scale",
    )

    Box(
        modifier
            .navigationBarsPadding()
            .padding(start = RupiKuTokens.Space.Lg, end = RupiKuTokens.Space.Lg, bottom = RupiKuTokens.Space.Md)
            .fillMaxWidth()
            .height(RupiKuTokens.Size.NavBar),
        contentAlignment = Alignment.Center,
    ) {
        BoxWithConstraints(
            Modifier
                .fillMaxWidth()
                .height(RupiKuTokens.Size.NavBar)
                .shadow(
                    elevation = 22.dp,
                    shape = barShape,
                    ambientColor = RupiKuColors.BlueDark.copy(alpha = 0.16f),
                    spotColor = RupiKuColors.BlueDark.copy(alpha = 0.18f),
                )
                .clip(barShape)
                .background(barBrush)
                .border(1.dp, barBorderBrush, barShape)
                .drawWithContent {
                    drawContent()
                    drawLine(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = 0.85f),
                                Color.Transparent,
                            ),
                        ),
                        start = Offset(size.width * 0.08f, 1.dp.toPx()),
                        end = Offset(size.width * 0.92f, 1.dp.toPx()),
                        strokeWidth = 1.dp.toPx(),
                    )
                }
                .padding(horizontal = RupiKuTokens.Space.Sm),
        ) {
            val innerWidthPx = with(density) { maxWidth.toPx() }
            val fabGapPx = with(density) { RupiKuTokens.Size.Fab.toPx() }
            val slotWidthPx = ((innerWidthPx - fabGapPx) / BottomTab.entries.size).coerceAtLeast(1f)
            val pillWidthDp = (with(density) { slotWidthPx.toDp() } - 4.dp).coerceIn(48.dp, 68.dp)
            val pillWidthPx = with(density) { pillWidthDp.toPx() }
            val centerThresholdPx = with(density) { 42.dp.toPx() }

            fun slotCenterPx(index: Int): Float = if (index < 2) {
                slotWidthPx * index + slotWidthPx / 2f
            } else {
                slotWidthPx * index + fabGapPx + slotWidthPx / 2f
            }

            fun nearestTabFor(xPx: Float): BottomTab =
                BottomTab.entries.minBy { tab -> abs(xPx - slotCenterPx(tab.ordinal)) }

            val targetCenterPx = slotCenterPx(current.ordinal)

            LaunchedEffect(current, isDragging, innerWidthPx) {
                if (!isDragging && innerWidthPx > 0f) {
                    if (initializedWidthPx != innerWidthPx) {
                        initializedWidthPx = innerWidthPx
                        pillCenterAnim.snapTo(targetCenterPx)
                    } else {
                        pillCenterAnim.animateTo(
                            targetValue = targetCenterPx,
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
                        val minCenter = slotCenterPx(0)
                        val maxCenter = slotCenterPx(BottomTab.entries.lastIndex)
                        val midBar = innerWidthPx / 2f
                        var pointerX = 0f
                        var lastSelected = latestCurrent
                        detectHorizontalDragGestures(
                            onDragStart = { startOffset ->
                                isDragging = true
                                pointerX = startOffset.x.coerceIn(minCenter, maxCenter)
                                lastSelected = latestCurrent
                                dragOverCenter = abs(pointerX - midBar) < centerThresholdPx
                                scope.launch { pillCenterAnim.snapTo(pointerX) }
                                val target = nearestTabFor(pointerX)
                                if (target != lastSelected) {
                                    lastSelected = target
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    latestOnSelect(target)
                                }
                            },
                            onHorizontalDrag = { change, dragAmount ->
                                change.consume()
                                pointerX = (pointerX + dragAmount).coerceIn(minCenter, maxCenter)
                                dragOverCenter = abs(pointerX - midBar) < centerThresholdPx
                                scope.launch { pillCenterAnim.snapTo(pointerX) }
                                val target = nearestTabFor(pointerX)
                                if (target != lastSelected) {
                                    lastSelected = target
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    latestOnSelect(target)
                                }
                            },
                            onDragEnd = {
                                isDragging = false
                                dragOverCenter = false
                            },
                            onDragCancel = {
                                isDragging = false
                                dragOverCenter = false
                            },
                        )
                    },
            ) {
                // Single shared liquid frosted glass pill that glides on both tap and drag
                Box(
                    Modifier
                        .align(Alignment.CenterStart)
                        .offset { IntOffset((pillCenterAnim.value - pillWidthPx / 2f).roundToInt(), 0) }
                        .width(pillWidthDp)
                        .fillMaxHeight()
                        .padding(vertical = 8.dp)
                        .graphicsLayer {
                            scaleX = pillScale
                            scaleY = pillScale
                        }
                        .shadow(
                            elevation = if (isDragging) 10.dp else 3.dp,
                            shape = pillShape,
                            ambientColor = RupiKuColors.BlueLight.copy(alpha = 0.24f),
                            spotColor = RupiKuColors.BlueLight.copy(alpha = 0.24f),
                        )
                        .clip(pillShape)
                        .background(pillBackground)
                        .border(1.dp, pillBorder, pillShape),
                )

                Row(
                    Modifier
                        .fillMaxSize()
                        .selectableGroup(),
                    horizontalArrangement = Arrangement.SpaceAround,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BottomTab.entries.forEachIndexed { index, tab ->
                        if (index == 2) Spacer(Modifier.width(RupiKuTokens.Size.Fab))
                        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                            TabItem(tab, selected = tab == current) { onSelect(tab) }
                        }
                    }
                }
            }
        }

        Box(
            Modifier
                .offset(y = fabOffsetY)
                .size(RupiKuTokens.Size.Fab)
                .graphicsLayer {
                    scaleX = fabScale
                    scaleY = fabScale
                }
                .shadow(
                    elevation = 16.dp,
                    shape = CircleShape,
                    ambientColor = RupiKuColors.BlueDark.copy(alpha = 0.30f),
                    spotColor = RupiKuColors.BlueDark.copy(alpha = 0.30f),
                )
                .clip(CircleShape)
                .background(fabBrush)
                .border(1.5.dp, fabBorderBrush, CircleShape)
                .drawWithContent {
                    drawContent()
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color.White.copy(alpha = 0.24f), Color.Transparent),
                            center = Offset(size.width * 0.32f, size.height * 0.24f),
                            radius = size.minDimension * 0.55f,
                        ),
                    )
                }
                .semantics { contentDescription = "Catat transaksi" }
                .clickable(role = Role.Button, onClickLabel = "Catat transaksi", onClick = onAdd),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.size(24.dp)) {
                val u = size.minDimension / 24f
                val strokeWidth = 2.2f * u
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
private fun TabItem(tab: BottomTab, selected: Boolean, onClick: () -> Unit) {
    val activeProgress by animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMedium),
        label = "nav_tab_active",
    )
    val labelColor by animateColorAsState(
        targetValue = if (selected) RupiKuColors.Ink else RupiKuColors.NavInactive,
        animationSpec = tween(180),
        label = "nav_tab_label_color",
    )

    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(RupiKuTokens.Radius.Lg))
            .selectable(selected = selected, role = Role.Tab, onClick = onClick)
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        GlassTabIcon(tab = tab, activeProgress = activeProgress.coerceIn(0f, 1f), modifier = Modifier.size(22.dp))
        Text(
            tab.label,
            style = RupiKuText.Small12.copy(fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium),
            color = labelColor,
            maxLines = 1,
        )
    }
}

/** Ikon duotone glassmorphism: isi kaca transparan bergradasi + garis bulat tegas. */
@Composable
private fun GlassTabIcon(tab: BottomTab, activeProgress: Float, modifier: Modifier = Modifier) {
    val strokeColor = lerp(RupiKuColors.NavInactive, RupiKuColors.Ink, activeProgress)
    val fillTop = lerp(RupiKuColors.NavIconGlassInactive, RupiKuColors.GlowLight.copy(alpha = 0.45f), activeProgress)
    val fillBottom = lerp(RupiKuColors.NavIconGlassInactive, RupiKuColors.NavIconGlassActive, activeProgress)
    val strokeWidthRatio = INACTIVE_STROKE + (ACTIVE_STROKE - INACTIVE_STROKE) * activeProgress

    Canvas(modifier) {
        val u = size.minDimension / 24f
        val stroke = Stroke(width = strokeWidthRatio * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val glassBrush = Brush.linearGradient(
            colors = listOf(fillTop, fillBottom),
            start = Offset(0f, 0f),
            end = Offset(size.width, size.height),
        )
        when (tab) {
            BottomTab.HOME -> drawHomeGlass(u, glassBrush, strokeColor, stroke)
            BottomTab.ACTIVITY -> drawActivityGlass(u, glassBrush, strokeColor, stroke)
            BottomTab.BUDGET -> drawBudgetGlass(u, glassBrush, strokeColor, stroke)
            BottomTab.MORE -> drawMoreGlass(u, glassBrush, strokeColor, stroke)
        }
    }
}

private fun DrawScope.drawHomeGlass(u: Float, glassBrush: Brush, strokeColor: Color, stroke: Stroke) {
    val path = Path().apply {
        moveTo(4f * u, 10.5f * u)
        lineTo(12f * u, 4f * u)
        lineTo(20f * u, 10.5f * u)
        lineTo(20f * u, 19f * u)
        quadraticTo(20f * u, 20.5f * u, 18.5f * u, 20.5f * u)
        lineTo(15f * u, 20.5f * u)
        lineTo(15f * u, 15f * u)
        quadraticTo(15f * u, 14f * u, 14f * u, 14f * u)
        lineTo(10f * u, 14f * u)
        quadraticTo(9f * u, 14f * u, 9f * u, 15f * u)
        lineTo(9f * u, 20.5f * u)
        lineTo(5.5f * u, 20.5f * u)
        quadraticTo(4f * u, 20.5f * u, 4f * u, 19f * u)
        close()
    }
    drawPath(path, brush = glassBrush)
    drawPath(path, color = strokeColor, style = stroke)
}

private fun DrawScope.drawActivityGlass(u: Float, glassBrush: Brush, strokeColor: Color, stroke: Stroke) {
    val topLeft = Offset(4.5f * u, 3.5f * u)
    val rectSize = Size(15f * u, 17f * u)
    val radius = CornerRadius(3f * u, 3f * u)
    drawRoundRect(brush = glassBrush, topLeft = topLeft, size = rectSize, cornerRadius = radius)
    drawRoundRect(color = strokeColor, topLeft = topLeft, size = rectSize, cornerRadius = radius, style = stroke)
    drawLine(strokeColor, Offset(8.5f * u, 9f * u), Offset(15.5f * u, 9f * u), stroke.width, StrokeCap.Round)
    drawLine(strokeColor, Offset(8.5f * u, 13f * u), Offset(15.5f * u, 13f * u), stroke.width, StrokeCap.Round)
    drawLine(strokeColor, Offset(8.5f * u, 17f * u), Offset(13f * u, 17f * u), stroke.width, StrokeCap.Round)
}

private fun DrawScope.drawBudgetGlass(u: Float, glassBrush: Brush, strokeColor: Color, stroke: Stroke) {
    val topLeft = Offset(5f * u, 3.5f * u)
    val rectSize = Size(14f * u, 17f * u)
    val radius = CornerRadius(3f * u, 3f * u)
    drawRoundRect(brush = glassBrush, topLeft = topLeft, size = rectSize, cornerRadius = radius)
    drawRoundRect(color = strokeColor, topLeft = topLeft, size = rectSize, cornerRadius = radius, style = stroke)
    drawLine(strokeColor, Offset(8.5f * u, 7.5f * u), Offset(15.5f * u, 7.5f * u), stroke.width, StrokeCap.Round)
    val dotRadius = 1.15f * u
    val xs = floatArrayOf(9f, 12f, 15f)
    val ys = floatArrayOf(12f, 16f)
    for (y in ys) {
        for (x in xs) {
            drawCircle(color = strokeColor, radius = dotRadius, center = Offset(x * u, y * u))
        }
    }
}

private fun DrawScope.drawMoreGlass(u: Float, glassBrush: Brush, strokeColor: Color, stroke: Stroke) {
    val tileSize = Size(6.5f * u, 6.5f * u)
    val radius = CornerRadius(2f * u, 2f * u)
    val origins = arrayOf(
        Offset(4f * u, 4f * u),
        Offset(13.5f * u, 4f * u),
        Offset(4f * u, 13.5f * u),
        Offset(13.5f * u, 13.5f * u),
    )
    for (origin in origins) {
        drawRoundRect(brush = glassBrush, topLeft = origin, size = tileSize, cornerRadius = radius)
        drawRoundRect(color = strokeColor, topLeft = origin, size = tileSize, cornerRadius = radius, style = stroke)
    }
}

private const val ACTIVE_STROKE = 2.1f
private const val INACTIVE_STROKE = 1.65f
