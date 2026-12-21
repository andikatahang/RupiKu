package com.nucleus.rupiku.ui.activity

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.nucleus.rupiku.domain.IndoDate
import com.nucleus.rupiku.domain.TransactionType
import com.nucleus.rupiku.domain.toRupiah
import com.nucleus.rupiku.ui.components.SegmentedControl
import com.nucleus.rupiku.ui.components.TransactionRow
import com.nucleus.rupiku.ui.components.fadeUpReveal
import com.nucleus.rupiku.ui.theme.RupiKuColors
import com.nucleus.rupiku.ui.theme.RupiKuText
import com.nucleus.rupiku.ui.theme.RupiKuTokens

/** Isi tab Riwayat pada LazyColumn Aktivitas (papan RiwayatF). */
fun LazyListScope.historyTabItems(state: ActivityUiState, onEvent: (ActivityEvent) -> Unit) {
    item(key = "quick_type") {
        val options = listOf("Semua") + TransactionType.entries.map { it.label }
        val icons = listOf(
            Icons.Rounded.Apps,
            Icons.Rounded.Remove,
            Icons.Rounded.Add,
            Icons.Rounded.SwapHoriz,
        )
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            SegmentedControl(
                options = options,
                icons = icons,
                selectedIndex = state.quickType?.let { it.ordinal + 1 } ?: 0,
                onSelect = { index ->
                    val type = if (index == 0) null else TransactionType.entries[index - 1]
                    onEvent(ActivityEvent.QuickTypeSelected(type))
                },
                modifier = Modifier.width(240.dp),
                height = 40.dp,
                outerRadius = RupiKuTokens.Radius.Xl,
                innerRadius = 20.dp,
                fillWidth = false,
            )
        }
    }

    if (state.history.isEmpty()) {
        item(key = "history_empty") {
            Text(
                "Belum ada transaksi untuk filter ini.",
                style = RupiKuText.Body15,
                color = RupiKuColors.Secondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(vertical = RupiKuTokens.Space.Xxxl),
            )
        }
    } else {
        var revealIdx = 0
        state.history.forEach { group ->
            // Header tanggal berbagi indeks dengan transaksi pertamanya agar tidak membuang jeda 50ms kosong.
            val startIdx = revealIdx
            revealIdx += group.items.size.coerceAtLeast(1)
            item(key = "day_${group.date}") {
                Row(
                    Modifier.fillMaxWidth().padding(top = RupiKuTokens.Space.Xs).fadeUpReveal(startIdx),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(IndoDate.withDay(group.date), style = RupiKuText.LabelStrong14, color = RupiKuColors.Secondary)
                    if (group.expenseTotal > 0L) {
                        Text((-group.expenseTotal).toRupiah(), style = RupiKuText.Label14, color = RupiKuColors.Secondary)
                    }
                }
            }
            itemsIndexed(group.items, key = { _, it -> "tx_${it.id}" }) { index, tx ->
                TransactionRow(
                    transaction = tx,
                    assets = state.assets,
                    onClick = { onEvent(ActivityEvent.TransactionClicked(tx.id)) },
                    modifier = Modifier.fadeUpReveal(startIdx + index),
                )
            }
        }
    }
}
