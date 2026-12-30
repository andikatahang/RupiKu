package com.nucleus.rupiku.ui.budget

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.nucleus.rupiku.domain.Category
import com.nucleus.rupiku.domain.budget.BudgetPeriodType
import com.nucleus.rupiku.domain.toGrouped
import com.nucleus.rupiku.domain.toRupiah
import com.nucleus.rupiku.ui.components.CategoryIcon
import com.nucleus.rupiku.ui.components.CategoryTileGrid
import com.nucleus.rupiku.ui.components.DataLoadContainer
import com.nucleus.rupiku.ui.components.FieldLabel
import com.nucleus.rupiku.ui.components.HeaderSheetLayout
import com.nucleus.rupiku.ui.components.MessageSnackbar
import com.nucleus.rupiku.ui.components.PrimaryButton
import com.nucleus.rupiku.ui.components.RupiKuTextField
import com.nucleus.rupiku.ui.components.SegmentedControl
import com.nucleus.rupiku.ui.components.ToggleRow
import com.nucleus.rupiku.ui.components.TopBar
import com.nucleus.rupiku.ui.sample.SampleData
import com.nucleus.rupiku.ui.theme.RupiKuColors
import com.nucleus.rupiku.ui.theme.RupiKuText
import com.nucleus.rupiku.ui.theme.RupiKuTheme
import com.nucleus.rupiku.ui.theme.RupiKuTokens

/**
 * Layar input buat/ubah bajet tanpa sumber dana: cukup nama, batas Rupiah, periode (reset otomatis), dan mode harian.
 */
@Composable
fun BudgetFormScreen(state: BudgetFormUiState, onEvent: (BudgetFormEvent) -> Unit, modifier: Modifier = Modifier) {
    val category = state.category

    HeaderSheetLayout(
        modifier = modifier,
        header = {
            TopBar(
                title = if (state.editingId == null) "Bajet baru" else "Ubah bajet",
                onBack = { onEvent(BudgetFormEvent.Back) },
            )
            if (category != null) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(top = RupiKuTokens.Space.Md),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Md),
                ) {
                    CategoryIcon(category, size = RupiKuTokens.Size.ListIcon)
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Kategori", style = RupiKuText.Caption13, color = RupiKuColors.GlassText)
                        Text(category.label, style = RupiKuText.Title20, color = RupiKuColors.HeaderText)
                    }
                }
            }
        },
    ) {
        DataLoadContainer(state.loadStatus, onRetry = { onEvent(BudgetFormEvent.RetryClicked) }) {
            if (category == null) {
                Column(
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(
                            start = RupiKuTokens.Space.Screen,
                            end = RupiKuTokens.Space.Screen,
                            top = RupiKuTokens.Space.Xxl,
                            bottom = RupiKuTokens.Space.Xxl,
                        )
                        .navigationBarsPadding(),
                    verticalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Lg),
                ) {
                    FieldLabel("Pilih kategori")
                    CategoryTileGrid(
                        onSelect = { onEvent(BudgetFormEvent.CategorySelected(it)) },
                        categories = state.categoryChoices,
                    )
                }
            } else {
                Column(Modifier.fillMaxSize()) {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                            .padding(
                                start = RupiKuTokens.Space.Screen,
                                end = RupiKuTokens.Space.Screen,
                                top = RupiKuTokens.Space.Xxl,
                                bottom = RupiKuTokens.Space.Md,
                            ),
                        verticalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Md),
                    ) {
                        BudgetInputFields(state = state, category = category, onEvent = onEvent)
                    }
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(
                                start = RupiKuTokens.Space.Screen,
                                end = RupiKuTokens.Space.Screen,
                                top = RupiKuTokens.Space.Sm,
                                bottom = RupiKuTokens.Space.Md,
                            ),
                    ) {
                        PrimaryButton(
                            text = if (state.editingId == null) "Simpan bajet" else "Simpan perubahan",
                            onClick = { onEvent(BudgetFormEvent.SaveClicked) },
                            enabled = state.canSave,
                            morphOnClick = true,
                            morphStatus = state.saveStatus,
                            onMorphErrorSettled = { onEvent(BudgetFormEvent.SaveSettled) },
                            onMorphSuccessSettled = { onEvent(BudgetFormEvent.SaveSettled) },
                        )
                    }
                }
            }
        }
    }

    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
        MessageSnackbar(state.message, { onEvent(BudgetFormEvent.MessageShown) })
    }
}

@Composable
private fun BudgetInputFields(state: BudgetFormUiState, category: Category, onEvent: (BudgetFormEvent) -> Unit) {
    FieldLabel("Nama bajet")
    RupiKuTextField(
        value = state.name,
        onValueChange = { onEvent(BudgetFormEvent.NameChanged(it)) },
        placeholder = if (category == Category.MAKANAN) "Contoh: Makan harian" else "Contoh: ${category.label} rutin",
        trailingIcon = Icons.Rounded.Edit,
    )

    FieldLabel("Batas bajet (Rp)")
    RupiKuTextField(
        value = state.rupiahInput.toLongOrNull()?.toGrouped().orEmpty(),
        onValueChange = { onEvent(BudgetFormEvent.RupiahChanged(it)) },
        placeholder = "Contoh: 1.000.000",
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        cursorAtEnd = true,
    )

    FieldLabel("Periode")
    SegmentedControl(
        options = BudgetPeriodType.entries.map { it.label },
        selectedIndex = state.period.ordinal,
        onSelect = { onEvent(BudgetFormEvent.PeriodSelected(BudgetPeriodType.entries[it])) },
    )
    Text(
        "Bajet otomatis direset dan berlanjut di awal periode berikutnya.",
        style = RupiKuText.Small12,
        color = RupiKuColors.Secondary,
    )

    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(RupiKuColors.Note)
            .padding(horizontal = RupiKuTokens.Space.Lg, vertical = RupiKuTokens.Space.Sm),
    ) {
        ToggleRow(
            title = "Mode harian",
            subtitle = state.dailyPreview?.let { "Jatah ${it.toRupiah()}/hari (${state.remainingDays} hari tersisa)" }
                ?: "Bagi sisa bajet dengan hari yang tersisa",
            checked = state.dailyMode,
            onCheckedChange = { onEvent(BudgetFormEvent.DailyModeToggled(it)) },
        )
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 917)
@Composable
private fun BudgetFormPreview() = RupiKuTheme {
    BudgetFormScreen(
        BudgetFormUiState(
            today = SampleData.today,
            category = Category.MAKANAN,
            name = "Makan harian",
            rupiahInput = "1000000",
        ),
        {},
    )
}
