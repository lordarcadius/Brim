package com.vipuljha.brim.domain.reminders

/** How the user answered a reminder. */
enum class ReminderAction { DRANK, LATER, DISMISSED }

/** Answers an open reminder from anywhere: a notification button or the full-screen alert. */
interface ReminderResponder {
    suspend fun respond(action: ReminderAction, eventId: Long, snoozeMinutes: Int? = null)
}
