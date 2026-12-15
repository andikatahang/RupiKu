package com.nucleus.rupiku.ui.activity

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.nucleus.rupiku.domain.toRupiah
import com.nucleus.rupiku.nav.ActivityTab
import com.nucleus.rupiku.ui.components.CategoryIcon
import com.nucleus.rupiku.ui.components.CategoryTileGrid
import com.nucleus.rupiku.ui.components.CircleIconButton
import com.nucleus.rupiku.ui.components.FieldLabel
import com.nucleus.rupiku.ui.components.FundSourcePicker
import com.nucleus.rupiku.ui.components.HeaderSheetLayout
import com.nucleus.rupiku.ui.components.NoticeBox
import com.nucleus.rupiku.ui.components.OutlineButton
import com.nucleus.rupiku.ui.components.PrimaryButton
import com.nucleus.rupiku.ui.components.SegmentedControl
import com.nucleus.rupiku.ui.components.SharedTransitionKeys
import com.nucleus.rupiku.ui.components.StepBottomSheet
import com.nucleus.rupiku.ui.model.BillUi
import com.nucleus.rupiku.ui.model.fundSourceOptions
import com.nucleus.rupiku.ui.model.labelOf
import com.nucleus.rupiku.ui.sample.SampleData
import com.nucleus.rupiku.ui.theme.RupiKuColors
import com.nucleus.rupiku.ui.theme.RupiKuText
import com.nucleus.rupiku.ui.theme.RupiKuTheme
import com.nucleus.rupiku.ui.theme.RupiKuTokens

/** Layar Aktivitas dengan tab Riwayat, Laporan, Filter, dan Bayar tagihan (papan RiwayatF, FilterRiwayatF, LaporanF, BayarTagihanF). */
@Composable
fun ActivityScreen(state: ActivityUiState, onEvent: (ActivityEvent) -> Unit, modifier: Modifier = Modifier) {
    HeaderSheetLayout(
        modifier = modifier,
        header = { ActivityHeader(state, onEvent) },
        sheetPadding = PaddingValues(top = RupiKuTokens.Space.Screen),
        sharedSheetKey = SharedTransitionKeys.WHITE_PANEL,
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = RupiKuTokens.Space.Screen,
                end = RupiKuTokens.Space.Screen,
                top = RupiKuTokens.Space.Xs,
            ),
            verticalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Lg),
        ) {
            item(key = "bills") { BillsCard(state, onEvent) }
            item(key = "tabs") {
                SegmentedControl(
                    options = ActivityTab.entries.map { it.label },
                    selectedIndex = state.tab.ordinal,
                    onSelect = { onEvent(ActivityEvent.TabSelected(ActivityTab.entries[it])) },
                )
            }
            if (state.tab == ActivityTab.HISTORY) {
                historyTabItems(state, onEvent)
            } else {
                reportTabItems(state, onEvent)
            }
            item(key = "bottom_clearance") {
                Spacer(Modifier.navigationBarsPadding().height(RupiKuTokens.Size.BottomBarClearance))
            }
        }
    }

    state.filterDraft?.let { draft ->
        FilterHistorySheet(state = state, draft = draft, onEvent = onEvent)
    }
    state.paying?.let { paying ->
        PayBillSheet(state = state, paying = paying, onEvent = onEvent)
    }
}

@Composable
private fun ActivityHeader(state: ActivityUiState, onEvent: (ActivityEvent) -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = RupiKuTokens.Size.IconButton),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Sm),
    ) {
        Text(
            "Aktivitas",
            style = RupiKuText.Title24,
            color = RupiKuColors.HeaderText,
            modifier = Modifier.weight(1f).semantics { heading() },
        )
        Row(
            Modifier
                .height(RupiKuTokens.Size.PillSmall)
                .clip(CircleShape)
                .background(RupiKuColors.GlassFill)
                .border(1.dp, RupiKuColors.GlassBorder, CircleShape)
                .padding(horizontal = RupiKuTokens.Space.Lg),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Xs),
        ) {
            Text(IndoDate.monthYear(state.today), style = RupiKuText.LabelStrong14, color = RupiKuColors.HeaderText)
            Icon(Icons.Rounded.ExpandMore, contentDescription = null, tint = RupiKuColors.HeaderText, modifier = Modifier.size(18.dp))
        }
        if (state.tab == ActivityTab.HISTORY) {
            CircleIconButton(Icons.Rounded.Tune, "Filter", onClick = { onEvent(ActivityEvent.FilterClicked) })
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FilterHistorySheet(state: ActivityUiState, draft: HistoryFilter, onEvent: (ActivityEvent) -> Unit) {
    StepBottomSheet(
        title = "Filter riwayat",
        onClose = { onEvent(ActivityEvent.FilterClosed) },
        secondary = {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Md)) {
                OutlineButton("Reset", { onEvent(ActivityEvent.FilterReset) }, Modifier.weight(1f))
                PrimaryButton("Terapkan", { onEvent(ActivityEvent.FilterApplied) }, Modifier.weight(1f))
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
                Row(
                    Modifier
                        .heightIn(min = RupiKuTokens.Size.MinTouch)
                        .clip(shape)
                        .background(if (selected) RupiKuColors.Ink else Color.Transparent)
                        .border(1.5.dp, if (selected) RupiKuColors.Ink else RupiKuColors.TileBorder, shape)
                        .toggleable(value = selected, role = Role.Checkbox) {
                            onEvent(ActivityEvent.FilterSourceToggled(option.source))
                        }
                        .padding(horizontal = RupiKuTokens.Space.Md, vertical = RupiKuTokens.Space.Sm),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Xs),
                ) {
                    Icon(asset.source.icon, contentDescription = null, tint = fg, modifier = Modifier.size(18.dp))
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
    Column(
        modifier
            .heightIn(min = RupiKuTokens.Size.RowDouble)
            .clip(shape)
            .background(if (selected) RupiKuColors.Ink else Color.Transparent)
            .border(1.5.dp, if (selected) RupiKuColors.Ink else RupiKuColors.TileBorder, shape)
            .selectable(selected = selected, role = if (type == null) Role.RadioButton else Role.Checkbox, onClick = onClick)
            .padding(horizontal = RupiKuTokens.Space.Xs, vertical = RupiKuTokens.Space.Sm),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Xs, Alignment.CenterVertically),
    ) {
        Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(20.dp))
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

@Composable
private fun PayBillSheet(state: ActivityUiState, paying: BillUi, onEvent: (ActivityEvent) -> Unit) {
    StepBottomSheet(
        title = "Bayar tagihan",
        onClose = { onEvent(ActivityEvent.PayClosed) },
        primaryLabel = "Bayar ${paying.amount.toRupiah()}",
        primaryEnabled = state.canPay,
        onPrimary = { onEvent(ActivityEvent.PayConfirmed) },
        secondary = if (state.canPay) {
            null
        } else {
            { OutlineButton("Pindah dana dulu", { onEvent(ActivityEvent.PayTransferFirstClicked) }) }
        },
    ) {
        val shortSource = state.payingSource
        if (shortSource != null && !state.canPay) {
            NoticeBox(
                "Saldo ${state.assets.labelOf(shortSource).replace(" · ", " ")} tidak cukup.",
                color = RupiKuColors.Error,
            )
        }
        val summaryShape = RoundedCornerShape(RupiKuTokens.Radius.Xl)
        Row(
            Modifier
                .fillMaxWidth()
                .clip(summaryShape)
                .background(RupiKuColors.Note)
                .padding(RupiKuTokens.Space.Lg),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Md),
        ) {
            CategoryIcon(paying.category)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Xs)) {
                Text(paying.name, style = RupiKuText.Title16, color = RupiKuColors.Ink)
                Text(
                    "Jatuh tempo ${IndoDate.short(paying.nextDueDate)} · ${IndoDate.relativeDue(state.today, paying.nextDueDate)}",
                    style = RupiKuText.Caption13,
                    color = RupiKuColors.Secondary,
                )
            }
            Text(paying.amount.toRupiah(), style = RupiKuText.Title16, color = RupiKuColors.Ink)
        }

        Column(Modifier.fillMaxWidth()) {
            BillInfoRow("Kategori") {
                Text(paying.category.label, style = RupiKuText.Body15.copy(fontWeight = FontWeight.SemiBold), color = RupiKuColors.Ink)
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(RupiKuColors.RowDivider))
            BillInfoRow("Dari kantong") {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(RupiKuTokens.Space.Sm),
                ) {
                    Text(
                        state.payingSource?.let(state.assets::labelOf).orEmpty(),
                        style = RupiKuText.Body15.copy(fontWeight = FontWeight.SemiBold),
                        color = RupiKuColors.Ink,
                    )
                    Box(
                        Modifier
                            .defaultMinSize(minWidth = RupiKuTokens.Size.MinTouch, minHeight = RupiKuTokens.Size.MinTouch)
                            .clip(RoundedCornerShape(RupiKuTokens.Radius.Sm))
                            .clickable(role = Role.Button) { onEvent(ActivityEvent.PaySourceClicked) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            "Ganti",
                            style = RupiKuText.LabelStrong14,
                            color = RupiKuColors.BlueLight,
                            modifier = Modifier.padding(horizontal = RupiKuTokens.Space.Xs),
                        )
                    }
                }
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(RupiKuColors.RowDivider))
            BillInfoRow("Tanggal bayar") {
                Text(IndoDate.full(state.today), style = RupiKuText.Body15.copy(fontWeight = FontWeight.SemiBold), color = RupiKuColors.Ink)
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(RupiKuColors.RowDivider))
            BillInfoRow("Jatuh tempo berikutnya") {
                Text(
                    IndoDate.full(paying.followingDueDate()),
                    style = RupiKuText.Body15.copy(fontWeight = FontWeight.SemiBold),
                    color = RupiKuColors.Ink,
                )
            }
        }
    }

    if (state.payingSourcePickerOpen) {
        StepBottomSheet("Dari kantong", onClose = { onEvent(ActivityEvent.PayClosed) }) {
            FundSourcePicker(
                assets = state.assets,
                selected = state.payingSource,
                onSelect = { onEvent(ActivityEvent.PaySourceSelected(it)) },
                minAmount = paying.amount,
            )
        }
    }
}

@Composable
private fun BillInfoRow(label: String, value: @Composable () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = RupiKuTokens.Size.RowSingle),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = RupiKuText.Label14, color = RupiKuColors.Secondary)
        value()
    }
}

private val sampleState = ActivityUiState(
    tab = ActivityTab.HISTORY,
    today = SampleData.today,
    assets = SampleData.assets,
    transactions = SampleData.transactions,
    bills = SampleData.bills,
    monthlyReport = SampleData.reportMonthly,
    weeklyReport = SampleData.reportWeekly,
    streak = SampleData.streak,
)

@Preview(showBackground = true, widthDp = 412, heightDp = 917)
@Composable
private fun ActivityHistoryPreview() = RupiKuTheme { ActivityScreen(sampleState, {}) }

@Preview(showBackground = true, widthDp = 412, heightDp = 917)
@Composable
private fun ActivityReportPreview() = RupiKuTheme {
    ActivityScreen(sampleState.copy(tab = ActivityTab.REPORT, billsExpanded = false), {})
}
