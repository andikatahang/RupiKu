package com.nucleus.rupiku.ui.budget

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import com.nucleus.rupiku.domain.Category
import com.nucleus.rupiku.domain.formatPercent
import com.nucleus.rupiku.domain.toRupiah
import com.nucleus.rupiku.ui.components.CategoryTileGrid
import com.nucleus.rupiku.ui.components.DataLoadContainer
import com.nucleus.rupiku.ui.components.FieldLabel
import com.nucleus.rupiku.ui.components.HeaderIconButton
import com.nucleus.rupiku.ui.components.HeaderSheetLayout
import com.nucleus.rupiku.ui.components.ListRow
import com.nucleus.rupiku.ui.components.LocalSheetDismiss
import com.nucleus.rupiku.ui.components.MessageSnackbar
import com.nucleus.rupiku.ui.components.NewCategorySheet
import com.nucleus.rupiku.ui.components.NoticeBox
import com.nucleus.rupiku.ui.components.SharedTransitionKeys
import com.nucleus.rupiku.ui.components.StepBottomSheet
import com.nucleus.rupiku.ui.components.fadeUpReveal
import com.nucleus.rupiku.ui.sample.SampleData
import com.nucleus.rupiku.ui.theme.RupiKuColors
import com.nucleus.rupiku.ui.theme.RupiKuText
import com.nucleus.rupiku.ui.theme.RupiKuTheme
import com.nucleus.rupiku.ui.theme.RupiKuTokens

/** Layar daftar bajet aktif dan selesai (papan BudgetF dan BajetSelesaiF). */
@Composable
fun BudgetScreen(state: BudgetUiState, onEvent: (BudgetEvent) -> Unit, modifier: Modifier = Modifier) {
    HeaderSheetLayout(
        modifier = modifier,
        header = { BudgetHeader(state, onEvent) },
        sharedSheetKey = SharedTransitionKeys.WHITE_PANEL,
    ) {
        DataLoadContainer(state.loadStatus, onRetry = { onEvent(BudgetEvent.RetryClicked) }) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = RupiKuTokens.Space.Screen,
                    end = RupiKuTokens.Space.Screen,
                    top = RupiKuTokens.Space.Xxl,
                ),
                verticalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Lg),
            ) {
                if (state.warningCount > 0) {
                    item(key = "warning") {
                        NoticeBox("${state.warningCount} bajet hampir habis")
                    }
                }
                if (state.budgets.isEmpty()) {
                    item(key = "empty") {
                        Text(
                            "Belum ada bajet aktif.",
                            style = RupiKuText.Body15,
                            color = RupiKuColors.Secondary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().padding(vertical = RupiKuTokens.Space.Xxl),
                        )
                    }
                } else {
                    itemsIndexed(state.budgets, key = { _, it -> it.id }) { index, budget ->
                        BudgetCard(
                            budget = budget,
                            assets = state.assets,
                            onClick = { onEvent(BudgetEvent.BudgetClicked(budget.id)) },
                            modifier = Modifier.fadeUpReveal(index),
                        )
                    }
                }
                item(key = "finished") {
                    ListRow(
                        title = "Bajet selesai (${state.finished.size})",
                        trailing = {
                            Icon(
                                Icons.Rounded.ChevronRight,
                                contentDescription = null,
                                tint = RupiKuColors.Secondary,
                            )
                        },
                        onClick = { onEvent(BudgetEvent.FinishedClicked) },
                        modifier = Modifier.fadeUpReveal(state.budgets.size),
                    )
                }
                item(key = "bottom_clearance") {
                    Spacer(Modifier.navigationBarsPadding().height(RupiKuTokens.Size.BottomBarClearance))
                }
            }
        }
    }

    if (state.categoryPickerOpen) {
        StepBottomSheet(
            title = "Bajet baru",
            onClose = { onEvent(BudgetEvent.CategoryPickerClosed) },
        ) {
            val dismissSheet = LocalSheetDismiss.current
            FieldLabel("Pilih kategori")
            CategoryTileGrid(
                onSelect = { category -> dismissSheet { onEvent(BudgetEvent.CategoryPicked(category)) } },
                categories = state.categoryChoices,
                onAddNew = { dismissSheet { onEvent(BudgetEvent.NewCategoryClicked) } },
            )
        }
    }

    if (state.newCategoryOpen) {
        NewCategorySheet(
            name = state.newCategoryName,
            icon = state.newCategoryIcon,
            existing = Category.all(state.customCategories),
            onNameChange = { onEvent(BudgetEvent.NewCategoryNameChanged(it)) },
            onIconPick = { onEvent(BudgetEvent.NewCategoryIconPicked(it)) },
            onConfirm = { onEvent(BudgetEvent.NewCategoryConfirmed) },
            onClose = { onEvent(BudgetEvent.NewCategoryClosed) },
        )
    }

    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
        MessageSnackbar(
            state.message,
            { onEvent(BudgetEvent.MessageShown) },
            Modifier.padding(bottom = RupiKuTokens.Size.BottomBarClearance),
        )
    }

    if (state.finishedOpen) {
        StepBottomSheet(
            title = "Bajet selesai (${state.finished.size})",
            onClose = { onEvent(BudgetEvent.FinishedClosed) },
        ) {
            val dismissSheet = LocalSheetDismiss.current
            if (state.finished.isEmpty()) {
                Text(
                    "Belum ada bajet yang selesai.",
                    style = RupiKuText.Body15,
                    color = RupiKuColors.Secondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(vertical = RupiKuTokens.Space.Lg),
                )
            } else {
                state.finished.forEachIndexed { index, budget ->
                    BudgetCard(
                        budget = budget,
                        assets = state.assets,
                        onClick = { dismissSheet { onEvent(BudgetEvent.BudgetClicked(budget.id)) } },
                        modifier = Modifier.fadeUpReveal(index),
                    )
                }
            }
        }
    }
}

@Composable
private fun BudgetHeader(state: BudgetUiState, onEvent: (BudgetEvent) -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = RupiKuTokens.Size.IconButton),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Sm),
    ) {
        Text(
            "Budget",
            style = RupiKuText.Title24,
            color = RupiKuColors.HeaderText,
            modifier = Modifier.weight(1f).semantics { heading() },
        )
        HeaderIconButton(Icons.Rounded.Add, "Bajet baru", onClick = { onEvent(BudgetEvent.AddClicked) })
    }

    Column(
        Modifier.fillMaxWidth().padding(top = RupiKuTokens.Space.Lg),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Lg),
    ) {
        HalfRing(fraction = (state.usedPercent / 100.0).toFloat()) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(formatPercent(state.usedPercent, 1), style = RupiKuText.Display28, color = RupiKuColors.HeaderText)
                Text("terpakai", style = RupiKuText.Caption13, color = RupiKuColors.GlassText)
            }
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Sm)) {
            HeaderMetric("Terpakai", state.totalUsed.toRupiah(), Modifier.weight(1f))
            HeaderMetric("Sisa", state.totalRemaining.toRupiah(), Modifier.weight(1f))
            HeaderMetric("Total", state.totalLimit.toRupiah(), Modifier.weight(1f))
        }
    }
}

@Composable
private fun HeaderMetric(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Xs)) {
        Text(label, style = RupiKuText.Caption13, color = RupiKuColors.GlassText)
        Text(value, style = RupiKuText.Title16, color = RupiKuColors.HeaderText)
    }
}

private val sampleState = BudgetUiState(SampleData.budgets, SampleData.finishedBudgets, SampleData.assets)

@Preview(showBackground = true, widthDp = 412, heightDp = 917)
@Composable
private fun BudgetScreenPreview() = RupiKuTheme { BudgetScreen(sampleState, {}) }
