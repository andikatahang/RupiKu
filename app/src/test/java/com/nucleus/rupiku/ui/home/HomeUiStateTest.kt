package com.nucleus.rupiku.ui.home

import com.nucleus.rupiku.domain.budget.BudgetStatus
import com.nucleus.rupiku.ui.sample.SampleData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeUiStateTest {
    private val state = HomeUiState(
        user = SampleData.user, today = SampleData.today, assets = SampleData.assets,
        budgets = SampleData.budgets, bills = SampleData.bills,
    )

    @Test fun `total assets sums all assets`() {
        assertEquals(3_090_000L, state.totalAssets)
    }

    @Test fun `tab switches between assets and bills`() {
        assertEquals(HomeTab.ASSETS, state.tab)
        assertEquals(HomeTab.BILLS, state.reduce(HomeEvent.TabSelected(HomeTab.BILLS)).tab)
    }

    @Test fun `unpaid bills are this month or overdue and sorted by due date`() {
        assertEquals(listOf("Paket data", "Spotify", "Google One"), state.unpaidBills.map { it.name })
        assertEquals(379_000L, state.unpaidTotal)
    }

    @Test fun `pay bill opens with the bill source`() {
        val s = state.reduce(HomeEvent.PayBillClicked(2))
        assertEquals("Spotify", s.paying?.name)
        assertEquals(SampleData.bcaUtama, s.payingSource)
    }

    @Test fun `pay is blocked when the source pocket is short`() {
        val short = state.reduce(HomeEvent.PayBillClicked(3)).reduce(HomeEvent.PaySourceSelected(SampleData.gopayUtama))
        assertFalse(short.canPay)
        assertEquals(short, short.reduce(HomeEvent.PayConfirmed))
    }

    @Test fun `pay closes the sheet when the source is enough`() {
        val ok = state.reduce(HomeEvent.PayBillClicked(3))
        assertTrue(ok.canPay)
        assertNull(ok.reduce(HomeEvent.PayConfirmed).paying)
    }

    @Test fun `allowances come from daily-mode budgets and alerts from warning budgets`() {
        assertEquals(listOf("Makanan"), state.allowances.map { it.category.label })
        assertEquals(listOf("Transportasi"), state.alerts.map { it.category.label })
    }

    @Test fun `empty when there are no assets`() {
        assertTrue(state.copy(assets = emptyList()).isEmpty)
    }

    @Test fun `over budget stays in alerts and in allowances when daily mode`() {
        val over = state.budgets.map { it.copy(used = it.limit + 1, percent = 100.1, status = BudgetStatus.OVER) }
        val overState = state.copy(budgets = over)
        assertEquals(listOf("Makanan", "Transportasi"), overState.alerts.map { it.category.label })
        assertTrue(overState.alerts.all { it.status == BudgetStatus.OVER })
        assertEquals(listOf("Makanan"), overState.allowances.map { it.category.label })
    }
}
