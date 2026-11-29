package com.vipuljha.brim.ui.format

import com.google.common.truth.Truth.assertThat
import java.time.LocalTime
import org.junit.Test

class ReminderSummaryTest {
    @Test
    fun countsBothEndsOfTheWindow() {
        assertThat(remindersPerDay(LocalTime.of(7, 30), LocalTime.of(22, 30), 60)).isEqualTo(16)
        assertThat(remindersPerDay(LocalTime.of(8, 0), LocalTime.of(22, 0), 120)).isEqualTo(8)
    }

    @Test
    fun overnightWindowsWrapPastMidnight() {
        assertThat(remindersPerDay(LocalTime.of(22, 0), LocalTime.of(6, 0), 60)).isEqualTo(9)
    }

    @Test
    fun aWindowShorterThanOneIntervalStillGetsOneReminder() {
        assertThat(remindersPerDay(LocalTime.of(9, 0), LocalTime.of(9, 20), 60)).isEqualTo(1)
    }
}
