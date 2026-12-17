/*
[INPUT]: 依赖 JUnit 4 与主源码 ui.favorites.shouldStackFavoriteRowActions
[OUTPUT]: 导出 FavoritesRowLayoutPolicyTest（收藏列表行紧凑阈值与字体倍率切换 2 个用例）
[POS]: test/ui/favorites 的收藏行自适应纯规则测试。锁定列表容器计算的紧凑标志边界。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.favorites

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FavoritesRowLayoutPolicyTest {
    @Test
    fun row_stacks_actions_below_width_threshold() {
        assertTrue(shouldStackFavoriteRowActions(availableWidthDp = 307.9f, fontScale = 1f))
        assertFalse(shouldStackFavoriteRowActions(availableWidthDp = 308f, fontScale = 1f))
    }

    @Test
    fun row_stacks_actions_at_large_font_scale() {
        assertTrue(shouldStackFavoriteRowActions(availableWidthDp = 600f, fontScale = 1.3f))
        assertFalse(shouldStackFavoriteRowActions(availableWidthDp = 600f, fontScale = 1.29f))
    }
}
