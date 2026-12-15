package com.nucleus.rupiku.ui.budget

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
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
import com.nucleus.rupiku.ui.components.FieldLabel
import com.nucleus.rupiku.ui.components.FundSourcePicker
import com.nucleus.rupiku.ui.components.HeaderSheetLayout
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

/** Layar buat atau ubah bajet (papan FormBajetF, BajetInputF, dan BajetSumberF). */
@Composable
fun BudgetFormScreen(state: BudgetFormUiState, onEvent: (BudgetFormEvent) -> Unit, modifier: Modifier = Modifier) {
    HeaderSheetLayout(
        modifier = modifier,
        header = {
            TopBar(
                title = if (state.editingId == null) "Bajet baru" else "Ubah bajet",
                onBack = { onEvent(BudgetFormEvent.Back) },
            )
        },
    ) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Lg),
        ) {
            Text("Pilih kategori", style = RupiKuText.Title18, color = RupiKuColors.Ink, modifier = Modifier.semantics { heading() })
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Sm),
            ) {
                Box(
                    Modifier.size(16.dp).clip(CircleShape).background(RupiKuColors.SafeTint),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = null, tint = RupiKuColors.Safe, modifier = Modifier.size(12.dp))
                }
                Text("Sudah ada bajet", style = RupiKuText.Caption13, color = RupiKuColors.Secondary)
            }
            CategoryTileGrid(
                onSelect = { onEvent(BudgetFormEvent.CategorySelected(it)) },
                isSelected = { it == state.category },
                isMarked = { it in state.activeCategories },
            )
            Spacer(Modifier.navigationBarsPadding().height(RupiKuTokens.Space.Xxl))
        }
    }

    val category = state.category
    if (state.sheet == BudgetSheet.INPUT && category != null) {
        BudgetInputSheet(state = state, category = category, onEvent = onEvent)
    } else if (state.sheet == BudgetSheet.SOURCE) {
        StepBottomSheet(
            title = "Sumber dana bajet",
            onClose = { onEvent(BudgetFormEvent.CloseSheet) },
            primaryLabel = "Pilih",
            onPrimary = { onEvent(BudgetFormEvent.SourceChosen(state.source)) },
        ) {
            FundSourcePicker(
                assets = state.assets,
                selected = state.source,
                onSelect = { onEvent(BudgetFormEvent.SourceChosen(it)) },
                noneLabel = "Tanpa sumber dana",
                onSelectNone = { onEvent(BudgetFormEvent.SourceChosen(null)) },
            )
        }
    }
}

@Composable
private fun BudgetInputSheet(state: BudgetFormUiState, category: Category, onEvent: (BudgetFormEvent) -> Unit) {
    StepBottomSheet(
        title = category.label,
        onClose = { onEvent(BudgetFormEvent.CloseSheet) },
        titleLeading = { CategoryIcon(category, size = 24.dp) },
        primaryLabel = "Simpan bajet",
        primaryEnabled = state.canSave,
        onPrimary = { onEvent(BudgetFormEvent.SaveClicked) },
    ) {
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
}

private val sampleFormState = BudgetFormUiState(
    today = SampleData.today,
    assets = SampleData.assets,
    activeCategories = SampleData.budgets.map { it.category }.toSet(),
)

@Preview(showBackground = true, widthDp = 412, heightDp = 917)
@Composable
private fun BudgetFormPreview() = RupiKuTheme { BudgetFormScreen(sampleFormState, {}) }
