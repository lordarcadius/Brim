package com.vipuljha.brim.feature.home

import android.view.accessibility.AccessibilityManager
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import com.vipuljha.brim.R
import com.vipuljha.brim.designsystem.components.BrimModalSheet
import com.vipuljha.brim.designsystem.components.ChipGroup
import com.vipuljha.brim.designsystem.components.ChipOption
import com.vipuljha.brim.designsystem.rememberHaptics
import com.vipuljha.brim.designsystem.theme.BrimTheme
import com.vipuljha.brim.feature.settings.PauseContent
import com.vipuljha.brim.ui.SystemSettings
import com.vipuljha.brim.ui.TimePickerContent
import com.vipuljha.brim.ui.mvi.CollectEffects
import com.vipuljha.brim.ui.mvi.OnResume
import com.vipuljha.brim.ui.rememberNotificationPermission
import com.vipuljha.brim.ui.rememberPermissionReturn
import com.vipuljha.brim.ui.tabViewModel
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import kotlinx.coroutines.delay

@Composable
fun HomeRoute(onOpenReminders: () -> Unit, onOpenHistory: () -> Unit, viewModel: HomeViewModel = tabViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var showAdd by rememberSaveable { mutableStateOf(false) }
    var showPause by rememberSaveable { mutableStateOf(false) }
    val haptics = rememberHaptics()
    val reduced = BrimTheme.reducedMotion
    val permissionReturn = rememberPermissionReturn(if (state?.banner is HomeBanner.Attention) 0 else 1)
    val notifications = rememberNotificationPermission { viewModel.refreshDevice() }

    OnResume { viewModel.refreshDevice() }
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            is HomeEffect.OpenSystemSettings -> {
                permissionReturn()
                when (effect.issue) {
                    ReliabilityIssue.NotificationsOff -> notifications.request()
                    ReliabilityIssue.ChannelOff -> SystemSettings.notifications(context)
                    ReliabilityIssue.ExactAlarmsOff -> SystemSettings.exactAlarms(context)
                    ReliabilityIssue.BatteryRestricted -> SystemSettings.battery(context)
                }
            }

            HomeEffect.OpenReminders -> onOpenReminders()

            HomeEffect.OpenHistory -> onOpenHistory()

            HomeEffect.ShowAddDrink -> showAdd = true

            HomeEffect.ShowPause -> showPause = true
        }
    }

    val current = state ?: return Box(Modifier.fillMaxSize())
    // Undo stays as long as the user's accessibility timeout asks for (DESIGN.md §3.15).
    LaunchedEffect(viewModel) {
        val accessibility = context.getSystemService(AccessibilityManager::class.java)
        viewModel.undoTimeoutMillis = accessibility?.getRecommendedTimeoutMillis(
            5_000,
            AccessibilityManager.FLAG_CONTENT_CONTROLS or AccessibilityManager.FLAG_CONTENT_TEXT
        )?.toLong() ?: 5_000L
    }

    // Goal reached: Confirm, then two ticks as the droplets burst (DESIGN.md §5).
    LaunchedEffect(current.celebrateKey) {
        if (current.celebrateKey == 0) return@LaunchedEffect
        haptics.confirm()
        if (reduced) return@LaunchedEffect
        delay(GOAL_TICK_MILLIS)
        haptics.tick()
        delay(GOAL_TICK_GAP_MILLIS)
        haptics.tick()
    }

    // Hold the water still while Home fades in or out with a tab switch.
    val transitioning = LocalNavAnimatedContentScope.current.transition.isRunning
    HomeScreen(current, animateWater = !transitioning, onIntent = { intent ->
        when (intent) {
            is HomeIntent.Log -> haptics.confirm()
            HomeIntent.Undo -> haptics.tick()
            else -> Unit
        }
        viewModel.onIntent(intent)
    })

    if (showAdd) {
        AddDrinkFlow(
            glassMl = current.glassMl,
            ounces = current.ounces,
            onAdd = { ml, at ->
                haptics.confirm()
                viewModel.addDrink(ml, at)
            },
            onDismiss = { showAdd = false }
        )
    }
    if (showPause) {
        BrimModalSheet(
            onDismiss = { showPause = false },
            title = stringResource(R.string.pause_title),
            subtitle = stringResource(R.string.pause_body),
            closeLabel = stringResource(R.string.action_close)
        ) { dismiss ->
            PauseContent(
                state = remember { viewModel.pauseChoices() },
                onPick = {
                    viewModel.pause(it)
                    dismiss()
                },
                onChangeSchedule = {
                    dismiss()
                    onOpenReminders()
                },
                onCancel = dismiss
            )
        }
    }
}

/** The "Add a drink" sheet, plus its "When" picker for drinks logged late (DESIGN.md §8.6). */
@Composable
private fun AddDrinkFlow(
    glassMl: Int,
    ounces: Boolean,
    onAdd: (Int, java.time.Instant?) -> Unit,
    onDismiss: () -> Unit
) {
    var amount by rememberSaveable { mutableIntStateOf(glassMl) }
    var day by rememberSaveable { mutableStateOf(DrinkDay.Now) }
    var time by rememberSaveable { mutableStateOf(LocalTime.now().withSecond(0).withNano(0)) }
    var picking by rememberSaveable { mutableStateOf(false) }
    BrimModalSheet(
        onDismiss = onDismiss,
        title = stringResource(R.string.add_title),
        closeLabel = stringResource(R.string.action_close)
    ) { dismiss ->
        AddDrinkContent(
            state = AddDrinkState(
                amountMl = amount,
                time = if (day ==
                    DrinkDay.Now
                ) {
                    LocalTime.now()
                } else {
                    time
                },
                day = day,
                ounces = ounces
            ),
            onAmountChange = { amount = it },
            onWhenClick = { picking = true },
            onAdd = {
                val at = when (day) {
                    DrinkDay.Now -> null

                    DrinkDay.Today -> time.atDate(LocalDate.now()).atZone(ZoneId.systemDefault()).toInstant()

                    DrinkDay.Yesterday -> time.atDate(
                        LocalDate.now().minusDays(1)
                    ).atZone(ZoneId.systemDefault()).toInstant()
                }
                onAdd(amount, at)
                dismiss()
            }
        )
    }
    if (picking) {
        BrimModalSheet(onDismiss = {
            picking = false
        }, title = stringResource(R.string.add_when), closeLabel = stringResource(R.string.action_close)) { dismiss ->
            val earlier = if (day == DrinkDay.Yesterday) DrinkDay.Yesterday else DrinkDay.Today
            ChipGroup(
                options = listOf(
                    ChipOption(DrinkDay.Today, stringResource(R.string.history_today)),
                    ChipOption(DrinkDay.Yesterday, stringResource(R.string.history_yesterday))
                ),
                selected = earlier,
                onSelect = { day = it }
            )
            TimePickerContent(
                time = time,
                commonTimes = emptyList(),
                onTimeChange = {
                    time = it
                    if (day == DrinkDay.Now) day = DrinkDay.Today
                },
                onSet = {
                    if (day == DrinkDay.Now) day = DrinkDay.Today
                    // A drink can't be logged in the future.
                    if (day == DrinkDay.Today &&
                        time.isAfter(LocalTime.now())
                    ) {
                        time = LocalTime.now().withSecond(0).withNano(0)
                    }
                    dismiss()
                }
            )
        }
    }
}

private const val GOAL_TICK_MILLIS = 420L
private const val GOAL_TICK_GAP_MILLIS = 120L
