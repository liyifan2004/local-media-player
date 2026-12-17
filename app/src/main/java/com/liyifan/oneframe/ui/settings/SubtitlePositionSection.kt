/*
[INPUT]: 依赖 Compose foundation 布局（Arrangement、FlowRow、Spacer、fillMaxWidth、height、heightIn）与 selection.selectableGroup；Material3（MaterialTheme）；runtime.Composable；语义 semantics/stateDescription/contentDescription；ui.res.stringResource 与 R.string 的 settings_* 字符串资源；依赖 domain（SubtitlePosition、SubtitleStylePolicy）、同包 SettingLabel 与 subtitlePositionLabelRes、ui.components.ChoiceChip、ui.theme（AppSpacing）
[OUTPUT]: 导出 SubtitlePositionSection（字幕位置三档 ChoiceChip 选择区块）
[POS]: ui/settings 的字幕安全位置选择控件。SettingsScreen 在字幕分组中调用；FlowRow 换行避免大字体与窄屏截断，selectableGroup 与 RadioButton 语义加 stateDescription 与含区块名的 contentDescription，48dp 最小触达；标题、说明、位置标签与选中态描述经 stringResource 读取设置资源，不持有状态，选中经回调传出。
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
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.liyifan.oneframe.R
import com.liyifan.oneframe.domain.SubtitlePosition
import com.liyifan.oneframe.domain.SubtitleStylePolicy
import com.liyifan.oneframe.ui.components.ChoiceChip
import com.liyifan.oneframe.ui.theme.AppSpacing

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SubtitlePositionSection(
    selectedPosition: SubtitlePosition,
    onPositionSelect: (SubtitlePosition) -> Unit,
) {
    SettingLabel(
        title = stringResource(R.string.settings_subtitle_position_title),
        subtitle = stringResource(R.string.settings_subtitle_position_subtitle),
    )
    val sectionTitle = stringResource(R.string.settings_subtitle_position_title)
    val selectedDescription = stringResource(R.string.settings_state_selected)
    val unselectedDescription = stringResource(R.string.settings_state_unselected)
    Spacer(Modifier.height(AppSpacing.sectionHeaderGap))
    FlowRow(
        modifier = Modifier
            .fillMaxWidth()
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.controlGap),
        verticalArrangement = Arrangement.spacedBy(AppSpacing.controlGap),
    ) {
        SubtitleStylePolicy.POSITIONS.forEach { position ->
            val selected = position == selectedPosition
            val optionLabel = stringResource(subtitlePositionLabelRes(position))
            ChoiceChip(
                text = optionLabel,
                selected = selected,
                onClick = { onPositionSelect(position) },
                shape = MaterialTheme.shapes.small,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .semantics {
                        contentDescription = "$sectionTitle：$optionLabel"
                        stateDescription = if (selected) selectedDescription else unselectedDescription
                    },
            )
        }
    }
}
