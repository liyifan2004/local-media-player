/*
[INPUT]: 依赖 androidx.compose.material3.Typography、Shapes、androidx.compose.ui.text.TextStyle、FontFamily、FontWeight、sp 与 foundation.shape.RoundedCornerShape；依赖 domain.FontScalePolicy
[OUTPUT]: 导出 AppTypography、AppShapes、TabularNumberFeature、TextStyle.tabular()、TV 字号倍率常量与 computeCombinedFontScale(systemFontScale, themeFontScale, television)
[POS]: ui/theme 的字体层级、数字对齐、圆角形状与 TV 字号策略唯一真相源。AppTypography 定义 12 个在用字体角色（displaySmall 36/44、headlineMedium 28/36、headlineSmall 24/32、titleLarge 20/28、titleMedium 17/24、titleSmall 15/22、bodyLarge 16/24、bodyMedium 14/21、bodySmall 13/18、labelLarge 14/20、labelMedium 12/16、labelSmall 11/14），全部使用 AppFontFamily；标题统一 SemiBold，12sp 及以下标签只用 Medium，全部标题字距归零，时间与数字统一等宽数字特性；AppShapes 映射组件圆角阶梯 extraSmall 8 / small 12 / medium 16 / large 24（extraLarge 与 large 同为 24 供 Material3 弹层槽位使用）；TV 设备在应用倍率之上叠加 1.2× 字号并受总倍率 2.0× 封顶，触屏手机保持原倍率。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.liyifan.oneframe.domain.FontScalePolicy

/** TV 10-foot 字号在应用倍率之上额外放大的倍率。 */
internal const val TELEVISION_FONT_SCALE_MULTIPLIER: Float = 1.2f

/** 系统字体缩放、应用倍率与 TV 倍率叠加后的总上限，避免撑破固定 dp 布局。 */
internal const val MAX_COMBINED_FONT_SCALE: Float = 2.0f

/** 计算最终字体倍率：仅 TV 叠加 1.2×，其余设备保持 FontScalePolicy 夹取后的原行为。 */
internal fun computeCombinedFontScale(
    systemFontScale: Float,
    themeFontScale: Float,
    television: Boolean,
): Float {
    val safeSystemFontScale = if (systemFontScale.isFinite()) systemFontScale else 1f
    val themeMultiplier = if (television) TELEVISION_FONT_SCALE_MULTIPLIER else 1f
    return (safeSystemFontScale * FontScalePolicy.clampedThemeScale(themeFontScale) * themeMultiplier)
        .coerceAtMost(MAX_COMBINED_FONT_SCALE)
}

private val AppFontFamily = FontFamily.SansSerif

/** 等宽数字特性：防止播放时间、时长与倍速数值在刷新时左右跳动。 */
const val TabularNumberFeature: String = "tnum"

fun TextStyle.tabular(): TextStyle = copy(fontFeatureSettings = TabularNumberFeature)

val AppTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = AppFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 36.sp,
        lineHeight = 44.sp,
        letterSpacing = 0.sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = AppFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 28.sp,
        lineHeight = 36.sp,
        letterSpacing = 0.sp,
    ),
    headlineSmall = TextStyle(
        fontFamily = AppFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp,
        lineHeight = 32.sp,
        letterSpacing = 0.sp,
    ),
    titleLarge = TextStyle(
        fontFamily = AppFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 28.sp,
        letterSpacing = 0.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = AppFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 17.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.sp,
    ),
    titleSmall = TextStyle(
        fontFamily = AppFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = AppFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.1.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = AppFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 21.sp,
        letterSpacing = 0.1.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = AppFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.2.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = AppFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = AppFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.2.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = AppFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.3.sp,
    ),
)

val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(AppComponentTokens.ShapeCornerRadiusExtraSmall),
    small = RoundedCornerShape(AppComponentTokens.ShapeCornerRadiusSmall),
    medium = RoundedCornerShape(AppComponentTokens.ShapeCornerRadiusMedium),
    large = RoundedCornerShape(AppComponentTokens.ShapeCornerRadiusLarge),
    extraLarge = RoundedCornerShape(AppComponentTokens.ShapeCornerRadiusExtraLarge),
)
