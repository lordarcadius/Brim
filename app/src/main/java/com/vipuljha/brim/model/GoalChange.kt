package com.vipuljha.brim.model

import java.time.Instant
import java.time.LocalDate

/** A daily goal that applies from [effectiveFrom] until the next change. */
data class GoalChange(val id: Long = 0, val effectiveFrom: LocalDate, val goal: Volume, val changedAt: Instant) {
    companion object {
        val DEFAULT_GOAL = Volume(2000)
    }
}
