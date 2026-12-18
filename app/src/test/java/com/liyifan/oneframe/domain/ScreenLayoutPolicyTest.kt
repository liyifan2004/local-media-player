/*
[INPUT]: 依赖 JUnit 4；依赖主源码 domain.ScreenLayoutPolicy
[OUTPUT]: 导出 ScreenLayoutPolicyTest（断点分类、主题网格列数与大字体倍率降单列、宽屏内容限宽、横向卡片宽度随字号、横竖屏判断、扣除内边距与间距的自适应网格列数、音频封面尺寸测试）
[POS]: domain 层屏幕布局规则的单元测试。锁定横竖屏阈值、最小两列与横屏紧凑封面尺寸。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ScreenLayoutPolicyTest {
    @Test
    fun detects_landscape_only_when_width_exceeds_height() {
        assertFalse(ScreenLayoutPolicy.isLandscape(411f, 891f))
        assertTrue(ScreenLayoutPolicy.isLandscape(891f, 411f))
    }

    @Test
    fun grid_columns_scale_with_width_but_never_below_two() {
        assertEquals(2, ScreenLayoutPolicy.gridColumns(411f, 180f))
        assertEquals(4, ScreenLayoutPolicy.gridColumns(891f, 180f))
        assertEquals(2, ScreenLayoutPolicy.gridColumns(320f, 180f))
    }

    @Test
    fun grid_columns_subtract_page_padding_and_gutter_to_respect_min_tile_width() {
        // 1280dp 扣两侧 32dp 与 6 个 12dp 间距后 6 列每列约 198dp；旧公式会给出 7 列（约 168dp < 180dp）。
        assertEquals(6, ScreenLayoutPolicy.gridColumns(1280f, 180f))
        // 每列实际宽度反推不低于最小瓦片宽度。
        val width = 1280f
        val columns = ScreenLayoutPolicy.gridColumns(width, 180f)
        val usable = (
            width - ScreenLayoutPolicy.GRID_HORIZONTAL_PADDING_DP -
                (columns - 1) * ScreenLayoutPolicy.GRID_SPACING_DP
            ) / columns
        assertTrue(usable >= 180f)
        // 自定义内边距/间距与非法最小宽度回退。
        assertEquals(2, ScreenLayoutPolicy.gridColumns(400f, 0f))
        assertEquals(2, ScreenLayoutPolicy.gridColumns(20f, 180f))
        assertEquals(3, ScreenLayoutPolicy.gridColumns(600f, 180f))
    }

    @Test
    fun audio_artwork_size_is_compact_in_landscape() {
        assertEquals(196, ScreenLayoutPolicy.audioArtworkSizeDp(411f, 891f))
        assertEquals(160, ScreenLayoutPolicy.audioArtworkSizeDp(891f, 411f))
        assertEquals(120, ScreenLayoutPolicy.audioArtworkSizeDp(640f, 320f))
    }

    @Test
    fun width_class_uses_compact_medium_expanded_breakpoints() {
        assertEquals(ScreenWidthClass.COMPACT, ScreenLayoutPolicy.widthClass(320f))
        assertEquals(ScreenWidthClass.COMPACT, ScreenLayoutPolicy.widthClass(599f))
        assertEquals(ScreenWidthClass.MEDIUM, ScreenLayoutPolicy.widthClass(600f))
        assertEquals(ScreenWidthClass.MEDIUM, ScreenLayoutPolicy.widthClass(839f))
        assertEquals(ScreenWidthClass.EXPANDED, ScreenLayoutPolicy.widthClass(840f))
        assertEquals(ScreenWidthClass.EXPANDED, ScreenLayoutPolicy.widthClass(1280f))
    }

    @Test
    fun theme_grid_columns_are_two_until_expanded_four() {
        assertEquals(2, ScreenLayoutPolicy.themeGridColumns(320f))
        assertEquals(2, ScreenLayoutPolicy.themeGridColumns(720f))
        assertEquals(4, ScreenLayoutPolicy.themeGridColumns(840f))
        assertEquals(4, ScreenLayoutPolicy.themeGridColumns(1280f))
    }

    @Test
    fun theme_grid_collapses_to_single_column_at_large_font_scale() {
        assertEquals(1, ScreenLayoutPolicy.themeGridColumns(411f, fontScale = 1.5f))
        assertEquals(1, ScreenLayoutPolicy.themeGridColumns(411f, fontScale = 2.0f))
        assertEquals(1, ScreenLayoutPolicy.themeGridColumns(1280f, fontScale = 2.0f))
        assertEquals(2, ScreenLayoutPolicy.themeGridColumns(411f, fontScale = 1.3f))
        assertEquals(4, ScreenLayoutPolicy.themeGridColumns(1280f, fontScale = 1.0f))
    }

    @Test
    fun content_max_width_applies_only_on_expanded_screens() {
        assertEquals(null, ScreenLayoutPolicy.contentMaxWidthDp(411f))
        assertEquals(null, ScreenLayoutPolicy.contentMaxWidthDp(720f))
        assertEquals(840, ScreenLayoutPolicy.contentMaxWidthDp(840f))
        assertEquals(840, ScreenLayoutPolicy.contentMaxWidthDp(1280f))
    }

    @Test
    fun recent_card_width_grows_with_font_scale() {
        assertEquals(168, ScreenLayoutPolicy.recentCardWidthDp(1.0f))
        assertEquals(168, ScreenLayoutPolicy.recentCardWidthDp(1.09f))
        assertEquals(188, ScreenLayoutPolicy.recentCardWidthDp(1.1f))
        assertEquals(188, ScreenLayoutPolicy.recentCardWidthDp(1.24f))
        assertEquals(208, ScreenLayoutPolicy.recentCardWidthDp(1.25f))
        assertEquals(208, ScreenLayoutPolicy.recentCardWidthDp(2.0f))
    }
}
