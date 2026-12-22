package com.nucleus.rupiku.ui.home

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
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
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
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.nucleus.rupiku.domain.Category
import com.nucleus.rupiku.domain.IndoDate
import com.nucleus.rupiku.domain.toRupiah
import com.nucleus.rupiku.ui.components.CategoryIcon
import com.nucleus.rupiku.ui.components.MorphDotIndicator
import com.nucleus.rupiku.ui.components.fadeUpReveal
import com.nucleus.rupiku.ui.components.squishyClickable
import com.nucleus.rupiku.ui.model.AssetSource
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

internal enum class HomeReportTab {
    SPENDING,
    EARNING,
    CASHFLOW,
}

internal data class HomeDonutSlice(
    val key: String,
    val label: String,
    val amount: Long,
    val percent: Int,
    val color: Color,
    val subtitle: String? = null,
    val category: Category? = null,
    val assetSource: AssetSource? = null,
    val arrowIcon: ImageVector? = null,
)

internal data class HomeReportDataset(
    val title: String,
    val amountText: String,
    val slices: List<HomeDonutSlice>,
)

private val HomeSpendingPalette = listOf(
    RupiKuColors.BlueLight,   // #0177E6
    RupiKuColors.Yellow,      // #F9C23C
    Color(0xFF38BDF8),        // Bright Sky Cyan
    Color(0xFF22C57E),        // Bright Emerald
    Color(0xFFFF6B7A),        // Bright Coral
    Color(0xFFFF9F43),        // Warm Amber
)

private val HomeEarningPalette = listOf(
    RupiKuColors.BlueLight,   // #0177E6
    Color(0xFF38BDF8),        // Bright Sky Cyan
    RupiKuColors.Yellow,      // #F9C23C
    Color(0xFF22C57E),        // Bright Emerald
    Color(0xFFFF6B7A),        // Bright Coral
)

private val CashflowInColor = RupiKuColors.BlueLight
private val CashflowOutColor = Color(0xFFFF6B7A)

/**
 * Section "Ringkasan Keuangan" di panel putih Beranda (Opsi 3: Soft Tonal Surface + Mini Arrows):
 * 3 subhalaman circle chart (Pengeluaran, Pemasukan, Arus kas) dengan navigasi geser / dot-pill morph + panah ‹ ›,
 * palet cerah tanpa legend warna, nominal default tersembunyi + tombol mata Morph, persentase saat irisan ditekan,
 * serta tautan "Lihat detail" bergaya sama seperti "Kelola".
 */
@Composable
internal fun HomeReportSummaryCard(
    state: HomeUiState,
    onViewDetail: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tabs = HomeReportTab.entries
    var activeTab by rememberSaveable { mutableStateOf(HomeReportTab.SPENDING) }
    var slideDirection by remember { mutableIntStateOf(1) }
    var selectedSliceKey by rememberSaveable { mutableStateOf<String?>(null) }
    var hidden by rememberSaveable { mutableStateOf(true) }
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val swipeThresholdPx = with(density) { 44.dp.toPx() }

    fun navigateTo(index: Int, direction: Int) {
        val safeIdx = ((index % tabs.size) + tabs.size) % tabs.size
        val next = tabs[safeIdx]
        if (next != activeTab) {
            slideDirection = direction
            activeTab = next
            selectedSliceKey = null
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Md),
    ) {
        // Headline section sederhana + nama bulan berjalan
        Row(
            Modifier.fillMaxWidth().fadeUpReveal(0),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                "Ringkasan Keuangan",
                style = RupiKuText.Title16,
                color = RupiKuColors.Ink,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                IndoDate.monthName(state.today),
                style = RupiKuText.Caption13.copy(fontWeight = FontWeight.Medium),
                color = RupiKuColors.Secondary,
            )
        }

        // Opsi 3: Soft Tonal Surface (#FAFAF8) tanpa border, dot-pill morph + panah ‹ ›, tautan "Lihat detail"
        Column(
            Modifier
                .fillMaxWidth()
                .fadeUpReveal(1)
                .clip(cardShape)
                .background(RupiKuColors.EmptyCard)
                .padding(horizontal = RupiKuTokens.Space.Lg, vertical = RupiKuTokens.Space.Lg),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Md),
        ) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .pointerInput(activeTab) {
                        var accumulated = 0f
                        detectHorizontalDragGestures(
                            onDragStart = { accumulated = 0f },
                            onHorizontalDrag = { _, dragAmount -> accumulated += dragAmount },
                            onDragEnd = {
                                if (abs(accumulated) >= swipeThresholdPx) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    val dir = if (accumulated < 0f) 1 else -1
                                    navigateTo(activeTab.ordinal + dir, dir)
                                }
                                accumulated = 0f
                            },
                            onDragCancel = { accumulated = 0f },
                        )
                    },
            ) {
                // Transisi slide horizontal ±25% + fade, serasi dengan halaman Laporan.
                AnimatedContent(
                    targetState = activeTab,
                    transitionSpec = {
                        val forward = slideDirection >= 0
                        val slideSpec = tween<IntOffset>(240, easing = FastOutSlowInEasing)
                        val fadeSpec = tween<Float>(200)
                        val enter = slideInHorizontally(slideSpec) { if (forward) it / 4 else -it / 4 } + fadeIn(fadeSpec)
                        val exit = slideOutHorizontally(slideSpec) { if (forward) -it / 4 else it / 4 } + fadeOut(fadeSpec)
                        (enter togetherWith exit).using(SizeTransform(clip = false))
                    },
                    label = "home_report_tab_switch",
                ) { tab ->
                    val dataset = remember(tab, state.monthlyReport, state.monthlyIncome) {
                        buildHomeReportDataset(state, tab)
                    }
                    // Irisan terpilih bisa hilang setelah data berubah.
                    val activeKey = selectedSliceKey
                        ?.takeIf { key -> tab == activeTab && dataset.slices.any { it.key == key } }
                    HomeInteractiveDonut(
                        tab = tab,
                        dataset = dataset,
                        selectedKey = activeKey,
                        hidden = hidden,
                        onToggleHidden = { hidden = !hidden },
                        onSelectSlice = { key ->
                            selectedSliceKey = if (key == null || selectedSliceKey == key) null else key
                        },
                    )
                }
            }

            MorphDotIndicator(
                count = tabs.size,
                selectedIndex = activeTab.ordinal,
                onSelect = { idx -> navigateTo(idx, if (idx >= activeTab.ordinal) 1 else -1) },
                showArrows = true,
                onPrev = { navigateTo(activeTab.ordinal - 1, -1) },
                onNext = { navigateTo(activeTab.ordinal + 1, 1) },
                modifier = Modifier.fillMaxWidth(),
            )

            Box(
                Modifier
                    .defaultMinSize(minHeight = 32.dp)
                    .clip(RoundedCornerShape(RupiKuTokens.Radius.Sm))
                    .squishyClickable(onClickLabel = "Lihat detail laporan", onClick = onViewDetail)
                    .padding(horizontal = RupiKuTokens.Space.Sm),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    "Lihat detail",
                    style = RupiKuText.LabelStrong14,
                    color = RupiKuColors.BlueLight,
                )
            }
        }
    }
}

private const val MaxIndividualDonutSlices = 4
private const val SmallSliceThresholdPct = 8

/**
 * Mengelompokkan irisan kecil agar badge ikon di lingkaran tidak pernah saling bertumpuk:
 * tampilkan maksimal 4 kategori/aset terbesar, sisanya digabung ke 1 irisan "Lainnya".
 */
private fun groupHomeSlices(
    raw: List<HomeDonutSlice>,
    othersKey: String,
    unitLabel: String,
    othersColor: Color,
): List<HomeDonutSlice> {
    if (raw.size <= 3) return raw
    val needsGrouping = raw.size > MaxIndividualDonutSlices + 1 || raw.count { it.percent < SmallSliceThresholdPct } >= 2
    if (!needsGrouping) return raw

    val majorCount = raw.take(MaxIndividualDonutSlices).count { it.percent >= SmallSliceThresholdPct }
        .coerceIn(2, (raw.size - 2).coerceAtMost(MaxIndividualDonutSlices))
    val kept = raw.take(majorCount)
    val rest = raw.drop(majorCount)
    if (rest.size < 2) return raw

    val restAmount = rest.sumOf { it.amount }
    val restPercent = (100 - kept.sumOf { it.percent }).coerceAtLeast(1)
    return kept + HomeDonutSlice(
        key = othersKey,
        label = "Lainnya",
        subtitle = "${rest.size} $unitLabel",
        amount = restAmount,
        percent = restPercent,
        color = othersColor,
        category = Category.LAINNYA,
    )
}

internal fun buildHomeReportDataset(state: HomeUiState, tab: HomeReportTab): HomeReportDataset {
    val spendingTotal = state.monthlyReport.total
    val earningTotal = state.monthlyIncome.total
    return when (tab) {
        HomeReportTab.SPENDING -> {
            val rawSlices = state.monthlyReport.items.mapIndexed { index, item ->
                HomeDonutSlice(
                    key = "home_sp_${item.category.key}",
                    label = item.category.label,
                    amount = item.amount,
                    percent = item.percent,
                    color = HomeSpendingPalette[index % HomeSpendingPalette.size],
                    category = item.category,
                )
            }
            val slices = groupHomeSlices(
                raw = rawSlices,
                othersKey = "home_sp_others",
                unitLabel = "kategori",
                othersColor = HomeSpendingPalette[4],
            )
            HomeReportDataset(
                title = "Total Pengeluaran",
                amountText = spendingTotal.toRupiah(),
                slices = slices,
            )
        }

        HomeReportTab.EARNING -> {
            val rawSlices = state.monthlyIncome.items.mapIndexed { index, item ->
                HomeDonutSlice(
                    key = "home_ea_${item.assetId}",
                    label = item.assetName,
                    amount = item.amount,
                    percent = item.percent,
                    color = HomeEarningPalette[index % HomeEarningPalette.size],
                    assetSource = item.source,
                )
            }
            val slices = groupHomeSlices(
                raw = rawSlices,
                othersKey = "home_ea_others",
                unitLabel = "aset",
                othersColor = HomeEarningPalette[4],
            )
            HomeReportDataset(
                title = "Total Pemasukan",
                amountText = earningTotal.toRupiah(),
                slices = slices,
            )
        }

        HomeReportTab.CASHFLOW -> {
            val net = earningTotal - spendingTotal
            val gross = (earningTotal + spendingTotal).coerceAtLeast(1L)
            val inPct = ((earningTotal.toDouble() / gross) * 100.0).roundToInt()
            val outPct = (100 - inPct).coerceAtLeast(0)
            val netFormatted = when {
                net > 0L -> "+${net.toRupiah()}"
                net < 0L -> "-${abs(net).toRupiah()}"
                else -> 0L.toRupiah()
            }
            HomeReportDataset(
                title = "Total Arus Kas",
                amountText = netFormatted,
                slices = listOf(
                    HomeDonutSlice("home_cf_in", "Total Pemasukan", earningTotal, inPct, CashflowInColor, arrowIcon = Icons.Rounded.ArrowDownward),
                    HomeDonutSlice("home_cf_out", "Total Pengeluaran", spendingTotal, outPct, CashflowOutColor, arrowIcon = Icons.Rounded.ArrowUpward),
                ).filter { it.amount > 0 },
            )
        }
    }
}

@Composable
private fun HomeInteractiveDonut(
    tab: HomeReportTab,
    dataset: HomeReportDataset,
    selectedKey: String?,
    hidden: Boolean,
    onToggleHidden: () -> Unit,
    onSelectSlice: (String?) -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    var revealed by remember(tab) { mutableStateOf(false) }
    LaunchedEffect(tab) { revealed = true }
    val sweepFactor by animateFloatAsState(
        targetValue = if (revealed) 1f else 0f,
        animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing),
        label = "home_donut_sweep",
    )

    val chartSize = 232.dp
    val ringRadiusDp = 86.dp
    val ringRadiusPx = with(density) { ringRadiusDp.toPx() }
    val totalAmount = dataset.slices.sumOf { it.amount }
    val gapDeg = if (dataset.slices.size > 1) 4f else 0f

    data class ArcMeta(val slice: HomeDonutSlice, val startDeg: Float, val sweepDeg: Float, val midDeg: Float)
    val arcs = remember(dataset.slices, totalAmount, gapDeg) {
        if (totalAmount <= 0L) {
            emptyList()
        } else {
            var cursor = -90f
            dataset.slices.map { slice ->
                val rawSweep = (slice.amount.toFloat() / totalAmount.toFloat()) * 360f
                val meta = ArcMeta(
                    slice = slice,
                    startDeg = cursor + gapDeg / 2f,
                    sweepDeg = (rawSweep - gapDeg).coerceAtLeast(3f),
                    midDeg = cursor + rawSweep / 2f,
                )
                cursor += rawSweep
                meta
            }
        }
    }

    val visuals = arcs.map { arc ->
        val isActive = selectedKey == arc.slice.key
        val dimmed = selectedKey != null && !isActive
        val strokeDp by animateDpAsState(
            targetValue = if (isActive) 23.dp else 16.dp,
            animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
            label = "home_slice_stroke_${arc.slice.key}",
        )
        val scaleFactor by animateFloatAsState(
            targetValue = if (isActive) 1.045f else 1f,
            animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
            label = "home_slice_scale_${arc.slice.key}",
        )
        val alpha by animateFloatAsState(
            targetValue = if (dimmed) 0.28f else 1f,
            animationSpec = tween(240),
            label = "home_slice_alpha_${arc.slice.key}",
        )
        val badgeOffsetDp by animateDpAsState(
            targetValue = if (isActive) 5.dp else 0.dp,
            animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
            label = "home_badge_offset_${arc.slice.key}",
        )
        val badgeScale by animateFloatAsState(
            targetValue = when {
                isActive -> 1.16f
                dimmed -> 0.92f
                else -> 1f
            },
            animationSpec = spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMediumLow),
            label = "home_badge_scale_${arc.slice.key}",
        )
        val badgeBorder by animateColorAsState(
            targetValue = if (isActive) arc.slice.color else RupiKuColors.TileBorder,
            animationSpec = tween(220),
            label = "home_badge_border_${arc.slice.key}",
        )
        HomeSliceVisual(strokeDp, scaleFactor, alpha, badgeOffsetDp, badgeScale, badgeBorder)
    }

    val selectedSlice = dataset.slices.firstOrNull { it.key == selectedKey }

    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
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
                val diameter = ringRadiusPx * 2f
                val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
                if (arcs.isEmpty()) {
                    drawArc(
                        color = RupiKuColors.Segment,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = Size(diameter, diameter),
                        style = Stroke(16.dp.toPx()),
                    )
                } else {
                    arcs.forEachIndexed { index, arc ->
                        val vis = visuals[index]
                        scale(scale = vis.scaleFactor, pivot = Offset(size.width / 2f, size.height / 2f)) {
                            drawArc(
                                color = arc.slice.color.copy(alpha = vis.alpha),
                                startAngle = arc.startDeg,
                                sweepAngle = arc.sweepDeg * sweepFactor,
                                useCenter = false,
                                topLeft = topLeft,
                                size = Size(diameter, diameter),
                                style = Stroke(width = vis.strokeDp.toPx(), cap = StrokeCap.Butt),
                            )
                        }
                    }
                }
            }

            // Tengah donut: persentase HANYA muncul saat salah satu irisan ditekan; nominal default di-hide + tombol mata.
            Column(
                modifier = Modifier.padding(horizontal = 38.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                AnimatedContent(
                    targetState = selectedSlice,
                    transitionSpec = {
                        (slideInVertically(tween(220, easing = FastOutSlowInEasing)) { 10 } + fadeIn(tween(200))) togetherWith
                            (slideOutVertically(tween(130)) { -10 } + fadeOut(tween(120)))
                    },
                    label = "home_donut_center_label",
                ) { active ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        if (active != null) {
                            Text(
                                text = "${active.percent}%",
                                style = RupiKuText.Title16.copy(fontWeight = FontWeight.ExtraBold),
                                color = active.color,
                                textAlign = TextAlign.Center,
                            )
                        }
                        Text(
                            text = when {
                                active == null -> if (dataset.slices.isEmpty()) "Belum ada catatan bulan ini" else dataset.title
                                active.subtitle != null -> "${active.label} · ${active.subtitle}"
                                else -> active.label
                            },
                            style = RupiKuText.Small12.copy(fontWeight = FontWeight.Medium),
                            color = RupiKuColors.Secondary,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                MorphingBalanceText(
                    amountText = selectedSlice?.amount?.toRupiah() ?: dataset.amountText,
                    hidden = hidden,
                    textStyle = RupiKuText.Title16.copy(fontWeight = FontWeight.ExtraBold),
                    color = selectedSlice?.color ?: RupiKuColors.BrandText,
                )

                val eyeShape = RoundedCornerShape(8.dp)
                Box(
                    Modifier
                        .padding(top = 3.dp)
                        .width(36.dp)
                        .height(26.dp)
                        .clip(eyeShape)
                        .background(RupiKuColors.White)
                        .border(1.dp, RupiKuColors.Disabled, eyeShape)
                        .squishyClickable(onClick = onToggleHidden),
                    contentAlignment = Alignment.Center,
                ) {
                    AnimatedContent(
                        targetState = hidden,
                        transitionSpec = {
                            (scaleIn(tween(200), initialScale = 0.72f) + fadeIn(tween(200))) togetherWith
                                (scaleOut(tween(160), targetScale = 0.72f) + fadeOut(tween(160)))
                        },
                        label = "home_donut_eye_icon",
                    ) { isHidden ->
                        Icon(
                            imageVector = if (isHidden) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                            contentDescription = if (isHidden) "Tampilkan nominal" else "Sembunyikan nominal",
                            tint = RupiKuColors.Secondary,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }

            // Badge ikon lingkaran putih pada titik tengah tiap irisan
            arcs.forEachIndexed { index, arc ->
                val vis = visuals[index]
                val isActive = selectedKey == arc.slice.key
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
                            alpha = if (selectedKey != null && !isActive) 0.50f else 1f
                        }
                        .size(34.dp)
                        .shadow(
                            elevation = if (isActive) 8.dp else 3.dp,
                            shape = CircleShape,
                            ambientColor = RupiKuColors.InkStatic.copy(alpha = 0.14f),
                            spotColor = RupiKuColors.InkStatic.copy(alpha = 0.14f),
                        )
                        .clip(CircleShape)
                        .background(RupiKuColors.White)
                        .border(if (isActive) 2.dp else 1.5.dp, vis.badgeBorder, CircleShape)
                        .semantics { contentDescription = "Lihat persentase ${arc.slice.label}" }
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
                    when {
                        arc.slice.category != null -> CategoryIcon(arc.slice.category, size = 20.dp)
                        arc.slice.arrowIcon != null -> Box(
                            Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(arc.slice.color),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = arc.slice.arrowIcon,
                                contentDescription = null,
                                tint = RupiKuColors.WhiteStatic,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                        arc.slice.assetSource != null -> Icon(
                            imageVector = arc.slice.assetSource.icon,
                            contentDescription = null,
                            tint = arc.slice.color,
                            modifier = Modifier.size(17.dp),
                        )
                    }
                }
            }
        }
    }
}

private data class HomeSliceVisual(
    val strokeDp: androidx.compose.ui.unit.Dp,
    val scaleFactor: Float,
    val alpha: Float,
    val badgeOffsetDp: androidx.compose.ui.unit.Dp,
    val badgeScale: Float,
    val badgeBorder: Color,
)
