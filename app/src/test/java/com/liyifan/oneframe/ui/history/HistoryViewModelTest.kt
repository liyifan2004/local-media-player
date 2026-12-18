/*
[INPUT]: 依赖 JUnit 4、kotlinx.coroutines（runBlocking/withTimeout/flow.first、Unconfined 调度器）、同包 HistoryViewModel/HistoryUiState/HistoryEntry/HistoryMessage、data（MediaRepository/ImportedFolderEntity/MediaItemEntity/MediaTagCrossRef/TagEntity）与 testing 的 MainDispatcherRule/Fake 存储
[OUTPUT]: 导出 HistoryViewModelTest（初始 Loading 与 Ready 统计、数据流失败转 Error 与 retryLoad 重订阅（含标签摘要/关联流重启）、类型/收藏/未看完/标签筛选及删除回落、收藏成功与失败及标记看完结果消息、重置进度移出历史、移除撤销与恢复失败保留快照、多隐藏按媒体 id 定向撤销、隐藏条目、清空历史重置筛选与撤销快照、SavedStateHandle 筛选与标签持久化恢复、隐藏且已播放条目计数不计未播放隐藏条目）
[POS]: ui/history ViewModel 的 JVM 单元测试，用内存 Fake DAO 驱动真实 MediaRepository 与 viewModelScope 状态机，不依赖 Android/网络/真实 SharedPreferences。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.history

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModelStore
import com.liyifan.oneframe.R
import com.liyifan.oneframe.data.ImportedFolderDao
import com.liyifan.oneframe.data.ImportedFolderEntity
import com.liyifan.oneframe.data.MediaItemEntity
import com.liyifan.oneframe.data.MediaRepository
import com.liyifan.oneframe.data.MediaTagCrossRef
import com.liyifan.oneframe.data.TagDao
import com.liyifan.oneframe.data.TagEntity
import com.liyifan.oneframe.domain.HistoryFilter
import com.liyifan.oneframe.domain.MediaTagPair
import com.liyifan.oneframe.domain.MediaType
import com.liyifan.oneframe.domain.TagSummary
import com.liyifan.oneframe.testing.FakeImportedFolderDao
import com.liyifan.oneframe.testing.FakeMediaItemDao
import com.liyifan.oneframe.testing.FakeTagDao
import com.liyifan.oneframe.testing.MainDispatcherRule
import com.liyifan.oneframe.testing.makeMediaItem
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import kotlin.coroutines.CoroutineContext

@OptIn(ExperimentalCoroutinesApi::class)
class HistoryViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule(UnconfinedTestDispatcher())

    private data class Fixture(
        val viewModel: HistoryViewModel,
        val mediaDao: FakeMediaItemDao,
        val tagDao: TagDao,
        val messages: MutableList<HistoryMessage>,
    )

    private fun defaultItems(): List<MediaItemEntity> = listOf(
        makeMediaItem(
            id = 1L,
            folderId = 1L,
            title = "Alpha",
            fileName = "alpha.mp4",
            mediaType = MediaType.VIDEO,
            durationMs = 60_000L,
            positionMs = 30_000L,
            lastPlayedAt = 300L,
            isFavorite = true,
        ),
        makeMediaItem(
            id = 2L,
            folderId = 1L,
            title = "Beta",
            fileName = "beta.mp3",
            mediaType = MediaType.AUDIO,
            durationMs = 60_000L,
            positionMs = 60_000L,
            lastPlayedAt = 200L,
        ),
        makeMediaItem(
            id = 6L,
            folderId = 1L,
            title = "Unknown",
            fileName = "unknown.mp3",
            mediaType = MediaType.AUDIO,
            durationMs = 0L,
            positionMs = 5_000L,
            lastPlayedAt = 150L,
        ),
        makeMediaItem(
            id = 3L,
            folderId = 1L,
            title = "Gamma",
            fileName = "gamma.mp4",
            mediaType = MediaType.VIDEO,
            durationMs = 60_000L,
            positionMs = 0L,
            lastPlayedAt = 100L,
        ),
        makeMediaItem(
            id = 4L,
            folderId = 1L,
            title = "Never",
            fileName = "never.mp4",
            mediaType = MediaType.VIDEO,
            durationMs = 60_000L,
            lastPlayedAt = null,
        ),
        makeMediaItem(
            id = 5L,
            folderId = 1L,
            title = "Hidden",
            fileName = "hidden.mp4",
            mediaType = MediaType.VIDEO,
            durationMs = 60_000L,
            positionMs = 10_000L,
            lastPlayedAt = 400L,
            isHidden = true,
        ),
    )

    private class RecordingDispatcher(
        private val delegate: CoroutineDispatcher,
    ) : CoroutineDispatcher() {
        var dispatchCount = 0

        override fun dispatch(context: CoroutineContext, block: Runnable) {
            dispatchCount++
            block.run()
        }
    }

    private class FailureToggle(var fail: Boolean = false)

    private class FailingFolderDao(
        private val delegate: ImportedFolderDao,
        private val toggle: FailureToggle,
    ) : ImportedFolderDao by delegate {
        override fun observeAll(): Flow<List<ImportedFolderEntity>> = if (toggle.fail) {
            flow { throw IllegalStateException("db closed") }
        } else {
            delegate.observeAll()
        }
    }

    private class FailingTagDao(
        private val delegate: TagDao,
        private val toggle: FailureToggle,
    ) : TagDao by delegate {
        override fun observeSummaries(): Flow<List<TagSummary>> = if (toggle.fail) {
            flow { throw IllegalStateException("db closed") }
        } else {
            delegate.observeSummaries()
        }

        override fun observeAllMediaTagPairs(): Flow<List<MediaTagPair>> = if (toggle.fail) {
            flow { throw IllegalStateException("db closed") }
        } else {
            delegate.observeAllMediaTagPairs()
        }
    }

    private fun withFixture(
        computationDispatcher: CoroutineDispatcher = Dispatchers.Unconfined,
        folderFailure: FailureToggle? = null,
        tagFailure: FailureToggle? = null,
        savedStateHandle: SavedStateHandle? = null,
        block: suspend (Fixture) -> Unit,
    ) = runBlocking {
        val mediaDao = FakeMediaItemDao(initial = defaultItems())
        val baseFolderDao = FakeImportedFolderDao(
            initial = listOf(
                ImportedFolderEntity(id = 1L, name = "Movies", sourcePath = "Movies", importedAt = 1L),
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
                MediaTagCrossRef(mediaId = 5L, tagId = 5L),
            ),
        )
        val tagDao: TagDao = if (tagFailure != null) {
            FailingTagDao(baseTagDao, tagFailure)
        } else {
            baseTagDao
        }
        val externalScope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        val repository = MediaRepository(
            folderDao = folderDao,
            mediaItemDao = mediaDao,
            externalScope = externalScope,
            tagDao = tagDao,
        )
        val viewModel = HistoryViewModel(
            repository = repository,
            computationDispatcher = computationDispatcher,
            savedStateHandle = savedStateHandle,
        )
        // ViewModelStore.clear 取消 viewModelScope，确保 WhileSubscribed(5s) 的停止超时不会在测试结束后残留。
        val viewModelStore = ViewModelStore()
        viewModelStore.put("history", viewModel)
        val messages = mutableListOf<HistoryMessage>()
        val messageScope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        messageScope.launch { viewModel.messages.collect { message -> messages += message } }
        try {
            block(Fixture(viewModel, mediaDao, tagDao, messages))
        } finally {
            viewModelStore.clear()
            messageScope.cancel()
            externalScope.cancel()
        }
    }

    private suspend fun HistoryViewModel.awaitReady(
        predicate: (HistoryUiState.Ready) -> Boolean = { true },
    ): HistoryUiState.Ready = withTimeout(5_000L) {
        uiState.first { state -> state is HistoryUiState.Ready && predicate(state) } as HistoryUiState.Ready
    }

    private fun HistoryUiState.Ready.entryIds(): List<Long> = entries.map { entry -> entry.item.id }

    @Test
    fun saved_state_restores_and_persists_filter_and_tag_selection() {
        val handle = SavedStateHandle(
            mapOf(
                "history_filter" to HistoryFilter.VIDEO.name,
                "history_tag_id" to 5L,
            ),
        )
        withFixture(savedStateHandle = handle) { fixture ->
            val viewModel = fixture.viewModel
            val restored = viewModel.awaitReady { state ->
                state.filter == HistoryFilter.VIDEO &&
                    state.selectedTagId == 5L &&
                    state.entryIds() == listOf(1L)
            }
            assertEquals(HistoryFilter.VIDEO, restored.filter)

            viewModel.setFilter(HistoryFilter.AUDIO)
            assertEquals(HistoryFilter.AUDIO.name, handle.get<String>("history_filter"))
            viewModel.setTagFilter(null)
            assertNull(handle.get<Long>("history_tag_id"))

            viewModel.setFilter(HistoryFilter.FAVORITE)
            viewModel.setTagFilter(5L)
            assertEquals(HistoryFilter.FAVORITE.name, handle.get<String>("history_filter"))
            assertEquals(5L, handle.get<Long>("history_tag_id"))

            viewModel.clearFilters()
            viewModel.awaitReady { it.filter == HistoryFilter.ALL && it.selectedTagId == null }
            assertEquals(HistoryFilter.ALL.name, handle.get<String>("history_filter"))
            assertNull(handle.get<Long>("history_tag_id"))
        }
    }

    @Test
    fun favorite_toggle_reports_success_for_add_and_remove() = withFixture { fixture ->
        val viewModel = fixture.viewModel
        val ready = viewModel.awaitReady()
        val gamma = ready.entries.first { entry -> entry.item.id == 3L }

        fixture.messages.clear()
        viewModel.toggleFavorite(gamma.item)
        val favorited = viewModel.awaitReady { state ->
            state.entries.first { entry -> entry.item.id == 3L }.item.isFavorite
        }
        assertEquals(
            listOf<HistoryMessage>(
                HistoryMessage.LocalizedInfo(
                    R.string.history_message_favorited_format,
                    listOf("Gamma"),
                ),
            ),
            fixture.messages,
        )

        fixture.messages.clear()
        val updatedGamma = favorited.entries.first { entry -> entry.item.id == 3L }
        viewModel.toggleFavorite(updatedGamma.item)
        viewModel.awaitReady { state ->
            state.entries.first { entry -> entry.item.id == 3L }.item.isFavorite.not()
        }
        assertEquals(
            listOf<HistoryMessage>(
                HistoryMessage.LocalizedInfo(
                    R.string.history_message_unfavorited_format,
                    listOf("Gamma"),
                ),
            ),
            fixture.messages,
        )
    }

    @Test
    fun derived_state_uses_injected_computation_dispatcher() {
        val recording = RecordingDispatcher(Dispatchers.Unconfined)
        withFixture(computationDispatcher = recording) { fixture ->
            fixture.viewModel.awaitReady()
            assertTrue("history 派生链必须经注入的 computationDispatcher 调度", recording.dispatchCount > 0)
        }
    }

    @Test
    fun starts_loading_then_builds_ordered_entries_stats_and_applies_filters() = withFixture { fixture ->
        val viewModel = fixture.viewModel
        assertTrue(viewModel.uiState.value is HistoryUiState.Loading)

        val ready = viewModel.awaitReady()
        assertEquals(listOf(1L, 2L, 6L, 3L), ready.entryIds())
        assertEquals(4, ready.allEntryCount)
        assertEquals("Movies", ready.entries.first().folderName)
        assertEquals(4, ready.stats.totalCount)
        assertEquals(2, ready.stats.finishedCount)
        assertEquals(2, ready.stats.inProgressCount)
        assertEquals(1, ready.stats.favoriteCount)
        assertEquals(155_000L, ready.stats.watchedDurationMs)
        assertEquals(listOf(5L), ready.tags.map { tag -> tag.id })

        viewModel.setFilter(HistoryFilter.VIDEO)
        viewModel.awaitReady { it.filter == HistoryFilter.VIDEO && it.entryIds() == listOf(1L, 3L) }

        viewModel.setFilter(HistoryFilter.AUDIO)
        viewModel.awaitReady { it.filter == HistoryFilter.AUDIO && it.entryIds() == listOf(2L, 6L) }

        viewModel.setFilter(HistoryFilter.FAVORITE)
        viewModel.awaitReady { it.filter == HistoryFilter.FAVORITE && it.entryIds() == listOf(1L) }

        viewModel.setFilter(HistoryFilter.UNFINISHED)
        viewModel.awaitReady { it.filter == HistoryFilter.UNFINISHED && it.entryIds() == listOf(1L, 6L) }

        viewModel.clearFilters()
        viewModel.awaitReady {
            it.filter == HistoryFilter.ALL &&
                it.selectedTagId == null &&
                it.entryIds() == listOf(1L, 2L, 6L, 3L) &&
                it.stats.totalCount == 4
        }
    }

    @Test
    fun tag_filter_combines_with_type_filter_and_falls_back_when_tag_deleted() = withFixture { fixture ->
        val viewModel = fixture.viewModel
        viewModel.awaitReady()

        viewModel.setFilter(HistoryFilter.VIDEO)
        viewModel.setTagFilter(5L)
        viewModel.awaitReady {
            it.filter == HistoryFilter.VIDEO &&
                it.selectedTagId == 5L &&
                it.entryIds() == listOf(1L)
        }

        viewModel.clearTagFilter()
        viewModel.awaitReady {
            it.selectedTagId == null &&
                it.filter == HistoryFilter.VIDEO &&
                it.entryIds() == listOf(1L, 3L)
        }

        viewModel.setTagFilter(999L)
        viewModel.awaitReady { it.selectedTagId == null }

        viewModel.clearFilters()
        viewModel.setTagFilter(5L)
        viewModel.awaitReady { it.selectedTagId == 5L && it.entryIds() == listOf(1L) }

        fixture.tagDao.deleteTag(5L)
        viewModel.awaitReady {
            it.selectedTagId == null &&
                it.tags.isEmpty() &&
                it.entryIds() == listOf(1L, 2L, 6L, 3L)
        }
    }

    @Test
    fun favorite_and_mark_watched_emit_messages_and_handle_failures() = withFixture { fixture ->
        val viewModel = fixture.viewModel
        val ready = viewModel.awaitReady()
        val gamma = ready.entries.first { entry -> entry.item.id == 3L }
        val alpha = ready.entries.first { entry -> entry.item.id == 1L }
        val beta = ready.entries.first { entry -> entry.item.id == 2L }
        val unknown = ready.entries.first { entry -> entry.item.id == 6L }

        viewModel.toggleFavorite(gamma.item)
        viewModel.awaitReady { state ->
            state.entries.first { entry -> entry.item.id == 3L }.item.isFavorite
        }

        fixture.mediaDao.favoriteFailure = IllegalStateException("write failed")
        fixture.messages.clear()
        viewModel.toggleFavorite(unknown.item)
        viewModel.awaitReady { state ->
            state.entries.first { entry -> entry.item.id == 6L }.item.isFavorite.not()
        }
        assertEquals(
            listOf<HistoryMessage>(HistoryMessage.LocalizedInfo(R.string.history_message_favorite_failed)),
            fixture.messages,
        )
        fixture.mediaDao.favoriteFailure = null

        fixture.messages.clear()
        viewModel.markWatched(alpha)
        viewModel.awaitReady { state ->
            state.entries.first { entry -> entry.item.id == 1L }.item.positionMs == 60_000L
        }
        assertEquals(
            listOf<HistoryMessage>(HistoryMessage.LocalizedInfo(R.string.history_message_mark_watched)),
            fixture.messages,
        )

        fixture.messages.clear()
        viewModel.markWatched(unknown)
        viewModel.awaitReady()
        assertEquals(
            listOf<HistoryMessage>(HistoryMessage.LocalizedInfo(R.string.history_message_duration_unknown)),
            fixture.messages,
        )

        fixture.mediaDao.updatePositionFailure = IllegalStateException("db locked")
        fixture.messages.clear()
        viewModel.markWatched(beta)
        viewModel.awaitReady()
        assertEquals(
            listOf<HistoryMessage>(HistoryMessage.LocalizedInfo(R.string.history_message_action_failed)),
            fixture.messages,
        )
        fixture.mediaDao.updatePositionFailure = null
    }

    @Test
    fun reset_progress_clears_position_and_removes_entry_from_history() = withFixture { fixture ->
        val viewModel = fixture.viewModel
        val ready = viewModel.awaitReady()
        val alpha = ready.entries.first { entry -> entry.item.id == 1L }

        fixture.messages.clear()
        viewModel.resetProgress(alpha)
        val updated = viewModel.awaitReady { state ->
            state.entries.none { entry -> entry.item.id == 1L } && state.stats.totalCount == 3
        }
        assertEquals(
            listOf<HistoryMessage>(HistoryMessage.LocalizedInfo(R.string.history_message_reset_progress)),
            fixture.messages,
        )
        val item = fixture.mediaDao.currentItems().first { entity -> entity.id == 1L }
        assertEquals(0L, item.positionMs)
        assertEquals(null, item.lastPlayedAt)
        assertTrue(item.isFavorite)
        assertEquals(3, updated.allEntryCount)
    }

    @Test
    fun remove_entry_undoes_and_reports_failure_or_missing_entry() = withFixture { fixture ->
        val viewModel = fixture.viewModel
        viewModel.awaitReady()
        fixture.messages.clear()

        viewModel.removeEntry(1L)
        viewModel.awaitReady { it.entryIds() == listOf(2L, 6L, 3L) }
        assertEquals(
            listOf<HistoryMessage>(
                HistoryMessage.LocalizedUndoable(
                    R.string.history_message_removed_format,
                    listOf("Alpha"),
                    undoMediaId = 1L,
                ),
            ),
            fixture.messages,
        )

        fixture.messages.clear()
        viewModel.undoRemove()
        val restored = viewModel.awaitReady { it.entryIds() == listOf(1L, 2L, 6L, 3L) }
        assertEquals(300L, restored.entries.first { entry -> entry.item.id == 1L }.item.lastPlayedAt)
        assertEquals(
            listOf<HistoryMessage>(HistoryMessage.LocalizedInfo(R.string.history_message_restored)),
            fixture.messages,
        )

        fixture.messages.clear()
        viewModel.undoRemove()
        assertTrue(fixture.messages.isEmpty())

        fixture.messages.clear()
        viewModel.removeEntry(4L)
        viewModel.awaitReady()
        assertEquals(
            listOf<HistoryMessage>(HistoryMessage.LocalizedInfo(R.string.history_message_remove_failed)),
            fixture.messages,
        )

        fixture.messages.clear()
        viewModel.removeEntry(1L)
        viewModel.awaitReady { it.entries.none { entry -> entry.item.id == 1L } }
        val alphaSnapshot = fixture.mediaDao.currentItems().first { entity -> entity.id == 1L }
        fixture.mediaDao.setItems(fixture.mediaDao.currentItems().filterNot { entity -> entity.id == 1L })

        fixture.messages.clear()
        viewModel.undoRemove()
        viewModel.awaitReady()
        assertEquals(
            listOf<HistoryMessage>(HistoryMessage.LocalizedInfo(R.string.history_message_restore_failed)),
            fixture.messages,
        )

        fixture.mediaDao.setItems(fixture.mediaDao.currentItems() + alphaSnapshot)
        fixture.messages.clear()
        viewModel.undoRemove()
        viewModel.awaitReady { it.entryIds() == listOf(1L, 2L, 6L, 3L) }
        assertEquals(
            listOf<HistoryMessage>(HistoryMessage.LocalizedInfo(R.string.history_message_restored)),
            fixture.messages,
        )
    }

    @Test
    fun hide_entry_removes_from_history_and_reports_success_or_failure() = withFixture { fixture ->
        val viewModel = fixture.viewModel
        val ready = viewModel.awaitReady()
        val beta = ready.entries.first { entry -> entry.item.id == 2L }
        val gamma = ready.entries.first { entry -> entry.item.id == 3L }

        fixture.messages.clear()
        viewModel.hideEntry(beta)
        viewModel.awaitReady { it.entryIds() == listOf(1L, 6L, 3L) }
        assertEquals(
            listOf<HistoryMessage>(
                HistoryMessage.LocalizedUndoable(
                    R.string.history_message_hidden_format,
                    listOf("Beta"),
                    undoMediaId = 2L,
                ),
            ),
            fixture.messages,
        )
        assertTrue(fixture.mediaDao.currentItems().first { entity -> entity.id == 2L }.isHidden)

        fixture.messages.clear()
        viewModel.undoLastAction()
        viewModel.awaitReady { it.entryIds() == listOf(1L, 2L, 6L, 3L) }
        assertTrue(fixture.mediaDao.currentItems().first { entity -> entity.id == 2L }.isHidden.not())
        assertEquals(
            listOf<HistoryMessage>(HistoryMessage.LocalizedInfo(R.string.history_message_unhidden_format, listOf("Beta"))),
            fixture.messages,
        )

        fixture.mediaDao.hiddenFailure = IllegalStateException("write failed")
        fixture.messages.clear()
        viewModel.hideEntry(gamma)
        viewModel.awaitReady { state -> state.entryIds().contains(3L) }
        assertEquals(
            listOf<HistoryMessage>(HistoryMessage.LocalizedInfo(R.string.history_message_hide_failed)),
            fixture.messages,
        )
        fixture.mediaDao.hiddenFailure = null
    }

    @Test
    fun hide_multiple_entries_and_undo_only_targeted_media() = withFixture { fixture ->
        val viewModel = fixture.viewModel
        val ready = viewModel.awaitReady()
        val beta = ready.entries.first { entry -> entry.item.id == 2L }
        val gamma = ready.entries.first { entry -> entry.item.id == 3L }

        fixture.messages.clear()
        viewModel.hideEntry(beta)
        viewModel.awaitReady { it.entryIds() == listOf(1L, 6L, 3L) }
        assertEquals(
            listOf<HistoryMessage>(
                HistoryMessage.LocalizedUndoable(
                    R.string.history_message_hidden_format,
                    listOf("Beta"),
                    undoMediaId = 2L,
                ),
            ),
            fixture.messages,
        )

        fixture.messages.clear()
        viewModel.hideEntry(gamma)
        viewModel.awaitReady { it.entryIds() == listOf(1L, 6L) }
        assertEquals(
            listOf<HistoryMessage>(
                HistoryMessage.LocalizedUndoable(
                    R.string.history_message_hidden_format,
                    listOf("Gamma"),
                    undoMediaId = 3L,
                ),
            ),
            fixture.messages,
        )

        fixture.messages.clear()
        viewModel.undoLastAction(2L)
        viewModel.awaitReady { it.entryIds() == listOf(1L, 2L, 6L) }
        assertTrue(fixture.mediaDao.currentItems().first { it.id == 2L }.isHidden.not())
        assertTrue(fixture.mediaDao.currentItems().first { it.id == 3L }.isHidden)
        assertEquals(
            listOf<HistoryMessage>(
                HistoryMessage.LocalizedInfo(
                    R.string.history_message_unhidden_format,
                    listOf("Beta"),
                ),
            ),
            fixture.messages,
        )

        fixture.messages.clear()
        viewModel.undoLastAction(3L)
        viewModel.awaitReady { it.entryIds() == listOf(1L, 2L, 6L, 3L) }
        assertTrue(fixture.mediaDao.currentItems().first { it.id == 3L }.isHidden.not())
    }

    @Test
    fun clear_history_resets_filters_undo_snapshot_and_recent_playback_only() = withFixture { fixture ->
        val viewModel = fixture.viewModel
        viewModel.awaitReady()
        viewModel.setFilter(HistoryFilter.VIDEO)
        viewModel.setTagFilter(5L)
        viewModel.awaitReady {
            it.filter == HistoryFilter.VIDEO && it.selectedTagId == 5L && it.entryIds() == listOf(1L)
        }
        viewModel.removeEntry(1L)
        viewModel.awaitReady { it.entryIds().isEmpty() }
        assertNull(fixture.mediaDao.currentItems().first { entity -> entity.id == 1L }.lastPlayedAt)

        viewModel.clearHistory()
        val cleared = viewModel.awaitReady {
            it.entries.isEmpty() &&
                it.allEntryCount == 0 &&
                it.stats.totalCount == 0 &&
                it.filter == HistoryFilter.ALL &&
                it.selectedTagId == null
        }
        assertTrue(cleared.entries.isEmpty())
        assertTrue(fixture.mediaDao.currentItems().all { item -> item.lastPlayedAt == null })
        val alpha = fixture.mediaDao.currentItems().first { item -> item.id == 1L }
        assertEquals(30_000L, alpha.positionMs)
        assertEquals(60_000L, fixture.mediaDao.currentItems().first { item -> item.id == 2L }.positionMs)

        fixture.messages.clear()
        viewModel.undoRemove()
        assertTrue(fixture.messages.isEmpty())
        assertFalse(viewModel.uiState.value is HistoryUiState.Loading)
    }

    @Test
    fun ready_state_exposes_hidden_count_and_tracks_hide_entry() = withFixture { fixture ->
        val viewModel = fixture.viewModel
        val ready = viewModel.awaitReady { state -> state.hiddenCount == 1 }
        assertEquals(
            "隐藏且已播放条目数进入 Ready 供全隐藏空态区分",
            1,
            ready.hiddenCount,
        )
        viewModel.hideEntry(ready.entries.first())
        viewModel.awaitReady { state -> state.hiddenCount == 2 }
    }

    @Test
    fun hidden_count_ignores_unplayed_hidden_items_and_clears_with_history() = withFixture { fixture ->
        val viewModel = fixture.viewModel
        viewModel.awaitReady { state -> state.hiddenCount == 1 }
        fixture.mediaDao.setItems(
            fixture.mediaDao.currentItems().map { item ->
                if (item.id == 4L) item.copy(isHidden = true, lastPlayedAt = null) else item
            },
        )
        val firstEntry = viewModel.awaitReady().entries.first()
        viewModel.hideEntry(firstEntry)
        val afterHide = viewModel.awaitReady { state -> state.hiddenCount == 2 }
        assertEquals("未播放过的隐藏条目不计入隐藏历史数", 2, afterHide.hiddenCount)
        viewModel.clearHistory()
        val cleared = viewModel.awaitReady { state ->
            state.allEntryCount == 0 && state.hiddenCount == 0
        }
        assertEquals("清空历史后隐藏且已播放条目数归零", 0, cleared.hiddenCount)
    }

    @Test
    fun folder_stream_failure_maps_to_error_and_retry_resubscribes() {
        val toggle = FailureToggle(fail = true)
        withFixture(folderFailure = toggle) { fixture ->
            val viewModel = fixture.viewModel
            withTimeout(5_000L) {
                viewModel.uiState.first { state -> state is HistoryUiState.Error }
            }
            assertEquals(HistoryUiState.Error, viewModel.uiState.value)
            toggle.fail = false
            viewModel.retryLoad()
            val ready = viewModel.awaitReady()
            assertEquals(listOf(1L, 2L, 6L, 3L), ready.entryIds())
        }
    }

    @Test
    fun retry_load_resubscribes_tag_summaries_and_tag_pairs() {
        val toggle = FailureToggle(fail = true)
        withFixture(tagFailure = toggle) { fixture ->
            val viewModel = fixture.viewModel
            val before = viewModel.awaitReady()
            assertTrue("标签流失败时标签摘要应为空", before.tags.isEmpty())

            toggle.fail = false
            viewModel.retryLoad()
            viewModel.awaitReady { state -> state.tags.map { tag -> tag.id } == listOf(5L) }
            viewModel.setTagFilter(5L)
            viewModel.awaitReady { state ->
                state.selectedTagId == 5L && state.entryIds() == listOf(1L)
            }
        }
    }
}
