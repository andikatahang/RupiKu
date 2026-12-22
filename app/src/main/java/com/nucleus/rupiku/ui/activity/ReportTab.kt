package com.nucleus.rupiku.ui.activity

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.nucleus.rupiku.domain.Category
import com.nucleus.rupiku.domain.TransactionType
import com.nucleus.rupiku.domain.formatPercent
import com.nucleus.rupiku.domain.toRupiah
import com.nucleus.rupiku.ui.components.CategoryIcon
import com.nucleus.rupiku.ui.components.MorphDotIndicator
import com.nucleus.rupiku.ui.components.TransactionRow
import com.nucleus.rupiku.ui.components.fadeUpReveal
import com.nucleus.rupiku.ui.components.squishyClickable
import com.nucleus.rupiku.ui.model.AssetSource
import com.nucleus.rupiku.ui.model.ReportRange
import com.nucleus.rupiku.ui.model.TransactionUi
import com.nucleus.rupiku.ui.theme.RupiKuColors
import com.nucleus.rupiku.ui.theme.RupiKuText
import com.nucleus.rupiku.ui.theme.RupiKuTokens
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

private val ExpenseSlicePalette = listOf(
    RupiKuColors.BlueLight,   // #0177E6
    RupiKuColors.Yellow,      // #F9C23C
    Color(0xFF38BDF8),        // Bright Sky Cyan
    Color(0xFF22C57E),        // Bright Emerald
    Color(0xFFFF6B7A),        // Bright Coral
    Color(0xFFFF9F43),        // Warm Amber
)

private val IncomeSlicePalette = listOf(
    RupiKuColors.BlueLight,   // #0177E6
    Color(0xFF38BDF8),        // Bright Sky Cyan
    RupiKuColors.Yellow,      // #F9C23C
    Color(0xFF22C57E),        // Bright Emerald
)

private const val ReportMaxIndividualSlices = 4
private const val ReportSmallSliceThresholdPct = 8

private data class ReportSlice(
    val key: String,
    val label: String,
    val amount: Long,
    val percent: Int,
    val color: Color,
    val category: Category? = null,
    val assetSource: AssetSource? = null,
    val transactions: List<TransactionUi>,
)

private data class ReportChartData(
    val kind: ReportChartKind,
    val totalLabel: String,
    val total: Long,
    val previousLabel: String?,
    val previousTotal: Long?,
    val changePercent: Double?,
    val slices: List<ReportSlice>,
    val donutSlices: List<ReportSlice>,
    val othersKey: String? = null,
    val groupedChildKeys: Set<String> = emptySet(),
)

private data class GroupedDonutResult(
    val donutSlices: List<ReportSlice>,
    val othersKey: String?,
    val groupedChildKeys: Set<String>,
)

/**
 * Opsi 1 (Top 4 + Gabung "Lainnya"): menjaga cincin donut maksimal 5 irisan agar badge ikon
 * tidak pernah bertumpuk, sementara daftar kategori lengkap di bawah tetap tampil seluruhnya.
 */
private fun groupReportDonutSlices(
    raw: List<ReportSlice>,
    othersKey: String,
    othersColor: Color,
): GroupedDonutResult {
    if (raw.size <= 3) return GroupedDonutResult(raw, null, emptySet())
    val needsGrouping = raw.size > ReportMaxIndividualSlices + 1 || raw.count { it.percent < ReportSmallSliceThresholdPct } >= 2
    if (!needsGrouping) return GroupedDonutResult(raw, null, emptySet())

    val majorCount = raw.take(ReportMaxIndividualSlices).count { it.percent >= ReportSmallSliceThresholdPct }
        .coerceIn(2, (raw.size - 2).coerceAtMost(ReportMaxIndividualSlices))
    val kept = raw.take(majorCount)
    val rest = raw.drop(majorCount)
    if (rest.size < 2) return GroupedDonutResult(raw, null, emptySet())

    val restAmount = rest.sumOf { it.amount }
    val restPercent = (100 - kept.sumOf { it.percent }).coerceAtLeast(1)
    val mergedTxs = rest.flatMap { it.transactions }.sortedByDescending { it.date }
    val othersSlice = ReportSlice(
        key = othersKey,
        label = "Lainnya",
        amount = restAmount,
        percent = restPercent,
        color = othersColor,
        category = Category.LAINNYA,
        transactions = mergedTxs,
    )
    return GroupedDonutResult(
        donutSlices = kept + othersSlice,
        othersKey = othersKey,
        groupedChildKeys = rest.map { it.key }.toSet(),
    )
}

/** Isi tab Laporan pada LazyColumn Aktivitas (papan LaporanF) dengan dua Circle Chart interaktif (read-only). */
fun LazyListScope.reportTabItems(state: ActivityUiState, onEvent: (ActivityEvent) -> Unit) {
    item(key = "report_interactive_stage") {
        val kinds = ReportChartKind.entries
        var slideDirection by remember { mutableIntStateOf(1) }
        val haptic = LocalHapticFeedback.current
        val density = LocalDensity.current
        val swipeThresholdPx = with(density) { 44.dp.toPx() }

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
                    .pointerInput(state.reportChartKind) {
                        var accumulated = 0f
                        detectHorizontalDragGestures(
                            onDragStart = { accumulated = 0f },
                            onHorizontalDrag = { _, dragAmount -> accumulated += dragAmount },
                            onDragEnd = {
                                if (abs(accumulated) >= swipeThresholdPx) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    val dir = if (accumulated < 0f) 1 else -1
                                    selectKind(state.reportChartKind.ordinal + dir, dir)
                                }
                                accumulated = 0f
                            },
                            onDragCancel = { accumulated = 0f },
                        )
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

private fun buildChartData(state: ActivityUiState, kind: ReportChartKind): ReportChartData =
    if (kind == ReportChartKind.EXPENSE) expenseChartData(state) else incomeChartData(state)

private fun expenseChartData(state: ActivityUiState): ReportChartData {
    val report = state.report
    val transactions = state.reportTransactions(TransactionType.EXPENSE)
    val slices = report.items.mapIndexed { index, item ->
        ReportSlice(
            key = "exp_${item.category.key}",
            label = item.category.label,
            amount = item.amount,
            percent = item.percent,
            color = ExpenseSlicePalette[index % ExpenseSlicePalette.size],
            category = item.category,
            transactions = transactions.filter { (it.category ?: Category.LAINNYA) == item.category },
        )
    }
    val groupedDonut = groupReportDonutSlices(slices, "exp_others", ExpenseSlicePalette[4])
    return ReportChartData(
        kind = ReportChartKind.EXPENSE,
        totalLabel = "Total Pengeluaran",
        total = report.total,
        previousLabel = report.previousLabel,
        previousTotal = report.previousTotal,
        changePercent = report.changePercent,
        slices = slices,
        donutSlices = groupedDonut.donutSlices,
        othersKey = groupedDonut.othersKey,
        groupedChildKeys = groupedDonut.groupedChildKeys,
    )
}

private fun incomeChartData(state: ActivityUiState): ReportChartData {
    val report = state.incomeReport
    val transactions = state.reportTransactions(TransactionType.INCOME)
    val slices = report.items.mapIndexed { index, item ->
        ReportSlice(
            key = "inc_${item.assetId}",
            label = item.assetName,
            amount = item.amount,
            percent = item.percent,
            color = IncomeSlicePalette[index % IncomeSlicePalette.size],
            assetSource = item.source,
            transactions = transactions.filter { it.source.assetId == item.assetId },
        )
    }
    val groupedDonut = groupReportDonutSlices(slices, "inc_others", IncomeSlicePalette[3])
    val previous = report.previousTotal
    return ReportChartData(
        kind = ReportChartKind.INCOME,
        totalLabel = "Total Pemasukan",
        total = report.total,
        previousLabel = report.previousLabel,
        previousTotal = previous,
        changePercent = if (previous == 0L) null else (report.total - previous) * 100.0 / previous,
        slices = slices,
        donutSlices = groupedDonut.donutSlices,
        othersKey = groupedDonut.othersKey,
        groupedChildKeys = groupedDonut.groupedChildKeys,
    )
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
        val targetSlice = data.slices.firstOrNull { it.key == targetKey }
            ?: data.donutSlices.firstOrNull { it.key == targetKey }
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
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    var revealed by remember(data.kind, range) { mutableStateOf(false) }
    LaunchedEffect(data.kind, range) { revealed = true }
    val sweepFactor by animateFloatAsState(
        targetValue = if (revealed) 1f else 0f,
        animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing),
        label = "report_donut_sweep",
    )

    val chartSize = 236.dp
    val ringRadiusDp = 86.dp
    val ringRadiusPx = with(density) { ringRadiusDp.toPx() }
    val ringSlices = data.donutSlices
    val totalAmount = ringSlices.sumOf { it.amount }
    val gapDeg = if (ringSlices.size > 1) 4f else 0f

    // Jika user mengetuk kategori kecil dari daftar di bawah, sorot irisan "Lainnya" di cincin.
    val donutActiveKey = when {
        selectedKey == null -> null
        selectedKey in data.groupedChildKeys -> data.othersKey
        else -> selectedKey
    }

    // Hitung sudut setiap irisan satu kali agar tap di Canvas dan posisi badge ikon presisi.
    data class SliceArc(val slice: ReportSlice, val startDeg: Float, val sweepDeg: Float, val midDeg: Float)
    val arcs = remember(ringSlices, totalAmount, gapDeg) {
        if (totalAmount <= 0L) {
            emptyList()
        } else {
            var cursor = -90f
            ringSlices.map { slice ->
                val rawSweep = (slice.amount.toFloat() / totalAmount.toFloat()) * 360f
                val arc = SliceArc(
                    slice = slice,
                    startDeg = cursor + gapDeg / 2f,
                    sweepDeg = (rawSweep - gapDeg).coerceAtLeast(3f),
                    midDeg = cursor + rawSweep / 2f,
                )
                cursor += rawSweep
                arc
            }
        }
    }

    val sliceVisuals = arcs.map { arc ->
        val isActive = donutActiveKey == arc.slice.key
        val dimmed = donutActiveKey != null && !isActive
        val strokeDp by animateDpAsState(
            targetValue = if (isActive) 24.dp else 17.dp,
            animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
            label = "slice_stroke_${arc.slice.key}",
        )
        val scaleFactor by animateFloatAsState(
            targetValue = if (isActive) 1.045f else 1f,
            animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
            label = "slice_scale_${arc.slice.key}",
        )
        val alpha by animateFloatAsState(
            targetValue = if (dimmed) 0.28f else 1f,
            animationSpec = tween(240),
            label = "slice_alpha_${arc.slice.key}",
        )
        val badgeOffsetDp by animateDpAsState(
            targetValue = if (isActive) 5.dp else 0.dp,
            animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
            label = "badge_offset_${arc.slice.key}",
        )
        val badgeScale by animateFloatAsState(
            targetValue = when {
                isActive -> 1.16f
                dimmed -> 0.92f
                else -> 1f
            },
            animationSpec = spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMediumLow),
            label = "badge_scale_${arc.slice.key}",
        )
        val badgeBorder by animateColorAsState(
            targetValue = if (isActive) arc.slice.color else RupiKuColors.TileBorder,
            animationSpec = tween(220),
            label = "badge_border_${arc.slice.key}",
        )
        Tuple6(strokeDp, scaleFactor, alpha, badgeOffsetDp, badgeScale, badgeBorder)
    }

    val selectedSlice = data.slices.firstOrNull { it.key == selectedKey }
        ?: data.donutSlices.firstOrNull { it.key == selectedKey }

    Box(
        Modifier
            .fillMaxWidth()
            .padding(vertical = RupiKuTokens.Space.Xs),
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.size(chartSize), contentAlignment = Alignment.Center) {
            Canvas(
                Modifier
                    .size(chartSize)
                    .pointerInput(arcs) {
                        detectTapGestures { tap ->
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            val dx = tap.x - cx
                            val dy = tap.y - cy
                            val dist = hypot(dx, dy)
                            val hitMin = ringRadiusPx - 28.dp.toPx()
                            val hitMax = ringRadiusPx + 28.dp.toPx()
                            if (dist in hitMin..hitMax && arcs.isNotEmpty()) {
                                var angle = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()
                                // Normalisasi ke rentang [-90, 270) agar cocok dengan startAngle = -90f
                                if (angle < -90f) angle += 360f
                                val hit = arcs.firstOrNull { arc ->
                                    angle >= arc.startDeg - gapDeg && angle <= arc.startDeg + arc.sweepDeg + gapDeg
                                }
                                if (hit != null) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelectSlice(hit.slice.key)
                                }
                            } else if (dist < hitMin && selectedKey != null) {
                                onSelectSlice(null)
                            }
                        }
                    },
            ) {
                if (arcs.isEmpty()) {
                    val strokePx = 17.dp.toPx()
                    val diameter = ringRadiusPx * 2f
                    val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
                    drawArc(
                        color = RupiKuColors.Segment,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = Size(diameter, diameter),
                        style = Stroke(strokePx),
                    )
                } else {
                    val diameter = ringRadiusPx * 2f
                    val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
                    arcs.forEachIndexed { index, arc ->
                        val vis = sliceVisuals[index]
                        val strokePx = vis.strokeDp.toPx()
                        scale(scale = vis.scaleFactor, pivot = Offset(size.width / 2f, size.height / 2f)) {
                            drawArc(
                                color = arc.slice.color.copy(alpha = vis.alpha),
                                startAngle = arc.startDeg,
                                sweepAngle = arc.sweepDeg * sweepFactor,
                                useCenter = false,
                                topLeft = topLeft,
                                size = Size(diameter, diameter),
                                style = Stroke(width = strokePx, cap = StrokeCap.Butt),
                            )
                        }
                    }
                }
            }

            // Tengah donut: transisi halus saat berpindah kategori.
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

            // Badge ikon lingkaran putih di tengah setiap irisan (bisa diklik langsung).
            arcs.forEachIndexed { index, arc ->
                val vis = sliceVisuals[index]
                val isActive = donutActiveKey == arc.slice.key
                val rad = (arc.midDeg.toDouble() * PI) / 180.0
                val radiusPx = ringRadiusPx + with(density) { vis.badgeOffsetDp.toPx() }
                val offsetX = (cos(rad) * radiusPx).roundToInt()
                val offsetY = (sin(rad) * radiusPx).roundToInt()
                val interaction = remember(arc.slice.key) { MutableInteractionSource() }

                Box(
                    Modifier
                        .offset { IntOffset(offsetX, offsetY) }
                        .zIndex(if (isActive) 2f else 1f)
                        .graphicsLayer {
                            scaleX = vis.badgeScale * sweepFactor.coerceIn(0.4f, 1f)
                            scaleY = vis.badgeScale * sweepFactor.coerceIn(0.4f, 1f)
                            alpha = if (donutActiveKey != null && !isActive) 0.50f else 1f
                        }
                        .size(36.dp)
                        .shadow(
                            elevation = if (isActive) 8.dp else 3.dp,
                            shape = CircleShape,
                            ambientColor = RupiKuColors.InkStatic.copy(alpha = 0.14f),
                            spotColor = RupiKuColors.InkStatic.copy(alpha = 0.14f),
                        )
                        .clip(CircleShape)
                        .background(RupiKuColors.White)
                        .border(if (isActive) 2.dp else 1.5.dp, vis.badgeBorder, CircleShape)
                        .semantics { contentDescription = "Lihat detail ${arc.slice.label}" }
                        .clickable(
                            interactionSource = interaction,
                            indication = null,
                            role = Role.Button,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectSlice(arc.slice.key)
                            },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    SliceBadgeIcon(arc.slice)
                }
            }
        }
    }
}

@Composable
private fun SliceBadgeIcon(slice: ReportSlice) {
    when {
        slice.category != null -> CategoryIcon(slice.category, size = 21.dp)
        slice.assetSource != null -> Icon(
            imageVector = slice.assetSource.icon,
            contentDescription = null,
            tint = slice.color,
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun ReportSliceSummaryList(
    slices: List<ReportSlice>,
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
                    SliceBadgeIcon(slice)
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
    slice: ReportSlice,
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

private data class Tuple6<A, B, C, D, E, F>(
    val strokeDp: A,
    val scaleFactor: B,
    val alpha: C,
    val badgeOffsetDp: D,
    val badgeScale: E,
    val badgeBorder: F,
)
