/*
[INPUT]: 依赖 JUnit 4、kotlinx.coroutines（runBlocking/withTimeout/flow.first、Unconfined 调度器）、同包 HomeViewModel/HomeUiState/HomeMessage、data.MediaRepository/ImportedFolderEntity、domain.MediaType、R.string 与 testing 的 MainDispatcherRule/Fake 存储
[OUTPUT]: 导出 HomeViewModelTest（首页聚合统计与继续观看卡片、文件夹重命名成功消息与失败仅回调、删除文件夹清理、清空最近播放、重扫分类权限缺失提示）
[POS]: ui/home ViewModel 的 JVM 单元测试，使用内存 Fake DAO 验证首页派生状态（经 Dispatchers.Default 计算后等待 Ready）与文件夹写操作消息状态机；重命名失败只回调弹窗、不写入全局 Snackbar 消息。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.home

import com.liyifan.oneframe.R
import com.liyifan.oneframe.data.ImportedFolderEntity
import com.liyifan.oneframe.data.MediaRepository
import com.liyifan.oneframe.data.MediaStoreScanResult
import com.liyifan.oneframe.domain.MediaType
import com.liyifan.oneframe.testing.FakeImportedFolderDao
import com.liyifan.oneframe.testing.FakeMediaItemDao
import com.liyifan.oneframe.testing.FakeTagDao
import com.liyifan.oneframe.testing.MainDispatcherRule
import com.liyifan.oneframe.testing.makeMediaItem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(UnconfinedTestDispatcher())

    private data class Fixture(
        val viewModel: HomeViewModel,
        val folderDao: FakeImportedFolderDao,
        val mediaDao: FakeMediaItemDao,
    )

    private fun createFixture(
        hasMediaTypeAccess: (MediaType) -> Boolean = { true },
        scanMediaStore: (suspend () -> MediaStoreScanResult)? = null,
    ): Fixture {
        val mediaDao = FakeMediaItemDao(
            initial = listOf(
                makeMediaItem(
                    id = 1L,
                    folderId = 1L,
                    title = "Episode 1",
                    fileName = "ep1.mp4",
                    mediaType = MediaType.VIDEO,
                    relativePath = "ep1.mp4",
                    positionMs = 10_000L,
                    durationMs = 60_000L,
                    lastPlayedAt = 200L,
                    sizeBytes = 1_000L,
                ),
                makeMediaItem(
                    id = 2L,
                    folderId = 1L,
                    title = "Episode 2",
                    fileName = "ep2.mp4",
                    mediaType = MediaType.VIDEO,
                    relativePath = "ep2.mp4",
                    durationMs = 60_000L,
                    lastPlayedAt = 100L,
                    sizeBytes = 2_000L,
                ),
                makeMediaItem(
                    id = 3L,
                    folderId = 1L,
                    title = "Theme",
                    fileName = "theme.mp3",
                    mediaType = MediaType.AUDIO,
                    relativePath = "Music/theme.mp3",
                    parentPath = "Music",
                    sizeBytes = 500L,
                ),
                makeMediaItem(
                    id = 4L,
                    folderId = 1L,
                    title = "Favorite",
                    fileName = "fav.mp4",
                    mediaType = MediaType.VIDEO,
                    relativePath = "fav.mp4",
                    isFavorite = true,
                    sizeBytes = 1_500L,
                ),
            ),
        )
        val folderDao = FakeImportedFolderDao(
            initial = listOf(
                ImportedFolderEntity(id = 1L, name = "Show", sourcePath = "Show", importedAt = 1L),
            ),
            mediaDao = mediaDao,
        )
        val repository = MediaRepository(
            folderDao = folderDao,
            mediaItemDao = mediaDao,
            externalScope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined),
            tagDao = FakeTagDao(),
        )
        return Fixture(
            viewModel = HomeViewModel(
                repository = repository,
                hasMediaPermission = { true },
                hasMediaTypeAccess = hasMediaTypeAccess,
                scanMediaStore = scanMediaStore,
                computationDispatcher = Dispatchers.Unconfined,
                ioDispatcher = Dispatchers.Unconfined,
            ),
            folderDao = folderDao,
            mediaDao = mediaDao,
        )
    }

    @Test
    fun builds_ready_state_with_folder_counts_and_continue_card() = runBlocking {
        val fixture = createFixture()
        val ready = withTimeout(5_000L) {
            fixture.viewModel.uiState.first { it is HomeUiState.Ready }
        } as HomeUiState.Ready

        assertEquals(4, ready.totalMediaCount)
        val summary = ready.folders.single()
        assertEquals("Show", summary.folder.name)
        assertEquals(3, summary.videoCount)
        assertEquals(1, summary.audioCount)
        assertEquals(1, summary.subfolderCount)
        assertEquals(5_000L, summary.totalSizeBytes)
        assertEquals(3, summary.coverItems.size)
        assertEquals(listOf(1L, 2L), ready.recentlyPlayed.map { it.id })
        assertEquals(listOf(4L), ready.favorites.map { it.id })
        assertEquals(1L, ready.continueCard?.primaryItem?.id)
        assertTrue(ready.continueCard?.isResume == true)
    }

    @Test
    fun rename_folder_emits_success_or_validation_message() = runBlocking {
        val fixture = createFixture()
        val viewModel = fixture.viewModel

        var result: HomeMessage? = null
        var invocations = 0
        viewModel.renameFolder(1L, "  New Name  ") {
            invocations++
            result = it
        }
        assertEquals(1, invocations)
        assertNull(result)
        assertEquals("New Name", fixture.folderDao.currentFolders().single().name)
        assertEquals(R.string.home_rename_success_format, viewModel.rescanState.value.message?.resId)
        viewModel.consumeRescanMessage()
        assertNull(viewModel.rescanState.value.message)

        viewModel.renameFolder(1L, "   ") { result = it }
        assertEquals(R.string.folder_alias_error_empty, result?.resId)
        assertNull(viewModel.rescanState.value.message)
    }

    @Test
    fun rescan_reports_permission_required_when_existing_media_type_is_not_readable() = runTest(mainDispatcherRule.testDispatcher) {
        val fixture = createFixture(
            hasMediaTypeAccess = { mediaType -> mediaType != MediaType.AUDIO },
            scanMediaStore = { error("permission check must run before scanning") },
        )
        fixture.viewModel.rescanFolder(1L)
        advanceUntilIdle()
        val state = fixture.viewModel.rescanState.value
        assertEquals(R.string.home_rescan_permission_required, state.message?.resId)
        assertEquals(true, state.message?.openSettingsAction)
        assertNull(state.scanningFolderId)
    }

    @Test
    fun rescan_reports_permission_required_when_scanner_skips_denied_media_type() = runTest(mainDispatcherRule.testDispatcher) {
        val fixture = createFixture(
            scanMediaStore = {
                MediaStoreScanResult(
                    candidates = emptyList(),
                    deniedMediaTypes = setOf(MediaType.AUDIO),
                )
            },
        )
        fixture.viewModel.rescanFolder(1L)
        advanceUntilIdle()
        val state = fixture.viewModel.rescanState.value
        assertEquals(R.string.home_rescan_permission_required, state.message?.resId)
        assertEquals(true, state.message?.openSettingsAction)
        assertNull(state.scanningFolderId)
    }

    @Test
    fun rescan_permission_check_only_flags_denied_types_needed_by_folder() {
        assertEquals(
            true,
            rescanRequiresMissingPermission(
                existingMediaTypes = setOf(MediaType.AUDIO),
                deniedMediaTypes = setOf(MediaType.AUDIO),
            ),
        )
        assertEquals(
            true,
            rescanRequiresMissingPermission(
                existingMediaTypes = emptySet(),
                deniedMediaTypes = setOf(MediaType.VIDEO),
            ),
        )
        assertEquals(
            false,
            rescanRequiresMissingPermission(
                existingMediaTypes = setOf(MediaType.AUDIO),
                deniedMediaTypes = setOf(MediaType.VIDEO),
            ),
        )
        assertEquals(
            false,
            rescanRequiresMissingPermission(
                existingMediaTypes = setOf(MediaType.AUDIO),
                deniedMediaTypes = emptySet(),
            ),
        )
    }

    @Test
    fun delete_folder_and_clear_recently_played_update_storage() = runBlocking {
        val fixture = createFixture()
        val viewModel = fixture.viewModel

        viewModel.clearRecentlyPlayed()
        assertTrue(fixture.mediaDao.currentItems().all { it.lastPlayedAt == null })

        viewModel.deleteFolder(1L)
        assertTrue(fixture.folderDao.currentFolders().isEmpty())
        assertTrue(fixture.mediaDao.currentItems().isEmpty())
    }
}
