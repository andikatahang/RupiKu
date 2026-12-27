package com.nucleus.rupiku.ui.activity

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.nucleus.rupiku.domain.formatPercent
import com.nucleus.rupiku.domain.toRupiah
import com.nucleus.rupiku.ui.components.DonutSliceIcon
import com.nucleus.rupiku.ui.components.DonutStyle
import com.nucleus.rupiku.ui.components.InteractiveDonut
import com.nucleus.rupiku.ui.components.MorphDotIndicator
import com.nucleus.rupiku.ui.components.TransactionRow
import com.nucleus.rupiku.ui.components.fadeUpReveal
import com.nucleus.rupiku.ui.components.horizontalSwipe
import com.nucleus.rupiku.ui.components.squishyClickable
import com.nucleus.rupiku.ui.model.ReportRange
import com.nucleus.rupiku.ui.theme.RupiKuColors
import com.nucleus.rupiku.ui.theme.RupiKuText
import com.nucleus.rupiku.ui.theme.RupiKuTokens
import kotlin.math.abs

/** Isi tab Laporan pada LazyColumn Aktivitas (papan LaporanF) dengan dua Circle Chart interaktif (read-only). */
fun LazyListScope.reportTabItems(state: ActivityUiState, onEvent: (ActivityEvent) -> Unit) {
    item(key = "report_interactive_stage") {
        val kinds = ReportChartKind.entries
        var slideDirection by remember { mutableIntStateOf(1) }

        fun selectKind(index: Int, direction: Int) {
            val safeIdx = ((index % kinds.size) + kinds.size) % kinds.size
            val next = kinds[safeIdx]
            if (next != state.reportChartKind) {
                slideDirection = direction
                onEvent(ActivityEvent.ReportChartKindSelected(next))
            }
        }

        Column(
            Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Md),
        ) {
            // Area chart bisa digeser kiri/kanan, diikuti dot-pill morph + panah ‹ › yang tetap diam di tempat.
            Column(
                Modifier
                    .fillMaxWidth()
                    .horizontalSwipe(state.reportChartKind) { direction ->
                        selectKind(state.reportChartKind.ordinal + direction, direction)
                    },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Sm),
            ) {
                AnimatedContent(
                    targetState = state.reportChartKind,
                    transitionSpec = {
                        val forward = slideDirection >= 0
                        val slideSpec = tween<IntOffset>(240, easing = FastOutSlowInEasing)
                        val fadeSpec = tween<Float>(200)
                        val enter = slideInHorizontally(slideSpec) { if (forward) it / 4 else -it / 4 } + fadeIn(fadeSpec)
                        val exit = slideOutHorizontally(slideSpec) { if (forward) -it / 4 else it / 4 } + fadeOut(fadeSpec)
                        (enter togetherWith exit).using(SizeTransform(clip = false))
                    },
                    label = "report_chart_kind_switch",
                ) { kind ->
                    val data = remember(
                        kind,
                        state.report,
                        state.incomeReport,
                        state.reportDates,
                        state.transactions,
                        state.assets,
                    ) {
                        buildChartData(state, kind)
                    }
                    val activeKey = if (kind == state.reportChartKind) state.selectedReportSliceKey else null
                    Column(
                        Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Sm),
                    ) {
                        ReportComparisonBanner(data)
                        InteractiveReportDonut(
                            data = data,
                            range = state.reportRange,
                            selectedKey = activeKey,
                            onSelectSlice = { onEvent(ActivityEvent.ReportSliceSelected(it)) },
                        )
                    }
                }

                MorphDotIndicator(
                    count = kinds.size,
                    selectedIndex = state.reportChartKind.ordinal,
                    onSelect = { idx -> selectKind(idx, if (idx >= state.reportChartKind.ordinal) 1 else -1) },
                    showArrows = true,
                    onPrev = { selectKind(state.reportChartKind.ordinal - 1, -1) },
                    onNext = { selectKind(state.reportChartKind.ordinal + 1, 1) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            ReportBreakdownContent(
                state = state,
                kind = state.reportChartKind,
                selectedKey = state.selectedReportSliceKey,
                slideDirection = slideDirection,
                onSelectSlice = { onEvent(ActivityEvent.ReportSliceSelected(it)) },
            )
        }
    }
}

@Composable
private fun ReportBreakdownContent(
    state: ActivityUiState,
    kind: ReportChartKind,
    selectedKey: String?,
    slideDirection: Int,
    onSelectSlice: (String?) -> Unit,
) {
    // Transisi halus saat berpindah kategori, berganti chart, atau kembali ke ringkasan semua kategori.
    AnimatedContent(
        targetState = Pair(kind, selectedKey),
        transitionSpec = {
            val switchingKind = initialState.first != targetState.first
            val sameKindSlices = if (!switchingKind) {
                buildChartData(state, targetState.first).slices
            } else {
                emptyList()
            }
            val prevIdx = sameKindSlices.indexOfFirst { it.key == initialState.second }
            val nextIdx = sameKindSlices.indexOfFirst { it.key == targetState.second }
            val horizontal = switchingKind || (prevIdx >= 0 && nextIdx >= 0)
            val forward = if (switchingKind) slideDirection >= 0 else nextIdx > prevIdx
            val enter = if (horizontal) {
                slideInHorizontally(tween(240, easing = FastOutSlowInEasing)) { if (forward) it / 6 else -it / 6 } +
                    fadeIn(tween(200))
            } else {
                slideInVertically(tween(240, easing = FastOutSlowInEasing)) { 18 } + fadeIn(tween(200))
            }
            val exit = if (horizontal) {
                slideOutHorizontally(tween(180, easing = FastOutSlowInEasing)) { if (forward) -it / 6 else it / 6 } +
                    fadeOut(tween(140))
            } else {
                slideOutVertically(tween(160, easing = FastOutSlowInEasing)) { -14 } + fadeOut(tween(130))
            }
            (enter togetherWith exit).using(SizeTransform(clip = false))
        },
        label = "report_slice_detail_list",
    ) { (targetKind, targetKey) ->
        val data = remember(
            targetKind,
            state.report,
            state.incomeReport,
            state.reportDates,
            state.transactions,
            state.assets,
        ) {
            buildChartData(state, targetKind)
        }
        val targetSlice = data.sliceOf(targetKey)
        if (targetSlice != null) {
            ReportSliceDetailSection(
                slice = targetSlice,
                state = state,
                onShowAll = { onSelectSlice(null) },
            )
        } else if (data.slices.isEmpty()) {
            Text(
                "Belum ada ${targetKind.label.lowercase()} di periode ini",
                style = RupiKuText.Body15,
                color = RupiKuColors.Secondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(vertical = RupiKuTokens.Space.Xxxl),
            )
        } else {
            ReportSliceSummaryList(
                slices = data.slices,
                onSelectSlice = { onSelectSlice(it) },
            )
        }
    }
}

@Composable
private fun ReportComparisonBanner(data: ReportChartData) {
    val change = data.changePercent ?: return
    val prevLabel = data.previousLabel ?: return
    val prevTotal = data.previousTotal ?: return
    val increased = change > 0
    val statusColor = when {
        change > 0 -> RupiKuColors.Safe
        change < 0 -> RupiKuColors.Error
        else -> RupiKuColors.Secondary
    }
    val icon = if (increased) Icons.AutoMirrored.Rounded.TrendingUp else Icons.AutoMirrored.Rounded.TrendingDown
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Xs, Alignment.CenterHorizontally),
    ) {
        Icon(icon, contentDescription = null, tint = statusColor, modifier = Modifier.size(16.dp))
        Text(
            "${formatPercent(abs(change), 1)} dari $prevLabel (${prevTotal.toRupiah()})",
            style = RupiKuText.Caption13.copy(fontWeight = FontWeight.Medium),
            color = statusColor,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun InteractiveReportDonut(
    data: ReportChartData,
    range: ReportRange,
    selectedKey: String?,
    onSelectSlice: (String?) -> Unit,
) {
    val selectedSlice = data.sliceOf(selectedKey)
    InteractiveDonut(
        slices = data.donutSlices,
        selectedKey = data.donutKeyOf(selectedKey),
        revealKey = data.kind to range,
        style = DonutStyle.Report,
        badgeDescription = { "Lihat detail ${it.label}" },
        onSelectSlice = onSelectSlice,
        modifier = Modifier.padding(vertical = RupiKuTokens.Space.Xs),
    ) {
        AnimatedContent(
            targetState = selectedSlice,
            modifier = Modifier.padding(horizontal = 42.dp),
            transitionSpec = {
                (slideInVertically(tween(220, easing = FastOutSlowInEasing)) { 10 } + fadeIn(tween(200))) togetherWith
                    (slideOutVertically(tween(130)) { -10 } + fadeOut(tween(120)))
            },
            label = "report_donut_center",
        ) { active ->
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = active?.label ?: data.totalLabel,
                    style = RupiKuText.Small12.copy(fontWeight = FontWeight.Medium),
                    color = RupiKuColors.Secondary,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = (active?.amount ?: data.total).toRupiah(),
                    style = RupiKuText.Title18.copy(fontWeight = FontWeight.Bold),
                    color = active?.color ?: RupiKuColors.BrandText,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    modifier = Modifier.padding(top = 2.dp),
                )
                if (data.slices.isNotEmpty()) {
                    Text(
                        text = if (active != null) {
                            "${active.percent}% · ${active.transactions.size} transaksi"
                        } else {
                            "Ketuk ikon untuk detail"
                        },
                        style = RupiKuText.Small12,
                        color = if (active != null) RupiKuColors.Secondary else RupiKuColors.BlueLight,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ReportSliceSummaryList(
    slices: List<ReportDonutSlice>,
    onSelectSlice: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Sm)) {
        slices.forEachIndexed { index, slice ->
            val shape = RoundedCornerShape(RupiKuTokens.Radius.Lg)
            Row(
                Modifier
                    .fillMaxWidth()
                    .fadeUpReveal(index)
                    .clip(shape)
                    .background(RupiKuColors.White)
                    .border(1.dp, RupiKuColors.Line, shape)
                    .squishyClickable(onClick = { onSelectSlice(slice.key) })
                    .padding(horizontal = RupiKuTokens.Space.Md, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Sm),
            ) {
                Box(
                    Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(slice.color),
                )
                Box(
                    Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(RupiKuColors.Note),
                    contentAlignment = Alignment.Center,
                ) {
                    DonutSliceIcon(slice)
                }
                Row(
                    Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Xs),
                ) {
                    Text(
                        slice.label,
                        style = RupiKuText.Body15.copy(fontWeight = FontWeight.Medium),
                        color = RupiKuColors.Ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (index == 0) {
                        Text(
                            "Terbesar",
                            style = RupiKuText.Small12.copy(fontWeight = FontWeight.SemiBold),
                            color = RupiKuColors.Ink,
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(RupiKuColors.Note)
                                .padding(horizontal = RupiKuTokens.Space.Sm, vertical = 2.dp),
                        )
                    }
                }
                Text(
                    "${slice.amount.toRupiah()} · ${slice.percent}%",
                    style = RupiKuText.LabelStrong14,
                    color = RupiKuColors.Ink,
                )
            }
        }
    }
}

@Composable
private fun ReportSliceDetailSection(
    slice: ReportDonutSlice,
    state: ActivityUiState,
    onShowAll: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Sm)) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Sm),
            ) {
                Box(Modifier.size(10.dp).clip(CircleShape).background(slice.color))
                Text(
                    "Detail ${slice.label} (${slice.transactions.size})",
                    style = RupiKuText.Title16,
                    color = RupiKuColors.Ink,
                )
            }
            Text(
                "← Semua",
                style = RupiKuText.LabelStrong14,
                color = RupiKuColors.BlueLight,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.Button,
                        onClick = onShowAll,
                    )
                    .padding(horizontal = RupiKuTokens.Space.Sm, vertical = RupiKuTokens.Space.Xs),
            )
        }

        if (slice.transactions.isEmpty()) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(RupiKuTokens.Radius.Lg))
                    .background(RupiKuColors.EmptyCard)
                    .padding(vertical = RupiKuTokens.Space.Xxl),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    "Belum ada detail transaksi untuk ${slice.label}.",
                    style = RupiKuText.Caption13,
                    color = RupiKuColors.Secondary,
                )
            }
        } else {
            // Halaman Laporan hanya baca-saja (read-only) dari riwayat Aktivitas; tidak membuka form Ubah transaksi.
            Column(verticalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Sm)) {
                slice.transactions.forEachIndexed { index, tx ->
                    val shape = RoundedCornerShape(RupiKuTokens.Radius.Lg)
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .fadeUpReveal(index)
                            .clip(shape)
                            .background(RupiKuColors.White)
                            .border(1.dp, RupiKuColors.Line, shape)
                            .padding(horizontal = RupiKuTokens.Space.Md),
                    ) {
                        TransactionRow(
                            transaction = tx,
                            assets = state.assets,
                            onClick = null,
                            showDate = true,
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(RupiKuTokens.Space.Xs))
    }
}
