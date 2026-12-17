/*
[INPUT]: 依赖 JUnit 4、同包 ImportUiState/ImportError、domain（MediaFolderTree/MediaCandidate/MediaType）
[OUTPUT]: 导出 ImportViewModelTest（ImportUiState 派生状态、强制重扫启动决策、导入完成终态归约与错误模型）
[POS]: ui/importflow 导入状态模型的 JVM 单元测试。ImportViewModel 构造依赖 android.app.Application 与静态 MediaStoreScanner.scan(ContentResolver)，在无 Android 运行时/Robolectric 的 JVM 单测中无法实例化；本测试覆盖其 UiState 派生逻辑，浏览状态编解码与恢复由 ImportBrowseStateCodecTest/ImportBrowseRestorePolicyTest 覆盖。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.importflow

import com.liyifan.oneframe.domain.MediaCandidate
import com.liyifan.oneframe.domain.MediaFolderTree
import com.liyifan.oneframe.domain.ImportSummary
import com.liyifan.oneframe.data.ImportTaskState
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

    @Test
    fun force_rescan_during_initial_scan_restarts_instead_of_being_dropped() {
        assertEquals(
            ScanStartDecision.RESTART,
            decideScanStart(isImporting = false, isLoading = true, hasRoot = false, force = true),
        )
        assertEquals(
            ScanStartDecision.IGNORE,
            decideScanStart(isImporting = false, isLoading = true, hasRoot = false, force = false),
        )
        assertEquals(
            ScanStartDecision.IGNORE,
            decideScanStart(isImporting = false, isLoading = false, hasRoot = true, force = false),
        )
        assertEquals(
            ScanStartDecision.START,
            decideScanStart(isImporting = false, isLoading = false, hasRoot = true, force = true),
        )
        assertEquals(
            ScanStartDecision.IGNORE,
            decideScanStart(isImporting = true, isLoading = false, hasRoot = false, force = true),
        )
    }

    @Test
    fun import_completion_is_observable_for_current_composition_and_notice_when_left() {
        val summary = ImportSummary(
            foldersImported = 1,
            foldersReused = 0,
            filesImported = 3,
            filesSkipped = 0,
        )
        val inSession = ImportUiState(isImporting = true).withImportSucceeded(
            summary = summary,
            sourcePaths = setOf("Movies"),
            returnToCaller = true,
        )
        assertEquals(false, inSession.isImporting)
        assertEquals(ImportCompletion(summary, listOf("Movies")), inSession.completedImportResult)
        assertNull(inSession.pendingNotice)

        val leftPage = ImportUiState(isImporting = true).withImportSucceeded(
            summary = summary,
            sourcePaths = setOf("Movies"),
            returnToCaller = false,
        )
        assertEquals(ImportNotice.Succeeded(summary), leftPage.pendingNotice)
        assertNull(leftPage.completedImportResult)

        val failedInSession = ImportUiState(isImporting = true).withImportFailed(
            detail = "io",
            returnToCaller = true,
        )
        assertEquals(ImportError.ImportFailed("io"), failedInSession.errorMessage)
        assertNull(failedInSession.pendingNotice)

        val failedLeft = ImportUiState(isImporting = true).withImportFailed(
            detail = "io",
            returnToCaller = false,
        )
        assertEquals(ImportNotice.Failed("io"), failedLeft.pendingNotice)
        assertNull(failedLeft.errorMessage)
    }

    @Test
    fun import_task_state_maps_terminal_states_to_notices_only() {
        val summary = ImportSummary(
            foldersImported = 1,
            foldersReused = 0,
            filesImported = 2,
            filesSkipped = 1,
        )
        assertNull(importTaskStateNotice(ImportTaskState.Idle))
        assertNull(importTaskStateNotice(ImportTaskState.Running))
        assertEquals(
            ImportNotice.Succeeded(summary),
            importTaskStateNotice(ImportTaskState.Succeeded(summary, setOf("Movies"))),
        )
        assertEquals(
            ImportNotice.Failed("io"),
            importTaskStateNotice(ImportTaskState.Failed("io")),
        )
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
