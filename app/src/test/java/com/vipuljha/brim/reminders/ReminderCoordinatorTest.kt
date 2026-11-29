package com.vipuljha.brim.reminders

import android.Manifest
import android.app.AlarmManager
import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.vipuljha.brim.domain.reminders.ReminderAction
import com.vipuljha.brim.domain.usecase.RespondToReminder
import com.vipuljha.brim.model.AlertStyle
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
    private val scheduler =
        AlarmScheduler(app, graph.settings, graph.events, graph.intake, graph.clock, ReminderNotifications(app))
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
    fun aRegularAlarmRaisesTheReminderWhenItFires() = runTest {
        // The countdown started an hour ago, so the alarm fires now (plus a little delivery delay).
        val start = graph.clock.instant().minus(Duration.ofHours(1))
        graph.settings.current.value = UserSettings(onboardingCompleted = true, scheduleChangedAt = start)
        graph.clock.set(graph.clock.instant().plusMillis(80))

        coordinator.onAlarm()

        assertThat(graph.events.events.value.single().outcome).isEqualTo(ReminderOutcome.PENDING)
        assertThat(notifications.allNotifications.single().channelId).isEqualTo(ReminderChannels.HEADS_UP)
    }

    @Test
    fun nagEscalationStopsAtFullScreen_soNothingRingsWithoutATimeout() = runTest {
        graph.device.current.value = graph.device.current.value.copy(fullScreenAllowed = true)
        val current = graph.settings.current.value
        graph.settings.current.value = current.copy(
            alerts = current.alerts.copy(
                style = AlertStyle.FULL_SCREEN,
                nag = current.alerts.nag.copy(enabled = true, escalate = true)
            )
        )
        coordinator.fireNow()
        graph.clock.advanceBy(current.alerts.nag.interval)

        coordinator.onAlarm()

        assertThat(graph.events.events.value.single().nagRound).isEqualTo(1)
        val posted = notifications.allNotifications.single()
        assertThat(posted.channelId).isEqualTo(ReminderChannels.FULL_SCREEN)
        assertThat(posted.flags and Notification.FLAG_INSISTENT).isEqualTo(0)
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

    @Test
    fun aDebugReminderCanUseAnyStyle() = runTest {
        coordinator.fireNow(AlertStyle.STICKY)

        assertThat(graph.events.events.value.single().alertStyle).isEqualTo(AlertStyle.STICKY)
        val posted = notifications.allNotifications.single()
        assertThat(posted.channelId).isEqualTo(ReminderChannels.STICKY)
        assertThat(posted.flags and Notification.FLAG_ONGOING_EVENT).isNotEqualTo(0)
    }

    @Test
    fun swipingAReminderAwaySkipsIt() = runTest {
        coordinator.fireNow(AlertStyle.STICKY)
        val id = graph.events.events.value.single().id

        coordinator.onAction(ReminderAction.DISMISSED, id)

        assertThat(graph.events.events.value.single().outcome).isEqualTo(ReminderOutcome.SKIPPED)
    }

    @Test
    fun withStickyRepostOnASwipedReminderComesBackQuietly() = runTest {
        enableStickyRepost()
        coordinator.fireNow(AlertStyle.STICKY)
        val id = graph.events.events.value.single().id
        app.getSystemService(NotificationManager::class.java).cancelAll()

        coordinator.onAction(ReminderAction.DISMISSED, id)

        val event = graph.events.events.value.single()
        assertThat(event.outcome).isEqualTo(ReminderOutcome.PENDING)
        assertThat(event.repostCount).isEqualTo(1)
        assertThat(notifications.allNotifications.single().channelId).isEqualTo(ReminderChannels.STICKY)
    }

    @Test
    fun stickyRepostStopsAfterThreeTimes() = runTest {
        enableStickyRepost()
        coordinator.fireNow(AlertStyle.STICKY)
        val id = graph.events.events.value.single().id

        repeat(4) { coordinator.onAction(ReminderAction.DISMISSED, id) }

        val event = graph.events.events.value.single()
        assertThat(event.outcome).isEqualTo(ReminderOutcome.SKIPPED)
        assertThat(event.repostCount).isEqualTo(3)
    }

    @Test
    fun stickyRemindersShowTodaysProgress() = runTest {
        coordinator.fireNow(AlertStyle.STICKY)

        val extras = notifications.allNotifications.single().extras
        assertThat(extras.getInt(Notification.EXTRA_PROGRESS_MAX)).isEqualTo(2000)
        assertThat(extras.getInt(Notification.EXTRA_PROGRESS)).isEqualTo(0)
    }

    private fun enableStickyRepost() {
        val current = graph.settings.current.value
        graph.settings.current.value = current.copy(alerts = current.alerts.copy(stickyRepost = true))
    }

    @Test
    fun anAlarmRingsWithATimeoutAgainAfterASnooze() = runTest {
        val current = graph.settings.current.value
        graph.settings.current.value = current.copy(alerts = current.alerts.copy(style = AlertStyle.ALARM))
        coordinator.fireNow()
        graph.clock.advanceBy(current.alerts.alarmTimeout)
        coordinator.onAlarm()
        val id = graph.events.events.value.single().id
        coordinator.onAction(ReminderAction.LATER, id)
        graph.clock.advanceBy(Duration.ofMinutes(10))

        coordinator.onAlarm()

        val plan = scheduler.currentPlan()!!
        assertThat(plan.kind).isEqualTo(com.vipuljha.brim.domain.reminders.AlarmKind.TIMEOUT)
        assertThat(plan.at).isEqualTo(graph.clock.instant().plus(current.alerts.alarmTimeout))
    }

    @Test
    fun loggingADrinkInTheAppClearsTheOpenReminder() = runTest {
        coordinator.fireNow(AlertStyle.STICKY)
        val logIntake = com.vipuljha.brim.domain.usecase.LogIntake(
            graph.intake,
            graph.events,
            graph.transactions,
            scheduler,
            graph.clock
        )

        logIntake(Volume(250))

        assertThat(graph.events.events.value.single().outcome).isEqualTo(ReminderOutcome.DRANK)
        assertThat(notifications.allNotifications.filter { it.channelId != ReminderChannels.STATUS }).isEmpty()
    }

    @Test
    fun aLastCallSnoozeAtTheEndOfActiveHoursIsShownNotClosed() = runTest {
        // 21:55 in Berlin; active hours end at 22:00, so "Later" lands on 22:00.
        graph.clock.set(Instant.parse("2026-11-29T20:55:00Z"))
        coordinator.fireNow()
        val id = graph.events.events.value.single().id
        coordinator.onAction(ReminderAction.LATER, id)
        graph.clock.set(Instant.parse("2026-11-29T21:00:00Z"))

        coordinator.onAlarm()

        assertThat(graph.events.events.value.single().outcome).isEqualTo(ReminderOutcome.PENDING)
        assertThat(notifications.allNotifications.map { it.channelId }).contains(ReminderChannels.HEADS_UP)
    }
}
