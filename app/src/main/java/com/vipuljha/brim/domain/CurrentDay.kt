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
            // A long delay can oversleep (it stops while the phone sleeps), so check at least each minute.
            delay(Duration.between(now, midnight).toMillis().coerceIn(1, MAX_WAIT_MILLIS))
        }
    }.distinctUntilChanged()
}

private const val MAX_WAIT_MILLIS = 60_000L
