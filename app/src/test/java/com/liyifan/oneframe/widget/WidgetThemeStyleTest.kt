/*
[INPUT]: 依赖 JUnit 4、Compose Color/toArgb、R.drawable 挂件背景资源、domain.AppThemeId、ui.theme.toPalette 与主源码 widget.widgetThemeStyle/WidgetThemeStyle
[OUTPUT]: 导出 WidgetThemeStyleTest（九套主题映射唯一背景资源与调色板文字/进度底轨色、图标色与进度填充色高对比回退规则，2 个用例）
[POS]: test/widget 的挂件主题解析纯映射单测。锁定 widgetThemeStyle 对主题标识、背景 drawable 与各文字/图标/进度色的映射与对比度回退。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.widget

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.liyifan.oneframe.R
import com.liyifan.oneframe.domain.AppThemeId
import com.liyifan.oneframe.ui.theme.toPalette
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.pow

class WidgetThemeStyleTest {
    private fun expectedBackgroundDrawable(themeId: AppThemeId): Int = when (themeId) {
        AppThemeId.ZINC_LIGHT -> R.drawable.widget_background_zinc_light
        AppThemeId.ZINC_DARK -> R.drawable.widget_background_zinc_dark
        AppThemeId.PAPER_CINNABAR -> R.drawable.widget_background_paper_cinnabar
        AppThemeId.INK_GILT -> R.drawable.widget_background_ink_gilt
        AppThemeId.PINE_PERSIMMON -> R.drawable.widget_background_pine_persimmon
        AppThemeId.MOON_BAMBOO -> R.drawable.widget_background_moon_bamboo
        AppThemeId.ROSE_PLUM -> R.drawable.widget_background_rose_plum
        AppThemeId.NIGHT_BERRY -> R.drawable.widget_background_night_berry
        AppThemeId.AMOLED_BLACK -> R.drawable.widget_background_amoled_black
    }

    private fun relativeLuminance(color: Color): Double {
        fun channel(value: Float): Double {
            val linear = value.toDouble()
            return if (linear <= 0.04045) linear / 12.92 else ((linear + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * channel(color.red) + 0.7152 * channel(color.green) + 0.0722 * channel(color.blue)
    }

    private fun contrast(first: Color, second: Color): Double {
        val firstLuminance = relativeLuminance(first)
        val secondLuminance = relativeLuminance(second)
        return (maxOf(firstLuminance, secondLuminance) + 0.05) /
            (minOf(firstLuminance, secondLuminance) + 0.05)
    }

    @Test
    fun maps_all_nine_themes_to_unique_background_and_palette_colors() {
        val drawables = mutableSetOf<Int>()
        assertEquals(9, AppThemeId.entries.size)
        AppThemeId.entries.forEach { themeId ->
            val palette = themeId.toPalette()
            val style = widgetThemeStyle(themeId)
            assertEquals(themeId, style.themeId)
            assertEquals(expectedBackgroundDrawable(themeId), style.backgroundDrawableRes)
            drawables += style.backgroundDrawableRes
            assertEquals(palette.textPrimary.toArgb(), style.titleColor)
            assertEquals(palette.textSecondary.toArgb(), style.subtitleColor)
            assertEquals(palette.textTertiary.toArgb(), style.updatedColor)
            assertEquals(palette.inactiveTrack.toArgb(), style.progressTrackColor)
        }
        assertEquals("九套主题背景 drawable 不得复用", 9, drawables.size)
    }

    @Test
    fun icon_and_progress_colors_use_accent_or_fall_back_for_contrast() {
        AppThemeId.entries.forEach { themeId ->
            val palette = themeId.toPalette()
            val style = widgetThemeStyle(themeId)
            val icon = Color(style.iconColor)
            val expectedIcon = if (contrast(palette.accent, palette.surface) >= 3.0) {
                palette.accent
            } else {
                palette.textPrimary
            }
            assertEquals(themeId.name, expectedIcon.toArgb(), style.iconColor)

            val fill = Color(style.progressColor)
            val track = Color(style.progressTrackColor)
            assertTrue(
                "${themeId.name} 进度填充对底轨对比度不足：${contrast(fill, track)}",
                contrast(fill, track) >= 3.0,
            )
            assertTrue(
                "${themeId.name} 进度填充对表面背景对比度不足：${contrast(fill, palette.surface)}",
                contrast(fill, palette.surface) >= 3.0,
            )
            if (contrast(palette.accent, track) >= 3.1 &&
                contrast(palette.accent, palette.surface) >= 3.1
            ) {
                assertEquals(themeId.name, palette.accent.toArgb(), style.progressColor)
            }
            assertEquals(themeId.name, palette.inactiveTrack.toArgb(), style.progressTrackColor)
            assertTrue("图标色对表面必须 ≥3:1", contrast(icon, palette.surface) >= 3.0)
        }
    }
}
