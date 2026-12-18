/*
[INPUT]: 依赖 Compose foundation 布局（Arrangement、FlowRow、Spacer、fillMaxWidth、height、heightIn）与 selection.selectableGroup；Material3（MaterialTheme）；runtime.Composable；语义 semantics/contentDescription；ui.res.stringResource 与 R.string 的 settings_* 字符串资源；依赖 domain（SubtitlePosition、SubtitleStylePolicy）、同包 SettingLabel 与 subtitlePositionLabelRes、ui.components.ChoiceChip、ui.theme（AppSpacing）
[OUTPUT]: 导出 SubtitlePositionSection（字幕位置三档 ChoiceChip 选择区块）
[POS]: ui/settings 的字幕安全位置选择控件。SettingsSubtitlesPage 在字幕分组中调用；FlowRow 换行避免大字体与窄屏截断，selectableGroup 带区块描述语义与 RadioButton 内置选中语义，内容描述经 settings_option_content_description_format 中英资源模板拼接区块名与选项名且不重复设置 stateDescription，48dp 最小触达；标题、说明、位置标签经 stringResource 读取设置资源，不持有状态，选中经回调传出。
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
import com.liyifan.oneframe.domain.SubtitlePosition
import com.liyifan.oneframe.domain.SubtitleStylePolicy
import com.liyifan.oneframe.ui.components.ChoiceChip
import com.liyifan.oneframe.ui.theme.AppComponentTokens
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
    Spacer(Modifier.height(AppSpacing.sectionHeaderGap))
    FlowRow(
        modifier = Modifier
            .fillMaxWidth()
            .selectableGroup()
            .semantics { contentDescription = sectionTitle },
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.controlGap),
        verticalArrangement = Arrangement.spacedBy(AppSpacing.controlGap),
    ) {
        SubtitleStylePolicy.POSITIONS.forEach { position ->
            val optionLabel = stringResource(subtitlePositionLabelRes(position))
            val optionDescription = stringResource(
                R.string.settings_option_content_description_format,
                sectionTitle,
                optionLabel,
            )
            ChoiceChip(
                text = optionLabel,
                selected = position == selectedPosition,
                onClick = { onPositionSelect(position) },
                shape = MaterialTheme.shapes.small,
                modifier = Modifier
                    .heightIn(min = AppComponentTokens.TouchTarget)
                    .semantics {
                        contentDescription = optionDescription
                    },
            )
        }
    }
}
