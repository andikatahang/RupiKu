package com.nucleus.rupiku.domain

import java.time.Clock
import java.time.Instant
import java.time.ZoneId

/** Jam HP yang zonanya dibaca setiap kali; Clock.systemDefaultZone() membekukan zona saat dibuat. */
class DeviceClock : Clock() {
    override fun getZone(): ZoneId = ZoneId.systemDefault()

    override fun instant(): Instant = Instant.now()

    override fun withZone(zone: ZoneId): Clock = system(zone)
}
