package com.nucleus.rupiku.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class ReminderTimeTest {
    private fun at(day: Int, hour: Int, minute: Int = 0) =
        ZonedDateTime.of(2026, 12, day, hour, minute, 0, 0, ZoneId.of("Asia/Jakarta"))

    @Test
    fun `sebelum jam 19 dijadwalkan hari ini`() = assertEquals(at(25, 19), nextReminderAt(at(25, 18, 59)))

    @Test
    fun `tepat atau setelah jam 19 dijadwalkan besok`() {
        assertEquals(at(26, 19), nextReminderAt(at(25, 19)))
        assertEquals(at(26, 19), nextReminderAt(at(25, 23, 30)))
    }
}
