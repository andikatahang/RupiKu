package com.nucleus.rupiku.domain.budget

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class BudgetPeriodTest {
    private val mon14 = LocalDate.of(2026, 12, 14)

    @Test fun `weekly runs Monday to Sunday`() {
        assertEquals(LocalDate.of(2026, 12, 14), WeeklyPeriod.start(LocalDate.of(2026, 12, 20)))
        assertEquals(LocalDate.of(2026, 12, 20), WeeklyPeriod.end(mon14))
    }

    @Test fun `monthly follows calendar month including leap February`() {
        assertEquals(LocalDate.of(2026, 12, 1), MonthlyPeriod.start(mon14))
        assertEquals(LocalDate.of(2026, 12, 31), MonthlyPeriod.end(mon14))
        assertEquals(LocalDate.of(2028, 2, 29), MonthlyPeriod.end(LocalDate.of(2028, 2, 10)))
    }

    @Test fun `yearly follows calendar year`() {
        assertEquals(LocalDate.of(2026, 1, 1), YearlyPeriod.start(mon14))
        assertEquals(LocalDate.of(2026, 12, 31), YearlyPeriod.end(mon14))
    }

    @Test fun `remaining days include today`() {
        assertEquals(18, MonthlyPeriod.remainingDays(mon14))
        assertEquals(7, WeeklyPeriod.remainingDays(mon14))
        assertEquals(1, MonthlyPeriod.remainingDays(LocalDate.of(2026, 12, 31)))
    }

    @Test fun `remaining days is zero after the end`() {
        assertEquals(0, MonthlyPeriod.remainingDays(mon14, end = LocalDate.of(2026, 12, 6)))
    }

    @Test fun `next start is the day after end`() {
        assertEquals(LocalDate.of(2027, 1, 1), MonthlyPeriod.nextStart(LocalDate.of(2026, 12, 1)))
        assertEquals(LocalDate.of(2026, 12, 21), WeeklyPeriod.nextStart(mon14))
    }

    @Test fun `period type maps to period object`() {
        assertEquals(MonthlyPeriod, BudgetPeriodType.MONTHLY.toPeriod())
    }
}
