/*
[INPUT]: 依赖 JUnit 4；依赖主源码 domain（AppThemeId、SubtitleBackground、SubtitleStylePolicy、SubtitleTextColor）、ui.theme（AppColors、MediaOverlayTokens、toPalette）；读取测试资源 theme/contrast-pairs.txt（与 scripts/design-token-audit.py 共用的语义配对唯一事实源）
[OUTPUT]: 导出 PaletteContrastTest（九套主题语义配色 WCAG AA 4.5:1 对比度含 surfaceHigh/Elevated 配对、onError/error、图形色 3:1、媒体遮罩合成对比度与角标遮罩、字幕四种文字色对 SubtitlePreviewBackground ≥4.5:1 与黑色描边 ≥3:1、ScrubTrack/ScrubBufferedTrack/ScrubFill 最坏白帧+底栏遮罩 ≥3:1、HudTrack/HudFill 最坏 HUD 合成底 ≥3:1、锁定遮罩对比、Hero 遮罩单调与不透明度、高对比模式全配对、inactiveTrack/inactiveTrackSeparator 双色轨道表面与 accent ≥3:1、thumbnailPlaceholderIcon 对 surfaceElevated ≥3:1 且不透明、themePreviewPrimaryLine/themePreviewSecondaryLine 固定透明度派生 token 与 MediaOverlayTokens 固定透明度派生函数取值断言、errorContainerColor 与 ColorScheme.errorContainer 同源且对全部表面层 ≥3:1、音频页 audioProgressTrack/Buffered/Fill 九套主题 ≥3:1、ColorScheme 角色映射与容器独立性、Snackbar 反色配对与 inversePrimary 区分正文、挂件 WidgetThemeStyle 图标/进度填充/底轨对表面对比 ≥3:1、焦点环颜色与 TV 描边/焦点底色参数、芯片 tonal 选中/未选/禁用文字与描边对比、浅深色标记断言）
[POS]: ui/theme 配色的单元测试门禁。任何调色板改动若让正文、强调色、容器文字、警告或错误色跌破 4.5:1（含 surfaceElevated/surfaceHigh 与媒体遮罩合成后的实际背景），或图形色/焦点环/进度轨道/音频进度/占位图标/错误容器/挂件进度对实际容器与最坏合成底跌破 3:1 即失败；字幕四种文字色对预览底与黑色描边同样纳入门禁；派生色 token 的透明度与 RGB 必须与界面既有视觉完全一致。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.theme

import androidx.compose.ui.graphics.Color
import com.liyifan.oneframe.domain.AppThemeId
import com.liyifan.oneframe.domain.SubtitleBackground
import com.liyifan.oneframe.domain.SubtitleStylePolicy
import com.liyifan.oneframe.domain.SubtitleTextColor
import com.liyifan.oneframe.widget.widgetThemeStyle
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

    private fun blackScrimOver(base: Color, alpha: Float): Color = Color(
        red = base.red * (1f - alpha),
        green = base.green * (1f - alpha),
        blue = base.blue * (1f - alpha),
        alpha = 1f,
    )

    private data class ContrastPair(
        val foregroundToken: String,
        val backgroundToken: String,
    ) {
        val label: String get() = "$foregroundToken / $backgroundToken"
    }

    private val contrastPairs: List<ContrastPair> by lazy {
        val resource = "theme/contrast-pairs.txt"
        val stream = requireNotNull(javaClass.classLoader?.getResourceAsStream(resource)) {
            "缺少对比度配对唯一事实源 $resource"
        }
        stream.bufferedReader(Charsets.UTF_8).use { reader ->
            reader.readLines()
                .map { it.trim() }
                .filter { line -> line.isNotEmpty() && !line.startsWith("#") }
                .map { line ->
                    val tokens = line.split(Regex("\\s+"))
                    require(tokens.size == 2) { "$resource 配对格式应为「前景 token 背景 token」：$line" }
                    ContrastPair(tokens[0], tokens[1])
                }
        }
    }

    private fun tokenColor(palette: AppColors, token: String): Color = when (token) {
        "textPrimary" -> palette.textPrimary
        "textSecondary" -> palette.textSecondary
        "textTertiary" -> palette.textTertiary
        "accent" -> palette.accent
        "onAccent" -> palette.onAccent
        "accentContainer" -> palette.accentContainer
        "onAccentContainer" -> palette.onAccentContainer
        "warning" -> palette.warning
        "error" -> palette.error
        "background" -> palette.background
        "surface" -> palette.surface
        "surfaceElevated" -> palette.surfaceElevated
        "surfaceHigh" -> palette.surfaceHigh
        "onError" -> if (palette.isLight) palette.onAccent else palette.background
        else -> error("contrast-pairs.txt 出现未知 token：$token")
    }

    private fun pairs(palette: AppColors): List<Triple<String, Color, Color>> =
        contrastPairs.map { pair ->
            Triple(
                pair.label,
                tokenColor(palette, pair.foregroundToken),
                tokenColor(palette, pair.backgroundToken),
            )
        }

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
            val onSurfaceElevated = contrast(palette.textPrimary, palette.surfaceElevated)
            val onSurfaceHigh = contrast(palette.textPrimary, palette.surfaceHigh)
            assertTrue("${themeId.name} textPrimary/background $onBackground < 7", onBackground >= 7.0)
            assertTrue("${themeId.name} textPrimary/surface $onSurface < 7", onSurface >= 7.0)
            assertTrue(
                "${themeId.name} textPrimary/surfaceElevated $onSurfaceElevated < 7",
                onSurfaceElevated >= 7.0,
            )
            assertTrue(
                "${themeId.name} textPrimary/surfaceHigh $onSurfaceHigh < 7",
                onSurfaceHigh >= 7.0,
            )
        }
    }

    @Test
    fun thumbnail_placeholder_icon_meets_three_to_one_on_surface_elevated() {
        AppThemeId.entries.forEach { themeId ->
            val palette = themeId.toPalette()
            val icon = palette.thumbnailPlaceholderIcon
            val ratio = contrast(icon, palette.surfaceElevated)
            assertTrue(
                "${themeId.name} thumbnailPlaceholderIcon/surfaceElevated contrast $ratio < 3",
                ratio >= 3.0,
            )
            assertTrue(
                "${themeId.name} thumbnailPlaceholderIcon 必须不透明",
                icon.alpha == 1f,
            )
        }
    }

    @Test
    fun error_container_color_matches_color_scheme_and_meets_three_to_one_on_surfaces() {
        AppThemeId.entries.forEach { themeId ->
            val palette = themeId.toPalette()
            val container = palette.errorContainerColor
            val scheme = palette.toColorScheme()
            assertTrue(
                "${themeId.name} errorContainerColor 必须与 ColorScheme.errorContainer 同源",
                scheme.errorContainer == container,
            )
            assertTrue(
                "${themeId.name} errorContainerColor 必须不透明",
                container.alpha == 1f,
            )
            listOf(
                "background" to palette.background,
                "surface" to palette.surface,
                "surfaceElevated" to palette.surfaceElevated,
                "surfaceHigh" to palette.surfaceHigh,
            ).forEach { (surfaceName, surface) ->
                val ratio = contrast(container, surface)
                assertTrue(
                    "${themeId.name} errorContainerColor/$surfaceName contrast $ratio < 3",
                    ratio >= 3.0,
                )
            }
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
                "inactiveTrack" to palette.inactiveTrack,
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
    fun chip_tonal_states_meet_wcag_text_and_non_text_contrast() {
        AppThemeId.entries.forEach { themeId ->
            val palette = themeId.toPalette()
            val selectedText = contrast(palette.onAccentContainer, palette.accentContainer)
            assertTrue(
                "${themeId.name} 选中芯片文字 onAccentContainer/accentContainer contrast $selectedText < 4.5",
                selectedText >= 4.5,
            )
            val selectedBorderOnSurface = contrast(palette.accent, palette.surfaceElevated)
            assertTrue(
                "${themeId.name} 选中芯片描边 accent/surfaceElevated contrast $selectedBorderOnSurface < 3",
                selectedBorderOnSurface >= 3.0,
            )
            assertTrue(
                "${themeId.name} 选中芯片容器 accentContainer 必须与未选态 surfaceElevated 可区分",
                palette.accentContainer != palette.surfaceElevated,
            )
            val selectedBorderOnContainer = contrast(palette.accent, palette.accentContainer)
            assertTrue(
                "${themeId.name} 选中芯片描边 accent/accentContainer contrast $selectedBorderOnContainer < 3",
                selectedBorderOnContainer >= 3.0,
            )
            val unselectedText = contrast(palette.textSecondary, palette.surfaceElevated)
            assertTrue(
                "${themeId.name} 未选芯片文字 textSecondary/surfaceElevated contrast $unselectedText < 4.5",
                unselectedText >= 4.5,
            )
            val unselectedBorder = contrast(palette.controlBorder, palette.surfaceElevated)
            assertTrue(
                "${themeId.name} 未选芯片描边 controlBorder/surfaceElevated contrast $unselectedBorder < 3",
                unselectedBorder >= 3.0,
            )
            val disabledText = contrast(palette.textTertiary, palette.surface)
            assertTrue(
                "${themeId.name} 禁用芯片文字 textTertiary/surface contrast $disabledText < 4.5",
                disabledText >= 4.5,
            )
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

    @Test
    fun hero_scrim_stops_are_monotonic_and_meet_minimum_opacity() {
        val stops = MediaOverlayTokens.HeroScrimStops
        assertTrue("Hero 遮罩至少需要三段色标", stops.size >= 3)
        assertTrue("Hero 遮罩首段位置必须为 0", stops.first().first == 0f)
        assertTrue("Hero 遮罩末段位置必须为 1", stops.last().first == 1f)
        assertTrue(
            "Hero 顶部遮罩 alpha ${stops.first().second} < 0.65",
            stops.first().second >= 0.65f,
        )
        assertTrue(
            "Hero 正文区遮罩 alpha 必须 ≥0.75：${stops.drop(1)}",
            stops.drop(1).all { it.second >= 0.75f },
        )
        assertTrue(
            "Hero 遮罩 alpha 必须在 0..1 且自顶向下单调不降：$stops",
            stops.all { it.second in 0f..1f } &&
                stops.zipWithNext().all { (upper, lower) -> upper.second <= lower.second },
        )
    }

    @Test
    fun subtitle_text_colors_meet_contrast_on_preview_background() {
        val backdrop = MediaOverlayTokens.SubtitlePreviewBackground
        SubtitleTextColor.entries.forEach { color ->
            val ratio = contrast(Color(color.argb), backdrop)
            assertTrue(
                "${color.name} 字幕文字对 SubtitlePreviewBackground 对比度 $ratio < 4.5",
                ratio >= 4.5,
            )
        }
        val outline = SubtitleStylePolicy.captionStyle(SubtitleBackground.OUTLINE)
        val outlineRatio = contrast(Color(outline.edgeColor), backdrop)
        assertTrue(
            "黑色描边对 SubtitlePreviewBackground 对比度 $outlineRatio < 3",
            outlineRatio >= 3.0,
        )
    }

    @Test
    fun media_overlay_scrim_composites_meet_text_and_graphic_contrast() {
        val bases = listOf(
            "white" to Color.White,
            "gray" to Color(0xFF808080),
            "black" to Color.Black,
        )
        AppThemeId.entries.forEach { themeId ->
            val palette = themeId.toPalette()
            val accent = palette.overlayAccent(darkBackground = true)
            val warning = palette.overlayWarning(darkBackground = true)
            MediaOverlayTokens.HeroScrimStops.forEach { (position, alpha) ->
                bases.forEach { (baseName, base) ->
                    val backdrop = blackScrimOver(base, alpha)
                    val context = "${themeId.name} @$position over $baseName (alpha=$alpha)"
                    val whiteRatio = contrast(Color.White, backdrop)
                    val accentRatio = contrast(accent, backdrop)
                    val warningRatio = contrast(warning, backdrop)
                    assertTrue("$context 白字对比 $whiteRatio < 4.5", whiteRatio >= 4.5)
                    assertTrue("$context overlayAccent 对比 $accentRatio < 4.5", accentRatio >= 4.5)
                    assertTrue("$context overlayWarning 对比 $warningRatio < 4.5", warningRatio >= 4.5)
                    val primaryBoundary = contrast(
                        MediaOverlayTokens.OverlayPrimaryBackground,
                        backdrop,
                    )
                    assertTrue(
                        "$context Hero 主按钮边界对比 $primaryBoundary < 3",
                        primaryBoundary >= 3.0,
                    )
                }
            }
            val primaryTextRatio = contrast(
                MediaOverlayTokens.OverlayPrimaryContent,
                MediaOverlayTokens.OverlayPrimaryBackground,
            )
            assertTrue(
                "${themeId.name} Hero 主按钮文字对比 $primaryTextRatio < 4.5",
                primaryTextRatio >= 4.5,
            )
        }
    }

    @Test
    fun media_progress_bar_fill_and_track_remain_distinguishable() {
        val trackOverWhite = blackScrimOver(Color.White, 0.55f)
        val fillRatio = contrast(MediaOverlayTokens.ProgressFill, trackOverWhite)
        val trackVsThumbnailRatio = contrast(trackOverWhite, Color.White)
        assertTrue("进度条白填充/55%黑底轨对比 $fillRatio < 3", fillRatio >= 3.0)
        assertTrue(
            "55%黑底轨对最坏纯白缩略图容器对比 $trackVsThumbnailRatio < 3",
            trackVsThumbnailRatio >= 3.0,
        )
    }

    private fun alphaOver(foreground: Color, background: Color): Color = Color(
        red = background.red * (1f - foreground.alpha) + foreground.red * foreground.alpha,
        green = background.green * (1f - foreground.alpha) + foreground.green * foreground.alpha,
        blue = background.blue * (1f - foreground.alpha) + foreground.blue * foreground.alpha,
        alpha = 1f,
    )

    @Test
    fun scrub_track_buffered_and_fill_meet_contrast_over_worst_case_backdrop() {
        val minBottomScrimAlpha = MediaOverlayTokens.BottomBarScrimStops
            .filter { it.second > 0f }
            .minOf { it.second }
        val brightBackdrop = blackScrimOver(Color.White, minBottomScrimAlpha)
        val trackOverBackdrop = alphaOver(MediaOverlayTokens.ScrubTrack, brightBackdrop)
        val bufferedOverBackdrop = alphaOver(MediaOverlayTokens.ScrubBufferedTrack, brightBackdrop)
        val trackRatio = contrast(trackOverBackdrop, brightBackdrop)
        val bufferedVsTrackRatio = contrast(bufferedOverBackdrop, trackOverBackdrop)
        val fillVsTrackRatio = contrast(MediaOverlayTokens.ScrubFill, trackOverBackdrop)
        val fillVsBackdropRatio = contrast(MediaOverlayTokens.ScrubFill, brightBackdrop)
        val fillVsBufferedRatio = contrast(MediaOverlayTokens.ScrubFill, bufferedOverBackdrop)
        assertTrue(
            "ScrubTrack 在白帧+最低底栏遮罩上对比 $trackRatio < 3（alpha=${MediaOverlayTokens.ScrubTrack.alpha}）",
            trackRatio >= 3.0,
        )
        assertTrue(
            "ScrubBufferedTrack 与 ScrubTrack 对比 $bufferedVsTrackRatio < 3",
            bufferedVsTrackRatio >= 3.0,
        )
        assertTrue(
            "ScrubFill 与 ScrubTrack 对比 $fillVsTrackRatio < 3",
            fillVsTrackRatio >= 3.0,
        )
        assertTrue(
            "ScrubFill 与最坏底栏合成底对比 $fillVsBackdropRatio < 3",
            fillVsBackdropRatio >= 3.0,
        )
        assertTrue(
            "ScrubFill 与 ScrubBufferedTrack 需保持可辨层级 $fillVsBufferedRatio < 1.15",
            fillVsBufferedRatio >= 1.15,
        )
        assertTrue(
            "ScrubTrack alpha 必须 ≥0.32 且缓冲轨 alpha 高于 ScrubTrack",
            MediaOverlayTokens.ScrubTrack.alpha >= 0.32f &&
                MediaOverlayTokens.ScrubBufferedTrack.alpha > MediaOverlayTokens.ScrubTrack.alpha,
        )
    }

    @Test
    fun hud_progress_tokens_meet_three_to_one_on_worst_overlay_backdrop() {
        val worstBackdrop = blackScrimOver(Color.White, 0.78f)
        val trackOverBackdrop = alphaOver(MediaOverlayTokens.HudTrack, worstBackdrop)
        val trackRatio = contrast(trackOverBackdrop, worstBackdrop)
        val fillVsTrackRatio = contrast(MediaOverlayTokens.HudFill, trackOverBackdrop)
        val fillVsBackdropRatio = contrast(MediaOverlayTokens.HudFill, worstBackdrop)
        assertTrue(
            "HudTrack 在 78% 黑 HUD 胶囊底 + 纯白帧合成底上对比 $trackRatio < 3",
            trackRatio >= 3.0,
        )
        assertTrue(
            "HudFill 与 HudTrack 对比 $fillVsTrackRatio < 3",
            fillVsTrackRatio >= 3.0,
        )
        assertTrue(
            "HudFill 与最坏 HUD 合成底对比 $fillVsBackdropRatio < 3",
            fillVsBackdropRatio >= 3.0,
        )
    }

    @Test
    fun lock_overlay_scrims_keep_white_text_and_secondary_icon_readable() {
        val worstBrightBackdrop = Color.White
        val scrims = listOf(
            "LockUnlockButtonScrim" to MediaOverlayTokens.LockUnlockButtonScrim,
            "LockHintScrim" to MediaOverlayTokens.LockHintScrim,
            "LockBadgeScrim" to MediaOverlayTokens.LockBadgeScrim,
        )
        scrims.forEach { (name, scrim) ->
            val backdrop = alphaOver(scrim, worstBrightBackdrop)
            val primaryRatio = contrast(MediaOverlayTokens.OverlayTextPrimary, backdrop)
            val secondaryOverBackdrop = alphaOver(MediaOverlayTokens.OverlayTextSecondary, backdrop)
            val secondaryRatio = contrast(secondaryOverBackdrop, backdrop)
            assertTrue("$name 白字对比 $primaryRatio < 4.5", primaryRatio >= 4.5)
            assertTrue("$name 次级白字对比 $secondaryRatio < 4.5", secondaryRatio >= 4.5)
        }
    }

    @Test
    fun widget_theme_style_derives_high_contrast_icon_and_progress_tokens() {
        AppThemeId.entries.forEach { themeId ->
            val palette = themeId.toPalette()
            val style = widgetThemeStyle(themeId)
            val iconRatio = contrast(Color(style.iconColor), palette.surface)
            val fillVsTrackRatio = contrast(
                Color(style.progressColor),
                Color(style.progressTrackColor),
            )
            val trackVsSurfaceRatio = contrast(
                Color(style.progressTrackColor),
                palette.surface,
            )
            val progressRatio = contrast(Color(style.progressColor), palette.surface)
            assertTrue("${themeId.name} 挂件图标色对比 $iconRatio < 3", iconRatio >= 3.0)
            assertTrue(
                "${themeId.name} 挂件进度填充对底轨对比 $fillVsTrackRatio < 3",
                fillVsTrackRatio >= 3.0,
            )
            assertTrue(
                "${themeId.name} 挂件进度底轨对表面对比 $trackVsSurfaceRatio < 3",
                trackVsSurfaceRatio >= 3.0,
            )
            assertTrue("${themeId.name} 挂件进度色对比 $progressRatio < 3", progressRatio >= 3.0)
        }
    }

    @Test
    fun inactive_track_and_separator_meet_three_to_one_contrast() {
        // 6 套主题 accent/surface <9:1，数学上不存在同一实色同时与 accent 和 surface ≥3:1；
        // 轨道保证对 surface/background/surfaceElevated ≥3:1，双色分隔带（=surface）对 accent 与轨道均 ≥3:1，
        // 轨道另以亮度差（≥1.5）与低彩度差和 accent 区分；Zinc/Amoled accent 对轨道本身 ≥3:1。
        fun chroma(color: Color): Float =
            maxOf(color.red, color.green, color.blue) - minOf(color.red, color.green, color.blue)
        AppThemeId.entries.forEach { themeId ->
            val palette = themeId.toPalette()
            val separator = palette.inactiveTrackSeparator
            assertTrue(
                "${themeId.name} inactiveTrack/surface 对比 ${contrast(palette.inactiveTrack, palette.surface)} < 3",
                contrast(palette.inactiveTrack, palette.surface) >= 3.0,
            )
            assertTrue(
                "${themeId.name} inactiveTrack/background 对比 ${contrast(palette.inactiveTrack, palette.background)} < 3",
                contrast(palette.inactiveTrack, palette.background) >= 3.0,
            )
            assertTrue(
                "${themeId.name} inactiveTrack/surfaceElevated 对比 ${contrast(palette.inactiveTrack, palette.surfaceElevated)} < 3",
                contrast(palette.inactiveTrack, palette.surfaceElevated) >= 3.0,
            )
            assertTrue(
                "${themeId.name} 分隔带必须是 surface 以形成双色间隙",
                separator == palette.surface,
            )
            assertTrue(
                "${themeId.name} inactiveTrackSeparator/inactiveTrack 对比 ${contrast(separator, palette.inactiveTrack)} < 3",
                contrast(separator, palette.inactiveTrack) >= 3.0,
            )
            assertTrue(
                "${themeId.name} inactiveTrackSeparator/accent 对比 ${contrast(separator, palette.accent)} < 3",
                contrast(separator, palette.accent) >= 3.0,
            )
            val accentRatio = contrast(palette.accent, palette.inactiveTrack)
            val chromaGap = kotlin.math.abs(chroma(palette.accent) - chroma(palette.inactiveTrack))
            assertTrue(
                "${themeId.name} inactiveTrack 与 accent 区分不足：对比 $accentRatio 彩度差 $chromaGap",
                accentRatio >= 1.5 && (accentRatio >= 3.0 || chromaGap >= 0.15f),
            )
        }
    }

    @Test
    fun audio_progress_tokens_meet_three_to_one_on_all_surfaces() {
        AppThemeId.entries.forEach { themeId ->
            val palette = themeId.toPalette()
            val track = palette.audioProgressTrack
            val buffered = palette.audioProgressBuffered
            val fill = palette.audioProgressFill
            listOf(
                "background" to palette.background,
                "surface" to palette.surface,
                "surfaceElevated" to palette.surfaceElevated,
            ).forEach { (surfaceName, surface) ->
                assertTrue(
                    "${themeId.name} audioProgressTrack/$surfaceName 对比 ${contrast(track, surface)} < 3",
                    contrast(track, surface) >= 3.0,
                )
                assertTrue(
                    "${themeId.name} audioProgressBuffered/$surfaceName 对比 ${contrast(buffered, surface)} < 3",
                    contrast(buffered, surface) >= 3.0,
                )
                assertTrue(
                    "${themeId.name} audioProgressFill/$surfaceName 对比 ${contrast(fill, surface)} < 3",
                    contrast(fill, surface) >= 3.0,
                )
            }
            assertTrue(
                "${themeId.name} audioProgressBuffered/track 对比 ${contrast(buffered, track)} < 3",
                contrast(buffered, track) >= 3.0,
            )
            assertTrue(
                "${themeId.name} audioProgressFill/track 对比 ${contrast(fill, track)} < 3",
                contrast(fill, track) >= 3.0,
            )
            assertTrue(
                "${themeId.name} audioProgressFill/buffered 层级差 ${contrast(fill, buffered)} < 1.3",
                contrast(fill, buffered) >= 1.3,
            )
        }
    }

    @Test
    fun linear_progress_default_track_and_separator_contrast_with_surface_container() {
        AppThemeId.entries.forEach { themeId ->
            val palette = themeId.toPalette()
            val track = palette.inactiveTrack
            val separator = palette.inactiveTrackSeparator
            val fill = palette.accent
            assertTrue(
                "${themeId.name} AppLinearProgress 轨道对 surface 容器对比 ${contrast(track, palette.surface)} < 3",
                contrast(track, palette.surface) >= 3.0,
            )
            assertTrue(
                "${themeId.name} AppLinearProgress 分隔带对轨道对比 ${contrast(separator, track)} < 3",
                contrast(separator, track) >= 3.0,
            )
            assertTrue(
                "${themeId.name} AppLinearProgress 分隔带对 accent 填充对比 ${contrast(separator, fill)} < 3",
                contrast(separator, fill) >= 3.0,
            )
        }
    }

    @Test
    fun focus_ring_colors_remain_visible_on_surfaces_and_accent_fills() {
        val surfaces = listOf("background", "surface", "surfaceElevated", "surfaceHigh")
        AppThemeId.entries.forEach { themeId ->
            val palette = themeId.toPalette()
            val layerColors = listOf(
                palette.background,
                palette.surface,
                palette.surfaceElevated,
                palette.surfaceHigh,
            )
            layerColors.forEachIndexed { index, surface ->
                val accentRatio = contrast(palette.accent, surface)
                val onAccentRatio = contrast(palette.onAccent, surface)
                assertTrue(
                    "${themeId.name} 焦点环在 ${surfaces[index]} 上 accent/onAccent 均低于 3:1",
                    maxOf(accentRatio, onAccentRatio) >= 3.0,
                )
            }
            val onAccentFill = contrast(palette.onAccent, palette.accent)
            assertTrue(
                "${themeId.name} 实色 accent 焦点环内圈 onAccent 对比 $onAccentFill < 3",
                onAccentFill >= 3.0,
            )
            assertTrue(
                "${themeId.name} 非实底控件焦点环外圈 accent/surface 对比 < 3",
                contrast(palette.accent, palette.surface) >= 3.0,
            )
        }
        assertTrue(
            "焦点环外圈 accent 宽度必须 ≥2dp",
            AppFocusDefaults.StrokeWidth.value >= 2f,
        )
        assertTrue(
            "焦点环内圈 onAccent 宽度必须 ≥2dp（实色 accent 按钮/芯片可见）",
            AppFocusDefaults.InnerStrokeWidth.value >= 2f,
        )
        assertTrue(
            "TV 焦点环外圈 accent 宽度必须 ≥3dp",
            AppFocusDefaults.TvStrokeWidth.value >= 3f,
        )
        assertTrue(
            "TV 焦点环内圈 onAccent 宽度必须 ≥2dp",
            AppFocusDefaults.TvInnerStrokeWidth.value >= 2f,
        )
        assertTrue(
            "TV 焦点底色透明度必须在可见且不遮挡内容的范围内",
            AppFocusDefaults.TvFocusWashAlpha in 0.05f..0.35f,
        )
    }

    @Test
    fun high_contrast_text_mode_satisfies_all_pairs_and_surface_high_containers() {
        AppThemeId.entries.forEach { themeId ->
            val palette = themeId.toPalette().withHighContrast(enabled = true)
            assertTrue(
                "${themeId.name} 高对比 accentContainer 必须映射 surfaceHigh",
                palette.accentContainer == palette.surfaceHigh,
            )
            assertTrue(
                "${themeId.name} 高对比 onAccentContainer 必须映射 textPrimary",
                palette.onAccentContainer == palette.textPrimary,
            )
            assertTrue(
                "${themeId.name} 高对比 outline 必须并入 textPrimary",
                palette.outline == palette.textPrimary,
            )
            assertTrue(
                "${themeId.name} 高对比 borderSubtle 必须并入 textPrimary",
                palette.borderSubtle == palette.textPrimary,
            )
            pairs(palette).forEach { (label, foreground, background) ->
                val ratio = contrast(foreground, background)
                assertTrue(
                    "${themeId.name} 高对比 $label contrast $ratio < 4.5",
                    ratio >= 4.5,
                )
            }
        }
    }


    @Test
    fun color_scheme_roles_map_control_border_and_keep_containers_distinct() {
        AppThemeId.entries.forEach { themeId ->
            val palette = themeId.toPalette()
            val scheme = palette.toColorScheme()
            assertTrue(
                "${themeId.name} ColorScheme.outline 必须映射 controlBorder",
                scheme.outline == palette.controlBorder,
            )
            assertTrue(
                "${themeId.name} ColorScheme.outlineVariant 必须映射 borderSubtle",
                scheme.outlineVariant == palette.borderSubtle,
            )
            assertTrue(
                "${themeId.name} secondaryContainer 不应与 surfaceHigh 相同",
                scheme.secondaryContainer != palette.surfaceHigh,
            )
            assertTrue(
                "${themeId.name} secondaryContainer 不应与 accentContainer 相同",
                scheme.secondaryContainer != palette.accentContainer,
            )
            assertTrue(
                "${themeId.name} tertiaryContainer 不应与 surfaceHigh 相同",
                scheme.tertiaryContainer != palette.surfaceHigh,
            )
            assertTrue(
                "${themeId.name} tertiaryContainer 不应与 accentContainer 相同",
                scheme.tertiaryContainer != palette.accentContainer,
            )
            assertTrue(
                "${themeId.name} errorContainer 不应与 surfaceHigh 相同",
                scheme.errorContainer != palette.surfaceHigh,
            )
            val pairs = listOf(
                "onSecondaryContainer / secondaryContainer" to (scheme.onSecondaryContainer to scheme.secondaryContainer),
                "onTertiaryContainer / tertiaryContainer" to (scheme.onTertiaryContainer to scheme.tertiaryContainer),
                "onTertiary / tertiary" to (scheme.onTertiary to scheme.tertiary),
                "onError / error" to (scheme.onError to scheme.error),
                "onErrorContainer / errorContainer" to (scheme.onErrorContainer to scheme.errorContainer),
            )
            pairs.forEach { (label, pair) ->
                val ratio = contrast(pair.first, pair.second)
                assertTrue("${themeId.name} $label contrast $ratio < 4.5", ratio >= 4.5)
            }
        }
    }

    @Test
    fun snackbar_inverse_pairs_meet_text_and_action_contrast() {
        AppThemeId.entries.forEach { themeId ->
            val palette = themeId.toPalette()
            val scheme = palette.toColorScheme()
            assertTrue(
                "${themeId.name} Snackbar 反色容器不应与页面背景相同",
                scheme.inverseSurface != palette.background,
            )
            val bodyRatio = contrast(scheme.inverseOnSurface, scheme.inverseSurface)
            val actionRatio = contrast(scheme.inversePrimary, scheme.inverseSurface)
            assertTrue("${themeId.name} Snackbar 正文对比 $bodyRatio < 7", bodyRatio >= 7.0)
            assertTrue("${themeId.name} Snackbar 操作色对比 $actionRatio < 4.5", actionRatio >= 4.5)
            assertTrue(
                "${themeId.name} Snackbar 操作色 inversePrimary 不应与正文 inverseOnSurface 相同",
                scheme.inversePrimary != scheme.inverseOnSurface,
            )
            assertTrue(
                "${themeId.name} Snackbar 操作色 inversePrimary 不应再复用 onAccent 映射",
                scheme.inversePrimary != palette.onAccent,
            )
        }
    }

    @Test
    fun media_badge_scrim_keeps_white_text_readable_over_bright_thumbnail() {
        val worstBackdrop = blackScrimOver(Color.White, MediaOverlayTokens.BadgeScrim.alpha)
        val ratio = contrast(MediaOverlayTokens.OverlayTextPrimary, worstBackdrop)
        assertTrue("时长角标白字 / 64% 黑遮罩白底对比 $ratio < 4.5", ratio >= 4.5)
    }

    @Test
    fun derived_color_tokens_keep_exact_alpha_and_rgb_values() {
        AppThemeId.entries.forEach { themeId ->
            val palette = themeId.toPalette()
            val primaryLine = palette.themePreviewPrimaryLine
            val secondaryLine = palette.themePreviewSecondaryLine
            assertTrue(
                "${themeId.name} themePreviewPrimaryLine 必须保持 90% 透明度",
                kotlin.math.abs(primaryLine.alpha - 0.9f) < 0.01f,
            )
            assertTrue(
                "${themeId.name} themePreviewSecondaryLine 必须保持 80% 透明度",
                kotlin.math.abs(secondaryLine.alpha - 0.8f) < 0.01f,
            )
            assertTrue(
                "${themeId.name} themePreviewPrimaryLine RGB 必须与 textPrimary 一致",
                primaryLine.copy(alpha = 1f) == palette.textPrimary,
            )
            assertTrue(
                "${themeId.name} themePreviewSecondaryLine RGB 必须与 textSecondary 一致",
                secondaryLine.copy(alpha = 1f) == palette.textSecondary,
            )
        }
        val tint = Color(0xFF123456)
        assertTrue(
            "disabledOverlayTint 必须保留 RGB 并取 OverlayTextMuted 64% 透明度",
            MediaOverlayTokens.disabledOverlayTint(tint) ==
                tint.copy(alpha = MediaOverlayTokens.OverlayTextMuted.alpha),
        )
        assertTrue(
            "emphasizedOverlayText 必须保留 RGB 并取 OverlayTextEmphasized 86% 透明度",
            MediaOverlayTokens.emphasizedOverlayText(tint) ==
                tint.copy(alpha = MediaOverlayTokens.OverlayTextEmphasized.alpha),
        )
        assertTrue(
            "scrubThumbHalo 必须保留 RGB 并取 ScrubThumbHaloAlpha 24% 透明度",
            MediaOverlayTokens.ScrubThumbHaloAlpha in 0.20f..0.30f &&
                MediaOverlayTokens.scrubThumbHalo(tint) ==
                tint.copy(alpha = MediaOverlayTokens.ScrubThumbHaloAlpha),
        )
        assertTrue(
            "abLoopHighlight 必须保留 RGB 并取 AbLoopHighlight 35% 透明度",
            MediaOverlayTokens.abLoopHighlight(tint) ==
                tint.copy(alpha = MediaOverlayTokens.AbLoopHighlight.alpha),
        )
        val heroScrim = MediaOverlayTokens.scrimColors(MediaOverlayTokens.HeroScrimStops)
        assertTrue(
            "scrimColors 必须保持 Hero 遮罩色标数量与首段 70% 黑值",
            heroScrim.size == MediaOverlayTokens.HeroScrimStops.size &&
                heroScrim.first().first == MediaOverlayTokens.HeroScrimStops.first().first &&
                heroScrim.first().second == Color.Black.copy(
                    alpha = MediaOverlayTokens.HeroScrimStops.first().second,
                ),
        )
    }
}
