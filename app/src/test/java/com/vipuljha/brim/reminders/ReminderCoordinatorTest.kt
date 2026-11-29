package com.vipuljha.brim.reminders

import android.Manifest
import android.app.AlarmManager
import android.app.Application
import android.app.NotificationManager
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.vipuljha.brim.domain.reminders.ReminderAction
import com.vipuljha.brim.domain.usecase.RespondToReminder
import com.vipuljha.brim.model.ReminderOutcome
import com.vipuljha.brim.model.UserSettings
import com.vipuljha.brim.model.Volume
import com.vipuljha.brim.testing.TestGraph
import com.vipuljha.brim.testing.reminderEvent
import java.time.Duration
import java.time.Instant
import kotlinx.coroutines.test.runTest
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowAlarmManager

@RunWith(AndroidJUnit4::class)
class ReminderCoordinatorTest {
    private val app = ApplicationProvider.getApplicationContext<Application>()
    private val graph = TestGraph(UserSettings(onboardingCompleted = true))
    private val scheduler = AlarmScheduler(app, graph.settings, graph.events, graph.intake, graph.clock)
    private val coordinator = ReminderCoordinator(
        context = app,
        settings = graph.settings,
        events = graph.events,
        intake = graph.intake,
        goals = graph.goals,
        respond = RespondToReminder(
            graph.events,
            graph.intake,
            graph.settings,
            graph.transactions,
            scheduler,
            graph.clock
        ),
        notifications = ReminderNotifications(app),
        scheduler = scheduler,
        device = graph.device,
        clock = graph.clock
    )
    private val notifications = shadowOf(app.getSystemService(NotificationManager::class.java))
    private val alarms = shadowOf(app.getSystemService(AlarmManager::class.java))

    @Before
    fun allow() {
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        ShadowAlarmManager.setCanScheduleExactAlarms(true)
    }

    @Test
    fun aReminderOpensAnEventAndPostsANotification() = runTest {
        coordinator.fireNow()

        val event = graph.events.events.value.single()
        assertThat(event.outcome).isEqualTo(ReminderOutcome.PENDING)
        val posted = notifications.allNotifications.single()
        assertThat(posted.channelId).isEqualTo(ReminderChannels.HEADS_UP)
        assertThat(
            posted.actions.map {
                it.title.toString()
            }
        ).containsExactly("Drank 250 ml", "Later · 10 min").inOrder()
    }

    @Test
    fun drankLogsTheGlassAndConfirms() = runTest {
        coordinator.fireNow()
        val id = graph.events.events.value.single().id

        coordinator.onAction(ReminderAction.DRANK, id)

        assertThat(graph.events.events.value.single().outcome).isEqualTo(ReminderOutcome.DRANK)
        assertThat(graph.intake.entries.value.single().amount).isEqualTo(Volume(250))
        assertThat(notifications.allNotifications.single().channelId).isEqualTo(ReminderChannels.STATUS)
    }

    @Test
    fun laterSnoozesAndSetsTheAlarmForTheSnooze() = runTest {
        coordinator.fireNow()
        val id = graph.events.events.value.single().id

        coordinator.onAction(ReminderAction.LATER, id)

        val event = graph.events.events.value.single()
        assertThat(event.outcome).isEqualTo(ReminderOutcome.SNOOZED)
        val expected = graph.clock.instant().plus(Duration.ofMinutes(10))
        assertThat(event.snoozedUntil).isEqualTo(expected)
        assertThat(alarms.peekNextScheduledAlarm()!!.triggerAtTime).isEqualTo(expected.toEpochMilli())
    }

    @Test
    fun anUnansweredReminderClosesAsMissedAtTheEndOfActiveHours() = runTest {
        // 12:00 UTC is 13:00 in Berlin; the default window ends at 22:00 local.
        val fired = graph.clock.instant()
        graph.events.events.value = listOf(reminderEvent(id = 5, firedAt = fired))
        graph.clock.set(Instant.parse("2026-11-29T21:00:00Z"))

        coordinator.onAlarm()

        assertThat(graph.events.events.value.first { it.id == 5L }.outcome).isEqualTo(ReminderOutcome.MISSED)
    }

    @Test
    fun noAlarmBeforeOnboardingIsDone() = runTest {
        graph.settings.current.value = UserSettings(onboardingCompleted = false)

        scheduler.reschedule()

        assertThat(alarms.peekNextScheduledAlarm()).isNull()
    }

    @Test
    fun theNextAlarmIsTheRegularReminderWhenNothingIsOpen() = runTest {
        graph.settings.current.value =
            UserSettings(onboardingCompleted = true, scheduleChangedAt = graph.clock.instant())

        scheduler.reschedule()

        assertThat(
            alarms.peekNextScheduledAlarm()!!.triggerAtTime
        ).isEqualTo(graph.clock.instant().plus(Duration.ofHours(1)).toEpochMilli())
    }
}
