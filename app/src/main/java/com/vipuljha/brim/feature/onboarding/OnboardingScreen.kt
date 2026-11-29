package com.vipuljha.brim.feature.onboarding

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.vipuljha.brim.R
import com.vipuljha.brim.designsystem.components.BrimText
import com.vipuljha.brim.designsystem.components.BrimTextButton
import com.vipuljha.brim.designsystem.components.ChipGroup
import com.vipuljha.brim.designsystem.components.ChipOption
import com.vipuljha.brim.designsystem.components.CircleIconButton
import com.vipuljha.brim.designsystem.components.GlassBox
import com.vipuljha.brim.designsystem.components.GlassCard
import com.vipuljha.brim.designsystem.components.IconTile
import com.vipuljha.brim.designsystem.components.LARGE_FONT
import com.vipuljha.brim.designsystem.components.OptionCard
import com.vipuljha.brim.designsystem.components.PrimaryButton
import com.vipuljha.brim.designsystem.components.SegmentedControl
import com.vipuljha.brim.designsystem.components.StatusText
import com.vipuljha.brim.designsystem.components.StatusTone
import com.vipuljha.brim.designsystem.components.Stepper
import com.vipuljha.brim.designsystem.components.TimeRangeBar
import com.vipuljha.brim.designsystem.components.pressable
import com.vipuljha.brim.designsystem.icons.BrimIcons
import com.vipuljha.brim.designsystem.theme.BrimShapes
import com.vipuljha.brim.designsystem.theme.BrimTheme
import com.vipuljha.brim.designsystem.water.WaterLayers
import com.vipuljha.brim.ui.StandardIntervals
import com.vipuljha.brim.ui.amountText
import com.vipuljha.brim.ui.intervalLabel
import com.vipuljha.brim.ui.reminderSummary
import com.vipuljha.brim.ui.timeText
import com.vipuljha.brim.ui.unitLabel
import com.vipuljha.brim.ui.volumeText

@Composable
fun OnboardingScreen(state: OnboardingUiState, onIntent: (OnboardingIntent) -> Unit, modifier: Modifier = Modifier) {
    val motion = BrimTheme.motion
    val reduced = BrimTheme.reducedMotion
    AnimatedContent(
        targetState = state.step,
        modifier = modifier.fillMaxSize(),
        transitionSpec = {
            if (reduced) {
                fadeIn(motion.effectsFast.spec()) togetherWith fadeOut(motion.effectsFast.spec())
            } else {
                val forward = targetState.ordinal > initialState.ordinal
                val shift = if (forward) 1 else -1
                (
                    slideInHorizontally(motion.spatial.spec(IntOffset(1, 1))) { (it * 0.06f * shift).toInt() } +
                        fadeIn(motion.effects.spec())
                    ) togetherWith (
                    slideOutHorizontally(motion.spatial.spec(IntOffset(1, 1))) { (-it * 0.06f * shift).toInt() } +
                        fadeOut(motion.effects.spec())
                    )
            }
        },
        label = "onboardingStep"
    ) { step ->
        when (step) {
            OnboardingStep.Welcome -> Welcome(onIntent)
            OnboardingStep.Goal -> Goal(state, onIntent)
            OnboardingStep.Reminders -> Reminders(state, onIntent)
            OnboardingStep.Permissions -> Permissions(state, onIntent)
        }
    }
}

/** Scrolling content with the main action pinned at the bottom. */
@Composable
private fun StepFrame(
    step: Int?,
    onBack: (() -> Unit)?,
    primaryLabel: String,
    onPrimary: () -> Unit,
    secondary: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            Modifier
                .weight(1f)
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(top = 12.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            if (step != null && onBack != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircleIconButton(
                        BrimIcons.Back,
                        stringResource(R.string.action_back),
                        onBack,
                        container = BrimTheme.colors.glass
                    )
                    Spacer(Modifier.weight(1f))
                    BrimText(
                        stringResource(R.string.onb_step, step, 3),
                        BrimTheme.type.caption,
                        color = BrimTheme.colors.ink2
                    )
                }
            }
            content()
        }
        Column(
            Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            PrimaryButton(primaryLabel, onPrimary, Modifier.fillMaxWidth())
            secondary?.invoke()
        }
    }
}

@Composable
private fun Title(text: String, body: String? = null) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(horizontal = 4.dp)) {
        BrimText(text, BrimTheme.type.title1, modifier = Modifier.semantics { heading() })
        if (body != null) BrimText(body, BrimTheme.type.body, color = BrimTheme.colors.ink2)
    }
}

@Composable
private fun Welcome(onIntent: (OnboardingIntent) -> Unit) {
    StepFrame(
        step = null,
        onBack = null,
        primaryLabel = stringResource(R.string.onb_get_started),
        onPrimary = { onIntent(OnboardingIntent.Next) },
        secondary = {
            BrimText(
                stringResource(R.string.onb_takes),
                BrimTheme.type.caption.copy(fontWeight = FontWeight.Normal),
                color = BrimTheme.colors.ink2,
                modifier = Modifier.padding(top = 6.dp)
            )
        }
    ) {
        GlassBox(
            Modifier
                .fillMaxWidth()
                .height(250.dp),
            shape = BrimShapes.hero
        ) {
            WaterLayers(level = 0.62f, textZone = 40.dp, deepBand = 0.dp)
        }
        Title(stringResource(R.string.onb_welcome_title), stringResource(R.string.onb_welcome_body))
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Feature(BrimIcons.Clock, R.string.onb_feature_fit_title, R.string.onb_feature_fit_body)
            Feature(BrimIcons.Drop, R.string.onb_feature_tap_title, R.string.onb_feature_tap_body)
            Feature(BrimIcons.Lock, R.string.onb_feature_private_title, R.string.onb_feature_private_body)
        }
    }
}

@Composable
private fun Feature(icon: ImageVector, title: Int, body: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
        IconTile(icon)
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            BrimText(stringResource(title), BrimTheme.type.bodyStrong)
            BrimText(stringResource(body), BrimTheme.type.callout, color = BrimTheme.colors.ink2)
        }
    }
}

@Composable
private fun Goal(state: OnboardingUiState, onIntent: (OnboardingIntent) -> Unit) {
    val step = volumeText(250, state.ounces)
    StepFrame(
        step = 1,
        onBack = { onIntent(OnboardingIntent.Back) },
        primaryLabel = stringResource(R.string.action_continue),
        onPrimary = { onIntent(OnboardingIntent.Next) }
    ) {
        Title(
            stringResource(R.string.onb_goal_title),
            stringResource(R.string.onb_goal_body, volumeText(2000, state.ounces))
        )
        GlassCard(shape = BrimShapes.cardL, padding = PaddingValues(18.dp)) {
            Stepper(
                value = state.goalMl,
                valueText = amountText(state.goalMl, state.ounces),
                unit = unitLabel(state.ounces),
                onValueChange = { onIntent(OnboardingIntent.SetGoal(it)) },
                step = 250,
                min = 500,
                max = 6000,
                decreaseLabel = stringResource(R.string.onb_goal_less, step),
                increaseLabel = stringResource(R.string.onb_goal_more, step)
            )
            val glasses = (state.goalMl / state.glassMl.coerceAtLeast(1))
            BrimText(
                pluralStringResource(
                    R.plurals.onb_goal_glasses,
                    glasses,
                    glasses,
                    volumeText(state.glassMl, state.ounces)
                ),
                BrimTheme.type.caption.copy(fontWeight = FontWeight.Normal),
                color = BrimTheme.colors.ink2,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
            )
        }
        GlassCard(shape = BrimShapes.cardL, padding = PaddingValues(18.dp)) {
            BrimText(stringResource(R.string.onb_glass_title), BrimTheme.type.heading)
            BrimText(
                stringResource(R.string.onb_glass_body),
                BrimTheme.type.callout,
                color = BrimTheme.colors.ink2,
                modifier = Modifier.padding(top = 2.dp, bottom = 14.dp)
            )
            ChipGroup(
                options = listOf(200, 250, 330, 500).map { ChipOption(it, amountText(it, state.ounces)) },
                selected = state.glassMl,
                onSelect = { onIntent(OnboardingIntent.SetGlass(it)) }
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            BrimText(
                stringResource(R.string.onb_units),
                BrimTheme.type.bodyStrong,
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 4.dp)
            )
            SegmentedControl(
                options = listOf(
                    ChipOption(false, stringResource(R.string.unit_ml)),
                    ChipOption(true, stringResource(R.string.unit_fl_oz))
                ),
                selected = state.ounces,
                onSelect = { onIntent(OnboardingIntent.SetOunces(it)) },
                modifier = Modifier.widthIn(min = 160.dp, max = 200.dp)
            )
        }
    }
}

@Composable
private fun Reminders(state: OnboardingUiState, onIntent: (OnboardingIntent) -> Unit) {
    StepFrame(
        step = 2,
        onBack = { onIntent(OnboardingIntent.Back) },
        primaryLabel = stringResource(R.string.action_continue),
        onPrimary = { onIntent(OnboardingIntent.Next) }
    ) {
        Title(stringResource(R.string.onb_reminders_title))
        TimeRangeBar(
            startMinute = state.wake.hour * 60 + state.wake.minute,
            endMinute = state.bed.hour * 60 + state.bed.minute,
            startCaption = stringResource(R.string.onb_wake),
            startText = timeText(state.wake),
            endCaption = stringResource(R.string.onb_bed),
            endText = timeText(state.bed),
            onStartClick = { onIntent(OnboardingIntent.PickWake) },
            onEndClick = { onIntent(OnboardingIntent.PickBed) }
        )
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            BrimText(
                stringResource(R.string.onb_remind_every),
                BrimTheme.type.rowTitle,
                modifier = Modifier.padding(start = 4.dp)
            )
            ChipGroup(
                options = StandardIntervals.map { ChipOption(it, intervalLabel(it, short = true)) },
                selected = state.intervalMinutes,
                onSelect = { onIntent(OnboardingIntent.SetInterval(it)) }
            )
            BrimText(
                reminderSummary(state.wake, state.bed, state.intervalMinutes),
                BrimTheme.type.callout,
                color = BrimTheme.colors.ink2,
                modifier = Modifier
                    .padding(horizontal = 4.dp)
                    .animateContentSize()
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            BrimText(
                stringResource(R.string.onb_style_title),
                BrimTheme.type.rowTitle,
                modifier = Modifier.padding(start = 4.dp)
            )
            OptionCard(
                title = stringResource(R.string.onb_style_notification),
                body = stringResource(R.string.onb_style_notification_body),
                selected = state.style == StartStyle.Notification,
                onClick = { onIntent(OnboardingIntent.SetStyle(StartStyle.Notification)) },
                tag = stringResource(R.string.tag_recommended)
            )
            OptionCard(
                title = stringResource(R.string.onb_style_alarm),
                body = stringResource(R.string.onb_style_alarm_body),
                selected = state.style == StartStyle.Alarm,
                onClick = { onIntent(OnboardingIntent.SetStyle(StartStyle.Alarm)) }
            )
            BrimText(
                stringResource(R.string.onb_more_styles),
                BrimTheme.type.caption.copy(fontWeight = FontWeight.Normal),
                color = BrimTheme.colors.ink2,
                modifier = Modifier.padding(start = 4.dp)
            )
        }
    }
}

@Composable
private fun Permissions(state: OnboardingUiState, onIntent: (OnboardingIntent) -> Unit) {
    val p = state.permissions
    StepFrame(
        step = 3,
        onBack = { onIntent(OnboardingIntent.Back) },
        primaryLabel = stringResource(R.string.onb_finish),
        onPrimary = { onIntent(OnboardingIntent.Finish) },
        secondary = {
            BrimTextButton(stringResource(R.string.onb_skip), onClick = { onIntent(OnboardingIntent.Finish) })
        }
    ) {
        Title(stringResource(R.string.onb_permissions_title), stringResource(R.string.onb_permissions_body))
        GlassCard(shape = BrimShapes.card, padding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)) {
            PermissionRow(
                BrimIcons.Bell,
                R.string.perm_notifications,
                R.string.perm_notifications_body,
                p.notifications,
                R.string.action_allow
            ) {
                onIntent(OnboardingIntent.RequestNotifications)
            }
            Divider()
            PermissionRow(
                BrimIcons.Clock,
                R.string.perm_exact,
                R.string.perm_exact_body,
                p.exactAlarms,
                R.string.action_allow
            ) {
                onIntent(OnboardingIntent.RequestExactAlarms)
            }
            Divider()
            PermissionRow(
                BrimIcons.Battery,
                R.string.perm_battery,
                R.string.perm_battery_body,
                if (p.batteryOk) PermissionStatus.Granted else PermissionStatus.NotAsked,
                R.string.action_check,
                grantedLabel = R.string.perm_ok
            ) { onIntent(OnboardingIntent.CheckBattery) }
            if (state.style == StartStyle.Alarm) {
                Divider()
                PermissionRow(
                    BrimIcons.FullScreen,
                    R.string.perm_full_screen,
                    R.string.perm_full_screen_body,
                    p.fullScreen,
                    R.string.action_allow
                ) {
                    onIntent(OnboardingIntent.RequestFullScreen)
                }
            }
        }
        if (state.style != StartStyle.Alarm) {
            BrimText(
                stringResource(R.string.perm_full_screen_note),
                BrimTheme.type.caption.copy(fontWeight = FontWeight.Normal),
                color = BrimTheme.colors.ink2,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }
    }
}

@Composable
private fun Divider() {
    Box(
        Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(BrimTheme.colors.divider)
    )
}

@Composable
private fun PermissionRow(
    icon: ImageVector,
    title: Int,
    body: Int,
    status: PermissionStatus,
    actionLabel: Int,
    grantedLabel: Int = R.string.perm_allowed,
    onAction: () -> Unit
) {
    val colors = BrimTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconTile(icon)
        val stack = LocalDensity.current.fontScale >= LARGE_FONT
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            BrimText(stringResource(title), BrimTheme.type.rowTitle)
            BrimText(
                stringResource(if (status == PermissionStatus.Denied) R.string.perm_denied_hint else body),
                BrimTheme.type.callout,
                color = colors.ink2
            )
            if (stack) PermissionAction(status, actionLabel, grantedLabel, onAction, Modifier.padding(top = 6.dp))
        }
        if (!stack) PermissionAction(status, actionLabel, grantedLabel, onAction)
    }
}

@Composable
private fun PermissionAction(
    status: PermissionStatus,
    actionLabel: Int,
    grantedLabel: Int,
    onAction: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = BrimTheme.colors
    Box(modifier.animateContentSize(BrimTheme.motion.spatial.spec())) {
        if (status == PermissionStatus.Granted) {
            StatusText(stringResource(grantedLabel), StatusTone.Good)
        } else {
            BrimText(
                stringResource(if (status == PermissionStatus.Denied) R.string.action_open_settings else actionLabel),
                BrimTheme.type.captionStrong.copy(fontSize = BrimTheme.type.callout.fontSize),
                color = colors.onAccent,
                modifier = Modifier
                    .heightIn(min = 40.dp)
                    .clip(BrimShapes.full)
                    .background(colors.button)
                    .pressable(onClick = onAction, shape = BrimShapes.full, pressedScale = 0.95f)
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            )
        }
    }
}
