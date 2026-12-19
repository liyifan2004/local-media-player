package com.liyifan.oneframe.ui.theme

import androidx.compose.ui.graphics.Color
import com.liyifan.oneframe.domain.AppThemeId
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.pow

/**
 * 块面区分门禁：每套主题的卡片表面与页面背景必须拉开明显一级，
 * 否则卡片、列表与页面糊成一片。浅色靠背景压暗，深色靠表面提亮。
 */
class SurfaceSeparationTest {
    @Test
    fun cardSurfaceStandsApartFromPageBackgroundInEveryTheme() {
        AppThemeId.entries.forEach { themeId ->
            val palette = themeId.toPalette()
            val step = lightness(palette.surface) - lightness(palette.background)
            assertTrue(
                "${themeId.name} 的表面与背景明度差只有 %.1f，必须 ≥ 2.5".format(step),
                step >= MIN_SURFACE_STEP,
            )
        }
    }

    private fun luminance(color: Color): Double {
        fun channel(value: Float): Double = if (value <= 0.03928) value / 12.92 else ((value + 0.055) / 1.055).pow(2.4)
        return 0.2126 * channel(color.red) + 0.7152 * channel(color.green) + 0.0722 * channel(color.blue)
    }

    private fun lightness(color: Color): Double {
        val y = luminance(color)
        val f = if (y > 0.008856) y.pow(1.0 / 3.0) else 7.787 * y + 16.0 / 116.0
        return 116.0 * f - 16.0
    }

    private companion object {
        const val MIN_SURFACE_STEP = 2.5
    }
}
