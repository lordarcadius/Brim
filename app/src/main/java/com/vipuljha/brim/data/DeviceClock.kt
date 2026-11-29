package com.vipuljha.brim.data

import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneId

/** Moves the app's clock for testing reminders. Only debug builds provide one. */
fun interface ClockShift {
    fun offset(): Duration
}

/** System time in the phone's current zone, read on every call so a zone change needs no restart. */
class DeviceClock(private val shift: ClockShift? = null) : Clock() {
    override fun getZone(): ZoneId = ZoneId.systemDefault()

    override fun withZone(zone: ZoneId): Clock = system(zone)

    override fun instant(): Instant = Instant.now().plus(offset())

    internal fun offset(): Duration = shift?.offset() ?: Duration.ZERO
}

/** Converts an app time to the real time the system uses for alarms. */
fun Clock.toSystemTime(instant: Instant): Instant = if (this is DeviceClock) instant.minus(offset()) else instant
