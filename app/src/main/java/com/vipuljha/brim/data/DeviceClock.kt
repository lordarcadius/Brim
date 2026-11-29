package com.vipuljha.brim.data

import java.time.Clock
import java.time.Instant
import java.time.ZoneId

/** System time in the phone's current zone, read on every call so a zone change needs no restart. */
class DeviceClock : Clock() {
    override fun getZone(): ZoneId = ZoneId.systemDefault()

    override fun withZone(zone: ZoneId): Clock = system(zone)

    override fun instant(): Instant = Instant.now()
}
