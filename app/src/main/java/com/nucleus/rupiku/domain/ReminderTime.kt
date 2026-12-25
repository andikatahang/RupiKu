package com.nucleus.rupiku.domain

import java.time.LocalTime
import java.time.ZonedDateTime

const val REMINDER_HOUR = 19

fun nextReminderAt(now: ZonedDateTime): ZonedDateTime {
    val today = now.with(LocalTime.of(REMINDER_HOUR, 0))
    return if (today.isAfter(now)) today else today.plusDays(1)
}
