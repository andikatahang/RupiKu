package com.nucleus.rupiku.ui.activity

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.nucleus.rupiku.R
import com.nucleus.rupiku.domain.IndoDate
import com.nucleus.rupiku.domain.TransactionType
import com.nucleus.rupiku.nav.ActivityTab
import com.nucleus.rupiku.ui.components.CategoryTileGrid
import com.nucleus.rupiku.ui.components.DataLoadContainer
import com.nucleus.rupiku.ui.components.HeaderBackButton
import com.nucleus.rupiku.ui.components.HeaderSheetLayout
import com.nucleus.rupiku.ui.components.LocalSheetDismiss
import com.nucleus.rupiku.ui.components.PrimaryButton
import com.nucleus.rupiku.ui.components.SegmentedControl
import com.nucleus.rupiku.ui.components.SharedTransitionKeys
import com.nucleus.rupiku.ui.components.StepBottomSheet
import com.nucleus.rupiku.ui.components.squishyClickable
import com.nucleus.rupiku.ui.components.squishyPress
import com.nucleus.rupiku.ui.components.tiltLiftCard
import com.nucleus.rupiku.ui.model.AssetSource
import com.nucleus.rupiku.ui.model.ReportRange
import com.nucleus.rupiku.ui.sample.SampleData
import com.nucleus.rupiku.ui.theme.RupiKuColors
import com.nucleus.rupiku.ui.theme.RupiKuText
import com.nucleus.rupiku.ui.theme.RupiKuTheme
import com.nucleus.rupiku.ui.theme.RupiKuTokens
import java.time.YearMonth

/** Layar Aktivitas dengan tab Riwayat, Laporan (dari pil kaca di header), dan Filter bersih. */
@Composable
fun ActivityScreen(state: ActivityUiState, onEvent: (ActivityEvent) -> Unit, modifier: Modifier = Modifier) {
    BackHandler(enabled = state.tab == ActivityTab.REPORT) {
        onEvent(ActivityEvent.TabSelected(ActivityTab.HISTORY))
    }
    HeaderSheetLayout(
        modifier = modifier,
        header = { ActivityHeader(state, onEvent) },
        sharedSheetKey = SharedTransitionKeys.WHITE_PANEL,
    ) {
        DataLoadContainer(state.loadStatus, onRetry = { onEvent(ActivityEvent.RetryClicked) }) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = RupiKuTokens.Space.Screen,
                    end = RupiKuTokens.Space.Screen,
                    top = RupiKuTokens.Space.Xxl,
                ),
                verticalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Lg),
            ) {
                if (state.tab == ActivityTab.HISTORY) {
                    item(key = "history_actions") {
                        HistoryPanelActions(
                            currentMonth = YearMonth.from(state.today),
                            selectedPeriod = state.selectedPeriod,
                            filterCount = state.detailFilterCount,
                            onPeriodSelected = { onEvent(ActivityEvent.PeriodSelected(it)) },
                            onFilter = { onEvent(ActivityEvent.FilterClicked) },
                        )
                    }
                    historyTabItems(state, onEvent)
                } else {
                    item(key = "report_top_controls") {
                        val maxReportPeriod = YearMonth.from(state.today).minusMonths(1)
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            SegmentedControl(
                                options = ReportRange.entries.map { it.label },
                                selectedIndex = state.reportRange.ordinal,
                                onSelect = { onEvent(ActivityEvent.ReportRangeSelected(ReportRange.entries[it])) },
                                modifier = Modifier.width(184.dp),
                                height = 40.dp,
                                outerRadius = RupiKuTokens.Radius.Xl,
                                innerRadius = 20.dp,
                                fillWidth = false,
                            )
                            MonthYearDropdownChip(
                                period = state.selectedPeriod,
                                availableYears = state.years.filter { it <= maxReportPeriod.year }.ifEmpty { listOf(maxReportPeriod.year) },
                                maxPeriod = maxReportPeriod,
                                onPeriodSelected = { onEvent(ActivityEvent.PeriodSelected(it)) },
                            )
                        }
                    }
                    reportTabItems(state, onEvent)
                }
                item(key = "bottom_clearance") {
                    Spacer(Modifier.navigationBarsPadding().height(RupiKuTokens.Size.BottomBarClearance))
                }
            }
        }
    }

    state.filterDraft?.let { draft ->
        FilterHistorySheet(state = state, draft = draft, onEvent = onEvent)
    }
}

@Composable
private fun ActivityHeader(state: ActivityUiState, onEvent: (ActivityEvent) -> Unit) {
    val isReport = state.tab == ActivityTab.REPORT
    Row(
        Modifier.fillMaxWidth().heightIn(min = RupiKuTokens.Size.IconButton),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Sm),
    ) {
        if (isReport) {
            HeaderBackButton(
                onClick = { onEvent(ActivityEvent.TabSelected(ActivityTab.HISTORY)) },
                contentDescription = "Kembali ke riwayat",
            )
        }
        Text(
            if (isReport) "Laporan" else "Aktivitas",
            style = RupiKuText.Title24,
            color = RupiKuColors.HeaderText,
            modifier = Modifier.weight(1f).semantics { heading() },
        )
        if (!isReport) {
            val interaction = remember { MutableInteractionSource() }
            Row(
                Modifier
                    .height(38.dp)
                    .squishyPress(interaction)
                    .clip(CircleShape)
                    .background(RupiKuColors.GlassButton)
                    .border(1.dp, RupiKuColors.GlassButtonBorder, CircleShape)
                    .clickable(
                        interactionSource = interaction,
                        indication = null,
                        role = Role.Button,
                        onClick = { onEvent(ActivityEvent.TabSelected(ActivityTab.REPORT)) },
                    )
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    Icons.Rounded.BarChart,
                    contentDescription = null,
                    tint = RupiKuColors.GlassButtonContent,
                    modifier = Modifier.size(17.dp),
                )
                Text(
                    "Laporan",
                    style = RupiKuText.Caption13.copy(fontWeight = FontWeight.Bold),
                    color = RupiKuColors.GlassButtonContent,
                )
            }
        }
    }
}

@Composable
private fun HistoryPanelActions(
    currentMonth: YearMonth,
    selectedPeriod: YearMonth,
    filterCount: Int,
    onPeriodSelected: (YearMonth) -> Unit,
    onFilter: () -> Unit,
) {
    val active = filterCount > 0
    val interaction = remember { MutableInteractionSource() }
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        TwoMonthSwitcher(
            currentMonth = currentMonth,
            selectedPeriod = selectedPeriod,
            onSelect = onPeriodSelected,
        )
        Row(
            Modifier
                .height(38.dp)
                .squishyPress(interaction)
                .clip(CircleShape)
                .background(if (active) RupiKuColors.Ink else RupiKuColors.Note)
                .clickable(
                    interactionSource = interaction,
                    indication = null,
                    role = Role.Button,
                    onClick = onFilter,
                )
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                Icons.Rounded.Tune,
                contentDescription = null,
                tint = if (active) RupiKuColors.White else RupiKuColors.Ink,
                modifier = Modifier.size(17.dp),
            )
            Text(
                if (active) "Filter ($filterCount)" else "Filter",
                style = RupiKuText.Caption13.copy(fontWeight = FontWeight.SemiBold),
                color = if (active) RupiKuColors.White else RupiKuColors.Ink,
            )
        }
    }
}

/** Pemilih 2 bulan (bulan berjalan & 1 bulan sebelumnya) dengan transisi morph geser untuk Aktivitas. */
@Composable
private fun TwoMonthSwitcher(
    currentMonth: YearMonth,
    selectedPeriod: YearMonth,
    onSelect: (YearMonth) -> Unit,
) {
    val prevMonth = currentMonth.minusMonths(1)
    val options = listOf(currentMonth, prevMonth)
    val selectedIndex = if (selectedPeriod == prevMonth) 1 else 0
    BoxWithConstraints(
        Modifier
            .width(196.dp)
            .height(38.dp)
            .clip(CircleShape)
            .background(RupiKuColors.Note)
            .padding(3.dp),
    ) {
        val pillWidth = maxWidth / 2
        val pillOffset by animateDpAsState(
            targetValue = pillWidth * selectedIndex,
            animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow),
            label = "two_month_pill_offset",
        )
        Box(
            Modifier
                .offset(x = pillOffset)
                .width(pillWidth)
                .height(32.dp)
                .clip(CircleShape)
                .background(RupiKuColors.Ink),
        )
        Row(Modifier.fillMaxSize()) {
            options.forEachIndexed { idx, ym ->
                val active = idx == selectedIndex
                val textColor by animateColorAsState(
                    targetValue = if (active) RupiKuColors.White else RupiKuColors.Secondary,
                    animationSpec = tween(180),
                    label = "two_month_text",
                )
                Box(
                    Modifier
                        .weight(1f)
                        .height(32.dp)
                        .clip(CircleShape)
                        .squishyClickable { onSelect(ym) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        "${IndoDate.shortMonth(ym.monthValue)} ${ym.year}",
                        style = RupiKuText.Small12.copy(fontWeight = FontWeight.Bold),
                        color = textColor,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun MonthYearDropdownChip(
    period: YearMonth,
    availableYears: List<Int>,
    maxPeriod: YearMonth,
    onPeriodSelected: (YearMonth) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        Row(
            Modifier
                .height(38.dp)
                .clip(CircleShape)
                .background(RupiKuColors.Note)
                .squishyClickable(onClickLabel = "Pilih bulan dan tahun") { expanded = true }
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Xs),
        ) {
            Text(IndoDate.monthYear(period), style = RupiKuText.Caption13.copy(fontWeight = FontWeight.Bold), color = RupiKuColors.Ink)
            Icon(Icons.Rounded.ExpandMore, contentDescription = null, tint = RupiKuColors.Ink, modifier = Modifier.size(18.dp))
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = RupiKuColors.White,
            shape = RoundedCornerShape(RupiKuTokens.Radius.Lg),
        ) {
            Column(
                Modifier
                    .width(248.dp)
                    .padding(RupiKuTokens.Space.Md),
                verticalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Md),
            ) {
                Text("Tahun", style = RupiKuText.Small12.copy(fontWeight = FontWeight.SemiBold), color = RupiKuColors.Secondary)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Xs)) {
                    availableYears.forEach { year ->
                        val selected = year == period.year
                        Box(
                            Modifier
                                .weight(1f)
                                .height(36.dp)
                                .clip(RoundedCornerShape(RupiKuTokens.Radius.Sm))
                                .background(if (selected) RupiKuColors.Ink else RupiKuColors.IconBg)
                                .squishyClickable {
                                    val candidate = period.withYear(year)
                                    onPeriodSelected(if (candidate > maxPeriod) maxPeriod else candidate)
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                year.toString(),
                                style = if (selected) RupiKuText.LabelStrong14 else RupiKuText.Label14,
                                color = if (selected) RupiKuColors.White else RupiKuColors.Ink,
                            )
                        }
                    }
                }
                Box(Modifier.fillMaxWidth().height(1.dp).background(RupiKuColors.RowDivider))
                Text("Bulan", style = RupiKuText.Small12.copy(fontWeight = FontWeight.SemiBold), color = RupiKuColors.Secondary)
                (1..12).chunked(4).forEach { rowMonths ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Xs)) {
                        rowMonths.forEach { month ->
                            val candidate = period.withMonth(month)
                            val allowed = candidate <= maxPeriod
                            val selected = month == period.monthValue
                            Box(
                                Modifier
                                    .weight(1f)
                                    .height(36.dp)
                                    .clip(RoundedCornerShape(RupiKuTokens.Radius.Sm))
                                    .background(
                                        when {
                                            selected -> RupiKuColors.Ink
                                            allowed -> RupiKuColors.Note
                                            else -> RupiKuColors.Note.copy(alpha = 0.45f)
                                        },
                                    )
                                    .then(
                                        if (allowed) {
                                            Modifier.squishyClickable {
                                                onPeriodSelected(candidate)
                                                expanded = false
                                            }
                                        } else {
                                            Modifier
                                        },
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    IndoDate.shortMonth(month),
                                    style = if (selected) RupiKuText.LabelStrong14 else RupiKuText.Label14,
                                    color = when {
                                        selected -> RupiKuColors.White
                                        allowed -> RupiKuColors.Ink
                                        else -> RupiKuColors.Placeholder
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FilterHistorySheet(state: ActivityUiState, draft: HistoryFilter, onEvent: (ActivityEvent) -> Unit) {
    val selectedType = draft.types.singleOrNull()
    val visibleCategories = when (selectedType) {
        TransactionType.EXPENSE -> state.categoryChoices.filter { it.forExpense }
        TransactionType.INCOME -> state.categoryChoices.filter { it.forIncome }
        TransactionType.TRANSFER -> emptyList()
        null -> state.categoryChoices
    }

    StepBottomSheet(
        title = "Filter",
        onClose = { onEvent(ActivityEvent.FilterClosed) },
        secondary = {
            val dismissSheet = LocalSheetDismiss.current
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val resetInteraction = remember { MutableInteractionSource() }
                Box(
                    Modifier
                        .weight(0.42f)
                        .height(50.dp)
                        .squishyPress(resetInteraction)
                        .clip(CircleShape)
                        .background(RupiKuColors.Note)
                        .clickable(
                            interactionSource = resetInteraction,
                            indication = null,
                            role = Role.Button,
                            onClick = { onEvent(ActivityEvent.FilterReset) },
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("Reset", style = RupiKuText.LabelStrong14, color = RupiKuColors.Ink)
                }
                PrimaryButton(
                    "Terapkan",
                    { dismissSheet { onEvent(ActivityEvent.FilterApplied) } },
                    Modifier.weight(1f),
                )
            }
        },
    ) {
        // Jenis: 1 baris segmen rapi dengan transisi morph geser (Semua · Keluar · Masuk · Pindah)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Jenis", style = RupiKuText.Caption13.copy(fontWeight = FontWeight.Bold), color = RupiKuColors.Secondary)
            val types = listOf(
                null to "Semua",
                TransactionType.EXPENSE to "Keluar",
                TransactionType.INCOME to "Masuk",
                TransactionType.TRANSFER to "Pindah",
            )
            val selectedIndex = types.indexOfFirst { it.first == selectedType }.coerceAtLeast(0)
            BoxWithConstraints(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(RupiKuColors.Note)
                    .padding(4.dp),
            ) {
                val segmentWidth = maxWidth / types.size
                val pillOffset by animateDpAsState(
                    targetValue = segmentWidth * selectedIndex,
                    animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow),
                    label = "filter_type_pill_offset",
                )
                Box(
                    Modifier
                        .offset(x = pillOffset)
                        .width(segmentWidth)
                        .height(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(RupiKuColors.Ink),
                )
                Row(Modifier.fillMaxWidth()) {
                    types.forEach { (type, label) ->
                        val active = selectedType == type
                        val textColor by animateColorAsState(
                            targetValue = if (active) RupiKuColors.White else RupiKuColors.Secondary,
                            animationSpec = tween(180),
                            label = "filter_type_text",
                        )
                        Box(
                            Modifier
                                .weight(1f)
                                .height(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .squishyClickable { onEvent(ActivityEvent.FilterTypeToggled(type)) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                label,
                                style = RupiKuText.Caption13.copy(fontWeight = FontWeight.SemiBold),
                                color = textColor,
                            )
                        }
                    }
                }
            }
        }

        // Kategori: kotak persegi 4 kolom seperti Pilih kategori, otomatis menyesuaikan jenis transaksi
        if (visibleCategories.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Kategori", style = RupiKuText.Caption13.copy(fontWeight = FontWeight.Bold), color = RupiKuColors.Secondary)
                CategoryTileGrid(
                    categories = visibleCategories,
                    onSelect = { onEvent(ActivityEvent.FilterCategoryToggled(it)) },
                    isSelected = { it in draft.categories },
                )
            }
        }

        // Jenis aset: 3 kotak persegi 1:1 (Bank, E-Wallet, Tunai) dalam grid 4 kolom seragam dengan Kategori
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Jenis aset", style = RupiKuText.Caption13.copy(fontWeight = FontWeight.Bold), color = RupiKuColors.Secondary)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AssetSourceFilterTile(
                    label = "Bank",
                    iconRes = R.drawable.ic_aset_bank,
                    selected = AssetSource.BANK in draft.assetSources,
                    modifier = Modifier.weight(1f),
                    onToggle = { onEvent(ActivityEvent.FilterAssetSourceToggled(AssetSource.BANK)) },
                )
                AssetSourceFilterTile(
                    label = "E-Wallet",
                    iconRes = R.drawable.ic_aset_ewallet,
                    selected = AssetSource.EWALLET in draft.assetSources,
                    modifier = Modifier.weight(1f),
                    onToggle = { onEvent(ActivityEvent.FilterAssetSourceToggled(AssetSource.EWALLET)) },
                )
                AssetSourceFilterTile(
                    label = "Tunai",
                    iconRes = R.drawable.ic_belum_ada_aset,
                    selected = AssetSource.CASH in draft.assetSources,
                    modifier = Modifier.weight(1f),
                    onToggle = { onEvent(ActivityEvent.FilterAssetSourceToggled(AssetSource.CASH)) },
                )
                Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun AssetSourceFilterTile(
    label: String,
    iconRes: Int,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onToggle: () -> Unit,
) {
    val shape = RoundedCornerShape(RupiKuTokens.Radius.Md)
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        modifier
            .aspectRatio(1f)
            .tiltLiftCard(interactionSource = interactionSource, selected = selected, shape = shape)
            .clip(shape)
            .background(if (selected) RupiKuColors.Ink else RupiKuColors.White)
            .border(1.5.dp, if (selected) RupiKuColors.Ink else RupiKuColors.TileBorder, shape)
            .toggleable(
                value = selected,
                interactionSource = interactionSource,
                indication = null,
                role = Role.Checkbox,
                onValueChange = { onToggle() },
            )
            .padding(6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Image(
                painter = painterResource(iconRes),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(34.dp).clip(RoundedCornerShape(8.dp)),
            )
            Text(
                label,
                style = RupiKuText.Small12.copy(fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium),
                color = if (selected) RupiKuColors.White else RupiKuColors.Ink,
                textAlign = TextAlign.Center,
                maxLines = 1,
            )
        }
    }
}

private val sampleState = ActivityUiState(
    tab = ActivityTab.HISTORY,
    today = SampleData.today,
    assets = SampleData.assets,
    transactions = SampleData.transactions,
)

@Preview(showBackground = true, widthDp = 412, heightDp = 917)
@Composable
private fun ActivityHistoryPreview() = RupiKuTheme { ActivityScreen(sampleState, {}) }

@Preview(showBackground = true, widthDp = 412, heightDp = 917)
@Composable
private fun ActivityReportPreview() = RupiKuTheme {
    ActivityScreen(sampleState.copy(tab = ActivityTab.REPORT), {})
}
