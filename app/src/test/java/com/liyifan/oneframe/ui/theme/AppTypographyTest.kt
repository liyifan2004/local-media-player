/*
[INPUT]: 依赖 JUnit 4；依赖 ui.theme.AppTypography 与 androidx.compose.ui.text.font.FontFamily、FontWeight、ui.unit.sp
[OUTPUT]: 导出 AppTypographyTest（12 个在用字体角色字号、行高、字重、标题字距与 12sp 及以下 Medium 字重门禁）
[POS]: ui/theme 的字体阶梯门禁。避免未定义角色回落 Material3 默认巨型字号、混入其他字体族或在 14sp 上堆叠多个角色。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.theme

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AppTypographyTest {
    private data class Expected(
        val name: String,
        val style: TextStyle,
        val fontSize: TextUnit,
        val lineHeight: TextUnit,
        val weight: FontWeight,
    )

    private val expectations = listOf(
        Expected("displaySmall", AppTypography.displaySmall, 36.sp, 44.sp, FontWeight.SemiBold),
        Expected("headlineMedium", AppTypography.headlineMedium, 28.sp, 36.sp, FontWeight.SemiBold),
        Expected("headlineSmall", AppTypography.headlineSmall, 24.sp, 32.sp, FontWeight.SemiBold),
        Expected("titleLarge", AppTypography.titleLarge, 20.sp, 28.sp, FontWeight.SemiBold),
        Expected("titleMedium", AppTypography.titleMedium, 17.sp, 24.sp, FontWeight.SemiBold),
        Expected("titleSmall", AppTypography.titleSmall, 15.sp, 22.sp, FontWeight.SemiBold),
        Expected("bodyLarge", AppTypography.bodyLarge, 16.sp, 24.sp, FontWeight.Normal),
        Expected("bodyMedium", AppTypography.bodyMedium, 14.sp, 21.sp, FontWeight.Normal),
        Expected("bodySmall", AppTypography.bodySmall, 13.sp, 18.sp, FontWeight.Normal),
        Expected("labelLarge", AppTypography.labelLarge, 14.sp, 20.sp, FontWeight.SemiBold),
        Expected("labelMedium", AppTypography.labelMedium, 12.sp, 16.sp, FontWeight.Medium),
        Expected("labelSmall", AppTypography.labelSmall, 11.sp, 14.sp, FontWeight.Medium),
    )

    @Test
    fun typography_roles_follow_the_design_ladder() {
        expectations.forEach { expected ->
            assertEquals("${expected.name} 字体族必须使用 AppFontFamily", FontFamily.SansSerif, expected.style.fontFamily)
            assertEquals("${expected.name} 字号", expected.fontSize, expected.style.fontSize)
            assertEquals("${expected.name} 行高", expected.lineHeight, expected.style.lineHeight)
            assertEquals("${expected.name} 字重", expected.weight, expected.style.fontWeight)
        }
    }

    @Test
    fun heading_roles_use_zero_letter_spacing() {
        val headingStyles = listOf(
            "displaySmall" to AppTypography.displaySmall,
            "headlineMedium" to AppTypography.headlineMedium,
            "headlineSmall" to AppTypography.headlineSmall,
            "titleLarge" to AppTypography.titleLarge,
            "titleMedium" to AppTypography.titleMedium,
            "titleSmall" to AppTypography.titleSmall,
        )
        headingStyles.forEach { (name, style) ->
            assertEquals("$name 标题字距必须为 0sp", 0.sp, style.letterSpacing)
        }
    }

    @Test
    fun small_labels_never_use_semibold() {
        val smallLabels = listOf(
            "labelMedium" to AppTypography.labelMedium,
            "labelSmall" to AppTypography.labelSmall,
        )
        smallLabels.forEach { (name, style) ->
            assertTrue(
                "$name 字号 ${style.fontSize} 在 12sp 及以下不得使用 SemiBold",
                style.fontSize.value <= 12f && style.fontWeight != FontWeight.SemiBold,
            )
        }
    }
}
