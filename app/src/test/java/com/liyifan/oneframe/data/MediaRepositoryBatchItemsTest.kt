/*
[INPUT]: 依赖 JUnit 4、kotlinx.coroutines（runBlocking）与 testing（FakeImportedFolderDao、FakeMediaItemDao、makeMediaItem）；依赖 data.MediaItemDao 与实体
[OUTPUT]: 导出 MediaRepositoryBatchItemsTest（getItemsByIds 保序、缺失跳过、重复去重与跨分块批量查询测试；收藏/隐藏/观看/移除批量 IN 操作按 400 分块并汇总行数测试）
[POS]: test/data 的批量操作单元测试。确认播放队列 handoff/恢复路径经单次批量 repository 查询替代逐条主线程 Room 访问，且所有批量 IN 写操作按 SQLite 变量上限分块执行。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.data

import com.liyifan.oneframe.testing.FakeImportedFolderDao
import com.liyifan.oneframe.testing.FakeMediaItemDao
import com.liyifan.oneframe.testing.makeMediaItem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MediaRepositoryBatchItemsTest {
    private fun repositoryWith(items: List<MediaItemEntity>): MediaRepository = MediaRepository(
        folderDao = FakeImportedFolderDao(),
        mediaItemDao = FakeMediaItemDao(items),
        externalScope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined),
    )

    @Test
    fun getItemsByIds_preserves_request_order_skips_missing_and_dedupes() = runBlocking {
        val repository = repositoryWith(
            listOf(makeMediaItem(id = 1), makeMediaItem(id = 2), makeMediaItem(id = 3)),
        )
        assertEquals(emptyList<MediaItemEntity>(), repository.getItemsByIds(emptyList()))
        val result = repository.getItemsByIds(listOf(3L, 99L, 1L, 3L, 2L))
        assertEquals(listOf(3L, 1L, 2L), result.map { it.id })
    }

    @Test
    fun getItemsByIds_crosses_query_chunk_boundary() = runBlocking {
        val items = (1L..450L).map { id -> makeMediaItem(id = id) }
        val repository = repositoryWith(items)
        val requested = (450L downTo 1L).toList()
        val result = repository.getItemsByIds(requested)
        assertTrue(result.size == 450)
        assertEquals(requested, result.map { it.id })
    }

    private class ChunkRecordingDao(
        private val delegate: MediaItemDao,
        private val maxChunkSize: Int,
    ) : MediaItemDao by delegate {
        val chunks = mutableListOf<Int>()

        private fun record(ids: List<Long>) {
            assertTrue("IN 分块大小 ${ids.size} 超过 $maxChunkSize", ids.size <= maxChunkSize)
            chunks += ids.size
        }

        override suspend fun getByIds(ids: List<Long>): List<MediaItemEntity> {
            record(ids)
            return delegate.getByIds(ids)
        }

        override suspend fun deleteByIds(ids: List<Long>): Int {
            record(ids)
            return delegate.deleteByIds(ids)
        }

        override suspend fun resetWatchedBatch(ids: List<Long>): Int {
            record(ids)
            return delegate.resetWatchedBatch(ids)
        }

        override suspend fun setWatchedBatch(ids: List<Long>): Int {
            record(ids)
            return delegate.setWatchedBatch(ids)
        }

        override suspend fun setHiddenBatch(ids: List<Long>, hidden: Boolean): Int {
            record(ids)
            return delegate.setHiddenBatch(ids, hidden)
        }

        override suspend fun setFavoriteBatch(ids: List<Long>, favorite: Boolean) {
            record(ids)
            delegate.setFavoriteBatch(ids, favorite)
        }
    }

    @Test
    fun batch_mutations_chunk_in_clauses_and_aggregate_affected_rows() = runBlocking {
        val items = (1L..450L).map { id ->
            makeMediaItem(id = id, positionMs = 10_000L, lastPlayedAt = 1_000L)
        }
        val dao = FakeMediaItemDao(items)
        val recording = ChunkRecordingDao(dao, maxChunkSize = 400)
        val repository = MediaRepository(
            folderDao = FakeImportedFolderDao(),
            mediaItemDao = recording,
            externalScope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined),
        )
        val ids = (1L..450L).toList()

        repository.setFavoriteBatch(ids, favorite = true)
        assertEquals(listOf(400, 50), recording.chunks)
        assertTrue(dao.currentItems().all { it.isFavorite })

        recording.chunks.clear()
        assertEquals(450, repository.resetWatchedBatch(ids))
        assertEquals(listOf(400, 50), recording.chunks)
        assertTrue(dao.currentItems().all { it.positionMs == 0L && it.lastPlayedAt == null })

        recording.chunks.clear()
        assertEquals(450, repository.setWatchedBatch(ids))
        assertEquals(listOf(400, 50), recording.chunks)
        assertTrue(dao.currentItems().all { it.positionMs == it.durationMs })

        recording.chunks.clear()
        assertEquals(450, repository.setHiddenBatch(ids, hidden = true))
        assertEquals(listOf(400, 50), recording.chunks)
        assertTrue(dao.currentItems().all { it.isHidden })

        recording.chunks.clear()
        val removal = repository.removeMediaByIds(ids)
        assertEquals(450, removal.requestedCount)
        assertEquals(450, removal.removedCount)
        assertEquals(450, removal.removedItems.size)
        assertTrue(recording.chunks.isNotEmpty())
        assertTrue(dao.currentItems().isEmpty())
    }
}
