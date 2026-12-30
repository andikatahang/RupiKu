package com.nucleus.rupiku.ui.activity

import com.nucleus.rupiku.domain.Category
import com.nucleus.rupiku.domain.TransactionType
import com.nucleus.rupiku.nav.ActivityTab
import com.nucleus.rupiku.ui.model.AssetSource
import com.nucleus.rupiku.ui.sample.SampleData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class ActivityReducerTest {
    private val state = ActivityUiState(
        tab = ActivityTab.HISTORY, today = SampleData.today, assets = SampleData.assets,
        transactions = SampleData.transactions,
    )

    private fun ActivityUiState.ids() = history.flatMap { g -> g.items.map { it.id } }

    @Test fun `history groups by date, newest first, with expense totals`() {
        val groups = state.history
        assertEquals(LocalDate.of(2026, 12, 14), groups.first().date)
        assertEquals(80_000L, groups.first().expenseTotal)
        assertEquals(195_000L, groups[1].expenseTotal)
    }

    @Test fun `quick type filter keeps only that type`() {
        assertEquals(listOf(4L, 19L, 26L), state.reduce(ActivityEvent.QuickTypeSelected(TransactionType.TRANSFER)).ids())
    }

    @Test fun `filter draft applies only on apply and reset clears it`() {
        val open = state.reduce(ActivityEvent.FilterClicked).reduce(ActivityEvent.FilterCategoryToggled(Category.MAKANAN))
        assertEquals(30, open.ids().size)
        val applied = open.reduce(ActivityEvent.FilterApplied)
        assertNull(applied.filterDraft)
        assertEquals(listOf(1L, 8L, 13L, 17L, 27L, 30L), applied.ids())
        assertEquals(HistoryFilter(), applied.reduce(ActivityEvent.FilterClicked).reduce(ActivityEvent.FilterReset).filterDraft)
    }

    @Test fun `source filter matches source or target`() {
        val s = state.reduce(ActivityEvent.FilterClicked)
            .reduce(ActivityEvent.FilterSourceToggled(SampleData.gopayUtama))
            .reduce(ActivityEvent.FilterApplied)
        assertEquals(listOf(2L, 4L, 11L, 5L, 25L), s.ids())
    }

    @Test fun `selecting another year filters history to that period`() {
        val nov = state.reduce(ActivityEvent.PeriodSelected(YearMonth.of(2026, 11)))
        assertEquals(6, nov.ids().size)
        val otherYear = state.reduce(ActivityEvent.PeriodSelected(YearMonth.of(2025, 12)))
        assertEquals(YearMonth.of(2025, 12), otherYear.selectedPeriod)
        assertEquals(emptyList<Long>(), otherYear.ids())
    }

    @Test fun `report chart kind and slice selection toggle cleanly`() {
        val picked = state.reduce(ActivityEvent.ReportSliceSelected("exp_transportasi"))
        assertEquals("exp_transportasi", picked.selectedReportSliceKey)
        // Tapping same slice clears selection back to summary
        assertNull(picked.reduce(ActivityEvent.ReportSliceSelected("exp_transportasi")).selectedReportSliceKey)
        // Switching chart kind clears active slice selection
        val switched = picked.reduce(ActivityEvent.ReportChartKindSelected(ReportChartKind.INCOME))
        assertEquals(ReportChartKind.INCOME, switched.reportChartKind)
        assertNull(switched.selectedReportSliceKey)
    }

    @Test fun `asset source filter keeps matching asset types and clear removes it`() {
        val applied = state.reduce(ActivityEvent.FilterClicked)
            .reduce(ActivityEvent.FilterAssetSourceToggled(AssetSource.EWALLET))
            .reduce(ActivityEvent.FilterApplied)
        val ewalletAssetIds = SampleData.assets.filter { it.source == AssetSource.EWALLET }.map { it.id }.toSet()
        val matched = applied.history.flatMap { it.items }
        assertEquals(1, applied.detailFilterCount)
        assertEquals("E-Wallet", applied.detailFilterSummary)
        assertEquals(true, matched.isNotEmpty())
        assertEquals(
            true,
            matched.all { it.source.assetId in ewalletAssetIds || it.target?.assetId in ewalletAssetIds },
        )

        val cleared = applied.reduce(ActivityEvent.ClearDetailFilters)
        assertEquals(0, cleared.detailFilterCount)
        assertEquals(30, cleared.ids().size)
    }
}
