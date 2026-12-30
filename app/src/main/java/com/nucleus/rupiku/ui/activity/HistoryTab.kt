package com.nucleus.rupiku.ui.activity

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nucleus.rupiku.domain.IndoDate
import com.nucleus.rupiku.domain.TransactionType
import com.nucleus.rupiku.domain.toRupiah
import com.nucleus.rupiku.ui.components.TransactionRow
import com.nucleus.rupiku.ui.components.fadeUpReveal
import com.nucleus.rupiku.ui.theme.RupiKuColors
import com.nucleus.rupiku.ui.theme.RupiKuText
import com.nucleus.rupiku.ui.theme.RupiKuTokens

/** Isi tab Riwayat pada LazyColumn Aktivitas: line chart tren (Pengeluaran/Pemasukan), tab teks garis bawah, strip filter aktif, dan daftar harian. */
fun LazyListScope.historyTabItems(state: ActivityUiState, onEvent: (ActivityEvent) -> Unit) {
    val trend = buildActivityTrend(state)
    if (trend != null) {
        item(key = "trend_chart") {
            ActivityTrendCard(trend)
        }
    }

    item(key = "quick_type") {
        HistoryTypeTabs(
            selected = state.quickType,
            onSelect = { onEvent(ActivityEvent.QuickTypeSelected(it)) },
        )
    }

    if (state.detailFilterCount > 0 && state.detailFilterSummary.isNotBlank()) {
        item(key = "active_filter_strip") {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(RupiKuColors.Note)
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    Modifier.weight(1f).padding(end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Filter: ", style = RupiKuText.Small12, color = RupiKuColors.Secondary)
                    Text(
                        state.detailFilterSummary,
                        style = RupiKuText.Small12.copy(fontWeight = FontWeight.Bold),
                        color = RupiKuColors.Ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    "Hapus",
                    style = RupiKuText.Small12.copy(fontWeight = FontWeight.Bold),
                    color = RupiKuColors.Ink,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(role = Role.Button) { onEvent(ActivityEvent.ClearDetailFilters) }
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                )
            }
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

@Composable
private fun HistoryTypeTabs(
    selected: TransactionType?,
    onSelect: (TransactionType?) -> Unit,
) {
    val tabs = listOf(
        null to "Semua",
        TransactionType.EXPENSE to "Keluar",
        TransactionType.INCOME to "Masuk",
        TransactionType.TRANSFER to "Pindah",
    )
    val selectedIndex = tabs.indexOfFirst { it.first == selected }.coerceAtLeast(0)
    Column(Modifier.fillMaxWidth()) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val tabWidth = maxWidth / tabs.size
            val indicatorWidth = tabWidth * 0.64f
            val indicatorOffset by animateDpAsState(
                targetValue = tabWidth * selectedIndex + (tabWidth - indicatorWidth) / 2,
                animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow),
                label = "history_type_indicator",
            )
            Column(Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth()) {
                    tabs.forEach { (type, label) ->
                        val active = selected == type
                        val interaction = remember { MutableInteractionSource() }
                        val textColor by animateColorAsState(
                            targetValue = if (active) RupiKuColors.Ink else RupiKuColors.Secondary,
                            animationSpec = tween(180),
                            label = "history_tab_text",
                        )
                        Box(
                            Modifier
                                .weight(1f)
                                .clickable(
                                    interactionSource = interaction,
                                    indication = null,
                                    role = Role.Tab,
                                    onClick = { onSelect(type) },
                                )
                                .padding(top = 6.dp, bottom = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                label,
                                style = RupiKuText.Label14.copy(fontWeight = if (active) FontWeight.Bold else FontWeight.Medium),
                                color = textColor,
                            )
                        }
                    }
                }
                Box(Modifier.fillMaxWidth().height(2.4.dp)) {
                    Box(
                        Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(RupiKuColors.RowDivider),
                    )
                    Box(
                        Modifier
                            .offset(x = indicatorOffset)
                            .width(indicatorWidth)
                            .height(2.4.dp)
                            .clip(CircleShape)
                            .background(RupiKuColors.Ink),
                    )
                }
            }
        }
    }
}
