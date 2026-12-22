package com.nucleus.rupiku.domain.subscription

import java.time.LocalDate

object DueDate {
    /** Maju satu periode; tanggal 29–31 memakai hari terakhir pada bulan pendek (DECISIONS §5). */
    fun advance(date: LocalDate, period: BillingPeriod, dueDay: Int): LocalDate {
        val next = if (period == BillingPeriod.MONTHLY) date.plusMonths(1) else date.plusYears(1)
        return next.withDayOfMonth(minOf(dueDay, next.lengthOfMonth()))
    }
}
