package com.vipuljha.brim.feature.home

import androidx.lifecycle.viewModelScope
import com.vipuljha.brim.domain.DeviceStatusSource
import com.vipuljha.brim.domain.reminders.ReminderPlanner
import com.vipuljha.brim.domain.usecase.LogIntake
import com.vipuljha.brim.domain.usecase.ObserveDashboard
import com.vipuljha.brim.domain.usecase.ObserveSettings
import com.vipuljha.brim.domain.usecase.ObserveToday
import com.vipuljha.brim.domain.usecase.UndoLog
import com.vipuljha.brim.domain.usecase.UpdateSettings
import com.vipuljha.brim.feature.settings.PauseLogic
import com.vipuljha.brim.feature.settings.PauseOption
import com.vipuljha.brim.feature.settings.PauseSheetState
import com.vipuljha.brim.model.DateRange
import com.vipuljha.brim.model.DaySummary
import com.vipuljha.brim.model.DeviceIssue
import com.vipuljha.brim.model.DeviceStatus
import com.vipuljha.brim.model.IntakeSource
import com.vipuljha.brim.model.PauseState
import com.vipuljha.brim.model.ReminderOutcome
import com.vipuljha.brim.model.ReminderSchedule
import com.vipuljha.brim.model.UserSettings
import com.vipuljha.brim.model.Volume
import com.vipuljha.brim.model.VolumeUnit
import com.vipuljha.brim.model.quickAmountsMl
import com.vipuljha.brim.ui.TimelineItem
import com.vipuljha.brim.ui.format.greetingFor
import com.vipuljha.brim.ui.mvi.MviViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import java.time.Duration
import java.time.Instant
import javax.inject.Inject
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface HomeEffect {
    data class OpenSystemSettings(val issue: ReliabilityIssue) : HomeEffect

    data object OpenReminders : HomeEffect

    data object OpenHistory : HomeEffect

    data object ShowAddDrink : HomeEffect

    data object ShowPause : HomeEffect
}

/** Things Home changes itself, on top of what comes from the database. */
private data class HomeLocal(
    val undoId: Long? = null,
    val undoMl: Int? = null,
    val undoAt: Instant? = null,
    val splashKey: Int = 0,
    val celebrateKey: Int = 0
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class HomeViewModel @Inject constructor(
    observeToday: ObserveToday,
    observeSettings: ObserveSettings,
    observeDashboard: ObserveDashboard,
    private val logIntake: LogIntake,
    private val undoLog: UndoLog,
    private val updateSettings: UpdateSettings,
    private val device: DeviceStatusSource,
    private val clock: Clock
) : MviViewModel<HomeUiState?, HomeIntent, HomeEffect>() {
    private val local = MutableStateFlow(HomeLocal())

    // Shared, so the screen, the streak and the celebration watch one set of database queries.
    private val today = observeToday().shareIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), replay = 1)
    private val settings = observeSettings().shareIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), replay = 1)
    private val streak = today.map { it.date }.distinctUntilChanged()
        .flatMapLatest { day -> observeDashboard(DateRange.weekOf(day)) }
        .map { it.streaks.current }
        .distinctUntilChanged()

    /** Ticks at the start of every minute, so "in 42 min" stays true. */
    private val minutes = flow {
        while (true) {
            emit(clock.instant())
            delay(60_000L - clock.millis() % 60_000L)
        }
    }

    override val state: StateFlow<HomeUiState?> = combine(today, settings, streak, device.status, local) {
            day,
            settings,
            streak,
            status,
            local
        ->
        Inputs(day, settings, streak, status, local)
    }.combine(minutes) { inputs, now -> inputs.toState(now) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    init {
        // Celebrate the first time today's goal is reached, also when it happened from a notification.
        viewModelScope.launch {
            combine(today, settings) { day, settings -> day to settings }.collect { (day, settings) ->
                if (day.total >= day.goal && settings.lastCelebratedDay != day.date) {
                    local.update { it.copy(celebrateKey = it.celebrateKey + 1) }
                    updateSettings { it.copy(lastCelebratedDay = day.date) }
                }
            }
        }
    }

    override fun onIntent(intent: HomeIntent) {
        when (intent) {
            is HomeIntent.Log -> viewModelScope.launch {
                val at = clock.instant()
                offerUndo(logIntake(Volume(intent.ml), at), intent.ml, at)
            }

            HomeIntent.Undo -> viewModelScope.launch {
                val undo = local.value
                val id = undo.undoId ?: return@launch
                clearUndo()
                undoLog(id, undo.undoMl?.let(::Volume), undo.undoAt)
            }

            HomeIntent.DismissUndo -> clearUndo()

            HomeIntent.Resume -> viewModelScope.launch { updateSettings { it.copy(pause = PauseState.None) } }

            is HomeIntent.Fix -> emit(HomeEffect.OpenSystemSettings(intent.issue))

            HomeIntent.OpenAddDrink -> emit(HomeEffect.ShowAddDrink)

            HomeIntent.OpenPause -> emit(HomeEffect.ShowPause)

            HomeIntent.OpenReminders -> emit(HomeEffect.OpenReminders)

            HomeIntent.OpenHistory -> emit(HomeEffect.OpenHistory)
        }
    }

    /** How long Undo stays; the screen sets the user's accessibility timeout (DESIGN.md §3.15). */
    var undoTimeoutMillis = 5_000L
    private var undoExpiry: Job? = null

    // The timer lives here, not on screen, so a switch to another tab can't bring a stale Undo back.
    private fun offerUndo(id: Long, ml: Int, at: Instant) {
        local.update { it.copy(undoId = id, undoMl = ml, undoAt = at, splashKey = it.splashKey + 1) }
        undoExpiry?.cancel()
        undoExpiry = viewModelScope.launch {
            delay(undoTimeoutMillis)
            clearUndo()
        }
    }

    private fun clearUndo() {
        undoExpiry?.cancel()
        local.update { it.copy(undoId = null, undoMl = null, undoAt = null) }
    }

    /** Logs a drink from the "Add a drink" sheet, possibly at an earlier time. */
    fun addDrink(ml: Int, at: Instant?) {
        viewModelScope.launch {
            // A drink can't be in the future; a time picked a moment ahead counts as now.
            val now = clock.instant()
            val time = minOf(at ?: now, now)
            offerUndo(logIntake(Volume(ml), time), ml, time)
        }
    }

    private val latestSettings = settings.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** The three pause choices with the times they end, for the Pause sheet. */
    fun pauseChoices(): PauseSheetState =
        PauseLogic.choices(latestSettings.value?.schedule ?: ReminderSchedule(), clock)

    fun pause(option: PauseOption) {
        val schedule = latestSettings.value?.schedule ?: ReminderSchedule()
        viewModelScope.launch { updateSettings { it.copy(pause = PauseLogic.pauseFor(option, schedule, clock)) } }
    }

    fun refreshDevice() = device.refresh()

    private data class Inputs(
        val day: DaySummary,
        val settings: UserSettings,
        val streak: Int,
        val status: DeviceStatus,
        val local: HomeLocal
    )

    private fun Inputs.toState(now: Instant): HomeUiState {
        val zone = clock.zone
        val localNow = now.atZone(zone)
        val glass = settings.glassSize.ml
        return HomeUiState(
            date = day.date,
            greeting = greetingFor(localNow.toLocalTime()),
            intakeMl = day.total.ml,
            goalMl = day.goal.ml,
            ounces = settings.unit == VolumeUnit.FL_OZ,
            glassMl = glass,
            quickAmountsMl = settings.quickAmountsMl.toImmutableList(),
            banner = banner(settings, status, now),
            next = nextReminder(settings, status, now),
            streakDays = streak,
            streakDots = streak.coerceAtMost(7),
            today = timeline(day, zone, settings.alerts.defaultSnooze.toMinutes().toInt()).toImmutableList(),
            undoMl = local.undoMl,
            splashKey = local.splashKey,
            celebrateKey = local.celebrateKey
        )
    }

    private fun banner(settings: UserSettings, status: DeviceStatus, now: Instant): HomeBanner = when {
        settings.schedule.enabled && settings.pause.isActiveAt(now) -> HomeBanner.Paused(pauseEnd(settings.pause, now))
        settings.schedule.enabled -> status.topIssue()?.let { HomeBanner.Attention(it.toUi()) } ?: HomeBanner.None
        else -> HomeBanner.None
    }

    private fun Inputs.nextReminder(settings: UserSettings, status: DeviceStatus, now: Instant): NextReminder {
        if (!settings.schedule.enabled) return NextReminder.Off
        if (settings.pause.isActiveAt(now)) return NextReminder.Paused(pauseEnd(settings.pause, now))
        val zone = clock.zone
        val next = ReminderPlanner.nextRegular(
            schedule = settings.schedule,
            pause = settings.pause,
            now = now,
            zone = zone,
            lastReminderAt = day.events.maxOfOrNull { it.firedAt },
            lastDrinkAt = day.entries.maxOfOrNull { it.timestamp },
            scheduleChangedAt = settings.scheduleChangedAt
        ) ?: return NextReminder.Off
        val nextLocal = next.atZone(zone)
        val today = now.atZone(zone).toLocalDate()
        return if (nextLocal.toLocalDate() > today.plusDays(1)) {
            NextReminder.OnDay(nextLocal.toLocalTime(), nextLocal.dayOfWeek)
        } else if (nextLocal.toLocalDate() > today) {
            NextReminder.Tomorrow(nextLocal.toLocalTime())
        } else {
            val late = !status.exactAlarmsAllowed || status.backgroundRestricted
            NextReminder.At(
                nextLocal.toLocalTime(),
                Duration.between(now, next).toMinutes().toInt().coerceAtLeast(0),
                mayBeLate = late
            )
        }
    }

    private fun pauseEnd(pause: PauseState, now: Instant): PauseEnd = when (pause) {
        is PauseState.Until -> {
            val zone = clock.zone
            val end = pause.until.atZone(zone)
            val today = now.atZone(zone).toLocalDate()
            when {
                end.toLocalDate() == today -> PauseEnd.At(end.toLocalTime())
                end.toLocalDate() == today.plusDays(1) -> PauseEnd.Tomorrow
                else -> PauseEnd.OnDay(end.dayOfWeek)
            }
        }

        else -> PauseEnd.Indefinite
    }
}

fun DeviceIssue.toUi(): ReliabilityIssue = when (this) {
    DeviceIssue.NotificationsOff -> ReliabilityIssue.NotificationsOff
    DeviceIssue.ChannelsOff -> ReliabilityIssue.ChannelOff
    DeviceIssue.ExactAlarmsOff -> ReliabilityIssue.ExactAlarmsOff
    DeviceIssue.BatteryRestricted -> ReliabilityIssue.BatteryRestricted
}

/** A day's drinks and the reminders that didn't end in a drink, newest first. */
fun timeline(day: DaySummary, zone: java.time.ZoneId, snoozeMinutes: Int = 10): List<TimelineItem> {
    val drinks = day.entries.map {
        TimelineItem.Drink(
            it.id,
            it.timestamp.atZone(zone).toLocalTime().withSecond(0).withNano(0),
            it.amount.ml,
            it.source == IntakeSource.REMINDER
        )
    }
    val reminders = day.events.mapNotNull { event ->
        val time = event.firedAt.atZone(zone).toLocalTime().withSecond(0).withNano(0)
        when {
            event.outcome == ReminderOutcome.MISSED -> TimelineItem.Missed(-event.id, time)

            event.outcome == ReminderOutcome.SNOOZED && event.snoozeCount > 0 -> TimelineItem.Snoozed(
                -event.id,
                time,
                snoozeMinutes
            )

            else -> null
        }
    }
    return (drinks + reminders).sortedByDescending { it.time }
}
