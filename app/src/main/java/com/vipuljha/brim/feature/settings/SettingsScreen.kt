package com.vipuljha.brim.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.vipuljha.brim.R
import com.vipuljha.brim.designsystem.components.BackHeader
import com.vipuljha.brim.designsystem.components.BrimText
import com.vipuljha.brim.designsystem.components.ChipOption
import com.vipuljha.brim.designsystem.components.GlassCard
import com.vipuljha.brim.designsystem.components.RowDivider
import com.vipuljha.brim.designsystem.components.RowGroup
import com.vipuljha.brim.designsystem.components.ScreenColumn
import com.vipuljha.brim.designsystem.components.ScreenTitle
import com.vipuljha.brim.designsystem.components.SectionHeader
import com.vipuljha.brim.designsystem.components.SegmentedControl
import com.vipuljha.brim.designsystem.components.SettingRow
import com.vipuljha.brim.designsystem.components.StatusText
import com.vipuljha.brim.designsystem.components.StatusTone
import com.vipuljha.brim.designsystem.components.SwitchRow
import com.vipuljha.brim.designsystem.icons.BrimIcons
import com.vipuljha.brim.designsystem.theme.BrimTheme
import com.vipuljha.brim.ui.amountText
import com.vipuljha.brim.ui.everyPhrase
import com.vipuljha.brim.ui.sharedTitle
import com.vipuljha.brim.ui.timeText
import com.vipuljha.brim.ui.volumeText

@Composable
fun SettingsScreen(state: SettingsUiState, onIntent: (SettingsIntent) -> Unit, modifier: Modifier = Modifier) {
    val colors = BrimTheme.colors
    ScreenColumn(modifier, spacing = 10.dp) {
        ScreenTitle(stringResource(R.string.settings_title), Modifier.padding(bottom = 6.dp))

        SectionHeader(stringResource(R.string.settings_section_reminders))
        RowGroup {
            SettingRow(
                title = stringResource(R.string.settings_reminders),
                subtitle = if (state.remindersOn) {
                    stringResource(
                        R.string.settings_reminders_on,
                        everyPhrase(state.intervalMinutes),
                        timeText(state.start),
                        timeText(state.end)
                    )
                } else {
                    stringResource(R.string.settings_reminders_off)
                },
                icon = BrimIcons.Bell,
                showChevron = true,
                onClick = { onIntent(SettingsIntent.OpenReminders) },
                titleModifier = Modifier.sharedTitle("reminders")
            )
            RowDivider()
            SettingRow(
                title = stringResource(R.string.settings_reliability),
                subtitle = stringResource(R.string.settings_reliability_body),
                icon = BrimIcons.Shield,
                showChevron = true,
                onClick = { onIntent(SettingsIntent.OpenReliability) },
                titleModifier = Modifier.sharedTitle("reliability"),
                trailing = {
                    if (state.reliabilityIssues == 0) {
                        StatusText(stringResource(R.string.settings_all_set), StatusTone.Good)
                    } else {
                        StatusText(
                            pluralStringResource(
                                R.plurals.settings_issues,
                                state.reliabilityIssues,
                                state.reliabilityIssues
                            ),
                            StatusTone.Warn
                        )
                    }
                }
            )
        }

        SectionHeader(stringResource(R.string.settings_section_goal), Modifier.padding(top = 10.dp))
        RowGroup {
            SettingRow(
                stringResource(
                    R.string.settings_goal
                ),
                value = volumeText(state.goalMl, state.ounces),
                onClick = {
                    onIntent(SettingsIntent.EditGoal)
                }
            )
            RowDivider()
            SettingRow(
                stringResource(R.string.settings_glass),
                subtitle = stringResource(R.string.settings_glass_body),
                value = volumeText(state.glassMl, state.ounces),
                onClick = { onIntent(SettingsIntent.EditGlass) }
            )
            RowDivider()
            SettingRow(
                stringResource(R.string.settings_quick),
                subtitle = stringResource(R.string.settings_quick_body),
                value = state.quickAmountsMl.map { amountText(it, state.ounces) }.joinToString(" · "),
                onClick = { onIntent(SettingsIntent.EditQuickAmounts) }
            )
            RowDivider()
            SettingRow(stringResource(R.string.settings_units), trailing = {
                SegmentedControl(
                    options = listOf(
                        ChipOption(false, stringResource(R.string.unit_ml)),
                        ChipOption(true, stringResource(R.string.unit_fl_oz))
                    ),
                    selected = state.ounces,
                    onSelect = { onIntent(SettingsIntent.SetOunces(it)) },
                    modifier = Modifier
                        .padding(start = 8.dp)
                        .fillMaxWidth(0.55f),
                    segmentHeight = 36.dp
                )
            })
        }

        SectionHeader(stringResource(R.string.settings_section_appearance), Modifier.padding(top = 10.dp))
        RowGroup {
            Column(Modifier.padding(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                BrimText(stringResource(R.string.settings_theme), BrimTheme.type.rowTitle)
                SegmentedControl(
                    options = listOf(
                        ChipOption(ThemeChoice.Automatic, stringResource(R.string.settings_theme_auto)),
                        ChipOption(ThemeChoice.Light, stringResource(R.string.settings_theme_light)),
                        ChipOption(ThemeChoice.Dark, stringResource(R.string.settings_theme_dark))
                    ),
                    selected = state.theme,
                    onSelect = { onIntent(SettingsIntent.SetTheme(it)) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
            RowDivider()
            SwitchRow(
                title = stringResource(R.string.settings_wallpaper),
                subtitle = stringResource(R.string.settings_wallpaper_body),
                checked = state.wallpaperColors,
                onCheckedChange = { onIntent(SettingsIntent.SetWallpaperColors(it)) }
            )
        }

        SectionHeader(stringResource(R.string.settings_section_data), Modifier.padding(top = 10.dp))
        RowGroup {
            SettingRow(
                stringResource(R.string.settings_backup),
                subtitle = when (state.backup) {
                    BackupStatus.Saved -> stringResource(R.string.settings_backup_saved)
                    BackupStatus.Failed -> stringResource(R.string.settings_backup_failed)
                    else -> stringResource(R.string.settings_backup_body)
                },
                icon = BrimIcons.Download,
                onClick = { onIntent(SettingsIntent.SaveBackup) }
            )
            RowDivider()
            SettingRow(
                stringResource(R.string.settings_restore),
                subtitle = stringResource(R.string.settings_restore_body),
                icon = BrimIcons.Upload,
                onClick = { onIntent(SettingsIntent.RestoreBackup) }
            )
            RowDivider()
            SettingRow(
                stringResource(R.string.settings_erase),
                icon = BrimIcons.Trash,
                titleColor = colors.danger,
                onClick = { onIntent(SettingsIntent.EraseAll) }
            )
        }

        SectionHeader(stringResource(R.string.settings_section_about), Modifier.padding(top = 10.dp))
        RowGroup {
            SettingRow(
                stringResource(R.string.settings_privacy),
                subtitle = stringResource(R.string.settings_privacy_body),
                icon = BrimIcons.Lock,
                showChevron = true,
                onClick = { onIntent(SettingsIntent.OpenPrivacy) }
            )
            RowDivider()
            SettingRow(stringResource(R.string.settings_licenses), showChevron = true, onClick = {
                onIntent(SettingsIntent.OpenLicenses)
            })
            if (state.showDesignLab) {
                RowDivider()
                SettingRow(
                    stringResource(R.string.settings_design_lab),
                    subtitle = stringResource(R.string.settings_design_lab_body),
                    showChevron = true,
                    onClick = { onIntent(SettingsIntent.OpenDesignLab) }
                )
            }
            RowDivider()
            SettingRow(stringResource(R.string.settings_version), value = state.version)
        }
    }
}

@Composable
fun PrivacyScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
    ScreenColumn(modifier) {
        BackHeader(stringResource(R.string.privacy_title), stringResource(R.string.action_back), onBack)
        GlassCard {
            BrimText(stringResource(R.string.privacy_body), BrimTheme.type.body)
        }
    }
}
