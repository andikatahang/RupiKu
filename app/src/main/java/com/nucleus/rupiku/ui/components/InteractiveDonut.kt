package com.nucleus.rupiku.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.nucleus.rupiku.ui.theme.RupiKuColors
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

private val RingRadius = 86.dp

/** Ukuran donut per layar; [icon] = ukuran ikon kategori di badge. */
enum class DonutStyle(val size: Dp, val stroke: Dp, val activeStroke: Dp, val badge: Dp, val icon: Dp) {
    Summary(size = 232.dp, stroke = 16.dp, activeStroke = 23.dp, badge = 34.dp, icon = 20.dp),
    Report(size = 236.dp, stroke = 17.dp, activeStroke = 24.dp, badge = 36.dp, icon = 21.dp),
}

/**
 * Donut yang irisan dan badge ikonnya bisa diketuk, dipakai Ringkasan Keuangan dan Laporan.
 * Mengetuk bagian tengah membatalkan pilihan. Animasi muncul diulang setiap [revealKey] berganti.
 */
@Composable
fun <T : DonutSlice> InteractiveDonut(
    slices: List<T>,
    selectedKey: String?,
    revealKey: Any,
    style: DonutStyle,
    badgeDescription: (T) -> String,
    onSelectSlice: (String?) -> Unit,
    modifier: Modifier = Modifier,
    center: @Composable () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    var revealed by remember(revealKey) { mutableStateOf(false) }
    LaunchedEffect(revealKey) { revealed = true }
    val sweepFactor by animateFloatAsState(
        targetValue = if (revealed) 1f else 0f,
        animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing),
        label = "donut_sweep",
    )

    val ringRadiusPx = with(density) { RingRadius.toPx() }
    val geometry = remember(slices) { DonutGeometry(slices) }
    val arcs = geometry.arcs

    val visuals = arcs.map { arc ->
        val isActive = selectedKey == arc.slice.key
        val dimmed = selectedKey != null && !isActive
        val strokeDp by animateDpAsState(
            targetValue = if (isActive) style.activeStroke else style.stroke,
            animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
            label = "slice_stroke_${arc.slice.key}",
        )
        val scaleFactor by animateFloatAsState(
            targetValue = if (isActive) 1.045f else 1f,
            animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
            label = "slice_scale_${arc.slice.key}",
        )
        val alpha by animateFloatAsState(
            targetValue = if (dimmed) 0.28f else 1f,
            animationSpec = tween(240),
            label = "slice_alpha_${arc.slice.key}",
        )
        val badgeOffsetDp by animateDpAsState(
            targetValue = if (isActive) 5.dp else 0.dp,
            animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
            label = "badge_offset_${arc.slice.key}",
        )
        val badgeScale by animateFloatAsState(
            targetValue = when {
                isActive -> 1.16f
                dimmed -> 0.92f
                else -> 1f
            },
            animationSpec = spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMediumLow),
            label = "badge_scale_${arc.slice.key}",
        )
        val badgeBorder by animateColorAsState(
            targetValue = if (isActive) arc.slice.color else RupiKuColors.TileBorder,
            animationSpec = tween(220),
            label = "badge_border_${arc.slice.key}",
        )
        SliceVisual(strokeDp, scaleFactor, alpha, badgeOffsetDp, badgeScale, badgeBorder)
    }

    Box(modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Box(Modifier.size(style.size), contentAlignment = Alignment.Center) {
            Canvas(
                Modifier
                    .size(style.size)
                    .pointerInput(geometry, selectedKey == null) {
                        detectTapGestures { tap ->
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            val dx = tap.x - cx
                            val dy = tap.y - cy
                            val dist = hypot(dx, dy)
                            val hitMin = ringRadiusPx - 28.dp.toPx()
                            val hitMax = ringRadiusPx + 28.dp.toPx()
                            if (dist in hitMin..hitMax && arcs.isNotEmpty()) {
                                val hit = geometry.sliceAt(Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat())
                                if (hit != null) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelectSlice(hit.key)
                                }
                            } else if (dist < hitMin && selectedKey != null) {
                                onSelectSlice(null)
                            }
                        }
                    },
            ) {
                val diameter = ringRadiusPx * 2f
                val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
                if (arcs.isEmpty()) {
                    drawArc(
                        color = RupiKuColors.Segment,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = Size(diameter, diameter),
                        style = Stroke(style.stroke.toPx()),
                    )
                } else {
                    arcs.forEachIndexed { index, arc ->
                        val vis = visuals[index]
                        scale(scale = vis.scaleFactor, pivot = Offset(size.width / 2f, size.height / 2f)) {
                            drawArc(
                                color = arc.slice.color.copy(alpha = vis.alpha),
                                startAngle = arc.start,
                                sweepAngle = arc.sweep * sweepFactor,
                                useCenter = false,
                                topLeft = topLeft,
                                size = Size(diameter, diameter),
                                style = Stroke(width = vis.strokeDp.toPx(), cap = StrokeCap.Butt),
                            )
                        }
                    }
                }
            }

            center()

            // Badge ikon lingkaran putih pada titik tengah tiap irisan
            arcs.forEachIndexed { index, arc ->
                val vis = visuals[index]
                val isActive = selectedKey == arc.slice.key
                val rad = (arc.middle.toDouble() * PI) / 180.0
                val radiusPx = ringRadiusPx + with(density) { vis.badgeOffsetDp.toPx() }
                val offsetX = (cos(rad) * radiusPx).roundToInt()
                val offsetY = (sin(rad) * radiusPx).roundToInt()
                val interaction = remember(arc.slice.key) { MutableInteractionSource() }

                Box(
                    Modifier
                        .offset { IntOffset(offsetX, offsetY) }
                        .zIndex(if (isActive) 2f else 1f)
                        .graphicsLayer {
                            scaleX = vis.badgeScale * sweepFactor.coerceIn(0.4f, 1f)
                            scaleY = vis.badgeScale * sweepFactor.coerceIn(0.4f, 1f)
                            alpha = if (selectedKey != null && !isActive) 0.50f else 1f
                        }
                        .size(style.badge)
                        .shadow(
                            elevation = if (isActive) 8.dp else 3.dp,
                            shape = CircleShape,
                            ambientColor = RupiKuColors.InkStatic.copy(alpha = 0.14f),
                            spotColor = RupiKuColors.InkStatic.copy(alpha = 0.14f),
                        )
                        .clip(CircleShape)
                        .background(RupiKuColors.White)
                        .border(if (isActive) 2.dp else 1.5.dp, vis.badgeBorder, CircleShape)
                        .semantics { contentDescription = badgeDescription(arc.slice) }
                        .clickable(
                            interactionSource = interaction,
                            indication = null,
                            role = Role.Button,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectSlice(arc.slice.key)
                            },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    DonutSliceIcon(arc.slice, style.icon)
                }
            }
        }
    }
}

@Composable
fun DonutSliceIcon(slice: DonutSlice, size: Dp = DonutStyle.Report.icon) {
    when (val icon = slice.icon) {
        is DonutIcon.OfCategory -> CategoryIcon(icon.category, size = size)
        is DonutIcon.OfAsset -> Icon(icon.source.icon, contentDescription = null, tint = slice.color, modifier = Modifier.size(size - 3.dp))
        is DonutIcon.Arrow -> Box(
            Modifier.size(22.dp).clip(CircleShape).background(slice.color),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon.icon, contentDescription = null, tint = RupiKuColors.WhiteStatic, modifier = Modifier.size(14.dp))
        }
    }
}

private data class SliceVisual(
    val strokeDp: Dp,
    val scaleFactor: Float,
    val alpha: Float,
    val badgeOffsetDp: Dp,
    val badgeScale: Float,
    val badgeBorder: Color,
)
