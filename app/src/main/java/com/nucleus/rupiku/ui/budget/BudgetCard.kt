package com.nucleus.rupiku.ui.budget

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nucleus.rupiku.domain.IndoDate
import com.nucleus.rupiku.domain.formatPercent
import com.nucleus.rupiku.domain.toRupiah
import com.nucleus.rupiku.ui.components.CategoryIcon
import com.nucleus.rupiku.ui.components.color
import com.nucleus.rupiku.ui.components.tiltLiftCard
import com.nucleus.rupiku.ui.model.AssetUi
import com.nucleus.rupiku.ui.model.BudgetUi
import com.nucleus.rupiku.ui.model.labelOf
import com.nucleus.rupiku.ui.theme.RupiKuColors
import com.nucleus.rupiku.ui.theme.RupiKuText
import com.nucleus.rupiku.ui.theme.RupiKuTokens

private val BudgetCardShape = RoundedCornerShape(RupiKuTokens.Radius.Xl)

/** Kartu ringkasan satu bajet bergaya Compact Mini Ring (papan BudgetF dan BajetSelesaiF). */
@Composable
fun BudgetCard(
    budget: BudgetUi,
    assets: List<AssetUi>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val statusColor = if (budget.finished) RupiKuColors.Secondary else budget.status.color()
    val remaining = budget.remaining
    val isOver = !budget.finished && remaining < 0L
    val remainingAmountText = if (remaining >= 0L) remaining.toRupiah() else "-${(-remaining).toRupiah()}"
    val remainingCaption = when {
        budget.finished -> "selesai"
        remaining >= 0L -> "sisa"
        else -> "lebih"
    }
    val footerLeft = when {
        budget.finished -> "Selesai ${IndoDate.short(budget.end)}"
        budget.dailyMode && remaining > 0L -> "Jatah ${budget.dailyAllowance.toRupiah()}/hari"
        else -> budget.status.label
    }
    val footerRight = if (budget.finished) {
        budget.period.label
    } else {
        val sourceLabel = budget.source?.let(assets::labelOf)?.replace(" · ", " ")
        listOfNotNull(sourceLabel, "${budget.daysLeft} hari lagi").joinToString(" · ")
    }

    val interactionSource = remember { MutableInteractionSource() }
    Column(
        modifier
            .fillMaxWidth()
            .tiltLiftCard(interactionSource = interactionSource, selected = false, shape = BudgetCardShape)
            .clip(BudgetCardShape)
            .background(RupiKuColors.White)
            .border(1.dp, RupiKuColors.Line, BudgetCardShape)
            .clickable(interactionSource = interactionSource, indication = null, role = Role.Button, onClick = onClick)
            .padding(horizontal = RupiKuTokens.Space.Lg, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Md),
        ) {
            MiniBudgetRing(
                fraction = (budget.percent / 100.0).toFloat(),
                color = statusColor,
            ) {
                CategoryIcon(budget.category, size = 28.dp)
            }

            Column(
                Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        budget.name,
                        style = RupiKuText.Title16,
                        color = RupiKuColors.Ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Text(
                        "· ${formatPercent(budget.percent)}",
                        style = RupiKuText.Small12.copy(fontWeight = FontWeight.SemiBold),
                        color = statusColor,
                        maxLines = 1,
                    )
                }
                Text(
                    "${budget.used.toRupiah()} dari ${budget.limit.toRupiah()}",
                    style = RupiKuText.Small12,
                    color = RupiKuColors.Secondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    remainingAmountText,
                    style = RupiKuText.LabelStrong14,
                    color = if (isOver) RupiKuColors.Error else RupiKuColors.Ink,
                    maxLines = 1,
                )
                Text(
                    remainingCaption,
                    style = RupiKuText.Small12,
                    color = RupiKuColors.Secondary,
                    maxLines = 1,
                )
            }
        }

        Box(Modifier.fillMaxWidth().height(1.dp).background(RupiKuColors.RowDivider))

        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                footerLeft,
                style = RupiKuText.Small12.copy(
                    fontWeight = if (budget.finished) FontWeight.Normal else FontWeight.SemiBold,
                ),
                color = statusColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(end = RupiKuTokens.Space.Sm),
            )
            Text(
                footerRight,
                style = RupiKuText.Small12,
                color = RupiKuColors.Secondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun MiniBudgetRing(
    fraction: Float,
    color: Color,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val target = if (fraction.isNaN()) 0f else fraction.coerceIn(0f, 1f)
    val animated by animateFloatAsState(
        targetValue = target,
        animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
        label = "budget_mini_ring",
    )
    Box(modifier.size(48.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val strokePx = 3.5.dp.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(size.width - strokePx, size.height - strokePx)
            drawArc(
                color = RupiKuColors.Segment,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx),
            )
            if (animated > 0f) {
                drawArc(
                    color = color,
                    startAngle = -90f,
                    sweepAngle = 360f * animated,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round),
                )
            }
        }
        content()
    }
}
