package com.vipuljha.brim.feature.settings

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.vipuljha.brim.R
import com.vipuljha.brim.designsystem.components.BackHeader
import com.vipuljha.brim.designsystem.components.BrimSwitch
import com.vipuljha.brim.designsystem.components.BrimText
import com.vipuljha.brim.designsystem.components.BrimTextButton
import com.vipuljha.brim.designsystem.components.ChipGroup
import com.vipuljha.brim.designsystem.components.ChipOption
import com.vipuljha.brim.designsystem.components.DayToggles
import com.vipuljha.brim.designsystem.components.GlassButton
import com.vipuljha.brim.designsystem.components.GlassCard
import com.vipuljha.brim.designsystem.components.OptionCard
import com.vipuljha.brim.designsystem.components.RowDivider
import com.vipuljha.brim.designsystem.components.ScreenColumn
import com.vipuljha.brim.designsystem.components.SettingRow
import com.vipuljha.brim.designsystem.components.StatusText
import com.vipuljha.brim.designsystem.components.StatusTone
import com.vipuljha.brim.designsystem.components.SwitchRow
import com.vipuljha.brim.designsystem.components.TimeRangeBar
import com.vipuljha.brim.designsystem.components.pressable
import com.vipuljha.brim.designsystem.icons.BrimIcons
import com.vipuljha.brim.designsystem.theme.BrimShapes
import com.vipuljha.brim.designsystem.theme.BrimTheme
import com.vipuljha.brim.feature.home.PauseEnd
import com.vipuljha.brim.ui.StandardIntervals
import com.vipuljha.brim.ui.currentLocale
import com.vipuljha.brim.ui.dayName
import com.vipuljha.brim.ui.durationText
import com.vipuljha.brim.ui.intervalLabel
import com.vipuljha.brim.ui.reminderSummary
import com.vipuljha.brim.ui.sharedTitle
import com.vipuljha.brim.ui.timeText
import java.time.format.TextStyle

@Composable
fun RemindersScreen(state: RemindersUiState, onIntent: (RemindersIntent) -> Unit, modifier: Modifier = Modifier) {
    val colors = BrimTheme.colors
    ScreenColumn(modifier, spacing = 14.dp) {
        BackHeader(
            stringResource(R.string.rem_title),
            stringResource(R.string.action_back),
            { onIntent(RemindersIntent.Back) },
            titleModifier = Modifier.sharedTitle("reminders")
        )

        GlassCard(shape = BrimShapes.cardL, padding = PaddingValues(18.dp)) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .pressable({
                        onIntent(RemindersIntent.SetOn(!state.on))
                    }, BrimShapes.row, pressedScale = 0.99f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    BrimText(
                        when {
                            !state.on -> stringResource(R.string.rem_off)
                            state.paused != null -> stringResource(R.string.rem_paused, pausedText(state.paused))
                            else -> stringResource(R.string.rem_on)
                        },
                        BrimTheme.type.heading.copy(fontSize = BrimTheme.type.title3.fontSize * 0.82f)
                    )
                    if (state.on && state.paused == null && state.nextAt != null) {
                        BrimText(
                            stringResource(
                                R.string.rem_next,
                                timeText(state.nextAt),
                                durationText(state.minutesUntilNext)
                            ),
                            BrimTheme.type.captionStrong,
                            color = colors.accentText
                        )
                    }
                }
                BrimSwitch(state.on)
            }
            BrimText(
                reminderSummary(state.start, state.end, state.intervalMinutes),
                BrimTheme.type.callout,
                color = colors.ink2,
                modifier = Modifier
                    .padding(top = 10.dp, bottom = 12.dp)
                    .animateContentSize()
            )
            if (state.on) {
                if (state.paused != null) {
                    GlassButton(stringResource(R.string.action_resume), {
                        onIntent(RemindersIntent.Resume)
                    }, icon = BrimIcons.Play)
                } else {
                    GlassButton(stringResource(R.string.rem_pause), {
                        onIntent(RemindersIntent.Pause)
                    }, icon = BrimIcons.Pause)
                }
            }
        }

        Column(Modifier.alpha(if (state.on) 1f else 0.5f), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Section(stringResource(R.string.rem_schedule)) {
                Label(stringResource(R.string.rem_every))
                ChipGroup(
                    options = StandardIntervals.map { ChipOption(it, intervalLabel(it)) } +
                        ChipOption(
                            -1,
                            if (state.intervalMinutes in
                                StandardIntervals
                            ) {
                                stringResource(R.string.interval_custom)
                            } else {
                                intervalLabel(state.intervalMinutes)
                            }
                        ),
                    selected = if (state.intervalMinutes in StandardIntervals) state.intervalMinutes else -1,
                    onSelect = {
                        if (it ==
                            -1
                        ) {
                            onIntent(RemindersIntent.CustomInterval)
                        } else {
                            onIntent(RemindersIntent.SetInterval(it))
                        }
                    },
                    columns = 3
                )
                Label(stringResource(R.string.rem_active_hours), Modifier.padding(top = 8.dp))
                TimeRangeBar(
                    startMinute = state.start.hour * 60 + state.start.minute,
                    endMinute = state.end.hour * 60 + state.end.minute,
                    startCaption = stringResource(R.string.rem_from),
                    startText = timeText(state.start),
                    endCaption = stringResource(R.string.rem_to),
                    endText = timeText(state.end),
                    onStartClick = { onIntent(RemindersIntent.PickStart) },
                    onEndClick = { onIntent(RemindersIntent.PickEnd) },
                    nowMinute = state.nowMinute
                )
                Label(stringResource(R.string.rem_days), Modifier.padding(top = 8.dp))
                DayToggles(state.days, { onIntent(RemindersIntent.ToggleDay(it)) })
                RowDivider(Modifier.padding(top = 8.dp))
                SwitchRow(
                    title = stringResource(R.string.rem_restart),
                    subtitle = stringResource(
                        R.string.rem_restart_body,
                        if (state.intervalMinutes ==
                            60
                        ) {
                            stringResource(R.string.duration_full_hour)
                        } else {
                            durationText(state.intervalMinutes)
                        }
                    ),
                    checked = state.restartAfterDrink,
                    onCheckedChange = { onIntent(RemindersIntent.SetRestart(it)) }
                )
            }

            Section(stringResource(R.string.rem_appear)) {
                SettingRow(
                    stringResource(R.string.rem_style),
                    subtitle = styleTitle(state.style),
                    icon = BrimIcons.Bell,
                    showChevron = true,
                    onClick = { onIntent(RemindersIntent.OpenStyle) }
                )
                RowDivider()
                Label(stringResource(R.string.rem_snooze), Modifier.padding(top = 10.dp))
                ChipGroup(
                    options = listOf(5, 10, 15, 30).map { ChipOption(it, durationText(it)) },
                    selected = state.snoozeMinutes,
                    onSelect = { onIntent(RemindersIntent.SetSnooze(it)) }
                )
                BrimText(
                    stringResource(R.string.rem_snooze_body),
                    BrimTheme.type.caption.copy(fontWeight = FontWeight.Normal),
                    color = colors.ink2
                )
                RowDivider(Modifier.padding(top = 6.dp))
                SwitchRow(
                    title = stringResource(R.string.rem_nag),
                    subtitle = pluralStringResource(
                        R.plurals.rem_nag_body,
                        state.nagRounds,
                        state.nagRounds,
                        state.nagGapMinutes
                    ),
                    checked = state.nagOn,
                    onCheckedChange = { onIntent(RemindersIntent.SetNag(it)) }
                )
                if (state.style == StyleChoice.Sticky || state.style == StyleChoice.StickyNudge) {
                    RowDivider()
                    SwitchRow(
                        title = stringResource(R.string.rem_sticky_repost),
                        subtitle = stringResource(R.string.rem_sticky_repost_body),
                        checked = state.stickyRepost,
                        onCheckedChange = { onIntent(RemindersIntent.SetStickyRepost(it)) }
                    )
                }
            }

            Section(stringResource(R.string.rem_sound_vibration)) {
                SettingRow(
                    stringResource(R.string.rem_alarm_sound),
                    subtitle = stringResource(
                        R.string.rem_alarm_sound_body,
                        state.alarmSoundName ?: stringResource(R.string.rem_sound_default)
                    ),
                    icon = BrimIcons.Sound,
                    showChevron = true,
                    onClick = { onIntent(RemindersIntent.PickSound) }
                )
                RowDivider()
                SwitchRow(stringResource(R.string.rem_vibrate), state.vibrate, {
                    onIntent(RemindersIntent.SetVibrate(it))
                })
            }
        }

        Row(
            Modifier
                .fillMaxWidth()
                .clip(BrimShapes.row)
                .background(if (state.reliable) colors.goodSoft else colors.warnBg)
                .border(1.dp, if (state.reliable) colors.goodBorder else colors.warnBorder, BrimShapes.row)
                .pressable({ onIntent(RemindersIntent.OpenReliability) }, BrimShapes.row, pressedScale = 0.98f)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            com.vipuljha.brim.designsystem.components.BrimIcon(
                if (state.reliable) BrimIcons.Check else BrimIcons.Warning,
                null,
                size = 20.dp,
                tint = if (state.reliable) colors.good else colors.warnIcon
            )
            BrimText(
                stringResource(if (state.reliable) R.string.rem_reliable else R.string.rem_unreliable),
                BrimTheme.type.bodyStrong,
                color = if (state.reliable) colors.ink else colors.warnInk,
                modifier = Modifier.weight(1f)
            )
            BrimText(
                stringResource(if (state.reliable) R.string.rem_details else R.string.action_fix),
                BrimTheme.type.bodyStrong,
                color = colors.accentText
            )
        }
    }
}

@Composable
private fun Section(title: String, content: @Composable ColumnScope.() -> Unit) {
    GlassCard(shape = BrimShapes.cardL, padding = PaddingValues(18.dp)) {
        BrimText(title, BrimTheme.type.heading, modifier = Modifier.padding(bottom = 12.dp))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp), content = content)
    }
}

@Composable
private fun Label(text: String, modifier: Modifier = Modifier) {
    BrimText(text, BrimTheme.type.rowTitle.copy(fontWeight = FontWeight(600)), modifier = modifier)
}

@Composable
private fun pausedText(until: PauseEnd): String = when (until) {
    is PauseEnd.At -> stringResource(R.string.home_until, timeText(until.time))
    PauseEnd.Tomorrow -> stringResource(R.string.home_until_tomorrow)
    is PauseEnd.OnDay -> stringResource(R.string.home_until, dayName(until.day))
    PauseEnd.Indefinite -> stringResource(R.string.home_until_resumed)
}

@Composable
fun styleTitle(style: StyleChoice): String = stringResource(
    when (style) {
        StyleChoice.Notification -> R.string.style_notification
        StyleChoice.Sticky -> R.string.style_sticky
        StyleChoice.StickyNudge -> R.string.style_nudge
        StyleChoice.FullScreen -> R.string.style_full_screen
        StyleChoice.Alarm -> R.string.style_alarm
    }
)

@Composable
fun ReminderStyleScreen(state: StyleUiState, onIntent: (StyleIntent) -> Unit, modifier: Modifier = Modifier) {
    ScreenColumn(modifier, spacing = 12.dp) {
        BackHeader(
            stringResource(R.string.style_title),
            stringResource(R.string.action_back),
            { onIntent(StyleIntent.Back) },
            subtitle = stringResource(R.string.style_body)
        )
        StyleChoice.entries.forEach { style ->
            val body = when (style) {
                StyleChoice.Notification -> R.string.style_notification_body
                StyleChoice.Sticky -> R.string.style_sticky_body
                StyleChoice.StickyNudge -> R.string.style_nudge_body
                StyleChoice.FullScreen -> R.string.style_full_screen_body
                StyleChoice.Alarm -> R.string.style_alarm_body
            }
            val blocked = style.needsPermission && !state.fullScreenAllowed
            OptionCard(
                title = styleTitle(style),
                body = stringResource(body),
                selected = state.selected == style,
                onClick = { onIntent(StyleIntent.Select(style)) },
                tag = if (style == StyleChoice.Notification) stringResource(R.string.tag_recommended) else null,
                note = when {
                    blocked && state.deniedOnce && state.selected == style -> stringResource(R.string.style_denied)
                    blocked -> stringResource(R.string.style_needs_permission)
                    else -> null
                }
            )
        }
        BrimText(
            stringResource(R.string.style_footer),
            BrimTheme.type.caption.copy(fontWeight = FontWeight.Normal),
            color = BrimTheme.colors.ink2,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
        )
    }
}

/** The body of the Pause sheet (DESIGN.md §8.8). */
@Composable
fun ColumnScope.PauseContent(
    state: PauseSheetState,
    onPick: (PauseOption) -> Unit,
    onChangeSchedule: () -> Unit,
    onCancel: () -> Unit
) {
    val locale = currentLocale()
    val dayName = state.tomorrowDay.getDisplayName(TextStyle.FULL, locale)
    PauseRow(stringResource(R.string.pause_hour), stringResource(R.string.pause_back_at, timeText(state.hourBackAt))) {
        onPick(PauseOption.Hour)
    }
    PauseRow(
        stringResource(R.string.pause_tomorrow),
        stringResource(R.string.pause_back_on, timeText(state.tomorrowAt), dayName)
    ) {
        onPick(PauseOption.Tomorrow)
    }
    PauseRow(stringResource(R.string.pause_indefinite), stringResource(R.string.pause_indefinite_body)) {
        onPick(PauseOption.Indefinite)
    }
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        BrimTextButton(stringResource(R.string.pause_change_schedule), onChangeSchedule)
        BrimTextButton(stringResource(R.string.action_cancel), onCancel, color = BrimTheme.colors.ink2)
    }
}

@Composable
private fun PauseRow(title: String, subtitle: String, onClick: () -> Unit) {
    val colors = BrimTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 68.dp)
            .clip(BrimShapes.row)
            .background(colors.surface)
            .border(1.dp, colors.line, BrimShapes.row)
            .pressable(onClick, BrimShapes.row, pressedScale = 0.98f)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            BrimText(title, BrimTheme.type.option.copy(fontWeight = FontWeight(600)))
            BrimText(subtitle, BrimTheme.type.callout, color = colors.ink2)
        }
        com.vipuljha.brim.designsystem.components.BrimIcon(BrimIcons.Chevron, null, size = 16.dp, tint = colors.ink2)
    }
}

@Composable
fun ReliabilityScreen(state: ReliabilityUiState, onIntent: (ReliabilityIntent) -> Unit, modifier: Modifier = Modifier) {
    val colors = BrimTheme.colors
    val problems = state.problems
    ScreenColumn(modifier, spacing = 14.dp) {
        BackHeader(
            stringResource(R.string.rel_title),
            stringResource(R.string.action_back),
            { onIntent(ReliabilityIntent.Back) },
            titleModifier = Modifier.sharedTitle("reliability")
        )
        GlassCard(
            shape = BrimShapes.cardL,
            padding = PaddingValues(18.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                com.vipuljha.brim.designsystem.components.IconTile(
                    if (problems.isEmpty()) BrimIcons.Check else BrimIcons.Warning,
                    tint = if (problems.isEmpty()) colors.good else colors.warnIcon,
                    background = if (problems.isEmpty()) colors.goodSoft else colors.warnBg
                )
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    BrimText(
                        if (problems.isEmpty()) {
                            stringResource(R.string.rel_all_set)
                        } else {
                            pluralStringResource(
                                R.plurals.rel_things,
                                problems.size,
                                problems.size
                            )
                        },
                        BrimTheme.type.heading
                    )
                    BrimText(
                        stringResource(
                            if (problems.isEmpty()) R.string.rel_all_set_body else R.string.rel_problem_body
                        ),
                        BrimTheme.type.callout,
                        color = colors.ink2
                    )
                }
            }
        }
        com.vipuljha.brim.designsystem.components.RowGroup {
            StatusRow(
                stringResource(R.string.rel_battery),
                stringResource(
                    if (state.battery ==
                        BatteryState.Restricted
                    ) {
                        R.string.rel_battery_restricted
                    } else {
                        R.string.rel_battery_ok
                    }
                ),
                ok = state.battery != BatteryState.Restricted
            ) { onIntent(ReliabilityIntent.Fix(ReliabilityItem.Battery)) }
            RowDivider()
            StatusRow(
                stringResource(R.string.rel_notifications),
                stringResource(
                    if (state.notificationsOn) R.string.rel_notifications_on else R.string.rel_notifications_off
                ),
                ok = state.notificationsOn
            ) { onIntent(ReliabilityIntent.Fix(ReliabilityItem.Notifications)) }
            RowDivider()
            StatusRow(
                stringResource(R.string.rel_exact),
                stringResource(if (state.exactAlarmsOn) R.string.rel_exact_on else R.string.rel_exact_off),
                ok = state.exactAlarmsOn
            ) { onIntent(ReliabilityIntent.Fix(ReliabilityItem.ExactAlarms)) }
            RowDivider()
            StatusRow(
                stringResource(R.string.rel_channels),
                stringResource(if (state.channelsOn) R.string.rel_channels_on else R.string.rel_channels_off),
                ok = state.channelsOn
            ) { onIntent(ReliabilityIntent.Fix(ReliabilityItem.Channels)) }
            RowDivider()
            StatusRow(
                stringResource(R.string.rel_full_screen),
                stringResource(R.string.rel_full_screen_body),
                ok = state.fullScreenOn != false,
                okLabel = stringResource(if (state.fullScreenOn == null) R.string.rel_not_needed else R.string.rel_on),
                neutral = state.fullScreenOn == null
            ) { onIntent(ReliabilityIntent.Fix(ReliabilityItem.FullScreen)) }
        }
        if (state.maker != null) {
            GlassCard(shape = BrimShapes.card, padding = PaddingValues(18.dp)) {
                BrimText(stringResource(R.string.rel_tips_title, state.maker), BrimTheme.type.heading)
                BrimText(
                    stringResource(R.string.rel_tips_samsung),
                    BrimTheme.type.callout,
                    color = colors.ink2,
                    modifier = Modifier.padding(top = 6.dp, bottom = 10.dp)
                )
                GlassButton(stringResource(R.string.rel_open_battery), {
                    onIntent(ReliabilityIntent.OpenBatterySettings)
                }, icon = BrimIcons.Battery, height = 48.dp)
            }
        }
    }
}

@Composable
private fun StatusRow(
    title: String,
    body: String,
    ok: Boolean,
    okLabel: String? = null,
    neutral: Boolean = false,
    onFix: () -> Unit
) {
    SettingRow(
        title,
        subtitle = body,
        trailing = {
            if (ok) {
                StatusText(
                    okLabel ?: stringResource(R.string.rel_on),
                    if (neutral) StatusTone.Neutral else StatusTone.Good
                )
            } else {
                BrimText(
                    stringResource(R.string.action_fix),
                    BrimTheme.type.captionStrong.copy(fontSize = BrimTheme.type.callout.fontSize),
                    color = BrimTheme.colors.onAccent,
                    modifier = Modifier
                        .heightIn(min = 40.dp)
                        .clip(BrimShapes.full)
                        .background(BrimTheme.colors.button)
                        .pressable(onFix, BrimShapes.full, pressedScale = 0.95f)
                        .padding(horizontal = 18.dp, vertical = 10.dp)
                )
            }
        }
    )
}
