package com.vipuljha.brim.feature.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vipuljha.brim.R
import com.vipuljha.brim.designsystem.components.Badge
import com.vipuljha.brim.designsystem.components.BadgeTone
import com.vipuljha.brim.designsystem.components.Banner
import com.vipuljha.brim.designsystem.components.BrimIcon
import com.vipuljha.brim.designsystem.components.BrimText
import com.vipuljha.brim.designsystem.components.BrimTextButton
import com.vipuljha.brim.designsystem.components.DigitCounter
import com.vipuljha.brim.designsystem.components.GlassButton
import com.vipuljha.brim.designsystem.components.GlassCard
import com.vipuljha.brim.designsystem.components.LocalNavigationPadding
import com.vipuljha.brim.designsystem.components.PrimaryButton
import com.vipuljha.brim.designsystem.components.ScreenColumn
import com.vipuljha.brim.designsystem.components.StreakDots
import com.vipuljha.brim.designsystem.components.UndoToast
import com.vipuljha.brim.designsystem.components.pressable
import com.vipuljha.brim.designsystem.icons.BrimIcons
import com.vipuljha.brim.designsystem.theme.BrimShapes
import com.vipuljha.brim.designsystem.theme.BrimTheme
import com.vipuljha.brim.designsystem.water.DropletBurst
import com.vipuljha.brim.designsystem.water.WATER_TEXT_ZONE_DP
import com.vipuljha.brim.designsystem.water.WaterCard
import com.vipuljha.brim.designsystem.water.surfaceY
import com.vipuljha.brim.ui.TimelineDivider
import com.vipuljha.brim.ui.TimelineRow
import com.vipuljha.brim.ui.amountText
import com.vipuljha.brim.ui.dayHeaderText
import com.vipuljha.brim.ui.dayName
import com.vipuljha.brim.ui.durationText
import com.vipuljha.brim.ui.format.Greeting
import com.vipuljha.brim.ui.timeText
import com.vipuljha.brim.ui.unitLabel
import com.vipuljha.brim.ui.volumeText
import kotlinx.coroutines.delay

@Composable
fun HomeScreen(
    state: HomeUiState,
    onIntent: (HomeIntent) -> Unit,
    modifier: Modifier = Modifier,
    animateWater: Boolean = true
) {
    val scroll = rememberScrollState()
    CompositionLocalProvider(LocalAnimateWater provides animateWater, LocalHomeScroll provides scroll) {
        HomeLayouts(state, onIntent, modifier)
    }
}

@Composable
private fun HomeLayouts(state: HomeUiState, onIntent: (HomeIntent) -> Unit, modifier: Modifier) {
    BoxWithConstraints(modifier.fillMaxSize()) {
        when {
            maxWidth >= 840.dp -> ExpandedHome(state, onIntent)
            maxWidth >= 600.dp -> MediumHome(state, onIntent)
            else -> CompactHome(state, onIntent)
        }
        UndoArea(state, onIntent, Modifier.align(Alignment.BottomCenter))
    }
}

@Composable
private fun CompactHome(state: HomeUiState, onIntent: (HomeIntent) -> Unit) {
    val heroHeight by animateDpAsState(
        if (state.banner == HomeBanner.None) 320.dp else 288.dp,
        BrimTheme.motion.spatialSlow.spec(),
        label = "heroHeight"
    )
    ScreenColumn(scrollState = LocalHomeScroll.current) {
        HomeHeader(state)
        BannerSlot(state.banner, onIntent)
        HeroCard(
            state,
            Modifier
                .fillMaxWidth()
                .height(heroHeight)
        )
        StatsOrGoal(state, onIntent)
        Actions(state, onIntent)
    }
}

@Composable
private fun MediumHome(state: HomeUiState, onIntent: (HomeIntent) -> Unit) {
    ScreenColumn(maxWidth = 760.dp, scrollState = LocalHomeScroll.current) {
        HomeHeader(state)
        BannerSlot(state.banner, onIntent)
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            HeroCard(
                state,
                Modifier
                    .weight(1.1f)
                    .height(440.dp)
            )
            Column(
                Modifier
                    .weight(0.9f)
                    .height(440.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StatsOrGoal(state, onIntent, stacked = true)
                Spacer(Modifier.weight(1f))
                Actions(state, onIntent, quickColumns = 2)
            }
        }
        if (state.today.isNotEmpty()) TodayCard(state, onIntent, maxRows = 4)
    }
}

@Composable
private fun ExpandedHome(state: HomeUiState, onIntent: (HomeIntent) -> Unit) {
    ScreenColumn(maxWidth = 1200.dp, spacing = 20.dp, scrollState = LocalHomeScroll.current) {
        HomeHeader(state)
        BannerSlot(state.banner, onIntent)
        Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            HeroCard(
                state,
                Modifier
                    .weight(1.2f)
                    .height(620.dp)
            )
            Column(
                Modifier
                    .weight(1f)
                    .height(620.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StatsOrGoal(state, onIntent, stacked = true)
                Spacer(Modifier.weight(1f))
                Actions(state, onIntent, quickColumns = 2)
            }
            TodayCard(
                state,
                onIntent,
                maxRows = 9,
                modifier = Modifier
                    .weight(1f)
                    .height(620.dp)
            )
        }
    }
}

@Composable
private fun HomeHeader(state: HomeUiState) {
    Column(Modifier.padding(horizontal = 4.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        BrimText(dayHeaderText(state.date), BrimTheme.type.caption, color = BrimTheme.colors.ink2)
        BrimText(
            stringResource(
                when (state.greeting) {
                    Greeting.Morning -> R.string.home_greeting_morning
                    Greeting.Afternoon -> R.string.home_greeting_afternoon
                    Greeting.Evening -> R.string.home_greeting_evening
                }
            ),
            BrimTheme.type.title2,
            modifier = Modifier.semantics { heading() }
        )
    }
}

@Composable
private fun BannerSlot(banner: HomeBanner, onIntent: (HomeIntent) -> Unit) {
    val motion = BrimTheme.motion
    AnimatedVisibility(
        visible = banner != HomeBanner.None,
        enter = expandVertically(motion.spatialSlow.spec()) + fadeIn(motion.effects.spec()),
        exit = shrinkVertically(motion.spatialSlow.spec()) + fadeOut(motion.effects.spec())
    ) {
        when (banner) {
            is HomeBanner.Paused -> Banner(
                title = when (val until = banner.until) {
                    is PauseEnd.At -> stringResource(R.string.banner_paused_until, timeText(until.time))
                    PauseEnd.Tomorrow -> stringResource(R.string.banner_paused_tomorrow)
                    is PauseEnd.OnDay -> stringResource(R.string.banner_paused_until, dayName(until.day))
                    PauseEnd.Indefinite -> stringResource(R.string.banner_paused_indefinite)
                },
                icon = BrimIcons.Pause,
                actionLabel = stringResource(R.string.action_resume),
                onAction = { onIntent(HomeIntent.Resume) }
            )

            is HomeBanner.Attention -> {
                val (title, body) = when (banner.issue) {
                    ReliabilityIssue.NotificationsOff ->
                        R.string.banner_notifications_title to
                            R.string.banner_notifications_body

                    ReliabilityIssue.ChannelOff -> R.string.banner_channel_title to R.string.banner_channel_body

                    ReliabilityIssue.ExactAlarmsOff -> R.string.banner_late_title to R.string.banner_exact_body

                    ReliabilityIssue.BatteryRestricted -> R.string.banner_late_title to R.string.banner_battery_body
                }
                Banner(
                    title = stringResource(title),
                    body = stringResource(body),
                    icon = BrimIcons.Warning,
                    actionLabel = stringResource(R.string.action_fix),
                    onAction = { onIntent(HomeIntent.Fix(banner.issue)) }
                )
            }

            HomeBanner.None -> Unit
        }
    }
}

@Composable
private fun HeroCard(state: HomeUiState, modifier: Modifier) {
    val colors = BrimTheme.colors
    val goal = volumeText(state.goalMl, state.ounces)
    val intake = volumeText(state.intakeMl, state.ounces)
    val remaining = if (state.goalReached) {
        stringResource(R.string.home_goal_reached)
    } else {
        stringResource(R.string.home_to_go, volumeText(state.goalMl - state.intakeMl, state.ounces))
    }
    val description = stringResource(R.string.home_progress_description, intake, goal, state.percent, remaining)
    WaterCard(
        level = state.level,
        modifier = modifier.semantics(mergeDescendants = true) { contentDescription = description },
        splashKey = state.splashKey,
        celebrateKey = state.celebrateKey,
        initialLevel = state.initialLevel ?: state.level,
        animate = LocalAnimateWater.current,
        // Waves pause while the page scrolls, so scrolling gets the frames. Only this card reads it.
        hold = LocalHomeScroll.current.isScrollInProgress
    ) { water ->
        // Each bottom line turns white once the water passes its middle (DESIGN.md §3.12).
        val toGoOnWater = water.covers(53.dp)
        val goalOnWater = water.covers(29.dp)
        Row(
            Modifier
                .fillMaxWidth()
                .padding(start = 22.dp, end = 22.dp, top = 20.dp)
                .clearAndSetSemantics {},
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                BrimText(stringResource(R.string.home_today), BrimTheme.type.caption, color = colors.ink2)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    DigitCounter(
                        amountText(state.intakeMl, state.ounces),
                        BrimTheme.type.display,
                        Modifier.alignByBaseline()
                    )
                    BrimText(
                        unitLabel(state.ounces),
                        BrimTheme.type.headline.copy(fontWeight = FontWeight(500), fontSize = 18.sp),
                        color = colors.ink2,
                        modifier = Modifier.alignByBaseline()
                    )
                }
            }
            GoalBadge(state)
        }
        SplashChip(state)
        val bottomInk by animateColorAsState(
            if (toGoOnWater) colors.onAccent else colors.ink,
            BrimTheme.motion.effects.spec(),
            label = "bottomInk"
        )
        Column(
            Modifier
                .align(
                    Alignment.BottomStart
                )
                .padding(start = 22.dp, end = 22.dp, bottom = 20.dp)
                .clearAndSetSemantics {
                },
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            BrimText(
                if (state.goalReached) {
                    stringResource(R.string.home_goal_reached)
                } else {
                    stringResource(R.string.home_to_go, volumeText(state.goalMl - state.intakeMl, state.ounces))
                },
                BrimTheme.type.headline.copy(fontWeight = FontWeight(600)),
                color = bottomInk
            )
            BrimText(
                if (state.goalReached) {
                    stringResource(
                        R.string.home_goal_full,
                        intake,
                        goal
                    )
                } else {
                    stringResource(R.string.home_goal_line, goal)
                },
                BrimTheme.type.caption.copy(fontWeight = FontWeight.Normal),
                color = if (goalOnWater) colors.onAccent.copy(alpha = 0.92f) else colors.ink2
            )
        }
    }
}

/** "62%" turns into "Done" with a crossfade and a burst of droplets (DESIGN.md H6). */
@Composable
private fun GoalBadge(state: HomeUiState) {
    val motion = BrimTheme.motion
    Box(contentAlignment = Alignment.Center) {
        AnimatedContent(
            targetState = state.goalReached,
            transitionSpec = {
                fadeIn(motion.effects.spec()) togetherWith fadeOut(motion.effects.spec()) using
                    SizeTransform(clip = false) { _, _ -> motion.spatial.spec() }
            },
            contentAlignment = Alignment.TopEnd,
            label = "goalBadge"
        ) { reached ->
            if (reached) {
                Badge(stringResource(R.string.home_badge_done), tone = BadgeTone.Good, icon = BrimIcons.Check)
            } else {
                Badge("${state.percent.coerceAtMost(100)}%")
            }
        }
        DropletBurst(state.celebrateKey)
    }
}

@Composable
private fun BoxScope.SplashChip(state: HomeUiState) {
    val colors = BrimTheme.colors
    run {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val surface = surfaceY(state.level, maxHeight.value, WATER_TEXT_ZONE_DP)
            AnimatedVisibility(
                visible = state.undoMl != null,
                modifier = Modifier
                    .align(
                        Alignment.TopEnd
                    )
                    .padding(end = 22.dp, top = (surface - 40f).coerceAtLeast(56f).dp),
                enter =
                    scaleIn(BrimTheme.motion.pop.spec(), initialScale = 0.6f) +
                        fadeIn(BrimTheme.motion.effectsFast.spec()),
                exit =
                    slideOutVertically(BrimTheme.motion.effects.spec()) { -it / 2 } +
                        fadeOut(BrimTheme.motion.effects.spec())
            ) {
                BrimText(
                    "+" + volumeText(state.undoMl ?: 0, state.ounces),
                    BrimTheme.type.captionStrong.copy(fontWeight = FontWeight(650)),
                    color = colors.accentText,
                    modifier = Modifier
                        .shadow(8.dp, BrimShapes.m, ambientColor = colors.button, spotColor = colors.button)
                        .clip(BrimShapes.m)
                        .background(colors.surface)
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                        .clearAndSetSemantics {}
                )
            }
        }
    }
}

@Composable
private fun StatsOrGoal(state: HomeUiState, onIntent: (HomeIntent) -> Unit, stacked: Boolean = false) {
    val motion = BrimTheme.motion
    val reduced = BrimTheme.reducedMotion
    // When the goal is reached, the tiles give way to the goal card a beat after the water fills (H6).
    var showGoal by remember { mutableStateOf(state.goalReached) }
    LaunchedEffect(state.goalReached, state.celebrateKey) {
        if (state.goalReached && !showGoal && state.celebrateKey != 0 && !reduced) delay(GOAL_CARD_DELAY_MILLIS)
        showGoal = state.goalReached
    }
    val rise = with(LocalDensity.current) { 12.dp.roundToPx() }
    AnimatedContent(
        targetState = showGoal,
        transitionSpec = {
            if (reduced) {
                EnterTransition.None togetherWith ExitTransition.None
            } else {
                (fadeIn(motion.effects.spec()) + slideInVertically(motion.spatial.spec()) { rise }) togetherWith
                    fadeOut(motion.effectsFast.spec()) using
                    SizeTransform(clip = false) { _, _ -> motion.spatial.spec() }
            }
        },
        label = "statsOrGoal"
    ) { goal ->
        if (goal) GoalCard(state, onIntent) else StatTiles(state, onIntent, stacked)
    }
}

@Composable
private fun StatTiles(state: HomeUiState, onIntent: (HomeIntent) -> Unit, stacked: Boolean) {
    val bigText = LocalDensity.current.fontScale >= 1.5f
    if (stacked || bigText) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            NextTile(state, onIntent, Modifier.fillMaxWidth())
            StreakTile(state, Modifier.fillMaxWidth())
        }
    } else {
        Row(Modifier.height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            NextTile(
                state,
                onIntent,
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
            StreakTile(
                state,
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
        }
    }
}

@Composable
private fun NextTile(state: HomeUiState, onIntent: (HomeIntent) -> Unit, modifier: Modifier) {
    val colors = BrimTheme.colors
    val (label, value, detail) = when (val next = state.next) {
        is NextReminder.At -> Triple(
            stringResource(R.string.home_next_reminder),
            timeText(next.time),
            if (next.mayBeLate) {
                stringResource(R.string.home_may_be_late)
            } else if (next.minutesUntil <= 0) {
                stringResource(R.string.home_now)
            } else {
                stringResource(R.string.home_in_duration, durationText(next.minutesUntil))
            }
        )

        is NextReminder.Tomorrow -> Triple(
            stringResource(R.string.home_next_reminder),
            timeText(next.time),
            stringResource(R.string.home_tomorrow)
        )

        is NextReminder.OnDay -> Triple(
            stringResource(R.string.home_next_reminder),
            timeText(next.time),
            dayName(next.day)
        )

        is NextReminder.Paused -> Triple(
            stringResource(R.string.home_reminders),
            stringResource(R.string.home_paused),
            when (val until = next.until) {
                is PauseEnd.At -> stringResource(R.string.home_until, timeText(until.time))
                PauseEnd.Tomorrow -> stringResource(R.string.home_until_tomorrow)
                is PauseEnd.OnDay -> stringResource(R.string.home_until, dayName(until.day))
                PauseEnd.Indefinite -> stringResource(R.string.home_until_resumed)
            }
        )

        NextReminder.Off -> Triple(stringResource(R.string.home_reminders), stringResource(R.string.home_off), "")
    }
    val target = if (state.next == NextReminder.Off) HomeIntent.OpenReminders else HomeIntent.OpenPause
    Tile(modifier.pressable(onClick = { onIntent(target) }, shape = BrimShapes.cardS, pressedScale = 0.97f)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            BrimIcon(BrimIcons.Clock, null, size = 14.dp, tint = colors.ink2)
            BrimText(label, BrimTheme.type.micro, color = colors.ink2, modifier = Modifier.weight(1f))
            BrimIcon(BrimIcons.Chevron, null, size = 14.dp, tint = colors.ink2)
        }
        BrimText(value, BrimTheme.type.title3)
        if (detail.isNotEmpty()) {
            BrimText(
                detail,
                BrimTheme.type.caption.copy(fontWeight = FontWeight.Normal),
                color = colors.ink2
            )
        }
    }
}

@Composable
private fun StreakTile(state: HomeUiState, modifier: Modifier) {
    val colors = BrimTheme.colors
    Tile(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            BrimIcon(BrimIcons.Check, null, size = 14.dp, tint = colors.ink2)
            BrimText(stringResource(R.string.home_streak), BrimTheme.type.micro, color = colors.ink2)
        }
        BrimText(
            if (state.streakDays == 0) {
                stringResource(R.string.home_streak_starts)
            } else {
                pluralStringResource(R.plurals.home_streak_days, state.streakDays, state.streakDays)
            },
            BrimTheme.type.title3
        )
        StreakDots(state.streakDots, Modifier.padding(top = 4.dp))
    }
}

@Composable
private fun Tile(modifier: Modifier, content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    GlassCard(modifier, shape = BrimShapes.cardS, padding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp), content = content)
    }
}

@Composable
private fun GoalCard(state: HomeUiState, onIntent: (HomeIntent) -> Unit) {
    val colors = BrimTheme.colors
    GlassCard(shape = BrimShapes.cardS, padding = PaddingValues(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Box(
                Modifier
                    .width(44.dp)
                    .height(44.dp)
                    .clip(BrimShapes.full)
                    .background(colors.goodSolid),
                contentAlignment = Alignment.Center
            ) {
                BrimIcon(BrimIcons.Check, null, size = 22.dp, tint = colors.onAccent)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                BrimText(stringResource(R.string.home_goal_reached), BrimTheme.type.option)
                BrimText(
                    pluralStringResource(R.plurals.home_goal_card_body, state.streakDays, state.streakDays),
                    BrimTheme.type.caption.copy(fontWeight = FontWeight.Normal),
                    color = colors.ink2
                )
            }
            BrimTextButton(
                stringResource(R.string.home_pause_today),
                onClick = { onIntent(HomeIntent.OpenPause) },
                color = colors.ink,
                textStyle = BrimTheme.type.captionStrong
            )
        }
    }
}

@Composable
private fun Actions(state: HomeUiState, onIntent: (HomeIntent) -> Unit, quickColumns: Int = 4) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        PrimaryButton(
            text = stringResource(R.string.home_log, volumeText(state.glassMl, state.ounces)),
            onClick = { onIntent(HomeIntent.Log(state.glassMl)) },
            icon = BrimIcons.Plus,
            modifier = Modifier.fillMaxWidth()
        )
        val buttons: List<Pair<String, HomeIntent>> =
            state.quickAmountsMl.map { volumeText(it, state.ounces) to HomeIntent.Log(it) } +
                (stringResource(R.string.home_other) to HomeIntent.OpenAddDrink)
        val columns = if (LocalDensity.current.fontScale >= 1.5f) 2 else quickColumns
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            buttons.chunked(columns).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { (label, intent) ->
                        GlassButton(label, onClick = { onIntent(intent) }, modifier = Modifier.weight(1f))
                    }
                    repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
private fun TodayCard(state: HomeUiState, onIntent: (HomeIntent) -> Unit, maxRows: Int, modifier: Modifier = Modifier) {
    val colors = BrimTheme.colors
    GlassCard(modifier, shape = BrimShapes.card, padding = PaddingValues(0.dp)) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 4.dp, top = 12.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                BrimText(
                    stringResource(R.string.home_today),
                    BrimTheme.type.option,
                    modifier = Modifier.semantics {
                        heading()
                    }
                )
                BrimText(
                    stringResource(
                        R.string.home_goal_full,
                        volumeText(state.intakeMl, state.ounces),
                        volumeText(state.goalMl, state.ounces)
                    ),
                    BrimTheme.type.caption.copy(fontWeight = FontWeight.Normal),
                    color = colors.ink2
                )
            }
            BrimTextButton(stringResource(R.string.home_see_all), onClick = { onIntent(HomeIntent.OpenHistory) })
        }
        state.today.take(maxRows).forEach { item ->
            TimelineDivider()
            TimelineRow(item, state.ounces)
        }
    }
}

@Composable
private fun UndoArea(state: HomeUiState, onIntent: (HomeIntent) -> Unit, modifier: Modifier) {
    val nav = LocalNavigationPadding.current
    AnimatedVisibility(
        visible = state.undoMl != null,
        modifier = modifier
            .padding(
                nav
            )
            .padding(horizontal = 20.dp, vertical = 16.dp)
            .widthIn(max = 560.dp)
            .fillMaxWidth(),
        enter = slideInVertically(BrimTheme.motion.spatial.spec()) { it / 3 } + fadeIn(BrimTheme.motion.effects.spec()),
        exit = slideOutVertically(BrimTheme.motion.spatial.spec()) { it / 3 } + fadeOut(BrimTheme.motion.effects.spec())
    ) {
        UndoToast(
            message = stringResource(R.string.home_added, volumeText(state.undoMl ?: 0, state.ounces)),
            actionLabel = stringResource(R.string.action_undo),
            onAction = { onIntent(HomeIntent.Undo) }
        )
    }
}

private const val GOAL_CARD_DELAY_MILLIS = 450L

/** False while Home slides in or out: the waves hold still so the transition stays smooth. */
private val LocalAnimateWater = compositionLocalOf { true }

private val LocalHomeScroll = staticCompositionLocalOf { ScrollState(0) }
