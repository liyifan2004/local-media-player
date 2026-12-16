/*
[INPUT]: 依赖 Compose runtime、foundation.layout（Column、Spacer、height）、Material3.HorizontalDivider；依赖同包 SettingLabel、SwitchRow 与 ui.theme（Spacing、appColors）
[OUTPUT]: 导出 PlayerGestureSettingsSection（横向滑动调进度、双击快进/快退、长按临时倍速三个独立开关与触觉反馈开关区块）
[POS]: ui/settings 的播放手势与触觉开关控件。SettingsScreen 在播放与手势分组中调用；四个 SwitchRow（含触觉反馈「长按倍速、双击快进快退等操作时振动反馈」）实时经回调写回设置仓库，不持有状态；长按倍速档位选项保留在原设置卡中。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors

@Composable
internal fun PlayerGestureSettingsSection(
    horizontalSeekEnabled: Boolean,
    doubleTapSeekEnabled: Boolean,
    longPressSpeedEnabled: Boolean,
    hapticsEnabled: Boolean,
    onHorizontalSeekChange: (Boolean) -> Unit,
    onDoubleTapSeekChange: (Boolean) -> Unit,
    onLongPressSpeedChange: (Boolean) -> Unit,
    onHapticsChange: (Boolean) -> Unit,
) {
    Column {
        SettingLabel(
            title = "播放手势",
            subtitle = "关闭后对应手势在播放页不再触发，避免误触并满足无障碍偏好",
        )
        Spacer(Modifier.height(Spacing.s4))
        SwitchRow(
            title = "横向滑动调进度",
            subtitle = "在播放画面左右滑动跳转播放进度",
            checked = horizontalSeekEnabled,
            onCheckedChange = onHorizontalSeekChange,
        )
        HorizontalDivider(color = appColors.borderSubtle)
        SwitchRow(
            title = "双击快进 / 快退",
            subtitle = "双击画面左右两侧跳转进度，中间双击切换播放暂停",
            checked = doubleTapSeekEnabled,
            onCheckedChange = onDoubleTapSeekChange,
        )
        HorizontalDivider(color = appColors.borderSubtle)
        SwitchRow(
            title = "长按临时倍速",
            subtitle = "长按画面按设定倍速播放，松手恢复原速",
            checked = longPressSpeedEnabled,
            onCheckedChange = onLongPressSpeedChange,
        )
        HorizontalDivider(color = appColors.borderSubtle)
        SwitchRow(
            title = "触觉反馈",
            subtitle = "长按倍速、双击快进快退等操作时振动反馈",
            checked = hapticsEnabled,
            onCheckedChange = onHapticsChange,
        )
    }
}
