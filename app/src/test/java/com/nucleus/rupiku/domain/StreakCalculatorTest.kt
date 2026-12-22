package com.nucleus.rupiku.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class StreakCalculatorTest {

    private fun d(day: Int) = LocalDate.of(2026, 12, day)

    @Test fun `single recording day does not light streak yet`() {
        val status = StreakCalculator.calculate(listOf(d(15), d(15), d(15)), today = d(15))
        assertEquals(0, status.activeDays)
        assertFalse(status.isLit)
        assertFalse(status.needsReminderToday)
    }

    @Test fun `two consecutive days lights streak starting at 1`() {
        val status = StreakCalculator.calculate(listOf(d(15), d(16)), today = d(16))
        assertEquals(1, status.activeDays)
        assertTrue(status.isLit)
        assertFalse(status.needsReminderToday)
    }

    @Test fun `three consecutive days reaches streak 2`() {
        val status = StreakCalculator.calculate(listOf(d(15), d(16), d(17)), today = d(17))
        assertEquals(2, status.activeDays)
        assertTrue(status.isLit)
    }

    @Test fun `lit streak triggers evening reminder next day before recording`() {
        val status = StreakCalculator.calculate(listOf(d(15), d(16)), today = d(17))
        assertEquals(1, status.activeDays)
        assertTrue(status.isLit)
        assertTrue(status.needsReminderToday)
        assertFalse(status.inGraceDay)
    }

    @Test fun `missing one full day enters 1-day grace period and recording continues streak`() {
        // Catat tgl 15 & 16 (streak 1), bolong tgl 17 -> pada tgl 18 berada di hari toleransi.
        val grace = StreakCalculator.calculate(listOf(d(15), d(16)), today = d(18))
        assertEquals(0, grace.activeDays)
        assertTrue(grace.inGraceDay)
        assertEquals(1, grace.recoverableDays)
        assertTrue(grace.needsReminderToday)

        // Begitu mencatat pada tgl 18, streak otomatis berlanjut (bukan reset ke 0).
        val continued = StreakCalculator.calculate(listOf(d(15), d(16), d(18)), today = d(18))
        assertEquals(2, continued.activeDays)
        assertTrue(continued.isLit)
        assertFalse(continued.inGraceDay)
    }

    @Test fun `missing two full days resets streak and requires two consecutive days again`() {
        // Catat tgl 15 & 16, bolong tgl 17 & 18, baru catat tgl 19 -> reset ke hari ke-1 (belum menyala).
        val resetDay1 = StreakCalculator.calculate(listOf(d(15), d(16), d(19)), today = d(19))
        assertEquals(0, resetDay1.activeDays)
        assertFalse(resetDay1.isLit)

        // Lanjut catat tgl 20 -> kembali menyala mulai dari 1.
        val litAgain = StreakCalculator.calculate(listOf(d(15), d(16), d(19), d(20)), today = d(20))
        assertEquals(1, litAgain.activeDays)
        assertTrue(litAgain.isLit)
    }

    @Test
    fun `streak terbaik tetap tercatat setelah streak putus`() {
        val dates = (1..6).map { LocalDate.of(2026, 12, it) } + LocalDate.of(2026, 12, 20)
        val status = StreakCalculator.calculate(dates, today = LocalDate.of(2026, 12, 20))
        assertEquals(0, status.activeDays)
        assertEquals(5, status.bestDays) // hari pertama belum menyala
    }
}
