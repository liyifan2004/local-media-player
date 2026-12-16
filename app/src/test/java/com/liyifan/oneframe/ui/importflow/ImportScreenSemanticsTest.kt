/*
[INPUT]: 依赖 JUnit 4；依赖主源码 ui.importflow.folderSelectionStateDescription
[OUTPUT]: 导出 ImportScreenSemanticsTest（导入行无障碍状态描述映射的 3 个用例）
[POS]: ui/importflow 的单元测试。锁定未选中、已选中、已包含在上级文件夹中三种状态描述互不混淆。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.importflow

import org.junit.Assert.assertEquals
import org.junit.Test

class ImportScreenSemanticsTest {
    @Test
    fun state_description_is_unselected_when_not_selected_nor_covered() {
        assertEquals("未选中", folderSelectionStateDescription(selected = false, coveredByAncestor = false))
    }

    @Test
    fun state_description_is_selected_when_directly_selected() {
        assertEquals("已选中", folderSelectionStateDescription(selected = true, coveredByAncestor = false))
    }

    @Test
    fun state_description_prefers_covered_by_ancestor() {
        assertEquals(
            "已包含在上级文件夹中",
            folderSelectionStateDescription(selected = true, coveredByAncestor = true),
        )
    }
}
