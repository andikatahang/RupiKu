package com.nucleus.rupiku.ui.budget

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nucleus.rupiku.domain.formatPercent
import com.nucleus.rupiku.domain.toRupiah
import com.nucleus.rupiku.ui.components.CategoryIcon
import com.nucleus.rupiku.ui.components.color
import com.nucleus.rupiku.ui.components.tiltLiftCard
import com.nucleus.rupiku.ui.model.BudgetUi
import com.nucleus.rupiku.ui.theme.RupiKuColors
import com.nucleus.rupiku.ui.theme.RupiKuText
import com.nucleus.rupiku.ui.theme.RupiKuTokens

private val BudgetCardShape = RoundedCornerShape(22.dp)

/** Kartu ringkasan satu bajet bergaya clean tanpa border luar dan tanpa sumber dana. */
@Composable
fun BudgetCard(
    budget: BudgetUi,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val statusColor = budget.status.color()
    val remaining = budget.remaining
    val isOver = remaining < 0L
    val remainingAmountText = if (remaining >= 0L) remaining.toRupiah() else "-${(-remaining).toRupiah()}"
    val remainingCaption = if (remaining >= 0L) "sisa" else "lebih"
    val footerLeft = if (budget.dailyMode && remaining > 0L) {
        "Jatah ${budget.dailyAllowance.toRupiah()}/hari"
    } else {
        budget.status.label
    }
    val footerRight = "Reset ${budget.daysLeft} hari lagi"

    val targetFraction = (budget.percent / 100.0).toFloat().let { if (it.isNaN()) 0f else it.coerceIn(0f, 1f) }
    val progress by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
        label = "budget_bar_progress",
    )

    val interactionSource = remember { MutableInteractionSource() }
    Column(
        modifier
            .fillMaxWidth()
            .tiltLiftCard(interactionSource = interactionSource, selected = false, shape = BudgetCardShape)
            .clip(BudgetCardShape)
            .background(RupiKuColors.Note)
            .clickable(interactionSource = interactionSource, indication = null, role = Role.Button, onClick = onClick)
            .padding(horizontal = RupiKuTokens.Space.Lg, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Md),
        ) {
            CategoryIcon(budget.category, size = 38.dp)

            Column(
                Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        budget.name,
                        style = RupiKuText.Body15.copy(fontWeight = FontWeight.Bold),
                        color = RupiKuColors.Ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Text(
                        formatPercent(budget.percent),
                        style = RupiKuText.Small12.copy(fontWeight = FontWeight.Bold),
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
                    style = RupiKuText.Micro11,
                    color = RupiKuColors.Secondary,
                    maxLines = 1,
                )
            }
        }

        // Progress bar tipis berwarna status
        Box(
            Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape)
                .background(RupiKuColors.White),
        ) {
            if (progress > 0f) {
                Box(
                    Modifier
                        .fillMaxWidth(progress.coerceAtLeast(0.03f))
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(statusColor),
                )
            }
        }

        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                footerLeft,
                style = RupiKuText.Micro11.copy(fontWeight = FontWeight.SemiBold),
                color = statusColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(end = RupiKuTokens.Space.Sm),
            )
            Text(
                footerRight,
                style = RupiKuText.Micro11,
                color = RupiKuColors.Secondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
