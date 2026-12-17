/*
[INPUT]: 依赖 JUnit 4、同包 ImportUiState/ImportError、domain（MediaFolderTree/MediaCandidate/MediaType）
[OUTPUT]: 导出 ImportViewModelTest（ImportUiState 派生状态：当前节点解析、搜索激活、选中文件夹归一化计数、选中媒体数与预计占用大小，空树与失效路径回退）
[POS]: ui/importflow 导入状态模型的 JVM 单元测试。ImportViewModel 构造依赖 android.app.Application 与静态 MediaStoreScanner.scan(ContentResolver)，在无 Android 运行时/Robolectric 的 JVM 单测中无法实例化；本测试覆盖其 UiState 派生逻辑，浏览状态编解码与恢复由 ImportBrowseStateCodecTest/ImportBrowseRestorePolicyTest 覆盖。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.importflow

import com.liyifan.oneframe.domain.MediaCandidate
import com.liyifan.oneframe.domain.MediaFolderTree
import com.liyifan.oneframe.domain.MediaType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class ImportViewModelTest {
    private val root = MediaFolderTree.build(
        listOf(
            candidate("Movies", "ep1.mp4", 1_000L),
            candidate("Movies", "ep2.mkv", 2_000L),
            candidate("Movies/Season", "ep3.mp4", 4_000L),
            candidate("Music", "song.mp3", 500L, MediaType.AUDIO),
        ),
    )

    @Test
    fun resolves_current_node_from_root_and_returns_null_for_missing_directory() {
        val atSeason = ImportUiState(root = root, currentPath = "Movies/Season")
        assertEquals("Movies/Season", atSeason.currentNode?.path)
        assertEquals("Season", atSeason.currentNode?.name)
        assertEquals(1, atSeason.currentNode?.recursiveMediaCount)

        val atMissing = ImportUiState(root = root, currentPath = "Missing/Dir")
        assertNull(atMissing.currentNode)

        assertNull(ImportUiState().currentNode)
    }

    @Test
    fun search_activity_follows_trimmed_query() {
        assertFalse(ImportUiState(root = root, searchQuery = "").isSearchActive)
        assertFalse(ImportUiState(root = root, searchQuery = "   ").isSearchActive)
        assertEquals(true, ImportUiState(root = root, searchQuery = " ep ").isSearchActive)
    }

    @Test
    fun selected_counts_and_size_normalize_nested_folders() {
        val nested = ImportUiState(
            root = root,
            selectedPaths = setOf("Movies", "Movies/Season", "/Music/"),
        )
        assertEquals(2, nested.selectedFolderCount)
        assertEquals(4, nested.selectedMediaCount)
        assertEquals(7_500L, nested.selectedTotalSizeBytes)

        val seasonAndMusic = ImportUiState(
            root = root,
            selectedPaths = setOf("Movies/Season", "Music"),
        )
        assertEquals(2, seasonAndMusic.selectedFolderCount)
        assertEquals(2, seasonAndMusic.selectedMediaCount)
        assertEquals(4_500L, seasonAndMusic.selectedTotalSizeBytes)

        val deduplicated = ImportUiState(
            root = root,
            selectedPaths = setOf("Music", "/Music/", "Music"),
        )
        assertEquals(1, deduplicated.selectedFolderCount)
        assertEquals(1, deduplicated.selectedMediaCount)
        assertEquals(500L, deduplicated.selectedTotalSizeBytes)
    }

    @Test
    fun empty_selection_and_missing_root_or_paths_yield_zero_preview() {
        val emptySelection = ImportUiState(root = root)
        assertEquals(0, emptySelection.selectedFolderCount)
        assertEquals(0, emptySelection.selectedMediaCount)
        assertEquals(0L, emptySelection.selectedTotalSizeBytes)

        val missingPath = ImportUiState(root = root, selectedPaths = setOf("Deleted"))
        assertEquals(1, missingPath.selectedFolderCount)
        assertEquals(0, missingPath.selectedMediaCount)
        assertEquals(0L, missingPath.selectedTotalSizeBytes)

        val noRoot = ImportUiState(selectedPaths = setOf("Movies"))
        assertEquals(0, noRoot.selectedMediaCount)
        assertEquals(0L, noRoot.selectedTotalSizeBytes)
    }

    @Test
    fun error_model_preserves_optional_detail() {
        assertEquals(ImportError.ScanFailed(null), ImportError.ScanFailed(null))
        assertEquals(ImportError.ScanFailed("denied"), ImportError.ScanFailed("denied"))
        assertEquals(ImportError.ImportFailed(null), ImportError.ImportFailed(null))
        assertEquals(ImportError.ImportFailed("io"), ImportError.ImportFailed("io"))
    }

    private fun candidate(
        directoryPath: String,
        fileName: String,
        sizeBytes: Long,
        mediaType: MediaType = MediaType.VIDEO,
    ): MediaCandidate = MediaCandidate(
        uri = "content://media/$directoryPath/$fileName",
        fileName = fileName,
        title = fileName.substringBeforeLast('.'),
        directoryPath = directoryPath,
        mediaType = mediaType,
        durationMs = 1_000L,
        sizeBytes = sizeBytes,
        dateModifiedMs = 0L,
    )
}
