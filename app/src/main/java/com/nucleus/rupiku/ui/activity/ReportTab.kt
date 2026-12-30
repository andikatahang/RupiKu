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
import androidx.compose.foundation.layout.fillMaxHeight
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
import com.nucleus.rupiku.ui.components.CategoryIcon
import com.nucleus.rupiku.ui.components.DonutIcon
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
            verticalArrangement = Arrangement.spacedBy(20.dp),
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
                    InteractiveReportDonut(
                        data = data,
                        range = state.reportRange,
                        selectedKey = activeKey,
                        onSelectSlice = { onEvent(ActivityEvent.ReportSliceSelected(it)) },
                    )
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

            if (state.selectedReportSliceKey == null) {
                val currentData = remember(
                    state.reportChartKind,
                    state.report,
                    state.incomeReport,
                    state.reportDates,
                    state.transactions,
                    state.assets,
                ) {
                    buildChartData(state, state.reportChartKind)
                }
                ReportInsightsSection(
                    data = currentData,
                    onSelectSlice = { onEvent(ActivityEvent.ReportSliceSelected(it)) },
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
                kind = targetKind,
                previousLabel = data.previousLabel,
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
private fun ReportInsightsSection(
    data: ReportChartData,
    onSelectSlice: (String) -> Unit,
) {
    Column(
        Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ReportSavingsBanner(data)

        // Baris 1: Jumlah transaksi & Rata-rata harian total
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ReportMetricCard(
                label = "Jumlah transaksi",
                value = data.transactionCount.toString(),
                subtitle = "transaksi di ${data.periodLabel}",
                modifier = Modifier.weight(1f),
            )
            ReportMetricCard(
                label = "Rata-rata harian",
                value = data.dailyAverage.toRupiah(),
                subtitle = "per hari (${data.daysInPeriod} hari)",
                modifier = Modifier.weight(1f),
            )
        }

        // Baris 2: Perbandingan kategori vs periode sebelumnya (indikator + / -)
        if (data.hasPreviousCategoryData && data.previousLabel != null) {
            val isExpense = data.kind == ReportChartKind.EXPENSE
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                ReportCategoryDeltaCard(
                    accentColor = RupiKuColors.Safe,
                    delta = data.mostSaved,
                    previousLabel = data.previousLabel,
                    emptyText = if (isExpense) "Belum ada penurunan" else "Belum ada kenaikan",
                    onSelectSlice = onSelectSlice,
                    modifier = Modifier.weight(1f),
                )
                ReportCategoryDeltaCard(
                    accentColor = RupiKuColors.Error,
                    delta = data.mostOverspent,
                    previousLabel = data.previousLabel,
                    emptyText = if (isExpense) "Belum ada kenaikan" else "Belum ada penurunan",
                    onSelectSlice = onSelectSlice,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun ReportSavingsBanner(data: ReportChartData) {
    val net = data.netSavings ?: return
    val diff = net.diffFromPrevious
    val prevLabel = net.previousLabel
    val isGood = when {
        diff != null -> diff > 0L
        else -> net.currentNet >= 0L && net.currentIncome > 0L
    }
    val isBad = when {
        diff != null -> diff < 0L
        else -> net.currentNet < 0L
    }
    val accent = when {
        isGood -> RupiKuColors.Safe
        isBad -> RupiKuColors.Error
        else -> RupiKuColors.Secondary
    }
    val bgColor = when {
        isGood -> RupiKuColors.Safe.copy(alpha = 0.09f)
        isBad -> RupiKuColors.Error.copy(alpha = 0.08f)
        else -> RupiKuColors.Note
    }
    val pillBg = when {
        isGood -> RupiKuColors.Safe.copy(alpha = 0.14f)
        isBad -> RupiKuColors.Error.copy(alpha = 0.14f)
        else -> RupiKuColors.Line
    }
    val title = when {
        diff != null && diff > 0L -> "Hemat dari ${prevLabel ?: "bulan lalu"}"
        diff != null && diff < 0L -> "Lebih boros dari ${prevLabel ?: "bulan lalu"}"
        diff != null -> "Sisa uang sama dengan ${prevLabel ?: "bulan lalu"}"
        net.savingsRatePercent != null && net.currentNet >= 0L -> "Menyisihkan ${net.savingsRatePercent}% pemasukan"
        else -> "Pengeluaran melebihi pemasukan"
    }
    val subtitle = when {
        net.currentIncome > 0L && net.currentNet >= 0L ->
            "Sisa ${net.currentNet.toRupiah()} dari pemasukan ${net.currentIncome.toRupiah()}"
        net.currentNet < 0L ->
            "Selisih -${abs(net.currentNet).toRupiah()} di ${data.periodLabel}"
        else ->
            "Sisa uang ${net.currentNet.toRupiah()} di ${data.periodLabel}"
    }
    val amountText = when {
        diff != null && diff > 0L -> abs(diff).toRupiah()
        diff != null && diff < 0L -> "-${abs(diff).toRupiah()}"
        diff != null -> "Rp0"
        else -> if (net.currentNet >= 0L) net.currentNet.toRupiah() else "-${abs(net.currentNet).toRupiah()}"
    }
    val badgeText = when {
        net.diffPercent != null -> {
            val sign = if (net.diffPercent > 0) "+" else if (net.diffPercent < 0) "-" else ""
            "$sign${formatPercent(abs(net.diffPercent), 1)}"
        }
        net.savingsRatePercent != null && net.currentNet >= 0L -> "${net.savingsRatePercent}%"
        else -> null
    }
    val icon = if (isGood) Icons.AutoMirrored.Rounded.TrendingUp else Icons.AutoMirrored.Rounded.TrendingDown
    val shape = RoundedCornerShape(18.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(bgColor)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(pillBg),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = RupiKuText.Small12.copy(fontWeight = FontWeight.SemiBold),
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                subtitle,
                style = RupiKuText.Small12,
                color = RupiKuColors.Secondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(
                amountText,
                style = RupiKuText.Body15.copy(fontWeight = FontWeight.Bold),
                color = accent,
                maxLines = 1,
            )
            badgeText?.let { pct ->
                Text(
                    pct,
                    style = RupiKuText.Small12.copy(fontWeight = FontWeight.SemiBold),
                    color = accent,
                    modifier = Modifier
                        .padding(top = 2.dp)
                        .clip(CircleShape)
                        .background(pillBg)
                        .padding(horizontal = 7.dp, vertical = 1.dp),
                )
            }
        }
    }
}

@Composable
private fun ReportMetricCard(
    label: String,
    value: String,
    subtitle: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier
            .clip(RoundedCornerShape(18.dp))
            .background(RupiKuColors.Note)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            label,
            style = RupiKuText.Small12,
            color = RupiKuColors.Secondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            value,
            style = RupiKuText.Title16.copy(fontWeight = FontWeight.Bold),
            color = RupiKuColors.Ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            subtitle,
            style = RupiKuText.Small12,
            color = RupiKuColors.Secondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ReportCategoryDeltaCard(
    accentColor: androidx.compose.ui.graphics.Color,
    delta: ReportCategoryDelta?,
    previousLabel: String,
    emptyText: String,
    onSelectSlice: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(18.dp)
    val clickableModifier = if (delta?.sliceKey != null) {
        Modifier.squishyClickable(onClick = { onSelectSlice(delta.sliceKey) })
    } else {
        Modifier
    }
    Column(
        modifier
            .clip(shape)
            .background(RupiKuColors.Note)
            .then(clickableModifier)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (delta == null) {
            Text(
                "—",
                style = RupiKuText.LabelStrong14,
                color = RupiKuColors.Ink,
            )
            Text(
                emptyText,
                style = RupiKuText.Small12,
                color = RupiKuColors.Secondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                Box(
                    Modifier
                        .size(26.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(accentColor.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center,
                ) {
                    when (val icon = delta.icon) {
                        is DonutIcon.OfCategory -> CategoryIcon(icon.category, size = 18.dp)
                        is DonutIcon.OfAsset -> Icon(icon.source.icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(15.dp))
                        is DonutIcon.Arrow -> Icon(icon.icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(14.dp))
                    }
                }
                Text(
                    delta.label,
                    style = RupiKuText.LabelStrong14,
                    color = RupiKuColors.Ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            val sign = if (delta.deltaAmount > 0L) "+" else "-"
            Text(
                "$sign${abs(delta.deltaAmount).toRupiah()} vs $previousLabel",
                style = RupiKuText.Small12.copy(fontWeight = FontWeight.Medium),
                color = accentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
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
                if (active != null) {
                    Text(
                        text = "${active.percent}% · ${active.transactions.size} transaksi",
                        style = RupiKuText.Small12,
                        color = RupiKuColors.Secondary,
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
    Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
        Text(
            "Rincian kategori",
            style = RupiKuText.Caption13.copy(fontWeight = FontWeight.SemiBold),
            color = RupiKuColors.Secondary,
        )
        slices.forEachIndexed { index, slice ->
            val progress = (slice.percent / 100f).coerceIn(0f, 1f)
            Column(
                Modifier
                    .fillMaxWidth()
                    .fadeUpReveal(index)
                    .clip(RoundedCornerShape(12.dp))
                    .squishyClickable(onClick = { onSelectSlice(slice.key) })
                    .padding(vertical = 2.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(RupiKuColors.Note),
                        contentAlignment = Alignment.Center,
                    ) {
                        DonutSliceIcon(slice, size = 20.dp)
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                slice.label,
                                style = RupiKuText.LabelStrong14,
                                color = RupiKuColors.Ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (index == 0) {
                                Text(
                                    "Terbesar",
                                    style = RupiKuText.Small12.copy(fontWeight = FontWeight.SemiBold),
                                    color = RupiKuColors.Secondary,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(RupiKuColors.Note)
                                        .padding(horizontal = 7.dp, vertical = 1.dp),
                                )
                            }
                        }
                        Text(
                            "${slice.transactions.size} transaksi",
                            style = RupiKuText.Small12,
                            color = RupiKuColors.Secondary,
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            slice.amount.toRupiah(),
                            style = RupiKuText.LabelStrong14,
                            color = RupiKuColors.Ink,
                        )
                        Text(
                            "${slice.percent}%",
                            style = RupiKuText.Small12.copy(fontWeight = FontWeight.Medium),
                            color = RupiKuColors.Secondary,
                        )
                    }
                }
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(CircleShape)
                        .background(RupiKuColors.Note),
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth(progress)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .background(slice.color),
                    )
                }
            }
        }
    }
}

@Composable
private fun ReportSliceDetailSection(
    slice: ReportDonutSlice,
    kind: ReportChartKind,
    previousLabel: String?,
    state: ActivityUiState,
    onShowAll: () -> Unit,
) {
    val avgPerTx = if (slice.transactions.isNotEmpty()) slice.amount / slice.transactions.size else 0L
    val isExpense = kind == ReportChartKind.EXPENSE
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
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
                style = RupiKuText.Small12.copy(fontWeight = FontWeight.SemiBold),
                color = RupiKuColors.BlueLight,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(RupiKuColors.BlueLight.copy(alpha = 0.10f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.Button,
                        onClick = onShowAll,
                    )
                    .padding(horizontal = 14.dp, vertical = 7.dp),
            )
        }

        // Ringkasan mini khusus kategori terpilih
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ReportMetricCard(
                label = "Rata-rata / transaksi",
                value = avgPerTx.toRupiah(),
                subtitle = "${slice.percent}% dari total bulan",
                modifier = Modifier.weight(1f),
            )
            val delta = slice.deltaFromPrevious
            val prevText = previousLabel ?: "bulan lalu"
            val deltaValue = when {
                delta == null -> "—"
                delta == 0L -> "Rp0"
                delta > 0L -> "+${delta.toRupiah()}"
                else -> "-${abs(delta).toRupiah()}"
            }
            val deltaSub = when {
                delta == null -> "Belum ada pembanding"
                delta == 0L -> "sama dengan $prevText"
                isExpense && delta < 0L -> "lebih hemat dari $prevText"
                isExpense -> "lebih tinggi dari $prevText"
                delta > 0L -> "naik dari $prevText"
                else -> "turun dari $prevText"
            }
            val deltaColor = when {
                delta == null || delta == 0L -> RupiKuColors.Ink
                (isExpense && delta < 0L) || (!isExpense && delta > 0L) -> RupiKuColors.Safe
                else -> RupiKuColors.Error
            }
            Column(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(18.dp))
                    .background(RupiKuColors.Note)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text("Vs $prevText", style = RupiKuText.Small12, color = RupiKuColors.Secondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(deltaValue, style = RupiKuText.Title16.copy(fontWeight = FontWeight.Bold), color = deltaColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(deltaSub, style = RupiKuText.Small12, color = RupiKuColors.Secondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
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
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                slice.transactions.forEachIndexed { index, tx ->
                    val shape = RoundedCornerShape(18.dp)
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .fadeUpReveal(index)
                            .clip(shape)
                            .background(RupiKuColors.Note)
                            .padding(horizontal = 16.dp, vertical = 10.dp),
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
