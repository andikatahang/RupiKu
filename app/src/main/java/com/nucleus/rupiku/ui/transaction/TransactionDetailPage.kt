package com.nucleus.rupiku.ui.transaction

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Info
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nucleus.rupiku.domain.FundSource
import com.nucleus.rupiku.domain.IndoDate
import com.nucleus.rupiku.domain.InputSource
import com.nucleus.rupiku.domain.TransactionType
import com.nucleus.rupiku.domain.toRupiah
import com.nucleus.rupiku.ui.components.CategoryIcon
import com.nucleus.rupiku.ui.components.FieldLabel
import com.nucleus.rupiku.ui.components.NoticeBox
import com.nucleus.rupiku.ui.components.OutlineButton
import com.nucleus.rupiku.ui.components.PrimaryButton
import com.nucleus.rupiku.ui.components.RupiKuTextField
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
 * Halaman konfirmasi dan Ubah transaksi (papan UbahTransaksiF): kartu nominal, kartu rincian, catatan, lalu tombol aksi.
 * Setiap baris membuka lembar pilihannya; jenis transaksi tidak bisa diganti di sini.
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
                    top = RupiKuTokens.Space.Xxl,
                    bottom = RupiKuTokens.Space.Md,
                ),
            verticalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Lg),
        ) {
            if (state.isReviewing) {
                if (state.missingFields.isNotEmpty()) {
                    NoticeBox("Belum terisi: ${state.missingFields.joinToString()}. Lengkapi dulu sebelum menyimpan.")
                } else {
                    NoticeBox(
                        "Cocokkan dulu isinya sebelum menyimpan.",
                        color = RupiKuColors.Secondary,
                        icon = Icons.Rounded.Info,
                    )
                }
            }
            photo?.let { ReceiptPhoto(it) }
            if (state.showsItems) ReceiptItems(state.receiptItems, state.amountValue) { onEvent(TransactionFormEvent.ItemClicked(it)) }

            AmountCard(state, onEvent)

            if (state.isReviewing && state.type != TransactionType.TRANSFER) {
                Column(verticalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Sm)) {
                    FieldLabel("Nama produk")
                    RupiKuTextField(
                        value = state.itemName,
                        onValueChange = { onEvent(TransactionFormEvent.ItemNameChanged(it)) },
                        placeholder = state.category?.label ?: "Opsional",
                    )
                }
            }

            DetailCard(state, onEvent)

            RupiKuTextField(
                value = state.note,
                onValueChange = { onEvent(TransactionFormEvent.NoteChanged(it)) },
                placeholder = "Catatan (opsional)",
                trailingIcon = Icons.Rounded.Edit,
                modifier = Modifier.fadeUpReveal(2),
            )

            if (state.isReviewing && !state.isEditing) {
                if (state.offersTransferFirst) {
                    OutlineButton("Pindah dana dulu", { onEvent(TransactionFormEvent.TransferFirstClicked) })
                }
                if (state.inputSource == InputSource.VOICE) {
                    OutlineButton("Ulangi suara", { onEvent(TransactionFormEvent.VoiceClicked) })
                }
                if (state.receiptUri != null) {
                    OutlineButton("Ganti foto struk", { onEvent(TransactionFormEvent.CameraClicked) })
                }
            }
        }

        PageActions(state, acceptsSave, onEvent)
    }
}

@Composable
private fun AmountCard(state: TransactionFormUiState, onEvent: (TransactionFormEvent) -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .fadeUpReveal(0)
            .clip(RoundedCornerShape(RupiKuTokens.Radius.Xl))
            .background(RupiKuColors.Note)
            .padding(RupiKuTokens.Space.Lg),
        verticalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Lg),
    ) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Nominal ${state.type.label.lowercase()}", style = RupiKuText.Caption13, color = RupiKuColors.Secondary)
                AnimatedContent(
                    targetState = if (state.amountValue > 0) state.amountValue.toRupiah() else "Belum terisi",
                    transitionSpec = {
                        (slideInVertically(tween(200, easing = FastOutSlowInEasing)) { 10 } + fadeIn(tween(180))) togetherWith
                            (slideOutVertically(tween(120)) { -10 } + fadeOut(tween(110)))
                    },
                    label = "edit_tx_nominal",
                ) { formatted ->
                    Text(
                        formatted,
                        style = RupiKuText.Display28,
                        color = RupiKuColors.Ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            val editInteraction = remember { MutableInteractionSource() }
            Box(
                Modifier
                    .size(44.dp)
                    .squishyPress(editInteraction, isCircle = true)
                    .clip(CircleShape)
                    .background(RupiKuColors.White)
                    .border(1.dp, RupiKuColors.TileBorder, CircleShape)
                    .clickable(
                        interactionSource = editInteraction,
                        indication = null,
                        role = Role.Button,
                        onClickLabel = "Ubah nominal",
                        onClick = { onEvent(TransactionFormEvent.AmountClicked) },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Rounded.Edit,
                    contentDescription = "Ubah nominal",
                    tint = RupiKuColors.Ink,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

/** Baris rincian sesuai jenis transaksi, dengan pemberitahuan saldo di bawahnya. */
@Composable
private fun DetailCard(state: TransactionFormUiState, onEvent: (TransactionFormEvent) -> Unit) {
    val shape = RoundedCornerShape(RupiKuTokens.Radius.Xl)
    Column(verticalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Md)) {
        Column(
            Modifier
                .fillMaxWidth()
                .fadeUpReveal(1)
                .clip(shape)
                .background(RupiKuColors.White)
                .border(1.dp, RupiKuColors.Line, shape)
                .padding(horizontal = RupiKuTokens.Space.Lg),
        ) {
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
        BalanceNotice(state)
    }
}

@Composable
private fun CategoryRow(state: TransactionFormUiState, onEvent: (TransactionFormEvent) -> Unit) {
    EditDetailRow(
        label = "Kategori",
        value = state.category?.label ?: "Pilih kategori",
        placeholder = state.category == null,
        leading = state.category?.let { { CategoryIcon(it, size = 22.dp) } },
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
private fun BalanceNotice(state: TransactionFormUiState) {
    val source = state.source
    when {
        source != null && !state.isSourceSufficient ->
            NoticeBox("Saldo ${state.assets.labelOf(source).replace(" · ", " ")} tidak cukup.", color = RupiKuColors.Error)
        state.type != TransactionType.TRANSFER -> Unit
        state.isSamePocket -> NoticeBox("Kantong asal dan tujuan harus berbeda.", color = RupiKuColors.Error)
        else -> NoticeBox("Pindah dana tidak dihitung sebagai pengeluaran.", color = RupiKuColors.Secondary, icon = Icons.Rounded.Info)
    }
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
                top = RupiKuTokens.Space.Sm,
                bottom = RupiKuTokens.Space.Md,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Md),
    ) {
        if (state.isEditing) {
            val deleteInteraction = remember { MutableInteractionSource() }
            Box(
                Modifier
                    .size(50.dp)
                    .squishyPress(deleteInteraction, isCircle = true)
                    .clip(CircleShape)
                    .background(RupiKuColors.ErrorTint)
                    .border(1.dp, RupiKuColors.Error.copy(alpha = 0.18f), CircleShape)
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
        }

        if (!state.isEditing) {
            OutlineButton("Batal", { onEvent(TransactionFormEvent.CancelClicked) }, Modifier.weight(0.45f))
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
                    // Baris yang hanya dibaca: label dan nilainya diucapkan sekaligus, bukan sebagai tombol.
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
