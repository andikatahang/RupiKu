package com.nucleus.rupiku.ui.transaction

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.nucleus.rupiku.domain.Category
import com.nucleus.rupiku.domain.IndoDate
import com.nucleus.rupiku.domain.KeypadExpression
import com.nucleus.rupiku.domain.TransactionType
import com.nucleus.rupiku.domain.toRupiah
import com.nucleus.rupiku.ui.components.AmountDisplay
import com.nucleus.rupiku.ui.components.AmountKeypad
import com.nucleus.rupiku.ui.components.AmountKeypadSheet
import com.nucleus.rupiku.ui.components.CategoryIcon
import com.nucleus.rupiku.ui.components.CategoryTileGrid
import com.nucleus.rupiku.ui.components.CircleIconButton
import com.nucleus.rupiku.ui.components.FieldLabel
import com.nucleus.rupiku.ui.components.FundSourcePicker
import com.nucleus.rupiku.ui.components.HeaderSheetLayout
import com.nucleus.rupiku.ui.components.IconCircle
import com.nucleus.rupiku.ui.components.KeypadFunction
import com.nucleus.rupiku.ui.components.NoticeBox
import com.nucleus.rupiku.ui.components.OutlineButton
import com.nucleus.rupiku.ui.components.PrimaryButton
import com.nucleus.rupiku.ui.components.RupiKuTextField
import com.nucleus.rupiku.ui.components.SegmentedControl
import com.nucleus.rupiku.ui.components.SelectField
import com.nucleus.rupiku.ui.components.StepBottomSheet
import com.nucleus.rupiku.ui.components.TopBar
import com.nucleus.rupiku.ui.model.available
import com.nucleus.rupiku.ui.model.fundSourceOptions
import com.nucleus.rupiku.ui.model.labelOf
import com.nucleus.rupiku.ui.sample.SampleData
import com.nucleus.rupiku.ui.theme.RupiKuColors
import com.nucleus.rupiku.ui.theme.RupiKuText
import com.nucleus.rupiku.ui.theme.RupiKuTheme
import com.nucleus.rupiku.ui.theme.RupiKuTokens
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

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

    HeaderSheetLayout(
        modifier = modifier,
        header = { TransactionFormHeader(state, onEvent) },
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Lg),
        ) {
            when {
                state.type == TransactionType.TRANSFER -> TransferBody(state, onEvent)
                state.isEditing -> EditTransactionBody(state, onEvent)
                state.type == TransactionType.EXPENSE -> ExpenseCategoryBody(state, onEvent)
                state.type == TransactionType.INCOME -> IncomeBody(state, dateLabel, onEvent)
            }
            Spacer(Modifier.navigationBarsPadding().height(RupiKuTokens.Space.Xxl))
        }
    }

    TransactionFormSheets(state, dateLabel, onEvent)

    if (state.datePickerOpen) {
        TransactionDatePicker(
            date = state.date,
            onPick = { onEvent(TransactionFormEvent.DatePicked(it)) },
            onDismiss = { onEvent(TransactionFormEvent.DateDismissed) },
        )
    }
}

@Composable
private fun TransactionFormHeader(state: TransactionFormUiState, onEvent: (TransactionFormEvent) -> Unit) {
    TopBar(
        title = if (state.isEditing) "Ubah transaksi" else "Catat transaksi",
        onBack = { onEvent(TransactionFormEvent.Back) },
        actions = if (state.isEditing) {
            { CircleIconButton(Icons.Rounded.Delete, "Hapus transaksi", { onEvent(TransactionFormEvent.DeleteClicked) }) }
        } else {
            null
        },
    )
    SegmentedControl(
        options = TransactionType.entries.map { it.label },
        selectedIndex = state.type.ordinal,
        onSelect = { onEvent(TransactionFormEvent.TypeSelected(TransactionType.entries[it])) },
        dark = true,
        modifier = Modifier.padding(top = RupiKuTokens.Space.Lg),
    )
    if (state.type == TransactionType.TRANSFER || state.isEditing) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(top = RupiKuTokens.Space.Lg)
                .clip(RoundedCornerShape(RupiKuTokens.Radius.Md))
                .clickable(role = Role.Button, onClickLabel = "Ubah nominal") {
                    onEvent(TransactionFormEvent.AmountClicked)
                }
                .padding(vertical = RupiKuTokens.Space.Sm),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("Nominal", style = RupiKuText.Label14, color = RupiKuColors.GlassText)
            Text(
                state.amountValue.toRupiah(),
                style = RupiKuText.Display28,
                color = RupiKuColors.White,
                modifier = Modifier.padding(top = RupiKuTokens.Space.Xs),
            )
        }
    }
}

@Composable
private fun ExpenseCategoryBody(state: TransactionFormUiState, onEvent: (TransactionFormEvent) -> Unit) {
    Text("Pilih kategori", style = RupiKuText.Title18, color = RupiKuColors.Ink)
    CategoryTileGrid(
        onSelect = { onEvent(TransactionFormEvent.CategorySelected(it)) },
        isSelected = { it == state.category },
    )
}

@Composable
private fun IncomeBody(state: TransactionFormUiState, dateLabel: String, onEvent: (TransactionFormEvent) -> Unit) {
    Text("Pemasukan", style = RupiKuText.Title18, color = RupiKuColors.Ink)
    AmountDisplay(
        expression = state.amount,
        leading = { CircleIconButton(Icons.Rounded.PhotoCamera, "Foto struk", { onEvent(TransactionFormEvent.ReceiptClicked) }) },
    )
    RupiKuTextField(
        value = state.note,
        onValueChange = { onEvent(TransactionFormEvent.NoteChanged(it)) },
        placeholder = "Catatan",
        trailingIcon = Icons.Rounded.Edit,
    )
    AmountKeypad(
        onKey = { onEvent(TransactionFormEvent.KeypadPressed(it)) },
        function = KeypadFunction.Date(dateLabel) { onEvent(TransactionFormEvent.DateClicked) },
    )
    PrimaryButton(
        text = "Selesai",
        onClick = { onEvent(TransactionFormEvent.AmountDone) },
        enabled = state.amountValue > 0,
    )
}

@Composable
private fun TransferBody(state: TransactionFormUiState, onEvent: (TransactionFormEvent) -> Unit) {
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
    PrimaryButton(
        text = if (state.isEditing) "Simpan perubahan" else "Pindahkan",
        onClick = { onEvent(TransactionFormEvent.SaveClicked) },
        enabled = state.canSave,
    )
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
    PrimaryButton(
        text = "Simpan perubahan",
        onClick = { onEvent(TransactionFormEvent.SaveClicked) },
        enabled = state.canSave,
    )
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

@Composable
private fun TransactionFormSheets(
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
                amountLeading = { CircleIconButton(Icons.Rounded.PhotoCamera, "Foto struk", { onEvent(TransactionFormEvent.ReceiptClicked) }) },
                below = {
                    RupiKuTextField(
                        value = state.note,
                        onValueChange = { onEvent(TransactionFormEvent.NoteChanged(it)) },
                        placeholder = "Catatan",
                        trailingIcon = Icons.Rounded.Edit,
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
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(RupiKuTokens.Radius.Lg))
                .background(RupiKuColors.Note)
                .padding(horizontal = RupiKuTokens.Space.Lg, vertical = RupiKuTokens.Space.Md),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Md),
        ) {
            if (category != null) {
                CategoryIcon(category)
            } else {
                IconCircle(Icons.Rounded.Payments)
            }
            Text(
                "${category?.label ?: "Pemasukan"} · $dateLabel",
                style = RupiKuText.Body15.copy(fontWeight = FontWeight.Medium),
                color = RupiKuColors.Ink,
                modifier = Modifier.weight(1f),
            )
            Text(state.amountValue.toRupiah(), style = RupiKuText.Title16, color = RupiKuColors.Ink)
        }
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TransactionDatePicker(date: LocalDate, onPick: (LocalDate) -> Unit, onDismiss: () -> Unit) {
    val pickerState = rememberDatePickerState(
        initialSelectedDateMillis = date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    val millis = pickerState.selectedDateMillis
                    if (millis != null) {
                        onPick(Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate())
                    } else {
                        onDismiss()
                    }
                },
            ) {
                Text("OK")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Batal") }
        },
    ) {
        DatePicker(state = pickerState)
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
