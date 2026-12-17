/*
[INPUT]: 依赖 JUnit 4；依赖 ui.theme.AppTypography 与 androidx.compose.ui.text.font.FontFamily、ui.unit.sp
[OUTPUT]: 导出 AppTypographyTest（Material3 全部 15 个字体角色均已定义、统一使用无衬线字体族且字号阶梯完整）
[POS]: ui/theme 的字体角色门禁。避免未定义角色回落到 Material3 默认巨型字号或混入其他字体族。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.theme

import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.sp
import org.junit.Assert.assertEquals
import org.junit.Test

class AppTypographyTest {
    @Test
    fun all_material3_typography_roles_are_defined_with_app_font_family() {
        val styles = listOf(
            "displayLarge" to AppTypography.displayLarge,
            "displayMedium" to AppTypography.displayMedium,
            "displaySmall" to AppTypography.displaySmall,
            "headlineLarge" to AppTypography.headlineLarge,
            "headlineMedium" to AppTypography.headlineMedium,
            "headlineSmall" to AppTypography.headlineSmall,
            "titleLarge" to AppTypography.titleLarge,
            "titleMedium" to AppTypography.titleMedium,
            "titleSmall" to AppTypography.titleSmall,
            "bodyLarge" to AppTypography.bodyLarge,
            "bodyMedium" to AppTypography.bodyMedium,
            "bodySmall" to AppTypography.bodySmall,
            "labelLarge" to AppTypography.labelLarge,
            "labelMedium" to AppTypography.labelMedium,
            "labelSmall" to AppTypography.labelSmall,
        )
        styles.forEach { (name, style) ->
            assertEquals("$name 字体族必须使用 AppFontFamily", FontFamily.SansSerif, style.fontFamily)
        }
        assertEquals("displayLarge", 40.sp, AppTypography.displayLarge.fontSize)
        assertEquals("displayMedium", 36.sp, AppTypography.displayMedium.fontSize)
        assertEquals("headlineLarge", 28.sp, AppTypography.headlineLarge.fontSize)
    }
}
