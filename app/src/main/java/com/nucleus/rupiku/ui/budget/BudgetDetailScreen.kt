package com.nucleus.rupiku.ui.budget

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.nucleus.rupiku.domain.IndoDate
import com.nucleus.rupiku.domain.formatPercent
import com.nucleus.rupiku.domain.toRupiah
import com.nucleus.rupiku.ui.components.DangerButton
import com.nucleus.rupiku.ui.components.DataLoadContainer
import com.nucleus.rupiku.ui.components.HeaderIconButton
import com.nucleus.rupiku.ui.components.HeaderSheetLayout
import com.nucleus.rupiku.ui.components.IconCircle
import com.nucleus.rupiku.ui.components.LocalSheetDismiss
import com.nucleus.rupiku.ui.components.MessageSnackbar
import com.nucleus.rupiku.ui.components.OutlineButton
import com.nucleus.rupiku.ui.components.PillButton
import com.nucleus.rupiku.ui.components.PillStyle
import com.nucleus.rupiku.ui.components.StepBottomSheet
import com.nucleus.rupiku.ui.components.TopBar
import com.nucleus.rupiku.ui.components.TransactionRow
import com.nucleus.rupiku.ui.components.fadeUpReveal
import com.nucleus.rupiku.ui.model.labelOf
import com.nucleus.rupiku.ui.sample.SampleData
import com.nucleus.rupiku.ui.theme.RupiKuColors
import com.nucleus.rupiku.ui.theme.RupiKuText
import com.nucleus.rupiku.ui.theme.RupiKuTheme
import com.nucleus.rupiku.ui.theme.RupiKuTokens

/** Layar detail satu bajet dan transaksi di periodenya (papan DetailBajetF). */
@Composable
fun BudgetDetailScreen(state: BudgetDetailUiState, onEvent: (BudgetDetailEvent) -> Unit, modifier: Modifier = Modifier) {
    val budget = state.budget
    val periodRange = if (budget.start.month == budget.end.month && budget.start.year == budget.end.year) {
        "${budget.start.dayOfMonth}–${IndoDate.full(budget.end)}"
    } else {
        "${IndoDate.short(budget.start)}–${IndoDate.full(budget.end)}"
    }

    HeaderSheetLayout(
        modifier = modifier,
        sharedSheetKey = null,
        header = {
            TopBar(
                title = budget.name,
                onBack = { onEvent(BudgetDetailEvent.Back) },
                actions = {
                    HeaderIconButton(Icons.Rounded.Edit, "Ubah bajet", { onEvent(BudgetDetailEvent.EditClicked) }, iconSize = 24.dp)
                },
            )
            Column(
                Modifier.fillMaxWidth().padding(top = RupiKuTokens.Space.Xxxl),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("Terpakai", style = RupiKuText.Label14, color = RupiKuColors.GlassText)
                Text(
                    budget.used.toRupiah(),
                    style = RupiKuText.Display36,
                    color = RupiKuColors.HeaderText,
                    modifier = Modifier.padding(top = RupiKuTokens.Space.Xs),
                )
                Text(
                    "dari ${budget.limit.toRupiah()} · ${formatPercent(budget.percent)}",
                    style = RupiKuText.Label14,
                    color = RupiKuColors.GlassText,
                    modifier = Modifier.padding(top = RupiKuTokens.Space.Xs),
                )
                Spacer(Modifier.height(RupiKuTokens.Space.Lg))
                PillButton(
                    text = "${budget.status.label} · sisa ${budget.remaining.toRupiah()}",
                    onClick = null,
                    style = PillStyle.Glass,
                )
            }
        },
    ) {
        DataLoadContainer(state.loadStatus, onRetry = { onEvent(BudgetDetailEvent.RetryClicked) }) {
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(start = RupiKuTokens.Space.Screen, end = RupiKuTokens.Space.Screen, top = RupiKuTokens.Space.Xxl),
                verticalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Lg),
            ) {
                Column(Modifier.fillMaxWidth()) {
                    BudgetInfoRow("Kategori", budget.category.label)
                    RowDivider()
                    BudgetInfoRow("Periode", "${budget.period.label} · $periodRange")
                    RowDivider()
                    BudgetInfoRow(
                        "Ulangi",
                        if (budget.repeat) {
                            "Ya, mulai lagi ${IndoDate.short(budget.period.toPeriod().nextStart(budget.start))}"
                        } else {
                            "Tidak"
                        },
                    )
                    RowDivider()
                    BudgetInfoRow(
                        "Sumber dana",
                        budget.source?.let(state.assets::labelOf) ?: "Tanpa sumber dana",
                    )
                    RowDivider()
                    BudgetInfoRow("Mode harian", if (budget.dailyMode) "Aktif" else "Mati")
                }

                Text(
                    "Transaksi periode ini",
                    style = RupiKuText.Title16,
                    color = RupiKuColors.Ink,
                    modifier = Modifier.semantics { heading() },
                )

                if (state.transactions.isEmpty()) {
                    Text(
                        "Belum ada transaksi pada periode ini.",
                        style = RupiKuText.Body15,
                        color = RupiKuColors.Secondary,
                    )
                } else {
                    val grouped = state.transactions
                        .sortedByDescending { it.date }
                        .groupBy { it.date }
                    var revealIdx = 0
                    grouped.forEach { (date, items) ->
                        val groupIdx = revealIdx
                        Column(Modifier.fillMaxWidth()) {
                            Row(
                                Modifier.fillMaxWidth().padding(bottom = RupiKuTokens.Space.Xs).fadeUpReveal(groupIdx),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(IndoDate.withDay(date), style = RupiKuText.LabelStrong14, color = RupiKuColors.Secondary)
                                Text((-items.sumOf { it.amount }).toRupiah(), style = RupiKuText.Label14, color = RupiKuColors.Secondary)
                            }
                            items.forEach { tx ->
                                val itemIdx = revealIdx++
                                TransactionRow(
                                    transaction = tx,
                                    assets = state.assets,
                                    onClick = { onEvent(BudgetDetailEvent.TransactionClicked(tx.id)) },
                                    modifier = Modifier.fadeUpReveal(itemIdx),
                                )
                            }
                        }
                    }
                }

                DangerButton(
                    text = "Hapus bajet",
                    icon = Icons.Rounded.Delete,
                    onClick = { onEvent(BudgetDetailEvent.DeleteClicked) },
                )

                Spacer(Modifier.navigationBarsPadding().height(RupiKuTokens.Space.Xxl))
            }
        }
    }

    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
        MessageSnackbar(state.message, { onEvent(BudgetDetailEvent.MessageShown) })
    }

    if (state.confirmDelete) {
        StepBottomSheet(
            title = "Hapus bajet ${budget.name}?",
            titleLeading = {
                IconCircle(
                    icon = Icons.Rounded.Delete,
                    size = 32.dp,
                    containerColor = RupiKuColors.ErrorTint,
                    contentColor = RupiKuColors.Error,
                )
            },
            onClose = { onEvent(BudgetDetailEvent.DeleteDismissed) },
            secondary = {
                val dismissSheet = LocalSheetDismiss.current
                DangerButton(
                    text = "Hapus bajet",
                    onClick = { dismissSheet { onEvent(BudgetDetailEvent.DeleteConfirmed) } },
                    filled = true,
                )
                OutlineButton(
                    text = "Batal",
                    onClick = { dismissSheet { onEvent(BudgetDetailEvent.DeleteDismissed) } },
                )
            },
        ) {
            Text(
                "Riwayat transaksi yang sudah tercatat tetap tersimpan dengan aman.",
                style = RupiKuText.Body15,
                color = RupiKuColors.Secondary,
            )
        }
    }
}

@Composable
private fun BudgetInfoRow(label: String, value: String) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = RupiKuTokens.Size.RowSingle),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = RupiKuText.Label14, color = RupiKuColors.Secondary)
        Text(value, style = RupiKuText.Body15.copy(fontWeight = FontWeight.SemiBold), color = RupiKuColors.Ink)
    }
}

@Composable
private fun RowDivider() {
    Box(Modifier.fillMaxWidth().height(1.dp).background(RupiKuColors.RowDivider))
}

private val sampleDetailState = BudgetDetailUiState(
    budget = SampleData.budgets[1],
    assets = SampleData.assets,
    transactions = SampleData.transactions.filter { it.category == SampleData.budgets[1].category },
)

@Preview(showBackground = true, widthDp = 412, heightDp = 917)
@Composable
private fun BudgetDetailPreview() = RupiKuTheme { BudgetDetailScreen(sampleDetailState, {}) }
