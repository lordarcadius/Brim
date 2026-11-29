package com.vipuljha.brim.feature.settings

import android.app.Activity
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vipuljha.brim.BuildConfig
import com.vipuljha.brim.R
import com.vipuljha.brim.designsystem.components.BrimModalSheet
import com.vipuljha.brim.designsystem.components.BrimText
import com.vipuljha.brim.designsystem.components.BrimTextButton
import com.vipuljha.brim.designsystem.components.ChipGroup
import com.vipuljha.brim.designsystem.components.ChipOption
import com.vipuljha.brim.designsystem.components.PrimaryButton
import com.vipuljha.brim.designsystem.components.SelectChip
import com.vipuljha.brim.designsystem.components.Stepper
import com.vipuljha.brim.designsystem.rememberHaptics
import com.vipuljha.brim.designsystem.theme.BrimTheme
import com.vipuljha.brim.ui.LocalDesignLab
import com.vipuljha.brim.ui.SystemSettings
import com.vipuljha.brim.ui.TimePickerContent
import com.vipuljha.brim.ui.VolumeStepper
import com.vipuljha.brim.ui.amountText
import com.vipuljha.brim.ui.mvi.CollectEffects
import com.vipuljha.brim.ui.mvi.OnResume
import com.vipuljha.brim.ui.rememberNotificationPermission
import com.vipuljha.brim.ui.rememberPermissionReturn
import com.vipuljha.brim.ui.tabViewModel
import com.vipuljha.brim.ui.unitLabel
import com.vipuljha.brim.ui.volumeText
import java.time.LocalTime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class SettingsSheet { Goal, Glass, Quick, Erase, Restore, Licenses }

@Composable
fun SettingsRoute(
    onOpenReminders: () -> Unit,
    onOpenReliability: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenDesignLab: () -> Unit,
    viewModel: SettingsViewModel = tabViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var sheet by rememberSaveable { mutableStateOf<SettingsSheet?>(null) }
    val haptics = rememberHaptics()
    val backupFile =
        rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
            if (uri != null) {
                viewModel.saveBackup { json ->
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray()) }
                            ?: error("No file")
                    }
                }
            }
        }
    val restoreFile = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                val json =
                    withContext(Dispatchers.IO) {
                        runCatching {
                            context.contentResolver.openInputStream(uri)?.use { it.reader().readText() }
                        }.getOrNull()
                    }
                if (json == null) {
                    haptics.reject()
                    Toast.makeText(context, R.string.settings_restore_invalid, Toast.LENGTH_LONG).show()
                } else {
                    viewModel.restore(json) { ok ->
                        if (ok) haptics.confirm() else haptics.reject()
                        Toast.makeText(
                            context,
                            if (ok) R.string.settings_restored else R.string.settings_restore_invalid,
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            }
        }
    }
    OnResume { viewModel.refreshDevice() }
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            SettingsEffect.OpenReminders -> onOpenReminders()
            SettingsEffect.OpenReliability -> onOpenReliability()
            SettingsEffect.OpenPrivacy -> onOpenPrivacy()
            SettingsEffect.OpenDesignLab -> onOpenDesignLab()
            SettingsEffect.OpenLicenses -> sheet = SettingsSheet.Licenses
            SettingsEffect.EditGoal -> sheet = SettingsSheet.Goal
            SettingsEffect.EditGlass -> sheet = SettingsSheet.Glass
            SettingsEffect.EditQuickAmounts -> sheet = SettingsSheet.Quick
            SettingsEffect.ConfirmErase -> sheet = SettingsSheet.Erase
            SettingsEffect.PickBackupFile -> backupFile.launch("brim-backup.json")
            SettingsEffect.PickRestoreFile -> sheet = SettingsSheet.Restore
        }
    }
    val current = state ?: return Box(Modifier.fillMaxSize())
    SettingsScreen(
        current.copy(version = BuildConfig.VERSION_NAME, showDesignLab = LocalDesignLab.current != null),
        viewModel::onIntent
    )

    val close = stringResource(R.string.action_close)
    when (sheet) {
        SettingsSheet.Goal -> BrimModalSheet({
            sheet = null
        }, stringResource(R.string.settings_goal), close) { dismiss ->
            var goal by rememberSaveable { mutableIntStateOf(current.goalMl) }
            VolumeStepper(
                ml = goal,
                ounces = current.ounces,
                onChange = { goal = it },
                mlStep = 250,
                ozStep = 8,
                minMl = 500,
                maxMl = 6000,
                lessLabel = R.string.onb_goal_less,
                moreLabel = R.string.onb_goal_more
            )
            PrimaryButton(stringResource(R.string.action_save), {
                viewModel.setGoal(goal)
                dismiss()
            }, Modifier.fillMaxWidth())
        }

        SettingsSheet.Glass -> BrimModalSheet(
            {
                sheet = null
            },
            stringResource(
                R.string.settings_glass
            ),
            close,
            subtitle = stringResource(R.string.settings_glass_body)
        ) { dismiss ->
            ChipGroup(
                options = listOf(150, 200, 250, 330, 400, 500).map { ChipOption(it, volumeText(it, current.ounces)) },
                selected = current.glassMl,
                onSelect = {
                    viewModel.setGlass(it)
                    dismiss()
                },
                columns = 3,
                height = 44.dp
            )
        }

        SettingsSheet.Quick -> BrimModalSheet(
            {
                sheet = null
            },
            stringResource(
                R.string.settings_quick
            ),
            close,
            subtitle = stringResource(R.string.settings_quick_pick)
        ) { dismiss ->
            var picked by rememberSaveable(stateSaver = listSaver({ it.toList() }, { it.toSet() })) {
                mutableStateOf(current.quickAmountsMl.toSet())
            }
            // The usual glass has its own Log button, so it isn't offered here.
            val options = listOf(100, 150, 200, 250, 330, 400, 500, 750).filter { it != current.glassMl }
            options.chunked(4).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { ml ->
                        SelectChip(
                            label = amountText(ml, current.ounces),
                            selected = ml in picked,
                            onClick = {
                                picked =
                                    if (ml in picked) {
                                        picked - ml
                                    } else if (picked.size < 3) {
                                        picked + ml
                                    } else {
                                        picked
                                    }
                            },
                            modifier = Modifier.weight(1f),
                            height = 44.dp
                        )
                    }
                }
            }
            PrimaryButton(stringResource(R.string.action_save), {
                viewModel.setQuickAmounts(picked.toList())
                dismiss()
            }, Modifier.fillMaxWidth(), enabled = picked.size == 3)
        }

        SettingsSheet.Erase -> BrimModalSheet({
            sheet = null
        }, stringResource(R.string.settings_erase_title), close) { dismiss ->
            BrimText(stringResource(R.string.settings_erase_body), BrimTheme.type.body, color = BrimTheme.colors.ink2)
            PrimaryButton(stringResource(R.string.settings_erase_confirm), {
                haptics.confirm()
                viewModel.eraseAll()
                dismiss()
            }, Modifier.fillMaxWidth())
            BrimTextButton(
                stringResource(R.string.action_cancel),
                dismiss,
                Modifier.fillMaxWidth(),
                color = BrimTheme.colors.ink2
            )
        }

        SettingsSheet.Restore -> BrimModalSheet({
            sheet = null
        }, stringResource(R.string.settings_restore_title), close) { dismiss ->
            BrimText(
                stringResource(R.string.settings_restore_confirm_body),
                BrimTheme.type.body,
                color = BrimTheme.colors.ink2
            )
            PrimaryButton(stringResource(R.string.settings_restore_choose), {
                dismiss()
                restoreFile.launch(arrayOf("application/json", "text/plain", "application/octet-stream"))
            }, Modifier.fillMaxWidth())
            BrimTextButton(
                stringResource(R.string.action_cancel),
                dismiss,
                Modifier.fillMaxWidth(),
                color = BrimTheme.colors.ink2
            )
        }

        SettingsSheet.Licenses -> BrimModalSheet({
            sheet = null
        }, stringResource(R.string.settings_licenses_title), close) { _ ->
            val text = remember { context.assets.open("licenses/inter_ofl.txt").bufferedReader().use { it.readText() } }
            BrimText(stringResource(R.string.settings_licenses_inter), BrimTheme.type.heading)
            BrimText(text, BrimTheme.type.callout, color = BrimTheme.colors.ink2)
        }

        null -> Unit
    }
}

@Composable
fun RemindersRoute(
    onBack: () -> Unit,
    onOpenStyle: () -> Unit,
    onOpenReliability: () -> Unit,
    viewModel: RemindersViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var pickTime by rememberSaveable { mutableStateOf<Pair<Boolean, LocalTime>?>(null) }
    var custom by rememberSaveable { mutableStateOf<Int?>(null) }
    var pause by rememberSaveable { mutableStateOf(false) }
    val soundPicker = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            @Suppress("DEPRECATION")
            val uri = result.data?.getParcelableExtra<Uri>(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
            viewModel.setSound(uri?.toString())
        }
    }
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            RemindersEffect.Back -> onBack()

            RemindersEffect.OpenStyle -> onOpenStyle()

            RemindersEffect.OpenReliability -> onOpenReliability()

            RemindersEffect.ShowPause -> pause = true

            is RemindersEffect.PickTime -> pickTime = effect.start to effect.current

            is RemindersEffect.CustomInterval -> custom = effect.current

            is RemindersEffect.PickSound -> soundPicker.launch(
                Intent(RingtoneManager.ACTION_RINGTONE_PICKER)
                    .putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALARM)
                    .putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
                    .putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
                    .putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, effect.currentUri?.toUri())
            )
        }
    }
    val current = state ?: return Box(Modifier.fillMaxSize())
    // Show the sound's name rather than its address; fall back to "Default" if it can't be read.
    val soundName = remember(current.alarmSoundName) {
        current.alarmSoundName?.let { uri ->
            runCatching { RingtoneManager.getRingtone(context, uri.toUri())?.getTitle(context) }.getOrNull()
        }
    }
    RemindersScreen(current.copy(alarmSoundName = soundName), viewModel::onIntent)

    val close = stringResource(R.string.action_close)
    pickTime?.let { (start, initial) ->
        var time by rememberSaveable(start) { mutableStateOf(initial) }
        BrimModalSheet({
            pickTime = null
        }, stringResource(if (start) R.string.wake_time_title else R.string.bed_time_title), close) { dismiss ->
            val other = if (start) current.end else current.start
            TimePickerContent(
                time,
                emptyList(),
                { time = it },
                {
                    viewModel.setTime(start, time)
                    dismiss()
                },
                error = if (time == other) stringResource(R.string.time_same) else null
            )
        }
    }
    custom?.let { initial ->
        BrimModalSheet({ custom = null }, stringResource(R.string.rem_custom_title), close) { dismiss ->
            var minutes by rememberSaveable { mutableIntStateOf(initial) }
            Stepper(
                value = minutes,
                valueText = minutes.toString(),
                unit = stringResource(R.string.unit_min),
                onValueChange = { minutes = it },
                step = 15,
                min = 15,
                max = 240,
                decreaseLabel = stringResource(R.string.amount_less, "15"),
                increaseLabel = stringResource(R.string.amount_more, "15")
            )
            PrimaryButton(stringResource(R.string.action_save), {
                viewModel.setInterval(minutes)
                dismiss()
            }, Modifier.fillMaxWidth())
        }
    }
    if (pause) {
        BrimModalSheet({
            pause = false
        }, stringResource(R.string.pause_title), close, subtitle = stringResource(R.string.pause_body)) { dismiss ->
            PauseContent(remember { viewModel.pauseChoices() }, {
                viewModel.pause(it)
                dismiss()
            }, dismiss, dismiss)
        }
    }
}

@Composable
fun ReminderStyleRoute(onBack: () -> Unit, viewModel: ReminderStyleViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var explain by rememberSaveable { mutableStateOf(false) }
    OnResume { viewModel.refreshDevice() }
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            StyleEffect.Back -> onBack()
            StyleEffect.ExplainFullScreen -> explain = true
        }
    }
    val current = state ?: return Box(Modifier.fillMaxSize())
    ReminderStyleScreen(current, viewModel::onIntent)
    if (explain) {
        BrimModalSheet({
            explain = false
        }, stringResource(R.string.style_permission_title), stringResource(R.string.action_close)) { dismiss ->
            BrimText(stringResource(R.string.style_permission_body), BrimTheme.type.body, color = BrimTheme.colors.ink2)
            PrimaryButton(stringResource(R.string.action_continue), {
                SystemSettings.fullScreenAlerts(context)
                dismiss()
            }, Modifier.fillMaxWidth())
        }
    }
}

@Composable
fun ReliabilityRoute(onBack: () -> Unit, viewModel: ReliabilityViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val permissionReturn = rememberPermissionReturn(-(state?.problems?.size ?: 0))
    val notifications = rememberNotificationPermission { viewModel.refreshDevice() }
    OnResume { viewModel.refreshDevice() }
    CollectEffects(viewModel.effects) { effect ->
        when (effect) {
            ReliabilityEffect.Back -> onBack()

            is ReliabilityEffect.Open -> {
                permissionReturn()
                when (effect.item) {
                    ReliabilityItem.Battery -> SystemSettings.battery(context)
                    ReliabilityItem.Notifications -> notifications.request()
                    ReliabilityItem.Channels -> SystemSettings.notifications(context)
                    ReliabilityItem.ExactAlarms -> SystemSettings.exactAlarms(context)
                    ReliabilityItem.FullScreen -> SystemSettings.fullScreenAlerts(context)
                }
            }
        }
    }
    val current = state ?: return Box(Modifier.fillMaxSize())
    ReliabilityScreen(current, viewModel::onIntent)
}
