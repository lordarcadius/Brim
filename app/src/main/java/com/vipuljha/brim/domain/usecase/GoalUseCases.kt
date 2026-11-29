package com.vipuljha.brim.domain.usecase

import com.vipuljha.brim.domain.GoalRepository
import com.vipuljha.brim.model.GoalChange
import com.vipuljha.brim.model.Volume
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow

/**
 * Sets the daily goal from today on; past days keep the goal they had.
 *
 * - A second change on the same day replaces that day's change.
 * - Setting the goal that already applied before today leaves no change for today.
 */
class SetGoal @Inject constructor(private val goals: GoalRepository, private val clock: Clock) {
    suspend operator fun invoke(goal: Volume) {
        require(goal > Volume.ZERO) { "the goal must be positive, not $goal" }
        val today = LocalDate.now(clock)
        val previous = goals.latestBefore(today)
        when {
            previous?.goal == goal -> goals.deleteOn(today)
            goals.changeOn(today)?.goal == goal -> Unit
            else -> goals.save(GoalChange(effectiveFrom = today, goal = goal, changedAt = clock.instant()))
        }
    }
}

class GoalForDay @Inject constructor(private val goals: GoalRepository) {
    suspend operator fun invoke(day: LocalDate): Volume = goals.goalFor(day)

    fun observe(day: LocalDate): Flow<Volume> = goals.observeGoalFor(day)
}
