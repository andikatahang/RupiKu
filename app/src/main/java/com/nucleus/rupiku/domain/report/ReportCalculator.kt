package com.nucleus.rupiku.domain.report

import com.nucleus.rupiku.domain.budget.MonthlyPeriod
import com.nucleus.rupiku.domain.budget.WeeklyPeriod
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.roundToInt

data class DateRange(val start: LocalDate, val end: LocalDate)

data class ReportSlice<K>(val key: K, val amount: Long, val percent: Int)

data class Report<K>(val total: Long, val previousTotal: Long, val slices: List<ReportSlice<K>>)

object ReportCalculator {
    fun month(period: YearMonth): DateRange {
        val day = period.atDay(1)
        return DateRange(MonthlyPeriod.start(day), MonthlyPeriod.end(day))
    }

    /** Minggu yang memuat hari ini, atau minggu terakhir pada bulan lampau yang dipilih. */
    fun week(period: YearMonth, today: LocalDate): DateRange {
        val day = if (YearMonth.from(today) == period) today else period.atEndOfMonth()
        return DateRange(WeeklyPeriod.start(day), WeeklyPeriod.end(day))
    }

    fun previousMonth(period: YearMonth): DateRange = month(period.minusMonths(1))

    fun previousWeek(range: DateRange): DateRange = DateRange(range.start.minusWeeks(1), range.end.minusWeeks(1))

    /** K = kunci kategori untuk pengeluaran, id aset untuk pemasukan. */
    fun <K> summarize(current: List<Pair<K, Long>>, previousTotal: Long): Report<K> {
        val total = current.sumOf { it.second }
        val slices = current.groupBy({ it.first }, { it.second })
            .map { (key, amounts) ->
                val amount = amounts.sum()
                ReportSlice(key, amount, (amount * 100.0 / total).roundToInt())
            }
            .sortedByDescending { it.amount }
        return Report(total, previousTotal, slices)
    }
}
