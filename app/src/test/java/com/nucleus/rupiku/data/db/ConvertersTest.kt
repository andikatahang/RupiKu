package com.nucleus.rupiku.data.db

import com.nucleus.rupiku.domain.InputSource
import com.nucleus.rupiku.domain.TransactionType
import com.nucleus.rupiku.domain.budget.BudgetPeriodType
import com.nucleus.rupiku.domain.budget.LimitType
import com.nucleus.rupiku.domain.subscription.BillingPeriod
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate

class ConvertersTest {
    private val converters = Converters()

    @Test
    fun localDateRoundTripAndLeapDay() {
        val date = LocalDate.of(2024, 2, 29)
        assertEquals("2024-02-29", converters.fromLocalDate(date))
        assertEquals(date, converters.toLocalDate("2024-02-29"))
        assertNull(converters.fromLocalDate(null))
        assertNull(converters.toLocalDate(null))
    }

    @Test
    fun transactionTypeRoundTrip() {
        TransactionType.entries.forEach { type ->
            val stored = converters.fromTransactionType(type)
            assertEquals(type.name, stored)
            assertEquals(type, converters.toTransactionType(stored))
        }
        assertNull(converters.fromTransactionType(null))
        assertNull(converters.toTransactionType(null))
    }

    @Test
    fun inputSourceRoundTrip() {
        InputSource.entries.forEach { source ->
            val stored = converters.fromInputSource(source)
            assertEquals(source.name, stored)
            assertEquals(source, converters.toInputSource(stored))
        }
        assertNull(converters.fromInputSource(null))
        assertNull(converters.toInputSource(null))
    }

    @Test
    fun limitTypeRoundTrip() {
        LimitType.entries.forEach { type ->
            val stored = converters.fromLimitType(type)
            assertEquals(type.name, stored)
            assertEquals(type, converters.toLimitType(stored))
        }
        assertNull(converters.fromLimitType(null))
        assertNull(converters.toLimitType(null))
    }

    @Test
    fun budgetPeriodTypeRoundTrip() {
        BudgetPeriodType.entries.forEach { period ->
            val stored = converters.fromBudgetPeriodType(period)
            assertEquals(period.name, stored)
            assertEquals(period, converters.toBudgetPeriodType(stored))
        }
        assertNull(converters.fromBudgetPeriodType(null))
        assertNull(converters.toBudgetPeriodType(null))
    }

    @Test
    fun billingPeriodRoundTrip() {
        BillingPeriod.entries.forEach { period ->
            val stored = converters.fromBillingPeriod(period)
            assertEquals(period.name, stored)
            assertEquals(period, converters.toBillingPeriod(stored))
        }
        assertNull(converters.fromBillingPeriod(null))
        assertNull(converters.toBillingPeriod(null))
    }

    @Test
    fun bigDecimalRoundTripPreservesScale() {
        val samples = listOf(BigDecimal("0.10"), BigDecimal("1"), BigDecimal("0.25"), BigDecimal("0.3333"))
        samples.forEach { value ->
            val stored = converters.fromBigDecimal(value)
            assertEquals(value.toPlainString(), stored)
            assertEquals(0, value.compareTo(converters.toBigDecimal(stored)))
            assertEquals(value, converters.toBigDecimal(stored))
        }
        assertNull(converters.fromBigDecimal(null))
        assertNull(converters.toBigDecimal(null))
    }
}
