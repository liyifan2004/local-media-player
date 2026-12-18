/*
[INPUT]: 依赖 JUnit 4；依赖主源码 domain.SubtitleSize、SubtitlePosition、SubtitleBackground、SubtitleTextColor、SubtitleEdgeType、SubtitleStylePolicy
[OUTPUT]: 导出 SubtitleStylePolicyTest（字号档位倍率、字幕位置三档底部安全比例、NONE/OUTLINE 真透明底与黑描边、SEMI/SOLID 深色底与边线参数、字幕文字颜色 WHITE/YELLOW/AMBER/GREEN（GREEN 提亮为 #FFC8E6C9）ARGB 与前景映射、旧 cyan 存储键映射琥珀、resolve 组合、解析与未知值回退默认、默认值、中文标签与档位顺序测试，以及 4 色 × SEMI/SOLID × 白/中灰/黑帧合成对比度 ≥4.5:1 门禁与预设不透明度递进断言）
[POS]: domain 层字幕样式纯规则的单元测试。锁定四档字号倍率、三档字幕位置底部安全比例（0.02/0.08/0.18 且标准与 Media3 默认 0.08 一致）、NONE/OUTLINE 透明底（OUTLINE 配黑色描边）、SEMI 85% 半透明底与 SOLID 实底、四种暖调/中性字幕文字颜色 ARGB 前景映射（GREEN #FFC8E6C9 满足中灰暖调预览底 ≥4.5:1）及旧 cyan 到 AMBER 的兼容映射、resolve 组合、未知存储键回落 STANDARD/SEMI/WHITE、显示标签及不透明背景全组合合成对比度门禁。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

import com.liyifan.oneframe.testing.DomainStringsTestRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class SubtitleStylePolicyTest {
    @get:Rule
    val domainStringsRule = DomainStringsTestRule()

    @Test
    fun size_fractional_text_size_matches_four_levels() {
        assertEquals(0.75f, SubtitleStylePolicy.fractionalTextSize(SubtitleSize.SMALL), 0.0001f)
        assertEquals(1.0f, SubtitleStylePolicy.fractionalTextSize(SubtitleSize.STANDARD), 0.0001f)
        assertEquals(1.25f, SubtitleStylePolicy.fractionalTextSize(SubtitleSize.LARGE), 0.0001f)
        assertEquals(1.5f, SubtitleStylePolicy.fractionalTextSize(SubtitleSize.XLARGE), 0.0001f)
        assertEquals(
            listOf(SubtitleSize.SMALL, SubtitleSize.STANDARD, SubtitleSize.LARGE, SubtitleSize.XLARGE),
            SubtitleStylePolicy.CAPTION_SIZES,
        )
    }

    @Test
    fun background_none_is_truly_transparent_with_no_edge() {
        val style = SubtitleStylePolicy.captionStyle(SubtitleBackground.NONE)
        assertEquals(0x00000000, style.backgroundColor)
        assertEquals(0x00000000, SubtitleBackground.NONE.backgroundColor)
        assertEquals(0xFFFFFFFF.toInt(), style.foregroundColor)
        assertEquals(SubtitleEdgeType.NONE, style.edgeType)
        assertEquals(0x00000000, style.windowColor)
    }

    @Test
    fun background_outline_is_truly_transparent_with_black_outline() {
        val style = SubtitleStylePolicy.captionStyle(SubtitleBackground.OUTLINE)
        assertEquals(0x00000000, style.backgroundColor)
        assertEquals(0x00000000, SubtitleBackground.OUTLINE.backgroundColor)
        assertEquals(SubtitleEdgeType.OUTLINE, style.edgeType)
        assertEquals(0xFF000000.toInt(), style.edgeColor)
        assertEquals(0xFFFFFFFF.toInt(), style.foregroundColor)
    }

    @Test
    fun background_semi_and_solid_set_black_background_without_edge() {
        val semi = SubtitleStylePolicy.captionStyle(SubtitleBackground.SEMI)
        assertEquals(0xD9000000.toInt(), semi.backgroundColor)
        assertEquals(SubtitleEdgeType.NONE, semi.edgeType)

        val solid = SubtitleStylePolicy.captionStyle(SubtitleBackground.SOLID)
        assertEquals(0xFF000000.toInt(), solid.backgroundColor)
        assertEquals(SubtitleEdgeType.NONE, solid.edgeType)
        assertEquals(0xFFFFFFFF.toInt(), solid.foregroundColor)
    }

    @Test
    fun resolve_combines_size_and_background() {
        val resolved = SubtitleStylePolicy.resolve(SubtitleSize.XLARGE, SubtitleBackground.OUTLINE)
        assertEquals(1.5f, resolved.fractionalTextSize, 0.0001f)
        assertEquals(SubtitleEdgeType.OUTLINE, resolved.captionStyle.edgeType)
        assertEquals(0x00000000, resolved.captionStyle.backgroundColor)
    }

    @Test
    fun parse_size_parses_storage_keys_and_falls_back_to_standard() {
        SubtitleSize.entries.forEach { size ->
            assertEquals(size, SubtitleStylePolicy.parseSize(size.storageKey))
        }
        listOf("huge", "SMALL", "", null).forEach { raw ->
            assertEquals(SubtitleSize.STANDARD, SubtitleStylePolicy.parseSize(raw))
        }
    }

    @Test
    fun parse_background_parses_storage_keys_and_falls_back_to_semi() {
        SubtitleBackground.entries.forEach { background ->
            assertEquals(background, SubtitleStylePolicy.parseBackground(background.storageKey))
        }
        listOf("blur", "SOLID", "", null).forEach { raw ->
            assertEquals(SubtitleBackground.SEMI, SubtitleStylePolicy.parseBackground(raw))
        }
    }

    @Test
    fun text_colors_expose_storage_keys_labels_and_argb_values() {
        assertEquals("white", SubtitleTextColor.WHITE.storageKey)
        assertEquals("yellow", SubtitleTextColor.YELLOW.storageKey)
        assertEquals("amber", SubtitleTextColor.AMBER.storageKey)
        assertEquals("green", SubtitleTextColor.GREEN.storageKey)
        assertEquals("白色", SubtitleTextColor.WHITE.displayLabel)
        assertEquals("黄色", SubtitleTextColor.YELLOW.displayLabel)
        assertEquals("琥珀", SubtitleTextColor.AMBER.displayLabel)
        assertEquals("绿色", SubtitleTextColor.GREEN.displayLabel)
        assertEquals(0xFFFFFFFF.toInt(), SubtitleTextColor.WHITE.argb)
        assertEquals(0xFFFFEB3B.toInt(), SubtitleTextColor.YELLOW.argb)
        assertEquals(0xFFFFD54F.toInt(), SubtitleTextColor.AMBER.argb)
        assertEquals(0xFFC8E6C9.toInt(), SubtitleTextColor.GREEN.argb)
        SubtitleTextColor.entries.forEach { color ->
            assertEquals(0xFF, (color.argb ushr 24) and 0xFF)
        }
        assertEquals(
            "禁用青蓝色：配色不得再包含旧 CYAN 名称或冷青色值",
            listOf(SubtitleTextColor.WHITE, SubtitleTextColor.YELLOW, SubtitleTextColor.AMBER, SubtitleTextColor.GREEN),
            SubtitleTextColor.entries,
        )
        assertEquals(0xFFFFD54F.toInt(), SubtitleTextColor.AMBER.argb)
        assertEquals(SubtitleTextColor.entries, SubtitleStylePolicy.TEXT_COLORS)
    }

    @Test
    fun caption_style_maps_text_color_to_foreground_and_keeps_background_strategy() {
        SubtitleTextColor.entries.forEach { color ->
            val none = SubtitleStylePolicy.captionStyle(SubtitleBackground.NONE, color)
            assertEquals(color.argb, none.foregroundColor)
            assertEquals(0x00000000, none.backgroundColor)
            assertEquals(SubtitleEdgeType.NONE, none.edgeType)

            val outline = SubtitleStylePolicy.captionStyle(SubtitleBackground.OUTLINE, color)
            assertEquals(color.argb, outline.foregroundColor)
            assertEquals(0x00000000, outline.backgroundColor)
            assertEquals(SubtitleEdgeType.OUTLINE, outline.edgeType)
            assertEquals(0xFF000000.toInt(), outline.edgeColor)

            val semi = SubtitleStylePolicy.captionStyle(SubtitleBackground.SEMI, color)
            assertEquals(color.argb, semi.foregroundColor)
            assertEquals(0xD9000000.toInt(), semi.backgroundColor)
            assertEquals(SubtitleEdgeType.NONE, semi.edgeType)

            val solid = SubtitleStylePolicy.captionStyle(SubtitleBackground.SOLID, color)
            assertEquals(color.argb, solid.foregroundColor)
            assertEquals(0xFF000000.toInt(), solid.backgroundColor)
            assertEquals(SubtitleEdgeType.NONE, solid.edgeType)
        }
    }

    @Test
    fun resolve_combines_size_background_and_text_color() {
        val resolved = SubtitleStylePolicy.resolve(
            SubtitleSize.LARGE,
            SubtitleBackground.SOLID,
            SubtitleTextColor.YELLOW,
        )
        assertEquals(1.25f, resolved.fractionalTextSize, 0.0001f)
        assertEquals(0xFFFFEB3B.toInt(), resolved.captionStyle.foregroundColor)
        assertEquals(0xFF000000.toInt(), resolved.captionStyle.backgroundColor)

        val defaultColor = SubtitleStylePolicy.resolve(SubtitleSize.STANDARD, SubtitleBackground.SEMI)
        assertEquals(SubtitleTextColor.WHITE.argb, defaultColor.captionStyle.foregroundColor)
    }

    @Test
    fun parse_text_color_parses_storage_keys_and_falls_back_to_white() {
        SubtitleTextColor.entries.forEach { color ->
            assertEquals(color, SubtitleStylePolicy.parseTextColor(color.storageKey))
        }
        listOf("pink", "YELLOW", "WHITE", "", null).forEach { raw ->
            assertEquals(SubtitleTextColor.WHITE, SubtitleStylePolicy.parseTextColor(raw))
        }
    }

    @Test
    fun parse_text_color_maps_legacy_cyan_to_amber_and_never_returns_cyan() {
        assertEquals(SubtitleTextColor.AMBER, SubtitleStylePolicy.parseTextColor("cyan"))
        assertEquals(SubtitleTextColor.AMBER, SubtitleStylePolicy.parseTextColor("amber"))
        assertTrue(SubtitleTextColor.entries.none { it.name == "CYAN" })
    }

    @Test
    fun positions_expose_storage_keys_labels_and_safe_padding_fractions() {
        assertEquals("low", SubtitlePosition.LOW.storageKey)
        assertEquals("standard", SubtitlePosition.STANDARD.storageKey)
        assertEquals("high", SubtitlePosition.HIGH.storageKey)
        assertEquals("较低", SubtitlePosition.LOW.displayLabel)
        assertEquals("标准", SubtitlePosition.STANDARD.displayLabel)
        assertEquals("较高", SubtitlePosition.HIGH.displayLabel)
        assertEquals(0.02f, SubtitlePosition.LOW.bottomPaddingFraction, 0.0001f)
        assertEquals(0.08f, SubtitlePosition.STANDARD.bottomPaddingFraction, 0.0001f)
        assertEquals(0.18f, SubtitlePosition.HIGH.bottomPaddingFraction, 0.0001f)
        assertEquals(0.08f, SubtitleStylePolicy.bottomPaddingFraction(SubtitlePosition.STANDARD), 0.0001f)
        assertEquals(
            listOf(SubtitlePosition.LOW, SubtitlePosition.STANDARD, SubtitlePosition.HIGH),
            SubtitleStylePolicy.POSITIONS,
        )
        SubtitlePosition.entries.forEach { position ->
            assertTrue(position.bottomPaddingFraction in 0f..0.5f)
        }
        assertEquals(SubtitlePosition.STANDARD, SubtitleStylePolicy.DEFAULT_POSITION)
        assertEquals("较低", SubtitleStylePolicy.displayLabel(SubtitlePosition.LOW))
        assertEquals("标准", SubtitleStylePolicy.displayLabel(SubtitlePosition.STANDARD))
        assertEquals("较高", SubtitleStylePolicy.displayLabel(SubtitlePosition.HIGH))
    }

    @Test
    fun parse_position_parses_storage_keys_and_falls_back_to_standard() {
        SubtitlePosition.entries.forEach { position ->
            assertEquals(position, SubtitleStylePolicy.parsePosition(position.storageKey))
        }
        listOf("bottom", "top", "HIGH", "STANDARD", "", null).forEach { raw ->
            assertEquals(SubtitlePosition.STANDARD, SubtitleStylePolicy.parsePosition(raw))
        }
    }

    @Test
    fun resolve_includes_position_with_standard_default() {
        val defaultResolved = SubtitleStylePolicy.resolve(
            SubtitleSize.STANDARD,
            SubtitleBackground.SEMI,
        )
        assertEquals(SubtitlePosition.STANDARD, defaultResolved.position)

        val resolved = SubtitleStylePolicy.resolve(
            SubtitleSize.LARGE,
            SubtitleBackground.NONE,
            SubtitleTextColor.YELLOW,
            SubtitlePosition.HIGH,
        )
        assertEquals(SubtitlePosition.HIGH, resolved.position)
        assertEquals(0.18f, resolved.position.bottomPaddingFraction, 0.0001f)
        assertEquals(1.25f, resolved.fractionalTextSize, 0.0001f)
        assertEquals(0xFFFFEB3B.toInt(), resolved.captionStyle.foregroundColor)
    }

    @Test
    fun defaults_and_display_labels_are_stable() {
        assertEquals(SubtitleSize.STANDARD, SubtitleStylePolicy.DEFAULT_SIZE)
        assertEquals(SubtitleBackground.SEMI, SubtitleStylePolicy.DEFAULT_BACKGROUND)
        assertEquals(SubtitleTextColor.WHITE, SubtitleStylePolicy.DEFAULT_TEXT_COLOR)
        assertEquals("白色", SubtitleStylePolicy.displayLabel(SubtitleTextColor.WHITE))
        assertEquals("黄色", SubtitleStylePolicy.displayLabel(SubtitleTextColor.YELLOW))
        assertEquals("琥珀", SubtitleStylePolicy.displayLabel(SubtitleTextColor.AMBER))
        assertEquals("绿色", SubtitleStylePolicy.displayLabel(SubtitleTextColor.GREEN))
        assertEquals("小", SubtitleStylePolicy.displayLabel(SubtitleSize.SMALL))
        assertEquals("标准", SubtitleStylePolicy.displayLabel(SubtitleSize.STANDARD))
        assertEquals("大", SubtitleStylePolicy.displayLabel(SubtitleSize.LARGE))
        assertEquals("超大", SubtitleStylePolicy.displayLabel(SubtitleSize.XLARGE))
        assertEquals("无", SubtitleStylePolicy.displayLabel(SubtitleBackground.NONE))
        assertEquals("描边", SubtitleStylePolicy.displayLabel(SubtitleBackground.OUTLINE))
        assertEquals("半透明", SubtitleStylePolicy.displayLabel(SubtitleBackground.SEMI))
        assertEquals("实底", SubtitleStylePolicy.displayLabel(SubtitleBackground.SOLID))
        assertTrue(SubtitleStylePolicy.CAPTION_BACKGROUNDS.containsAll(SubtitleBackground.entries))
    }

    @Test
    fun every_text_color_and_backing_background_combo_meets_contrast_on_video_frames() {
        val frames = listOf(
            "white" to 0xFFFFFFFF.toInt(),
            "gray" to 0xFF808080.toInt(),
            "black" to 0xFF000000.toInt(),
        )
        val backedBackgrounds = listOf(SubtitleBackground.SEMI, SubtitleBackground.SOLID)
        backedBackgrounds.forEach { background ->
            SubtitleTextColor.entries.forEach { textColor ->
                val style = SubtitleStylePolicy.captionStyle(background, textColor)
                frames.forEach { (frameName, frameArgb) ->
                    val backdrop = compositeOverFrame(style.backgroundColor, frameArgb)
                    val ratio = contrastRatio(style.foregroundColor, backdrop)
                    assertTrue(
                        "$background/$textColor over $frameName contrast=$ratio < 4.5",
                        ratio >= 4.5,
                    )
                }
            }
        }
    }

    @Test
    fun transparent_backgrounds_have_no_opacity_and_outline_carries_black_edge() {
        listOf(SubtitleBackground.NONE, SubtitleBackground.OUTLINE).forEach { background ->
            val style = SubtitleStylePolicy.captionStyle(background)
            assertEquals("$background 背景必须真透明", 0x00000000, style.backgroundColor)
            assertEquals(0x00000000, background.backgroundColor)
        }
        val outline = SubtitleStylePolicy.captionStyle(SubtitleBackground.OUTLINE, SubtitleTextColor.AMBER)
        assertEquals(SubtitleEdgeType.OUTLINE, outline.edgeType)
        assertEquals(0xFF000000.toInt(), outline.edgeColor)
        assertEquals(SubtitleEdgeType.NONE, SubtitleStylePolicy.captionStyle(SubtitleBackground.NONE).edgeType)
    }

    @Test
    fun background_presets_keep_distinct_opacity_progression() {
        val alphaNone = (SubtitleBackground.NONE.backgroundColor ushr 24) and 0xFF
        val alphaOutline = (SubtitleBackground.OUTLINE.backgroundColor ushr 24) and 0xFF
        val alphaSemi = (SubtitleBackground.SEMI.backgroundColor ushr 24) and 0xFF
        val alphaSolid = (SubtitleBackground.SOLID.backgroundColor ushr 24) and 0xFF
        assertEquals(0, alphaNone)
        assertEquals(0, alphaOutline)
        assertTrue(alphaNone < alphaSemi)
        assertTrue(alphaSemi < alphaSolid)
        assertEquals(0xFF, alphaSolid)
        assertEquals(SubtitleEdgeType.OUTLINE, SubtitleBackground.OUTLINE.edgeType)
        assertEquals(SubtitleEdgeType.NONE, SubtitleBackground.NONE.edgeType)
    }

    private fun compositeOverFrame(backgroundColor: Int, frameArgb: Int): Int {
        val alpha = ((backgroundColor ushr 24) and 0xFF) / 255.0
        fun channel(shift: Int): Int {
            val bg = ((backgroundColor ushr shift) and 0xFF) * alpha
            val frame = ((frameArgb ushr shift) and 0xFF) * (1.0 - alpha)
            return (bg + frame).toInt().coerceIn(0, 255)
        }
        return (0xFF shl 24) or (channel(16) shl 16) or (channel(8) shl 8) or channel(0)
    }

    private fun contrastRatio(firstArgb: Int, secondArgb: Int): Double {
        val first = relativeLuminance(firstArgb)
        val second = relativeLuminance(secondArgb)
        return (maxOf(first, second) + 0.05) / (minOf(first, second) + 0.05)
    }

    private fun relativeLuminance(argb: Int): Double {
        fun linearize(channel: Int): Double {
            val normalized = channel / 255.0
            return if (normalized <= 0.04045) {
                normalized / 12.92
            } else {
                Math.pow((normalized + 0.055) / 1.055, 2.4)
            }
        }
        val red = linearize((argb ushr 16) and 0xFF)
        val green = linearize((argb ushr 8) and 0xFF)
        val blue = linearize(argb and 0xFF)
        return 0.2126 * red + 0.7152 * green + 0.0722 * blue
    }
}
