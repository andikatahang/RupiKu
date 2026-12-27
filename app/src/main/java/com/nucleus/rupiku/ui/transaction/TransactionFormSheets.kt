package com.nucleus.rupiku.ui.transaction

import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.nucleus.rupiku.R
import com.nucleus.rupiku.domain.Category
import com.nucleus.rupiku.domain.TransactionType
import com.nucleus.rupiku.domain.budget.BudgetChoice
import com.nucleus.rupiku.domain.toRupiah
import com.nucleus.rupiku.ui.components.AmountKeypadSheet
import com.nucleus.rupiku.ui.components.CategoryIcon
import com.nucleus.rupiku.ui.components.CategoryTileGrid
import com.nucleus.rupiku.ui.components.CircleIconButton
import com.nucleus.rupiku.ui.components.DangerButton
import com.nucleus.rupiku.ui.components.FundSourcePicker
import com.nucleus.rupiku.ui.components.IconCircle
import com.nucleus.rupiku.ui.components.KeypadFunction
import com.nucleus.rupiku.ui.components.LocalSheetDismiss
import com.nucleus.rupiku.ui.components.NewCategorySheet
import com.nucleus.rupiku.ui.components.OptionRow
import com.nucleus.rupiku.ui.components.OutlineButton
import com.nucleus.rupiku.ui.components.RupiKuTextField
import com.nucleus.rupiku.ui.components.StepBottomSheet
import com.nucleus.rupiku.ui.components.SummaryCard
import com.nucleus.rupiku.ui.model.labelOf
import com.nucleus.rupiku.ui.theme.RupiKuColors
import com.nucleus.rupiku.ui.theme.RupiKuText
import com.nucleus.rupiku.ui.theme.RupiKuTokens

@Composable
internal fun TransactionFormSheets(
    state: TransactionFormUiState,
    dateLabel: String,
    onEvent: (TransactionFormEvent) -> Unit,
) {
    when (state.sheet) {
        TxSheet.AMOUNT -> {
            val sheetCategory = state.category.takeIf { state.type != TransactionType.TRANSFER }
            AmountKeypadSheet(
                title = if (state.isDetailPage) "Ubah nominal" else (sheetCategory?.label ?: "Nominal"),
                onClose = { onEvent(TransactionFormEvent.CloseSheet) },
                expression = state.amount,
                onKey = { onEvent(TransactionFormEvent.KeypadPressed(it)) },
                function = if (state.isDetailPage) {
                    KeypadFunction.Clear
                } else {
                    KeypadFunction.Date(dateLabel) { onEvent(TransactionFormEvent.DateClicked) }
                },
                primaryLabel = "Selesai",
                message = state.message,
                onPrimary = { onEvent(TransactionFormEvent.AmountDone) },
                titleLeading = sheetCategory?.let { { CategoryIcon(it, size = 24.dp) } },
                // Draf baru saat pengeluaran tertunda akan menghilangkannya.
                amountLeading = if (state.isDetailPage || state.expenseDraft != null) {
                    null
                } else {
                    {
                        CircleIconButton(
                            Icons.Rounded.PhotoCamera,
                            "Foto struk",
                            { onEvent(TransactionFormEvent.CameraClicked) },
                            size = RupiKuTokens.Size.CloseButton,
                        )
                    }
                },
                below = {
                    if (!state.isDetailPage) {
                        RupiKuTextField(
                            value = state.note,
                            onValueChange = { onEvent(TransactionFormEvent.NoteChanged(it)) },
                            placeholder = "Keterangan (opsional)",
                            trailingIcon = Icons.Rounded.Edit,
                            height = 44.dp,
                        )
                    }
                },
            )
        }

        TxSheet.SOURCE -> when {
            state.type == TransactionType.TRANSFER -> StepBottomSheet(
                title = "Dari kantong",
                onClose = { onEvent(TransactionFormEvent.CloseSheet) },
            ) {
                val dismissSheet = LocalSheetDismiss.current
                FundSourcePicker(
                    assets = state.assets,
                    selected = state.source,
                    onSelect = { source -> dismissSheet { onEvent(TransactionFormEvent.SourceSelected(source)) } },
                    minAmount = state.amountValue,
                    extraAvailable = state::debitCredit,
                )
            }

            state.isDetailPage -> StepBottomSheet(
                title = "Pilih kantong",
                onClose = { onEvent(TransactionFormEvent.CloseSheet) },
            ) {
                val dismissSheet = LocalSheetDismiss.current
                FundSourcePicker(
                    assets = state.assets,
                    selected = state.source,
                    onSelect = { source -> dismissSheet { onEvent(TransactionFormEvent.SourceSelected(source)) } },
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
            val dismissSheet = LocalSheetDismiss.current
            FundSourcePicker(
                assets = state.assets,
                selected = state.target,
                onSelect = { target -> dismissSheet { onEvent(TransactionFormEvent.TargetSelected(target)) } },
            )
        }

        TxSheet.CATEGORY -> StepBottomSheet(
            title = "Pilih kategori",
            onClose = { onEvent(TransactionFormEvent.CloseSheet) },
        ) {
            val dismissSheet = LocalSheetDismiss.current
            CategoryTileGrid(
                categories = state.categoryChoices,
                onSelect = { category -> dismissSheet { onEvent(TransactionFormEvent.CategorySelected(category)) } },
                isSelected = { it == state.category },
                onAddNew = if (state.isEditing) {
                    null
                } else {
                    { dismissSheet { onEvent(TransactionFormEvent.NewCategoryClicked) } }
                },
            )
        }

        TxSheet.BUDGET -> StepBottomSheet(
            title = "Pilih bajet",
            onClose = { onEvent(TransactionFormEvent.CloseSheet) },
        ) {
            val dismissSheet = LocalSheetDismiss.current
            BudgetPicker(state) { id -> dismissSheet { onEvent(TransactionFormEvent.BudgetSelected(id)) } }
        }

        TxSheet.NEEDS_ASSET -> StepBottomSheet(
            title = "Belum ada aset",
            onClose = { onEvent(TransactionFormEvent.CloseSheet) },
            primaryLabel = "Tambah aset",
            onPrimary = { onEvent(TransactionFormEvent.AddAssetClicked) },
        ) {
            Text(
                "Tambahkan dulu bank, dompet digital, atau uang tunai, lalu kamu kembali ke sini untuk mencatat transaksi.",
                style = RupiKuText.Body15,
                color = RupiKuColors.Secondary,
            )
            if (state.type == TransactionType.INCOME) {
                Text(
                    "Isi saldonya sebelum pemasukan ini, atau biarkan Rp0, supaya uangnya tidak terhitung dua kali.",
                    style = RupiKuText.Caption13,
                    color = RupiKuColors.Secondary,
                )
            }
        }

        TxSheet.ITEM -> ReceiptItemSheet(state.itemForm, onEvent)

        TxSheet.NEW_CATEGORY -> NewCategorySheet(
            name = state.newCategoryName,
            icon = state.newCategoryIcon,
            existing = Category.all(state.customCategories),
            onNameChange = { onEvent(TransactionFormEvent.NewCategoryNameChanged(it)) },
            onIconPick = { onEvent(TransactionFormEvent.NewCategoryIconPicked(it)) },
            onConfirm = { onEvent(TransactionFormEvent.NewCategoryConfirmed) },
            onClose = { onEvent(TransactionFormEvent.CloseSheet) },
        )

        TxSheet.VOICE -> VoiceInputSheet(state, onEvent)

        TxSheet.CAMERA -> CameraInputSheet(state, onEvent)

        null -> Unit
    }

    if (state.confirmDelete) {
        // Hapus membatalkan transaksi yang tersimpan, bukan isian yang sedang diubah.
        val sourceName = (state.originalSource ?: state.source)?.let(state.assets::labelOf) ?: "kantong terkait"
        val amount = (if (state.originalType != null) state.originalAmount else state.amountValue).toRupiah()
        val impactText = when (state.originalType ?: state.type) {
            TransactionType.EXPENSE -> "Saldo $sourceName akan dikembalikan $amount dan pemakaian bajet diperbarui."
            TransactionType.INCOME -> "Saldo $sourceName akan dikurangi $amount sesuai pencatatan awal."
            TransactionType.TRANSFER -> "Perpindahan dana sebesar $amount akan dibatalkan dan saldo kedua kantong dikembalikan."
        }
        StepBottomSheet(
            title = "Hapus transaksi ini?",
            titleLeading = {
                IconCircle(
                    icon = Icons.Rounded.Delete,
                    size = 32.dp,
                    containerColor = RupiKuColors.ErrorTint,
                    contentColor = RupiKuColors.Error,
                )
            },
            onClose = { onEvent(TransactionFormEvent.DeleteDismissed) },
            secondary = {
                val dismissSheet = LocalSheetDismiss.current
                DangerButton(
                    text = "Hapus transaksi",
                    onClick = { dismissSheet { onEvent(TransactionFormEvent.DeleteConfirmed) } },
                    filled = true,
                )
                OutlineButton(
                    text = "Batal",
                    onClick = { dismissSheet { onEvent(TransactionFormEvent.DeleteDismissed) } },
                )
            },
        ) {
            Text(
                impactText,
                style = RupiKuText.Body15,
                color = RupiKuColors.Secondary,
            )
        }
    }
}

internal val BudgetChoice.remainingLabel: String
    get() = if (remaining >= 0) "Sisa ${remaining.toRupiah()}" else "Lebih ${(-remaining).toRupiah()}"

@Composable
private fun BudgetPicker(state: TransactionFormUiState, onSelect: (Long?) -> Unit) {
    val shape = RoundedCornerShape(RupiKuTokens.Radius.Xl)
    Column(Modifier.fillMaxWidth().clip(shape).border(1.dp, RupiKuColors.Line, shape).selectableGroup()) {
        state.budgetOptions.forEach { budget ->
            OptionRow(
                name = budget.name,
                note = null,
                trailing = budget.remainingLabel,
                selected = budget == state.selectedBudget,
                enabled = true,
                onClick = { onSelect(budget.id) },
            )
        }
        OptionRow(
            name = "Tanpa bajet",
            note = null,
            trailing = null,
            selected = state.budgetId == NO_BUDGET,
            enabled = true,
            onClick = { onSelect(null) },
        )
    }
}

@Composable
private fun StepSourceSelectionSheet(
    state: TransactionFormUiState,
    dateLabel: String,
    onEvent: (TransactionFormEvent) -> Unit,
) {
    val isIncome = state.type == TransactionType.INCOME
    val category = state.category
    StepBottomSheet(
        title = if (isIncome) "Masuk ke kantong" else "Pilih sumber dana",
        onClose = { onEvent(TransactionFormEvent.CloseSheet) },
        primaryLabel = "Lanjut",
        primaryEnabled = state.canSave,
        message = state.message,
        onPrimary = { onEvent(TransactionFormEvent.ReviewClicked) },
        secondary = if (state.offersTransferFirst) {
            {
                val dismissSheet = LocalSheetDismiss.current
                OutlineButton("Pindah dana dulu", { dismissSheet { onEvent(TransactionFormEvent.TransferFirstClicked) } })
            }
        } else {
            null
        },
    ) {
        SummaryCard(
            icon = {
                if (category != null) {
                    CategoryIcon(category)
                } else {
                    Image(
                        painterResource(R.drawable.ic_pemasukan),
                        contentDescription = null,
                        modifier = Modifier.size(RupiKuTokens.Size.ListIcon),
                    )
                }
            },
            title = "${category?.label ?: "Pemasukan"} · $dateLabel",
            amount = state.amountValue,
        )
        FundSourcePicker(
            assets = state.assets,
            selected = state.source,
            onSelect = { onEvent(TransactionFormEvent.SourceSelected(it)) },
            minAmount = if (isIncome) 0 else state.amountValue,
            noteFor = { source ->
                if (!isIncome) {
                    state.selectedBudget?.takeIf { it.source == source }?.let { "Bajet ${it.name}" }
                } else {
                    null
                }
            },
        )
    }
}
