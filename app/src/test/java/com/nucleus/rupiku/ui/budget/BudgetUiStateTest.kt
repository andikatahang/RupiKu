package com.nucleus.rupiku.ui.budget

import com.nucleus.rupiku.ui.sample.SampleData
import org.junit.Assert.assertEquals
import org.junit.Test

class BudgetUiStateTest {
    @Test fun `half ring totals come from active budgets`() {
        val s = BudgetUiState(SampleData.budgets, SampleData.finishedBudgets, SampleData.assets)
        assertEquals(195_000L, s.totalUsed)
        assertEquals(700_000L, s.totalLimit)
        assertEquals(505_000L, s.totalRemaining)
        assertEquals(1, s.warningCount)
    }
}
