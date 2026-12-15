package com.nucleus.rupiku.domain.budget

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit

enum class BudgetPeriodType(val label: String) {
    WEEKLY("Mingguan"),
    MONTHLY("Bulanan"),
    YEARLY("Tahunan");

    fun toPeriod(): BudgetPeriod = when (this) {
        WEEKLY -> WeeklyPeriod
        MONTHLY -> MonthlyPeriod
        YEARLY -> YearlyPeriod
    }
}

/**
 * Periode kalender sebuah bajet. Subclass hanya menentukan awal dan akhir periode;
 * sisa hari dan awal periode berikutnya dihitung sama untuk semuanya.
 */
abstract class BudgetPeriod {
    abstract fun start(date: LocalDate): LocalDate
    abstract fun end(date: LocalDate): LocalDate

    /** Sisa hari sampai [end], termasuk hari ini; 0 jika periode sudah lewat. */
    fun remainingDays(today: LocalDate, end: LocalDate = end(today)): Int =
        (ChronoUnit.DAYS.between(today, end) + 1).coerceAtLeast(0).toInt()

    fun nextStart(start: LocalDate): LocalDate = end(start).plusDays(1)
}

object WeeklyPeriod : BudgetPeriod() {
    override fun start(date: LocalDate): LocalDate = date.with(DayOfWeek.MONDAY)
    override fun end(date: LocalDate): LocalDate = start(date).plusDays(6)
}

object MonthlyPeriod : BudgetPeriod() {
    override fun start(date: LocalDate): LocalDate = date.withDayOfMonth(1)
    override fun end(date: LocalDate): LocalDate = date.withDayOfMonth(date.lengthOfMonth())
}

object YearlyPeriod : BudgetPeriod() {
    override fun start(date: LocalDate): LocalDate = date.withDayOfYear(1)
    override fun end(date: LocalDate): LocalDate = date.withDayOfYear(date.lengthOfYear())
}
