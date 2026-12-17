/*
[INPUT]: 依赖 JUnit 4；依赖主源码 domain.FontScaleOption 与 ui.components.shouldWrapAppTopBarText
[OUTPUT]: 导出 AppTopBarFontScaleTest（顶栏换行阈值在 1.3× XLARGE 边界触发与 1.29×/1.15× 不触发的 4 个用例）
[POS]: test/ui/components 的顶栏大字号换行阈值边界单测。锁定应用最大档字体倍率 1.3× 必须触发两行换行，避免用 > 漏掉边界。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.components

import com.liyifan.oneframe.domain.FontScaleOption
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppTopBarFontScaleTest {
    @Test
    fun xlarge_font_scale_boundary_wraps_top_bar_text() {
        assertTrue(shouldWrapAppTopBarText(FontScaleOption.XLARGE.scale))
        assertTrue(shouldWrapAppTopBarText(1.3f))
    }

    @Test
    fun just_below_xlarge_threshold_keeps_single_line() {
        assertFalse(shouldWrapAppTopBarText(1.299f))
        assertFalse(shouldWrapAppTopBarText(1.25f))
    }

    @Test
    fun large_font_scale_option_does_not_wrap() {
        assertFalse(shouldWrapAppTopBarText(FontScaleOption.LARGE.scale))
    }

    @Test
    fun larger_font_scales_keep_wrapping() {
        assertTrue(shouldWrapAppTopBarText(1.31f))
        assertTrue(shouldWrapAppTopBarText(1.4f))
        assertTrue(shouldWrapAppTopBarText(2.0f))
    }
}
