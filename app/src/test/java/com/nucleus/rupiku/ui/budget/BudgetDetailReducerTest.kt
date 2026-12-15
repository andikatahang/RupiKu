package com.nucleus.rupiku.ui.budget

import com.nucleus.rupiku.ui.sample.SampleData
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BudgetDetailReducerTest {
    @Test fun `delete asks for confirmation and can be dismissed`() {
        val s = BudgetDetailUiState(SampleData.budgets.first(), SampleData.assets, emptyList()).reduce(BudgetDetailEvent.DeleteClicked)
        assertTrue(s.confirmDelete)
        assertFalse(s.reduce(BudgetDetailEvent.DeleteDismissed).confirmDelete)
    }
}
