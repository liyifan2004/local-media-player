/*
[INPUT]: 依赖 JUnit 4 与主源码 ui.components.MediaRowStackPolicy
[OUTPUT]: 导出 MediaRowStackPolicyTest（共享平铺媒体行紧凑阈值在 307/308/309dp 与 1.29/1.3/1.31× 边界的纯 JVM 测试，3 个用例）
[POS]: test/ui/components 的共享媒体行自适应纯规则测试。锁定 MediaRowStackPolicy 在可用宽度低于 308dp 或字体倍率 ≥1.3 时触发尾部操作下移，供搜索/收藏/历史/隐藏/目录五处共同依赖。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.components

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MediaRowStackPolicyTest {
    @Test
    fun stack_actions_below_width_boundary() {
        assertTrue(MediaRowStackPolicy.shouldStackActions(availableWidthDp = 307f, fontScale = 1f))
        assertFalse(MediaRowStackPolicy.shouldStackActions(availableWidthDp = 308f, fontScale = 1f))
        assertFalse(MediaRowStackPolicy.shouldStackActions(availableWidthDp = 309f, fontScale = 1f))
    }

    @Test
    fun stack_actions_at_font_scale_boundary() {
        assertFalse(MediaRowStackPolicy.shouldStackActions(availableWidthDp = 600f, fontScale = 1.29f))
        assertTrue(MediaRowStackPolicy.shouldStackActions(availableWidthDp = 600f, fontScale = 1.3f))
        assertTrue(MediaRowStackPolicy.shouldStackActions(availableWidthDp = 600f, fontScale = 1.31f))
    }

    @Test
    fun wide_row_with_normal_font_scale_keeps_inline_actions() {
        assertFalse(MediaRowStackPolicy.shouldStackActions(availableWidthDp = 360f, fontScale = 1f))
    }
}
