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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.nucleus.rupiku.ai.ReceiptItem
import com.nucleus.rupiku.domain.toRupiah
import com.nucleus.rupiku.ui.components.FieldLabel
import com.nucleus.rupiku.ui.theme.RupiKuColors
import com.nucleus.rupiku.ui.theme.RupiKuText
import com.nucleus.rupiku.ui.theme.RupiKuTokens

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

/** Item yang terbaca dari struk, hanya untuk diperiksa. */
@Composable
internal fun ReceiptItems(items: List<ReceiptItem>) {
    val shape = RoundedCornerShape(RupiKuTokens.Radius.Xl)
    Column(verticalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Sm)) {
        FieldLabel("Item di struk")
        Column(
            Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(RupiKuColors.White)
                .border(1.dp, RupiKuColors.Line, shape)
                .padding(RupiKuTokens.Space.Lg),
            verticalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Sm),
        ) {
            items.forEach { item ->
                Row(
                    Modifier.semantics(mergeDescendants = true) {},
                    horizontalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Md),
                ) {
                    Text(item.name, style = RupiKuText.Caption13, color = RupiKuColors.Secondary, modifier = Modifier.weight(1f))
                    Text(item.amount.toRupiah(), style = RupiKuText.Caption13, color = RupiKuColors.Ink)
                }
            }
        }
    }
}
