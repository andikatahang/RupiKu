package com.nucleus.rupiku.ui.asset

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nucleus.rupiku.domain.toRupiah
import com.nucleus.rupiku.ui.components.CircleIconButton
import com.nucleus.rupiku.ui.components.NoticeBox
import com.nucleus.rupiku.ui.components.RupiKuTextField
import com.nucleus.rupiku.ui.components.squishyClickable
import com.nucleus.rupiku.ui.home.dashedBorder
import com.nucleus.rupiku.ui.model.PocketDraft
import com.nucleus.rupiku.ui.model.UNALLOCATED
import com.nucleus.rupiku.ui.model.allocationRemainder
import com.nucleus.rupiku.ui.theme.RupiKuColors
import com.nucleus.rupiku.ui.theme.RupiKuText
import com.nucleus.rupiku.ui.theme.RupiKuTokens

/** Isian kantong untuk Tambah aset langkah 3 (AsetKantongF) dan Atur kantong (AturKantongF). */
@Composable
fun PocketAllocationEditor(
    total: Long,
    pockets: List<PocketDraft>,
    onNameChange: (Int, String) -> Unit,
    onAmountChange: (Int, Long) -> Unit,
    onAdd: () -> Unit,
    onRemove: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val remainder = allocationRemainder(total, pockets)
    val over = remainder < 0
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Lg)) {
        pockets.forEachIndexed { index, pocket ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Md)) {
                RupiKuTextField(pocket.name, { onNameChange(index, it) }, Modifier.weight(1f), placeholder = "Nama kantong")
                RupiKuTextField(
                    value = if (pocket.amount == 0L) "" else pocket.amount.toRupiah(),
                    placeholder = "Rp0",
                    cursorAtEnd = true,
                    onValueChange = { onAmountChange(index, it.filter(Char::isDigit).toLongOrNull() ?: 0L) },
                    modifier = Modifier.width(RupiKuTokens.Asset.PocketAmountWidth),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    isError = over && index == pockets.lastIndex,
                )
                if (pockets.size > 1) {
                    CircleIconButton(
                        Icons.Rounded.Close, "Hapus kantong", { onRemove(index) },
                        size = RupiKuTokens.Size.CloseButton, containerColor = RupiKuColors.IconBg,
                    )
                }
            }
        }
        Row(
            Modifier
                .fillMaxWidth()
                .height(RupiKuTokens.Size.Control)
                .clip(RoundedCornerShape(RupiKuTokens.Radius.Md))
                .squishyClickable(onClick = onAdd)
                .dashedBorder(RupiKuTokens.Radius.Md, 1.5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Sm, Alignment.CenterHorizontally),
        ) {
            Icon(Icons.Rounded.Add, null, tint = RupiKuColors.Ink, modifier = Modifier.size(RupiKuTokens.Asset.StatusIcon))
            Text("Tambah kantong", style = RupiKuText.LabelStrong14, color = RupiKuColors.Ink)
        }
        val tone = if (over) RupiKuColors.Error else RupiKuColors.Ink
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(RupiKuTokens.Radius.Lg))
                .background(if (over) RupiKuColors.ErrorTint else RupiKuColors.Note)
                .padding(horizontal = RupiKuTokens.Space.Lg, vertical = RupiKuTokens.Space.Md),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(UNALLOCATED, style = RupiKuText.Label14, color = tone)
            Text(remainder.toRupiah(), style = RupiKuText.Body15.copy(fontWeight = FontWeight.Bold), color = tone)
        }
        if (over) NoticeBox("Saldo kantong tidak bisa melebihi saldo total.", color = RupiKuColors.Error)
    }
}
