package com.vipuljha.brim.domain

import app.cash.turbine.test
import com.google.common.truth.Truth.assertThat
import com.vipuljha.brim.testing.SchedulerClock
import com.vipuljha.brim.testing.at
import com.vipuljha.brim.testing.day
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.test.runTest
import org.junit.Test

class ClockCurrentDayTest {
    @Test
    fun emitsTodayThenTheNextDayAtLocalMidnight() = runTest {
        val currentDay = ClockCurrentDay(SchedulerClock(testScheduler, at(day(11, 29), 22, 30)))

        assertThat(currentDay.today()).isEqualTo(day(11, 29))
        currentDay.changes().test {
            assertThat(awaitItem()).isEqualTo(day(11, 29))
            testScheduler.advanceTimeBy(89.minutes)
            expectNoEvents()
            testScheduler.advanceTimeBy(2.minutes)
            assertThat(awaitItem()).isEqualTo(day(11, 30))
        }
    }
}
