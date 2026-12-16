/*
[INPUT]: 依赖 JUnit 4；依赖主源码 domain.ScreenLayoutPolicy
[OUTPUT]: 导出 ScreenLayoutPolicyTest（横竖屏判断、自适应网格列数与音频封面尺寸测试）
[POS]: domain 层屏幕布局规则的单元测试。锁定横竖屏阈值、最小两列与横屏紧凑封面尺寸。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.localmediaplayer.domain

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
    fun audio_artwork_size_is_compact_in_landscape() {
        assertEquals(196, ScreenLayoutPolicy.audioArtworkSizeDp(411f, 891f))
        assertEquals(160, ScreenLayoutPolicy.audioArtworkSizeDp(891f, 411f))
        assertEquals(120, ScreenLayoutPolicy.audioArtworkSizeDp(640f, 320f))
    }
}
