package com.nucleus.rupiku.ui.transaction

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.nucleus.rupiku.domain.Category
import com.nucleus.rupiku.domain.IndoDate
import com.nucleus.rupiku.domain.KeypadExpression
import com.nucleus.rupiku.domain.TransactionType
import com.nucleus.rupiku.domain.toRupiah
import com.nucleus.rupiku.ui.components.AmountDisplay
import com.nucleus.rupiku.ui.components.AmountKeypad
import com.nucleus.rupiku.ui.components.CategoryIcon
import com.nucleus.rupiku.ui.components.CategoryTileGrid
import com.nucleus.rupiku.ui.components.CircleIconButton
import com.nucleus.rupiku.ui.components.FieldLabel
import com.nucleus.rupiku.ui.components.KeypadFunction
import com.nucleus.rupiku.ui.components.NoticeBox
import com.nucleus.rupiku.ui.components.RupiKuDatePicker
import com.nucleus.rupiku.ui.components.RupiKuTextField
import com.nucleus.rupiku.ui.components.SegmentedControl
import com.nucleus.rupiku.ui.components.SelectField
import com.nucleus.rupiku.ui.components.StepBottomSheet
import com.nucleus.rupiku.ui.model.available
import com.nucleus.rupiku.ui.model.labelOf
import com.nucleus.rupiku.ui.sample.SampleData
import com.nucleus.rupiku.ui.theme.RupiKuColors
import com.nucleus.rupiku.ui.theme.RupiKuText
import com.nucleus.rupiku.ui.theme.RupiKuTheme
import com.nucleus.rupiku.ui.theme.RupiKuTokens
import java.time.LocalDate

/**
 * Layar catat dan ubah transaksi: pengeluaran, pemasukan, dan pindah dana
 * (papan FormTransaksiF, NominalF, SumberDanaF, SaldoKurangF, FormPemasukanF, KantongTujuanF, FormPindahDanaF, UbahTransaksiF).
 */
@Composable
fun TransactionFormScreen(
    state: TransactionFormUiState,
    today: LocalDate,
    onEvent: (TransactionFormEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val dateLabel = if (state.date == today) "Hari ini" else IndoDate.short(state.date)

    val isIncomeInput = !state.isEditing && state.type == TransactionType.INCOME
    val isTransferInput = !state.isEditing && state.type == TransactionType.TRANSFER
    val sheetPrimaryLabel = when {
        isIncomeInput -> "Selesai"
        state.type == TransactionType.TRANSFER -> if (state.isEditing) "Simpan perubahan" else "Pindahkan"
        state.isEditing -> "Simpan perubahan"
        else -> null
    }
    val sheetPrimaryEnabled = if (isIncomeInput) state.amountValue > 0 else state.canSave
    val sheetOnPrimary: () -> Unit = if (isIncomeInput) {
        { onEvent(TransactionFormEvent.AmountDone) }
    } else {
        { onEvent(TransactionFormEvent.SaveClicked) }
    }

    StepBottomSheet(
        title = if (state.isEditing) "Ubah transaksi" else "Catat transaksi",
        onClose = { onEvent(TransactionFormEvent.Back) },
        modifier = modifier,
        titleActions = if (state.isEditing) {
            {
                CircleIconButton(
                    Icons.Rounded.Delete,
                    "Hapus transaksi",
                    onClick = { onEvent(TransactionFormEvent.DeleteClicked) },
                    size = RupiKuTokens.Size.CloseButton,
                    containerColor = RupiKuColors.IconBg,
                    contentColor = RupiKuColors.Error,
                )
            }
        } else {
            null
        },
        primaryLabel = sheetPrimaryLabel,
        primaryEnabled = sheetPrimaryEnabled,
        onPrimary = sheetOnPrimary,
        compact = isIncomeInput || isTransferInput,
    ) {
        SegmentedControl(
            options = TransactionType.entries.map { it.label },
            selectedIndex = state.type.ordinal,
            onSelect = { onEvent(TransactionFormEvent.TypeSelected(TransactionType.entries[it])) },
        )
        if (state.isEditing) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(RupiKuTokens.Radius.Lg))
                    .background(RupiKuColors.Note)
                    .clickable(role = Role.Button, onClickLabel = "Ubah nominal") {
                        onEvent(TransactionFormEvent.AmountClicked)
                    }
                    .padding(vertical = RupiKuTokens.Space.Md),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("Nominal", style = RupiKuText.Label14, color = RupiKuColors.Secondary)
                Text(
                    state.amountValue.toRupiah(),
                    style = RupiKuText.Display28,
                    color = RupiKuColors.Ink,
                    modifier = Modifier.padding(top = RupiKuTokens.Space.Xs),
                )
            }
        }
        when {
            isTransferInput -> TransferKeypadBody(state, dateLabel, onEvent)
            state.type == TransactionType.TRANSFER -> EditTransferBody(state, onEvent)
            state.isEditing -> EditTransactionBody(state, onEvent)
            state.type == TransactionType.EXPENSE -> ExpenseCategoryBody(state, onEvent)
            state.type == TransactionType.INCOME -> IncomeBody(state, dateLabel, onEvent)
        }
    }

    TransactionFormSheets(state, dateLabel, onEvent)

    if (state.datePickerOpen) {
        RupiKuDatePicker(
            date = state.date,
            onPick = { onEvent(TransactionFormEvent.DatePicked(it)) },
            onDismiss = { onEvent(TransactionFormEvent.DateDismissed) },
        )
    }
}

@Composable
private fun ExpenseCategoryBody(state: TransactionFormUiState, onEvent: (TransactionFormEvent) -> Unit) {
    FieldLabel("Pilih kategori")
    CategoryTileGrid(
        onSelect = { onEvent(TransactionFormEvent.CategorySelected(it)) },
        isSelected = { it == state.category },
    )
}

@Composable
private fun IncomeBody(state: TransactionFormUiState, dateLabel: String, onEvent: (TransactionFormEvent) -> Unit) {
    AmountDisplay(
        expression = state.amount,
        leading = {
            CircleIconButton(
                Icons.Rounded.PhotoCamera,
                "Foto struk",
                { onEvent(TransactionFormEvent.ReceiptClicked) },
                size = RupiKuTokens.Size.CloseButton,
            )
        },
    )
    RupiKuTextField(
        value = state.note,
        onValueChange = { onEvent(TransactionFormEvent.NoteChanged(it)) },
        placeholder = "Catatan",
        trailingIcon = Icons.Rounded.Edit,
        height = 44.dp,
    )
    AmountKeypad(
        onKey = { onEvent(TransactionFormEvent.KeypadPressed(it)) },
        function = KeypadFunction.Date(dateLabel) { onEvent(TransactionFormEvent.DateClicked) },
    )
}

@Composable
private fun TransferKeypadBody(
    state: TransactionFormUiState,
    dateLabel: String,
    onEvent: (TransactionFormEvent) -> Unit,
) {
    val sourceInsufficient = state.source != null && state.amountValue > 0 && !state.isSourceSufficient
    val samePocket = state.source != null && state.target == state.source
    val fromBalance = state.source?.let { state.assets.available(it).toRupiah() }
    val toBalance = state.target?.let { state.assets.available(it).toRupiah() }

    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        TransferPocketChip(
            caption = if (fromBalance != null) "Dari · $fromBalance" else "Dari kantong",
            label = state.source?.let(state.assets::labelOf) ?: "Pilih kantong",
            placeholder = state.source == null,
            isError = sourceInsufficient,
            onClick = { onEvent(TransactionFormEvent.SourceClicked) },
            modifier = Modifier.weight(1f),
        )
        Box(
            Modifier
                .size(RupiKuTokens.Size.CloseButton)
                .clip(CircleShape)
                .background(RupiKuColors.Note)
                .border(1.dp, RupiKuColors.TileBorder, CircleShape)
                .clickable(role = Role.Button, onClickLabel = "Tukar kantong asal dan tujuan") {
                    onEvent(TransactionFormEvent.SwapTransferSources)
                },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Rounded.SwapHoriz,
                contentDescription = "Tukar kantong",
                tint = RupiKuColors.Ink,
                modifier = Modifier.size(18.dp),
            )
        }
        TransferPocketChip(
            caption = if (toBalance != null) "Ke · $toBalance" else "Ke kantong",
            label = state.target?.let(state.assets::labelOf) ?: "Pilih kantong",
            placeholder = state.target == null,
            isError = samePocket,
            onClick = { onEvent(TransactionFormEvent.TargetClicked) },
            modifier = Modifier.weight(1f),
        )
    }

    val statusText = when {
        sourceInsufficient -> "Saldo asal tidak cukup"
        samePocket -> "Kantong tujuan harus beda"
        else -> "Tidak dihitung pengeluaran"
    }
    AmountDisplay(
        expression = state.amount,
        isError = sourceInsufficient,
        leading = {
            Text(
                statusText,
                style = RupiKuText.Small12.copy(
                    fontWeight = if (sourceInsufficient || samePocket) FontWeight.SemiBold else FontWeight.Normal,
                ),
                color = if (sourceInsufficient || samePocket) RupiKuColors.Error else RupiKuColors.Secondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(end = RupiKuTokens.Space.Sm),
            )
        },
    )
    RupiKuTextField(
        value = state.note,
        onValueChange = { onEvent(TransactionFormEvent.NoteChanged(it)) },
        placeholder = "Catatan (opsional)",
        trailingIcon = Icons.Rounded.Edit,
        height = 42.dp,
    )
    AmountKeypad(
        onKey = { onEvent(TransactionFormEvent.KeypadPressed(it)) },
        function = KeypadFunction.Date(dateLabel) { onEvent(TransactionFormEvent.DateClicked) },
    )
}

@Composable
private fun TransferPocketChip(
    caption: String,
    label: String,
    placeholder: Boolean,
    isError: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(RupiKuTokens.Radius.Lg)
    val bg = if (isError) RupiKuColors.ErrorTint else RupiKuColors.White
    val borderColor = if (isError) RupiKuColors.Error else RupiKuColors.TileBorder
    Column(
        modifier
            .clip(shape)
            .background(bg)
            .border(1.dp, borderColor, shape)
            .clickable(role = Role.Button, onClickLabel = caption, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            caption,
            style = RupiKuText.Small12,
            color = if (isError) RupiKuColors.Error else RupiKuColors.Secondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                label,
                style = RupiKuText.Caption13.copy(fontWeight = if (placeholder) FontWeight.Normal else FontWeight.Bold),
                color = if (placeholder) RupiKuColors.Placeholder else RupiKuColors.Ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Icon(
                Icons.Rounded.ExpandMore,
                contentDescription = null,
                tint = RupiKuColors.Secondary,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

@Composable
private fun EditTransferBody(state: TransactionFormUiState, onEvent: (TransactionFormEvent) -> Unit) {
    LabeledField("Dari kantong") {
        SelectField(
            text = state.source?.let(state.assets::labelOf) ?: "Pilih kantong",
            onClick = { onEvent(TransactionFormEvent.SourceClicked) },
            supporting = state.source?.let { "· ${state.assets.available(it).toRupiah()}" },
            isError = state.source != null && !state.isSourceSufficient,
        )
    }
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Icon(Icons.Rounded.ArrowDownward, contentDescription = null, tint = RupiKuColors.Secondary, modifier = Modifier.size(20.dp))
    }
    LabeledField("Ke kantong") {
        SelectField(
            text = state.target?.let(state.assets::labelOf) ?: "Pilih kantong",
            onClick = { onEvent(TransactionFormEvent.TargetClicked) },
            supporting = state.target?.let { "· ${state.assets.available(it).toRupiah()}" },
            isError = state.source != null && state.target == state.source,
        )
    }
    DateAndNoteFields(state, onEvent)
    NoticeBox("Pindah dana tidak dihitung sebagai pengeluaran.", color = RupiKuColors.Secondary, icon = Icons.Rounded.Info)
}

@Composable
private fun EditTransactionBody(state: TransactionFormUiState, onEvent: (TransactionFormEvent) -> Unit) {
    if (state.type == TransactionType.EXPENSE) {
        LabeledField("Kategori") {
            SelectField(
                text = state.category?.label ?: "Pilih kategori",
                onClick = { onEvent(TransactionFormEvent.CategoryFieldClicked) },
                leading = state.category?.let { { CategoryIcon(it, size = 24.dp) } },
            )
        }
    }
    LabeledField("Kantong") {
        SelectField(
            text = state.source?.let(state.assets::labelOf) ?: "Pilih kantong",
            onClick = { onEvent(TransactionFormEvent.SourceClicked) },
            supporting = state.source?.let { "· ${state.assets.available(it).toRupiah()}" },
            trailingIcon = Icons.Rounded.Edit,
            isError = state.source != null && !state.isSourceSufficient,
        )
    }
    val selectedSource = state.source
    if (selectedSource != null && !state.isSourceSufficient) {
        NoticeBox(
            "Saldo ${state.assets.labelOf(selectedSource).replace(" · ", " ")} tidak cukup.",
            color = RupiKuColors.Error,
        )
    }
    DateAndNoteFields(state, onEvent)
}

@Composable
private fun DateAndNoteFields(state: TransactionFormUiState, onEvent: (TransactionFormEvent) -> Unit) {
    LabeledField("Tanggal") {
        SelectField(
            text = IndoDate.full(state.date),
            onClick = { onEvent(TransactionFormEvent.DateClicked) },
            trailingIcon = Icons.Rounded.CalendarToday,
        )
    }
    LabeledField("Catatan") {
        RupiKuTextField(
            value = state.note,
            onValueChange = { onEvent(TransactionFormEvent.NoteChanged(it)) },
            placeholder = "Catatan",
            trailingIcon = Icons.Rounded.Edit,
        )
    }
}

@Composable
private fun LabeledField(label: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Sm)) {
        FieldLabel(label)
        content()
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 917)
@Composable
private fun TransactionFormExpensePreview() = RupiKuTheme {
    TransactionFormScreen(
        TransactionFormUiState(
            date = SampleData.today,
            assets = SampleData.assets,
            budgetSources = mapOf(Category.MAKANAN to SampleData.bcaUtama),
        ),
        today = SampleData.today,
        onEvent = {},
    )
}

@Preview(showBackground = true, widthDp = 412, heightDp = 917)
@Composable
private fun TransactionFormIncomePreview() = RupiKuTheme {
    TransactionFormScreen(
        TransactionFormUiState(
            date = SampleData.today,
            assets = SampleData.assets,
            type = TransactionType.INCOME,
            amount = KeypadExpression.of(1_000_000),
        ),
        today = SampleData.today,
        onEvent = {},
    )
}

@Preview(showBackground = true, widthDp = 412, heightDp = 917)
@Composable
private fun TransactionFormTransferPreview() = RupiKuTheme {
    TransactionFormScreen(
        TransactionFormUiState(
            date = SampleData.today,
            assets = SampleData.assets,
            type = TransactionType.TRANSFER,
            amount = KeypadExpression.of(150_000),
            source = SampleData.bcaUtama,
            target = SampleData.gopayUtama,
        ),
        today = SampleData.today,
        onEvent = {},
    )
}

@Preview(showBackground = true, widthDp = 412, heightDp = 917)
@Composable
private fun TransactionFormEditPreview() = RupiKuTheme {
    TransactionFormScreen(
        TransactionFormUiState(
            date = SampleData.today.minusDays(2),
            assets = SampleData.assets,
            editingId = 3L,
            type = TransactionType.EXPENSE,
            category = Category.TRANSPORTASI,
            amount = KeypadExpression.of(150_000),
            note = "Servis motor",
            source = SampleData.bcaUtama,
        ),
        today = SampleData.today,
        onEvent = {},
    )
}
