/*
[INPUT]: 依赖 JUnit 4；依赖主源码 domain.ImportedFolderStatus 与 ui.importflow（importedFolderStatus、normalizeImportedFolderPaths）
[OUTPUT]: 导出 ImportFolderStatusTest（预归一化已导入路径的精确/祖先/相似前缀与根导入判定测试）
[POS]: ui/importflow 的已导入文件夹标记纯规则测试。锁定 O(路径段数) 判定与 domain ImportedFolderMarkerPolicy 语义一致。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.importflow

import com.liyifan.oneframe.domain.ImportedFolderStatus
import org.junit.Assert.assertEquals
import org.junit.Test

class ImportFolderStatusTest {
    @Test
    fun exact_ancestor_and_similar_prefix_states() {
        val imported = normalizeImportedFolderPaths(setOf("Movies/", "Music/Album"))
        assertEquals(ImportedFolderStatus.EXACT, importedFolderStatus("Movies", imported))
        assertEquals(
            ImportedFolderStatus.EXACT,
            importedFolderStatus("/Movies/", imported),
        )
        assertEquals(
            ImportedFolderStatus.ANCESTOR_IMPORTED,
            importedFolderStatus("Music/Album/Live", imported),
        )
        assertEquals(ImportedFolderStatus.NONE, importedFolderStatus("Movies2", imported))
        assertEquals(ImportedFolderStatus.NONE, importedFolderStatus("Music", imported))
        assertEquals(ImportedFolderStatus.NONE, importedFolderStatus("Music/Album2", imported))
    }

    @Test
    fun imported_root_covers_all_non_root_paths() {
        val imported = normalizeImportedFolderPaths(setOf(""))
        assertEquals(ImportedFolderStatus.EXACT, importedFolderStatus("", imported))
        assertEquals(
            ImportedFolderStatus.ANCESTOR_IMPORTED,
            importedFolderStatus("Movies/Trip", imported),
        )
    }
}
