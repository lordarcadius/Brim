package com.vipuljha.brim.domain

import java.time.Clock
import java.time.Duration
import java.time.LocalDate
import java.time.ZonedDateTime
import javax.inject.Inject
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow

/** The local calendar day, as a value and as a stream that moves on at midnight. */
interface CurrentDay {
    fun today(): LocalDate

    fun changes(): Flow<LocalDate>
}

class ClockCurrentDay @Inject constructor(private val clock: Clock) : CurrentDay {
    override fun today(): LocalDate = LocalDate.now(clock)

    override fun changes(): Flow<LocalDate> = flow {
        while (true) {
            val now = ZonedDateTime.now(clock)
            emit(now.toLocalDate())
            val midnight = now.toLocalDate().plusDays(1).atStartOfDay(now.zone)
            delay(Duration.between(now, midnight).toMillis().coerceAtLeast(1))
        }
    }.distinctUntilChanged()
}
