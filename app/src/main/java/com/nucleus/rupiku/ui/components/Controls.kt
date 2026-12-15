package com.nucleus.rupiku.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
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
    height: Dp = RupiKuTokens.Size.Control,
    outerRadius: Dp = RupiKuTokens.Radius.Md,
    innerRadius: Dp = RupiKuTokens.Radius.Sm,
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
        Box(Modifier.offset(x = knob, y = 2.dp).size(24.dp).clip(CircleShape).background(RupiKuColors.White))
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
) {
    Row(
        modifier
            .fillMaxWidth()
            .height(if (subtitle == null) RupiKuTokens.Size.RowSingle else RupiKuTokens.Size.RowDouble)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Md),
    ) {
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

/** Garis langkah 72×4 (papan LoginF dan LoginF2). */
@Composable
fun StepIndicator(count: Int, current: Int, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Md, Alignment.CenterHorizontally)) {
        repeat(count) { index ->
            Box(
                Modifier
                    .width(72.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(if (index == current) RupiKuColors.Ink else RupiKuColors.Disabled),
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
