/*
[INPUT]: 依赖 JUnit 4；依赖主源码 ui.folder.FolderUiState
[OUTPUT]: 导出 FolderSelectionModeTest（多选模式显式标志与空选中状态测试）
[POS]: 目录页状态模型单元测试。锁定多选模式独立于选中集合，零选中也能保持多选模式，默认非多选。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.folder

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FolderSelectionModeTest {
    @Test
    fun selection_mode_can_be_active_with_empty_selection() {
        val state = FolderUiState(selectionMode = true, selectedIds = emptySet())
        assertTrue(state.selectionMode)
        assertTrue(state.selectedIds.isEmpty())
    }

    @Test
    fun selection_mode_defaults_to_false() {
        val state = FolderUiState()
        assertFalse(state.selectionMode)
    }
}
