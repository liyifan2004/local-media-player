/*
[INPUT]: 依赖 androidx.compose.material3.darkColorScheme/lightColorScheme/ColorScheme、androidx.compose.ui.graphics.Color、androidx.compose.runtime 的 CompositionLocal；依赖 domain.AppThemeId
[OUTPUT]: 导出 AppColors（含 isLight 与 borderSubtle、inactiveTrack 未激活轨道 token）、九套主题调色板（锌白石墨/锌夜石墨/宣纸朱砂/墨夜鎏金/松烟柿渋/月白竹青/藕粉梅子/夜莓酒红/纯黑 OLED）、MediaOverlayTokens（媒体遮罩固定色：PlayIconInk、ProgressTrack、ProgressFill、BadgeScrim、ScrubTrack 36% 白、ScrubBufferedTrack 58% 白、ScrubThumbHaloAlpha、LockUnlockButtonScrim、LockHintScrim、LockBadgeScrim、OverlayTextPrimary/Secondary、HeroScrimStops、TopBarScrimStops、BottomBarScrimStops、PersistentTitleScrimStops、OverlayPrimary*、OverlayPlayButtonBackground）、AppColors.overlayAccent/overlayWarning（暗底对比度保证）、controlBorder（交互控件边框 ≥3:1）、thumbnailPlaceholderIcon（缩略图占位图标派生色）、withHighContrast（系统高对比度文字增强）、LocalAppColors、appColors 与 AppColors.toColorScheme 扩展（outline 映射 controlBorder，secondary/tertiary/error 容器由调色板混合派生并保持 ≥4.5:1 文字对比，inversePrimary 由 accent 朝高亮/压暗目标混色至对 inverseSurface ≥4.5:1 且不复用正文 onAccent）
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
import kotlin.math.pow

data class AppColors(
    val isLight: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val surfaceHigh: Color,
    val outline: Color,
    val borderSubtle: Color,
    /** 滑块与线性进度条未激活轨道：与 accent ≥3:1，并在 accent/surface 对比不足 9:1 的数学上限内取最高表面可读性。 */
    val inactiveTrack: Color,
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
    inactiveTrack = Color(0xFF656568),
    accent = Color(0xFF18181B),
    onAccent = Color(0xFFFAFAFA),
    accentContainer = Color(0xFFF4F4F5),
    onAccentContainer = Color(0xFF18181B),
    warning = Color(0xFFA34B08),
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
    inactiveTrack = Color(0xFF909092),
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
    inactiveTrack = Color(0xFFCCA593),
    accent = Color(0xFFA43320),
    onAccent = Color(0xFFFFF7F0),
    accentContainer = Color(0xFFF2D8CC),
    onAccentContainer = Color(0xFF5C1D12),
    warning = Color(0xFF7D5200),
    error = Color(0xFFAC251D),
    textPrimary = Color(0xFF221F1A),
    textSecondary = Color(0xFF575045),
    textTertiary = Color(0xFF635A4D),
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
    inactiveTrack = Color(0xFF6D5638),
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
    inactiveTrack = Color(0xFF5F513F),
    accent = Color(0xFFE98C60),
    onAccent = Color(0xFF2B1308),
    accentContainer = Color(0xFF3B2217),
    onAccentContainer = Color(0xFFF7D8C4),
    warning = Color(0xFFE6B45E),
    error = Color(0xFFEF8F82),
    textPrimary = Color(0xFFF2EFE4),
    textSecondary = Color(0xFFC7CEC3),
    textTertiary = Color(0xFF9BA79C),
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
    inactiveTrack = Color(0xFFA4BAAB),
    accent = Color(0xFF2F6B53),
    onAccent = Color(0xFFF4FAF4),
    accentContainer = Color(0xFFD3E4D8),
    onAccentContainer = Color(0xFF143424),
    warning = Color(0xFF7D5200),
    error = Color(0xFFB3261E),
    textPrimary = Color(0xFF1D2420),
    textSecondary = Color(0xFF4E5A52),
    textTertiary = Color(0xFF556159),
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
    inactiveTrack = Color(0xFFC49FAC),
    accent = Color(0xFF8E3B5B),
    onAccent = Color(0xFFFFF5F8),
    accentContainer = Color(0xFFF0D6DF),
    onAccentContainer = Color(0xFF4A1529),
    warning = Color(0xFF7D5200),
    error = Color(0xFFB3261E),
    textPrimary = Color(0xFF241B1E),
    textSecondary = Color(0xFF5A4A50),
    textTertiary = Color(0xFF66575D),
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
    inactiveTrack = Color(0xFF6E4852),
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
    /** 字幕实时预览的固定深色底。 */
    val SubtitlePreviewBackground = Color.Black

    /** 白色主播放圆上的深色图标。 */
    val PlayIconInk = Color(0xFF14120F)

    /** 媒体缩略图上的进度条底轨：55% 黑，在纯白缩略图上与白填充对比约 4.74:1。 */
    val ProgressTrack = Color.Black.copy(alpha = 0.55f)

    /** 媒体缩略图上的进度条填充：固定白，与深色底轨对比不低于 3:1。 */
    val ProgressFill = Color.White

    /** 时长角标底色：64% 黑，固定白字在其上对比度不低于 4.5:1。 */
    val BadgeScrim = Color.Black.copy(alpha = 0.64f)

    /** 视频进度条深色轨道：36% 白，叠在最亮 80% 黑底栏遮罩合成底上仍保持 ≥3:1 非文本对比。 */
    val ScrubTrack = Color.White.copy(alpha = 0.36f)

    /** 视频进度条深色缓冲轨道：58% 白，与 ScrubTrack 形成可辨层级。 */
    val ScrubBufferedTrack = Color.White.copy(alpha = 0.58f)

    /** 拖动时滑块外圈光晕透明度：24% 当前遮罩强调色，由调用方着色。 */
    const val ScrubThumbHaloAlpha: Float = 0.24f

    /** 播放器锁定态解锁按钮底遮罩：72% 黑，白色图标在亮画面上仍 ≥4.5:1。 */
    val LockUnlockButtonScrim = Color.Black.copy(alpha = 0.72f)

    /** 播放器锁定态提示胶囊底遮罩：72% 黑，白色提示文字在亮画面上仍 ≥4.5:1。 */
    val LockHintScrim = Color.Black.copy(alpha = 0.72f)

    /** 播放器锁定态徽标底遮罩：66% 黑，白色次级图标在亮画面上仍 ≥4.5:1。 */
    val LockBadgeScrim = Color.Black.copy(alpha = 0.66f)

    /** 媒体遮罩上的主文字与次级文字固定色。 */
    val OverlayTextPrimary = Color.White
    val OverlayTextSecondary = Color.White.copy(alpha = 0.78f)

    /** 媒体暗遮罩上的主按钮底色与内容色：全主题固定白底 + 深墨内容，边界与文字 ≥4.5:1。 */
    val OverlayPrimaryBackground = Color.White
    val OverlayPrimaryContent = PlayIconInk

    /** 视频画面透明覆盖层上的 72dp 主播放键底色：82% 白覆盖层，配合 PlayIconInk 图标。 */
    val OverlayPlayButtonBackground = Color.White.copy(alpha = 0.82f)

    /**
     * 首页继续观看 Hero 的四段黑遮罩色标（位置 0..1 → alpha）。
     * 顶部 ≥0.65、正文区 ≥0.75 且自顶向下单调加深；在纯白/中灰/纯黑缩略图合成后，
     * 白字与 overlayAccent/overlayWarning 仍保持 ≥4.5:1。
     */
    val HeroScrimStops: List<Pair<Float, Float>> = listOf(
        0f to 0.70f,
        0.30f to 0.76f,
        0.60f to 0.86f,
        1f to 0.94f,
    )

    /**
     * 视频顶栏遮罩色标（位置 0..1 → alpha）：操作行与竖排标题区最低 0.66 黑，
     * 纯白标题/路径在白帧上仍保持 ≥4.5:1 对比度。
     */
    val TopBarScrimStops: List<Pair<Float, Float>> = listOf(
        0f to 0.86f,
        0.80f to 0.78f,
        1f to 0.66f,
    )

    /**
     * 视频底部控制栏遮罩色标：上沿 8% 内快速过渡到 0.80 黑，
     * 进度条/时间/工具按钮所在区域保持 ≥0.80 黑，白字与白填充均达标。
     */
    val BottomBarScrimStops: List<Pair<Float, Float>> = listOf(
        0f to 0.0f,
        0.08f to 0.80f,
        0.40f to 0.88f,
        1f to 0.92f,
    )

    /** 常驻标题遮罩色标：文件名与路径区最低 0.68 黑。 */
    val PersistentTitleScrimStops: List<Pair<Float, Float>> = listOf(
        0f to 0.86f,
        0.80f to 0.78f,
        1f to 0.68f,
    )
}

private const val OverlayTextMinimumContrast = 4.55

private fun relativeLuminance(color: Color): Double {
    fun channel(value: Float): Double {
        val linear = value.toDouble()
        return if (linear <= 0.04045) linear / 12.92 else ((linear + 0.055) / 1.055).pow(2.4)
    }
    return 0.2126 * channel(color.red) + 0.7152 * channel(color.green) + 0.0722 * channel(color.blue)
}

private fun contrastRatio(first: Color, second: Color): Double {
    val firstLuminance = relativeLuminance(first)
    val secondLuminance = relativeLuminance(second)
    return (maxOf(firstLuminance, secondLuminance) + 0.05) /
        (minOf(firstLuminance, secondLuminance) + 0.05)
}

private fun lighten(color: Color, fraction: Float): Color = Color(
    red = color.red + (1f - color.red) * fraction,
    green = color.green + (1f - color.green) * fraction,
    blue = color.blue + (1f - color.blue) * fraction,
    alpha = color.alpha,
)

/** 以 Hero 遮罩最低 alpha 叠在纯白缩略图上的最亮合成底作为暗底前景的最坏情况。 */
private fun overlayWorstBackdrop(): Color {
    val minAlpha = MediaOverlayTokens.HeroScrimStops.minOf { it.second }
    val channel = 1f - minAlpha
    return Color(red = channel, green = channel, blue = channel, alpha = 1f)
}

private fun ensureOverlayContrast(color: Color, minimumRatio: Double): Color {
    val backdrop = overlayWorstBackdrop()
    if (contrastRatio(color, backdrop) >= minimumRatio) return color
    var low = 0f
    var high = 1f
    repeat(20) {
        val middle = (low + high) / 2f
        if (contrastRatio(lighten(color, middle), backdrop) >= minimumRatio) {
            high = middle
        } else {
            low = middle
        }
    }
    return lighten(color, high)
}

/** 系统高对比度文字模式下的配色增强：淡化色并入主文字，边框提升到可感知对比度。 */
fun AppColors.withHighContrast(enabled: Boolean): AppColors =
    if (!enabled) {
        this
    } else {
        copy(
            textSecondary = textPrimary,
            textTertiary = textPrimary,
            outline = textPrimary,
            borderSubtle = textPrimary,
            accentContainer = surfaceHigh,
            onAccentContainer = textPrimary,
        )
    }

/** 交互控件边框色：使用 textTertiary 保证对背景/表面层 ≥3:1 非文本对比度。 */
val AppColors.controlBorder: Color
    get() = textTertiary

/** 缩略图加载占位图标的低强调前景：textTertiary 55% 叠加，仅作装饰不承载信息。 */
val AppColors.thumbnailPlaceholderIcon: Color
    get() = textTertiary.copy(alpha = 0.55f)

/** 媒体遮罩上的强调色：浅色主题用白，深色主题保留色相并在最坏遮罩合成底上提亮至 ≥4.5:1。 */
fun AppColors.overlayAccent(darkBackground: Boolean): Color =
    if (!darkBackground) {
        accent
    } else {
        ensureOverlayContrast(if (isLight) Color.White else accent, OverlayTextMinimumContrast)
    }

/** 媒体遮罩上的警告/定时激活色：浅色主题用白，深色主题保留色相并在最坏遮罩合成底上提亮至 ≥4.5:1。 */
fun AppColors.overlayWarning(darkBackground: Boolean): Color =
    if (!darkBackground) {
        warning
    } else {
        ensureOverlayContrast(if (isLight) Color.White else warning, OverlayTextMinimumContrast)
    }

/** 纯黑 OLED：纯黑背景与高对比浅色强调，适合夜间省电场景。 */
val AmoledBlackPalette = AppColors(
    isLight = false,
    background = Color(0xFF000000),
    surface = Color(0xFF0A0A0B),
    surfaceElevated = Color(0xFF151517),
    surfaceHigh = Color(0xFF242428),
    outline = Color(0xFF3F3F46),
    borderSubtle = Color(0xFF2A2A2E),
    inactiveTrack = Color(0xFF909092),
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

private const val InversePrimaryMinimumContrast = 4.6

/**
 * Snackbar 操作色推导：以主题 accent 为色相起点，朝白（暗底）或黑（亮底）混色，
 * 直到对 inverseSurface 达到非文本对比要求，避免与正文 inverseOnSurface 同色而失去操作辨识度。
 */
private fun inversePrimaryFor(inverseSurface: Color, accent: Color): Color {
    if (contrastRatio(accent, inverseSurface) >= InversePrimaryMinimumContrast) return accent
    val target = if (relativeLuminance(inverseSurface) < 0.5) Color.White else Color.Black
    var low = 0f
    var high = 1f
    repeat(20) {
        val middle = (low + high) / 2f
        if (contrastRatio(mixColors(accent, target, middle), inverseSurface) >= InversePrimaryMinimumContrast) {
            high = middle
        } else {
            low = middle
        }
    }
    return mixColors(accent, target, high)
}

private const val SecondaryContainerAccentRatio = 0.22f
private const val TertiaryContainerWarningRatio = 0.18f
private const val ErrorContainerLightRatio = 0.16f
private const val ErrorContainerDarkRatio = 0.22f

private fun mixColors(base: Color, overlay: Color, overlayRatio: Float): Color {
    val ratio = overlayRatio.coerceIn(0f, 1f)
    return Color(
        red = base.red + (overlay.red - base.red) * ratio,
        green = base.green + (overlay.green - base.green) * ratio,
        blue = base.blue + (overlay.blue - base.blue) * ratio,
        alpha = 1f,
    )
}

fun AppColors.toColorScheme(): ColorScheme {
    val base = if (isLight) lightColorScheme() else darkColorScheme()
    val secondaryContainerColor = mixColors(surfaceHigh, accent, SecondaryContainerAccentRatio)
    val tertiaryContainerColor = mixColors(surfaceHigh, warning, TertiaryContainerWarningRatio)
    val errorContainerColor = if (isLight) {
        mixColors(surfaceElevated, error, ErrorContainerLightRatio)
    } else {
        mixColors(surfaceHigh, error, ErrorContainerDarkRatio)
    }
    val onErrorColor = if (isLight) onAccent else background
    return base.copy(
        primary = accent,
        onPrimary = onAccent,
        primaryContainer = accentContainer,
        onPrimaryContainer = onAccentContainer,
        secondary = accent,
        onSecondary = onAccent,
        secondaryContainer = secondaryContainerColor,
        onSecondaryContainer = textPrimary,
        tertiary = warning,
        onTertiary = if (isLight) onAccent else background,
        tertiaryContainer = tertiaryContainerColor,
        onTertiaryContainer = textPrimary,
        background = background,
        onBackground = textPrimary,
        surface = surface,
        onSurface = textPrimary,
        surfaceVariant = surfaceElevated,
        onSurfaceVariant = textSecondary,
        surfaceTint = surface,
        inverseSurface = textPrimary,
        inverseOnSurface = background,
        inversePrimary = inversePrimaryFor(inverseSurface = textPrimary, accent = accent),
        surfaceDim = if (isLight) surfaceElevated else background,
        surfaceBright = if (isLight) surface else surfaceHigh,
        surfaceContainerLowest = background,
        surfaceContainerLow = surface,
        surfaceContainer = surface,
        surfaceContainerHigh = surfaceElevated,
        surfaceContainerHighest = surfaceHigh,
        outline = controlBorder,
        outlineVariant = borderSubtle,
        error = error,
        onError = onErrorColor,
        errorContainer = errorContainerColor,
        onErrorContainer = textPrimary,
        scrim = Color.Black,
    )
}
