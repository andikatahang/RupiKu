package com.nucleus.rupiku.domain.budget

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.math.BigDecimal

class BudgetCalculatorTest {
    @Test fun `parses comma decimal value between 0 and 1`() {
        assertEquals(BigDecimal("0.10"), BudgetCalculator.parseValue("0,10"))
        assertEquals(BigDecimal("1"), BudgetCalculator.parseValue("1"))
        assertNull(BudgetCalculator.parseValue("0"))
        assertNull(BudgetCalculator.parseValue("1,5"))
        assertNull(BudgetCalculator.parseValue("abc"))
        assertNull(BudgetCalculator.parseValue(""))
    }

    @Test fun `limit from value floors to rupiah`() {
        assertEquals(197_500L, BudgetCalculator.limitFromValue(BigDecimal("0.10"), 1_975_000))
        assertEquals(500_000L, BudgetCalculator.limitFromValue(BigDecimal("0.25"), 2_000_000))
        assertEquals(33L, BudgetCalculator.limitFromValue(BigDecimal("0.333"), 100))
    }

    @Test fun `daily allowance is remaining divided by remaining days, floored`() {
        assertEquals(26_388L, BudgetCalculator.dailyAllowance(475_000, 18))
        assertEquals(27_777L, BudgetCalculator.dailyAllowance(500_000, 18))
        assertEquals(0L, BudgetCalculator.dailyAllowance(-5_000, 10))
        assertEquals(0L, BudgetCalculator.dailyAllowance(5_000, 0))
    }

    @Test fun `status thresholds`() {
        assertEquals(BudgetStatus.SAFE, BudgetCalculator.status(79.9))
        assertEquals(BudgetStatus.WARNING, BudgetCalculator.status(80.0))
        assertEquals(BudgetStatus.WARNING, BudgetCalculator.status(100.0))
        assertEquals(BudgetStatus.OVER, BudgetCalculator.status(100.1))
    }

    @Test fun `used percent handles zero limit`() {
        assertEquals(85.0, BudgetCalculator.usedPercent(170_000, 200_000), 0.0001)
        assertEquals(0.0, BudgetCalculator.usedPercent(10, 0), 0.0)
    }
}
