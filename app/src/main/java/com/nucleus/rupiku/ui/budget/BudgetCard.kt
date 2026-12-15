package com.nucleus.rupiku.ui.budget

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.nucleus.rupiku.domain.IndoDate
import com.nucleus.rupiku.domain.budget.BudgetStatus
import com.nucleus.rupiku.domain.formatPercent
import com.nucleus.rupiku.domain.toRupiah
import com.nucleus.rupiku.ui.components.BudgetProgressBar
import com.nucleus.rupiku.ui.components.CategoryIcon
import com.nucleus.rupiku.ui.components.color
import com.nucleus.rupiku.ui.model.AssetUi
import com.nucleus.rupiku.ui.model.BudgetUi
import com.nucleus.rupiku.ui.model.labelOf
import com.nucleus.rupiku.ui.theme.RupiKuColors
import com.nucleus.rupiku.ui.theme.RupiKuText
import com.nucleus.rupiku.ui.theme.RupiKuTokens

private val BudgetCardShape = RoundedCornerShape(RupiKuTokens.Radius.Xl)

/** Kartu ringkasan satu bajet (papan BudgetF dan BajetSelesaiF). */
@Composable
fun BudgetCard(
    budget: BudgetUi,
    assets: List<AssetUi>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val statusColor = if (budget.finished) RupiKuColors.Secondary else budget.status.color()
    val metaLine = if (budget.finished) {
        "${budget.period.label} · ${IndoDate.short(budget.start)}–${IndoDate.short(budget.end)} · " +
            if (budget.repeat) "berulang" else "tanpa ulangi"
    } else {
        val repeatText = if (budget.repeat) "berulang" else "tanpa ulangi"
        val sourceText = budget.source?.let(assets::labelOf)?.replace(" · ", " ") ?: "tanpa sumber dana"
        "${budget.period.label} · $repeatText · ${IndoDate.numeric(budget.start)}–${IndoDate.numeric(budget.end)} · $sourceText"
    }
    val statusLine = when {
        budget.finished ->
            "Terpakai ${budget.used.toRupiah()} dari ${budget.limit.toRupiah()} · selesai ${IndoDate.short(budget.end)}"
        budget.status == BudgetStatus.SAFE && budget.dailyMode ->
            "Aman · jatah ${budget.dailyAllowance.toRupiah()}/hari, ${budget.daysLeft} hari lagi"
        else ->
            "${budget.status.label} · sisa ${budget.remaining.toRupiah()} sampai ${IndoDate.short(budget.end)}"
    }

    Column(
        modifier
            .fillMaxWidth()
            .clip(BudgetCardShape)
            .background(RupiKuColors.White)
            .border(1.dp, RupiKuColors.Line, BudgetCardShape)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(RupiKuTokens.Space.Lg),
        verticalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Md),
    ) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Md),
        ) {
            CategoryIcon(budget.category)
            Column(Modifier.weight(1f)) {
                Text(budget.name, style = RupiKuText.Title16, color = RupiKuColors.Ink)
                Text(
                    "${budget.category.label} · ${budget.used.toRupiah()} dari ${budget.limit.toRupiah()}",
                    style = RupiKuText.Caption13,
                    color = RupiKuColors.Secondary,
                )
            }
            Text(formatPercent(budget.percent), style = RupiKuText.Title16, color = RupiKuColors.Ink)
        }

        BudgetProgressBar(
            fraction = (budget.percent / 100.0).toFloat(),
            color = if (budget.finished) RupiKuColors.Secondary else budget.status.color(),
        )

        Column(verticalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Xs)) {
            Text(metaLine, style = RupiKuText.Caption13, color = RupiKuColors.Secondary)
            Text(statusLine, style = RupiKuText.LabelStrong14, color = statusColor)
        }
    }
}
