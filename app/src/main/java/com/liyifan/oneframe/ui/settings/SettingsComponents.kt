/*
[INPUT]: 依赖 Compose foundation（BorderStroke、background、border、clickable、布局、FlowRow、selectable/toggleable/selectableGroup）、Material3（HorizontalDivider、Icon、MaterialTheme、Surface、Switch、Text）、图标（Check、ChevronRight、FastForward、Sell）、LocalLayoutDirection 与 LayoutDirection 判断 RTL、语义（LiveRegionMode、Role、liveRegion）、ui.res.stringResource 与 R.string 的 settings_* 字符串资源；依赖 domain（AppThemeId、FontScaleOption、FontScalePolicy、PlaybackSpeedPolicy、PlayerOrientationOption、SettingsCodec、SubtitleBackground、SubtitlePosition、SubtitleSize、SubtitleTextColor）、ui.components（AppSecondaryButton、ChoiceChip）与 ui.theme（AppColors、AppSpacing、Spacing、appColors、toPalette）
[OUTPUT]: 导出 SettingsCard、SettingLabel、SwitchRow、LongPressInfoRow、LanguagePreferenceSection、FontScaleSection（FlowRow 四档字体 ChoiceChip）、ThemeGrid、ThemeCard、ThemeMiniPreview、AboutEntryRow、TagsEntryRow、HiddenMediaEntryRow、BackupSection 可复用控件，以及主题/字体/字号/位置/背景/颜色/方向标签资源映射函数
[POS]: ui/settings 的设置页控件层。SettingLabel 与 SwitchRow 的说明默认折叠为圆圈 i 图标点击展开；SettingsScreen 通过本文件组合主题网格、字体大小选择、开关行、分段芯片行与备份区块；文案经 stringResource 读取 settings_* 资源，主题标题与描述由 ThemeGrid 解析资源后经参数传入 ThemeCard；字体四档经 FlowRow 换行避免大字体截断，ChoiceChip 保持 selectable RadioButton 语义与 48dp 最小触达；TagsEntryRow 与 AboutEntryRow 的 ChevronRight 在 RTL 下用 scaleX 水平镜像；本文件不持有设置页状态，所有状态经参数与回调传入。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.settings

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.liyifan.oneframe.ui.theme.AppIcons
import com.liyifan.oneframe.ui.theme.AppIconSize
import com.liyifan.oneframe.R
import com.liyifan.oneframe.domain.AppIconStyle
import com.liyifan.oneframe.domain.AppThemeId
import com.liyifan.oneframe.domain.ScreenLayoutPolicy
import com.liyifan.oneframe.domain.FontScaleOption
import com.liyifan.oneframe.domain.FontScalePolicy
import com.liyifan.oneframe.domain.PlaybackSpeedPolicy
import com.liyifan.oneframe.domain.PlayerOrientationOption
import com.liyifan.oneframe.domain.SettingsCodec
import com.liyifan.oneframe.domain.SubtitleBackground
import com.liyifan.oneframe.domain.SubtitlePosition
import com.liyifan.oneframe.domain.SubtitleSize
import com.liyifan.oneframe.domain.SubtitleTextColor
import com.liyifan.oneframe.ui.components.AppFocusIconButton
import com.liyifan.oneframe.ui.components.AppSecondaryButton
import com.liyifan.oneframe.ui.components.ChoiceChip
import com.liyifan.oneframe.ui.theme.AmoledBlackPalette
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.ZincDarkPalette
import com.liyifan.oneframe.ui.theme.ZincLightPalette
import com.liyifan.oneframe.ui.theme.AppCard
import com.liyifan.oneframe.ui.theme.AppComponentTokens
import com.liyifan.oneframe.ui.theme.AppSettingsLayout
import com.liyifan.oneframe.ui.theme.MotionDuration
import com.liyifan.oneframe.ui.theme.MotionEasing
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors
import com.liyifan.oneframe.ui.theme.appSwitchColors
import com.liyifan.oneframe.ui.theme.toPalette

@Composable
internal fun TagsEntryRow(
    tagCount: Int?,
    onClick: () -> Unit,
) {
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = AppSettingsLayout.entryRowMinHeight)
            .clip(MaterialTheme.shapes.small)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = Spacing.s12),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = AppIcons.Sell,
            contentDescription = null,
            tint = appColors.accent,
            modifier = Modifier.size(AppIconSize.s20),
        )
        Spacer(Modifier.width(AppSpacing.inlineGap))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.settings_tags_entry_title),
                style = MaterialTheme.typography.titleSmall,
                color = appColors.textPrimary,
            )
            Spacer(Modifier.height(AppSpacing.tightGap))
            Text(
                text = stringResource(R.string.settings_tags_entry_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = appColors.textTertiary,
            )
        }
        if (tagCount != null) {
            Spacer(Modifier.width(AppSpacing.sectionHeaderGap))
            Text(
                text = stringResource(R.string.settings_tags_count_format, tagCount),
                style = MaterialTheme.typography.labelMedium,
                color = appColors.textTertiary,
            )
        }
        Spacer(Modifier.width(Spacing.s4))
        Icon(
            imageVector = AppIcons.ChevronRight,
            contentDescription = null,
            tint = appColors.textTertiary,
            modifier = Modifier.scale(scaleX = if (isRtl) -1f else 1f, scaleY = 1f),
        )
    }
}

@Composable
internal fun HiddenMediaEntryRow(
    hiddenCount: Int?,
    onClick: () -> Unit,
) {
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = AppSettingsLayout.entryRowMinHeight)
            .clip(MaterialTheme.shapes.small)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = Spacing.s12),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = AppIcons.VisibilityOff,
            contentDescription = null,
            tint = appColors.accent,
            modifier = Modifier.size(AppIconSize.s20),
        )
        Spacer(Modifier.width(AppSpacing.inlineGap))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.settings_hidden_entry_title),
                style = MaterialTheme.typography.titleSmall,
                color = appColors.textPrimary,
            )
            Spacer(Modifier.height(AppSpacing.tightGap))
            Text(
                text = stringResource(R.string.settings_hidden_entry_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = appColors.textTertiary,
            )
        }
        if (hiddenCount != null) {
            Spacer(Modifier.width(AppSpacing.sectionHeaderGap))
            Text(
                text = stringResource(R.string.settings_hidden_count_format, hiddenCount),
                style = MaterialTheme.typography.labelMedium,
                color = appColors.textTertiary,
            )
        }
        Spacer(Modifier.width(Spacing.s4))
        Icon(
            imageVector = AppIcons.ChevronRight,
            contentDescription = null,
            tint = appColors.textTertiary,
            modifier = Modifier.scale(scaleX = if (isRtl) -1f else 1f, scaleY = 1f),
        )
    }
}

@Composable
internal fun AboutEntryRow(onClick: () -> Unit) {
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = AppSettingsLayout.entryRowMinHeight)
            .clip(MaterialTheme.shapes.small)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = AppSettingsLayout.entryRowPaddingVertical),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.settings_about_entry_title),
                style = MaterialTheme.typography.titleSmall,
                color = appColors.textPrimary,
            )
            Spacer(Modifier.height(AppSpacing.tightGap))
            Text(
                text = stringResource(R.string.settings_about_entry_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = appColors.textTertiary,
            )
        }
        Spacer(Modifier.width(AppSpacing.sectionHeaderGap))
        Icon(
            imageVector = AppIcons.ChevronRight,
            contentDescription = null,
            tint = appColors.textTertiary,
            modifier = Modifier.scale(scaleX = if (isRtl) -1f else 1f, scaleY = 1f),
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
    val groups = listOf(
        R.string.settings_theme_group_light to themes.filter { it.toPalette().isLight },
        R.string.settings_theme_group_dark to themes.filterNot { it.toPalette().isLight },
    ).filter { it.second.isNotEmpty() }
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val columns = ScreenLayoutPolicy.themeGridColumns(maxWidth.value)
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.s8)) {
            groups.forEach { (labelRes, groupThemes) ->
                Text(
                    text = stringResource(labelRes),
                    style = MaterialTheme.typography.labelLarge,
                    color = appColors.textSecondary,
                    modifier = Modifier
                        .padding(top = Spacing.s4)
                        .semantics { heading() },
                )
                Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.cardGap)) {
                    groupThemes.chunked(columns).forEach { rowThemes ->
                        Row(horizontalArrangement = Arrangement.spacedBy(AppSpacing.cardGap)) {
                            rowThemes.forEach { theme ->
                                ThemeCard(
                                    theme = theme,
                                    title = stringResource(themeTitleRes(theme)),
                                    description = stringResource(themeDescriptionRes(theme)),
                                    selected = theme == selectedTheme,
                                    onClick = { onThemeSelect(theme) },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            repeat(columns - rowThemes.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ThemeCard(
    theme: AppThemeId,
    title: String,
    description: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = theme.toPalette()
    val shape = MaterialTheme.shapes.medium
    val borderColor by animateColorAsState(
        targetValue = if (selected) appColors.accent else appColors.borderSubtle,
        animationSpec = tween(MotionDuration.Fast, easing = MotionEasing.Emphasized),
        label = "theme-card-border-color",
    )
    val borderWidth by animateDpAsState(
        targetValue = if (selected) 2.dp else 1.dp,
        animationSpec = tween(MotionDuration.Fast, easing = MotionEasing.Emphasized),
        label = "theme-card-border-width",
    )
    Surface(
        shape = shape,
        color = appColors.surface,
        border = BorderStroke(width = borderWidth, color = borderColor),
        modifier = modifier
            .clip(shape)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick),
    ) {
        Column(modifier = Modifier.padding(Spacing.s8)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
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
                            imageVector = AppIcons.Check,
                            contentDescription = stringResource(R.string.settings_theme_current_description),
                            tint = appColors.onAccent,
                            modifier = Modifier.size(AppIconSize.s14),
                        )
                    }
                }
            }
            Spacer(Modifier.height(AppSpacing.tightGap))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = appColors.textPrimary,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = stringResource(
                        if (palette.isLight) R.string.settings_theme_light else R.string.settings_theme_dark,
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = appColors.textTertiary,
                )
            }
            Spacer(Modifier.height(AppSpacing.tightGap))
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = appColors.textTertiary,
                maxLines = 2,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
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
    contentPadding: PaddingValues = PaddingValues(AppCard.paddingDense),
    content: @Composable () -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = appColors.surface,
        border = BorderStroke(AppComponentTokens.CardBorderWidth, appColors.borderSubtle),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(contentPadding)) {
            content()
        }
    }
}

@Composable
internal fun SettingLabel(title: String, subtitle: String) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val toggleLabel = stringResource(
        if (expanded) R.string.components_hide_details_format else R.string.components_show_details_format,
        title,
    )
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = appColors.textPrimary,
                modifier = Modifier.weight(1f),
            )
            AppFocusIconButton(
                onClick = { expanded = !expanded },
                modifier = Modifier.size(AppComponentTokens.IconButtonSize),
                focusCornerRadius = 24.dp,
                tooltip = toggleLabel,
            ) {
                Icon(
                    imageVector = AppIcons.Info,
                    contentDescription = toggleLabel,
                    tint = if (expanded) appColors.accent else appColors.textTertiary,
                    modifier = Modifier.size(AppIconSize.s18),
                )
            }
        }
        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(
                tween(MotionDuration.Comfortable, easing = MotionEasing.Emphasized),
            ) + fadeIn(tween(MotionDuration.Comfortable, easing = MotionEasing.Emphasized)),
            exit = shrinkVertically(
                tween(MotionDuration.Fast, easing = MotionEasing.Emphasized),
            ) + fadeOut(tween(MotionDuration.Fast, easing = MotionEasing.Emphasized)),
        ) {
            Column {
                Spacer(Modifier.height(AppSpacing.tightGap))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = appColors.textTertiary,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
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
        Column(modifier = Modifier.padding(horizontal = Spacing.s8, vertical = Spacing.s8)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = AppIcons.FastForward,
                    contentDescription = null,
                    tint = appColors.accent,
                    modifier = Modifier.size(AppIconSize.s20),
                )
                Spacer(Modifier.width(AppSpacing.inlineGap))
                Column {
                    Text(
                        text = stringResource(R.string.settings_long_press_speed_title),
                        style = MaterialTheme.typography.labelLarge,
                        color = appColors.textPrimary,
                    )
                    Spacer(Modifier.height(AppSpacing.tightGap))
                    Text(
                        text = stringResource(
                            R.string.settings_long_press_speed_subtitle_format,
                            PlaybackSpeedPolicy.format(longPressSpeed),
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = appColors.textSecondary,
                    )
                }
            }
            Spacer(Modifier.height(AppSpacing.sectionHeaderGap))
            FlowRow(
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.controlGap),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.controlGap),
        ) {
                SettingsCodec.LONG_PRESS_SPEED_OPTIONS.forEach { speed ->
                    ChoiceChip(
                        text = PlaybackSpeedPolicy.format(speed),
                        selected = longPressSpeed == speed,
                        onClick = { onLongPressSpeedChange(speed) },
                        shape = MaterialTheme.shapes.small,
                    )
                }
            }
        }
    }
}

@Composable
internal fun AppIconStyleSection(
    selectedStyle: AppIconStyle,
    onSelect: (AppIconStyle) -> Unit,
) {
    SettingLabel(
        title = stringResource(R.string.settings_app_icon_title),
        subtitle = stringResource(R.string.settings_app_icon_subtitle),
    )
    Spacer(Modifier.height(AppSpacing.sectionHeaderGap))
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.controlGap),
    ) {
        AppIconStyle.entries.forEach { style ->
            AppIconStyleCard(
                style = style,
                selected = style == selectedStyle,
                onClick = { onSelect(style) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun AppIconStyleCard(
    style: AppIconStyle,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val previewBackground = when (style) {
        AppIconStyle.DEFAULT -> ZincLightPalette.background
        AppIconStyle.INVERTED -> ZincDarkPalette.background
        AppIconStyle.BLACK_FRAME -> AmoledBlackPalette.background
    }
    val foregroundRes = when (style) {
        AppIconStyle.DEFAULT -> R.drawable.ic_launcher_foreground
        AppIconStyle.INVERTED -> R.drawable.ic_launcher_foreground_inverted
        AppIconStyle.BLACK_FRAME -> R.drawable.ic_launcher_foreground_black_frame
    }
    val labelRes = when (style) {
        AppIconStyle.DEFAULT -> R.string.settings_app_icon_default
        AppIconStyle.INVERTED -> R.string.settings_app_icon_inverted
        AppIconStyle.BLACK_FRAME -> R.string.settings_app_icon_black_frame
    }
    val borderColor by animateColorAsState(
        targetValue = if (selected) appColors.accent else appColors.borderSubtle,
        animationSpec = tween(MotionDuration.Fast, easing = MotionEasing.Emphasized),
        label = "app-icon-card-border",
    )
    val borderWidth by animateDpAsState(
        targetValue = if (selected) 2.dp else 1.dp,
        animationSpec = tween(MotionDuration.Fast, easing = MotionEasing.Emphasized),
        label = "app-icon-card-border-width",
    )
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = appColors.surface,
        border = BorderStroke(borderWidth, borderColor),
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick),
    ) {
        Column(
            modifier = Modifier.padding(Spacing.s8),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(CircleShape)
                    .background(previewBackground)
                    .border(1.dp, appColors.borderSubtle, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    painter = painterResource(foregroundRes),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .scale(1.5f),
                )
            }
            Spacer(Modifier.height(AppSpacing.tightGap))
            Text(
                text = stringResource(labelRes),
                style = MaterialTheme.typography.labelMedium,
                color = appColors.textPrimary,
                maxLines = 1,
                modifier = Modifier.fillMaxWidth(),
            )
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
        title = stringResource(R.string.settings_font_size_title),
        subtitle = stringResource(R.string.settings_font_size_subtitle),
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
                text = stringResource(fontScaleLabelRes(option)),
                selected = selectedOption == option,
                onClick = { onFontScaleSelect(option.scale) },
                shape = MaterialTheme.shapes.small,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun LanguagePreferenceSection(
    title: String,
    subtitle: String,
    selectedCode: String,
    onSelect: (String) -> Unit,
) {
    SettingLabel(title = title, subtitle = subtitle)
    Spacer(Modifier.height(AppSpacing.sectionHeaderGap))
    FlowRow(
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.controlGap),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.controlGap),
        ) {
        SettingsCodec.PREFERRED_LANGUAGE_CODES.forEach { code ->
            ChoiceChip(
                text = stringResource(preferredLanguageLabelRes(code)),
                selected = selectedCode == code,
                onClick = { onSelect(code) },
                shape = MaterialTheme.shapes.small,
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
    var expanded by rememberSaveable { mutableStateOf(false) }
    val toggleLabel = stringResource(
        if (expanded) R.string.components_hide_details_format else R.string.components_show_details_format,
        title,
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = AppSettingsLayout.entryRowMinHeight)
            .padding(vertical = Spacing.s4)
            .toggleable(
                value = checked,
                role = Role.Switch,
                onValueChange = onCheckedChange,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier.weight(1f),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = appColors.textPrimary,
            )
            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(
                    tween(MotionDuration.Comfortable, easing = MotionEasing.Emphasized),
                ) + fadeIn(tween(MotionDuration.Comfortable, easing = MotionEasing.Emphasized)),
                exit = shrinkVertically(
                    tween(MotionDuration.Fast, easing = MotionEasing.Emphasized),
                ) + fadeOut(tween(MotionDuration.Fast, easing = MotionEasing.Emphasized)),
            ) {
                Column {
                    Spacer(Modifier.height(AppSpacing.tightGap))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = appColors.textTertiary,
                    )
                }
            }
        }
        AppFocusIconButton(
            onClick = { expanded = !expanded },
            modifier = Modifier.size(AppComponentTokens.IconButtonSize),
            focusCornerRadius = 24.dp,
            tooltip = toggleLabel,
        ) {
            Icon(
                imageVector = AppIcons.Info,
                contentDescription = toggleLabel,
                tint = if (expanded) appColors.accent else appColors.textTertiary,
                modifier = Modifier.size(AppIconSize.s18),
            )
        }
        Spacer(Modifier.width(Spacing.s4))
        Switch(
            checked = checked,
            onCheckedChange = null,
            colors = appSwitchColors(),
        )
    }
}

@StringRes
internal fun themeTitleRes(theme: AppThemeId): Int = when (theme) {
    AppThemeId.ZINC_LIGHT -> R.string.settings_theme_zinc_light_title
    AppThemeId.ZINC_DARK -> R.string.settings_theme_zinc_dark_title
    AppThemeId.PAPER_CINNABAR -> R.string.settings_theme_paper_cinnabar_title
    AppThemeId.INK_GILT -> R.string.settings_theme_ink_gilt_title
    AppThemeId.PINE_PERSIMMON -> R.string.settings_theme_pine_persimmon_title
    AppThemeId.MOON_BAMBOO -> R.string.settings_theme_moon_bamboo_title
    AppThemeId.ROSE_PLUM -> R.string.settings_theme_rose_plum_title
    AppThemeId.NIGHT_BERRY -> R.string.settings_theme_night_berry_title
    AppThemeId.AMOLED_BLACK -> R.string.settings_theme_amoled_black_title
}

@StringRes
internal fun themeDescriptionRes(theme: AppThemeId): Int = when (theme) {
    AppThemeId.ZINC_LIGHT -> R.string.settings_theme_zinc_light_description
    AppThemeId.ZINC_DARK -> R.string.settings_theme_zinc_dark_description
    AppThemeId.PAPER_CINNABAR -> R.string.settings_theme_paper_cinnabar_description
    AppThemeId.INK_GILT -> R.string.settings_theme_ink_gilt_description
    AppThemeId.PINE_PERSIMMON -> R.string.settings_theme_pine_persimmon_description
    AppThemeId.MOON_BAMBOO -> R.string.settings_theme_moon_bamboo_description
    AppThemeId.ROSE_PLUM -> R.string.settings_theme_rose_plum_description
    AppThemeId.NIGHT_BERRY -> R.string.settings_theme_night_berry_description
    AppThemeId.AMOLED_BLACK -> R.string.settings_theme_amoled_black_description
}

@StringRes
internal fun fontScaleLabelRes(option: FontScaleOption): Int = when (option) {
    FontScaleOption.SMALL -> R.string.settings_font_size_small
    FontScaleOption.STANDARD -> R.string.settings_font_size_standard
    FontScaleOption.LARGE -> R.string.settings_font_size_large
    FontScaleOption.XLARGE -> R.string.settings_font_size_xlarge
}

@StringRes
internal fun subtitleSizeLabelRes(size: SubtitleSize): Int = when (size) {
    SubtitleSize.SMALL -> R.string.settings_subtitle_size_small
    SubtitleSize.STANDARD -> R.string.settings_subtitle_size_standard
    SubtitleSize.LARGE -> R.string.settings_subtitle_size_large
    SubtitleSize.XLARGE -> R.string.settings_subtitle_size_xlarge
}

@StringRes
internal fun subtitlePositionLabelRes(position: SubtitlePosition): Int = when (position) {
    SubtitlePosition.LOW -> R.string.settings_subtitle_position_low
    SubtitlePosition.STANDARD -> R.string.settings_subtitle_position_standard
    SubtitlePosition.HIGH -> R.string.settings_subtitle_position_high
}

@StringRes
internal fun subtitleBackgroundLabelRes(background: SubtitleBackground): Int = when (background) {
    SubtitleBackground.NONE -> R.string.settings_subtitle_background_none
    SubtitleBackground.OUTLINE -> R.string.settings_subtitle_background_outline
    SubtitleBackground.SEMI -> R.string.settings_subtitle_background_semi
    SubtitleBackground.SOLID -> R.string.settings_subtitle_background_solid
}

@StringRes
internal fun subtitleColorLabelRes(color: SubtitleTextColor): Int = when (color) {
    SubtitleTextColor.WHITE -> R.string.settings_subtitle_color_white
    SubtitleTextColor.YELLOW -> R.string.settings_subtitle_color_yellow
    SubtitleTextColor.CYAN -> R.string.settings_subtitle_color_cyan
    SubtitleTextColor.GREEN -> R.string.settings_subtitle_color_green
}

@StringRes
internal fun playerOrientationLabelRes(option: PlayerOrientationOption): Int = when (option) {
    PlayerOrientationOption.AUTO -> R.string.settings_orientation_auto
    PlayerOrientationOption.LANDSCAPE -> R.string.settings_orientation_landscape
    PlayerOrientationOption.PORTRAIT -> R.string.settings_orientation_portrait
}

@StringRes
internal fun preferredLanguageLabelRes(code: String): Int = when (code) {
    "zh" -> R.string.settings_language_chinese
    "en" -> R.string.settings_language_english
    "ja" -> R.string.settings_language_japanese
    else -> R.string.settings_language_follow_default
}
