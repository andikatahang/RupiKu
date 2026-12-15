package com.nucleus.rupiku.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class IndoDateTest {
    private val day = LocalDate.of(2026, 12, 14)

    @Test fun `formats Indonesian dates`() {
        assertEquals("14 Des", IndoDate.short(day))
        assertEquals("14 Des, Senin", IndoDate.withDay(day))
        assertEquals("14 Des 2026", IndoDate.full(day))
        assertEquals("Des 2026", IndoDate.monthYear(day))
        assertEquals("Desember", IndoDate.monthName(day))
        assertEquals("01/12", IndoDate.numeric(LocalDate.of(2026, 12, 1)))
        assertEquals("05/03", IndoDate.numeric(LocalDate.of(2026, 3, 5)))
    }

    @Test fun `relative due labels`() {
        assertEquals("Hari ini", IndoDate.relativeDue(day, day))
        assertEquals("Besok", IndoDate.relativeDue(day, day.plusDays(1)))
        assertEquals("2 hari lagi", IndoDate.relativeDue(day, day.plusDays(2)))
        assertEquals("Lewat 3 hari", IndoDate.relativeDue(day, day.minusDays(3)))
    }
}
