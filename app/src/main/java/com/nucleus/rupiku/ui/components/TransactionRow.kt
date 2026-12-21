package com.nucleus.rupiku.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import com.nucleus.rupiku.R
import com.nucleus.rupiku.domain.IndoDate
import com.nucleus.rupiku.domain.TransactionType
import com.nucleus.rupiku.domain.toRupiah
import com.nucleus.rupiku.ui.model.AssetUi
import com.nucleus.rupiku.ui.model.TransactionUi
import com.nucleus.rupiku.ui.model.labelOf
import com.nucleus.rupiku.ui.theme.RupiKuColors
import com.nucleus.rupiku.ui.theme.RupiKuText
import com.nucleus.rupiku.ui.theme.RupiKuTokens

/** Baris transaksi di Riwayat, Detail aset, dan Detail bajet (papan RiwayatF). */
@Composable
fun TransactionRow(
    transaction: TransactionUi,
    assets: List<AssetUi>,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    showDate: Boolean = false,
) {
    val source = assets.labelOf(transaction.source)
    val title = when (transaction.type) {
        TransactionType.EXPENSE, TransactionType.INCOME -> transaction.category?.label ?: transaction.type.label
        TransactionType.TRANSFER -> transaction.type.label
    }
    val place = when (transaction.type) {
        TransactionType.TRANSFER -> "$source → ${transaction.target?.let(assets::labelOf).orEmpty()}"
        else -> source
    }
    val subtitle = listOfNotNull(
        transaction.note.takeIf { it.isNotBlank() },
        place,
        if (showDate) IndoDate.short(transaction.date) else null,
    ).joinToString(" · ")
    val amount = when (transaction.type) {
        TransactionType.EXPENSE -> (-transaction.amount).toRupiah()
        TransactionType.INCOME -> "+" + transaction.amount.toRupiah()
        TransactionType.TRANSFER -> transaction.amount.toRupiah()
    }
    ListRow(
        title = title,
        subtitle = subtitle,
        onClick = onClick,
        modifier = modifier,
        leading = {
            val category = transaction.category
            when {
                category != null -> CategoryIcon(category)
                transaction.type == TransactionType.TRANSFER -> Image(
                    painterResource(R.drawable.ic_pindah_dana),
                    contentDescription = null,
                    modifier = Modifier.size(RupiKuTokens.Size.ListIcon),
                )
                else -> Image(
                    painterResource(R.drawable.ic_pemasukan),
                    contentDescription = null,
                    modifier = Modifier.size(RupiKuTokens.Size.ListIcon),
                )
            }
        },
        trailing = { Text(amount, style = RupiKuText.Body15, color = RupiKuColors.Ink) },
    )
}
