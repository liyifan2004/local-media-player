/*
[INPUT]: 依赖 JUnit 4 与主源码 ui.folder.shouldStackFolderMediaRowActions
[OUTPUT]: 导出 FolderRowLayoutPolicyTest（目录媒体列表行紧凑阈值与字体倍率切换 2 个用例）
[POS]: test/ui/folder 的列表行自适应纯规则测试。锁定列表容器计算的紧凑标志在 308dp 与 1.3 字体倍率边界切换。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.folder

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FolderRowLayoutPolicyTest {
    @Test
    fun row_stacks_actions_below_width_threshold() {
        assertTrue(shouldStackFolderMediaRowActions(availableWidthDp = 307.9f, fontScale = 1f))
        assertFalse(shouldStackFolderMediaRowActions(availableWidthDp = 308f, fontScale = 1f))
        assertFalse(shouldStackFolderMediaRowActions(availableWidthDp = 360f, fontScale = 1f))
    }

    @Test
    fun row_stacks_actions_at_large_font_scale() {
        assertTrue(shouldStackFolderMediaRowActions(availableWidthDp = 600f, fontScale = 1.3f))
        assertFalse(shouldStackFolderMediaRowActions(availableWidthDp = 600f, fontScale = 1.29f))
    }
}
