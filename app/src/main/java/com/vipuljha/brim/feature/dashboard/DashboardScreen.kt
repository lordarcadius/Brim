package com.vipuljha.brim.feature.dashboard

import android.text.format.DateFormat
import android.text.format.DateUtils
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.vipuljha.brim.R
import com.vipuljha.brim.designsystem.charts.BarChart
import com.vipuljha.brim.designsystem.charts.BarDatum
import com.vipuljha.brim.designsystem.charts.HeatCell
import com.vipuljha.brim.designsystem.charts.HeatLegend
import com.vipuljha.brim.designsystem.charts.HourChart
import com.vipuljha.brim.designsystem.charts.MonthHeatmap
import com.vipuljha.brim.designsystem.charts.OutcomeBar
import com.vipuljha.brim.designsystem.charts.OutcomeSlice
import com.vipuljha.brim.designsystem.components.Badge
import com.vipuljha.brim.designsystem.components.BrimText
import com.vipuljha.brim.designsystem.components.Callout
import com.vipuljha.brim.designsystem.components.ChipOption
import com.vipuljha.brim.designsystem.components.CircleIconButton
import com.vipuljha.brim.designsystem.components.GlassCard
import com.vipuljha.brim.designsystem.components.ScreenColumn
import com.vipuljha.brim.designsystem.components.ScreenTitle
import com.vipuljha.brim.designsystem.components.SegmentedControl
import com.vipuljha.brim.designsystem.icons.BrimIcons
import com.vipuljha.brim.designsystem.theme.BrimShapes
import com.vipuljha.brim.designsystem.theme.BrimTheme
import com.vipuljha.brim.ui.currentLocale
import com.vipuljha.brim.ui.format.formatAmount
import com.vipuljha.brim.ui.format.formatLitres
import com.vipuljha.brim.ui.shortDateText
import com.vipuljha.brim.ui.timeText
import com.vipuljha.brim.ui.volumeText
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle

@Composable
fun DashboardScreen(state: DashboardUiState, onIntent: (DashboardIntent) -> Unit, modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier.fillMaxSize()) {
        val wide = maxWidth >= 840.dp
        ScreenColumn(spacing = 14.dp, maxWidth = if (wide) 980.dp else 640.dp) {
            ScreenTitle(stringResource(R.string.dash_title))
            SegmentedControl(
                options = listOf(
                    ChipOption(DashboardRange.Week, stringResource(R.string.dash_week)),
                    ChipOption(DashboardRange.Month, stringResource(R.string.dash_month)),
                    ChipOption(DashboardRange.AllTime, stringResource(R.string.dash_all))
                ),
                selected = state.range,
                onSelect = { onIntent(DashboardIntent.SelectRange(it)) },
                modifier = Modifier.fillMaxWidth()
            )
            val motion = BrimTheme.motion
            AnimatedContent(
                targetState = state.range,
                transitionSpec = { fadeIn(motion.effects.spec()) togetherWith fadeOut(motion.effectsFast.spec()) },
                label = "dashRange"
            ) { range ->
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    when (range) {
                        DashboardRange.Week -> state.week?.let { WeekContent(it, state, onIntent, wide) }
                        DashboardRange.Month -> state.month?.let { MonthContent(it, state, onIntent, wide) }
                        DashboardRange.AllTime -> state.allTime?.let { AllTimeContent(it, state, onIntent, wide) }
                    }
                }
            }
        }
    }
}

@Composable
private fun PeriodStepper(
    label: String,
    previousLabel: String,
    nextLabel: String,
    canGoBack: Boolean,
    canGoForward: Boolean,
    onIntent: (DashboardIntent) -> Unit
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        CircleIconButton(BrimIcons.Back, previousLabel, {
            onIntent(DashboardIntent.Previous)
        }, enabled = canGoBack, container = BrimTheme.colors.glass)
        BrimText(
            label,
            BrimTheme.type.bodyStrong,
            modifier = Modifier.weight(1f),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
        CircleIconButton(BrimIcons.Forward, nextLabel, {
            onIntent(DashboardIntent.Next)
        }, enabled = canGoForward, container = BrimTheme.colors.glass)
    }
}

@Composable
private fun weekLabel(start: LocalDate): String {
    val context = LocalContext.current
    val zone = java.time.ZoneOffset.UTC
    val from = start.atStartOfDay(zone).toInstant().toEpochMilli()
    // formatDateRange treats a midnight end as the day before, so end at noon on the last day.
    val to = start.plusDays(6).atTime(12, 0).atZone(zone).toInstant().toEpochMilli()
    val flags =
        DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_ABBREV_MONTH or DateUtils.FORMAT_NO_YEAR or DateUtils.FORMAT_UTC
    return DateUtils.formatDateRange(context, from, to, flags)
}

@Composable
private fun HeroCard(content: @Composable ColumnScope.() -> Unit) {
    GlassCard(shape = BrimShapes.cardL, padding = PaddingValues(18.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp), content = content)
    }
}

@Composable
private fun BigFigure(caption: String, value: String, detail: String?, muted: Boolean = false) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        BrimText(caption, BrimTheme.type.caption, color = BrimTheme.colors.ink2)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BrimText(
                value,
                BrimTheme.type.stat,
                color = if (muted) BrimTheme.colors.ink2 else BrimTheme.colors.ink,
                modifier = Modifier.alignByBaseline()
            )
            if (detail !=
                null
            ) {
                BrimText(
                    detail,
                    BrimTheme.type.body,
                    color = BrimTheme.colors.ink2,
                    modifier = Modifier.alignByBaseline()
                )
            }
        }
    }
}

@Composable
private fun WeekContent(week: WeekStats, state: DashboardUiState, onIntent: (DashboardIntent) -> Unit, wide: Boolean) {
    val locale = currentLocale()
    PeriodStepper(
        label = if (week.isCurrent) {
            stringResource(
                R.string.dash_this_week,
                weekLabel(week.start)
            )
        } else {
            weekLabel(week.start)
        },
        previousLabel = stringResource(R.string.dash_previous_week),
        nextLabel = stringResource(R.string.dash_next_week),
        canGoBack = week.canGoBack,
        canGoForward = !week.isCurrent,
        onIntent = onIntent
    )
    HeroCard {
        if (week.averageMl == null) {
            BigFigure(
                stringResource(R.string.dash_daily_average),
                stringResource(R.string.dash_dash),
                stringResource(R.string.dash_avg_after),
                muted = true
            )
        } else {
            Row(verticalAlignment = Alignment.Bottom) {
                Column(Modifier.weight(1f)) {
                    BigFigure(
                        stringResource(R.string.dash_daily_average),
                        volumeText(week.averageMl, state.ounces),
                        null
                    )
                    BrimText(
                        pluralStringResource(
                            R.plurals.dash_goal_hit,
                            week.daysCounted,
                            week.goalHitDays,
                            week.daysCounted
                        ),
                        BrimTheme.type.captionStrong,
                        color = BrimTheme.colors.good,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
                val selected = state.selectedBar?.let { week.days.getOrNull(it) }
                if (selected?.totalMl != null) {
                    Badge(
                        stringResource(
                            R.string.dash_bar_value,
                            selected.date.dayOfWeek.getDisplayName(TextStyle.SHORT, locale),
                            volumeText(selected.totalMl, state.ounces)
                        )
                    )
                }
            }
        }
        BarChart(
            bars = week.days.mapIndexed { i, day ->
                dayBar(
                    day,
                    state.ounces,
                    emphasized =
                        week.isCurrent && i == week.days.lastIndex
                )
            },
            goal = state.goalMl.toFloat(),
            max = maxOf(2400f, (week.days.maxOf { it.totalMl ?: 0 } * 1.1f)),
            goalLabel = stringResource(R.string.dash_goal_short, formatAmount(state.goalMl, state.ounces, locale)),
            selectedIndex = state.selectedBar,
            onSelect = { onIntent(DashboardIntent.SelectBar(it)) },
            height = if (week.firstDays) 140.dp else 170.dp
        )
    }
    if (week.firstDays) {
        Callout(stringResource(R.string.dash_first_days))
        val days = week.days.filter { it.totalMl != null }
        val today = days.lastOrNull()
        val yesterday = days.dropLast(1).lastOrNull()
        Tiles(
            wide,
            listOf(
                Tile(
                    stringResource(R.string.dash_today),
                    today?.totalMl?.let {
                        volumeText(it, state.ounces)
                    } ?: stringResource(R.string.dash_dash),
                    stringResource(R.string.dash_of_goal, volumeText(state.goalMl, state.ounces))
                ),
                Tile(
                    stringResource(R.string.dash_yesterday),
                    yesterday?.totalMl?.let { volumeText(it, state.ounces) } ?: stringResource(R.string.dash_dash),
                    yesterday?.totalMl?.let { stringResource(R.string.dash_percent_of_goal, it * 100 / state.goalMl) }
                ),
                Tile(
                    stringResource(R.string.dash_reminders),
                    week.outcomes.total.toString(),
                    stringResource(R.string.dash_reminders_so_far, week.outcomes.drank, week.outcomes.snoozed)
                ),
                Tile(
                    stringResource(R.string.home_streak),
                    stringResource(R.string.dash_dash),
                    stringResource(R.string.dash_streak_starts),
                    muted = true
                )
            )
        )
        return
    }
    Tiles(
        wide,
        listOf(
            Tile(
                stringResource(R.string.dash_current_streak),
                pluralStringResource(R.plurals.home_streak_days, week.currentStreak, week.currentStreak)
            ),
            Tile(
                stringResource(R.string.dash_best_streak),
                pluralStringResource(R.plurals.home_streak_days, week.bestStreak, week.bestStreak)
            ),
            Tile(
                stringResource(R.string.dash_response),
                week.responseMinutes?.let { stringResource(R.string.dash_response_value, it) }
                    ?: stringResource(R.string.dash_dash),
                stringResource(R.string.dash_response_sub)
            ),
            Tile(
                stringResource(R.string.dash_snoozes),
                week.snoozesPerReminder?.let {
                    String.format(locale, "%.1f", it)
                } ?: stringResource(R.string.dash_dash)
            )
        )
    )
    GlassCard(shape = BrimShapes.card, padding = PaddingValues(18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            BrimText(stringResource(R.string.dash_reminders), BrimTheme.type.option, modifier = Modifier.weight(1f))
            BrimText(
                pluralStringResource(R.plurals.dash_reminders_this_week, week.outcomes.total, week.outcomes.total),
                BrimTheme.type.caption,
                color = BrimTheme.colors.ink2
            )
        }
        Spacer(Modifier.height(14.dp))
        if (week.outcomes.total == 0) {
            BrimText(stringResource(R.string.dash_no_reminders), BrimTheme.type.callout, color = BrimTheme.colors.ink2)
        } else {
            OutcomeBar(
                listOf(
                    OutcomeSlice(stringResource(R.string.dash_drank), week.outcomes.drank),
                    OutcomeSlice(stringResource(R.string.dash_snoozed), week.outcomes.snoozed),
                    OutcomeSlice(stringResource(R.string.dash_missed), week.outcomes.missed)
                )
            )
        }
    }
    GlassCard(shape = BrimShapes.card, padding = PaddingValues(18.dp)) {
        BrimText(stringResource(R.string.dash_when), BrimTheme.type.option)
        val peaks = week.peakHours.map { timeText(LocalTime.of(it, 0)) }
        if (peaks.size >= 2) {
            BrimText(
                stringResource(R.string.dash_when_peaks, peaks[0], peaks[1]),
                BrimTheme.type.callout,
                color = BrimTheme.colors.ink2,
                modifier = Modifier.padding(top = 2.dp, bottom = 12.dp)
            )
        }
        HourChart(
            values = week.hourly,
            axisLabels = listOf(7, 11, 15, 19, 22).map { "%02d".format(it) },
            description = if (peaks.size >=
                2
            ) {
                stringResource(R.string.dash_when_description, peaks[0], peaks[1])
            } else {
                ""
            }
        )
    }
}

@Composable
private fun dayBar(day: DayTotal, ounces: Boolean, emphasized: Boolean): BarDatum {
    val locale = currentLocale()
    val name = day.date.dayOfWeek.getDisplayName(TextStyle.FULL, locale)
    val description = when {
        day.totalMl == null -> stringResource(R.string.dash_bar_no_data, name)

        day.totalMl >= day.goalMl -> stringResource(
            R.string.dash_bar_description_met,
            name,
            volumeText(day.totalMl, ounces)
        )

        else -> stringResource(R.string.dash_bar_description, name, volumeText(day.totalMl, ounces))
    }
    return BarDatum(
        day.date.dayOfWeek.getDisplayName(TextStyle.NARROW, locale),
        day.totalMl?.toFloat(),
        description,
        emphasized
    )
}

private data class Tile(val label: String, val value: String, val sub: String? = null, val muted: Boolean = false)

@Composable
private fun Tiles(wide: Boolean, tiles: List<Tile>) {
    val columns = when {
        LocalDensity.current.fontScale >= 1.5f -> 1
        wide -> minOf(tiles.size, 4)
        else -> 2
    }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        tiles.chunked(columns).forEach { row ->
            Row(Modifier.height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                row.forEach { tile ->
                    GlassCard(
                        Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        shape = BrimShapes.cardS,
                        shadow = false,
                        padding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        BrimText(
                            tile.label,
                            BrimTheme.type.micro.copy(fontWeight = FontWeight.Normal),
                            color = BrimTheme.colors.ink2
                        )
                        BrimText(
                            tile.value,
                            BrimTheme.type.title3,
                            color = if (tile.muted) BrimTheme.colors.ink2 else BrimTheme.colors.ink,
                            modifier = Modifier.padding(vertical = 4.dp)
                        )
                        if (tile.sub !=
                            null
                        ) {
                            BrimText(
                                tile.sub,
                                BrimTheme.type.micro.copy(fontWeight = FontWeight.Normal),
                                color = BrimTheme.colors.ink2
                            )
                        }
                    }
                }
                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun MonthContent(
    month: MonthStats,
    state: DashboardUiState,
    onIntent: (DashboardIntent) -> Unit,
    wide: Boolean
) {
    val locale = currentLocale()
    val monthName = month.month.atDay(
        1
    ).format(DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, "MMMMyyyy"), locale))
    PeriodStepper(
        label = monthName,
        previousLabel = stringResource(R.string.dash_previous_month),
        nextLabel = stringResource(R.string.dash_next_month),
        canGoBack = month.canGoBack,
        canGoForward = !month.isCurrent,
        onIntent = onIntent
    )
    HeroCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            BrimText(
                pluralStringResource(R.plurals.dash_goal_hit, month.daysSoFar, month.goalHitDays, month.daysSoFar),
                BrimTheme.type.option,
                modifier = Modifier.weight(1f)
            )
            BrimText(
                "${month.goalHitDays * 100 / month.daysSoFar.coerceAtLeast(1)}%",
                BrimTheme.type.caption,
                color = BrimTheme.colors.ink2
            )
        }
        MonthHeatmap(
            cells = heatCells(month, state.ounces),
            weekdayLabels = java.time.DayOfWeek.entries.map { it.getDisplayName(TextStyle.NARROW, locale) }
        )
        HeatLegend(
            stringResource(R.string.dash_less),
            stringResource(R.string.dash_more),
            stringResource(R.string.dash_goal_met)
        )
    }
    Tiles(
        wide,
        listOf(
            Tile(
                stringResource(R.string.dash_daily_average),
                month.averageMl?.let { volumeText(it, state.ounces) } ?: stringResource(R.string.dash_dash)
            ),
            Tile(
                stringResource(R.string.dash_month_total),
                "${formatLitres(month.totalMl, locale)} ${stringResource(R.string.unit_litres)}"
            ),
            Tile(
                stringResource(R.string.dash_best_day),
                month.bestDayMl?.let { volumeText(it, state.ounces) } ?: stringResource(R.string.dash_dash),
                month.bestDay?.let { shortDateText(it) }
            ),
            Tile(
                stringResource(R.string.dash_answered),
                month.answeredPercent?.let { "$it%" } ?: stringResource(R.string.dash_dash),
                stringResource(R.string.dash_answered_sub)
            )
        )
    )
}

@Composable
private fun heatCells(month: MonthStats, ounces: Boolean): List<HeatCell> {
    val leading = month.month.atDay(1).dayOfWeek.value - 1
    val cells = mutableListOf<HeatCell>()
    repeat(leading) { cells += HeatCell(null, 0, goalMet = false, isToday = false, isFuture = false, description = "") }
    month.days.forEach { day ->
        val label = shortDateText(day.date)
        val future = day.date.isAfter(month.today)
        val total = day.totalMl
        val met = total != null && total >= day.goalMl
        val step = when {
            total == null -> 0
            total >= day.goalMl * 0.85 -> 3
            total >= day.goalMl * 0.6 -> 2
            else -> 1
        }
        cells += HeatCell(
            day = day.date.dayOfMonth,
            step = step,
            goalMet = met,
            isToday = day.date == month.today,
            isFuture = future,
            description = when {
                future -> stringResource(R.string.dash_cell_upcoming, label)
                met -> stringResource(R.string.dash_cell_met, label, volumeText(total, ounces))
                else -> stringResource(R.string.dash_cell, label, volumeText(total ?: 0, ounces))
            }
        )
    }
    while (cells.size % 7 !=
        0
    ) {
        cells += HeatCell(null, 0, goalMet = false, isToday = false, isFuture = false, description = "")
    }
    return cells
}

@Composable
private fun AllTimeContent(
    all: AllTimeStats,
    state: DashboardUiState,
    onIntent: (DashboardIntent) -> Unit,
    wide: Boolean
) {
    val locale = currentLocale()
    val dayMonthYear = DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, "dMMMMyyyy"), locale)
    val dayMonth = DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, "dMMM"), locale)
    HeroCard {
        Row(verticalAlignment = Alignment.Bottom) {
            Column(Modifier.weight(1f)) {
                BigFigure(
                    stringResource(R.string.dash_since, all.since.format(dayMonthYear)),
                    "${formatLitres(all.totalMl, locale)} ${stringResource(R.string.unit_litres)}",
                    pluralStringResource(R.plurals.dash_in_days, all.daysTracked, all.daysTracked)
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            BrimText(
                stringResource(R.string.dash_avg_by_month),
                BrimTheme.type.caption.copy(fontWeight = FontWeight.Normal),
                color = BrimTheme.colors.ink2,
                modifier = Modifier.weight(1f)
            )
            state.selectedBar?.let { all.months.getOrNull(it) }?.let { (month, avg) ->
                Badge(
                    stringResource(
                        R.string.dash_bar_value,
                        month.month.getDisplayName(TextStyle.SHORT, locale),
                        volumeText(avg, state.ounces)
                    )
                )
            }
        }
        BarChart(
            bars = all.months.map { (month, avg) ->
                BarDatum(
                    month.month.getDisplayName(TextStyle.SHORT, locale),
                    avg.toFloat(),
                    "${month.month.getDisplayName(TextStyle.FULL, locale)}, ${volumeText(avg, state.ounces)}"
                )
            },
            goal = state.goalMl.toFloat(),
            max = 2400f,
            goalLabel = stringResource(R.string.dash_goal_short, formatAmount(state.goalMl, state.ounces, locale)),
            selectedIndex = state.selectedBar,
            onSelect = { onIntent(DashboardIntent.SelectBar(it)) },
            gap = 14.dp
        )
    }
    Tiles(
        wide,
        listOf(
            Tile(
                stringResource(R.string.dash_days_tracked),
                all.daysTracked.toString(),
                stringResource(R.string.dash_since_short, all.since.format(dayMonth))
            ),
            Tile(
                stringResource(R.string.dash_goal_hit_label),
                "${all.goalHitDays * 100 / all.daysTracked.coerceAtLeast(1)}%",
                pluralStringResource(R.plurals.dash_days_of, all.daysTracked, all.goalHitDays, all.daysTracked)
            ),
            Tile(
                stringResource(R.string.dash_best_streak),
                pluralStringResource(R.plurals.home_streak_days, all.bestStreak, all.bestStreak),
                if (all.bestStreakFrom != null && all.bestStreakTo != null) {
                    stringResource(
                        R.string.dash_goal_range,
                        all.bestStreakFrom.format(dayMonth),
                        all.bestStreakTo.format(dayMonth)
                    )
                } else {
                    null
                }
            ),
            Tile(
                stringResource(R.string.dash_best_day),
                all.bestDayMl?.let { volumeText(it, state.ounces) } ?: stringResource(R.string.dash_dash),
                all.bestDay?.let { shortDateText(it) }
            ),
            Tile(
                stringResource(R.string.dash_response),
                all.responseMinutes?.let { stringResource(R.string.dash_response_value, it) }
                    ?: stringResource(R.string.dash_dash),
                stringResource(R.string.dash_response_sub)
            ),
            Tile(
                stringResource(R.string.dash_answered),
                all.answeredPercent?.let { "$it%" } ?: stringResource(R.string.dash_dash),
                stringResource(R.string.dash_answered_sub)
            )
        )
    )
    GlassCard(shape = BrimShapes.card, padding = PaddingValues(horizontal = 18.dp, vertical = 16.dp)) {
        BrimText(stringResource(R.string.dash_daily_goal), BrimTheme.type.option)
        Spacer(Modifier.height(8.dp))
        all.goals.forEachIndexed { index, goal ->
            if (index > 0) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(BrimTheme.colors.divider)
                )
            }
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(44.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BrimText(
                    volumeText(goal.goalMl, state.ounces),
                    if (index == 0) BrimTheme.type.bodyStrong else BrimTheme.type.body,
                    color = if (index == 0) BrimTheme.colors.ink else BrimTheme.colors.ink2,
                    modifier = Modifier.weight(1f)
                )
                BrimText(
                    if (goal.to == null) {
                        stringResource(R.string.dash_goal_since, goal.from.format(dayMonthYear))
                    } else {
                        stringResource(R.string.dash_goal_range, goal.from.format(dayMonth), goal.to.format(dayMonth))
                    },
                    BrimTheme.type.caption.copy(fontWeight = FontWeight.Normal),
                    color = BrimTheme.colors.ink2
                )
            }
        }
        BrimText(
            stringResource(R.string.dash_goal_note),
            BrimTheme.type.caption.copy(fontWeight = FontWeight.Normal),
            color = BrimTheme.colors.ink2,
            modifier = Modifier.padding(top = 8.dp)
        )
    }
}
