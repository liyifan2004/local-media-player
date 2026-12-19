/*
[INPUT]: 依赖 androidx.tv.material3 的 MaterialTheme（别名 TvMaterialTheme）、Shapes（别名 TvShapes）、Typography（别名 TvTypography）、lightColorScheme、darkColorScheme；依赖 androidx.compose.material3.MaterialTheme（别名 M3MaterialTheme）读取全局形状与字体；依赖 runtime Composable/remember 与 ui.theme（appColors、toColorScheme）
[OUTPUT]: 导出内部组合函数 TvMaterialThemeScope(content)，在局部向 tv-material 组件提供由 appColors 派生的 ColorScheme 与当前 M3 形状/字体
[POS]: ui/components/tv 的局部 tv-material 主题适配层。不替换 OneFrameTheme 全局主题，仅在 TV 专用组件内部经 TvMaterialTheme 提供 tv-material 所需的主题值；ColorScheme 以 appColors.toColorScheme() 的派生色映射并呼叫 copy 覆盖全部角色，保留九套主题色板与高对比度结果，不引入 tv-material 默认紫蓝色；Shapes 与 Typography 逐项映射当前 M3 主题，保持圆角与字体层级一致。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.components.tv

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.tv.material3.darkColorScheme
import androidx.tv.material3.lightColorScheme
import com.liyifan.oneframe.ui.theme.appColors
import com.liyifan.oneframe.ui.theme.toColorScheme
import androidx.compose.material3.MaterialTheme as M3MaterialTheme
import androidx.tv.material3.MaterialTheme as TvMaterialTheme
import androidx.tv.material3.Shapes as TvShapes
import androidx.tv.material3.Typography as TvTypography

@Composable
internal fun TvMaterialThemeScope(content: @Composable () -> Unit) {
    val colors = appColors
    val baseShapes = M3MaterialTheme.shapes
    val baseTypography = M3MaterialTheme.typography
    val colorScheme = remember(colors) {
        val source = colors.toColorScheme()
        val base = if (colors.isLight) lightColorScheme() else darkColorScheme()
        base.copy(
            primary = source.primary,
            onPrimary = source.onPrimary,
            primaryContainer = source.primaryContainer,
            onPrimaryContainer = source.onPrimaryContainer,
            inversePrimary = source.inversePrimary,
            secondary = source.secondary,
            onSecondary = source.onSecondary,
            secondaryContainer = source.secondaryContainer,
            onSecondaryContainer = source.onSecondaryContainer,
            tertiary = source.tertiary,
            onTertiary = source.onTertiary,
            tertiaryContainer = source.tertiaryContainer,
            onTertiaryContainer = source.onTertiaryContainer,
            background = source.background,
            onBackground = source.onBackground,
            surface = source.surface,
            onSurface = source.onSurface,
            surfaceVariant = source.surfaceVariant,
            onSurfaceVariant = source.onSurfaceVariant,
            surfaceTint = source.surfaceTint,
            inverseSurface = source.inverseSurface,
            inverseOnSurface = source.inverseOnSurface,
            error = source.error,
            onError = source.onError,
            errorContainer = source.errorContainer,
            onErrorContainer = source.onErrorContainer,
            border = colors.accent,
            borderVariant = source.outline,
            scrim = source.scrim,
        )
    }
    val shapes = remember(baseShapes) {
        TvShapes(
            extraSmall = baseShapes.extraSmall,
            small = baseShapes.small,
            medium = baseShapes.medium,
            large = baseShapes.large,
            extraLarge = baseShapes.extraLarge,
        )
    }
    val typography = remember(baseTypography) {
        TvTypography(
            displayLarge = baseTypography.displayLarge,
            displayMedium = baseTypography.displayMedium,
            displaySmall = baseTypography.displaySmall,
            headlineLarge = baseTypography.headlineLarge,
            headlineMedium = baseTypography.headlineMedium,
            headlineSmall = baseTypography.headlineSmall,
            titleLarge = baseTypography.titleLarge,
            titleMedium = baseTypography.titleMedium,
            titleSmall = baseTypography.titleSmall,
            bodyLarge = baseTypography.bodyLarge,
            bodyMedium = baseTypography.bodyMedium,
            bodySmall = baseTypography.bodySmall,
            labelLarge = baseTypography.labelLarge,
            labelMedium = baseTypography.labelMedium,
            labelSmall = baseTypography.labelSmall,
        )
    }
    TvMaterialTheme(
        colorScheme = colorScheme,
        shapes = shapes,
        typography = typography,
        content = content,
    )
}
