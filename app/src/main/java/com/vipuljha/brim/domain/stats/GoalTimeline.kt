package com.vipuljha.brim.domain.stats

import com.vipuljha.brim.model.GoalChange
import com.vipuljha.brim.model.Volume
import java.time.LocalDate

/** Resolves the goal in effect on any day from the history of goal changes. */
class GoalTimeline(changes: List<GoalChange>) {
    private val changes = changes.sortedBy { it.effectiveFrom }

    fun goalFor(day: LocalDate): Volume = (changes.lastOrNull { it.effectiveFrom <= day } ?: changes.firstOrNull())
        ?.goal
        ?: GoalChange.DEFAULT_GOAL
}
