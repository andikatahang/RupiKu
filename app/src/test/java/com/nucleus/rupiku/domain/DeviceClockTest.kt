package com.nucleus.rupiku.domain

import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.TimeZone

class DeviceClockTest {
    @Test
    fun `mengikuti zona waktu yang berubah setelah jam dibuat`() {
        val original = TimeZone.getDefault()
        try {
            TimeZone.setDefault(TimeZone.getTimeZone("Asia/Jakarta"))
            val clock = DeviceClock()

            TimeZone.setDefault(TimeZone.getTimeZone("Asia/Jayapura"))

            val expected = LocalDateTime.now(ZoneId.of("Asia/Jayapura"))
            assertTrue(Duration.between(expected, LocalDateTime.now(clock)).abs() < Duration.ofMinutes(1))
        } finally {
            TimeZone.setDefault(original)
        }
    }
}
