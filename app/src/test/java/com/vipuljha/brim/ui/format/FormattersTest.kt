package com.vipuljha.brim.ui.format

import com.google.common.truth.Truth.assertThat
import java.time.LocalTime
import java.util.Locale
import org.junit.Test

class FormattersTest {
    private val us = Locale.US

    @Test
    fun millilitresUseGroupingAndNoDecimals() {
        assertThat(formatAmount(1500, ounces = false, locale = us)).isEqualTo("1,500")
        assertThat(formatAmount(250, ounces = false, locale = us)).isEqualTo("250")
    }

    @Test
    fun ouncesShowOneDecimalWhenNeeded() {
        assertThat(formatAmount(2000, ounces = true, locale = us)).isEqualTo("67.6")
        assertThat(formatAmount(237, ounces = true, locale = us)).isEqualTo("8")
    }

    @Test
    fun litresForLargeTotals() {
        assertThat(formatLitres(53_900, locale = us)).isEqualTo("53.9")
        assertThat(formatLitres(309_000, locale = us)).isEqualTo("309")
    }

    @Test
    fun timesFollowTheTwelveOrTwentyFourHourSetting() {
        assertThat(formatTime(LocalTime.of(15, 0), is24Hour = true, locale = us)).isEqualTo("15:00")
        assertThat(formatTime(LocalTime.of(7, 30), is24Hour = true, locale = us)).isEqualTo("07:30")
        assertThat(formatTime(LocalTime.of(15, 0), is24Hour = false, locale = us)).isEqualTo("3:00 PM")
    }

    @Test
    fun durationsSplitIntoHoursAndMinutes() {
        assertThat(splitDuration(72)).isEqualTo(1 to 12)
        assertThat(splitDuration(42)).isEqualTo(0 to 42)
        assertThat(splitDuration(120)).isEqualTo(2 to 0)
    }

    @Test
    fun greetingFollowsTheTimeOfDay() {
        assertThat(greetingFor(LocalTime.of(5, 0))).isEqualTo(Greeting.Morning)
        assertThat(greetingFor(LocalTime.of(11, 59))).isEqualTo(Greeting.Morning)
        assertThat(greetingFor(LocalTime.of(12, 0))).isEqualTo(Greeting.Afternoon)
        assertThat(greetingFor(LocalTime.of(18, 0))).isEqualTo(Greeting.Evening)
        assertThat(greetingFor(LocalTime.of(4, 59))).isEqualTo(Greeting.Evening)
    }
}
