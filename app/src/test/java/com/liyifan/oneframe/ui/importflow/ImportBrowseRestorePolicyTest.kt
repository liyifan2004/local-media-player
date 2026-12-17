/*
[INPUT]: 依赖 JUnit 4；依赖主源码 ui.importflow.ImportBrowseState、ImportBrowseRestorePolicy；依赖 domain.MediaCandidate、MediaType、MediaFolderTree
[OUTPUT]: 导出 ImportBrowseRestorePolicyTest（有效路径恢复、失效路径回落、部分失效过滤、父子重叠归一化与失效数量报告测试）
[POS]: ui/importflow 的单元测试。锁定 ImportBrowseRestorePolicy 在新扫描树中对保存路径的存在性校验、选择归一化与 restoreWithReport 失效计数行为。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.importflow

import com.liyifan.oneframe.domain.MediaCandidate
import com.liyifan.oneframe.domain.MediaFolderTree
import com.liyifan.oneframe.domain.MediaType
import org.junit.Assert.assertEquals
import org.junit.Test

class ImportBrowseRestorePolicyTest {
    private val root = MediaFolderTree.build(
        listOf(
            candidate("Movies/A", "ep1.mp4", MediaType.VIDEO),
            candidate("Music", "song.mp3", MediaType.AUDIO),
        ),
    )

    @Test
    fun restore_keeps_existing_current_path_and_selections() {
        val saved = ImportBrowseState(
            currentPath = "Movies/A",
            selectedPaths = setOf("Movies", "Music"),
        )
        assertEquals(saved, ImportBrowseRestorePolicy.restore(saved, root))
    }

    @Test
    fun restore_falls_back_to_root_when_current_path_missing() {
        val restored = ImportBrowseRestorePolicy.restore(
            ImportBrowseState(currentPath = "Deleted/Deep", selectedPaths = setOf("Music")),
            root,
        )
        assertEquals("", restored.currentPath)
        assertEquals(setOf("Music"), restored.selectedPaths)
    }

    @Test
    fun restore_drops_missing_selections_but_keeps_valid_ones() {
        val restored = ImportBrowseRestorePolicy.restore(
            ImportBrowseState(
                currentPath = "Music",
                selectedPaths = setOf("Movies/A", "Deleted", "Music"),
            ),
            root,
        )
        assertEquals("Music", restored.currentPath)
        assertEquals(setOf("Movies/A", "Music"), restored.selectedPaths)
    }

    @Test
    fun restore_normalizes_overlapping_parent_and_child_selection() {
        val restored = ImportBrowseRestorePolicy.restore(
            ImportBrowseState(currentPath = "Movies", selectedPaths = setOf("Movies", "Movies/A")),
            root,
        )
        assertEquals(setOf("Movies"), restored.selectedPaths)
    }

    @Test
    fun restore_normalizes_leading_and_trailing_slashes_and_duplicates() {
        val restored = ImportBrowseRestorePolicy.restore(
            ImportBrowseState(
                currentPath = "/Movies/A/",
                selectedPaths = setOf("/Music/", "Music", "Movies/A/"),
            ),
            root,
        )
        assertEquals("Movies/A", restored.currentPath)
        assertEquals(setOf("Music", "Movies/A"), restored.selectedPaths)
    }

    @Test
    fun restore_keeps_root_selection_and_drops_covered_descendants() {
        val restored = ImportBrowseRestorePolicy.restore(
            ImportBrowseState(currentPath = "", selectedPaths = setOf("", "Movies")),
            root,
        )
        assertEquals("", restored.currentPath)
        assertEquals(setOf(""), restored.selectedPaths)
    }

    @Test
    fun restore_report_counts_missing_selections() {
        val report = ImportBrowseRestorePolicy.restoreWithReport(
            ImportBrowseState(
                currentPath = "Music",
                selectedPaths = setOf("Movies/A", "Deleted/One", "Deleted/Two", "Music"),
            ),
            root,
        )
        assertEquals(setOf("Movies/A", "Music"), report.state.selectedPaths)
        assertEquals(2, report.droppedSelectionCount)
    }

    @Test
    fun restore_empty_state_stays_at_root_with_no_selection() {
        assertEquals(
            ImportBrowseState(currentPath = "", selectedPaths = emptySet()),
            ImportBrowseRestorePolicy.restore(ImportBrowseState(), root),
        )
    }

    private fun candidate(directoryPath: String, fileName: String, mediaType: MediaType) =
        MediaCandidate(
            uri = "content://media/$directoryPath/$fileName",
            fileName = fileName,
            title = fileName,
            directoryPath = directoryPath,
            mediaType = mediaType,
            durationMs = 1_000L,
            sizeBytes = 1_024L,
            dateModifiedMs = 0L,
        )
}
