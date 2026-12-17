package com.nucleus.rupiku.ui.activity

import com.nucleus.rupiku.domain.Category
import com.nucleus.rupiku.domain.TransactionType
import com.nucleus.rupiku.nav.ActivityTab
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
        monthlyReport = SampleData.reportMonthly, weeklyReport = SampleData.reportWeekly, streak = SampleData.streak,
    )

    private fun ActivityUiState.ids() = history.flatMap { g -> g.items.map { it.id } }

    @Test fun `history groups by date, newest first, with expense totals`() {
        val groups = state.history
        assertEquals(LocalDate.of(2026, 12, 14), groups.first().date)
        assertEquals(45_000L, groups.first().expenseTotal)
        assertEquals(150_000L, groups[1].expenseTotal)
    }

    @Test fun `quick type filter keeps only that type`() {
        assertEquals(listOf(4L), state.reduce(ActivityEvent.QuickTypeSelected(TransactionType.TRANSFER)).ids())
    }

    @Test fun `filter draft applies only on apply and reset clears it`() {
        val open = state.reduce(ActivityEvent.FilterClicked).reduce(ActivityEvent.FilterCategoryToggled(Category.MAKANAN))
        assertEquals(5, open.ids().size)
        val applied = open.reduce(ActivityEvent.FilterApplied)
        assertNull(applied.filterDraft)
        assertEquals(listOf(1L), applied.ids())
        assertEquals(HistoryFilter(), applied.reduce(ActivityEvent.FilterClicked).reduce(ActivityEvent.FilterReset).filterDraft)
    }

    @Test fun `source filter matches source or target`() {
        val s = state.reduce(ActivityEvent.FilterClicked)
            .reduce(ActivityEvent.FilterSourceToggled(SampleData.gopayUtama))
            .reduce(ActivityEvent.FilterApplied)
        assertEquals(listOf(2L, 4L, 5L), s.ids())
    }

    @Test fun `selecting another year filters history to that period`() {
        val otherYear = state.reduce(ActivityEvent.PeriodSelected(YearMonth.of(2025, 12)))
        assertEquals(YearMonth.of(2025, 12), otherYear.selectedPeriod)
        assertEquals(emptyList<Long>(), otherYear.ids())
        assertEquals(listOf(2026, 2025, 2024, 2023), state.availableYears)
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
}
