package com.nucleus.rupiku.ui.transaction

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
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
import com.nucleus.rupiku.ui.components.FabMorphMotion
import com.nucleus.rupiku.ui.components.FieldLabel
import com.nucleus.rupiku.ui.components.HeaderBackButton
import com.nucleus.rupiku.ui.components.HeaderIconButton
import com.nucleus.rupiku.ui.components.HeaderSheetLayout
import com.nucleus.rupiku.ui.components.KeypadFunction
import com.nucleus.rupiku.ui.components.NoticeBox
import com.nucleus.rupiku.ui.components.PrimaryButton
import com.nucleus.rupiku.ui.components.RupiKuDatePicker
import com.nucleus.rupiku.ui.components.RupiKuTextField
import com.nucleus.rupiku.ui.components.SegmentedControl
import com.nucleus.rupiku.ui.components.SelectField
import com.nucleus.rupiku.ui.components.TopBar
import com.nucleus.rupiku.ui.components.squishyClickable
import com.nucleus.rupiku.ui.components.squishyPress
import com.nucleus.rupiku.ui.components.tiltLiftCard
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
    morphMotion: FabMorphMotion = FabMorphMotion.Settled,
) {
    val dateLabel = if (state.date == today) "Hari ini" else IndoDate.short(state.date)
    val slideOffsetPx = with(LocalDensity.current) { 18.dp.roundToPx() }

    HeaderSheetLayout(
        modifier = modifier,
        headerModifier = Modifier.graphicsLayer {
            alpha = morphMotion.headerAlpha
            translationY = morphMotion.headerTranslationY
        },
        sheetModifier = Modifier.graphicsLayer {
            translationY = morphMotion.sheetTranslationY
        },
        sharedSheetKey = null,
        header = { TransactionFormHeader(state, onEvent) },
    ) {
        AnimatedContent(
            targetState = state.type,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    alpha = morphMotion.contentAlpha
                    scaleX = morphMotion.contentScale
                    scaleY = morphMotion.contentScale
                    translationY = morphMotion.contentTranslationY
                },
            transitionSpec = {
                val forward = targetState.ordinal > initialState.ordinal
                val enter = fadeIn(tween(durationMillis = 190, delayMillis = 55, easing = FastOutSlowInEasing)) +
                    slideInHorizontally(tween(durationMillis = 220, delayMillis = 55, easing = FastOutSlowInEasing)) {
                        if (forward) slideOffsetPx else -slideOffsetPx
                    }
                val exit = fadeOut(tween(durationMillis = 110))
                (enter togetherWith exit).using(SizeTransform(clip = false))
            },
            label = "transaction_type_body",
        ) { type ->
            val isIncomeTab = !state.isEditing && type == TransactionType.INCOME
            val tabPrimaryLabel = when {
                isIncomeTab -> "Selesai"
                type == TransactionType.TRANSFER -> if (state.isEditing) "Simpan perubahan" else "Pindahkan"
                state.isEditing -> "Simpan perubahan"
                else -> null
            }
            val tabPrimaryEnabled = if (isIncomeTab) state.amountValue > 0 else state.canSave
            val tabOnPrimary: () -> Unit = if (isIncomeTab) {
                { onEvent(TransactionFormEvent.AmountDone) }
            } else {
                { onEvent(TransactionFormEvent.SaveClicked) }
            }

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
                        )
                        .then(if (tabPrimaryLabel == null) Modifier.navigationBarsPadding() else Modifier),
                    verticalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Md),
                ) {
                    when {
                        !state.isEditing && type == TransactionType.TRANSFER -> TransferKeypadBody(state, dateLabel, onEvent)
                        type == TransactionType.TRANSFER -> EditTransferBody(state, onEvent)
                        state.isEditing -> EditTransactionBody(state, onEvent)
                        type == TransactionType.EXPENSE -> ExpenseCategoryBody(state, onEvent)
                        type == TransactionType.INCOME -> IncomeBody(state, dateLabel, onEvent)
                    }
                    if (tabPrimaryLabel == null) Spacer(Modifier.height(RupiKuTokens.Space.Lg))
                }
                if (tabPrimaryLabel != null) {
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
                            text = tabPrimaryLabel,
                            onClick = tabOnPrimary,
                            enabled = tabPrimaryEnabled,
                            morphOnClick = !isIncomeTab,
                        )
                    }
                }
            }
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
private fun TransactionFormHeader(state: TransactionFormUiState, onEvent: (TransactionFormEvent) -> Unit) {
    if (state.isEditing) {
        TopBar(
            title = "Ubah transaksi",
            onBack = { onEvent(TransactionFormEvent.Back) },
            actions = {
                HeaderIconButton(
                    Icons.Rounded.Delete,
                    "Hapus transaksi",
                    { onEvent(TransactionFormEvent.DeleteClicked) },
                    iconSize = 24.dp,
                )
            },
        )
    } else {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Sm),
        ) {
            HeaderBackButton(onClick = { onEvent(TransactionFormEvent.Back) })
            Text(
                "Catat transaksi",
                style = RupiKuText.Title18,
                color = RupiKuColors.HeaderText,
                modifier = Modifier.weight(1f).semantics { heading() },
            )
            GlassHeaderActionButton(
                icon = Icons.Rounded.PhotoCamera,
                contentDescription = "Foto atau pilih struk",
                onClick = { onEvent(TransactionFormEvent.CameraClicked) },
            )
            GlassHeaderActionButton(
                icon = Icons.Rounded.Mic,
                contentDescription = "Catat dengan suara",
                onClick = { onEvent(TransactionFormEvent.VoiceClicked) },
            )
        }
    }
    SegmentedControl(
        options = TransactionType.entries.map { it.label },
        selectedIndex = state.type.ordinal,
        onSelect = { onEvent(TransactionFormEvent.TypeSelected(TransactionType.entries[it])) },
        dark = true,
        modifier = Modifier.padding(top = RupiKuTokens.Space.Md),
    )
    if (state.isEditing) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(top = RupiKuTokens.Space.Md)
                .clip(RoundedCornerShape(RupiKuTokens.Radius.Md))
                .squishyClickable(onClickLabel = "Ubah nominal") {
                    onEvent(TransactionFormEvent.AmountClicked)
                }
                .padding(vertical = RupiKuTokens.Space.Sm),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("Nominal", style = RupiKuText.Label14, color = RupiKuColors.GlassText)
            Text(
                state.amountValue.toRupiah(),
                style = RupiKuText.Display28,
                color = RupiKuColors.HeaderText,
                modifier = Modifier.padding(top = RupiKuTokens.Space.Xs),
            )
        }
    }
}

@Composable
private fun GlassHeaderActionButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        Modifier
            .size(RupiKuTokens.Size.MinTouch)
            .squishyPress(interactionSource, isCircle = true)
            .clip(CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClickLabel = contentDescription,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.45f))
                .border(1.dp, Color.White.copy(alpha = 0.78f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                icon,
                contentDescription = contentDescription,
                tint = RupiKuColors.BlueDark,
                modifier = Modifier.size(20.dp),
            )
        }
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
        val swapInteraction = remember { MutableInteractionSource() }
        Box(
            Modifier
                .size(RupiKuTokens.Size.CloseButton)
                .squishyPress(swapInteraction, isCircle = true)
                .clip(CircleShape)
                .background(RupiKuColors.Note)
                .border(1.dp, RupiKuColors.TileBorder, CircleShape)
                .clickable(
                    interactionSource = swapInteraction,
                    indication = null,
                    role = Role.Button,
                    onClickLabel = "Tukar kantong asal dan tujuan",
                ) {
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
        height = 44.dp,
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
    val interactionSource = remember { MutableInteractionSource() }
    Column(
        modifier
            .tiltLiftCard(interactionSource = interactionSource, selected = false, shape = shape)
            .clip(shape)
            .background(bg)
            .border(1.dp, borderColor, shape)
            .clickable(interactionSource = interactionSource, indication = null, role = Role.Button, onClickLabel = caption, onClick = onClick)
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
