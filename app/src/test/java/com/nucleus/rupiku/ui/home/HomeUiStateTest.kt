package com.nucleus.rupiku.ui.home

import com.nucleus.rupiku.domain.budget.BudgetStatus
import com.nucleus.rupiku.ui.components.SaveMorphStatus
import com.nucleus.rupiku.ui.sample.SampleData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeUiStateTest {
    private val state = HomeUiState(
        user = SampleData.user, today = SampleData.today, assets = SampleData.assets,
        budgets = SampleData.budgets, bills = SampleData.bills,
    )

    @Test fun `total assets sums all assets`() {
        assertEquals(5_645_000L, state.totalAssets)
    }

    @Test fun `unpaid bills are this month or overdue and sorted by due date`() {
        assertEquals(
            listOf("Wi-Fi Kos Bulanan", "Paket data Telkomsel", "Spotify", "YouTube Premium", "Listrik Token Kos", "Google One"),
            state.unpaidBills.map { it.name },
        )
        assertEquals(723_000L, state.unpaidTotal)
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

    @Test fun `while saving the sheet cannot be changed`() {
        val saving = state.reduce(HomeEvent.PayBillClicked(3)).copy(saveStatus = SaveMorphStatus.LOADING)
        assertEquals(saving, saving.reduce(HomeEvent.PayClosed))
        assertEquals(saving, saving.reduce(HomeEvent.PaySourceClicked))
        assertEquals(saving, saving.reduce(HomeEvent.PayBillClicked(2)))
        assertEquals(saving, saving.reduce(HomeEvent.PayTransferFirstClicked))
        val saved = saving.copy(saveStatus = SaveMorphStatus.SUCCESS)
        assertEquals(saved, saved.reduce(HomeEvent.PayClosed))
    }

    @Test fun `a failed payment sheet can be closed`() {
        val failed = state.reduce(HomeEvent.PayBillClicked(3)).copy(saveStatus = SaveMorphStatus.ERROR)
        val closed = failed.reduce(HomeEvent.PayClosed)
        assertEquals(null, closed.paying)
        assertEquals(SaveMorphStatus.IDLE, closed.saveStatus)
    }

    @Test fun `allowances come from daily-mode budgets and alerts from warning budgets`() {
        assertEquals(listOf("Makanan", "Minuman"), state.allowances.map { it.category.label })
        assertEquals(listOf("Makanan", "Minuman", "Transportasi", "Belanja"), state.alerts.map { it.category.label })
    }

    @Test fun `empty when there are no assets`() {
        assertTrue(state.copy(assets = emptyList()).isEmpty)
    }

    @Test fun `over budget stays in alerts and in allowances when daily mode`() {
        val over = state.budgets.map { it.copy(used = it.limit + 1, percent = 100.1, status = BudgetStatus.OVER) }
        val overState = state.copy(budgets = over)
        assertEquals(7, overState.alerts.size)
        assertTrue(overState.alerts.all { it.status == BudgetStatus.OVER })
        assertEquals(listOf("Makanan", "Minuman"), overState.allowances.map { it.category.label })
    }
}
