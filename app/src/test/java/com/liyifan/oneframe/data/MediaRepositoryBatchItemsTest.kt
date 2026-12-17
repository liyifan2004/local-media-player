/*
[INPUT]: 依赖 JUnit 4、kotlinx.coroutines（runBlocking）与 testing（FakeImportedFolderDao、FakeMediaItemDao、makeMediaItem）
[OUTPUT]: 导出 MediaRepositoryBatchItemsTest（getItemsByIds 保序、缺失跳过、重复去重与跨分块批量查询测试）
[POS]: test/data 的批量查询单元测试。确认播放队列 handoff/恢复路径经单次批量 repository 查询替代逐条主线程 Room 访问。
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
}
