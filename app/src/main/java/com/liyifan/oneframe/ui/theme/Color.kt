/*
[INPUT]: 依赖 androidx.compose.material3.darkColorScheme/lightColorScheme/ColorScheme、androidx.compose.ui.graphics.Color、androidx.compose.runtime 的 CompositionLocal；依赖 domain.AppThemeId
[OUTPUT]: 导出 AppColors（含 isLight、borderSubtle、高对比 inactiveTrack 未激活轨道、audioProgressTrack/audioProgressBuffered/audioProgressFill 音频页进度 token 与 inactiveTrackSeparator 双色分隔派生色）、九套主题调色板（锌白石墨/锌夜石墨/宣纸朱砂/墨夜鎏金/松烟柿渋/月白竹青/藕粉梅子/夜莓酒红/纯黑 OLED）、MediaOverlayTokens（媒体遮罩固定色：SubtitlePreviewBackground 字幕预览中灰暖调纯色底 #5E5953、PlayIconInk、ProgressTrack、ProgressFill、BadgeScrim、ScrubTrack 38% 白、ScrubBufferedTrack 88% 白、ScrubFill 纯白、ScrubThumbHaloAlpha、HudTrack 44% 白、HudFill 纯白、LockUnlockButtonScrim、LockHintScrim、LockBadgeScrim、OverlayTextPrimary/Secondary/OverlayTextMuted 64% 白、OverlayTextEmphasized 86% 白、OverlayIconSecondary 88% 白、OverlayPillScrim 78% 黑、ControlOverlayDim 30% 黑、AbLoopHighlight 35% 白、IncognitoBadgeScrim 68% 黑、LockOverlayScrim 82% 黑、StateViewScrim 70% 黑、StateViewScrimDense 84% 黑、HeroScrimStops、TopBarScrimStops、BottomBarScrimStops、PersistentTitleScrimStops、OverlayPrimary*、OverlayPlayButtonBackground，以及固定透明度派生函数 scrimColors/disabledOverlayTint/emphasizedOverlayText/scrubThumbHalo/abLoopHighlight）、AppColors.overlayAccent/overlayWarning（暗底对比度保证）、controlBorder（交互控件边框 ≥3:1）、thumbnailPlaceholderIcon（不透明 textTertiary 占位图标，对 surfaceElevated ≥3:1）、themePreviewPrimaryLine/themePreviewSecondaryLine（迷你样张 90%/80% 固定透明度派生线条）、hiddenLabelSlotColor（输入框隐藏标签槽完全透明占位）、errorContainerColor（不透明错误容器派生色，对 background/surface/surfaceElevated/surfaceHigh ≥3:1 且与 toColorScheme.errorContainer 同源）、playerAudioSeekBarColors 音频进度派生配色、withHighContrast（系统高对比度文字增强）、LocalAppColors、appColors 与 AppColors.toColorScheme 扩展（outline 映射 controlBorder，secondary/tertiary 容器由调色板混合派生，errorContainer 取 errorContainerColor，onErrorContainer 复用 onError 反色，inversePrimary 由 accent 朝高亮/压暗目标混色至对 inverseSurface ≥4.5:1 且不复用正文 onAccent）
[POS]: ui/theme 的唯一配色真相源与派生色唯一构造点。浅色主题使用 lightColorScheme、深色主题使用 darkColorScheme；全部主题不包含蓝色系，三级文字、强调色与警告/错误色在各自背景上均达到 WCAG AA 4.5:1；inactiveTrack、thumbnailPlaceholderIcon 与 errorContainerColor 对 surface/background/surfaceElevated ≥3:1，errorContainerColor 对 surfaceHigh ≥3:1，音频页与媒体遮罩进度 token 全部按最坏合成底校准至 ≥3:1；固定透明度派生色（themePreview*Line、scrimColors、disabledOverlayTint、emphasizedOverlayText、scrubThumbHalo、abLoopHighlight）全部在此定义，界面不得再调用 copy(alpha = …)。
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
    /**
     * 滑块与线性进度条未激活轨道：对 surface/background/surfaceElevated ≥3:1 的高对比中性色。
     * 6 套主题 accent/surface <9:1，数学上不存在同时与 accent 和 surface ≥3:1 的单一实色；
     * 因此轨道取满足表面对比的边界亮度并保持低彩度，与 accent 以亮度差和彩度差区分；
     * AppLinearProgress 另以 inactiveTrackSeparator（=surface）在已播与未激活之间绘制分隔带，
     * 使分隔带对 accent 与 inactiveTrack 均 ≥3:1，形成双色轨道。
     */
    val inactiveTrack: Color,
    /** 音频页非遮罩进度条底轨：与 inactiveTrack 同值，对 surface/background/surfaceElevated ≥3:1。 */
    val audioProgressTrack: Color,
    /** 音频页缓冲段：对底轨 ≥3:1 且对 surface/background ≥3:1 的中性高对比色。 */
    val audioProgressBuffered: Color,
    /** 音频页已播段：保持 accent 色相并按需压暗/提亮至对底轨 ≥3:1、对表面 ≥3:1。 */
    val audioProgressFill: Color,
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
    inactiveTrack = Color(0xFF8C8C8E),
    audioProgressTrack = Color(0xFF8C8C8E),
    audioProgressBuffered = Color(0xFF3D3D44),
    audioProgressFill = Color(0xFF18181B),
    accent = Color(0xFF18181B),
    onAccent = Color(0xFFFAFAFA),
    accentContainer = Color(0xFFE4E4E7),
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
    inactiveTrack = Color(0xFF666667),
    audioProgressTrack = Color(0xFF666667),
    audioProgressBuffered = Color(0xFFD4D4D8),
    audioProgressFill = Color(0xFFFAFAFA),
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
    inactiveTrack = Color(0xFF86807A),
    audioProgressTrack = Color(0xFF86807A),
    audioProgressBuffered = Color(0xFF38332C),
    audioProgressFill = Color(0xFF270C08),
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
    inactiveTrack = Color(0xFF6F6B65),
    audioProgressTrack = Color(0xFF6F6B65),
    audioProgressBuffered = Color(0xFFD1C9B8),
    audioProgressFill = Color(0xFFF9F1E5),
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
    inactiveTrack = Color(0xFF73756F),
    audioProgressTrack = Color(0xFF73756F),
    audioProgressBuffered = Color(0xFFD3D8CD),
    audioProgressFill = Color(0xFFFFFFFF),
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
    inactiveTrack = Color(0xFF828683),
    audioProgressTrack = Color(0xFF828683),
    audioProgressBuffered = Color(0xFF313934),
    audioProgressFill = Color(0xFF0D1D17),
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
    inactiveTrack = Color(0xFF878283),
    audioProgressTrack = Color(0xFF878283),
    audioProgressBuffered = Color(0xFF3F3237),
    audioProgressFill = Color(0xFF281019),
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
    inactiveTrack = Color(0xFF6F6A6B),
    audioProgressTrack = Color(0xFF6F6A6B),
    audioProgressBuffered = Color(0xFFD3C6CA),
    audioProgressFill = Color(0xFFFAEEF1),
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
    /**
     * 字幕实时预览的中灰暖调纯色画面底：白色文字对底色约 6.93:1、黄/琥珀约 5.68/4.91:1、
     * 绿约 5.16:1，黑色描边约 3.03:1，白字与黑色描边均可辨，透明底与描边预设无需渐变即可区分。
     */
    val SubtitlePreviewBackground = Color(0xFF5E5953)

    /** 白色主播放圆上的深色图标。 */
    val PlayIconInk = Color(0xFF14120F)

    /** 媒体缩略图上的进度条底轨：55% 黑，在纯白缩略图上与白填充对比约 4.74:1。 */
    val ProgressTrack = Color.Black.copy(alpha = 0.55f)

    /** 媒体缩略图上的进度条填充：固定白，与深色底轨对比不低于 3:1。 */
    val ProgressFill = Color.White

    /** 时长角标底色：64% 黑，固定白字在其上对比度不低于 4.5:1。 */
    val BadgeScrim = Color.Black.copy(alpha = 0.64f)

    /**
     * 视频进度条深色底轨：38% 白，叠在最亮白帧 + 最低 80% 黑底栏遮罩合成底（#333333）上
     * 对比约 3.22:1，满足非文本 3:1。
     */
    val ScrubTrack = Color.White.copy(alpha = 0.38f)

    /**
     * 视频进度条深色缓冲轨道：88% 白，与 ScrubTrack 合成后对比约 3.16:1，
     * 并在最坏白帧 + 底栏遮罩下对画面保持 ≥3:1。
     */
    val ScrubBufferedTrack = Color.White.copy(alpha = 0.88f)

    /**
     * 视频进度条已播填充：固定纯白，对 ScrubTrack（最坏合成底上）对比约 3.92:1；
     * 暗色主题不再使用主题强调色作为填充，避免 accent 与高对比底轨不足 3:1。
     */
    val ScrubFill = Color.White

    /**
     * 播放器 HUD 进度条底轨：44% 白，叠在 78% 黑 HUD 胶囊底 + 最坏纯白帧合成底（#383838）上
     * 对比约 3.65:1；与 HudFill 纯白对比约 3.21:1，九套主题通用。
     */
    val HudTrack = Color.White.copy(alpha = 0.44f)

    /** 播放器 HUD 进度条填充：固定纯白，对底轨与最坏 HUD 合成底均 ≥3:1。 */
    val HudFill = Color.White

    /** HUD 进度条兼容别名（与 HudTrack/HudFill 同源）。 */
    val HudProgressTrack = HudTrack
    val HudProgressFill = HudFill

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

    /** 视频底栏次级文字：64% 白，叠在最低 80% 黑底栏遮罩与纯白画面合成底上对比 ≥4.5:1。 */
    val OverlayTextMuted = Color.White.copy(alpha = 0.64f)

    /** 视频步进按钮等强调标签：86% 白，高于 OverlayTextSecondary 的次级层级。 */
    val OverlayTextEmphasized = Color.White.copy(alpha = 0.86f)

    /** 视频遮罩上的次级图标与按钮着色：88% 白，对遮罩合成底 ≥3:1。 */
    val OverlayIconSecondary = Color.White.copy(alpha = 0.88f)

    /** 播放器 HUD 胶囊、手势提示与长按倍速胶囊底：78% 黑，白字在纯白画面上 ≥4.5:1。 */
    val OverlayPillScrim = Color.Black.copy(alpha = 0.78f)

    /** 视频控制层出现时的全屏弱化遮罩：30% 黑，保留画面同时提亮前景白字。 */
    val ControlOverlayDim = Color.Black.copy(alpha = 0.30f)

    /** 播放器 A-B 循环区间高亮：35% 白，叠在画面上标示循环区间并保留画面细节。 */
    val AbLoopHighlight = Color.White.copy(alpha = 0.35f)

    /** 视频无痕播放徽标底：68% 黑，白字在纯白画面上 ≥4.5:1。 */
    val IncognitoBadgeScrim = Color.Black.copy(alpha = 0.68f)

    /** 播放器锁定浮层全屏遮罩：82% 黑，白图标与提示文字在亮画面上仍 >9:1。 */
    val LockOverlayScrim = Color.Black.copy(alpha = 0.82f)

    /** 播放终态遮罩：70% 黑，配合表面卡片与白字保持可读。 */
    val StateViewScrim = Color.Black.copy(alpha = 0.70f)

    /** 播放错误遮罩加重档：84% 黑，强调不可用状态并压暗画面干扰。 */
    val StateViewScrimDense = Color.Black.copy(alpha = 0.84f)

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

    /** 将遮罩色标（位置→alpha）转换为纯黑半透明色标；Hero/顶栏/底栏/常驻标题遮罩统一入口。 */
    fun scrimColors(stops: List<Pair<Float, Float>>): List<Pair<Float, Color>> =
        stops.map { (position, alpha) -> position to Color.Black.copy(alpha = alpha) }

    /** 遮罩禁用图标着色：保留着色 RGB，透明度固定为 OverlayTextMuted 的 64%。 */
    fun disabledOverlayTint(tint: Color): Color =
        tint.copy(alpha = OverlayTextMuted.alpha)

    /** 遮罩强调文字/步长着色：保留前景 RGB，透明度固定为 OverlayTextEmphasized 的 86%。 */
    fun emphasizedOverlayText(foreground: Color): Color =
        foreground.copy(alpha = OverlayTextEmphasized.alpha)

    /** 拖动时滑块外圈光晕着色：保留遮罩强调 RGB，透明度固定为 ScrubThumbHaloAlpha 的 24%。 */
    fun scrubThumbHalo(accent: Color): Color =
        accent.copy(alpha = ScrubThumbHaloAlpha)

    /** A-B 循环区间高亮着色：保留标记 RGB，透明度固定为 AbLoopHighlight 的 35%。 */
    fun abLoopHighlight(markerColor: Color): Color =
        markerColor.copy(alpha = AbLoopHighlight.alpha)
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

private val ControlBorderCache = java.util.concurrent.ConcurrentHashMap<AppColors, Color>()

/**
 * 交互控件边框色：从 textTertiary 向表面色回混至对 surfaceElevated 约 3.2:1，
 * 既满足 WCAG 非文本 ≥3:1，又避免直接使用 textTertiary 形成过重的深色粗边；结果按调色板缓存。
 */
val AppColors.controlBorder: Color
    get() = ControlBorderCache.getOrPut(this) {
        blendColorToContrast(surfaceHigh, textTertiary, 3.2)
    }

/**
 * 双色进度轨道分隔带：取 surface，使已播 accent 与未激活 inactiveTrack 之间形成 1dp 表面色间隙。
 * accent/surface 与 inactiveTrack/surface 均已门禁 ≥3:1，因此分隔带对两侧颜色均 ≥3:1；
 * 用于数学上无法以单一实色同时满足 accent 与 surface ≥3:1 的主题（accent/surface <9:1）。
 */
val AppColors.inactiveTrackSeparator: Color
    get() = surface

private const val PlayerAudioSeekStepContrast = 3.0

/** 将 base 朝 target 混色直到与 base 达到目标对比度（按亮度单调二分）。 */
private fun blendColorToContrast(
    base: Color,
    target: Color,
    minimumRatio: Double,
): Color {
    if (contrastRatio(base, target) <= minimumRatio) return target
    var low = 0f
    var high = 1f
    repeat(24) {
        val middle = (low + high) / 2f
        if (contrastRatio(mixColors(base, target, middle), base) >= minimumRatio) {
            high = middle
        } else {
            low = middle
        }
    }
    return mixColors(base, target, high)
}

/**
 * 音频页进度条高对比派生配色：PlayerSeekBar 读取 surfaceHigh（底轨）、controlBorder→textTertiary（缓冲轨）
 * 与 accent（已播/滑块）；以背景与 textPrimary 为两端，底轨对背景 3.05:1、缓冲对底轨 3.05:1、
 * 已播（textPrimary）对底轨 ≥4.6:1，缓冲与已播保持 ≥1.5:1 层级。
 */
val AppColors.playerAudioSeekBarColors: AppColors
    get() {
        val track = blendColorToContrast(
            base = background,
            target = textPrimary,
            minimumRatio = PlayerAudioSeekStepContrast,
        )
        val buffered = blendColorToContrast(
            base = track,
            target = textPrimary,
            minimumRatio = PlayerAudioSeekStepContrast,
        )
        return copy(
            surfaceHigh = track,
            textTertiary = buffered,
            accent = textPrimary,
        )
    }

/** 缩略图加载占位图标前景：不透明 textTertiary，对 surfaceElevated ≥3:1（九套主题）。 */
val AppColors.thumbnailPlaceholderIcon: Color
    get() = textTertiary

private const val ThemePreviewPrimaryLineAlpha = 0.9f
private const val ThemePreviewSecondaryLineAlpha = 0.8f

/** 输入框隐藏标签槽占位色：与标签同色相的完全透明色，仅占位保持高度稳定，不产生视觉。 */
val AppColors.hiddenLabelSlotColor: Color
    get() = textSecondary.copy(alpha = 0f)

/** 主题迷你样张主线条：textPrimary 固定 90% 透明度，绘制在调色板背景上。 */
val AppColors.themePreviewPrimaryLine: Color
    get() = textPrimary.copy(alpha = ThemePreviewPrimaryLineAlpha)

/** 主题迷你样张次线条：textSecondary 固定 80% 透明度，绘制在调色板背景上。 */
val AppColors.themePreviewSecondaryLine: Color
    get() = textSecondary.copy(alpha = ThemePreviewSecondaryLineAlpha)

/** 错误容器底色：不透明派生色，对 background/surface/surfaceElevated/surfaceHigh ≥3:1，与 toColorScheme.errorContainer 同源。 */
val AppColors.errorContainerColor: Color
    get() = if (isLight) {
        mixColors(surfaceElevated, error, ErrorContainerLightRatio)
    } else {
        mixColors(surfaceHigh, error, ErrorContainerDarkRatio)
    }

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
    inactiveTrack = Color(0xFF646464),
    audioProgressTrack = Color(0xFF646464),
    audioProgressBuffered = Color(0xFFD4D4D8),
    audioProgressFill = Color(0xFFFAFAFA),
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
private const val ErrorContainerLightRatio = 0.84f
private const val ErrorContainerDarkRatio = 0.72f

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
        onErrorContainer = onErrorColor,
        scrim = Color.Black,
    )
}
