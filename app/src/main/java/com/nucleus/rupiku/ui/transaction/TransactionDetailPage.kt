package com.nucleus.rupiku.ui.transaction

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nucleus.rupiku.ai.MAX_NOTE_WORDS
import com.nucleus.rupiku.ai.countNoteWords
import com.nucleus.rupiku.domain.FundSource
import com.nucleus.rupiku.domain.IndoDate
import com.nucleus.rupiku.domain.TransactionType
import com.nucleus.rupiku.domain.toRupiah
import com.nucleus.rupiku.ui.components.CategoryIcon
import com.nucleus.rupiku.ui.components.NoticeBox
import com.nucleus.rupiku.ui.components.PrimaryButton
import com.nucleus.rupiku.ui.components.fadeUpReveal
import com.nucleus.rupiku.ui.components.squishyClickable
import com.nucleus.rupiku.ui.components.squishyPress
import com.nucleus.rupiku.ui.model.available
import com.nucleus.rupiku.ui.model.labelOf
import com.nucleus.rupiku.ui.theme.RupiKuColors
import com.nucleus.rupiku.ui.theme.RupiKuText
import com.nucleus.rupiku.ui.theme.RupiKuTokens
import kotlinx.coroutines.delay

/** Ketukan ganda pada "Lanjut" tidak boleh mengenai tombol simpan yang muncul di tempat yang sama. */
private const val REVIEW_TAP_GUARD_MS = 400L

/**
 * Halaman konfirmasi dan Ubah transaksi: nominal tampil di Hero Header, lalu peringatan kontekstual (bila perlu),
 * kartu struk & barang terpadu, kartu rincian terpadu (termasuk nama produk), catatan, dan bilah aksi bawah.
 */
@Composable
internal fun TransactionDetailPage(
    state: TransactionFormUiState,
    photo: ImageBitmap?,
    onEvent: (TransactionFormEvent) -> Unit,
) {
    var acceptsSave by remember { mutableStateOf(false) }
    LaunchedEffect(state.isReviewing) {
        if (state.isReviewing) {
            acceptsSave = false
            delay(REVIEW_TAP_GUARD_MS)
        }
        acceptsSave = true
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
                    top = RupiKuTokens.Space.Lg,
                    bottom = RupiKuTokens.Space.Md,
                ),
            verticalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Md),
        ) {
            ContextualAlerts(state, onEvent)

            if (photo != null || state.showsItems) {
                UnifiedReceiptCard(
                    photo = photo,
                    items = state.receiptItems,
                    showsItems = state.showsItems,
                    amount = state.amountValue,
                    onItem = { onEvent(TransactionFormEvent.ItemClicked(it)) },
                )
            }

            DetailCard(state, onEvent)

            NoteField(
                value = state.note,
                onValueChange = { onEvent(TransactionFormEvent.NoteChanged(it)) },
                modifier = Modifier.fadeUpReveal(2),
            )
        }

        Box(Modifier.fillMaxWidth().height(1.dp).background(RupiKuColors.RowDivider))
        PageActions(state, acceptsSave, onEvent)
    }
}

@Composable
private fun ContextualAlerts(state: TransactionFormUiState, onEvent: (TransactionFormEvent) -> Unit) {
    val source = state.source
    val insufficient = source != null && !state.isSourceSufficient
    if (insufficient) {
        val label = state.assets.labelOf(source).replace(" · ", " ")
        val available = state.assets.available(source).toRupiah()
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(RupiKuColors.ErrorTint)
                .border(1.dp, RupiKuColors.Error.copy(alpha = 0.2f), RoundedCornerShape(18.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Icon(
                    Icons.Rounded.Warning,
                    contentDescription = null,
                    tint = RupiKuColors.Error,
                    modifier = Modifier.padding(top = 1.dp).size(18.dp),
                )
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        "Saldo $label tidak cukup",
                        style = RupiKuText.Caption13.copy(fontWeight = FontWeight.Bold),
                        color = RupiKuColors.Error,
                    )
                    Text(
                        "Saldo tersedia $available. Ganti sumber dana atau pindahkan saldo dulu.",
                        style = RupiKuText.Small12,
                        color = RupiKuColors.Error,
                    )
                }
            }
            if (state.isReviewing && !state.isEditing && state.offersTransferFirst) {
                val interaction = remember { MutableInteractionSource() }
                Row(
                    Modifier
                        .padding(start = 28.dp)
                        .squishyPress(interaction)
                        .clip(CircleShape)
                        .background(RupiKuColors.White)
                        .border(1.dp, RupiKuColors.Error.copy(alpha = 0.35f), CircleShape)
                        .clickable(
                            interactionSource = interaction,
                            indication = null,
                            role = Role.Button,
                            onClick = { onEvent(TransactionFormEvent.TransferFirstClicked) },
                        )
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(Icons.Rounded.SwapHoriz, contentDescription = null, tint = RupiKuColors.Error, modifier = Modifier.size(15.dp))
                    Text("Pindah dana dulu", style = RupiKuText.Small12.copy(fontWeight = FontWeight.Bold), color = RupiKuColors.Error)
                }
            }
        }
    } else if (state.isReviewing && state.missingFields.isNotEmpty()) {
        NoticeBox("Belum terisi: ${state.missingFields.joinToString()}. Lengkapi dulu sebelum menyimpan.")
    } else if (state.type == TransactionType.TRANSFER && state.isSamePocket) {
        NoticeBox("Kantong asal dan tujuan harus berbeda.", color = RupiKuColors.Error)
    } else if (state.type == TransactionType.TRANSFER) {
        NoticeBox("Pindah dana tidak dihitung sebagai pengeluaran.", color = RupiKuColors.Secondary, icon = Icons.Rounded.Info)
    }
}

/** Baris rincian terpadu sesuai jenis transaksi, termasuk Nama produk di bagian atas saat konfirmasi. */
@Composable
private fun DetailCard(state: TransactionFormUiState, onEvent: (TransactionFormEvent) -> Unit) {
    val shape = RoundedCornerShape(RupiKuTokens.Radius.Xl)
    Column(
        Modifier
            .fillMaxWidth()
            .fadeUpReveal(1)
            .clip(shape)
            .background(RupiKuColors.White)
            .border(1.dp, RupiKuColors.Line, shape)
            .padding(horizontal = RupiKuTokens.Space.Lg),
    ) {
        if (state.isReviewing && state.type != TransactionType.TRANSFER) {
            ItemNameInlineRow(
                value = state.itemName,
                placeholder = state.category?.label ?: "Opsional",
                onValueChange = { onEvent(TransactionFormEvent.ItemNameChanged(it)) },
            )
            EditDetailDivider()
        }
        when (state.type) {
            TransactionType.EXPENSE -> {
                CategoryRow(state, onEvent)
                EditDetailRow(
                    label = "Bajet",
                    value = state.selectedBudget?.name ?: if (state.needsBudget) "Pilih bajet" else "-",
                    supporting = state.selectedBudget?.remainingLabel,
                    placeholder = state.needsBudget,
                    onClick = { onEvent(TransactionFormEvent.BudgetClicked) }.takeIf { state.budgetOptions.isNotEmpty() },
                )
                EditDetailDivider()
                SourceRow("Sumber dana", state, onEvent)
            }

            TransactionType.INCOME -> {
                CategoryRow(state, onEvent)
                SourceRow("Masuk ke", state, onEvent)
            }

            TransactionType.TRANSFER -> {
                SourceRow("Dari kantong", state, onEvent)
                PocketRow("Ke kantong", state.target, state, isError = state.isSamePocket) {
                    onEvent(TransactionFormEvent.TargetClicked)
                }
            }
        }
        EditDetailRow(
            label = "Tanggal",
            value = IndoDate.full(state.date),
            onClick = { onEvent(TransactionFormEvent.DateClicked) },
        )
    }
}

@Composable
private fun ItemNameInlineRow(value: String, placeholder: String, onValueChange: (String) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = RupiKuTokens.Size.RowSingle)
            .padding(vertical = RupiKuTokens.Space.Md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Md),
    ) {
        Text("Nama produk", style = RupiKuText.Body15, color = RupiKuColors.Secondary)
        Row(
            Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End),
        ) {
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = RupiKuText.Body15.copy(
                    fontWeight = FontWeight.SemiBold,
                    color = RupiKuColors.Ink,
                    textAlign = TextAlign.End,
                ),
                cursorBrush = SolidColor(RupiKuColors.Ink),
                modifier = Modifier.weight(1f),
                decorationBox = { inner ->
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                        if (value.isEmpty()) {
                            Text(placeholder, style = RupiKuText.Body15, color = RupiKuColors.Placeholder, maxLines = 1)
                        }
                        inner()
                    }
                },
            )
            Icon(Icons.Rounded.Edit, contentDescription = null, tint = RupiKuColors.Secondary, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
private fun NoteField(value: String, onValueChange: (String) -> Unit, modifier: Modifier = Modifier) {
    val words = countNoteWords(value)
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(RupiKuColors.Note)
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = RupiKuText.Body15.copy(color = RupiKuColors.Ink),
                cursorBrush = SolidColor(RupiKuColors.Ink),
                modifier = Modifier.weight(1f),
                decorationBox = { inner ->
                    if (value.isEmpty()) {
                        Text("Catatan (opsional, maks. $MAX_NOTE_WORDS kata)", style = RupiKuText.Body15, color = RupiKuColors.Placeholder)
                    }
                    inner()
                },
            )
            Icon(Icons.Rounded.Edit, contentDescription = null, tint = RupiKuColors.Secondary, modifier = Modifier.size(18.dp))
        }
        if (words > 0) {
            Text(
                "$words/$MAX_NOTE_WORDS kata",
                style = RupiKuText.Small12,
                color = if (words >= MAX_NOTE_WORDS) RupiKuColors.Warning else RupiKuColors.Secondary,
                modifier = Modifier.align(Alignment.End).padding(end = 4.dp),
            )
        }
    }
}

@Composable
private fun CategoryRow(state: TransactionFormUiState, onEvent: (TransactionFormEvent) -> Unit) {
    EditDetailRow(
        label = "Kategori",
        value = state.category?.label ?: "Pilih kategori",
        placeholder = state.category == null,
        leading = state.category?.let { { CategoryIcon(it, size = 24.dp) } },
        onClick = { onEvent(TransactionFormEvent.CategoryFieldClicked) },
    )
    EditDetailDivider()
}

@Composable
private fun SourceRow(label: String, state: TransactionFormUiState, onEvent: (TransactionFormEvent) -> Unit) =
    PocketRow(label, state.source, state, isError = state.source != null && !state.isSourceSufficient) {
        onEvent(TransactionFormEvent.SourceClicked)
    }

@Composable
private fun PocketRow(label: String, pocket: FundSource?, state: TransactionFormUiState, isError: Boolean, onClick: () -> Unit) {
    EditDetailRow(
        label = label,
        value = pocket?.let(state.assets::labelOf) ?: "Pilih kantong",
        supporting = pocket?.let { state.assets.available(it).toRupiah() },
        placeholder = pocket == null,
        isError = isError,
        onClick = onClick,
    )
    EditDetailDivider()
}

@Composable
private fun PageActions(state: TransactionFormUiState, acceptsSave: Boolean, onEvent: (TransactionFormEvent) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(
                start = RupiKuTokens.Space.Screen,
                end = RupiKuTokens.Space.Screen,
                top = RupiKuTokens.Space.Md,
                bottom = RupiKuTokens.Space.Md,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (state.isEditing) {
            val deleteInteraction = remember { MutableInteractionSource() }
            Box(
                Modifier
                    .size(50.dp)
                    .squishyPress(deleteInteraction, isCircle = true)
                    .clip(CircleShape)
                    .background(RupiKuColors.ErrorTint)
                    .clickable(
                        interactionSource = deleteInteraction,
                        indication = null,
                        role = Role.Button,
                        onClickLabel = "Hapus transaksi",
                        onClick = { onEvent(TransactionFormEvent.DeleteClicked) },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Rounded.Delete,
                    contentDescription = "Hapus transaksi",
                    tint = RupiKuColors.Error,
                    modifier = Modifier.size(22.dp),
                )
            }
        } else {
            val cancelInteraction = remember { MutableInteractionSource() }
            Box(
                Modifier
                    .weight(0.42f)
                    .height(50.dp)
                    .squishyPress(cancelInteraction)
                    .clip(CircleShape)
                    .background(RupiKuColors.Note)
                    .clickable(
                        interactionSource = cancelInteraction,
                        indication = null,
                        role = Role.Button,
                        onClick = { onEvent(TransactionFormEvent.CancelClicked) },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text("Batal", style = RupiKuText.LabelStrong14, color = RupiKuColors.Ink)
            }
        }

        PrimaryButton(
            text = when {
                state.isEditing -> "Simpan perubahan"
                state.type == TransactionType.EXPENSE -> "Simpan pengeluaran"
                state.type == TransactionType.INCOME -> "Simpan pemasukan"
                else -> "Pindahkan"
            },
            onClick = { if (acceptsSave) onEvent(TransactionFormEvent.SaveClicked) },
            enabled = state.canSave,
            morphOnClick = true,
            morphStatus = state.saveStatus,
            onMorphErrorSettled = { onEvent(TransactionFormEvent.SaveSettled) },
            onMorphSuccessSettled = { onEvent(TransactionFormEvent.SaveSettled) },
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun EditDetailRow(
    label: String,
    value: String,
    onClick: (() -> Unit)?,
    supporting: String? = null,
    placeholder: Boolean = false,
    isError: Boolean = false,
    leading: (@Composable () -> Unit)? = null,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = RupiKuTokens.Size.RowSingle)
            .then(
                if (onClick != null) {
                    Modifier.squishyClickable(onClickLabel = "Ubah $label", onClick = onClick)
                } else {
                    Modifier.semantics(mergeDescendants = true) {}
                },
            )
            .padding(vertical = RupiKuTokens.Space.Md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Md),
    ) {
        Text(
            label,
            style = RupiKuText.Body15,
            color = if (isError) RupiKuColors.Error else RupiKuColors.Secondary,
        )
        Row(
            Modifier.weight(1f),
            horizontalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Xs, Alignment.End),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            leading?.invoke()
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    value,
                    style = RupiKuText.Body15.copy(fontWeight = if (placeholder) FontWeight.Normal else FontWeight.SemiBold),
                    color = when {
                        isError -> RupiKuColors.Error
                        placeholder -> RupiKuColors.Placeholder
                        else -> RupiKuColors.Ink
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (supporting != null) {
                    Text(
                        supporting,
                        style = RupiKuText.Small12,
                        color = if (isError) RupiKuColors.Error else RupiKuColors.Secondary,
                        maxLines = 1,
                    )
                }
            }
            if (onClick != null) {
                Icon(
                    Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = if (isError) RupiKuColors.Error else RupiKuColors.Secondary,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
private fun EditDetailDivider() {
    Box(Modifier.fillMaxWidth().height(1.dp).background(RupiKuColors.RowDivider))
}
