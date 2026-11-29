package com.vipuljha.brim.model

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters

/** Calendar days from [start] to [endInclusive]. */
data class DateRange(val start: LocalDate, val endInclusive: LocalDate) {
    init {
        require(start <= endInclusive) { "start $start is after end $endInclusive" }
    }

    val length: Int get() = ChronoUnit.DAYS.between(start, endInclusive).toInt() + 1

    operator fun contains(date: LocalDate) = date in start..endInclusive

    fun days(): List<LocalDate> = List(length) { start.plusDays(it.toLong()) }

    companion object {
        fun weekOf(date: LocalDate) = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            .let { monday -> DateRange(monday, monday.plusDays(6)) }

        fun monthOf(month: YearMonth) = DateRange(month.atDay(1), month.atEndOfMonth())
    }
}
