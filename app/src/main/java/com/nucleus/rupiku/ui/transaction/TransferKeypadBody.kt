package com.nucleus.rupiku.ui.transaction

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nucleus.rupiku.domain.toRupiah
import com.nucleus.rupiku.ui.components.AmountDisplay
import com.nucleus.rupiku.ui.components.AmountKeypad
import com.nucleus.rupiku.ui.components.KeypadFunction
import com.nucleus.rupiku.ui.components.RupiKuTextField
import com.nucleus.rupiku.ui.components.squishyPress
import com.nucleus.rupiku.ui.components.tiltLiftCard
import com.nucleus.rupiku.ui.model.available
import com.nucleus.rupiku.ui.model.labelOf
import com.nucleus.rupiku.ui.theme.RupiKuColors
import com.nucleus.rupiku.ui.theme.RupiKuText
import com.nucleus.rupiku.ui.theme.RupiKuTokens

@Composable
internal fun TransferKeypadBody(
    state: TransactionFormUiState,
    dateLabel: String,
    onEvent: (TransactionFormEvent) -> Unit,
) {
    val sourceInsufficient = state.source != null && state.amountValue > 0 && !state.isSourceSufficient
    val samePocket = state.isSamePocket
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
        placeholder = "Catatan (opsional, maks. ${com.nucleus.rupiku.ai.MAX_NOTE_WORDS} kata)",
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
