package com.nucleus.rupiku.ui.budget

import com.nucleus.rupiku.ui.sample.SampleData
import org.junit.Assert.assertEquals
import org.junit.Test

class BudgetUiStateTest {
    @Test fun `half ring totals come from active budgets`() {
        val s = BudgetUiState(SampleData.budgets, SampleData.finishedBudgets, SampleData.assets)
        assertEquals(1_455_000L, s.totalUsed)
        assertEquals(2_080_000L, s.totalLimit)
        assertEquals(625_000L, s.totalRemaining)
        assertEquals(4, s.warningCount)
    }
}
