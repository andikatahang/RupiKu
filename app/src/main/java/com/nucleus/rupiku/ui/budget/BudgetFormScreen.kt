package com.nucleus.rupiku.ui.budget

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.nucleus.rupiku.domain.Category
import com.nucleus.rupiku.domain.budget.BudgetCalculator
import com.nucleus.rupiku.domain.budget.BudgetPeriodType
import com.nucleus.rupiku.domain.budget.LimitType
import com.nucleus.rupiku.domain.formatPercent
import com.nucleus.rupiku.domain.toGrouped
import com.nucleus.rupiku.domain.toRupiah
import com.nucleus.rupiku.ui.components.CategoryIcon
import com.nucleus.rupiku.ui.components.CategoryTileGrid
import com.nucleus.rupiku.ui.components.DataLoadContainer
import com.nucleus.rupiku.ui.components.FieldLabel
import com.nucleus.rupiku.ui.components.FundSourcePicker
import com.nucleus.rupiku.ui.components.HeaderSheetLayout
import com.nucleus.rupiku.ui.components.LocalSheetDismiss
import com.nucleus.rupiku.ui.components.MessageSnackbar
import com.nucleus.rupiku.ui.components.PrimaryButton
import com.nucleus.rupiku.ui.components.RupiKuTextField
import com.nucleus.rupiku.ui.components.SegmentedControl
import com.nucleus.rupiku.ui.components.SelectField
import com.nucleus.rupiku.ui.components.StepBottomSheet
import com.nucleus.rupiku.ui.components.ToggleRow
import com.nucleus.rupiku.ui.components.TopBar
import com.nucleus.rupiku.ui.model.labelOf
import com.nucleus.rupiku.ui.sample.SampleData
import com.nucleus.rupiku.ui.theme.RupiKuColors
import com.nucleus.rupiku.ui.theme.RupiKuText
import com.nucleus.rupiku.ui.theme.RupiKuTheme
import com.nucleus.rupiku.ui.theme.RupiKuTokens

private val OptionsCardShape = RoundedCornerShape(RupiKuTokens.Radius.Xl)

/**
 * Layar input buat/ubah bajet sebagai halaman penuh (setelah kategori dipilih dari pop-up di BudgetScreen).
 * Satu kategori boleh memiliki beberapa bajet aktif dengan nama tersendiri.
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

    if (state.sheet == BudgetSheet.SOURCE) {
        StepBottomSheet(
            title = "Sumber dana bajet",
            onClose = { onEvent(BudgetFormEvent.CloseSheet) },
            primaryLabel = "Pilih",
            onPrimary = { onEvent(BudgetFormEvent.SourceChosen(state.source)) },
        ) {
            val dismissSheet = LocalSheetDismiss.current
            FundSourcePicker(
                assets = state.assets,
                selected = state.source,
                onSelect = { source -> dismissSheet { onEvent(BudgetFormEvent.SourceChosen(source)) } },
                noneLabel = "Tanpa sumber dana",
                onSelectNone = { dismissSheet { onEvent(BudgetFormEvent.SourceChosen(null)) } },
            )
        }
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

    FieldLabel("Sumber dana (opsional)")
    SelectField(
        text = state.source?.let(state.assets::labelOf) ?: "Tanpa sumber dana",
        onClick = { onEvent(BudgetFormEvent.SourceFieldClicked) },
        supporting = state.sourceBalance?.let { "· ${it.toRupiah()}" },
    )
    if (state.source != null) {
        Text(
            "Dipakai otomatis saat mencatat ${category.label}.",
            style = RupiKuText.Caption13,
            color = RupiKuColors.Secondary,
        )
    }

    FieldLabel("Batas")
    SegmentedControl(
        options = listOf("Rupiah", "Value"),
        selectedIndex = state.limitType.ordinal,
        onSelect = { onEvent(BudgetFormEvent.LimitTypeSelected(LimitType.entries[it])) },
    )
    if (state.source == null) {
        Text(
            "Value membutuhkan sumber dana untuk menghitung batas dari saldo.",
            style = RupiKuText.Caption13,
            color = RupiKuColors.Secondary,
            modifier = Modifier.alpha(0.4f),
        )
    }

    if (state.limitType == LimitType.RUPIAH) {
        RupiKuTextField(
            value = state.rupiahInput.toLongOrNull()?.toGrouped().orEmpty(),
            onValueChange = { onEvent(BudgetFormEvent.RupiahChanged(it)) },
            placeholder = "Rp0",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            cursorAtEnd = true,
        )
    } else {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Md),
        ) {
            RupiKuTextField(
                value = state.valueInput,
                onValueChange = { onEvent(BudgetFormEvent.ValueChanged(it)) },
                placeholder = "0,10",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.weight(1f),
            )
            state.limitAmount?.let { amount ->
                Text("= ${amount.toRupiah()}", style = RupiKuText.LabelStrong14, color = RupiKuColors.Ink)
            }
        }
        val parsedValue = BudgetCalculator.parseValue(state.valueInput)
        val source = state.source
        if (parsedValue != null && source != null) {
            Text(
                "${formatPercent(parsedValue.toDouble() * 100)} dari saldo ${state.assets.labelOf(source)}.",
                style = RupiKuText.Caption13,
                color = RupiKuColors.Secondary,
            )
        }
    }

    FieldLabel("Periode")
    SegmentedControl(
        options = BudgetPeriodType.entries.map { it.label },
        selectedIndex = state.period.ordinal,
        onSelect = { onEvent(BudgetFormEvent.PeriodSelected(BudgetPeriodType.entries[it])) },
    )

    Column(
        Modifier
            .fillMaxWidth()
            .clip(OptionsCardShape)
            .border(1.dp, RupiKuColors.Line, OptionsCardShape)
            .padding(horizontal = RupiKuTokens.Space.Lg),
    ) {
        ToggleRow(
            title = "Ulangi",
            checked = state.repeat,
            onCheckedChange = { onEvent(BudgetFormEvent.RepeatToggled(it)) },
            subtitle = "Mulai lagi setiap periode baru",
        )
        Box(Modifier.fillMaxWidth().height(1.dp).background(RupiKuColors.RowDivider))
        ToggleRow(
            title = "Mode harian",
            checked = state.dailyMode,
            onCheckedChange = { onEvent(BudgetFormEvent.DailyModeToggled(it)) },
            subtitle = state.dailyPreview?.let { "${it.toRupiah()} per hari, sisa ${state.remainingDays} hari" },
        )
    }
}

private val sampleFormState = BudgetFormUiState(
    today = SampleData.today,
    assets = SampleData.assets,
    category = Category.MAKANAN,
    sheet = BudgetSheet.INPUT,
)

@Preview(showBackground = true, widthDp = 412, heightDp = 917)
@Composable
private fun BudgetFormPreview() = RupiKuTheme { BudgetFormScreen(sampleFormState, {}) }
