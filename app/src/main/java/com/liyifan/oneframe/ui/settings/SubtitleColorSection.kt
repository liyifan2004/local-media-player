/*
[INPUT]: 依赖 Compose foundation 布局（Arrangement、FlowRow、Spacer、fillMaxWidth、height、heightIn）与 selection.selectableGroup；Material3（MaterialTheme）；runtime.Composable；语义 semantics/stateDescription；依赖 domain（SubtitleStylePolicy、SubtitleTextColor）、同包 SettingLabel、ui.components.ChoiceChip、ui.theme（AppSpacing）
[OUTPUT]: 导出 SubtitleColorSection（字幕文字颜色四档 ChoiceChip 选择区块）
[POS]: ui/settings 的字幕文字颜色选择控件。SettingsScreen 在字幕分组中调用；FlowRow 换行避免大字体与窄屏截断，selectableGroup 与 RadioButton 语义加 stateDescription，48dp 最小触达；不持有状态，选中经回调传出。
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
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.liyifan.oneframe.domain.SubtitleStylePolicy
import com.liyifan.oneframe.domain.SubtitleTextColor
import com.liyifan.oneframe.ui.components.ChoiceChip
import com.liyifan.oneframe.ui.theme.AppSpacing

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SubtitleColorSection(
    selectedColor: SubtitleTextColor,
    onColorSelect: (SubtitleTextColor) -> Unit,
) {
    SettingLabel(
        title = "字幕颜色",
        subtitle = "选择字幕文字颜色；黑底、半透明底与黑描边保持文字清晰可读",
    )
    Spacer(Modifier.height(AppSpacing.sectionHeaderGap))
    FlowRow(
        modifier = Modifier
            .fillMaxWidth()
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.controlGap),
        verticalArrangement = Arrangement.spacedBy(AppSpacing.controlGap),
    ) {
        SubtitleStylePolicy.TEXT_COLORS.forEach { textColor ->
            val selected = textColor == selectedColor
            ChoiceChip(
                text = SubtitleStylePolicy.displayLabel(textColor),
                selected = selected,
                onClick = { onColorSelect(textColor) },
                shape = MaterialTheme.shapes.small,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .semantics { stateDescription = if (selected) "已选中" else "未选中" },
            )
        }
    }
}
