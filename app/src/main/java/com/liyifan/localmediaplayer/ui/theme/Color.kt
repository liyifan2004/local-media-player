/*
[INPUT]: 依赖 androidx.compose.ui.graphics.Color 与 androidx.compose.material3.darkColorScheme
[OUTPUT]: 导出深色配色常量、渐变列表与 AppDarkColorScheme
[POS]: ui/theme 的颜色唯一真相源。所有界面只引用这里的颜色或 MaterialTheme.colorScheme，不直接写十六进制色值。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.localmediaplayer.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.graphics.Color

val AppBackground = Color(0xFF06090E)
val AppBackgroundElevated = Color(0xFF0B1017)
val AppSurface = Color(0xFF101620)
val AppSurfaceElevated = Color(0xFF17212D)
val AppSurfaceHigh = Color(0xFF1F2C3A)
val AppSurfaceHighest = Color(0xFF293848)
val AppAccent = Color(0xFF5AD1FF)
val AppAccentBlue = Color(0xFF4F7CFF)
val AppAccentViolet = Color(0xFFA78BFA)
val AppAccentWarm = Color(0xFFFFB86B)
val AppAccentMint = Color(0xFF5BE7B0)
val AppTextPrimary = Color(0xFFF2F6FB)
val AppTextSecondary = Color(0xFF9DB0C4)
val AppTextTertiary = Color(0xFF6E8196)
val AppOutline = Color(0xFF2B3A4B)
val AppError = Color(0xFFFF6B7A)
val AppGlass = Color(0x1FFFFFFF)
val AppGlassStrong = Color(0x33FFFFFF)
val AppGlassBorder = Color(0x2EFFFFFF)
val AppGradientStart = Color(0xFF0E5A78)
val AppGradientMid = Color(0xFF273C9C)
val AppGradientEnd = Color(0xFF4A2C86)
val AppHeroGradient = listOf(AppGradientStart, AppGradientMid, AppGradientEnd)
val AppAccentGradient = listOf(AppAccent, AppAccentBlue)
val AppVioletGradient = listOf(Color(0xFF7C6CF6), Color(0xFFB18CFF))

val AppDarkColorScheme = darkColorScheme(
    primary = AppAccent,
    onPrimary = Color(0xFF04212E),
    primaryContainer = Color(0xFF0E3A4E),
    onPrimaryContainer = Color(0xFFBFEFFF),
    secondary = AppAccentWarm,
    onSecondary = Color(0xFF2E1B04),
    secondaryContainer = Color(0xFF3A2A12),
    onSecondaryContainer = Color(0xFFFFDFB8),
    tertiary = AppAccentViolet,
    onTertiary = Color(0xFF1B1335),
    tertiaryContainer = Color(0xFF30265A),
    onTertiaryContainer = Color(0xFFE5DBFF),
    background = AppBackground,
    onBackground = AppTextPrimary,
    surface = AppSurface,
    onSurface = AppTextPrimary,
    surfaceVariant = AppSurfaceElevated,
    onSurfaceVariant = AppTextSecondary,
    surfaceContainerLowest = AppBackground,
    surfaceContainerLow = AppBackgroundElevated,
    surfaceContainer = AppSurface,
    surfaceContainerHigh = AppSurfaceElevated,
    surfaceContainerHighest = AppSurfaceHigh,
    outline = AppOutline,
    outlineVariant = AppSurfaceHigh,
    error = AppError,
    onError = Color(0xFF2A0509),
    scrim = Color(0xFF000000),
)
