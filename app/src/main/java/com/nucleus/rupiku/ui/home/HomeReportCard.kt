package com.nucleus.rupiku.ui.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.nucleus.rupiku.domain.Category
import com.nucleus.rupiku.domain.IndoDate
import com.nucleus.rupiku.domain.toRupiah
import com.nucleus.rupiku.ui.components.DonutIcon
import com.nucleus.rupiku.ui.components.DonutPalette
import com.nucleus.rupiku.ui.components.DonutSlice
import com.nucleus.rupiku.ui.components.DonutStyle
import com.nucleus.rupiku.ui.components.InteractiveDonut
import com.nucleus.rupiku.ui.components.MorphDotIndicator
import com.nucleus.rupiku.ui.components.fadeUpReveal
import com.nucleus.rupiku.ui.components.groupSmallSlices
import com.nucleus.rupiku.ui.components.horizontalSwipe
import com.nucleus.rupiku.ui.components.squishyClickable
import com.nucleus.rupiku.ui.theme.RupiKuColors
import com.nucleus.rupiku.ui.theme.RupiKuText
import com.nucleus.rupiku.ui.theme.RupiKuTokens
import kotlin.math.abs
import kotlin.math.roundToInt

internal enum class HomeReportTab {
    SPENDING,
    EARNING,
    CASHFLOW,
}

internal data class HomeDonutSlice(
    override val key: String,
    override val label: String,
    override val amount: Long,
    override val percent: Int,
    override val color: Color,
    override val icon: DonutIcon,
    val subtitle: String? = null,
) : DonutSlice

internal data class HomeReportDataset(
    val title: String,
    val amountText: String,
    val slices: List<HomeDonutSlice>,
)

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
                    .horizontalSwipe(activeTab) { direction -> navigateTo(activeTab.ordinal + direction, direction) },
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

private fun othersSlice(key: String, subtitle: String, amount: Long, percent: Int, palette: DonutPalette) =
    HomeDonutSlice(key, "Lainnya", amount, percent, palette.others, DonutIcon.OfCategory(Category.LAINNYA), subtitle)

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
                    color = DonutPalette.Expense.colorAt(index),
                    icon = DonutIcon.OfCategory(item.category),
                )
            }
            val slices = rawSlices.groupSmallSlices { rest, amount, percent ->
                othersSlice("home_sp_others", "${rest.size} kategori", amount, percent, DonutPalette.Expense)
            }
            HomeReportDataset(
                title = "Total Pengeluaran",
                amountText = spendingTotal.toRupiah(),
                slices = slices,
            )
        }

        HomeReportTab.EARNING -> {
            val rawSlices = state.monthlyIncome.items.mapIndexed { index, item ->
                HomeDonutSlice(
                    key = "home_ea_${item.category.key}",
                    label = item.category.label,
                    amount = item.amount,
                    percent = item.percent,
                    color = DonutPalette.Income.colorAt(index),
                    icon = DonutIcon.OfCategory(item.category),
                )
            }
            val slices = rawSlices.groupSmallSlices { rest, amount, percent ->
                othersSlice("home_ea_others", "${rest.size} kategori", amount, percent, DonutPalette.Income)
            }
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
                    HomeDonutSlice("home_cf_in", "Total Pemasukan", earningTotal, inPct, RupiKuColors.BlueLight, DonutIcon.Arrow(Icons.Rounded.ArrowDownward)),
                    HomeDonutSlice("home_cf_out", "Total Pengeluaran", spendingTotal, outPct, RupiKuColors.ChartCoral, DonutIcon.Arrow(Icons.Rounded.ArrowUpward)),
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
    val selectedSlice = dataset.slices.firstOrNull { it.key == selectedKey }
    InteractiveDonut(
        slices = dataset.slices,
        selectedKey = selectedKey,
        revealKey = tab,
        style = DonutStyle.Summary,
        badgeDescription = { "Lihat persentase ${it.label}" },
        onSelectSlice = onSelectSlice,
    ) {
        // Persentase hanya muncul saat salah satu irisan ditekan; nominal bawaannya tersembunyi.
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
    }
}
