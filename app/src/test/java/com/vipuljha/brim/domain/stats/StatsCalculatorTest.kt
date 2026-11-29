package com.vipuljha.brim.domain.stats

import com.google.common.truth.Truth.assertThat
import com.vipuljha.brim.model.DailyTotal
import com.vipuljha.brim.model.DateRange
import com.vipuljha.brim.model.DayProgress
import com.vipuljha.brim.model.GoalChange
import com.vipuljha.brim.model.GoalPeriod
import com.vipuljha.brim.model.HeatLevel
import com.vipuljha.brim.model.HourlyTotal
import com.vipuljha.brim.model.MonthlyAverage
import com.vipuljha.brim.model.Streaks
import com.vipuljha.brim.model.Volume
import com.vipuljha.brim.testing.day
import com.vipuljha.brim.testing.goalChange
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Test

class StatsCalculatorTest {
    private val today = day(11, 29)

    private fun totals(vararg pairs: Pair<LocalDate, Int>) = pairs.map { (date, ml) -> DailyTotal(date, Volume(ml)) }

    private fun calculator(
        totals: List<DailyTotal>,
        goals: List<GoalChange> = emptyList(),
        today: LocalDate = this.today
    ) = StatsCalculator(totals, goals, today)

    @Test
    fun goalTimeline_usesTheLatestChangeOnOrBeforeTheDay() {
        val timeline = GoalTimeline(listOf(goalChange(day(9, 3), 2000), goalChange(day(6, 12), 1800)))

        assertThat(timeline.goalFor(day(6, 12))).isEqualTo(Volume(1800))
        assertThat(timeline.goalFor(day(9, 2))).isEqualTo(Volume(1800))
        assertThat(timeline.goalFor(day(9, 3))).isEqualTo(Volume(2000))
        assertThat(timeline.goalFor(day(11, 29))).isEqualTo(Volume(2000))
    }

    @Test
    fun goalTimeline_beforeTheFirstChangeUsesTheFirstGoal_andWithoutChangesTheDefault() {
        val timeline = GoalTimeline(listOf(goalChange(day(6, 12), 1800)))

        assertThat(timeline.goalFor(day(1, 1))).isEqualTo(Volume(1800))
        assertThat(GoalTimeline(emptyList()).goalFor(today)).isEqualTo(GoalChange.DEFAULT_GOAL)
    }

    @Test
    fun goalHistory_listsEachGoalWithItsDates_newestFirst() {
        val history = calculator(
            emptyList(),
            listOf(goalChange(day(6, 12), 1800), goalChange(day(9, 3), 2000))
        ).goalHistory()

        assertThat(history).containsExactly(
            GoalPeriod(Volume(2000), from = day(9, 3), to = null),
            GoalPeriod(Volume(1800), from = day(6, 12), to = day(9, 2))
        ).inOrder()
    }

    @Test
    fun firstDay_isTheEarlierOfTheFirstDrinkAndTheFirstGoal() {
        assertThat(calculator(totals(day(11, 25) to 500), listOf(goalChange(day(11, 24), 2000))).firstDay)
            .isEqualTo(day(11, 24))
        assertThat(calculator(totals(day(11, 25) to 500)).firstDay).isEqualTo(day(11, 25))
        assertThat(calculator(emptyList()).firstDay).isNull()
    }

    @Test
    fun dailyProgress_fillsEveryDayWithItsTotalAndGoal() {
        val goals = listOf(goalChange(day(6, 1), 2000), goalChange(day(11, 25), 1500))
        val progress = calculator(totals(day(11, 23) to 2000, day(11, 25) to 1500), goals)
            .dailyProgress(DateRange(day(11, 23), day(11, 26)))

        assertThat(progress).containsExactly(
            DayProgress(day(11, 23), Volume(2000), Volume(2000)),
            DayProgress(day(11, 24), Volume(0), Volume(2000)),
            DayProgress(day(11, 25), Volume(1500), Volume(1500)),
            DayProgress(day(11, 26), Volume(0), Volume(1500))
        ).inOrder()
    }

    @Test
    fun period_countsDaysFromFirstUseToYesterday_whileTodayIsInProgress() {
        val week = DateRange.weekOf(today)
        val stats = calculator(
            totals(
                day(11, 24) to 2100,
                day(11, 25) to 1800,
                day(11, 26) to 2000,
                day(11, 28) to 2500,
                day(11, 29) to 500
            ),
            listOf(goalChange(day(11, 24), 2000))
        ).period(week)

        assertThat(stats.days).hasSize(7)
        assertThat(stats.total).isEqualTo(Volume(8900))
        assertThat(stats.countedDays).isEqualTo(5)
        assertThat(stats.goalHitDays).isEqualTo(3)
        assertThat(stats.averageDaily).isEqualTo(Volume(1680))
        assertThat(stats.goalHitRate).isWithin(1e-9).of(0.6)
        assertThat(stats.bestDay).isEqualTo(DayProgress(day(11, 28), Volume(2500), Volume(2000)))
    }

    @Test
    fun period_countsTodayOnceItsGoalIsMet() {
        val stats = calculator(
            totals(day(11, 28) to 1000, day(11, 29) to 2000),
            listOf(goalChange(day(11, 28), 2000))
        ).period(DateRange.weekOf(today))

        assertThat(stats.countedDays).isEqualTo(2)
        assertThat(stats.goalHitDays).isEqualTo(1)
        assertThat(stats.averageDaily).isEqualTo(Volume(1500))
    }

    @Test
    fun period_withNothingCountedYet_hasNoAverageOrHitRate() {
        val firstDay = calculator(totals(today to 300)).period(DateRange.weekOf(today))
        val empty = calculator(emptyList()).period(DateRange.weekOf(today))

        assertThat(firstDay.countedDays).isEqualTo(0)
        assertThat(firstDay.averageDaily).isNull()
        assertThat(firstDay.goalHitRate).isNull()
        assertThat(firstDay.bestDay).isEqualTo(DayProgress(today, Volume(300), GoalChange.DEFAULT_GOAL))
        assertThat(empty.bestDay).isNull()
        assertThat(empty.total).isEqualTo(Volume.ZERO)
    }

    @Test
    fun period_inThePast_countsEveryDayAfterFirstUse() {
        val lastWeek = DateRange.weekOf(day(11, 22))
        val stats = calculator(totals(day(11, 16) to 2000, day(11, 20) to 1000)).period(lastWeek)

        assertThat(stats.countedDays).isEqualTo(7)
        assertThat(stats.goalHitDays).isEqualTo(1)
        assertThat(stats.averageDaily).isEqualTo(Volume(429))
    }

    @Test
    fun period_judgesEachDayAgainstTheGoalItHad() {
        val stats = calculator(
            totals(day(11, 23) to 1800, day(11, 24) to 1800),
            listOf(goalChange(day(6, 1), 1800), goalChange(day(11, 24), 2000))
        ).period(DateRange(day(11, 23), day(11, 24)))

        assertThat(stats.goalHitDays).isEqualTo(1)
        assertThat(stats.days.map { it.met }).containsExactly(true, false).inOrder()
    }

    @Test
    fun streaks_currentCountsBackFromYesterdayWhileTodayIsInProgress() {
        val goals = listOf(goalChange(day(10, 1), 2000))
        val history = totals(
            day(11, 1) to 2000, day(11, 2) to 2000, day(11, 3) to 2000,
            day(11, 4) to 2000, day(11, 5) to 2000, day(11, 6) to 2000,
            day(11, 24) to 1000,
            day(11, 25) to 2000, day(11, 26) to 2200, day(11, 27) to 2000, day(11, 28) to 2000,
            day(11, 29) to 400
        )

        assertThat(calculator(history, goals).streaks()).isEqualTo(Streaks(current = 4, best = 6))
    }

    @Test
    fun streaks_includeTodayOnceItsGoalIsMet() {
        val history = totals(day(11, 28) to 2000, day(11, 29) to 2000)

        assertThat(calculator(history).streaks()).isEqualTo(Streaks(current = 2, best = 2))
    }

    @Test
    fun streaks_breakOnAMissedDay() {
        val history = totals(day(11, 26) to 2000, day(11, 27) to 2000)

        assertThat(calculator(history).streaks()).isEqualTo(Streaks(current = 0, best = 2))
        assertThat(calculator(emptyList()).streaks()).isEqualTo(Streaks(current = 0, best = 0))
    }

    @Test
    fun hourDistribution_fillsAllHours_andFindsTwoSeparatePeaks() {
        val distribution = StatsCalculator.hourDistribution(
            listOf(
                HourlyTotal(9, Volume(500), 2),
                HourlyTotal(10, Volume(750), 3),
                HourlyTotal(11, Volume(700), 3),
                HourlyTotal(15, Volume(600), 2)
            )
        )

        assertThat(distribution.hours).hasSize(24)
        assertThat(distribution.hours.map { it.hour }).isEqualTo((0..23).toList())
        assertThat(distribution.hours[3]).isEqualTo(HourlyTotal(3, Volume.ZERO, 0))
        assertThat(distribution.hours[10]).isEqualTo(HourlyTotal(10, Volume(750), 3))
        assertThat(distribution.peakHours).containsExactly(10, 15).inOrder()
    }

    @Test
    fun hourDistribution_withoutDrinks_hasNoPeaks() {
        assertThat(StatsCalculator.hourDistribution(emptyList()).peakHours).isEmpty()
        assertThat(StatsCalculator.hourDistribution(listOf(HourlyTotal(8, Volume(250), 1))).peakHours)
            .containsExactly(8)
    }

    @Test
    fun heatmap_levelsEachDayByShareOfGoal() {
        val month = DateRange.monthOf(YearMonth.of(2026, 11))
        val heatmap = calculator(
            totals(
                day(11, 10) to 400,
                day(11, 11) to 1000,
                day(11, 12) to 1600,
                day(11, 13) to 2000
            ),
            listOf(goalChange(day(11, 10), 2000))
        ).heatmap(month)

        assertThat(heatmap).hasSize(30)
        val byDay = heatmap.associateBy { it.date.dayOfMonth }
        assertThat(byDay.getValue(9).isBeforeFirstUse).isTrue()
        assertThat(byDay.getValue(9).level).isEqualTo(HeatLevel.NONE)
        assertThat(byDay.getValue(10).level).isEqualTo(HeatLevel.LOW)
        assertThat(byDay.getValue(11).level).isEqualTo(HeatLevel.MEDIUM)
        assertThat(byDay.getValue(12).level).isEqualTo(HeatLevel.HIGH)
        assertThat(byDay.getValue(13).level).isEqualTo(HeatLevel.GOAL_MET)
        assertThat(byDay.getValue(14).level).isEqualTo(HeatLevel.NONE)
        assertThat(byDay.getValue(14).isBeforeFirstUse).isFalse()
        assertThat(byDay.getValue(29).isFuture).isFalse()
        assertThat(byDay.getValue(30).isFuture).isTrue()
        assertThat(byDay.getValue(13).total).isEqualTo(Volume(2000))
        assertThat(byDay.getValue(13).goal).isEqualTo(Volume(2000))
    }

    @Test
    fun monthlyAverages_averageCountedDaysAgainstThatMonthsGoals() {
        val stats = calculator(
            totals(day(11, 29) to 2000, day(11, 30) to 1000, day(12, 1) to 2500, day(12, 2) to 500),
            listOf(goalChange(day(11, 29), 2000), goalChange(day(12, 1), 2400)),
            today = day(12, 2)
        )

        assertThat(stats.monthlyAverages()).containsExactly(
            MonthlyAverage(YearMonth.of(2026, 11), Volume(1500), Volume(2000)),
            MonthlyAverage(YearMonth.of(2026, 12), Volume(2500), Volume(2400))
        ).inOrder()
        assertThat(stats.monthlyAverages().map { it.metGoal }).containsExactly(false, true).inOrder()
    }

    @Test
    fun monthlyAverages_skipAMonthWithNothingCountedYet() {
        val stats = calculator(totals(day(12, 1) to 500), today = day(12, 1))

        assertThat(stats.monthlyAverages()).isEmpty()
    }

    @Test
    fun allTime_summarisesEverythingSinceFirstUse() {
        val stats = calculator(
            totals(day(6, 12) to 2000, day(9, 3) to 1500, day(11, 29) to 750),
            listOf(goalChange(day(6, 12), 1800), goalChange(day(9, 3), 2000))
        ).allTime()

        assertThat(stats.firstDay).isEqualTo(day(6, 12))
        assertThat(stats.daysTracked).isEqualTo(171)
        assertThat(stats.total).isEqualTo(Volume(4250))
        assertThat(stats.goalHistory).hasSize(2)
        assertThat(stats.monthlyAverages.map { it.month.monthValue }).containsExactly(6, 7, 8, 9, 10, 11).inOrder()
    }

    @Test
    fun allTime_beforeAnyUse_isEmpty() {
        val stats = calculator(emptyList()).allTime()

        assertThat(stats.firstDay).isNull()
        assertThat(stats.daysTracked).isEqualTo(0)
        assertThat(stats.total).isEqualTo(Volume.ZERO)
        assertThat(stats.monthlyAverages).isEmpty()
        assertThat(stats.goalHistory).isEmpty()
    }
}
