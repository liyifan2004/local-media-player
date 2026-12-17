/*
[INPUT]: 依赖 androidx.compose.material3.darkColorScheme/lightColorScheme/ColorScheme、androidx.compose.ui.graphics.Color、androidx.compose.runtime 的 CompositionLocal；依赖 domain.AppThemeId
[OUTPUT]: 导出 AppColors（含 isLight 与 borderSubtle）、九套主题调色板（锌白石墨/锌夜石墨/宣纸朱砂/墨夜鎏金/松烟柿渋/月白竹青/藕粉梅子/夜莓酒红/纯黑 OLED）、MediaOverlayTokens（媒体遮罩固定色）、AppColors.overlayAccent/overlayWarning（暗底提亮）、controlBorder（交互控件边框 ≥3:1）、withHighContrast（系统高对比度文字增强）、LocalAppColors、appColors 与 AppColors.toColorScheme 扩展
[POS]: ui/theme 的唯一配色真相源。浅色主题使用 lightColorScheme、深色主题使用 darkColorScheme；全部主题不包含蓝色系，三级文字、强调色与警告/错误色在各自背景上均达到 WCAG AA 4.5:1。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.liyifan.oneframe.domain.AppThemeId

data class AppColors(
    val isLight: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val surfaceHigh: Color,
    val outline: Color,
    val borderSubtle: Color,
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

/** 锌白石墨：shadcn/ui 风格的中性 Zinc 浅色主题，近黑主色与发丝描边。 */
val ZincLightPalette = AppColors(
    isLight = true,
    background = Color(0xFFFAFAFA),
    surface = Color(0xFFFFFFFF),
    surfaceElevated = Color(0xFFF4F4F5),
    surfaceHigh = Color(0xFFE4E4E7),
    outline = Color(0xFFD4D4D8),
    borderSubtle = Color(0xFFE4E4E7),
    accent = Color(0xFF18181B),
    onAccent = Color(0xFFFAFAFA),
    accentContainer = Color(0xFFF4F4F5),
    onAccentContainer = Color(0xFF18181B),
    warning = Color(0xFFB45309),
    error = Color(0xFFB91C1C),
    textPrimary = Color(0xFF09090B),
    textSecondary = Color(0xFF3F3F46),
    textTertiary = Color(0xFF52525B),
)

/** 锌夜石墨：shadcn/ui 风格的中性 Zinc 深色主题，近白主色与低对比描边。 */
val ZincDarkPalette = AppColors(
    isLight = false,
    background = Color(0xFF09090B),
    surface = Color(0xFF111113),
    surfaceElevated = Color(0xFF18181B),
    surfaceHigh = Color(0xFF27272A),
    outline = Color(0xFF27272A),
    borderSubtle = Color(0xFF3F3F46),
    accent = Color(0xFFFAFAFA),
    onAccent = Color(0xFF18181B),
    accentContainer = Color(0xFF27272A),
    onAccentContainer = Color(0xFFFAFAFA),
    warning = Color(0xFFFBBF24),
    error = Color(0xFFF87171),
    textPrimary = Color(0xFFFAFAFA),
    textSecondary = Color(0xFFD4D4D8),
    textTertiary = Color(0xFFA1A1AA),
)

/** 宣纸朱砂：暖纸底、墨色文字与朱砂强调。 */
val PaperCinnabarPalette = AppColors(
    isLight = true,
    background = Color(0xFFF2EDE2),
    surface = Color(0xFFFAF6EE),
    surfaceElevated = Color(0xFFEBE4D6),
    surfaceHigh = Color(0xFFDDD4C3),
    outline = Color(0xFFCFC4B1),
    borderSubtle = Color(0xFFDDD3C2),
    accent = Color(0xFFAD3622),
    onAccent = Color(0xFFFFF7F0),
    accentContainer = Color(0xFFF2D8CC),
    onAccentContainer = Color(0xFF5C1D12),
    warning = Color(0xFF8A5A00),
    error = Color(0xFFB3261E),
    textPrimary = Color(0xFF221F1A),
    textSecondary = Color(0xFF575045),
    textTertiary = Color(0xFF675E50),
)

/** 墨夜鎏金：暖墨黑底与黄铜强调，适合影院场景。 */
val InkGiltPalette = AppColors(
    isLight = false,
    background = Color(0xFF100F0D),
    surface = Color(0xFF191714),
    surfaceElevated = Color(0xFF23201C),
    surfaceHigh = Color(0xFF302B24),
    outline = Color(0xFF3D362D),
    borderSubtle = Color(0xFF2E2923),
    accent = Color(0xFFD8A25B),
    onAccent = Color(0xFF2A1907),
    accentContainer = Color(0xFF332414),
    onAccentContainer = Color(0xFFF3DEBF),
    warning = Color(0xFFEF8A5F),
    error = Color(0xFFEE8B80),
    textPrimary = Color(0xFFF4EEE2),
    textSecondary = Color(0xFFCEC5B4),
    textTertiary = Color(0xFF9D927F),
)

/** 松烟柿渋：松墨绿底与柿渋橘强调。 */
val PinePersimmonPalette = AppColors(
    isLight = false,
    background = Color(0xFF101713),
    surface = Color(0xFF17211C),
    surfaceElevated = Color(0xFF202D26),
    surfaceHigh = Color(0xFF2C3C33),
    outline = Color(0xFF384A3F),
    borderSubtle = Color(0xFF29382E),
    accent = Color(0xFFDF7444),
    onAccent = Color(0xFF2B1308),
    accentContainer = Color(0xFF3B2217),
    onAccentContainer = Color(0xFFF7D8C4),
    warning = Color(0xFFE6B45E),
    error = Color(0xFFEF8F82),
    textPrimary = Color(0xFFF2EFE4),
    textSecondary = Color(0xFFC7CEC3),
    textTertiary = Color(0xFF97A398),
)

/** 月白竹青：月白底与深竹青强调。 */
val MoonBambooPalette = AppColors(
    isLight = true,
    background = Color(0xFFF1F2EC),
    surface = Color(0xFFF9FAF5),
    surfaceElevated = Color(0xFFE8EBE2),
    surfaceHigh = Color(0xFFD9DED3),
    outline = Color(0xFFC7CEC1),
    borderSubtle = Color(0xFFDCE1D7),
    accent = Color(0xFF2F6B53),
    onAccent = Color(0xFFF4FAF4),
    accentContainer = Color(0xFFD3E4D8),
    onAccentContainer = Color(0xFF143424),
    warning = Color(0xFF8A5A00),
    error = Color(0xFFB3261E),
    textPrimary = Color(0xFF1D2420),
    textSecondary = Color(0xFF4E5A52),
    textTertiary = Color(0xFF5F6C63),
)

/** 藕粉梅子：灰粉纸底与梅子紫红强调。 */
val RosePlumPalette = AppColors(
    isLight = true,
    background = Color(0xFFF6F1F2),
    surface = Color(0xFFFCF9FA),
    surfaceElevated = Color(0xFFEEE6E8),
    surfaceHigh = Color(0xFFE0D3D7),
    outline = Color(0xFFD4C5CA),
    borderSubtle = Color(0xFFE7DBDF),
    accent = Color(0xFF8E3B5B),
    onAccent = Color(0xFFFFF5F8),
    accentContainer = Color(0xFFF0D6DF),
    onAccentContainer = Color(0xFF4A1529),
    warning = Color(0xFF8A5A00),
    error = Color(0xFFB3261E),
    textPrimary = Color(0xFF241B1E),
    textSecondary = Color(0xFF5A4A50),
    textTertiary = Color(0xFF74636A),
)

/** 夜莓酒红：近黑紫底与莓果玫瑰强调。 */
val NightBerryPalette = AppColors(
    isLight = false,
    background = Color(0xFF120E10),
    surface = Color(0xFF1B1518),
    surfaceElevated = Color(0xFF261D21),
    surfaceHigh = Color(0xFF33272C),
    outline = Color(0xFF41323A),
    borderSubtle = Color(0xFF2E2429),
    accent = Color(0xFFE08A9C),
    onAccent = Color(0xFF2E1018),
    accentContainer = Color(0xFF3A1D26),
    onAccentContainer = Color(0xFFF7D9E0),
    warning = Color(0xFFE6B566),
    error = Color(0xFFF08A8A),
    textPrimary = Color(0xFFF6EEF0),
    textSecondary = Color(0xFFD0C2C7),
    textTertiary = Color(0xFFA39299),
)

/** 媒体播放遮罩上的固定色 token，不随浅色主题反转为近白。 */
object MediaOverlayTokens {
    /** 白色主播放圆上的深色图标。 */
    val PlayIconInk = Color(0xFF14120F)
}

/** 系统高对比度文字模式下的配色增强：淡化色并入主文字，边框提升到可感知对比度。 */
fun AppColors.withHighContrast(enabled: Boolean): AppColors =
    if (!enabled) {
        this
    } else {
        copy(
            textSecondary = textPrimary,
            textTertiary = textPrimary,
            outline = textTertiary,
            borderSubtle = textTertiary,
            accentContainer = surfaceHigh,
            onAccentContainer = textPrimary,
        )
    }

/** 交互控件边框色：使用 textTertiary 保证对背景/表面层 ≥3:1 非文本对比度。 */
val AppColors.controlBorder: Color
    get() = textTertiary

/** 媒体遮罩上的强调色：浅色主题在暗底上改用白色确保 ≥4.5:1，深色主题保留 accent。 */
fun AppColors.overlayAccent(darkBackground: Boolean): Color =
    if (darkBackground && isLight) Color.White else accent

/** 媒体遮罩上的警告/定时激活色：浅色主题在暗底上改用白色，深色主题保留 warning。 */
fun AppColors.overlayWarning(darkBackground: Boolean): Color =
    if (darkBackground && isLight) Color.White else warning

/** 纯黑 OLED：纯黑背景与高对比浅色强调，适合夜间省电场景。 */
val AmoledBlackPalette = AppColors(
    isLight = false,
    background = Color(0xFF000000),
    surface = Color(0xFF0A0A0B),
    surfaceElevated = Color(0xFF151517),
    surfaceHigh = Color(0xFF242428),
    outline = Color(0xFF3F3F46),
    borderSubtle = Color(0xFF2A2A2E),
    accent = Color(0xFFFAFAFA),
    onAccent = Color(0xFF18181B),
    accentContainer = Color(0xFF27272A),
    onAccentContainer = Color(0xFFFAFAFA),
    warning = Color(0xFFFBBF24),
    error = Color(0xFFF87171),
    textPrimary = Color(0xFFFAFAFA),
    textSecondary = Color(0xFFD4D4D8),
    textTertiary = Color(0xFFA1A1AA),
)

fun AppThemeId.toPalette(): AppColors = when (this) {
    AppThemeId.ZINC_LIGHT -> ZincLightPalette
    AppThemeId.ZINC_DARK -> ZincDarkPalette
    AppThemeId.PAPER_CINNABAR -> PaperCinnabarPalette
    AppThemeId.INK_GILT -> InkGiltPalette
    AppThemeId.PINE_PERSIMMON -> PinePersimmonPalette
    AppThemeId.MOON_BAMBOO -> MoonBambooPalette
    AppThemeId.ROSE_PLUM -> RosePlumPalette
    AppThemeId.NIGHT_BERRY -> NightBerryPalette
    AppThemeId.AMOLED_BLACK -> AmoledBlackPalette
}

val LocalAppColors = staticCompositionLocalOf { ZincLightPalette }

val appColors: AppColors
    @Composable
    @ReadOnlyComposable
    get() = LocalAppColors.current

fun AppColors.toColorScheme(): ColorScheme {
    val base = if (isLight) lightColorScheme() else darkColorScheme()
    return base.copy(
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
        inverseSurface = textPrimary,
        inverseOnSurface = background,
        inversePrimary = onAccent,
        surfaceDim = if (isLight) surfaceElevated else background,
        surfaceBright = if (isLight) surface else surfaceHigh,
        surfaceContainerLowest = background,
        surfaceContainerLow = surface,
        surfaceContainer = surface,
        surfaceContainerHigh = surfaceElevated,
        surfaceContainerHighest = surfaceHigh,
        outline = outline,
        outlineVariant = borderSubtle,
        error = error,
        onError = if (isLight) onAccent else background,
        errorContainer = surfaceHigh,
        onErrorContainer = textPrimary,
        scrim = Color.Black,
    )
}
