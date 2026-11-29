package com.vipuljha.brim.feature.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vipuljha.brim.R
import com.vipuljha.brim.designsystem.components.BrimModalSheet
import com.vipuljha.brim.ui.SystemSettings
import com.vipuljha.brim.ui.TimePickerContent
import com.vipuljha.brim.ui.mvi.CollectEffects
import com.vipuljha.brim.ui.mvi.OnResume
import com.vipuljha.brim.ui.rememberNotificationPermission
import com.vipuljha.brim.ui.rememberPermissionReturn
import java.time.LocalTime

@Composable
fun OnboardingRoute(onFinished: () -> Unit, viewModel: OnboardingViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var picking by rememberSaveable { mutableStateOf<Boolean?>(null) }
    val notifications = rememberNotificationPermission { viewModel.refreshDevice() }
    LaunchedEffect(notifications.blocked) { viewModel.setNotificationsBlocked(notifications.blocked) }
    val permissionReturn = rememberPermissionReturn(state.permissions.grantedCount)

    OnResume { viewModel.refreshDevice() }
    // Back steps back through the setup; only the first step leaves the app.
    BackHandler(enabled = state.step != OnboardingStep.Welcome) { viewModel.onIntent(OnboardingIntent.Back) }
    CollectEffects(viewModel.effects) { effect ->
        if (effect !is OnboardingEffect.PickTime && effect != OnboardingEffect.Finished) permissionReturn()
        when (effect) {
            OnboardingEffect.RequestNotifications -> notifications.request()
            OnboardingEffect.OpenExactAlarmSettings -> SystemSettings.exactAlarms(context)
            OnboardingEffect.OpenBatterySettings -> SystemSettings.battery(context)
            OnboardingEffect.OpenFullScreenSettings -> SystemSettings.fullScreenAlerts(context)
            is OnboardingEffect.PickTime -> picking = effect.wake
            OnboardingEffect.Finished -> onFinished()
        }
    }

    OnboardingScreen(state, viewModel::onIntent)

    val wake = picking ?: return
    var time by rememberSaveable(wake) { mutableStateOf(if (wake) state.wake else state.bed) }
    BrimModalSheet(
        onDismiss = { picking = null },
        title = stringResource(if (wake) R.string.wake_time_title else R.string.bed_time_title),
        subtitle = stringResource(if (wake) R.string.wake_time_body else R.string.bed_time_body),
        closeLabel = stringResource(R.string.action_close)
    ) { dismiss ->
        TimePickerContent(
            time = time,
            commonTimes = if (wake) {
                listOf(6 to 30, 7 to 0, 7 to 30, 8 to 0).map { LocalTime.of(it.first, it.second) }
            } else {
                listOf(21 to 30, 22 to 0, 22 to 30, 23 to 0).map { LocalTime.of(it.first, it.second) }
            },
            onTimeChange = { time = it },
            onSet = {
                if (wake) viewModel.setWake(time) else viewModel.setBed(time)
                dismiss()
            },
            error = if (time == (if (wake) state.bed else state.wake)) stringResource(R.string.time_same) else null
        )
    }
}
