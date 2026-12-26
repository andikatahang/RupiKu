package com.nucleus.rupiku.ui.activity

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.SwapHoriz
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.nucleus.rupiku.domain.IndoDate
import com.nucleus.rupiku.domain.TransactionType
import com.nucleus.rupiku.nav.ActivityTab
import com.nucleus.rupiku.ui.components.CategoryTileGrid
import com.nucleus.rupiku.ui.components.DataLoadContainer
import com.nucleus.rupiku.ui.components.FieldLabel
import com.nucleus.rupiku.ui.components.HeaderBackButton
import com.nucleus.rupiku.ui.components.HeaderSheetLayout
import com.nucleus.rupiku.ui.components.LocalSheetDismiss
import com.nucleus.rupiku.ui.components.OutlineButton
import com.nucleus.rupiku.ui.components.PrimaryButton
import com.nucleus.rupiku.ui.components.SegmentedControl
import com.nucleus.rupiku.ui.components.SharedTransitionKeys
import com.nucleus.rupiku.ui.components.StepBottomSheet
import com.nucleus.rupiku.ui.components.squishyClickable
import com.nucleus.rupiku.ui.components.squishyPress
import com.nucleus.rupiku.ui.components.tiltLiftCard
import com.nucleus.rupiku.ui.components.tiltLiftIcon
import com.nucleus.rupiku.ui.model.ReportRange
import com.nucleus.rupiku.ui.model.fundSourceOptions
import com.nucleus.rupiku.ui.sample.SampleData
import com.nucleus.rupiku.ui.theme.RupiKuColors
import com.nucleus.rupiku.ui.theme.RupiKuText
import com.nucleus.rupiku.ui.theme.RupiKuTheme
import com.nucleus.rupiku.ui.theme.RupiKuTokens
import java.time.YearMonth

/** Layar Aktivitas dengan tab Riwayat, Laporan, Filter, dan Bayar tagihan (papan RiwayatF, FilterRiwayatF, LaporanF, BayarTagihanF). */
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
                            period = state.selectedPeriod,
                            availableYears = state.years,
                            filterActive = state.filter != HistoryFilter(),
                            onPeriodSelected = { onEvent(ActivityEvent.PeriodSelected(it)) },
                            onReport = { onEvent(ActivityEvent.TabSelected(ActivityTab.REPORT)) },
                            onFilter = { onEvent(ActivityEvent.FilterClicked) },
                        )
                    }
                    historyTabItems(state, onEvent)
                } else {
                    item(key = "report_top_controls") {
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
                                availableYears = state.years,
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
    }
}

@Composable
private fun HistoryPanelActions(
    period: YearMonth,
    availableYears: List<Int>,
    filterActive: Boolean,
    onPeriodSelected: (YearMonth) -> Unit,
    onReport: () -> Unit,
    onFilter: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Sm),
    ) {
        MonthYearDropdownChip(period, availableYears, onPeriodSelected)
        Spacer(Modifier.weight(1f))
        PanelIconButton(
            icon = Icons.Rounded.BarChart,
            contentDescription = "Laporan",
            onClick = onReport,
        )
        PanelIconButton(
            icon = Icons.Rounded.Tune,
            contentDescription = "Filter",
            active = filterActive,
            onClick = onFilter,
        )
    }
}

@Composable
private fun MonthYearDropdownChip(
    period: YearMonth,
    availableYears: List<Int>,
    onPeriodSelected: (YearMonth) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        Row(
            Modifier
                .height(RupiKuTokens.Size.IconButton)
                .clip(CircleShape)
                .background(RupiKuColors.IconBg)
                .squishyClickable(onClickLabel = "Pilih bulan dan tahun") { expanded = true }
                .padding(horizontal = RupiKuTokens.Space.Lg),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Xs),
        ) {
            Text(IndoDate.monthYear(period), style = RupiKuText.LabelStrong14, color = RupiKuColors.Ink)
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
                                    onPeriodSelected(period.withYear(year))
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
                            val selected = month == period.monthValue
                            Box(
                                Modifier
                                    .weight(1f)
                                    .height(36.dp)
                                    .clip(RoundedCornerShape(RupiKuTokens.Radius.Sm))
                                    .background(if (selected) RupiKuColors.Ink else RupiKuColors.Note)
                                    .squishyClickable {
                                        onPeriodSelected(period.withMonth(month))
                                        expanded = false
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    IndoDate.shortMonth(month),
                                    style = if (selected) RupiKuText.LabelStrong14 else RupiKuText.Label14,
                                    color = if (selected) RupiKuColors.White else RupiKuColors.Ink,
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
private fun PanelIconButton(
    icon: ImageVector,
    contentDescription: String,
    active: Boolean = false,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    Box(
        Modifier
            .size(RupiKuTokens.Size.IconButton)
            .squishyPress(interactionSource, isCircle = true)
            .clip(CircleShape)
            .background(if (active) RupiKuColors.Ink else RupiKuColors.IconBg)
            .clickable(interactionSource = interactionSource, indication = null, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            icon,
            contentDescription = contentDescription,
            tint = if (active) RupiKuColors.White else RupiKuColors.Ink,
            modifier = Modifier.size(20.dp),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FilterHistorySheet(state: ActivityUiState, draft: HistoryFilter, onEvent: (ActivityEvent) -> Unit) {
    StepBottomSheet(
        title = "Filter riwayat",
        onClose = { onEvent(ActivityEvent.FilterClosed) },
        secondary = {
            val dismissSheet = LocalSheetDismiss.current
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Md)) {
                OutlineButton("Reset", { onEvent(ActivityEvent.FilterReset) }, Modifier.weight(1f))
                PrimaryButton("Terapkan", { dismissSheet { onEvent(ActivityEvent.FilterApplied) } }, Modifier.weight(1f))
            }
        },
    ) {
        FieldLabel("Jenis")
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Sm)) {
            TypeChip(null, "Semua", Icons.Rounded.Apps, draft.types.isEmpty(), Modifier.weight(1f)) {
                onEvent(ActivityEvent.FilterTypeToggled(null))
            }
            TypeChip(TransactionType.EXPENSE, TransactionType.EXPENSE.label, Icons.Rounded.Remove, TransactionType.EXPENSE in draft.types, Modifier.weight(1f)) {
                onEvent(ActivityEvent.FilterTypeToggled(TransactionType.EXPENSE))
            }
            TypeChip(TransactionType.INCOME, TransactionType.INCOME.label, Icons.Rounded.Add, TransactionType.INCOME in draft.types, Modifier.weight(1f)) {
                onEvent(ActivityEvent.FilterTypeToggled(TransactionType.INCOME))
            }
            TypeChip(TransactionType.TRANSFER, TransactionType.TRANSFER.label, Icons.Rounded.SwapHoriz, TransactionType.TRANSFER in draft.types, Modifier.weight(1f)) {
                onEvent(ActivityEvent.FilterTypeToggled(TransactionType.TRANSFER))
            }
        }

        FieldLabel("Kategori")
        CategoryTileGrid(
            categories = state.categoryChoices,
            onSelect = { onEvent(ActivityEvent.FilterCategoryToggled(it)) },
            isSelected = { it in draft.categories },
        )

        FieldLabel("Kantong")
        val sourceOptions = state.assets.flatMap { asset -> asset.fundSourceOptions().map { asset to it } }
        FlowRow(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Sm),
            verticalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Sm),
        ) {
            sourceOptions.forEach { (asset, option) ->
                val selected = option.source in draft.sources
                val shape = CircleShape
                val fg = if (selected) RupiKuColors.White else RupiKuColors.Ink
                val chipInteraction = remember { MutableInteractionSource() }
                val chipPressed by chipInteraction.collectIsPressedAsState()
                Row(
                    Modifier
                        .heightIn(min = RupiKuTokens.Size.MinTouch)
                        .tiltLiftCard(interactionSource = chipInteraction, selected = selected, shape = shape)
                        .clip(shape)
                        .background(if (selected) RupiKuColors.Ink else RupiKuColors.White)
                        .border(1.5.dp, if (selected) RupiKuColors.Ink else RupiKuColors.TileBorder, shape)
                        .toggleable(
                            value = selected,
                            interactionSource = chipInteraction,
                            indication = null,
                            role = Role.Checkbox,
                        ) {
                            onEvent(ActivityEvent.FilterSourceToggled(option.source))
                        }
                        .padding(horizontal = RupiKuTokens.Space.Md, vertical = RupiKuTokens.Space.Sm),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Xs),
                ) {
                    Icon(
                        asset.source.icon,
                        contentDescription = null,
                        tint = fg,
                        modifier = Modifier.size(18.dp).tiltLiftIcon(selected = selected, pressed = chipPressed),
                    )
                    Text(
                        "${asset.name} · ${option.name}",
                        style = RupiKuText.Label14.copy(fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium),
                        color = fg,
                    )
                }
            }
        }
    }
}

@Composable
private fun TypeChip(
    type: TransactionType?,
    label: String,
    icon: ImageVector,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(RupiKuTokens.Radius.Md)
    val fg = if (selected) RupiKuColors.White else RupiKuColors.Ink
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    Column(
        modifier
            .heightIn(min = RupiKuTokens.Size.RowDouble)
            .tiltLiftCard(interactionSource = interactionSource, selected = selected, shape = shape)
            .clip(shape)
            .background(if (selected) RupiKuColors.Ink else RupiKuColors.White)
            .border(1.5.dp, if (selected) RupiKuColors.Ink else RupiKuColors.TileBorder, shape)
            .selectable(
                selected = selected,
                interactionSource = interactionSource,
                indication = null,
                role = if (type == null) Role.RadioButton else Role.Checkbox,
                onClick = onClick,
            )
            .padding(horizontal = RupiKuTokens.Space.Xs, vertical = RupiKuTokens.Space.Sm),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Xs, Alignment.CenterVertically),
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = fg,
            modifier = Modifier.size(20.dp).tiltLiftIcon(selected = selected, pressed = pressed),
        )
        Text(
            label,
            style = RupiKuText.Small12.copy(fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium),
            color = fg,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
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
