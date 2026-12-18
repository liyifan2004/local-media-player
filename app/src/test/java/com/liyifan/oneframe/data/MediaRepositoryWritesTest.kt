/*
[INPUT]: 依赖 JUnit 4、kotlinx.coroutines（runBlocking）、util.AppLog/AppLogWriter、testing（FakeImportedFolderDao、FakeMediaItemDao、FakeMediaResumeStateDao、FakeTagDao、makeMediaItem）、主源码 data（MediaRepository、MediaItemDao、MediaItemEntity、PlaybackProgressResult、MediaTitleRenameResult、FolderRenameResult、RemovedHistoryEntry、MediaTagCrossRef）与 domain（MediaType、MediaTitleError、TagPolicy）
[OUTPUT]: 导出 MediaRepositoryWritesTest（立即/后台进度写库与后台失败日志、标记已看完/重置进度边界与失败、收藏与隐藏单条写库及异常降级、清空最近播放与历史单条移除撤销、文件夹/媒体标题重命名校验与写库、移除条目持久化恢复账本与缺失计数、批量观看/隐藏写库异常回退日志，6 个用例）
[POS]: test/data 的 MediaRepository 单条写操作与历史/重命名/移除账本单测。用内存 Fake DAO 覆盖进度、收藏、隐藏、历史快照、标题重命名与恢复账本落库的真实仓库路径。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.data

import com.liyifan.oneframe.domain.MediaTitleError
import com.liyifan.oneframe.testing.FakeImportedFolderDao
import com.liyifan.oneframe.testing.FakeMediaItemDao
import com.liyifan.oneframe.testing.FakeMediaResumeStateDao
import com.liyifan.oneframe.testing.FakeTagDao
import com.liyifan.oneframe.testing.makeMediaItem
import com.liyifan.oneframe.util.AppLog
import com.liyifan.oneframe.util.AppLogWriter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MediaRepositoryWritesTest {
    private fun repository(
        mediaDao: MediaItemDao,
        folderDao: FakeImportedFolderDao? = null,
        tagDao: FakeTagDao? = null,
        resumeStateDao: MediaResumeStateDao? = null,
        scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined),
    ): MediaRepository = MediaRepository(
        folderDao = folderDao ?: FakeImportedFolderDao(initial = folder()),
        mediaItemDao = mediaDao,
        externalScope = scope,
        tagDao = tagDao,
        resumeStateDao = resumeStateDao,
    )

    private fun folder(): List<ImportedFolderEntity> = listOf(
        ImportedFolderEntity(id = 1L, name = "Movies", sourcePath = "Movies", importedAt = 100L),
    )

    @Test
    fun saveProgress_writes_immediately_and_background_with_failure_logging() = runBlocking {
        val dao = FakeMediaItemDao(listOf(makeMediaItem(id = 1L)))
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        val repository = repository(dao, scope = scope)

        repository.saveProgress(1L, 5_000L, nowMs = 777L)
        val afterSave = dao.currentItems().single()
        assertEquals(5_000L, afterSave.positionMs)
        assertEquals(777L, afterSave.lastPlayedAt)

        repository.saveProgress(1L, 5_000L, nowMs = 888L)
        assertEquals(
            "同位置写入应保持原 lastPlayedAt，不对应条件更新触发写库",
            777L,
            dao.currentItems().single().lastPlayedAt,
        )

        repository.saveProgressInBackground(1L, 9_000L)
        val afterBackground = dao.currentItems().single()
        assertEquals(9_000L, afterBackground.positionMs)
        assertNotNull(afterBackground.lastPlayedAt)
        assertTrue(afterBackground.lastPlayedAt!! > 0L)
        scope.coroutineContext[kotlinx.coroutines.Job]?.cancel()

        val logged = mutableListOf<String>()
        AppLog.installWriterForTest(AppLogWriter { _, _, message, _ -> logged += message })
        try {
            val failingDao = object : MediaItemDao by FakeMediaItemDao() {
                override suspend fun updateProgress(id: Long, positionMs: Long, playedAt: Long) {
                    throw IllegalStateException("progress boom")
                }
            }
            repository(failingDao).saveProgressInBackground(1L, 3_000L)
            assertTrue(logged.any { it.contains("后台保存播放进度失败 mediaId=1 positionMs=3000") })
        } finally {
            AppLog.installWriterForTest(null)
        }
    }

    @Test
    fun markAsWatched_and_resetPlaybackProgress_cover_missing_unknown_success_and_failure() = runBlocking {
        val dao = FakeMediaItemDao(
            listOf(
                makeMediaItem(
                    id = 1L,
                    durationMs = 60_000L,
                    positionMs = 10_000L,
                    lastPlayedAt = 50L,
                    isFavorite = true,
                ),
                makeMediaItem(id = 2L, durationMs = 0L, positionMs = 100L),
            ),
        )
        val repository = repository(dao)

        assertEquals(PlaybackProgressResult.NotFound, repository.markAsWatched(0L))
        assertEquals(PlaybackProgressResult.NotFound, repository.markAsWatched(99L))
        assertEquals(PlaybackProgressResult.DurationUnknown, repository.markAsWatched(2L))
        assertEquals(PlaybackProgressResult.Success, repository.markAsWatched(1L))
        val watched = dao.currentItems().first { it.id == 1L }
        assertEquals(60_000L, watched.positionMs)
        assertEquals(50L, watched.lastPlayedAt)
        assertTrue(watched.isFavorite)

        assertEquals(PlaybackProgressResult.NotFound, repository.resetPlaybackProgress(0L))
        assertEquals(PlaybackProgressResult.NotFound, repository.resetPlaybackProgress(99L))
        assertEquals(PlaybackProgressResult.Success, repository.resetPlaybackProgress(1L))
        val reset = dao.currentItems().first { it.id == 1L }
        assertEquals(0L, reset.positionMs)
        assertNull(reset.lastPlayedAt)
        assertTrue(reset.isFavorite)

        val zeroUpdateDao = object : MediaItemDao by FakeMediaItemDao(listOf(makeMediaItem(id = 1L))) {
            override suspend fun updatePosition(id: Long, positionMs: Long): Int = 0
            override suspend fun resetPlaybackProgress(id: Long): Int = 0
        }
        val failingRepository = repository(zeroUpdateDao)
        assertEquals(PlaybackProgressResult.Failure, failingRepository.markAsWatched(1L))
        assertEquals(PlaybackProgressResult.Failure, failingRepository.resetPlaybackProgress(1L))
    }

    @Test
    fun favorite_hidden_history_remove_restore_and_clear_behave_on_library_rows() = runBlocking {
        val dao = FakeMediaItemDao(
            listOf(
                makeMediaItem(id = 1L, title = "One", lastPlayedAt = null),
                makeMediaItem(
                    id = 2L,
                    title = "Two",
                    positionMs = 2_000L,
                    lastPlayedAt = 100L,
                    isFavorite = true,
                ),
                makeMediaItem(id = 3L, title = "Three", positionMs = 500L, lastPlayedAt = 200L),
            ),
        )
        val repository = repository(dao)

        repository.setFavorite(1L, true)
        assertTrue(dao.currentItems().first { it.id == 1L }.isFavorite)
        assertFalse(repository.setHidden(0L, true))
        assertTrue(repository.setHidden(1L, true))
        assertTrue(dao.currentItems().first { it.id == 1L }.isHidden)

        assertNull(repository.removeHistoryEntry(1L))
        assertNull(repository.removeHistoryEntry(99L))
        val removed = repository.removeHistoryEntry(2L)
        assertEquals(RemovedHistoryEntry(mediaId = 2L, title = "Two", previousLastPlayedAt = 100L), removed)
        val entry = removed!!
        val afterRemove = dao.currentItems().first { it.id == 2L }
        assertNull(afterRemove.lastPlayedAt)
        assertEquals(2_000L, afterRemove.positionMs)
        assertTrue(afterRemove.isFavorite)
        assertTrue(repository.restoreHistoryEntry(entry))
        assertEquals(100L, dao.currentItems().first { it.id == 2L }.lastPlayedAt)
        assertFalse(repository.restoreHistoryEntry(entry.copy(previousLastPlayedAt = 0L)))
        assertFalse(repository.restoreHistoryEntry(entry.copy(mediaId = 99L)))

        repository.clearRecentlyPlayed()
        assertTrue(dao.currentItems().all { it.lastPlayedAt == null })
        assertEquals(500L, dao.currentItems().first { it.id == 3L }.positionMs)

        val logged = mutableListOf<String>()
        AppLog.installWriterForTest(AppLogWriter { _, _, message, _ -> logged += message })
        try {
            val failingDao = object : MediaItemDao by FakeMediaItemDao(listOf(makeMediaItem(id = 1L))) {
                override suspend fun setHidden(id: Long, hidden: Boolean): Int {
                    throw IllegalStateException("hide boom")
                }
            }
            assertFalse(repository(failingDao).setHidden(1L, true))
            assertTrue(logged.any { it.contains("设置隐藏失败 mediaId=1 hidden=true") })
        } finally {
            AppLog.installWriterForTest(null)
        }
    }

    @Test
    fun renameFolder_and_renameMediaTitle_validate_normalize_and_update_only_target_columns() = runBlocking {
        val dao = FakeMediaItemDao(
            listOf(
                makeMediaItem(
                    id = 1L,
                    folderId = 1L,
                    title = "Original",
                    fileName = "ep1.mp4",
                    relativePath = "ep1.mp4",
                    positionMs = 3_000L,
                    lastPlayedAt = 9L,
                    isFavorite = true,
                ),
            ),
        )
        val folderDao = FakeImportedFolderDao(initial = folder(), mediaDao = dao)
        val repository = repository(dao, folderDao = folderDao)

        assertEquals(FolderRenameResult.NotFound, repository.renameFolder(0L, "X"))
        assertEquals(FolderRenameResult.NotFound, repository.renameFolder(99L, "X"))
        assertTrue(repository.renameFolder(1L, "   ") is FolderRenameResult.Invalid)
        assertTrue(repository.renameFolder(1L, "a/b") is FolderRenameResult.Invalid)
        assertEquals(FolderRenameResult.Success, repository.renameFolder(1L, "  New \t Name  "))
        assertEquals("New Name", folderDao.currentFolders().single().name)
        assertEquals(FolderRenameResult.Success, repository.renameFolder(1L, "New Name"))

        assertEquals(MediaTitleRenameResult.NotFound, repository.renameMediaTitle(0L, "X"))
        assertEquals(MediaTitleRenameResult.NotFound, repository.renameMediaTitle(99L, "X"))
        assertEquals(
            MediaTitleRenameResult.Invalid(MediaTitleError.EMPTY),
            repository.renameMediaTitle(1L, "   "),
        )
        assertEquals(
            MediaTitleRenameResult.Invalid(MediaTitleError.INVALID_CHARACTER),
            repository.renameMediaTitle(1L, "bad\u0001line"),
        )
        assertEquals(
            MediaTitleRenameResult.Invalid(MediaTitleError.TOO_LONG),
            repository.renameMediaTitle(1L, "字".repeat(81)),
        )
        assertEquals(MediaTitleRenameResult.Success, repository.renameMediaTitle(1L, "  新  标题  "))
        val renamed = dao.currentItems().single()
        assertEquals("新 标题", renamed.title)
        assertEquals("ep1.mp4", renamed.fileName)
        assertEquals("content://media/1", renamed.uri)
        assertEquals(3_000L, renamed.positionMs)
        assertEquals(9L, renamed.lastPlayedAt)
        assertTrue(renamed.isFavorite)
        assertEquals(MediaTitleRenameResult.Success, repository.renameMediaTitle(1L, "新 标题"))

        val failingDao = object : MediaItemDao by FakeMediaItemDao(listOf(makeMediaItem(id = 1L))) {
            override suspend fun updateTitle(id: Long, title: String): Int = 0
        }
        assertEquals(MediaTitleRenameResult.Failure, repository(failingDao).renameMediaTitle(1L, "New"))
    }

    @Test
    fun removeMediaByIds_persists_resume_ledger_and_reports_missing_counts() = runBlocking {
        val dao = FakeMediaItemDao(
            listOf(
                makeMediaItem(
                    id = 1L,
                    folderId = 1L,
                    uri = "content://media/1",
                    relativePath = "ep1.mp4",
                    positionMs = 12_000L,
                    lastPlayedAt = 500L,
                    isFavorite = true,
                    isHidden = true,
                ),
                makeMediaItem(id = 2L, folderId = 1L, uri = "content://media/2", relativePath = "ep2.mp4"),
            ),
        )
        val folderDao = FakeImportedFolderDao(initial = folder(), mediaDao = dao)
        val tagDao = FakeTagDao(
            initialTags = listOf(TagEntity(id = 1L, name = "动作", createdAt = 1L)),
            initialRefs = listOf(MediaTagCrossRef(mediaId = 1L, tagId = 1L)),
        )
        val resumeDao = FakeMediaResumeStateDao()
        val repository = repository(
            dao,
            folderDao = folderDao,
            tagDao = tagDao,
            resumeStateDao = resumeDao,
        )

        val empty = repository.removeMediaByIds(emptyList())
        assertEquals(MediaRemovalResult(requestedCount = 0, removedCount = 0), empty)

        val result = repository.removeMediaByIds(listOf(1L, 99L, 1L))

        assertEquals(2, result.requestedCount)
        assertEquals(1, result.removedCount)
        assertEquals(1, result.missingCount)
        assertEquals(listOf(1L), result.removedItems.map { it.id })
        assertEquals(listOf(2L), dao.currentItems().map { it.id })
        val ledger = resumeDao.stateFor("Movies/ep1.mp4")
        assertNotNull(ledger)
        val saved = ledger!!
        assertEquals(12_000L, saved.positionMs)
        assertEquals(500L, saved.lastPlayedAt)
        assertTrue(saved.isFavorite)
        assertTrue(saved.isHidden)
        assertEquals("动作", saved.tagNames)
        assertTrue(saved.updatedAt > 0L)
    }

    @Test
    fun batch_progress_and_hidden_failures_return_zero_and_log() = runBlocking {
        val logged = mutableListOf<String>()
        AppLog.installWriterForTest(AppLogWriter { _, _, message, _ -> logged += message })
        try {
            val failingDao = object : MediaItemDao by FakeMediaItemDao() {
                override suspend fun resetWatchedBatch(ids: List<Long>): Int =
                    throw IllegalStateException("reset boom")

                override suspend fun setWatchedBatch(ids: List<Long>): Int =
                    throw IllegalStateException("watched boom")

                override suspend fun setHiddenBatch(ids: List<Long>, hidden: Boolean): Int =
                    throw IllegalStateException("hidden boom")
            }
            val repository = repository(failingDao)
            assertEquals(0, repository.resetWatchedBatch(listOf(1L, 2L)))
            assertEquals(0, repository.setWatchedBatch(listOf(1L)))
            assertEquals(0, repository.setHiddenBatch(listOf(1L), hidden = true))
            assertTrue(logged.any { it.contains("批量重置观看进度失败 count=2") })
            assertTrue(logged.any { it.contains("批量标记已看完失败 count=1") })
            assertTrue(logged.any { it.contains("批量设置隐藏失败 hidden=true count=1") })
        } finally {
            AppLog.installWriterForTest(null)
        }
    }
}
