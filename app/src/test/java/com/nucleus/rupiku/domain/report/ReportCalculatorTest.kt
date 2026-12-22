package com.nucleus.rupiku.domain.report

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class ReportCalculatorTest {
    private fun range(start: String, end: String) = DateRange(LocalDate.parse(start), LocalDate.parse(end))

    private val today = LocalDate.of(2026, 12, 14)

    @Test
    fun slicesAreMergedPerKeyAndSortedByAmountDescending() {
        val report = ReportCalculator.summarize(
            current = listOf("minuman" to 10_000L, "makanan" to 40_000L, "minuman" to 20_000L, "air" to 5_000L),
            previousTotal = 50_000L,
        )

        assertEquals(75_000L, report.total)
        assertEquals(50_000L, report.previousTotal)
        assertEquals(
            listOf(
                ReportSlice("makanan", 40_000L, 53),
                ReportSlice("minuman", 30_000L, 40),
                ReportSlice("air", 5_000L, 7),
            ),
            report.slices,
        )
    }

    @Test
    fun emptyListGivesZeroTotalWithoutDivisionByZero() {
        val report = ReportCalculator.summarize(emptyList<Pair<Long, Long>>(), previousTotal = 0L)

        assertEquals(Report<Long>(0L, 0L, emptyList()), report)
    }

    @Test
    fun monthCoversWholeCalendarMonth() {
        assertEquals(range("2026-12-01", "2026-12-31"), ReportCalculator.month(YearMonth.of(2026, 12)))
    }

    @Test
    fun weekOfCurrentMonthContainsTodayAndPreviousWeekIsSevenDaysBefore() {
        val week = ReportCalculator.week(YearMonth.of(2026, 12), today)

        assertEquals(range("2026-12-14", "2026-12-20"), week)
        assertEquals(range("2026-12-07", "2026-12-13"), ReportCalculator.previousWeek(week))
    }

    @Test
    fun weekOfPastMonthIsItsLastWeek() {
        assertEquals(range("2026-11-30", "2026-12-06"), ReportCalculator.week(YearMonth.of(2026, 11), today))
    }

    @Test
    fun previousMonthCrossesYearBoundary() {
        assertEquals(range("2026-12-01", "2026-12-31"), ReportCalculator.previousMonth(YearMonth.of(2027, 1)))
    }
}
