/*
[INPUT]: 依赖 JUnit 4；依赖主源码 domain.AppThemeId、ui.theme（AppColors、toPalette）
[OUTPUT]: 导出 PaletteContrastTest（九套主题语义配色 WCAG AA 4.5:1 对比度、图形色 3:1 非文本对比度与浅深色标记断言）
[POS]: ui/theme 配色的单元测试门禁。任何调色板改动若让正文、强调色、容器文字、警告或错误色跌破 4.5:1，或图形色对任一表面层跌破 3:1 即失败。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.theme

import androidx.compose.ui.graphics.Color
import com.liyifan.oneframe.domain.AppThemeId
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.pow

class PaletteContrastTest {
    private fun relativeLuminance(color: Color): Double {
        fun channel(value: Float): Double {
            val c = value.toDouble()
            return if (c <= 0.04045) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * channel(color.red) + 0.7152 * channel(color.green) + 0.0722 * channel(color.blue)
    }

    private fun contrast(foreground: Color, background: Color): Double {
        val first = relativeLuminance(foreground)
        val second = relativeLuminance(background)
        return (maxOf(first, second) + 0.05) / (minOf(first, second) + 0.05)
    }

    private fun pairs(palette: AppColors): List<Triple<String, Color, Color>> = listOf(
        Triple("textPrimary / background", palette.textPrimary, palette.background),
        Triple("textPrimary / surface", palette.textPrimary, palette.surface),
        Triple("textSecondary / background", palette.textSecondary, palette.background),
        Triple("textSecondary / surface", palette.textSecondary, palette.surface),
        Triple("textSecondary / surfaceElevated", palette.textSecondary, palette.surfaceElevated),
        Triple("textTertiary / background", palette.textTertiary, palette.background),
        Triple("textTertiary / surface", palette.textTertiary, palette.surface),
        Triple("textTertiary / surfaceElevated", palette.textTertiary, palette.surfaceElevated),
        Triple("accent / background", palette.accent, palette.background),
        Triple("accent / surface", palette.accent, palette.surface),
        Triple("accent / surfaceElevated", palette.accent, palette.surfaceElevated),
        Triple("onAccent / accent", palette.onAccent, palette.accent),
        Triple("accent / accentContainer", palette.accent, palette.accentContainer),
        Triple("onAccentContainer / accentContainer", palette.onAccentContainer, palette.accentContainer),
        Triple("warning / background", palette.warning, palette.background),
        Triple("warning / surface", palette.warning, palette.surface),
        Triple("error / background", palette.error, palette.background),
        Triple("error / surface", palette.error, palette.surface),
    )

    @Test
    fun all_theme_palettes_meet_wcag_aa_for_text_and_semantic_colors() {
        AppThemeId.entries.forEach { themeId ->
            val palette = themeId.toPalette()
            pairs(palette).forEach { (label, foreground, background) ->
                val ratio = contrast(foreground, background)
                assertTrue(
                    "${themeId.name} $label contrast $ratio < 4.5",
                    ratio >= 4.5,
                )
            }
        }
    }

    @Test
    fun primary_text_meets_wcag_aaa_seven_to_one_on_background_and_surface() {
        AppThemeId.entries.forEach { themeId ->
            val palette = themeId.toPalette()
            val onBackground = contrast(palette.textPrimary, palette.background)
            val onSurface = contrast(palette.textPrimary, palette.surface)
            assertTrue("${themeId.name} textPrimary/background $onBackground < 7", onBackground >= 7.0)
            assertTrue("${themeId.name} textPrimary/surface $onSurface < 7", onSurface >= 7.0)
        }
    }

    @Test
    fun semantic_graphical_colors_meet_three_to_one_on_all_surfaces() {
        AppThemeId.entries.forEach { themeId ->
            val palette = themeId.toPalette()
            val backgrounds = listOf(
                "background" to palette.background,
                "surface" to palette.surface,
                "surfaceElevated" to palette.surfaceElevated,
                "surfaceHigh" to palette.surfaceHigh,
            )
            val foregrounds = listOf(
                "accent" to palette.accent,
                "warning" to palette.warning,
                "error" to palette.error,
            )
            foregrounds.forEach { (foregroundName, foreground) ->
                backgrounds.forEach { (backgroundName, background) ->
                    val ratio = contrast(foreground, background)
                    assertTrue(
                        "${themeId.name} $foregroundName/$backgroundName contrast $ratio < 3",
                        ratio >= 3.0,
                    )
                }
            }
        }
    }

    @Test
    fun switch_control_boundaries_meet_three_to_one() {
        AppThemeId.entries.forEach { themeId ->
            val palette = themeId.toPalette()
            val pairs = listOf(
                Triple("unchecked border / surface", palette.textTertiary, palette.surface),
                Triple("unchecked border / surfaceHigh", palette.textTertiary, palette.surfaceHigh),
                Triple("checked track / surface", palette.accent, palette.surface),
                Triple("checked track / surfaceHigh", palette.accent, palette.surfaceHigh),
                Triple("checked thumb / accent", palette.onAccent, palette.accent),
            )
            pairs.forEach { (label, foreground, background) ->
                val ratio = contrast(foreground, background)
                assertTrue(
                    "${themeId.name} switch $label contrast $ratio < 3",
                    ratio >= 3.0,
                )
            }
        }
    }

    @Test
    fun media_overlay_accents_meet_four_point_five_to_one_on_black() {
        AppThemeId.entries.forEach { themeId ->
            val palette = themeId.toPalette()
            val pairs = listOf(
                "overlayAccent / black" to palette.overlayAccent(darkBackground = true),
                "overlayWarning / black" to palette.overlayWarning(darkBackground = true),
            )
            pairs.forEach { (label, foreground) ->
                val ratio = contrast(foreground, Color.Black)
                assertTrue(
                    "${themeId.name} $label contrast $ratio < 4.5",
                    ratio >= 4.5,
                )
            }
        }
    }

    @Test
    fun functional_icon_colors_meet_three_to_one_on_all_surfaces() {
        AppThemeId.entries.forEach { themeId ->
            val palette = themeId.toPalette()
            val surfaces = listOf(
                "background" to palette.background,
                "surface" to palette.surface,
                "surfaceElevated" to palette.surfaceElevated,
                "surfaceHigh" to palette.surfaceHigh,
            )
            val icons = listOf(
                "textPrimary" to palette.textPrimary,
                "textSecondary" to palette.textSecondary,
                "textTertiary" to palette.textTertiary,
                "accent" to palette.accent,
                "warning" to palette.warning,
                "error" to palette.error,
            )
            icons.forEach { (iconName, icon) ->
                surfaces.forEach { (surfaceName, surface) ->
                    val ratio = contrast(icon, surface)
                    assertTrue(
                        "${themeId.name} $iconName/$surfaceName contrast $ratio < 3",
                        ratio >= 3.0,
                    )
                }
            }
        }
    }

    @Test
    fun control_borders_meet_three_to_one_on_all_surfaces() {
        AppThemeId.entries.forEach { themeId ->
            val palette = themeId.toPalette()
            val surfaces = listOf(
                "background" to palette.background,
                "surface" to palette.surface,
                "surfaceElevated" to palette.surfaceElevated,
                "surfaceHigh" to palette.surfaceHigh,
            )
            surfaces.forEach { (surfaceName, surface) ->
                val ratio = contrast(palette.controlBorder, surface)
                assertTrue(
                    "${themeId.name} controlBorder/$surfaceName contrast $ratio < 3",
                    ratio >= 3.0,
                )
            }
        }
    }

    @Test
    fun palettes_avoid_blue_accent_hues() {
        fun maxChannel(color: Color): Float = maxOf(color.red, color.green, color.blue)
        fun minChannel(color: Color): Float = minOf(color.red, color.green, color.blue)
        fun hueDegrees(color: Color): Float {
            val max = maxChannel(color)
            val min = minChannel(color)
            val delta = max - min
            if (delta == 0f) return 0f
            val hue = when (max) {
                color.red -> 60f * (((color.green - color.blue) / delta) % 6f)
                color.green -> 60f * (((color.blue - color.red) / delta) + 2f)
                else -> 60f * (((color.red - color.green) / delta) + 4f)
            }
            return if (hue < 0f) hue + 360f else hue
        }
        AppThemeId.entries.forEach { themeId ->
            val palette = themeId.toPalette()
            val colors = listOf(
                "background" to palette.background,
                "surface" to palette.surface,
                "surfaceElevated" to palette.surfaceElevated,
                "surfaceHigh" to palette.surfaceHigh,
                "outline" to palette.outline,
                "borderSubtle" to palette.borderSubtle,
                "accent" to palette.accent,
                "onAccent" to palette.onAccent,
                "accentContainer" to palette.accentContainer,
                "onAccentContainer" to palette.onAccentContainer,
                "warning" to palette.warning,
                "error" to palette.error,
                "textPrimary" to palette.textPrimary,
                "textSecondary" to palette.textSecondary,
                "textTertiary" to palette.textTertiary,
            )
            colors.forEach { (name, color) ->
                val chroma = maxChannel(color) - minChannel(color)
                val hue = hueDegrees(color)
                val blueVioletRange = hue in 185f..270f
                assertTrue(
                    "${themeId.name} $name 出现禁止的蓝紫色相 hue=$hue chroma=$chroma",
                    !(chroma > 0.2f && blueVioletRange),
                )
            }
        }
    }

    @Test
    fun dark_themes_keep_border_subtle_distinct_from_outline_and_surface_high() {
        AppThemeId.entries.forEach { themeId ->
            val palette = themeId.toPalette()
            if (palette.isLight) return@forEach
            assertTrue(
                "${themeId.name} borderSubtle 与 outline 相同",
                palette.borderSubtle != palette.outline,
            )
            assertTrue(
                "${themeId.name} borderSubtle 与 surfaceHigh 相同",
                palette.borderSubtle != palette.surfaceHigh,
            )
        }
    }

    @Test
    fun color_vision_deficiency_simulations_keep_semantic_colors_distinguishable() {
        val matrices = mapOf(
            "protan" to listOf(
                doubleArrayOf(0.152286, 1.052583, -0.204868),
                doubleArrayOf(0.114503, 0.786281, 0.099216),
                doubleArrayOf(-0.003882, -0.048116, 1.051998),
            ),
            "deutan" to listOf(
                doubleArrayOf(0.367322, 0.860646, -0.227968),
                doubleArrayOf(0.280085, 0.672501, 0.047413),
                doubleArrayOf(-0.011820, 0.042940, 0.968881),
            ),
            "tritan" to listOf(
                doubleArrayOf(1.255528, -0.076749, -0.178779),
                doubleArrayOf(-0.078411, 0.930809, 0.147602),
                doubleArrayOf(0.004733, 0.691367, 0.303900),
            ),
        )
        fun simulate(color: Color, matrix: List<DoubleArray>): DoubleArray {
            val rgb = doubleArrayOf(color.red.toDouble(), color.green.toDouble(), color.blue.toDouble())
            return DoubleArray(3) { row ->
                (matrix[row][0] * rgb[0] + matrix[row][1] * rgb[1] + matrix[row][2] * rgb[2])
                    .coerceIn(0.0, 1.0)
            }
        }
        fun distance(a: DoubleArray, b: DoubleArray): Double =
            kotlin.math.sqrt((0 until 3).sumOf { index -> (a[index] - b[index]) * (a[index] - b[index]) })
        AppThemeId.entries.forEach { themeId ->
            val palette = themeId.toPalette()
            val semantic = mapOf(
                "accent" to palette.accent,
                "warning" to palette.warning,
                "error" to palette.error,
            )
            matrices.forEach { (kind, matrix) ->
                val simulated = semantic.mapValues { (_, color) -> simulate(color, matrix) }
                val pairs = listOf("accent" to "warning", "accent" to "error", "warning" to "error")
                pairs.forEach { (first, second) ->
                    val delta = distance(simulated.getValue(first), simulated.getValue(second))
                    assertTrue(
                        "${themeId.name} $kind $first/$second 色弱模拟距离 $delta < 0.04",
                        delta >= 0.04,
                    )
                }
            }
        }
    }

    @Test
    fun high_contrast_text_mode_strengthens_secondary_tertiary_and_borders() {
        AppThemeId.entries.forEach { themeId ->
            val palette = themeId.toPalette().withHighContrast(enabled = true)
            assertTrue("${themeId.name} 高对比模式 textSecondary 未并入 textPrimary", palette.textSecondary == palette.textPrimary)
            assertTrue("${themeId.name} 高对比模式 textTertiary 未并入 textPrimary", palette.textTertiary == palette.textPrimary)
            val borderRatio = contrast(palette.borderSubtle, palette.surface)
            assertTrue("${themeId.name} 高对比边框对比度 $borderRatio < 4.5", borderRatio >= 4.5)
            val containerRatio = contrast(palette.onAccentContainer, palette.accentContainer)
            assertTrue("${themeId.name} 高对比容器文字对比度 $containerRatio < 4.5", containerRatio >= 4.5)
        }
    }

    @Test
    fun checkbox_states_meet_three_to_one_non_text_contrast() {
        AppThemeId.entries.forEach { themeId ->
            val palette = themeId.toPalette()
            val unchecked = contrast(palette.textSecondary, palette.surface)
            val checked = contrast(palette.accent, palette.surface)
            val checkmark = contrast(palette.onAccent, palette.accent)
            assertTrue("${themeId.name} checkbox 未选描边 $unchecked < 3", unchecked >= 3.0)
            assertTrue("${themeId.name} checkbox 选中色 $checked < 3", checked >= 3.0)
            assertTrue("${themeId.name} checkbox 勾选标记 $checkmark < 3", checkmark >= 3.0)
        }
    }

    @Test
    fun surface_layers_have_minimum_perceptual_lightness_steps() {
        fun cielabLightness(color: Color): Double {
            val red = if (color.red <= 0.04045f) color.red / 12.92 else ((color.red + 0.055) / 1.055).pow(2.4)
            val green = if (color.green <= 0.04045f) color.green / 12.92 else ((color.green + 0.055) / 1.055).pow(2.4)
            val blue = if (color.blue <= 0.04045f) color.blue / 12.92 else ((color.blue + 0.055) / 1.055).pow(2.4)
            val y = 0.2126 * red + 0.7152 * green + 0.0722 * blue
            return 116.0 * (if (y > 0.008856) y.pow(1.0 / 3.0) else 7.787 * y + 16.0 / 116.0) - 16.0
        }
        AppThemeId.entries.forEach { themeId ->
            val palette = themeId.toPalette()
            val layers = listOf(
                "background" to palette.background,
                "surface" to palette.surface,
                "surfaceElevated" to palette.surfaceElevated,
                "surfaceHigh" to palette.surfaceHigh,
            ).map { (name, color) -> name to cielabLightness(color) }
            layers.zipWithNext().forEach { (first, second) ->
                val delta = kotlin.math.abs(second.second - first.second)
                assertTrue(
                    "${themeId.name} ${first.first}→${second.first} ΔL=$delta < 1.5",
                    delta >= 1.5,
                )
            }
        }
    }

    @Test
    fun light_and_dark_flags_match_theme_design() {
        val lightThemes = setOf(
            AppThemeId.ZINC_LIGHT,
            AppThemeId.PAPER_CINNABAR,
            AppThemeId.MOON_BAMBOO,
            AppThemeId.ROSE_PLUM,
        )
        AppThemeId.entries.forEach { themeId ->
            val palette = themeId.toPalette()
            assertTrue(
                "${themeId.name} isLight flag mismatch",
                palette.isLight == (themeId in lightThemes),
            )
        }
    }
}
