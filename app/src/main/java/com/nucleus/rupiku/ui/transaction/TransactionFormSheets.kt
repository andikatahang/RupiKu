package com.nucleus.rupiku.ui.transaction

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nucleus.rupiku.R
import com.nucleus.rupiku.ai.MAX_NOTE_WORDS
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
import com.nucleus.rupiku.ui.components.OutlineButton
import com.nucleus.rupiku.ui.components.RupiKuTextField
import com.nucleus.rupiku.ui.components.StepBottomSheet
import com.nucleus.rupiku.ui.components.SummaryCard
import com.nucleus.rupiku.ui.components.squishyPress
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
                            placeholder = "Keterangan (opsional, maks. $MAX_NOTE_WORDS kata)",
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
            primaryLabel = "Tambah aset sekarang",
            onPrimary = { onEvent(TransactionFormEvent.AddAssetClicked) },
        ) {
            Column(
                Modifier.fillMaxWidth().padding(top = RupiKuTokens.Space.Xs),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Image(
                    painter = painterResource(R.drawable.ic_belum_ada_aset),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(92.dp),
                )
                Column(
                    Modifier.padding(horizontal = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Text(
                        "Tambahkan aset dulu",
                        style = RupiKuText.Title16,
                        color = RupiKuColors.Ink,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        "Tambahkan bank, dompet digital, atau uang tunai sebelum mencatat transaksi. Setelah selesai, kamu otomatis kembali ke sini.",
                        style = RupiKuText.Caption13,
                        color = RupiKuColors.Secondary,
                        textAlign = TextAlign.Center,
                    )
                }
                if (state.type == TransactionType.INCOME) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(RupiKuColors.Note)
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                    ) {
                        Text(
                            "Isi saldo sebelum pemasukan ini (atau biarkan Rp0) supaya uangnya tidak terhitung dua kali.",
                            style = RupiKuText.Small12,
                            color = RupiKuColors.Secondary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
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
    val cardShape = RoundedCornerShape(20.dp)
    Column(
        Modifier.fillMaxWidth().selectableGroup(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        state.budgetOptions.forEach { budget ->
            val selected = budget == state.selectedBudget
            val ratio = if (budget.limit > 0L) {
                ((budget.limit - budget.remaining).toFloat() / budget.limit.toFloat()).coerceIn(0f, 1f)
            } else {
                if (budget.remaining < 0L) 1f else 0f
            }
            val statusColor = when {
                budget.remaining < 0L -> RupiKuColors.Error
                ratio >= 0.8f -> RupiKuColors.Warning
                else -> RupiKuColors.Safe
            }
            val interaction = remember { MutableInteractionSource() }
            Row(
                Modifier
                    .fillMaxWidth()
                    .squishyPress(interaction)
                    .clip(cardShape)
                    .background(RupiKuColors.Note)
                    .then(if (selected) Modifier.border(1.8.dp, RupiKuColors.Ink, cardShape) else Modifier)
                    .clickable(
                        interactionSource = interaction,
                        indication = null,
                        role = Role.RadioButton,
                        onClick = { onSelect(budget.id) },
                    )
                    .padding(horizontal = 15.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(13.dp),
            ) {
                CategoryIcon(budget.category, size = 40.dp)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            budget.name,
                            style = RupiKuText.LabelStrong14,
                            color = RupiKuColors.Ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f).padding(end = 8.dp),
                        )
                        Text(
                            budget.remainingLabel,
                            style = RupiKuText.Small12.copy(fontWeight = FontWeight.Bold),
                            color = statusColor,
                            maxLines = 1,
                        )
                    }
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(CircleShape)
                            .background(RupiKuColors.White),
                    ) {
                        Box(
                            Modifier
                                .fillMaxWidth(ratio.coerceAtLeast(0.04f))
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .background(statusColor),
                        )
                    }
                }
                BudgetRadioDot(selected)
            }
        }

        val noBudgetSelected = state.budgetId == NO_BUDGET
        val noBudgetInteraction = remember { MutableInteractionSource() }
        Row(
            Modifier
                .fillMaxWidth()
                .squishyPress(noBudgetInteraction)
                .clip(cardShape)
                .background(RupiKuColors.Note)
                .then(if (noBudgetSelected) Modifier.border(1.8.dp, RupiKuColors.Ink, cardShape) else Modifier)
                .clickable(
                    interactionSource = noBudgetInteraction,
                    indication = null,
                    role = Role.RadioButton,
                    onClick = { onSelect(null) },
                )
                .padding(horizontal = 15.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(13.dp),
        ) {
            Box(
                Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(RupiKuColors.White),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Rounded.RemoveCircleOutline,
                    contentDescription = null,
                    tint = RupiKuColors.Secondary,
                    modifier = Modifier.size(20.dp),
                )
            }
            Column(Modifier.weight(1f)) {
                Text("Tanpa bajet", style = RupiKuText.LabelStrong14, color = RupiKuColors.Ink)
                Text("Tidak memotong bajet mana pun", style = RupiKuText.Small12, color = RupiKuColors.Secondary)
            }
            BudgetRadioDot(noBudgetSelected)
        }
    }
}

@Composable
private fun BudgetRadioDot(selected: Boolean) {
    Box(
        Modifier
            .size(22.dp)
            .clip(CircleShape)
            .background(if (selected) RupiKuColors.Ink else RupiKuColors.White),
        contentAlignment = Alignment.Center,
    ) {
        if (selected) {
            Icon(Icons.Rounded.Check, contentDescription = null, tint = RupiKuColors.White, modifier = Modifier.size(14.dp))
        }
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
