package com.nucleus.rupiku.ui.transaction

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CloseFullscreen
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.nucleus.rupiku.ai.ReceiptItem
import com.nucleus.rupiku.domain.toRupiah
import com.nucleus.rupiku.ui.components.DangerButton
import com.nucleus.rupiku.ui.components.FieldLabel
import com.nucleus.rupiku.ui.components.LocalSheetDismiss
import com.nucleus.rupiku.ui.components.RupiKuTextField
import com.nucleus.rupiku.ui.components.StepBottomSheet
import com.nucleus.rupiku.ui.theme.RupiKuColors
import com.nucleus.rupiku.ui.theme.RupiKuText
import com.nucleus.rupiku.ui.theme.RupiKuTokens
import kotlin.math.abs

/** Kartu terpadu foto struk (thumbnail ringkas bisa diperbesar) dan daftar barang struk. */
@Composable
internal fun UnifiedReceiptCard(
    photo: ImageBitmap?,
    items: List<ReceiptItem>,
    showsItems: Boolean,
    amount: Long,
    onItem: (Int?) -> Unit,
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val shape = RoundedCornerShape(20.dp)
    val total = items.sumOf { it.total }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(RupiKuColors.White)
                .border(1.dp, RupiKuColors.Line, shape),
        ) {
            if (photo != null) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .background(RupiKuColors.Note)
                        .clickable(
                            onClickLabel = if (expanded) "Ringkas foto struk" else "Perbesar foto struk",
                            role = Role.Button,
                        ) { expanded = !expanded }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (!expanded) {
                        Image(
                            bitmap = photo,
                            contentDescription = "Thumbnail foto struk",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(44.dp, 54.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(RupiKuColors.White)
                                .border(1.dp, RupiKuColors.Line, RoundedCornerShape(10.dp)),
                        )
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            if (showsItems && items.isNotEmpty()) "Struk & Rincian Barang (${items.size})" else "Foto struk",
                            style = RupiKuText.Caption13.copy(fontWeight = FontWeight.Bold),
                            color = RupiKuColors.Ink,
                        )
                        Text(
                            if (expanded) "Ketuk untuk ringkas foto struk" else "Ketuk untuk perbesar foto struk",
                            style = RupiKuText.Small12,
                            color = RupiKuColors.Secondary,
                        )
                    }
                    Box(
                        Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(RupiKuColors.White)
                            .border(1.dp, RupiKuColors.Line, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            if (expanded) Icons.Rounded.CloseFullscreen else Icons.Rounded.OpenInFull,
                            contentDescription = null,
                            tint = RupiKuColors.Ink,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
                if (expanded) {
                    Box(Modifier.fillMaxWidth().height(1.dp).background(RupiKuColors.RowDivider))
                    Image(
                        bitmap = photo,
                        contentDescription = "Foto struk diperbesar",
                        contentScale = ContentScale.FillWidth,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(RupiKuColors.Note)
                            .clickable(onClickLabel = "Ringkas foto struk", role = Role.Button) { expanded = false }
                            .padding(12.dp)
                            .clip(RoundedCornerShape(14.dp)),
                    )
                }
            }

            if (showsItems) {
                items.forEachIndexed { index, item ->
                    if (index > 0) Box(Modifier.fillMaxWidth().padding(horizontal = 14.dp).height(1.dp).background(RupiKuColors.RowDivider))
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = RupiKuTokens.Size.MinTouch)
                            .clickable(onClickLabel = "Ubah barang", role = Role.Button) { onItem(index) }
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(item.name, style = RupiKuText.LabelStrong14, color = RupiKuColors.Ink)
                            Text(
                                "${item.quantity} × ${item.unitPrice.toRupiah()}",
                                style = RupiKuText.Small12,
                                color = RupiKuColors.Secondary,
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(item.total.toRupiah(), style = RupiKuText.LabelStrong14, color = RupiKuColors.Ink)
                            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = RupiKuColors.Secondary, modifier = Modifier.size(18.dp))
                        }
                    }
                }
                Box(Modifier.fillMaxWidth().height(1.dp).background(RupiKuColors.RowDivider))
                Row(
                    Modifier
                        .fillMaxWidth()
                        .background(RupiKuColors.Note)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(Modifier.semantics(mergeDescendants = true) {}, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (items.isNotEmpty()) {
                            Text("Total barang", style = RupiKuText.Small12, color = RupiKuColors.Secondary)
                            Text(total.toRupiah(), style = RupiKuText.Small12.copy(fontWeight = FontWeight.Bold), color = RupiKuColors.Ink)
                        } else {
                            Text("Belum ada rincian barang", style = RupiKuText.Small12, color = RupiKuColors.Secondary)
                        }
                    }
                    Row(
                        Modifier
                            .clip(CircleShape)
                            .clickable(role = Role.Button) { onItem(null) }
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, tint = RupiKuColors.BlueLight, modifier = Modifier.size(16.dp))
                        Text("Tambah barang", style = RupiKuText.Small12.copy(fontWeight = FontWeight.Bold), color = RupiKuColors.BlueLight)
                    }
                }
            }
        }

        if (showsItems && items.isNotEmpty() && amount > 0 && total != amount) {
            Row(
                Modifier.padding(horizontal = 4.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Rounded.Info, contentDescription = null, tint = RupiKuColors.Secondary, modifier = Modifier.padding(top = 1.dp).size(15.dp))
                Text(
                    "Selisih ${abs(total - amount).toRupiah()} dengan nominal transaksi (misalnya pajak, diskon, atau ongkir).",
                    style = RupiKuText.Small12,
                    color = RupiKuColors.Secondary,
                )
            }
        }
    }
}

@Composable
internal fun ReceiptItemSheet(form: ItemForm, onEvent: (TransactionFormEvent) -> Unit) {
    val numbers = KeyboardOptions(keyboardType = KeyboardType.Number)
    fun change(new: ItemForm) = onEvent(TransactionFormEvent.ItemFormChanged(new))
    StepBottomSheet(
        title = if (form.index == null) "Tambah barang" else "Ubah barang",
        onClose = { onEvent(TransactionFormEvent.CloseSheet) },
        primaryLabel = "Simpan barang",
        primaryEnabled = form.item != null,
        onPrimary = { onEvent(TransactionFormEvent.ItemSaved) },
        secondary = if (form.index == null) {
            null
        } else {
            {
                val dismissSheet = LocalSheetDismiss.current
                DangerButton("Hapus barang", { dismissSheet { onEvent(TransactionFormEvent.ItemDeleted) } })
            }
        },
    ) {
        FieldLabel("Nama barang")
        RupiKuTextField(form.name, { change(form.copy(name = it)) }, placeholder = "Misalnya: Indomie")
        Row(horizontalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Md)) {
            Column(Modifier.weight(0.4f), verticalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Sm)) {
                FieldLabel("Jumlah")
                RupiKuTextField(form.quantity, { change(form.copy(quantity = it)) }, placeholder = "1", keyboardOptions = numbers)
            }
            Column(Modifier.weight(0.6f), verticalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Sm)) {
                FieldLabel("Harga satuan (Rp)")
                RupiKuTextField(form.unitPrice, { change(form.copy(unitPrice = it)) }, placeholder = "0", keyboardOptions = numbers)
            }
        }
        form.item?.let { Text("Total ${it.total.toRupiah()}", style = RupiKuText.Caption13, color = RupiKuColors.Secondary) }
    }
}
