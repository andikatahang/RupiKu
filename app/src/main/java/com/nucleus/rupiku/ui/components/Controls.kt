package com.nucleus.rupiku.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.max
import kotlin.math.min
import com.nucleus.rupiku.domain.Category
import com.nucleus.rupiku.domain.budget.BudgetStatus
import com.nucleus.rupiku.ui.theme.RupiKuColors
import com.nucleus.rupiku.ui.theme.RupiKuText
import com.nucleus.rupiku.ui.theme.RupiKuTokens

@Composable
fun SegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    dark: Boolean = false,
    icons: List<ImageVector>? = null,
    height: Dp = 40.dp,
    outerRadius: Dp = RupiKuTokens.Radius.Xl,
    innerRadius: Dp = 20.dp,
    fillWidth: Boolean = true,
) {
    if (options.isEmpty()) return
    val safeIndex = selectedIndex.coerceIn(0, options.lastIndex)
    val indicatorColor = if (dark) RupiKuColors.White else RupiKuColors.Ink

    BoxWithConstraints(
        modifier
            .then(if (fillWidth) Modifier.fillMaxWidth() else Modifier)
            .height(height)
            .clip(RoundedCornerShape(outerRadius))
            .background(if (dark) RupiKuColors.Ink.copy(alpha = 0.55f) else RupiKuColors.Segment)
            .padding(4.dp),
    ) {
        val segmentWidth = maxWidth / options.size
        val indicatorOffset by animateDpAsState(
            targetValue = segmentWidth * safeIndex,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = Spring.StiffnessMedium,
            ),
            label = "segment_indicator_offset",
        )
        Box(
            Modifier
                .offset(x = indicatorOffset)
                .width(segmentWidth)
                .fillMaxHeight()
                .clip(RoundedCornerShape(innerRadius))
                .background(indicatorColor),
        )
        Row(Modifier.fillMaxSize().selectableGroup()) {
            options.forEachIndexed { index, label ->
                val selected = index == safeIndex
                val targetContent = when {
                    selected && dark -> RupiKuColors.Ink
                    selected -> RupiKuColors.White
                    dark -> RupiKuColors.White.copy(alpha = 0.75f)
                    else -> RupiKuColors.Secondary
                }
                val content by animateColorAsState(
                    targetValue = targetContent,
                    label = "segment_content_color_$index",
                )
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(innerRadius))
                        .selectable(selected = selected, role = Role.Tab, onClick = { onSelect(index) }),
                    contentAlignment = Alignment.Center,
                ) {
                    val icon = icons?.getOrNull(index)
                    if (icon != null) {
                        Icon(icon, contentDescription = label, tint = content, modifier = Modifier.size(22.dp))
                    } else {
                        Text(label, style = if (selected) RupiKuText.LabelStrong14 else RupiKuText.Label14, color = content)
                    }
                }
            }
        }
    }
}

/** Visual toggle 48×28. Klik ditangani baris pembungkusnya ([ToggleRow]) supaya area sentuhnya luas. */
@Composable
fun RupiKuToggle(checked: Boolean, modifier: Modifier = Modifier) {
    val knob by animateDpAsState(if (checked) 22.dp else 2.dp, label = "toggle")
    Box(
        modifier
            .size(RupiKuTokens.Size.ToggleWidth, RupiKuTokens.Size.ToggleHeight)
            .clip(CircleShape)
            .background(if (checked) RupiKuColors.Ink else RupiKuColors.Disabled),
    ) {
        Box(
            Modifier
                .offset(x = knob, y = 2.dp)
                .size(24.dp)
                .clip(CircleShape)
                .background(if (checked) RupiKuColors.White else RupiKuColors.ToggleKnobOff),
        )
    }
}

@Composable
fun RupiKuRadio(selected: Boolean, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val base = modifier.size(RupiKuTokens.Size.Checkbox).clip(CircleShape)
    if (selected) {
        Box(base.background(if (enabled) RupiKuColors.Ink else RupiKuColors.Disabled), contentAlignment = Alignment.Center) {
            Box(Modifier.size(8.dp).clip(CircleShape).background(RupiKuColors.White))
        }
    } else {
        Box(base.border(1.5.dp, RupiKuColors.RadioRing, CircleShape))
    }
}

@Composable
fun ToggleRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    leading: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier
            .fillMaxWidth()
            .height(if (subtitle == null) RupiKuTokens.Size.RowSingle else RupiKuTokens.Size.RowDouble)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Md),
    ) {
        leading?.invoke()
        Column(Modifier.weight(1f)) {
            Text(title, style = RupiKuText.Body15, color = RupiKuColors.Ink)
            if (subtitle != null) Text(subtitle, style = RupiKuText.Caption13, color = RupiKuColors.Secondary)
        }
        RupiKuToggle(checked)
    }
}

@Composable
fun CategoryIcon(category: Category, modifier: Modifier = Modifier, size: Dp = RupiKuTokens.Size.ListIcon) {
    Image(painterResource(category.iconRes), contentDescription = null, modifier = modifier.size(size))
}

@Composable
fun IconCircle(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    size: Dp = RupiKuTokens.Size.ListIcon,
    containerColor: Color = RupiKuColors.IconBg,
    contentColor: Color = RupiKuColors.Ink,
) {
    Box(modifier.size(size).clip(CircleShape).background(containerColor), contentAlignment = Alignment.Center) {
        Icon(icon, contentDescription = null, tint = contentColor, modifier = Modifier.size(20.dp))
    }
}

fun BudgetStatus.color(): Color = when (this) {
    BudgetStatus.SAFE -> RupiKuColors.Safe
    BudgetStatus.WARNING -> RupiKuColors.Warning
    BudgetStatus.OVER -> RupiKuColors.Error
}

@Composable
fun BudgetProgressBar(fraction: Float, color: Color, modifier: Modifier = Modifier, trackColor: Color = RupiKuColors.Segment) {
    val clamped = if (fraction.isNaN()) 0f else fraction.coerceIn(0f, 1f)
    Box(
        modifier
            .fillMaxWidth()
            .height(RupiKuTokens.Size.Progress)
            .clip(RoundedCornerShape(4.dp))
            .background(trackColor),
    ) {
        Box(
            Modifier
                .fillMaxWidth(clamped)
                .fillMaxHeight()
                .clip(RoundedCornerShape(4.dp))
                .background(color),
        )
    }
}

/**
 * Indikator halaman dot-pill dengan efek liquid morph elastis (kapsul memanjang meluncur ke dot target),
 * opsional dilengkapi tombol panah mini ‹ › di kiri-kanan (seragam di Aset & Ringkasan Keuangan).
 */
@Composable
fun MorphDotIndicator(
    count: Int,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    showArrows: Boolean = false,
    onPrev: (() -> Unit)? = null,
    onNext: (() -> Unit)? = null,
    activeColor: Color = RupiKuColors.Ink,
    inactiveColor: Color = RupiKuColors.Disabled,
    dotSize: Dp = 6.dp,
    activeWidth: Dp = 20.dp,
    spacing: Dp = 6.dp,
) {
    if (count <= 1) return
    val safeIndex = selectedIndex.coerceIn(0, count - 1)
    val haptic = LocalHapticFeedback.current

    val leadPos by animateFloatAsState(
        targetValue = safeIndex.toFloat(),
        animationSpec = tween(durationMillis = 190, easing = FastOutSlowInEasing),
        label = "morph_dot_lead",
    )
    val trailPos by animateFloatAsState(
        targetValue = safeIndex.toFloat(),
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 230f),
        label = "morph_dot_trail",
    )

    val totalTrackWidth = dotSize * (count - 1) + activeWidth + spacing * (count - 1)

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Md, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (showArrows) {
            MorphMiniArrowButton(
                icon = Icons.Rounded.ChevronLeft,
                contentDescription = "Sebelumnya",
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    if (onPrev != null) onPrev() else onSelect((safeIndex - 1 + count) % count)
                },
            )
        }

        Box(
            modifier = Modifier
                .width(totalTrackWidth)
                .height(24.dp),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val dotPx = dotSize.toPx()
                val activePx = activeWidth.toPx()
                val gapPx = spacing.toPx()
                val stepPx = dotPx + gapPx
                val extraPx = activePx - dotPx
                val cy = size.height / 2f
                val radius = dotPx / 2f

                val startPos = min(leadPos, trailPos)
                val endPos = max(leadPos, trailPos)
                val midPos = (leadPos + trailPos) / 2f

                // Gambar dot non-aktif yang ikut bergeser halus memberi ruang kapsul morph
                for (i in 0 until count) {
                    val rightWeight = ((i - midPos).coerceIn(-0.5f, 0.5f) + 0.5f)
                    val cx = i * stepPx + rightWeight * extraPx + radius
                    drawCircle(
                        color = inactiveColor,
                        radius = radius,
                        center = Offset(cx, cy),
                    )
                }

                // Gambar kapsul aktif yang memanjang & menyusut elastis saat berpindah indeks
                val pillLeft = (startPos * stepPx).coerceIn(0f, size.width - dotPx)
                val pillRight = (endPos * stepPx + activePx).coerceIn(pillLeft + dotPx, size.width)
                drawRoundRect(
                    color = activeColor,
                    topLeft = Offset(pillLeft, cy - radius),
                    size = Size(width = (pillRight - pillLeft).coerceAtLeast(dotPx), height = dotPx),
                    cornerRadius = CornerRadius(radius, radius),
                )
            }

            // Area sentuh tiap dot tanpa ripple
            Row(
                Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(spacing),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                for (i in 0 until count) {
                    val isCurrent = i == safeIndex
                    val slotW = if (isCurrent) activeWidth else dotSize
                    val interaction = remember(i) { MutableInteractionSource() }
                    Box(
                        Modifier
                            .width(slotW)
                            .fillMaxHeight()
                            .clickable(
                                interactionSource = interaction,
                                indication = null,
                                role = Role.Button,
                                onClickLabel = "Halaman ${i + 1}",
                                onClick = {
                                    if (!isCurrent) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onSelect(i)
                                    }
                                },
                            ),
                    )
                }
            }
        }

        if (showArrows) {
            MorphMiniArrowButton(
                icon = Icons.Rounded.ChevronRight,
                contentDescription = "Berikutnya",
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    if (onNext != null) onNext() else onSelect((safeIndex + 1) % count)
                },
            )
        }
    }
}

@Composable
private fun MorphMiniArrowButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(28.dp)
            .clip(CircleShape)
            .background(RupiKuColors.White)
            .border(1.dp, RupiKuColors.RowDivider, CircleShape)
            .squishyClickable(isCircle = true, onClickLabel = contentDescription, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = RupiKuColors.Secondary,
            modifier = Modifier.size(16.dp),
        )
    }
}

/** Garis langkah dengan animasi morph halus (papan LoginF dan LoginF2). */
@Composable
fun StepIndicator(count: Int, current: Int, modifier: Modifier = Modifier) {
    if (count <= 0) return
    val safeCurrent = current.coerceIn(0, count - 1)
    val leadPos by animateFloatAsState(
        targetValue = safeCurrent.toFloat(),
        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
        label = "step_morph_lead",
    )
    val trailPos by animateFloatAsState(
        targetValue = safeCurrent.toFloat(),
        animationSpec = spring(dampingRatio = 0.74f, stiffness = 240f),
        label = "step_morph_trail",
    )
    val segWidth = 72.dp
    val gap = RupiKuTokens.Space.Md
    val totalWidth = segWidth * count + gap * (count - 1)

    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.width(totalWidth).height(4.dp)) {
            val segPx = segWidth.toPx()
            val gapPx = gap.toPx()
            val stepPx = segPx + gapPx
            val radius = size.height / 2f

            for (i in 0 until count) {
                drawRoundRect(
                    color = RupiKuColors.Disabled,
                    topLeft = Offset(i * stepPx, 0f),
                    size = Size(segPx, size.height),
                    cornerRadius = CornerRadius(radius, radius),
                )
            }

            val left = (min(leadPos, trailPos) * stepPx).coerceIn(0f, size.width - segPx)
            val right = (max(leadPos, trailPos) * stepPx + segPx).coerceIn(left + segPx, size.width)
            drawRoundRect(
                color = RupiKuColors.Ink,
                topLeft = Offset(left, 0f),
                size = Size(right - left, size.height),
                cornerRadius = CornerRadius(radius, radius),
            )
        }
    }
}

/** Kotak pesan bersudut 16 dengan ikon, untuk peringatan dan info. */
@Composable
fun NoticeBox(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = RupiKuColors.Warning,
    icon: ImageVector = Icons.Rounded.Warning,
) {
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(RupiKuTokens.Radius.Lg))
            .background(color.copy(alpha = 0.08f))
            .padding(horizontal = RupiKuTokens.Space.Lg, vertical = RupiKuTokens.Space.Md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Sm),
    ) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
        Text(text, style = RupiKuText.Caption13, color = color)
    }
}
