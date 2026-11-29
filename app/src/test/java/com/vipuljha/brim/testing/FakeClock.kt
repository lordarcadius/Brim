package com.vipuljha.brim.testing

import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestCoroutineScheduler

val TEST_ZONE: ZoneId = ZoneId.of("Europe/Berlin")

/** A clock tests move by hand. Its zone can change, like a phone's. */
class FakeClock(
    private var now: Instant = Instant.parse("2026-11-29T12:00:00Z"),
    private var zoneId: ZoneId = TEST_ZONE
) : Clock() {
    override fun instant(): Instant = now

    override fun getZone(): ZoneId = zoneId

    override fun withZone(zone: ZoneId): Clock = FakeClock(now, zone)

    fun set(instant: Instant) {
        now = instant
    }

    fun advanceBy(duration: Duration) {
        now += duration
    }

    fun setZone(zone: ZoneId) {
        zoneId = zone
    }
}

/** A clock that follows a coroutine test's virtual time. */
@OptIn(ExperimentalCoroutinesApi::class)
class SchedulerClock(
    private val scheduler: TestCoroutineScheduler,
    private val start: Instant,
    private val zoneId: ZoneId = TEST_ZONE
) : Clock() {
    override fun instant(): Instant = start.plusMillis(scheduler.currentTime)

    override fun getZone(): ZoneId = zoneId

    override fun withZone(zone: ZoneId): Clock = SchedulerClock(scheduler, start, zone)
}
