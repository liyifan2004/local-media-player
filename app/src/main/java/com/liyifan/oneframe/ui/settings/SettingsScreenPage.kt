/*
[INPUT]: 依赖 Compose foundation 布局（Arrangement、Box、ExperimentalLayoutApi、FlowRow、PaddingValues、Spacer、fillMaxWidth、height）、foundation.lazy.LazyListScope、Material3（HorizontalDivider、MaterialTheme、Text）、ui.Modifier、ui.res.stringResource、ui.semantics（LiveRegionMode、liveRegion、semantics）与 R.string 的 settings_keep_screen_on_*、settings_background_playback_*、settings_auto_pip_*、settings_notification_* 资源；依赖 ui.components.AppSecondaryButton、ui.theme（AppSpacing、Spacing、appColors）与同包 SettingsScreenState、SettingsActions、SettingsPageFocus、settingsPageFocusTarget、SettingsPage、SettingsCard、SettingLabel、SwitchRow
[OUTPUT]: 导出 LazyListScope.settingsScreenItems 屏幕与后台页 Lazy 列表渲染函数
[POS]: ui/settings 的屏幕与后台页渲染层。渲染亮屏、后台播放、自动画中画三开关卡片与通知权限状态卡（状态行 FlowRow 换行、未授权时提供打开系统通知设置按钮）；仅首卡承接二级页焦点目标，回调经 SettingsActions 写回设置仓库。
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.liyifan.oneframe.R
import com.liyifan.oneframe.ui.components.AppSecondaryButton
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors

@OptIn(ExperimentalLayoutApi::class)
internal fun LazyListScope.settingsScreenItems(
    state: SettingsScreenState,
    actions: SettingsActions,
    focus: SettingsPageFocus,
) {
    val settings = state.settings
    item(key = "screen-card", contentType = "settings-group-card") {
        Box(
            modifier = Modifier.settingsPageFocusTarget(SettingsPage.SCREEN, focus),
        ) {
            SettingsCard(contentPadding = PaddingValues(horizontal = Spacing.s16, vertical = Spacing.s4)) {
                SwitchRow(
                    title = stringResource(R.string.settings_keep_screen_on_title),
                    subtitle = stringResource(R.string.settings_keep_screen_on_subtitle),
                    checked = settings.keepScreenOnVideo,
                    onCheckedChange = actions.onKeepScreenOnChange,
                )
                HorizontalDivider(color = appColors.borderSubtle)
                SwitchRow(
                    title = stringResource(R.string.settings_background_playback_title),
                    subtitle = stringResource(R.string.settings_background_playback_subtitle),
                    checked = settings.backgroundPlayback,
                    onCheckedChange = actions.onBackgroundPlaybackChange,
                )
                HorizontalDivider(color = appColors.borderSubtle)
                SwitchRow(
                    title = stringResource(R.string.settings_auto_pip_title),
                    subtitle = stringResource(R.string.settings_auto_pip_subtitle),
                    checked = settings.autoPipEnabled,
                    onCheckedChange = actions.onAutoPipEnabledChange,
                )
            }
        }
    }
    item(key = "notification-permission-card", contentType = "settings-notification-card") {
        SettingsCard {
            SettingLabel(
                title = stringResource(R.string.settings_notification_title),
                subtitle = stringResource(R.string.settings_notification_subtitle),
            )
            Spacer(Modifier.height(AppSpacing.sectionHeaderGap))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(AppSpacing.controlGap),
            ) {
                Text(
                    text = stringResource(
                        if (state.notificationsEnabled) {
                            R.string.settings_notification_enabled
                        } else {
                            R.string.settings_notification_disabled
                        },
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (state.notificationsEnabled) {
                        appColors.textSecondary
                    } else {
                        appColors.textTertiary
                    },
                    modifier = Modifier.semantics {
                        liveRegion = LiveRegionMode.Polite
                    },
                )
                if (!state.notificationsEnabled) {
                    AppSecondaryButton(
                        text = stringResource(R.string.settings_notification_open),
                        onClick = actions.onOpenNotificationSettings,
                    )
                }
            }
        }
    }
}
