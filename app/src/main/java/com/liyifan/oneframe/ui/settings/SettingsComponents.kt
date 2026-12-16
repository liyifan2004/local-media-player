/*
[INPUT]: 依赖 Compose foundation（BorderStroke、background、border、clickable、布局、FlowRow、selectable/toggleable/selectableGroup）、Material3（HorizontalDivider、Icon、MaterialTheme、Surface、Switch、Text）、图标（Check、ChevronRight、FastForward、Sell）、语义（LiveRegionMode、Role、liveRegion）；依赖 domain（AppThemeId、FontScalePolicy、PlaybackSpeedPolicy、PlaybackTrackPolicy、SettingsCodec）、ui.components（AppSecondaryButton、ChoiceChip）与 ui.theme（AppColors、AppSpacing、Spacing、appColors、toPalette）
[OUTPUT]: 导出 SettingsCard、SettingLabel、SwitchRow、LongPressInfoRow、LanguagePreferenceSection、FontScaleSection（FlowRow 四档字体 ChoiceChip）、ThemeGrid、ThemeCard、ThemeMiniPreview、AboutEntryRow、TagsEntryRow 与 BackupSection 可复用控件
[POS]: ui/settings 的设置页控件层。SettingsScreen 通过本文件组合主题网格、字体大小选择、开关行、分段芯片行与备份区块；字体四档经 FlowRow 换行避免大字体截断，ChoiceChip 保持 selectable RadioButton 语义与 48dp 最小触达；本文件不持有设置页状态，所有状态经参数与回调传入。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.Sell
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.liyifan.oneframe.domain.AppThemeId
import com.liyifan.oneframe.domain.FontScalePolicy
import com.liyifan.oneframe.domain.PlaybackSpeedPolicy
import com.liyifan.oneframe.domain.PlaybackTrackPolicy
import com.liyifan.oneframe.domain.SettingsCodec
import com.liyifan.oneframe.ui.components.AppSecondaryButton
import com.liyifan.oneframe.ui.components.ChoiceChip
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors
import com.liyifan.oneframe.ui.theme.toPalette

@Composable
internal fun TagsEntryRow(
    tagCount: Int?,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(MaterialTheme.shapes.small)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = Spacing.s12),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Rounded.Sell,
            contentDescription = null,
            tint = appColors.accent,
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(AppSpacing.inlineGap))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "标签管理",
                style = MaterialTheme.typography.titleSmall,
                color = appColors.textPrimary,
            )
            Spacer(Modifier.height(AppSpacing.tightGap))
            Text(
                text = "新建、重命名或删除媒体标签",
                style = MaterialTheme.typography.bodySmall,
                color = appColors.textTertiary,
            )
        }
        if (tagCount != null) {
            Spacer(Modifier.width(AppSpacing.sectionHeaderGap))
            Text(
                text = "$tagCount 个标签",
                style = MaterialTheme.typography.labelMedium,
                color = appColors.textTertiary,
            )
        }
        Spacer(Modifier.width(Spacing.s4))
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = appColors.textTertiary,
        )
    }
}

@Composable
internal fun AboutEntryRow(onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = Spacing.s12),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "关于一格",
                style = MaterialTheme.typography.titleSmall,
                color = appColors.textPrimary,
            )
            Spacer(Modifier.height(AppSpacing.tightGap))
            Text(
                text = "版本信息、隐私说明与开源许可",
                style = MaterialTheme.typography.bodySmall,
                color = appColors.textTertiary,
            )
        }
        Spacer(Modifier.width(AppSpacing.sectionHeaderGap))
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = appColors.textTertiary,
        )
    }
}

@Composable
internal fun BackupSection(
    title: String,
    subtitle: String,
    exportLabel: String,
    importLabel: String,
    message: String?,
    enabled: Boolean,
    stackButtons: Boolean,
    onExport: () -> Unit,
    onImport: () -> Unit,
) {
    Column(modifier = Modifier.padding(top = Spacing.s12, bottom = Spacing.s8)) {
        SettingLabel(title = title, subtitle = subtitle)
        Spacer(Modifier.height(AppSpacing.sectionHeaderGap))
        if (stackButtons) {
            Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.controlGap)) {
                AppSecondaryButton(
                    text = exportLabel,
                    onClick = onExport,
                    enabled = enabled,
                    modifier = Modifier.fillMaxWidth(),
                )
                AppSecondaryButton(
                    text = importLabel,
                    onClick = onImport,
                    enabled = enabled,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(AppSpacing.controlGap)) {
                AppSecondaryButton(
                    text = exportLabel,
                    onClick = onExport,
                    enabled = enabled,
                    modifier = Modifier.weight(1f),
                )
                AppSecondaryButton(
                    text = importLabel,
                    onClick = onImport,
                    enabled = enabled,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        if (message != null) {
            Spacer(Modifier.height(Spacing.s8))
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = appColors.textSecondary,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
    }
}

@Composable
internal fun ThemeGrid(
    selectedTheme: AppThemeId,
    onThemeSelect: (AppThemeId) -> Unit,
) {
    val themes = AppThemeId.entries
    Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.cardGap)) {
        themes.chunked(2).forEach { rowThemes ->
            Row(horizontalArrangement = Arrangement.spacedBy(AppSpacing.cardGap)) {
                rowThemes.forEach { theme ->
                    ThemeCard(
                        theme = theme,
                        selected = theme == selectedTheme,
                        onClick = { onThemeSelect(theme) },
                        modifier = Modifier.weight(1f),
                    )
                }
                if (rowThemes.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun ThemeCard(
    theme: AppThemeId,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = theme.toPalette()
    val shape = MaterialTheme.shapes.medium
    Surface(
        shape = shape,
        color = appColors.surface,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) appColors.accent else appColors.borderSubtle,
        ),
        modifier = modifier
            .clip(shape)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick),
    ) {
        Column(modifier = Modifier.padding(Spacing.s12)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(68.dp)
                    .clip(MaterialTheme.shapes.extraSmall)
                    .background(palette.background)
                    .border(1.dp, palette.borderSubtle, MaterialTheme.shapes.extraSmall),
            ) {
                ThemeMiniPreview(palette = palette)
                if (selected) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(Spacing.s8)
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(appColors.accent),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "当前主题",
                            tint = appColors.onAccent,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
            }
            Spacer(Modifier.height(AppSpacing.sectionHeaderGap))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = theme.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = appColors.textPrimary,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = if (palette.isLight) "浅色" else "深色",
                    style = MaterialTheme.typography.labelSmall,
                    color = appColors.textTertiary,
                )
            }
            Spacer(Modifier.height(AppSpacing.tightGap))
            Text(
                text = theme.description,
                style = MaterialTheme.typography.bodySmall,
                color = appColors.textTertiary,
                minLines = 2,
            )
        }
    }
}

@Composable
private fun ThemeMiniPreview(palette: com.liyifan.oneframe.ui.theme.AppColors) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.s12, vertical = Spacing.s12),
        verticalArrangement = Arrangement.spacedBy(Spacing.s8),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .width(30.dp)
                    .height(20.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(palette.surfaceElevated),
            )
            Spacer(Modifier.width(Spacing.s8))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(Spacing.s4),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.72f)
                        .height(5.dp)
                        .clip(CircleShape)
                        .background(palette.textPrimary.copy(alpha = 0.9f)),
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.48f)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(palette.textSecondary.copy(alpha = 0.8f)),
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .width(26.dp)
                    .height(10.dp)
                    .clip(CircleShape)
                    .background(palette.accent),
            )
            Spacer(Modifier.width(Spacing.s4))
            Box(
                modifier = Modifier
                    .width(20.dp)
                    .height(10.dp)
                    .clip(CircleShape)
                    .background(palette.surfaceHigh),
            )
            Spacer(Modifier.weight(1f))
            Box(
                modifier = Modifier
                    .width(44.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(palette.surfaceHigh),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.6f)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(palette.accent),
                )
            }
        }
    }
}

@Composable
internal fun SettingsCard(
    contentPadding: PaddingValues = PaddingValues(Spacing.s16),
    content: @Composable () -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = appColors.surface,
        border = BorderStroke(1.dp, appColors.borderSubtle),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(contentPadding)) {
            content()
        }
    }
}

@Composable
internal fun SettingLabel(title: String, subtitle: String) {
    Column {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = appColors.textPrimary,
        )
        Spacer(Modifier.height(AppSpacing.tightGap))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = appColors.textTertiary,
        )
    }
}

@Composable
internal fun LongPressInfoRow(
    longPressSpeed: Float,
    onLongPressSpeedChange: (Float) -> Unit,
) {
    Surface(
        color = appColors.surfaceElevated,
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(1.dp, appColors.borderSubtle),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(horizontal = Spacing.s12, vertical = Spacing.s12)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.FastForward,
                    contentDescription = null,
                    tint = appColors.accent,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(AppSpacing.inlineGap))
                Column {
                    Text(
                        text = "长按画面临时倍速",
                        style = MaterialTheme.typography.labelLarge,
                        color = appColors.textPrimary,
                    )
                    Spacer(Modifier.height(AppSpacing.tightGap))
                    Text(
                        text = "长按画面以 ${PlaybackSpeedPolicy.format(longPressSpeed)} 倍速播放，松手恢复原速",
                        style = MaterialTheme.typography.bodySmall,
                        color = appColors.textSecondary,
                    )
                }
            }
            Spacer(Modifier.height(AppSpacing.sectionHeaderGap))
            Row(horizontalArrangement = Arrangement.spacedBy(AppSpacing.controlGap)) {
                SettingsCodec.LONG_PRESS_SPEED_OPTIONS.forEach { speed ->
                    ChoiceChip(
                        text = PlaybackSpeedPolicy.format(speed),
                        selected = longPressSpeed == speed,
                        onClick = { onLongPressSpeedChange(speed) },
                        shape = MaterialTheme.shapes.small,
                        expand = true,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun FontScaleSection(
    selectedScale: Float,
    onFontScaleSelect: (Float) -> Unit,
) {
    val selectedOption = FontScalePolicy.resolve(selectedScale)
    SettingLabel(
        title = "字体大小",
        subtitle = "按系统字体比例额外缩放，即时生效",
    )
    Spacer(Modifier.height(AppSpacing.sectionHeaderGap))
    FlowRow(
        modifier = Modifier
            .fillMaxWidth()
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.controlGap),
        verticalArrangement = Arrangement.spacedBy(AppSpacing.controlGap),
    ) {
        FontScalePolicy.scaleOptions.forEach { option ->
            ChoiceChip(
                text = option.label,
                selected = selectedOption == option,
                onClick = { onFontScaleSelect(option.scale) },
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.heightIn(min = 48.dp),
            )
        }
    }
}

@Composable
internal fun LanguagePreferenceSection(
    title: String,
    subtitle: String,
    selectedCode: String,
    onSelect: (String) -> Unit,
) {
    SettingLabel(title = title, subtitle = subtitle)
    Spacer(Modifier.height(AppSpacing.sectionHeaderGap))
    Row(horizontalArrangement = Arrangement.spacedBy(AppSpacing.controlGap)) {
        SettingsCodec.PREFERRED_LANGUAGE_CODES.forEach { code ->
            ChoiceChip(
                text = PlaybackTrackPolicy.preferredLanguageLabel(code),
                selected = selectedCode == code,
                onClick = { onSelect(code) },
                shape = MaterialTheme.shapes.small,
                expand = true,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
internal fun SwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(
                value = checked,
                role = Role.Switch,
                onValueChange = onCheckedChange,
            )
            .padding(vertical = Spacing.s12),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = appColors.textPrimary,
            )
            Spacer(Modifier.height(AppSpacing.tightGap))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = appColors.textTertiary,
            )
        }
        Spacer(Modifier.width(AppSpacing.sectionHeaderGap))
        Switch(
            checked = checked,
            onCheckedChange = null,
            colors = SwitchDefaults.colors(
                checkedThumbColor = appColors.onAccent,
                checkedTrackColor = appColors.accent,
                checkedBorderColor = appColors.accent,
                uncheckedThumbColor = appColors.textTertiary,
                uncheckedTrackColor = appColors.surfaceHigh,
                uncheckedBorderColor = appColors.outline,
            ),
        )
    }
}
