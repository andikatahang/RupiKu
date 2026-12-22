package com.nucleus.rupiku.domain.subscription

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class DueDateTest {
    @Test
    fun day31ReturnsToOriginalDayAfterFebruary() {
        val february = DueDate.advance(LocalDate.of(2027, 1, 31), BillingPeriod.MONTHLY, 31)
        assertEquals(LocalDate.of(2027, 2, 28), february)
        assertEquals(LocalDate.of(2027, 3, 31), DueDate.advance(february, BillingPeriod.MONTHLY, 31))
    }

    @Test
    fun leapDayYearlyFallsBackAndReturns() {
        val next = DueDate.advance(LocalDate.of(2028, 2, 29), BillingPeriod.YEARLY, 29)
        assertEquals(LocalDate.of(2029, 2, 28), next)
        assertEquals(LocalDate.of(2032, 2, 29), DueDate.advance(LocalDate.of(2031, 2, 28), BillingPeriod.YEARLY, 29))
    }

    @Test
    fun monthlyCrossesYear() {
        assertEquals(
            LocalDate.of(2027, 1, 10),
            DueDate.advance(LocalDate.of(2026, 12, 10), BillingPeriod.MONTHLY, 10),
        )
    }
}
