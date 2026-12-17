/*
[INPUT]: 依赖 JUnit 4；依赖主源码 ui.folder.resolveFolderInitialPath
[OUTPUT]: 导出 FolderPathFallbackTest（有效嵌套路径保留、缺失路径回落根目录、空路径与目录集合为空场景）
[POS]: ui/folder 的深链初始路径校验单元测试。锁定 resolveFolderInitialPath 仅接受条目父路径构建出的目录，未知路径回落根目录。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.folder

import org.junit.Assert.assertEquals
import org.junit.Test

class FolderPathFallbackTest {
    @Test
    fun keeps_normalized_path_when_present_in_directory_set() {
        val parentPaths = listOf("Season", "Season/Extras")
        assertEquals("Season", resolveFolderInitialPath("/Season/", parentPaths))
        assertEquals("Season/Extras", resolveFolderInitialPath("Season/Extras", parentPaths))
    }

    @Test
    fun falls_back_to_root_for_missing_or_empty_paths() {
        val parentPaths = listOf("Season")
        assertEquals("", resolveFolderInitialPath("Missing", parentPaths))
        assertEquals("", resolveFolderInitialPath("", parentPaths))
        assertEquals("", resolveFolderInitialPath("Season", emptyList()))
    }
}
