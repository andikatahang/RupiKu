package com.nucleus.rupiku.ui.transaction

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import com.nucleus.rupiku.domain.TransactionType
import com.nucleus.rupiku.ui.components.AmountKeypadSheet
import com.nucleus.rupiku.ui.components.CategoryIcon
import com.nucleus.rupiku.ui.components.CategoryTileGrid
import com.nucleus.rupiku.ui.components.CircleIconButton
import com.nucleus.rupiku.ui.components.FundSourcePicker
import com.nucleus.rupiku.ui.components.IconCircle
import com.nucleus.rupiku.ui.components.KeypadFunction
import com.nucleus.rupiku.ui.components.OutlineButton
import com.nucleus.rupiku.ui.components.RupiKuTextField
import com.nucleus.rupiku.ui.components.StepBottomSheet
import com.nucleus.rupiku.ui.components.SummaryCard
import com.nucleus.rupiku.ui.model.fundSourceOptions
import com.nucleus.rupiku.ui.theme.RupiKuTokens

@Composable
internal fun TransactionFormSheets(
    state: TransactionFormUiState,
    dateLabel: String,
    onEvent: (TransactionFormEvent) -> Unit,
) {
    when (state.sheet) {
        TxSheet.AMOUNT -> {
            val sheetCategory = state.category.takeIf { state.type == TransactionType.EXPENSE }
            AmountKeypadSheet(
                title = sheetCategory?.label ?: "Nominal",
                onClose = { onEvent(TransactionFormEvent.CloseSheet) },
                expression = state.amount,
                onKey = { onEvent(TransactionFormEvent.KeypadPressed(it)) },
                function = KeypadFunction.Date(dateLabel) { onEvent(TransactionFormEvent.DateClicked) },
                primaryLabel = "Selesai",
                onPrimary = { onEvent(TransactionFormEvent.AmountDone) },
                titleLeading = sheetCategory?.let { { CategoryIcon(it, size = 24.dp) } },
                amountLeading = {
                    CircleIconButton(
                        Icons.Rounded.PhotoCamera,
                        "Foto struk",
                        { onEvent(TransactionFormEvent.ReceiptClicked) },
                        size = RupiKuTokens.Size.CloseButton,
                    )
                },
                below = {
                    RupiKuTextField(
                        value = state.note,
                        onValueChange = { onEvent(TransactionFormEvent.NoteChanged(it)) },
                        placeholder = "Catatan",
                        trailingIcon = Icons.Rounded.Edit,
                        height = 44.dp,
                    )
                },
            )
        }

        TxSheet.SOURCE -> when {
            state.type == TransactionType.TRANSFER -> StepBottomSheet(
                title = "Dari kantong",
                onClose = { onEvent(TransactionFormEvent.CloseSheet) },
            ) {
                FundSourcePicker(
                    assets = state.assets,
                    selected = state.source,
                    onSelect = { onEvent(TransactionFormEvent.SourceSelected(it)) },
                    minAmount = state.amountValue,
                    extraAvailable = state::debitCredit,
                )
            }

            state.isEditing -> StepBottomSheet(
                title = "Pilih kantong",
                onClose = { onEvent(TransactionFormEvent.CloseSheet) },
            ) {
                FundSourcePicker(
                    assets = state.assets,
                    selected = state.source,
                    onSelect = { onEvent(TransactionFormEvent.SourceSelected(it)) },
                    minAmount = if (state.type == TransactionType.EXPENSE) state.amountValue else 0,
                    extraAvailable = state::debitCredit,
                )
            }

            else -> StepSourceSelectionSheet(state, dateLabel, onEvent)
        }

        TxSheet.TARGET -> StepBottomSheet(
            title = "Ke kantong",
            onClose = { onEvent(TransactionFormEvent.CloseSheet) },
        ) {
            FundSourcePicker(
                assets = state.assets,
                selected = state.target,
                onSelect = { onEvent(TransactionFormEvent.TargetSelected(it)) },
            )
        }

        TxSheet.CATEGORY -> StepBottomSheet(
            title = "Pilih kategori",
            onClose = { onEvent(TransactionFormEvent.CloseSheet) },
        ) {
            CategoryTileGrid(
                onSelect = { onEvent(TransactionFormEvent.CategorySelected(it)) },
                isSelected = { it == state.category },
            )
        }

        null -> Unit
    }
}

@Composable
private fun StepSourceSelectionSheet(
    state: TransactionFormUiState,
    dateLabel: String,
    onEvent: (TransactionFormEvent) -> Unit,
) {
    val isIncome = state.type == TransactionType.INCOME
    val category = state.category.takeUnless { isIncome }
    val hasSufficientOption = state.assets.any { asset ->
        asset.fundSourceOptions().any { it.balance >= state.amountValue }
    }
    val showTransferFirst = state.type == TransactionType.EXPENSE &&
        (!hasSufficientOption || (state.source != null && !state.isSourceSufficient))

    StepBottomSheet(
        title = if (isIncome) "Masuk ke kantong" else "Pilih sumber dana",
        onClose = { onEvent(TransactionFormEvent.CloseSheet) },
        primaryLabel = if (isIncome) "Simpan pemasukan" else "Simpan pengeluaran",
        primaryEnabled = state.canSave,
        onPrimary = { onEvent(TransactionFormEvent.SaveClicked) },
        secondary = if (showTransferFirst) {
            { OutlineButton("Pindah dana dulu", { onEvent(TransactionFormEvent.TransferFirstClicked) }) }
        } else {
            null
        },
    ) {
        SummaryCard(
            icon = { if (category != null) CategoryIcon(category) else IconCircle(Icons.Rounded.Payments) },
            title = "${category?.label ?: "Pemasukan"} · $dateLabel",
            amount = state.amountValue,
        )
        FundSourcePicker(
            assets = state.assets,
            selected = state.source,
            onSelect = { onEvent(TransactionFormEvent.SourceSelected(it)) },
            minAmount = if (isIncome) 0 else state.amountValue,
            noteFor = { source ->
                category?.takeIf { source == state.budgetSources[it] }?.let { "Bajet ${it.label}" }
            },
        )
    }
}
