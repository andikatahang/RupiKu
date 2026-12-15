package com.nucleus.rupiku.domain

import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

/** Format tanggal Indonesia tanpa bergantung pada data locale perangkat. */
object IndoDate {
    private val MONTHS = listOf("Jan", "Feb", "Mar", "Apr", "Mei", "Jun", "Jul", "Agu", "Sep", "Okt", "Nov", "Des")
    private val MONTHS_FULL = listOf(
        "Januari", "Februari", "Maret", "April", "Mei", "Juni",
        "Juli", "Agustus", "September", "Oktober", "November", "Desember",
    )
    private val DAYS = listOf("Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu", "Minggu")

    fun short(date: LocalDate) = "${date.dayOfMonth} ${MONTHS[date.monthValue - 1]}"
    fun withDay(date: LocalDate) = "${short(date)}, ${DAYS[date.dayOfWeek.value - 1]}"
    fun full(date: LocalDate) = "${short(date)} ${date.year}"
    fun monthYear(date: LocalDate) = "${MONTHS[date.monthValue - 1]} ${date.year}"
    fun monthYear(period: YearMonth) = "${MONTHS[period.monthValue - 1]} ${period.year}"
    fun shortMonth(month: Int) = MONTHS[month - 1]
    fun monthName(date: LocalDate) = MONTHS_FULL[date.monthValue - 1]
    fun numeric(date: LocalDate) =
        "${date.dayOfMonth.toString().padStart(2, '0')}/${date.monthValue.toString().padStart(2, '0')}"

    fun relativeDue(today: LocalDate, due: LocalDate): String {
        val days = ChronoUnit.DAYS.between(today, due)
        return when {
            days == 0L -> "Hari ini"
            days == 1L -> "Besok"
            days > 1L -> "$days hari lagi"
            else -> "Lewat ${-days} hari"
        }
    }
}
