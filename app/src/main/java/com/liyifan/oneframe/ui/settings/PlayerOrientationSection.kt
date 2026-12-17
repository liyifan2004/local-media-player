/*
[INPUT]: 依赖 Compose foundation 布局（Arrangement、FlowRow、Spacer、fillMaxWidth、height、heightIn）与 selection.selectableGroup；Material3（MaterialTheme）；runtime.Composable；ui.res.stringResource 与 R.string 的 settings_* 字符串资源；依赖 domain（PlayerOrientationOption、PlayerOrientationPolicy、ScreenLayoutPolicy、ScreenWidthClass）、同包 SettingLabel 与 playerOrientationLabelRes、ui.components.ChoiceChip、ui.theme（AppSpacing）
[OUTPUT]: 导出 isPlayerOrientationApplicable 纯规则与 PlayerOrientationSection（播放器屏幕方向三档 ChoiceChip 选择区块）
[POS]: ui/settings 的播放器屏幕方向选择控件。SettingsScreen 仅在 isPlayerOrientationApplicable 为真时调用；FlowRow 换行避免大字体截断，selectableGroup 带区块描述语义与 RadioButton 内置选中语义，不重复设置 stateDescription，48dp 最小触达；标题、说明与选项标签经 stringResource 读取设置资源，不持有状态，选中经回调传出。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.liyifan.oneframe.R
import com.liyifan.oneframe.domain.PlayerOrientationOption
import com.liyifan.oneframe.domain.PlayerOrientationPolicy
import com.liyifan.oneframe.domain.ScreenLayoutPolicy
import com.liyifan.oneframe.domain.ScreenWidthClass
import com.liyifan.oneframe.ui.components.ChoiceChip
import com.liyifan.oneframe.ui.theme.AppSpacing

/** 播放器屏幕方向设置是否生效：仅非 TV、非多窗口且最短边属紧凑手机（与 PlayerOrientationEffects 判定一致）。 */
internal fun isPlayerOrientationApplicable(
    televisionDevice: Boolean,
    windowWidthDp: Float,
    windowHeightDp: Float,
    inMultiWindow: Boolean = false,
): Boolean {
    if (televisionDevice || inMultiWindow) return false
    return ScreenLayoutPolicy.widthClass(minOf(windowWidthDp, windowHeightDp)) == ScreenWidthClass.COMPACT
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PlayerOrientationSection(
    selectedOption: PlayerOrientationOption,
    onOrientationSelect: (PlayerOrientationOption) -> Unit,
) {
    val sectionTitle = stringResource(R.string.settings_player_orientation_title)
    SettingLabel(
        title = sectionTitle,
        subtitle = stringResource(R.string.settings_player_orientation_subtitle),
    )
    Spacer(Modifier.height(AppSpacing.sectionHeaderGap))
    FlowRow(
        modifier = Modifier
            .fillMaxWidth()
            .selectableGroup()
            .semantics { contentDescription = sectionTitle },
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.controlGap),
        verticalArrangement = Arrangement.spacedBy(AppSpacing.controlGap),
    ) {
        PlayerOrientationPolicy.options.forEach { option ->
            ChoiceChip(
                text = stringResource(playerOrientationLabelRes(option)),
                selected = option == selectedOption,
                onClick = { onOrientationSelect(option) },
                shape = MaterialTheme.shapes.small,
            )
        }
    }
}
