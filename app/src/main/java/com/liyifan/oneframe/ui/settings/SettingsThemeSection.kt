/*
[INPUT]: 依赖 foundation（background、border、clickable、interaction.MutableInteractionSource、BoxWithConstraints 布局、selectableGroup、CircleShape）、同包 SettingLabel、ui.components.ChoiceChip、Material3（MaterialTheme、Surface、Text）、runtime（Composable、remember）、platform.LocalDensity、semantics（Role、contentDescription、heading、semantics）、ui.res.stringResource 与 R.string 的 settings_theme_*、appearance_mode_* 与 settings_option_content_description_format 资源；依赖 domain（AppThemeId、ScreenLayoutPolicy）、ui.theme（AppComponentTokens、AppSpacing、AppThemePreviewTokens、Spacing、AppColors、appColors、rememberAppFocusIndicationForShape、toPalette）、同包 themeTitleRes/themeDescriptionRes
[OUTPUT]: 导出 AppearanceMode 枚举、appearanceModeFor(themeId, followSystemTheme)、appearanceModeTargetThemeId(mode)、appearanceModeForPreviewCard(theme) 纯规则、AppearanceModeSection 三段选择控件、ThemeGrid 可组合函数与外观主题精简纯规则 appearanceThemeGridThemes、isLegacyAppearanceTheme；文件内私有 ThemeCard 与 ThemeMiniPreview
[POS]: ui/settings 的外观主题控件。AppearanceModeSection 是外观页唯一的主题选中真相源：三枚等宽 ChoiceChip（weight(1f)、selectableGroup、48dp 最小高度与 tonal 风格）呈现跟随系统/浅色/深色，选中态由 followSystemTheme 与主题明暗映射，选浅色/深色固定 Zinc Light/Zinc Dark，选跟随系统打开 followSystemTheme；ThemeGrid 位于下方 SettingsCard 内，以 SettingLabel 层级展示「主题」标题与说明，经 BoxWithConstraints 读取可用宽度并按 ScreenLayoutPolicy.themeGridColumns 依据宽度与字体倍率（≥1.5× 降单列）决定排布，只渲染 Zinc Light 与 Zinc Dark 两张预览卡作为快捷切换入口（点击映射对应浅/深模式，卡片不绘制独立选中态避免与三段选择矛盾），旧存储主题显示旧主题提示。宽裕宽度以单行 Row + height(IntrinsicSize.Max) 使两张 ThemeCard 等高并 fillMaxHeight；单列时纵向堆叠并保留标题 2 行/描述 4 行最小行数使两卡等高，标题与描述按大字体倍率允许 2/4 行省略；ThemeCard 使用 shapes.medium、controlBorder 描边与 Role.Button 点击语义，焦点环经 rememberAppFocusIndicationForShape 按 shapes.medium 推导对齐；ThemeMiniPreview 用 shapes.extraSmall 圆角绘制迷你主题样张，主/次线条取 AppColors.themePreviewPrimaryLine/themePreviewSecondaryLine 固定透明度派生 token，不持有页面状态。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import com.liyifan.oneframe.R
import com.liyifan.oneframe.domain.AppThemeId
import com.liyifan.oneframe.domain.ScreenLayoutPolicy
import com.liyifan.oneframe.ui.theme.AppColors
import com.liyifan.oneframe.ui.theme.AppComponentTokens
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.AppThemePreviewTokens
import com.liyifan.oneframe.ui.components.ChoiceChip
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors
import com.liyifan.oneframe.ui.theme.rememberAppFocusIndicationForShape
import com.liyifan.oneframe.ui.theme.themePreviewPrimaryLine
import com.liyifan.oneframe.ui.theme.themePreviewSecondaryLine
import com.liyifan.oneframe.ui.theme.toPalette
import com.liyifan.oneframe.ui.theme.controlBorder

private val AppearanceThemeGridThemes: List<AppThemeId> = listOf(
    AppThemeId.ZINC_LIGHT,
    AppThemeId.ZINC_DARK,
)

/** 外观设置页展示的主题列表：仅 Zinc 浅色与深色两套。 */
internal fun appearanceThemeGridThemes(): List<AppThemeId> = AppearanceThemeGridThemes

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

/** 主题预览卡对应的固定明暗模式；仅 Zinc 浅/深预览卡有对应模式，其余返回 null。 */
internal fun appearanceModeForPreviewCard(theme: AppThemeId): AppearanceMode? = when (theme) {
    AppThemeId.ZINC_LIGHT -> AppearanceMode.LIGHT
    AppThemeId.ZINC_DARK -> AppearanceMode.DARK
    else -> null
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
                modifier = Modifier
                    .weight(1f)
                    .semantics { contentDescription = optionDescription },
            )
        }
    }
}

@Composable
internal fun ThemeGrid(
    effectiveTheme: AppThemeId,
    onThemeSelect: (AppThemeId) -> Unit,
) {
    val themes = appearanceThemeGridThemes()
    val fontScale = LocalDensity.current.fontScale
    val largeFont = fontScale >= ScreenLayoutPolicy.THEME_GRID_LARGE_FONT_SCALE
    val sectionTitle = stringResource(R.string.settings_theme_section_title)
    Column(modifier = Modifier.fillMaxWidth()) {
        SettingLabel(
            title = sectionTitle,
            subtitle = stringResource(R.string.settings_theme_section_subtitle),
        )
        if (isLegacyAppearanceTheme(effectiveTheme)) {
            Spacer(Modifier.height(Spacing.s8))
            Text(
                text = stringResource(R.string.settings_theme_legacy_hint),
                style = MaterialTheme.typography.bodySmall,
                color = appColors.textTertiary,
            )
        }
        Spacer(Modifier.height(AppSpacing.sectionHeaderGap))
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .semantics { contentDescription = sectionTitle },
        ) {
            val columns = ScreenLayoutPolicy.themeGridColumns(maxWidth.value, fontScale)
            if (columns > 1) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.cardGap),
                ) {
                    themes.forEach { theme ->
                        ThemeCard(
                            theme = theme,
                            title = stringResource(themeTitleRes(theme)),
                            description = stringResource(themeDescriptionRes(theme)),
                            onClick = { onThemeSelect(theme) },
                            largeFont = largeFont,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(AppSpacing.cardGap),
                ) {
                    themes.forEach { theme ->
                        ThemeCard(
                            theme = theme,
                            title = stringResource(themeTitleRes(theme)),
                            description = stringResource(themeDescriptionRes(theme)),
                            onClick = { onThemeSelect(theme) },
                            largeFont = largeFont,
                            reserveTextLines = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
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
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    largeFont: Boolean = false,
    reserveTextLines: Boolean = false,
) {
    val titleMaxLines = if (largeFont) 2 else 1
    val descriptionMaxLines = if (largeFont) 4 else 2
    val palette = theme.toPalette()
    val shape = MaterialTheme.shapes.medium
    val interactionSource = remember { MutableInteractionSource() }
    val focusIndication = rememberAppFocusIndicationForShape(shape)
    Surface(
        shape = shape,
        color = appColors.surface,
        modifier = modifier
            .clip(shape)
            .clickable(
                interactionSource = interactionSource,
                indication = focusIndication,
                role = Role.Button,
                onClick = onClick,
            )
            .border(AppComponentTokens.CardBorderWidth, appColors.controlBorder, shape),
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
            }
            Spacer(Modifier.height(Spacing.s8))
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = appColors.textPrimary,
                minLines = if (reserveTextLines) titleMaxLines else 1,
                maxLines = titleMaxLines,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(AppSpacing.tightGap))
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = appColors.textTertiary,
                minLines = if (reserveTextLines) descriptionMaxLines else 1,
                maxLines = descriptionMaxLines,
                overflow = TextOverflow.Ellipsis,
            )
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
                        .background(palette.themePreviewPrimaryLine),
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.48f)
                        .height(AppThemePreviewTokens.secondaryLineHeight)
                        .clip(CircleShape)
                        .background(palette.themePreviewSecondaryLine),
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
