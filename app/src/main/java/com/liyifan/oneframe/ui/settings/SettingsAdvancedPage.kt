/*
[INPUT]: 依赖 Compose foundation 布局（Arrangement、Box、ExperimentalLayoutApi、FlowRow、PaddingValues、Spacer、fillMaxWidth、height）、foundation.lazy.LazyListScope、foundation.selection.selectableGroup、Material3（HorizontalDivider、MaterialTheme）、ui.Modifier、ui.focus.focusRequester、ui.res.stringResource、ui.semantics（contentDescription、semantics）与 R.string 的 settings_language_group_*、settings_app_language_*、settings_preferred_*、settings_resume_rewind_*、settings_off、settings_seconds_format、settings_ab_repeat_*、settings_incognito_*、settings_offline_mode_* 资源；依赖 domain.SettingsCodec、ui.components.ChoiceChip、ui.theme（AppSpacing、Spacing、appColors）与同包 SettingsScreenState、SettingsActions、SettingsPageFocus、settingsPageFocusTarget、SettingsPage、SettingsCard、SettingsGroupHeading、AppLanguageSection、LanguagePreferenceSection、SettingLabel、LongPressInfoRow、SwitchRow、SettingsResetSection
[OUTPUT]: 导出 LazyListScope.settingsAdvancedItems 高级设置页 Lazy 列表渲染函数
[POS]: ui/settings 的高级设置页渲染层。渲染界面语言与媒体轨道语言分组卡、续播回退与长按倍速卡、A-B 循环/无痕/仅离线开关卡与恢复默认设置卡；恢复按钮接 focus 的重置触发 FocusRequester，回调经 SettingsActions 与 resetControls 写回。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.liyifan.oneframe.R
import com.liyifan.oneframe.domain.SettingsCodec
import com.liyifan.oneframe.ui.components.ChoiceChip
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors

@OptIn(ExperimentalLayoutApi::class)
internal fun LazyListScope.settingsAdvancedItems(
    state: SettingsScreenState,
    actions: SettingsActions,
    focus: SettingsPageFocus,
) {
    val settings = state.settings
    item(key = "language-card", contentType = "settings-options-card") {
        Box(
            modifier = Modifier.settingsPageFocusTarget(SettingsPage.ADVANCED, focus),
        ) {
            SettingsCard {
                SettingsGroupHeading(
                    title = stringResource(R.string.settings_language_group_interface),
                )
                Spacer(Modifier.height(AppSpacing.tightGap))
                AppLanguageSection(
                    title = stringResource(R.string.settings_app_language_title),
                    subtitle = stringResource(R.string.settings_app_language_subtitle),
                    selectedLanguage = settings.appLanguage,
                    onSelect = actions.onAppLanguageSelect,
                )
                Spacer(Modifier.height(Spacing.s12))
                HorizontalDivider(color = appColors.borderSubtle)
                Spacer(Modifier.height(Spacing.s12))
                SettingsGroupHeading(
                    title = stringResource(R.string.settings_language_group_media),
                )
                Spacer(Modifier.height(AppSpacing.tightGap))
                LanguagePreferenceSection(
                    title = stringResource(R.string.settings_preferred_audio_title),
                    subtitle = stringResource(R.string.settings_preferred_audio_subtitle),
                    selectedCode = settings.preferredAudioLanguage,
                    onSelect = actions.onPreferredAudioLanguageSelect,
                )
                Spacer(Modifier.height(Spacing.s12))
                HorizontalDivider(color = appColors.borderSubtle)
                Spacer(Modifier.height(Spacing.s12))
                LanguagePreferenceSection(
                    title = stringResource(R.string.settings_preferred_subtitle_title),
                    subtitle = stringResource(R.string.settings_preferred_subtitle_subtitle),
                    selectedCode = settings.preferredSubtitleLanguage,
                    onSelect = actions.onPreferredSubtitleLanguageSelect,
                )
            }
        }
    }
    item(key = "advanced-playback-card", contentType = "settings-options-card") {
        SettingsCard {
            val resumeRewindTitle = stringResource(R.string.settings_resume_rewind_title)
            SettingLabel(
                title = resumeRewindTitle,
                subtitle = stringResource(R.string.settings_resume_rewind_subtitle),
            )
            Spacer(Modifier.height(AppSpacing.sectionHeaderGap))
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .selectableGroup()
                    .semantics { contentDescription = resumeRewindTitle },
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.controlGap),
                verticalArrangement = Arrangement.spacedBy(AppSpacing.controlGap),
            ) {
                SettingsCodec.RESUME_REWIND_OPTIONS.forEach { seconds ->
                    ChoiceChip(
                        text = if (seconds == 0) stringResource(R.string.settings_off) else stringResource(R.string.settings_seconds_format, seconds),
                        selected = settings.resumeRewindSeconds == seconds,
                        onClick = { actions.onResumeRewindSecondsSelect(seconds) },
                        shape = MaterialTheme.shapes.small,
                    )
                }
            }
            Spacer(Modifier.height(Spacing.s12))
            HorizontalDivider(color = appColors.borderSubtle)
            Spacer(Modifier.height(Spacing.s12))
            LongPressInfoRow(
                longPressSpeed = settings.longPressSpeed,
                onLongPressSpeedChange = actions.onLongPressSpeedChange,
            )
        }
    }
    item(key = "advanced-privacy-card", contentType = "settings-group-card") {
        SettingsCard(contentPadding = PaddingValues(horizontal = Spacing.s16, vertical = Spacing.s4)) {
            SwitchRow(
                title = stringResource(R.string.settings_ab_repeat_title),
                subtitle = stringResource(R.string.settings_ab_repeat_subtitle),
                checked = settings.abRepeatEnabled,
                onCheckedChange = actions.onAbRepeatEnabledChange,
            )
            HorizontalDivider(color = appColors.borderSubtle)
            SwitchRow(
                title = stringResource(R.string.settings_incognito_title),
                subtitle = stringResource(R.string.settings_incognito_subtitle),
                checked = settings.incognitoPlayback,
                onCheckedChange = actions.onIncognitoPlaybackChange,
            )
            HorizontalDivider(color = appColors.borderSubtle)
            SwitchRow(
                title = stringResource(R.string.settings_offline_mode_title),
                subtitle = stringResource(R.string.settings_offline_mode_subtitle),
                checked = settings.offlineMode,
                onCheckedChange = actions.onOfflineModeChange,
            )
        }
    }
    item(key = "reset-card", contentType = "settings-card") {
        SettingsCard {
            SettingsResetSection(
                state = state.resetControls.state,
                onRequestReset = state.resetControls.onRequestReset,
                triggerModifier = Modifier.focusRequester(focus.resetTriggerRequester),
            )
        }
    }
}
