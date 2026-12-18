/*
[INPUT]: 依赖 foundation（background、border、布局、selectable/selectableGroup、CircleShape）、同包 Modifier.selectableCardBorder 共用选中描边动画（绘制阶段读取动画 State）与同包 SettingLabel、ui.components.ChoiceChip、Material3（Icon、MaterialTheme、Surface、Text）、runtime（Composable、CompositionLocalProvider）、platform.LocalDensity、semantics（Role、contentDescription、heading、semantics）、ui.res.stringResource 与 R.string 的 settings_theme_*、appearance_mode_* 与 settings_option_content_description_format 资源；依赖 domain（AppThemeId、ScreenLayoutPolicy）、ui.theme（AppComponentTokens、AppIconSize、AppSpacing、AppThemePreviewTokens、Spacing、AppColors、appColors、toPalette）、同包 themeTitleRes/themeDescriptionRes
[OUTPUT]: 导出 AppearanceMode 枚举、appearanceModeFor(themeId, followSystemTheme)、appearanceModeTargetThemeId(mode) 纯规则、AppearanceModeSection 三段选择控件、ThemeGrid 可组合函数与外观主题精简纯规则 appearanceThemeGridThemes、appearanceThemeGridSelection、isLegacyAppearanceTheme；文件内私有 ThemeCard 与 ThemeMiniPreview
[POS]: ui/settings 的外观主题控件。AppearanceModeSection 位于外观页顶部，以三枚等宽 ChoiceChip（expand、weight(1f)、selectableGroup、48dp 最小高度与 tonal 风格）呈现跟随系统/浅色/深色，选中态由 followSystemTheme 与主题明暗映射，选浅色/深色固定 Zinc Light/Zinc Dark，选跟随系统打开 followSystemTheme；ThemeGrid 位于下方，只展示 Zinc Light 与 Zinc Dark 两张并排预览卡，顶部为「主题」标题；旧存储主题不在网格中选中并显示旧主题提示。ThemeGrid 以单行 Row + height(IntrinsicSize.Max) 使两张 ThemeCard 等高并 fillMaxHeight，标题与描述按大字体倍率允许 2/4 行省略；ThemeCard 使用 shapes.medium 与同包 Modifier.selectableCardBorder 绘制阶段选中描边，焦点环经 rememberAppFocusIndicationForShape 按 shapes.medium 推导对齐，RadioButton 语义与装饰 Check 图标（contentDescription=null，选中态由父级 selectable 播报）；ThemeMiniPreview 用 shapes.extraSmall 圆角绘制迷你主题样张，不持有页面状态。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.settings

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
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
import com.liyifan.oneframe.ui.theme.AppComponentTokens
import com.liyifan.oneframe.ui.theme.AppIconSize
import com.liyifan.oneframe.ui.theme.AppIcons
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.AppThemePreviewTokens
import com.liyifan.oneframe.ui.components.ChoiceChip
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors
import com.liyifan.oneframe.ui.theme.rememberAppFocusIndicationForShape
import com.liyifan.oneframe.ui.theme.toPalette

private val AppearanceThemeGridThemes: List<AppThemeId> = listOf(
    AppThemeId.ZINC_LIGHT,
    AppThemeId.ZINC_DARK,
)

/** 外观设置页展示的主题列表：仅 Zinc 浅色与深色两套。 */
internal fun appearanceThemeGridThemes(): List<AppThemeId> = AppearanceThemeGridThemes

/** 外观设置页当前选中的主题卡：旧存储主题不在网格中展示，返回 null 表示无选中卡。 */
internal fun appearanceThemeGridSelection(effectiveTheme: AppThemeId): AppThemeId? =
    effectiveTheme.takeIf { it in AppearanceThemeGridThemes }

/** 当前生效主题是否为未在外观页展示的旧主题。 */
internal fun isLegacyAppearanceTheme(effectiveTheme: AppThemeId): Boolean =
    effectiveTheme !in AppearanceThemeGridThemes

/** 外观页明暗模式三段：跟随系统、固定浅色、固定深色。 */
internal enum class AppearanceMode {
    SYSTEM,
    LIGHT,
    DARK,
}

/** 由存储主题与跟随系统开关推导当前选中的外观模式；旧存储主题按其明暗落入浅色或深色。 */
internal fun appearanceModeFor(
    themeId: AppThemeId,
    followSystemTheme: Boolean,
): AppearanceMode = when {
    followSystemTheme -> AppearanceMode.SYSTEM
    themeId.toPalette().isLight -> AppearanceMode.LIGHT
    else -> AppearanceMode.DARK
}

/** 固定浅色/深色模式写入的 Zinc 主题；跟随系统模式保留当前基础主题并由调用方打开跟随开关。 */
internal fun appearanceModeTargetThemeId(mode: AppearanceMode): AppThemeId? = when (mode) {
    AppearanceMode.SYSTEM -> null
    AppearanceMode.LIGHT -> AppThemeId.ZINC_LIGHT
    AppearanceMode.DARK -> AppThemeId.ZINC_DARK
}

@Composable
internal fun AppearanceModeSection(
    selectedMode: AppearanceMode,
    onModeSelect: (AppearanceMode) -> Unit,
) {
    val sectionTitle = stringResource(R.string.appearance_mode_title)
    SettingLabel(
        title = sectionTitle,
        subtitle = stringResource(R.string.appearance_mode_subtitle),
    )
    Spacer(Modifier.height(AppSpacing.sectionHeaderGap))
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectableGroup()
            .semantics { contentDescription = sectionTitle },
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.controlGap),
    ) {
        listOf(
            AppearanceMode.SYSTEM to R.string.appearance_mode_system,
            AppearanceMode.LIGHT to R.string.appearance_mode_light,
            AppearanceMode.DARK to R.string.appearance_mode_dark,
        ).forEach { (mode, labelRes) ->
            val optionLabel = stringResource(labelRes)
            val optionDescription = stringResource(
                R.string.settings_option_content_description_format,
                sectionTitle,
                optionLabel,
            )
            ChoiceChip(
                text = optionLabel,
                selected = selectedMode == mode,
                onClick = { onModeSelect(mode) },
                shape = MaterialTheme.shapes.small,
                expand = true,
                modifier = Modifier
                    .weight(1f)
                    .semantics { contentDescription = optionDescription },
            )
        }
    }
}

@Composable
internal fun ThemeGrid(
    selectedTheme: AppThemeId,
    onThemeSelect: (AppThemeId) -> Unit,
) {
    val themes = appearanceThemeGridThemes()
    val selectedCardTheme = appearanceThemeGridSelection(selectedTheme)
    val fontScale = LocalDensity.current.fontScale
    val largeFont = fontScale >= ScreenLayoutPolicy.THEME_GRID_LARGE_FONT_SCALE
    val sectionTitle = stringResource(R.string.settings_theme_section_title)
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Spacing.s8),
    ) {
        Text(
            text = sectionTitle,
            style = MaterialTheme.typography.titleMedium,
            color = appColors.textPrimary,
            modifier = Modifier.semantics { heading() },
        )
        if (isLegacyAppearanceTheme(selectedTheme)) {
            Text(
                text = stringResource(R.string.settings_theme_legacy_hint),
                style = MaterialTheme.typography.bodySmall,
                color = appColors.textTertiary,
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Max)
                .selectableGroup()
                .semantics { contentDescription = sectionTitle },
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.cardGap),
        ) {
            themes.forEach { theme ->
                ThemeCard(
                    theme = theme,
                    title = stringResource(themeTitleRes(theme)),
                    description = stringResource(themeDescriptionRes(theme)),
                    selected = theme == selectedCardTheme,
                    onClick = { onThemeSelect(theme) },
                    largeFont = largeFont,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                )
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
            Column(modifier = Modifier.padding(Spacing.s12)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = AppThemePreviewTokens.previewHeight)
                        .clip(MaterialTheme.shapes.extraSmall)
                        .background(palette.background)
                        .border(
                            AppComponentTokens.CardBorderWidth,
                            palette.borderSubtle,
                            MaterialTheme.shapes.extraSmall,
                        ),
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
                Spacer(Modifier.height(Spacing.s8))
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = appColors.textPrimary,
                    maxLines = if (largeFont) 2 else 1,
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
