package com.nucleus.rupiku.ui.home

import com.nucleus.rupiku.ui.sample.SampleData
import com.nucleus.rupiku.domain.budget.BudgetStatus
import org.junit.Assert.assertEquals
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

    @Test fun `due bills are within three days and sorted by due date`() {
        assertEquals(listOf("Paket data", "Spotify"), state.dueBills.map { it.name })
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
