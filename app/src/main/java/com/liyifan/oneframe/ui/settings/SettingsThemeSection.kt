/*
[INPUT]: 依赖 foundation（background、border、布局、selectable/selectableGroup、CircleShape）、同包 Modifier.selectableCardBorder 共用选中描边动画（绘制阶段读取动画 State）、Material3（Icon、MaterialTheme、Surface、Text）、runtime（Composable、getValue、mutableStateOf、remember、setValue）、ui.layout.onSizeChanged、platform.LocalDensity、semantics（Role、heading、semantics）、ui.res.stringResource 与 R.string 的 settings_theme_* 资源；依赖 domain（AppThemeId、ScreenLayoutPolicy）、ui.theme（AppComponentTokens、AppIconSize、AppSpacing、AppThemePreviewTokens、Spacing、AppColors、appColors、toPalette）、同包 themeTitleRes/themeDescriptionRes
[OUTPUT]: 导出 ThemeGrid 可组合函数；文件内私有 ThemeCard 与 ThemeMiniPreview
[POS]: ui/settings 的主题网格控件。ThemeGrid 按九套主题的浅色/深色分组渲染 ThemeCard 网格，在 BoxWithConstraints 内按约束宽度与字体倍率交给 ScreenLayoutPolicy.themeGridColumns 首帧即计算列数（大字体倍率 ≥1.5× 降为单列，无 onSizeChanged 状态回写）；每个明暗分组的 Column 挂 selectableGroup 与分组标题描述，同行 Row 使用 height(IntrinsicSize.Max) 使 ThemeCard 等高并 fillMaxHeight，标题在常规字号单行省略、大字体倍率允许 2 行，描述对应允许 4 行（常规 2 行）省略保证可辨；ThemeCard 使用 shapes.medium 与同包 Modifier.selectableCardBorder 绘制阶段选中描边，焦点环经 rememberAppFocusIndicationForShape 按 12dp 形状推导对齐、RadioButton 语义与装饰 Check 图标（contentDescription=null，选中态由父级 selectable 播报）；ThemeMiniPreview 用 shapes.extraSmall 圆角绘制迷你主题样张，不持有页面状态。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.settings

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import com.liyifan.oneframe.R
import com.liyifan.oneframe.domain.AppThemeId
import com.liyifan.oneframe.domain.ScreenLayoutPolicy
import com.liyifan.oneframe.ui.theme.AppColors
import com.liyifan.oneframe.ui.theme.AppIcons
import com.liyifan.oneframe.ui.theme.AppIconSize
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors
import com.liyifan.oneframe.ui.theme.toPalette
import com.liyifan.oneframe.ui.theme.AppComponentTokens
import com.liyifan.oneframe.ui.theme.AppThemePreviewTokens
import com.liyifan.oneframe.ui.theme.rememberAppFocusIndicationForShape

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
        val fontScale = LocalDensity.current.fontScale
        val largeFont = fontScale >= ScreenLayoutPolicy.THEME_GRID_LARGE_FONT_SCALE
        val columns = ScreenLayoutPolicy.themeGridColumns(maxWidth.value, fontScale)
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(Spacing.s8),
        ) {
            groups.forEach { (labelRes, groupThemes) ->
                val groupLabel = stringResource(labelRes)
                Text(
                    text = groupLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = appColors.textSecondary,
                    modifier = Modifier
                        .padding(top = Spacing.s4)
                        .semantics { heading() },
                )
                Column(
                    modifier = Modifier
                        .selectableGroup()
                        .semantics { contentDescription = groupLabel },
                    verticalArrangement = Arrangement.spacedBy(AppSpacing.cardGap),
                ) {
                    groupThemes.chunked(columns).forEach { rowThemes ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Max),
                            horizontalArrangement = Arrangement.spacedBy(AppSpacing.cardGap),
                        ) {
                            rowThemes.forEach { theme ->
                                ThemeCard(
                                    theme = theme,
                                    title = stringResource(themeTitleRes(theme)),
                                    description = stringResource(themeDescriptionRes(theme)),
                                    selected = theme == selectedTheme,
                                    onClick = { onThemeSelect(theme) },
                                    largeFont = largeFont,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight(),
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
    largeFont: Boolean = false,
) {
    val palette = theme.toPalette()
    val shape = MaterialTheme.shapes.medium
    val focusIndication = rememberAppFocusIndicationForShape(shape)
    CompositionLocalProvider(LocalIndication provides focusIndication) {
    Surface(
        shape = shape,
        color = appColors.surface,
        modifier = modifier
            .clip(shape)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .selectableCardBorder(selected = selected, shape = shape),
    ) {
        Column(modifier = Modifier.padding(Spacing.s8)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = AppThemePreviewTokens.previewHeight)
                    .clip(MaterialTheme.shapes.extraSmall)
                    .background(palette.background)
                    .border(AppComponentTokens.CardBorderWidth, palette.borderSubtle, MaterialTheme.shapes.extraSmall),
            ) {
                ThemeMiniPreview(palette = palette)
                if (selected) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(Spacing.s8)
                            .size(AppIconSize.s20)
                            .clip(CircleShape)
                            .background(appColors.accent),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = AppIcons.Check,
                            contentDescription = null,
                            tint = appColors.onAccent,
                            modifier = Modifier.size(AppIconSize.s14),
                        )
                    }
                }
            }
            Spacer(Modifier.height(AppSpacing.tightGap))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = appColors.textPrimary,
                maxLines = if (largeFont) 2 else 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = stringResource(
                    if (palette.isLight) R.string.settings_theme_light else R.string.settings_theme_dark,
                ),
                style = MaterialTheme.typography.labelSmall,
                color = appColors.textTertiary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(AppSpacing.tightGap))
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = appColors.textTertiary,
                maxLines = if (largeFont) 4 else 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
    }
}

@Composable
private fun ThemeMiniPreview(palette: AppColors) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.s12, vertical = Spacing.s12),
        verticalArrangement = Arrangement.spacedBy(Spacing.s8),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .width(AppThemePreviewTokens.swatchWidth)
                    .height(AppThemePreviewTokens.swatchHeight)
                    .clip(MaterialTheme.shapes.extraSmall)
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
                        .height(AppThemePreviewTokens.primaryLineHeight)
                        .clip(CircleShape)
                        .background(palette.textPrimary.copy(alpha = 0.9f)),
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.48f)
                        .height(AppThemePreviewTokens.secondaryLineHeight)
                        .clip(CircleShape)
                        .background(palette.textSecondary.copy(alpha = 0.8f)),
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .width(AppThemePreviewTokens.accentBarWidth)
                    .height(AppThemePreviewTokens.barHeight)
                    .clip(CircleShape)
                    .background(palette.accent),
            )
            Spacer(Modifier.width(Spacing.s4))
            Box(
                modifier = Modifier
                    .width(AppThemePreviewTokens.shortBarWidth)
                    .height(AppThemePreviewTokens.barHeight)
                    .clip(CircleShape)
                    .background(palette.surfaceHigh),
            )
            Spacer(Modifier.weight(1f))
            Box(
                modifier = Modifier
                    .width(AppThemePreviewTokens.progressTrackWidth)
                    .height(AppThemePreviewTokens.progressHeight)
                    .clip(CircleShape)
                    .background(palette.surfaceHigh),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.6f)
                        .height(AppThemePreviewTokens.progressHeight)
                        .clip(CircleShape)
                        .background(palette.accent),
                )
            }
        }
    }
}
