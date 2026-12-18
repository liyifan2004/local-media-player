/*
[INPUT]: 依赖 JUnit 4、kotlinx-coroutines-test、同包 FavoritesViewModel/FavoritesUiState/FavoritesMessage、data.MediaRepository/MediaTagCrossRef/TagEntity、domain.FavoritesFilter/MediaSortField/MediaType 与 testing 的 MainDispatcherRule/Fake 存储
[OUTPUT]: 导出 FavoritesViewModelTest（收藏聚合与统计、类型/标签筛选与标签删除回落、排序切换、SavedStateHandle 筛选标签与排序持久化恢复、数据流失败转 Error 与 retryLoad 重订阅（含标签摘要/关联流重启）、取消收藏与隐藏成功/失败消息、单条与多条目按媒体 id 定向撤销恢复收藏与隐藏、清除全部收藏含隐藏收藏与总数消息）
[POS]: ui/favorites ViewModel 的 JVM 单元测试，用内存 Fake DAO 覆盖收藏页筛选排序与写库失败回退状态机。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.favorites

import androidx.lifecycle.SavedStateHandle
import com.liyifan.oneframe.data.ImportedFolderDao
import com.liyifan.oneframe.data.ImportedFolderEntity
import com.liyifan.oneframe.data.MediaRepository
import com.liyifan.oneframe.data.MediaTagCrossRef
import com.liyifan.oneframe.data.TagDao
import com.liyifan.oneframe.data.TagEntity
import com.liyifan.oneframe.domain.FavoritesFilter
import com.liyifan.oneframe.domain.MediaSortField
import com.liyifan.oneframe.domain.MediaTagPair
import com.liyifan.oneframe.domain.MediaType
import com.liyifan.oneframe.domain.SortDirection
import com.liyifan.oneframe.domain.TagSummary
import com.liyifan.oneframe.testing.FakeImportedFolderDao
import com.liyifan.oneframe.testing.FakeMediaItemDao
import com.liyifan.oneframe.testing.FakeTagDao
import com.liyifan.oneframe.testing.MainDispatcherRule
import com.liyifan.oneframe.testing.makeMediaItem
import kotlin.coroutines.CoroutineContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class FavoritesViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private data class Fixture(
        val viewModel: FavoritesViewModel,
        val mediaDao: FakeMediaItemDao,
        val tagDao: TagDao,
    )

    private class RecordingDispatcher(
        private val delegate: CoroutineDispatcher,
    ) : CoroutineDispatcher() {
        var dispatchCount = 0

        override fun dispatch(context: CoroutineContext, block: Runnable) {
            dispatchCount++
            delegate.dispatch(context, block)
        }
    }

    private class FailureToggle(var fail: Boolean = false)

    private class FailingFolderDao(
        private val delegate: ImportedFolderDao,
        private val toggle: FailureToggle,
    ) : ImportedFolderDao by delegate {
        override fun observeAll(): Flow<List<ImportedFolderEntity>> =
            if (toggle.fail) {
                flow { throw IllegalStateException("db closed") }
            } else {
                delegate.observeAll()
            }
    }

    private class FailingTagDao(
        private val delegate: TagDao,
        private val toggle: FailureToggle,
    ) : TagDao by delegate {
        override fun observeSummaries(): Flow<List<TagSummary>> =
            if (toggle.fail) {
                flow { throw IllegalStateException("db closed") }
            } else {
                delegate.observeSummaries()
            }

        override fun observeAllMediaTagPairs(): Flow<List<MediaTagPair>> =
            if (toggle.fail) {
                flow { throw IllegalStateException("db closed") }
            } else {
                delegate.observeAllMediaTagPairs()
            }
    }

    private fun createFixture(
        scope: kotlinx.coroutines.CoroutineScope,
        folderSourcePath: String = "Movies",
        computationDispatcher: CoroutineDispatcher = UnconfinedTestDispatcher(
            mainDispatcherRule.testDispatcher.scheduler,
        ),
        folderFailure: FailureToggle? = null,
        tagFailure: FailureToggle? = null,
        savedStateHandle: SavedStateHandle? = null,
    ): Fixture {
        val mediaDao = FakeMediaItemDao(
            initial = listOf(
                makeMediaItem(
                    id = 1L,
                    folderId = 1L,
                    title = "Alpha",
                    fileName = "alpha.mp4",
                    mediaType = MediaType.VIDEO,
                    sizeBytes = 1_000L,
                    addedAt = 100L,
                    isFavorite = true,
                ),
                makeMediaItem(
                    id = 2L,
                    folderId = 1L,
                    title = "Beta",
                    fileName = "beta.mp3",
                    mediaType = MediaType.AUDIO,
                    sizeBytes = 3_000L,
                    addedAt = 200L,
                    isFavorite = true,
                ),
                makeMediaItem(
                    id = 3L,
                    folderId = 1L,
                    title = "Not Favorite",
                    fileName = "gamma.mp4",
                    mediaType = MediaType.VIDEO,
                    addedAt = 300L,
                ),
            ),
        )
        val baseFolderDao = FakeImportedFolderDao(
            initial = listOf(
                ImportedFolderEntity(id = 1L, name = "Movies", sourcePath = folderSourcePath, importedAt = 1L),
            ),
            mediaDao = mediaDao,
        )
        val folderDao: ImportedFolderDao = if (folderFailure != null) {
            FailingFolderDao(baseFolderDao, folderFailure)
        } else {
            baseFolderDao
        }
        val baseTagDao = FakeTagDao(
            initialTags = listOf(TagEntity(id = 5L, name = "Action", createdAt = 1L)),
            initialRefs = listOf(
                MediaTagCrossRef(mediaId = 1L, tagId = 5L),
                MediaTagCrossRef(mediaId = 2L, tagId = 5L),
            ),
        )
        val tagDao: TagDao = if (tagFailure != null) {
            FailingTagDao(baseTagDao, tagFailure)
        } else {
            baseTagDao
        }
        val repository = MediaRepository(
            folderDao = folderDao,
            mediaItemDao = mediaDao,
            externalScope = scope,
            tagDao = tagDao,
        )
        return Fixture(
            viewModel = FavoritesViewModel(
                repository = repository,
                computationDispatcher = computationDispatcher,
                savedStateHandle = savedStateHandle,
            ),
            mediaDao = mediaDao,
            tagDao = tagDao,
        )
    }

    private fun FavoritesUiState.Ready.entryIds(): List<Long> =
        groups.flatMap { group -> group.entries.map { it.item.id } }

    @Test
    fun derived_state_uses_injected_computation_dispatcher() = runTest(mainDispatcherRule.testDispatcher) {
        val recording = RecordingDispatcher(UnconfinedTestDispatcher(testScheduler))
        val fixture = createFixture(backgroundScope, computationDispatcher = recording)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            fixture.viewModel.uiState.collect {}
        }
        advanceUntilIdle()
        assertTrue("收藏派生链必须经注入的 computationDispatcher 调度", recording.dispatchCount > 0)
    }

    @Test
    fun aggregates_favorites_stats_and_supports_type_tag_and_sort_changes() = runTest(mainDispatcherRule.testDispatcher) {
        val fixture = createFixture(backgroundScope)
        val viewModel = fixture.viewModel
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        advanceUntilIdle()

        val ready = viewModel.uiState.value as FavoritesUiState.Ready
        assertEquals(2, ready.stats.totalCount)
        assertEquals(1, ready.stats.videoCount)
        assertEquals(1, ready.stats.audioCount)
        assertEquals(listOf(1L, 2L), ready.entryIds())
        assertEquals("Movies", ready.groups.single().locationLabel)
        assertEquals(listOf(5L), ready.tags.map { it.id })

        viewModel.setFilter(FavoritesFilter.VIDEO)
        advanceUntilIdle()
        assertEquals(listOf(1L), (viewModel.uiState.value as FavoritesUiState.Ready).entryIds())
        viewModel.setFilter(FavoritesFilter.AUDIO)
        advanceUntilIdle()
        assertEquals(listOf(2L), (viewModel.uiState.value as FavoritesUiState.Ready).entryIds())
        viewModel.setFilter(FavoritesFilter.ALL)
        advanceUntilIdle()

        viewModel.setTagFilter(5L)
        advanceUntilIdle()
        assertEquals(listOf(1L, 2L), (viewModel.uiState.value as FavoritesUiState.Ready).entryIds())
        assertEquals(5L, (viewModel.uiState.value as FavoritesUiState.Ready).selectedTagId)

        fixture.tagDao.deleteTag(5L)
        advanceUntilIdle()
        assertNull((viewModel.uiState.value as FavoritesUiState.Ready).selectedTagId)

        viewModel.setSortField(MediaSortField.SIZE)
        advanceUntilIdle()
        assertEquals(listOf(1L, 2L), (viewModel.uiState.value as FavoritesUiState.Ready).entryIds())
        viewModel.toggleSortDirection()
        advanceUntilIdle()
        assertEquals(listOf(2L, 1L), (viewModel.uiState.value as FavoritesUiState.Ready).entryIds())
        viewModel.clearFilters()
        advanceUntilIdle()
        assertEquals(
            FavoritesFilter.ALL,
            (viewModel.uiState.value as FavoritesUiState.Ready).filter,
        )
    }

    @Test
    fun remove_favorite_reports_success_or_failure_message() = runTest(mainDispatcherRule.testDispatcher) {
        val fixture = createFixture(backgroundScope)
        val viewModel = fixture.viewModel
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        advanceUntilIdle()
        val alpha = fixture.mediaDao.currentItems().first { it.id == 1L }

        viewModel.removeFavorite(alpha)
        advanceUntilIdle()
        assertEquals(FavoritesMessage.Removed(1L, "Alpha"), (viewModel.uiState.value as FavoritesUiState.Ready).message)
        assertEquals(listOf(2L), (viewModel.uiState.value as FavoritesUiState.Ready).entryIds())
        viewModel.consumeMessage()
        advanceUntilIdle()
        assertNull((viewModel.uiState.value as FavoritesUiState.Ready).message)

        val beta = fixture.mediaDao.currentItems().first { it.id == 2L }
        fixture.mediaDao.favoriteFailure = IllegalStateException("write failed")
        viewModel.removeFavorite(beta)
        advanceUntilIdle()
        assertEquals(
            FavoritesMessage.RemoveFailed,
            (viewModel.uiState.value as FavoritesUiState.Ready).message,
        )
        assertEquals(listOf(2L), (viewModel.uiState.value as FavoritesUiState.Ready).entryIds())
    }

    @Test
    fun hide_favorite_removes_entry_on_success_and_keeps_on_failure() = runTest(mainDispatcherRule.testDispatcher) {
        val fixture = createFixture(backgroundScope)
        val viewModel = fixture.viewModel
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        advanceUntilIdle()
        val alpha = fixture.mediaDao.currentItems().first { it.id == 1L }

        fixture.mediaDao.hiddenFailure = IllegalStateException("write failed")
        viewModel.hideFavorite(alpha)
        advanceUntilIdle()
        assertEquals(
            FavoritesMessage.HideFailed,
            (viewModel.uiState.value as FavoritesUiState.Ready).message,
        )
        assertEquals(listOf(1L, 2L), (viewModel.uiState.value as FavoritesUiState.Ready).entryIds())

        viewModel.consumeMessage()
        fixture.mediaDao.hiddenFailure = null
        viewModel.hideFavorite(alpha)
        advanceUntilIdle()
        assertEquals(
            FavoritesMessage.Hidden("Alpha", 1L),
            (viewModel.uiState.value as FavoritesUiState.Ready).message,
        )
        assertEquals(listOf(2L), (viewModel.uiState.value as FavoritesUiState.Ready).entryIds())
    }

    @Test
    fun undo_restores_removed_favorite_and_hidden_favorite() = runTest(mainDispatcherRule.testDispatcher) {
        val fixture = createFixture(backgroundScope)
        val viewModel = fixture.viewModel
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        advanceUntilIdle()
        val alpha = fixture.mediaDao.currentItems().first { it.id == 1L }

        viewModel.removeFavorite(alpha)
        advanceUntilIdle()
        assertEquals(FavoritesMessage.Removed(1L, "Alpha"), (viewModel.uiState.value as FavoritesUiState.Ready).message)
        viewModel.consumeMessage()
        viewModel.undoLastAction()
        advanceUntilIdle()
        assertEquals(
            FavoritesMessage.Restored("Alpha"),
            (viewModel.uiState.value as FavoritesUiState.Ready).message,
        )
        assertEquals(listOf(1L, 2L), (viewModel.uiState.value as FavoritesUiState.Ready).entryIds())

        viewModel.consumeMessage()
        viewModel.hideFavorite(alpha)
        advanceUntilIdle()
        assertEquals(
            FavoritesMessage.Hidden("Alpha", 1L),
            (viewModel.uiState.value as FavoritesUiState.Ready).message,
        )
        assertEquals(listOf(2L), (viewModel.uiState.value as FavoritesUiState.Ready).entryIds())
        viewModel.consumeMessage()
        viewModel.undoLastAction()
        advanceUntilIdle()
        assertEquals(
            FavoritesMessage.Unhidden("Alpha"),
            (viewModel.uiState.value as FavoritesUiState.Ready).message,
        )
        assertEquals(listOf(1L, 2L), (viewModel.uiState.value as FavoritesUiState.Ready).entryIds())
    }

    @Test
    fun undo_hide_and_remove_target_specific_media_when_multiple_actions_are_pending() = runTest(mainDispatcherRule.testDispatcher) {
        val fixture = createFixture(backgroundScope)
        val viewModel = fixture.viewModel
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        advanceUntilIdle()
        val alpha = fixture.mediaDao.currentItems().first { it.id == 1L }
        val beta = fixture.mediaDao.currentItems().first { it.id == 2L }

        viewModel.hideFavorite(alpha)
        advanceUntilIdle()
        viewModel.consumeMessage()
        viewModel.hideFavorite(beta)
        advanceUntilIdle()
        assertEquals(FavoritesMessage.Hidden("Beta", 2L), (viewModel.uiState.value as FavoritesUiState.Ready).message)
        assertEquals(emptyList<Long>(), (viewModel.uiState.value as FavoritesUiState.Ready).entryIds())
        viewModel.consumeMessage()

        viewModel.undoHideFavorite(1L)
        advanceUntilIdle()
        assertEquals(FavoritesMessage.Unhidden("Alpha"), (viewModel.uiState.value as FavoritesUiState.Ready).message)
        assertEquals(listOf(1L), (viewModel.uiState.value as FavoritesUiState.Ready).entryIds())
        assertTrue(fixture.mediaDao.currentItems().first { it.id == 2L }.isHidden)
        viewModel.consumeMessage()

        viewModel.undoHideFavorite(2L)
        advanceUntilIdle()
        assertEquals(FavoritesMessage.Unhidden("Beta"), (viewModel.uiState.value as FavoritesUiState.Ready).message)
        assertEquals(listOf(1L, 2L), (viewModel.uiState.value as FavoritesUiState.Ready).entryIds())
        viewModel.consumeMessage()

        viewModel.removeFavorite(alpha)
        advanceUntilIdle()
        viewModel.consumeMessage()
        viewModel.removeFavorite(beta)
        advanceUntilIdle()
        assertEquals(FavoritesMessage.Removed(2L, "Beta"), (viewModel.uiState.value as FavoritesUiState.Ready).message)
        viewModel.consumeMessage()

        viewModel.undoRemoveFavorite(1L)
        advanceUntilIdle()
        assertEquals(FavoritesMessage.Restored("Alpha"), (viewModel.uiState.value as FavoritesUiState.Ready).message)
        assertEquals(listOf(1L), (viewModel.uiState.value as FavoritesUiState.Ready).entryIds())
        assertTrue(fixture.mediaDao.currentItems().first { it.id == 2L }.isFavorite.not())
        viewModel.consumeMessage()

        viewModel.undoRemoveFavorite(2L)
        advanceUntilIdle()
        assertEquals(FavoritesMessage.Restored("Beta"), (viewModel.uiState.value as FavoritesUiState.Ready).message)
        assertEquals(listOf(1L, 2L), (viewModel.uiState.value as FavoritesUiState.Ready).entryIds())
    }

    @Test
    fun empty_tag_filter_keeps_unfiltered_total_and_root_uses_source_path() = runTest(mainDispatcherRule.testDispatcher) {
        val fixture = createFixture(backgroundScope, folderSourcePath = "")
        val emptyTagId = fixture.tagDao.insertTag(TagEntity(name = "Empty", createdAt = 2L))
        val viewModel = fixture.viewModel
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        advanceUntilIdle()

        val ready = viewModel.uiState.value as FavoritesUiState.Ready
        assertEquals(2, ready.allFavoritesCount)
        assertTrue(ready.groups.isNotEmpty())
        assertTrue(ready.groups.all { group -> group.isLibraryRoot })
        assertTrue(ready.groups.flatMap { group -> group.entries }.all { entry -> entry.isLibraryRoot })

        viewModel.setTagFilter(emptyTagId)
        advanceUntilIdle()
        val filtered = viewModel.uiState.value as FavoritesUiState.Ready
        assertEquals(emptyTagId, filtered.selectedTagId)
        assertEquals(2, filtered.allFavoritesCount)
        assertEquals(0, filtered.stats.totalCount)
        assertTrue(filtered.groups.isEmpty())
    }


    @Test
    fun saved_state_restores_and_persists_filter_tag_and_sort_options() = runTest(mainDispatcherRule.testDispatcher) {
        val handle = SavedStateHandle(
            mapOf(
                "favorites_filter" to FavoritesFilter.AUDIO.name,
                "favorites_tag_id" to 5L,
                "favorites_sort_field" to MediaSortField.ADDED_AT.name,
                "favorites_sort_direction" to SortDirection.DESC.name,
            ),
        )
        val fixture = createFixture(backgroundScope, savedStateHandle = handle)
        val viewModel = fixture.viewModel
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        advanceUntilIdle()

        val restored = viewModel.uiState.value as FavoritesUiState.Ready
        assertEquals(FavoritesFilter.AUDIO, restored.filter)
        assertEquals(5L, restored.selectedTagId)
        assertEquals(MediaSortField.ADDED_AT, restored.sortField)
        assertEquals(SortDirection.DESC, restored.sortDirection)
        assertEquals(listOf(2L), restored.entryIds())

        viewModel.setFilter(FavoritesFilter.VIDEO)
        viewModel.setSortField(MediaSortField.DURATION)
        viewModel.setSortDirection(SortDirection.ASC)
        viewModel.setTagFilter(null)
        advanceUntilIdle()
        assertEquals(FavoritesFilter.VIDEO.name, handle.get<String>("favorites_filter"))
        assertEquals(MediaSortField.DURATION.name, handle.get<String>("favorites_sort_field"))
        assertEquals(SortDirection.ASC.name, handle.get<String>("favorites_sort_direction"))
        assertNull(handle.get<Long>("favorites_tag_id"))

        viewModel.toggleSortDirection()
        advanceUntilIdle()
        assertEquals(SortDirection.DESC.name, handle.get<String>("favorites_sort_direction"))

        viewModel.setTagFilter(5L)
        advanceUntilIdle()
        assertEquals(5L, handle.get<Long>("favorites_tag_id"))
        viewModel.clearFilters()
        advanceUntilIdle()
        assertEquals(FavoritesFilter.ALL.name, handle.get<String>("favorites_filter"))
        assertNull(handle.get<Long>("favorites_tag_id"))
    }

    @Test
    fun folder_stream_failure_maps_to_error_and_retry_resubscribes() = runTest(mainDispatcherRule.testDispatcher) {
        val toggle = FailureToggle(fail = true)
        val fixture = createFixture(backgroundScope, folderFailure = toggle)
        val viewModel = fixture.viewModel
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        advanceUntilIdle()
        assertEquals(FavoritesUiState.Error, viewModel.uiState.value)

        toggle.fail = false
        viewModel.retryLoad()
        advanceUntilIdle()
        val ready = viewModel.uiState.value as FavoritesUiState.Ready
        assertEquals(listOf(1L, 2L), ready.entryIds())
    }

    @Test
    fun retry_load_resubscribes_tag_summaries_and_tag_pairs() = runTest(mainDispatcherRule.testDispatcher) {
        val toggle = FailureToggle(fail = true)
        val fixture = createFixture(backgroundScope, tagFailure = toggle)
        val viewModel = fixture.viewModel
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        advanceUntilIdle()
        val before = viewModel.uiState.value as FavoritesUiState.Ready
        assertEquals(listOf(1L, 2L), before.entryIds())
        assertTrue("标签流失败时标签摘要应为空", before.tags.isEmpty())
        assertTrue(before.groups.single().entries.all { entry -> entry.tags.isEmpty() })

        toggle.fail = false
        viewModel.retryLoad()
        advanceUntilIdle()
        val after = viewModel.uiState.value as FavoritesUiState.Ready
        assertEquals(listOf(5L), after.tags.map { tag -> tag.id })
        assertEquals(
            listOf(5L),
            after.groups.single().entries.first { entry -> entry.item.id == 1L }.tags.map { it.id },
        )
        viewModel.setTagFilter(5L)
        advanceUntilIdle()
        assertEquals(5L, (viewModel.uiState.value as FavoritesUiState.Ready).selectedTagId)
        assertEquals(listOf(1L, 2L), (viewModel.uiState.value as FavoritesUiState.Ready).entryIds())
    }

    @Test
    fun clear_all_favorites_includes_hidden_favorites_and_reports_total_count() = runTest(mainDispatcherRule.testDispatcher) {
        val fixture = createFixture(backgroundScope)
        fixture.mediaDao.setItems(
            fixture.mediaDao.currentItems() + makeMediaItem(
                id = 4L,
                folderId = 1L,
                title = "Hidden Favorite",
                fileName = "hidden.mp4",
                mediaType = MediaType.VIDEO,
                addedAt = 400L,
                isFavorite = true,
                isHidden = true,
            ),
        )
        val viewModel = fixture.viewModel
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        advanceUntilIdle()
        val ready = viewModel.uiState.value as FavoritesUiState.Ready
        assertEquals(2, ready.allFavoritesCount)
        assertEquals(1, ready.hiddenFavoritesCount)
        assertEquals(3, ready.totalFavoritesCount)
        assertEquals(listOf(1L, 2L), ready.entryIds())

        viewModel.clearAllFavorites()
        advanceUntilIdle()
        assertEquals(
            FavoritesMessage.ClearedAll(3),
            (viewModel.uiState.value as FavoritesUiState.Ready).message,
        )
        assertTrue(
            "清除全部收藏必须同时取消隐藏中的收藏",
            fixture.mediaDao.currentItems().none { item -> item.isFavorite },
        )
        assertTrue(
            "清除全部收藏不得改动隐藏状态",
            fixture.mediaDao.currentItems().first { item -> item.id == 4L }.isHidden,
        )
    }

    @Test
    fun batch_remove_favorites_saves_snapshots_and_undo_restores_selected() = runTest(mainDispatcherRule.testDispatcher) {
        val fixture = createFixture(backgroundScope)
        val viewModel = fixture.viewModel
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        advanceUntilIdle()
        val alpha = fixture.mediaDao.currentItems().first { it.id == 1L }
        val beta = fixture.mediaDao.currentItems().first { it.id == 2L }

        viewModel.removeFavorites(listOf(alpha, beta, alpha))
        advanceUntilIdle()
        assertEquals(
            FavoritesMessage.RemovedBatch(listOf(1L, 2L)),
            (viewModel.uiState.value as FavoritesUiState.Ready).message,
        )
        assertTrue(
            "批量取消收藏必须写入全部所选媒体",
            fixture.mediaDao.currentItems().none { item -> item.isFavorite },
        )

        viewModel.consumeMessage()
        advanceUntilIdle()
        viewModel.undoRemoveFavorites(listOf(1L, 2L))
        advanceUntilIdle()
        assertEquals(
            FavoritesMessage.RestoredBatch(2),
            (viewModel.uiState.value as FavoritesUiState.Ready).message,
        )
        assertTrue(
            "批量撤销必须恢复全部已取消收藏的所选媒体",
            fixture.mediaDao.currentItems().filter { it.id in setOf(1L, 2L) }.all { it.isFavorite },
        )
    }

    @Test
    fun batch_remove_favorites_reports_failure_and_keeps_items() = runTest(mainDispatcherRule.testDispatcher) {
        val fixture = createFixture(backgroundScope)
        val viewModel = fixture.viewModel
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }
        advanceUntilIdle()
        val alpha = fixture.mediaDao.currentItems().first { it.id == 1L }
        val beta = fixture.mediaDao.currentItems().first { it.id == 2L }
        fixture.mediaDao.favoriteFailure = IllegalStateException("write failed")

        viewModel.removeFavorites(listOf(alpha, beta))
        advanceUntilIdle()
        assertEquals(
            FavoritesMessage.RemoveFailed,
            (viewModel.uiState.value as FavoritesUiState.Ready).message,
        )
        assertEquals(listOf(1L, 2L), (viewModel.uiState.value as FavoritesUiState.Ready).entryIds())

        fixture.mediaDao.favoriteFailure = null
        viewModel.consumeMessage()
        viewModel.removeFavorites(listOf(alpha, beta))
        advanceUntilIdle()
        viewModel.consumeMessage()
        advanceUntilIdle()
        fixture.mediaDao.favoriteFailure = IllegalStateException("restore failed")
        viewModel.undoRemoveFavorites(listOf(1L, 2L))
        advanceUntilIdle()
        assertEquals(
            FavoritesMessage.UndoFailed,
            (viewModel.uiState.value as FavoritesUiState.Ready).message,
        )
    }
}
