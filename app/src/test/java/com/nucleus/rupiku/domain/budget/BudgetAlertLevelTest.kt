package com.nucleus.rupiku.domain.budget

import org.junit.Assert.assertEquals
import org.junit.Test

class BudgetAlertLevelTest {
    @Test
    fun `level mengikuti batas 80 dan lebih dari 100 persen`() {
        assertEquals(0, budgetAlertLevel(used = 79_999, limit = 100_000))
        assertEquals(ALERT_NEAR, budgetAlertLevel(used = 80_000, limit = 100_000))
        assertEquals(ALERT_NEAR, budgetAlertLevel(used = 100_000, limit = 100_000))
        assertEquals(ALERT_OVER, budgetAlertLevel(used = 100_001, limit = 100_000))
    }

    @Test
    fun `batas nol tidak memicu peringatan`() {
        assertEquals(0, budgetAlertLevel(used = 50_000, limit = 0))
    }
}
