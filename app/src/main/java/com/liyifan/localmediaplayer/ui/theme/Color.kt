/*
[INPUT]: 依赖 androidx.compose.material3.darkColorScheme、androidx.compose.ui.graphics.Color、androidx.compose.runtime 的 CompositionLocal/静态组合局部；依赖 domain.AppThemeId
[OUTPUT]: 导出 AppColors、四套 Tailwind 官方深色中性色主题（极光夜色/Slate+Sky、曜石纯黑/Zinc+Blue、暖琥珀/Stone+Amber、青瓷薄雾/Gray+Teal）、LocalAppColors、appColors 与配色转 ColorScheme 扩展
[POS]: ui/theme 的唯一配色真相源。全部颜色取自 Tailwind CSS v3 官方色板（Slate/Zinc/Stone/Gray 中性色 + Sky/Blue/Amber/Teal 单强调色），按“背景 950 / 表面 900 / 抬升 800 / 高亮 700”四级表面与 50/300/400 三级文字组织，文字对比度均达 WCAG AA。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.localmediaplayer.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.liyifan.localmediaplayer.domain.AppThemeId

data class AppColors(
    val background: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val surfaceHigh: Color,
    val outline: Color,
    val accent: Color,
    val onAccent: Color,
    val accentContainer: Color,
    val onAccentContainer: Color,
    val warning: Color,
    val error: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
)

val AuroraPalette = AppColors(
    // Tailwind Slate（中性色）+ Sky（单强调色）
    background = Color(0xFF020617),          // Slate 950
    surface = Color(0xFF0F172A),             // Slate 900
    surfaceElevated = Color(0xFF1E293B),     // Slate 800
    surfaceHigh = Color(0xFF334155),         // Slate 700
    outline = Color(0xFF334155),             // Slate 700
    accent = Color(0xFF38BDF8),              // Sky 400
    onAccent = Color(0xFF082F49),            // Sky 950
    accentContainer = Color(0xFF082F49),     // Sky 950
    onAccentContainer = Color(0xFFE0F2FE),   // Sky 100
    warning = Color(0xFFFBBF24),             // Amber 400
    error = Color(0xFFF87171),               // Red 400
    textPrimary = Color(0xFFF8FAFC),         // Slate 50
    textSecondary = Color(0xFFCBD5E1),       // Slate 300
    textTertiary = Color(0xFF94A3B8),        // Slate 400
)

val ObsidianPalette = AppColors(
    // Tailwind Zinc（中性色）+ Blue（单强调色）
    background = Color(0xFF09090B),          // Zinc 950
    surface = Color(0xFF18181B),             // Zinc 900
    surfaceElevated = Color(0xFF27272A),     // Zinc 800
    surfaceHigh = Color(0xFF3F3F46),         // Zinc 700
    outline = Color(0xFF3F3F46),             // Zinc 700
    accent = Color(0xFF60A5FA),              // Blue 400
    onAccent = Color(0xFF172554),            // Blue 950
    accentContainer = Color(0xFF172554),     // Blue 950
    onAccentContainer = Color(0xFFDBEAFE),   // Blue 100
    warning = Color(0xFFFBBF24),             // Amber 400
    error = Color(0xFFF87171),               // Red 400
    textPrimary = Color(0xFFFAFAFA),         // Zinc 50
    textSecondary = Color(0xFFD4D4D8),       // Zinc 300
    textTertiary = Color(0xFFA1A1AA),        // Zinc 400
)

val AmberDuskPalette = AppColors(
    // Tailwind Stone（中性色）+ Amber（单强调色）
    background = Color(0xFF0C0A09),          // Stone 950
    surface = Color(0xFF1C1917),             // Stone 900
    surfaceElevated = Color(0xFF292524),     // Stone 800
    surfaceHigh = Color(0xFF44403C),         // Stone 700
    outline = Color(0xFF44403C),             // Stone 700
    accent = Color(0xFFFBBF24),              // Amber 400
    onAccent = Color(0xFF451A03),            // Amber 950
    accentContainer = Color(0xFF451A03),     // Amber 950
    onAccentContainer = Color(0xFFFEF3C7),   // Amber 100
    warning = Color(0xFFFB923C),             // Orange 400（与琥珀强调色区分）
    error = Color(0xFFF87171),               // Red 400
    textPrimary = Color(0xFFFAFAF9),         // Stone 50
    textSecondary = Color(0xFFD6D3D1),       // Stone 300
    textTertiary = Color(0xFFA8A29E),        // Stone 400
)

val JadeMistPalette = AppColors(
    // Tailwind Gray（中性色）+ Teal（单强调色）
    background = Color(0xFF030712),          // Gray 950
    surface = Color(0xFF111827),             // Gray 900
    surfaceElevated = Color(0xFF1F2937),     // Gray 800
    surfaceHigh = Color(0xFF374151),         // Gray 700
    outline = Color(0xFF374151),             // Gray 700
    accent = Color(0xFF2DD4BF),              // Teal 400
    onAccent = Color(0xFF042F2E),            // Teal 950
    accentContainer = Color(0xFF042F2E),     // Teal 950
    onAccentContainer = Color(0xFFCCFBF1),   // Teal 100
    warning = Color(0xFFFBBF24),             // Amber 400
    error = Color(0xFFF87171),               // Red 400
    textPrimary = Color(0xFFF9FAFB),         // Gray 50
    textSecondary = Color(0xFFD1D5DB),       // Gray 300
    textTertiary = Color(0xFF9CA3AF),        // Gray 400
)

fun AppThemeId.toPalette(): AppColors = when (this) {
    AppThemeId.AURORA -> AuroraPalette
    AppThemeId.OBSIDIAN -> ObsidianPalette
    AppThemeId.AMBER_DUSK -> AmberDuskPalette
    AppThemeId.JADE_MIST -> JadeMistPalette
}

val LocalAppColors = staticCompositionLocalOf { AuroraPalette }

val appColors: AppColors
    @Composable
    @ReadOnlyComposable
    get() = LocalAppColors.current

fun AppColors.toColorScheme() = darkColorScheme(
    primary = accent,
    onPrimary = onAccent,
    primaryContainer = accentContainer,
    onPrimaryContainer = onAccentContainer,
    secondary = accent,
    onSecondary = onAccent,
    secondaryContainer = surfaceHigh,
    onSecondaryContainer = textPrimary,
    tertiary = accent,
    onTertiary = onAccent,
    tertiaryContainer = accentContainer,
    onTertiaryContainer = onAccentContainer,
    background = background,
    onBackground = textPrimary,
    surface = surface,
    onSurface = textPrimary,
    surfaceVariant = surfaceElevated,
    onSurfaceVariant = textSecondary,
    surfaceTint = surface,
    inverseSurface = surfaceElevated,
    inverseOnSurface = textPrimary,
    inversePrimary = accent,
    surfaceContainerLowest = background,
    surfaceContainerLow = surface,
    surfaceContainer = surface,
    surfaceContainerHigh = surfaceElevated,
    surfaceContainerHighest = surfaceHigh,
    outline = outline,
    outlineVariant = surfaceElevated,
    error = error,
    onError = background,
    scrim = Color(0xFF000000),
)
