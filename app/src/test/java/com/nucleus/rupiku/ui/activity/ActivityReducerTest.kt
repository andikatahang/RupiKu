package com.nucleus.rupiku.ui.activity

import com.nucleus.rupiku.domain.Category
import com.nucleus.rupiku.domain.TransactionType
import com.nucleus.rupiku.nav.ActivityTab
import com.nucleus.rupiku.ui.sample.SampleData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ActivityReducerTest {
    private val state = ActivityUiState(
        tab = ActivityTab.HISTORY, today = SampleData.today, assets = SampleData.assets,
        transactions = SampleData.transactions, bills = SampleData.bills,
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

    @Test fun `unpaid bills are this month or overdue`() {
        assertEquals(listOf("Paket data", "Spotify", "Google One"), state.unpaidBills.map { it.name })
        assertEquals(379_000L, state.unpaidTotal)
    }

    @Test fun `pay bill opens with the bill source`() {
        val s = state.reduce(ActivityEvent.PayBillClicked(2))
        assertEquals("Spotify", s.paying?.name)
        assertEquals(SampleData.bcaUtama, s.payingSource)
    }

    @Test fun `pay is blocked when the source pocket is short`() {
        val short = state.reduce(ActivityEvent.PayBillClicked(3)).reduce(ActivityEvent.PaySourceSelected(SampleData.gopayUtama))
        assertFalse(short.canPay)
        assertEquals(short, short.reduce(ActivityEvent.PayConfirmed))
    }

    @Test fun `pay closes the sheet when the source is enough`() {
        val ok = state.reduce(ActivityEvent.PayBillClicked(3))
        assertTrue(ok.canPay)
        assertNull(ok.reduce(ActivityEvent.PayConfirmed).paying)
    }
}
