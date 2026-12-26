package com.nucleus.rupiku.ui.transaction

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Info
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
import com.nucleus.rupiku.ui.components.NoticeBox
import com.nucleus.rupiku.ui.components.OutlineButton
import com.nucleus.rupiku.ui.components.RupiKuTextField
import com.nucleus.rupiku.ui.components.StepBottomSheet
import com.nucleus.rupiku.ui.theme.RupiKuColors
import com.nucleus.rupiku.ui.theme.RupiKuText
import com.nucleus.rupiku.ui.theme.RupiKuTokens
import kotlin.math.abs

/** Foto struk untuk dicocokkan; diketuk untuk melihatnya selebar layar. */
@Composable
internal fun ReceiptPhoto(photo: ImageBitmap) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    Image(
        bitmap = photo,
        contentDescription = "Foto struk",
        contentScale = if (expanded) ContentScale.FillWidth else ContentScale.Fit,
        modifier = Modifier
            .fillMaxWidth()
            .then(if (expanded) Modifier else Modifier.height(220.dp))
            .clip(RoundedCornerShape(RupiKuTokens.Radius.Xl))
            .background(RupiKuColors.Note)
            .clickable(onClickLabel = if (expanded) "Kecilkan foto" else "Perbesar foto", role = Role.Button) {
                expanded = !expanded
            },
    )
}

/** Barang di struk: bisa diubah, ditambah, dan dihapus. [onItem] null = tambah barang. */
@Composable
internal fun ReceiptItems(items: List<ReceiptItem>, amount: Long, onItem: (Int?) -> Unit) {
    val shape = RoundedCornerShape(RupiKuTokens.Radius.Xl)
    val total = items.sumOf { it.total }
    Column(verticalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Sm)) {
        FieldLabel("Barang di struk")
        if (items.isNotEmpty()) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(RupiKuColors.White)
                    .border(1.dp, RupiKuColors.Line, shape),
            ) {
                items.forEachIndexed { index, item ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = RupiKuTokens.Size.MinTouch)
                            .clickable(onClickLabel = "Ubah barang", role = Role.Button) { onItem(index) }
                            .padding(horizontal = RupiKuTokens.Space.Lg, vertical = RupiKuTokens.Space.Sm),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Md),
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(item.name, style = RupiKuText.Body15, color = RupiKuColors.Ink)
                            Text(
                                "${item.quantity} × ${item.unitPrice.toRupiah()}",
                                style = RupiKuText.Small12,
                                color = RupiKuColors.Secondary,
                            )
                        }
                        Text(item.total.toRupiah(), style = RupiKuText.Body15.copy(fontWeight = FontWeight.SemiBold), color = RupiKuColors.Ink)
                    }
                }
                Row(
                    Modifier
                        .fillMaxWidth()
                        .background(RupiKuColors.Note)
                        .semantics(mergeDescendants = true) {}
                        .padding(horizontal = RupiKuTokens.Space.Lg, vertical = RupiKuTokens.Space.Md),
                ) {
                    Text("Total barang", style = RupiKuText.Caption13, color = RupiKuColors.Secondary, modifier = Modifier.weight(1f))
                    Text(total.toRupiah(), style = RupiKuText.Caption13.copy(fontWeight = FontWeight.SemiBold), color = RupiKuColors.Ink)
                }
            }
        }
        OutlineButton("Tambah barang", { onItem(null) })
        if (items.isNotEmpty() && amount > 0 && total != amount) {
            NoticeBox(
                "Selisih ${abs(total - amount).toRupiah()} dengan nominal transaksi, misalnya karena diskon, pajak, atau ongkir.",
                color = RupiKuColors.Secondary,
                icon = Icons.Rounded.Info,
            )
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
