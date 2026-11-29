package com.vipuljha.brim.data

import com.google.common.truth.Truth.assertThat
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.util.TimeZone
import org.junit.After
import org.junit.Test

class DeviceClockTest {
    private val original = TimeZone.getDefault()

    @After
    fun restore() = TimeZone.setDefault(original)

    @Test
    fun followsTheSystemZone_withoutBeingRecreated() {
        val clock = DeviceClock()

        TimeZone.setDefault(TimeZone.getTimeZone("Asia/Kolkata"))
        assertThat(clock.zone).isEqualTo(ZoneId.of("Asia/Kolkata"))
        TimeZone.setDefault(TimeZone.getTimeZone("America/New_York"))
        assertThat(clock.zone).isEqualTo(ZoneId.of("America/New_York"))
    }

    @Test
    fun readsTheCurrentTime() {
        assertThat(Duration.between(DeviceClock().instant(), Instant.now()).abs()).isLessThan(Duration.ofSeconds(5))
    }
}
