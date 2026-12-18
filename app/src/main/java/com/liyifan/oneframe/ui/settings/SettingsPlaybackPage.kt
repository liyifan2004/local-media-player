/*
[INPUT]: 依赖 Compose foundation 布局（Arrangement、Box、BoxWithConstraints、Column、Row、Spacer、PaddingValues、fillMaxWidth、height）、foundation.lazy.LazyListScope、foundation.selection.selectableGroup、Material3（HorizontalDivider、MaterialTheme）、ui.Modifier、ui.platform.LocalDensity、ui.res.stringResource、ui.semantics（contentDescription、semantics）与 R.string 的 settings_speed_scope_*、settings_option_content_description_format、settings_auto_play_next_*、settings_persistent_chrome_* 资源；依赖 domain.SpeedApplyScope、ui.player.shouldStackSpeedScopeChips、ui.theme（AppSpacing、Spacing、appColors）与同包 SettingsScreenState、SettingsActions、SettingsPageFocus、settingsPageFocusTarget、SettingsPage、SettingsCard、SettingLabel、SwitchRow、ChoiceChip、PlayerOrientationSection
[OUTPUT]: 导出 LazyListScope.settingsPlaybackItems 播放页 Lazy 列表渲染函数
[POS]: ui/settings 的播放页渲染层。按屏幕方向（仅 orientationApplicable 时）、倍速生效范围与自动下一集/常驻标题开关卡顺序声明 Lazy item；方向项与倍速卡按显示条件承接二级页焦点目标，回调经 SettingsActions 写回设置仓库。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.liyifan.oneframe.R
import com.liyifan.oneframe.domain.SpeedApplyScope
import com.liyifan.oneframe.ui.components.ChoiceChip
import com.liyifan.oneframe.ui.player.shouldStackSpeedScopeChips
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors

internal fun LazyListScope.settingsPlaybackItems(
    state: SettingsScreenState,
    actions: SettingsActions,
    focus: SettingsPageFocus,
    orientationApplicable: Boolean,
) {
    val settings = state.settings
    if (orientationApplicable) {
        item(key = "player-orientation", contentType = "settings-options-card") {
            Box(
                modifier = Modifier.settingsPageFocusTarget(SettingsPage.PLAYBACK, focus),
            ) {
                SettingsCard {
                    PlayerOrientationSection(
                        selectedOption = settings.playerOrientation,
                        onOrientationSelect = actions.onPlayerOrientationSelect,
                    )
                }
            }
        }
    }
    item(key = "speed-scope-card", contentType = "settings-options-card") {
        Box(
            modifier = if (orientationApplicable) {
                Modifier.fillMaxWidth()
            } else {
                Modifier.settingsPageFocusTarget(SettingsPage.PLAYBACK, focus)
            },
        ) {
            SettingsCard {
                val speedScopeTitle = stringResource(R.string.settings_speed_scope_title)
                val speedScopeOptionSubtitle = stringResource(
                    if (settings.speedScope == SpeedApplyScope.CURRENT_MEDIA) {
                        R.string.settings_speed_scope_current_subtitle
                    } else {
                        R.string.settings_speed_scope_global_subtitle
                    },
                )
                SettingLabel(
                    title = speedScopeTitle,
                    subtitle = speedScopeOptionSubtitle,
                )
                Spacer(Modifier.height(AppSpacing.sectionHeaderGap))
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .selectableGroup()
                        .semantics { contentDescription = speedScopeTitle },
                ) {
                    val stackScopeChips = shouldStackSpeedScopeChips(
                        availableWidthDp = maxWidth.value,
                        fontScale = LocalDensity.current.fontScale,
                    )
                    val options = listOf(
                        SpeedApplyScope.CURRENT_MEDIA to R.string.settings_speed_scope_current,
                        SpeedApplyScope.REMEMBER_GLOBALLY to R.string.settings_speed_scope_global,
                    )
                    if (stackScopeChips) {
                        Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.controlGap)) {
                            options.forEach { (scope, labelRes) ->
                                val optionLabel = stringResource(labelRes)
                                val optionDescription = stringResource(
                                    R.string.settings_option_content_description_format,
                                    speedScopeTitle,
                                    optionLabel,
                                )
                                ChoiceChip(
                                    text = optionLabel,
                                    selected = settings.speedScope == scope,
                                    onClick = { actions.onSpeedScopeSelect(scope) },
                                    shape = MaterialTheme.shapes.small,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .semantics { contentDescription = optionDescription },
                                )
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(AppSpacing.controlGap),
                        ) {
                            options.forEach { (scope, labelRes) ->
                                val optionLabel = stringResource(labelRes)
                                val optionDescription = stringResource(
                                    R.string.settings_option_content_description_format,
                                    speedScopeTitle,
                                    optionLabel,
                                )
                                ChoiceChip(
                                    text = optionLabel,
                                    selected = settings.speedScope == scope,
                                    onClick = { actions.onSpeedScopeSelect(scope) },
                                    shape = MaterialTheme.shapes.small,
                                    modifier = Modifier
                                        .weight(1f)
                                        .semantics { contentDescription = optionDescription },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
    item(key = "playback-switches-card", contentType = "settings-switch-card") {
        SettingsCard(contentPadding = PaddingValues(horizontal = Spacing.s16, vertical = Spacing.s4)) {
            SwitchRow(
                title = stringResource(R.string.settings_auto_play_next_title),
                subtitle = stringResource(R.string.settings_auto_play_next_subtitle),
                checked = settings.autoPlayNext,
                onCheckedChange = actions.onAutoPlayNextChange,
            )
            HorizontalDivider(color = appColors.borderSubtle)
            SwitchRow(
                title = stringResource(R.string.settings_persistent_chrome_title),
                subtitle = stringResource(R.string.settings_persistent_chrome_subtitle),
                checked = settings.persistentPlayerChrome,
                onCheckedChange = actions.onPersistentPlayerChromeChange,
            )
        }
    }
}
