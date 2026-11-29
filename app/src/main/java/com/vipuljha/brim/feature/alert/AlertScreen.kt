package com.vipuljha.brim.feature.alert

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vipuljha.brim.R
import com.vipuljha.brim.designsystem.components.BrimIcon
import com.vipuljha.brim.designsystem.components.BrimText
import com.vipuljha.brim.designsystem.components.ChipGroup
import com.vipuljha.brim.designsystem.components.ChipOption
import com.vipuljha.brim.designsystem.components.GlassButton
import com.vipuljha.brim.designsystem.components.pressable
import com.vipuljha.brim.designsystem.icons.BrimIcons
import com.vipuljha.brim.designsystem.theme.BrimElevation
import com.vipuljha.brim.designsystem.theme.BrimShapes
import com.vipuljha.brim.designsystem.theme.BrimTheme
import com.vipuljha.brim.designsystem.theme.brimShadow
import com.vipuljha.brim.designsystem.water.WaterOrb
import com.vipuljha.brim.ui.durationText
import com.vipuljha.brim.ui.timeText
import com.vipuljha.brim.ui.volumeText
import java.time.LocalTime

@Immutable
data class AlertUiState(
    val time: LocalTime,
    val intakeMl: Int,
    val goalMl: Int,
    val glassMl: Int,
    val ounces: Boolean = false,
    val snoozeOptions: List<Int> = listOf(5, 10, 15, 30),
    val defaultSnooze: Int = 10,
    val alarm: Boolean = false,
    /** Set when a snooze would run past the active hours, so it lands at the window end instead. */
    val lastCall: LocalTime? = null,
    val canSnooze: Boolean = true,
    val logged: Boolean = false
)

sealed interface AlertIntent {
    data object Drank : AlertIntent

    data class Snooze(val minutes: Int) : AlertIntent

    data object NotNow : AlertIntent
}

object AlertSamples {
    val reminder = AlertUiState(time = LocalTime.of(13, 48), intakeMl = 1250, goalMl = 2000, glassMl = 250)
    val alarm = reminder.copy(alarm = true)
    val logged = reminder.copy(intakeMl = 1500, logged = true)
}

/** The full-screen reminder (DESIGN.md §8.17). */
@Composable
fun AlertScreen(state: AlertUiState, onIntent: (AlertIntent) -> Unit, modifier: Modifier = Modifier) {
    val colors = BrimTheme.colors
    Column(
        modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            Modifier
                .heightIn(min = 32.dp)
                .clip(BrimShapes.full)
                .background(colors.glass)
                .border(1.dp, colors.edge, BrimShapes.full)
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            BrimIcon(if (state.alarm) BrimIcons.Sound else BrimIcons.Clock, null, size = 14.dp, tint = colors.ink2)
            BrimText(
                stringResource(
                    if (state.alarm) R.string.alert_alarm_label else R.string.alert_reminder_label,
                    timeText(state.time)
                ),
                BrimTheme.type.caption,
                color = colors.ink2
            )
        }
        Spacer(Modifier.height(40.dp))
        val level = (state.intakeMl.toFloat() / state.goalMl.coerceAtLeast(1)).coerceIn(0f, 1f)
        WaterOrb(
            level = level.coerceAtLeast(0.12f)
        ) {
            BrimText(
                volumeText(state.glassMl, state.ounces),
                BrimTheme.type.title1,
                color = colors.onAccent,
                modifier = Modifier.align(Alignment.Center).padding(top = 60.dp)
            )
        }
        Spacer(Modifier.height(32.dp))
        BrimText(
            stringResource(R.string.alert_title),
            BrimTheme.type.title2,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() }
        )
        Spacer(Modifier.height(8.dp))
        BrimText(
            stringResource(
                R.string.alert_progress,
                volumeText(state.intakeMl, state.ounces),
                volumeText(state.goalMl, state.ounces)
            ),
            BrimTheme.type.body,
            color = colors.ink2,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.weight(1f).heightIn(min = 32.dp))
        Column(
            Modifier.widthIn(max = 480.dp).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            DrankButton(state.logged) { onIntent(AlertIntent.Drank) }
            when {
                !state.canSnooze -> GlassButton(
                    stringResource(R.string.alert_not_now),
                    { onIntent(AlertIntent.NotNow) },
                    modifier = Modifier.fillMaxWidth(),
                    height = 52.dp,
                    textStyle = BrimTheme.type.bodyStrong
                )

                state.lastCall != null -> GlassButton(
                    stringResource(R.string.alert_remind_at, timeText(state.lastCall)),
                    { onIntent(AlertIntent.Snooze(state.defaultSnooze)) },
                    modifier = Modifier.fillMaxWidth(),
                    height = 52.dp,
                    textStyle = BrimTheme.type.bodyStrong
                )

                else -> {
                    GlassButton(
                        stringResource(R.string.alert_snooze_for, durationText(state.defaultSnooze)),
                        { onIntent(AlertIntent.Snooze(state.defaultSnooze)) },
                        modifier = Modifier.fillMaxWidth(),
                        height = 52.dp,
                        textStyle = BrimTheme.type.bodyStrong
                    )
                    ChipGroup(
                        options = state.snoozeOptions.map { ChipOption(it, durationText(it)) },
                        selected = null,
                        onSelect = { onIntent(AlertIntent.Snooze(it)) }
                    )
                }
            }
        }
    }
}

@Composable
private fun DrankButton(logged: Boolean, onClick: () -> Unit) {
    val colors = BrimTheme.colors
    val motion = BrimTheme.motion
    val width by animateDpAsState(if (logged) 60.dp else 480.dp, motion.spatial.spec(), label = "drankWidth")
    Box(
        Modifier
            .widthIn(max = width)
            .fillMaxWidth()
            .height(60.dp)
            .brimShadow(BrimShapes.full, BrimElevation.button(colors))
            .clip(BrimShapes.full)
            .background(if (logged) colors.goodSolid else colors.button)
            .pressable(onClick = onClick, shape = BrimShapes.full, enabled = !logged, pressedScale = 0.96f),
        contentAlignment = Alignment.Center
    ) {
        AnimatedContent(
            targetState = logged,
            transitionSpec = {
                (fadeIn(motion.effects.spec()) + scaleIn(motion.pop.spec(), 0.6f)) togetherWith
                    fadeOut(motion.effectsFast.spec())
            },
            label = "drank"
        ) { done ->
            if (done) {
                BrimIcon(BrimIcons.Check, stringResource(R.string.alert_logged), size = 28.dp, tint = colors.onAccent)
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BrimIcon(BrimIcons.Drop, null, size = 20.dp, tint = colors.onAccent)
                    BrimText(
                        stringResource(R.string.alert_drank),
                        BrimTheme.type.button.copy(fontSize = 18.sp, fontWeight = FontWeight(600)),
                        color = colors.onAccent
                    )
                }
            }
        }
    }
}
