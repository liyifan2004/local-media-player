/*
[INPUT]: 依赖 JUnit 4、kotlinx.coroutines.runBlocking、data.MediaRepository 与 test/testing 的 FakeImportedFolderDao/FakeMediaItemDao/makeMediaItem
[OUTPUT]: 导出 MediaRepositoryRecentHistoryTest（getRecentHistory 按 lastPlayedAt/id 倒序、排除隐藏与未播放条目、limit 截断与默认上限测试；getHistoryIncludingHidden 保留隐藏已播条目顺序测试）
[POS]: test/data 的数据层单测。锁定桌面挂件与快捷方式共用的有界历史查询行为，避免读取整表或返回隐藏/未播放条目；同时锁定清空最近播放快照使用的含隐藏条目完整历史查询。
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
import org.junit.Test

class MediaRepositoryRecentHistoryTest {
    private fun repositoryWith(items: List<com.liyifan.oneframe.data.MediaItemEntity>): MediaRepository =
        MediaRepository(
            folderDao = FakeImportedFolderDao(),
            mediaItemDao = FakeMediaItemDao(items),
            externalScope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined),
        )

    @Test
    fun getRecentHistory_orders_by_last_played_then_id_and_excludes_hidden_or_unplayed() = runBlocking {
        val repository = repositoryWith(
            listOf(
                makeMediaItem(id = 1, lastPlayedAt = 100L),
                makeMediaItem(id = 2, lastPlayedAt = 300L),
                makeMediaItem(id = 3, lastPlayedAt = 200L, isHidden = true),
                makeMediaItem(id = 4, lastPlayedAt = null),
                makeMediaItem(id = 5, lastPlayedAt = 300L),
            ),
        )
        val result = repository.getRecentHistory(limit = 10)
        assertEquals(listOf(5L, 2L, 1L), result.map { it.id })
    }

    @Test
    fun getRecentHistory_respects_limit_and_default_cap() = runBlocking {
        val items = (1L..25L).map { id -> makeMediaItem(id = id, lastPlayedAt = id) }
        val repository = repositoryWith(items)
        assertEquals(listOf(25L, 24L), repository.getRecentHistory(limit = 2).map { it.id })
        assertEquals(20, repository.getRecentHistory().size)
        assertEquals(listOf(25L), repository.getRecentHistory(limit = 0).map { it.id })
        assertEquals(25, repository.getRecentHistory(limit = 1_000).size)
    }

    @Test
    fun getHistoryIncludingHidden_keeps_hidden_played_entries_in_order() = runBlocking {
        val repository = repositoryWith(
            listOf(
                makeMediaItem(id = 1, lastPlayedAt = 100L),
                makeMediaItem(id = 2, lastPlayedAt = 300L, isHidden = true),
                makeMediaItem(id = 3, lastPlayedAt = null),
                makeMediaItem(id = 4, lastPlayedAt = 200L),
            ),
        )
        assertEquals(
            listOf(2L, 4L, 1L),
            repository.getHistoryIncludingHidden().map { it.id },
        )
    }
}
