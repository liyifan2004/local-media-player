/*
[INPUT]: 依赖 Compose foundation 布局（Arrangement、Box、FlowRow、Spacer、fillMaxWidth、height、ExperimentalLayoutApi）、foundation.lazy.LazyListScope、foundation.selection.selectableGroup、Material3.MaterialTheme、ui.Modifier、ui.res.stringResource、ui.semantics（contentDescription、semantics）与 R.string 的 settings_subtitle_*、settings_option_content_description_format 资源；依赖 domain（SubtitleBackground、SubtitleSize）、ui.components.ChoiceChip、ui.theme（AppSpacing、Spacing）与同包 SettingsScreenState、SettingsActions、SettingsPageFocus、settingsPageFocusTarget、SettingsPage、SettingsCard、SettingLabel、SubtitlePreviewSection、SubtitlePositionSection、SubtitleColorSection、subtitleSizeLabelRes、subtitleBackgroundLabelRes
[OUTPUT]: 导出 LazyListScope.settingsSubtitlesItems 字幕页 Lazy 列表渲染函数
[POS]: ui/settings 的字幕页渲染层。以实时预览卡开头，依次渲染字幕大小、垂直位置、背景与文字颜色选项组；每个可选项组经 selectableGroup 带区块描述并以 resource 模板拼装读屏选项描述，回调经 SettingsActions 写回设置仓库。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.liyifan.oneframe.R
import com.liyifan.oneframe.domain.SubtitleBackground
import com.liyifan.oneframe.domain.SubtitleSize
import com.liyifan.oneframe.ui.components.ChoiceChip
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.Spacing

@OptIn(ExperimentalLayoutApi::class)
internal fun LazyListScope.settingsSubtitlesItems(
    state: SettingsScreenState,
    actions: SettingsActions,
    focus: SettingsPageFocus,
) {
    val settings = state.settings
    item(key = "subtitle-card", contentType = "settings-options-card") {
        Box(
            modifier = Modifier.settingsPageFocusTarget(SettingsPage.SUBTITLES, focus),
        ) {
            SettingsCard {
                SubtitlePreviewSection(
                    size = settings.subtitleSize,
                    position = settings.subtitlePosition,
                    background = settings.subtitleBackground,
                    textColor = settings.subtitleTextColor,
                )
                Spacer(Modifier.height(Spacing.s12))
                val subtitleSizeTitle = stringResource(R.string.settings_subtitle_size_title)
                SettingLabel(
                    title = subtitleSizeTitle,
                    subtitle = stringResource(R.string.settings_subtitle_size_subtitle),
                )
                Spacer(Modifier.height(AppSpacing.sectionHeaderGap))
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .selectableGroup()
                        .semantics { contentDescription = subtitleSizeTitle },
                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.controlGap),
                    verticalArrangement = Arrangement.spacedBy(AppSpacing.controlGap),
                ) {
                    SubtitleSize.entries.forEach { size ->
                        val optionLabel = stringResource(subtitleSizeLabelRes(size))
                        val optionDescription = stringResource(
                            R.string.settings_option_content_description_format,
                            subtitleSizeTitle,
                            optionLabel,
                        )
                        ChoiceChip(
                            text = optionLabel,
                            selected = settings.subtitleSize == size,
                            onClick = { actions.onSubtitleSizeSelect(size) },
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.semantics {
                                contentDescription = optionDescription
                            },
                        )
                    }
                }
                Spacer(Modifier.height(Spacing.s12))
                SubtitlePositionSection(
                    selectedPosition = settings.subtitlePosition,
                    onPositionSelect = actions.onSubtitlePositionSelect,
                )
                Spacer(Modifier.height(Spacing.s12))
                val subtitleBackgroundTitle = stringResource(R.string.settings_subtitle_background_title)
                SettingLabel(
                    title = subtitleBackgroundTitle,
                    subtitle = stringResource(R.string.settings_subtitle_background_subtitle),
                )
                Spacer(Modifier.height(AppSpacing.sectionHeaderGap))
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .selectableGroup()
                        .semantics { contentDescription = subtitleBackgroundTitle },
                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.controlGap),
                    verticalArrangement = Arrangement.spacedBy(AppSpacing.controlGap),
                ) {
                    SubtitleBackground.entries.forEach { background ->
                        val optionLabel = stringResource(subtitleBackgroundLabelRes(background))
                        val optionDescription = stringResource(
                            R.string.settings_option_content_description_format,
                            subtitleBackgroundTitle,
                            optionLabel,
                        )
                        ChoiceChip(
                            text = optionLabel,
                            selected = settings.subtitleBackground == background,
                            onClick = { actions.onSubtitleBackgroundSelect(background) },
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.semantics {
                                contentDescription = optionDescription
                            },
                        )
                    }
                }
                Spacer(Modifier.height(Spacing.s12))
                SubtitleColorSection(
                    selectedColor = settings.subtitleTextColor,
                    onColorSelect = actions.onSubtitleTextColorSelect,
                )
            }
        }
    }
}
