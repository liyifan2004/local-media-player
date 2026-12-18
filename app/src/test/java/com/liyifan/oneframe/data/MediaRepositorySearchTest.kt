/*
[INPUT]: 依赖 JUnit 4、kotlinx.coroutines.runBlocking、data.MediaRepository 与 test/testing 的 FakeImportedFolderDao/FakeMediaItemDao/makeMediaItem
[OUTPUT]: 导出 MediaRepositorySearchTest（FTS 优先单次搜索、隐藏过滤、多词 AND、排序、FTS 抛错回退 LIKE、FTS 零命中回退 LIKE 保留非词首子串语义、FTS 不适用查询回退 LIKE 与两条路径结果一致测试）
[POS]: test/data 的搜索数据层单测。锁定 MediaRepository.searchItems 在 FTS4 MATCH 主路径与 LIKE 回退路径之间的切换边界与一致结果，防止回退路径破坏既有子串搜索语义。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.data

import com.liyifan.oneframe.domain.MediaType
import com.liyifan.oneframe.testing.FakeImportedFolderDao
import com.liyifan.oneframe.testing.FakeMediaItemDao
import com.liyifan.oneframe.testing.makeMediaItem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class MediaRepositorySearchTest {
    private fun items(): List<MediaItemEntity> = listOf(
        makeMediaItem(
            id = 1L,
            title = "Alpha Clip",
            fileName = "alpha_clip.mp4",
            mediaType = MediaType.VIDEO,
            addedAt = 100L,
        ),
        makeMediaItem(
            id = 2L,
            title = "Alpha Song",
            fileName = "alpha_song.mp3",
            mediaType = MediaType.AUDIO,
            addedAt = 300L,
        ),
        makeMediaItem(
            id = 3L,
            title = "Alpha Hidden",
            fileName = "alpha_hidden.mp4",
            mediaType = MediaType.VIDEO,
            addedAt = 400L,
            isHidden = true,
        ),
        makeMediaItem(
            id = 4L,
            title = "Beta Clip",
            fileName = "beta_clip.mp4",
            mediaType = MediaType.VIDEO,
            addedAt = 200L,
        ),
        makeMediaItem(
            id = 5L,
            title = "可见视频",
            fileName = "可见视频.mp4",
            mediaType = MediaType.VIDEO,
            addedAt = 50L,
        ),
    )

    private fun repositoryWith(mediaDao: FakeMediaItemDao): MediaRepository = MediaRepository(
        folderDao = FakeImportedFolderDao(),
        mediaItemDao = mediaDao,
        externalScope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined),
    )

    @Test
    fun searchItems_uses_single_fts_query_for_eligible_tokens_and_keeps_order_and_hidden_filter() = runBlocking {
        val mediaDao = FakeMediaItemDao(items())
        val repository = repositoryWith(mediaDao)

        val single = repository.searchItems("alpha")
        assertEquals(listOf(2L, 1L), single.map { it.id })
        assertEquals(1, mediaDao.ftsSearchCalls)
        assertEquals(0, mediaDao.likeSearchCalls)

        val multi = repository.searchItems("alpha clip")
        assertEquals(listOf(1L), multi.map { it.id })
        assertEquals(2, mediaDao.ftsSearchCalls)
        assertEquals(0, mediaDao.likeSearchCalls)

        val secondTokenClip = repository.searchItems("CLIP beta")
        assertEquals(listOf(4L), secondTokenClip.map { it.id })
        assertEquals(3, mediaDao.ftsSearchCalls)
        assertEquals(0, mediaDao.likeSearchCalls)
    }

    @Test
    fun searchItems_falls_back_to_like_when_fts_throws_and_returns_same_results() = runBlocking {
        val baselineDao = FakeMediaItemDao(items())
        val baseline = repositoryWith(baselineDao).searchItems("alpha clip")
        assertEquals(listOf(1L), baseline.map { it.id })

        val mediaDao = FakeMediaItemDao(items())
        mediaDao.ftsSearchFailure = IllegalStateException("no such table: media_items_fts")
        val fallback = repositoryWith(mediaDao).searchItems("alpha clip")

        assertEquals(baseline.map { it.id }, fallback.map { it.id })
        assertEquals(1, mediaDao.ftsSearchCalls)
        assertEquals(2, mediaDao.likeSearchCalls)
    }

    @Test
    fun searchItems_falls_back_to_like_when_fts_returns_empty_to_keep_substring_semantics() = runBlocking {
        val mediaDao = FakeMediaItemDao(items())
        val repository = repositoryWith(mediaDao)

        val midWord = repository.searchItems("lpha")
        assertEquals(listOf(2L, 1L), midWord.map { it.id })
        assertEquals(1, mediaDao.ftsSearchCalls)
        assertEquals(1, mediaDao.likeSearchCalls)
    }

    @Test
    fun searchItems_falls_back_to_like_for_queries_that_fts_cannot_express() = runBlocking {
        val mediaDao = FakeMediaItemDao(items())
        val repository = repositoryWith(mediaDao)

        val singleCharacter = repository.searchItems("a")
        assertEquals(listOf(2L, 4L, 1L), singleCharacter.map { it.id })
        assertEquals(0, mediaDao.ftsSearchCalls)
        assertEquals(1, mediaDao.likeSearchCalls)

        val chinese = repository.searchItems("视频")
        assertEquals(listOf(5L), chinese.map { it.id })
        assertEquals(0, mediaDao.ftsSearchCalls)

        val specialOnly = repository.searchItems("%%")
        assertEquals(emptyList<Long>(), specialOnly.map { it.id })
        assertEquals(0, mediaDao.ftsSearchCalls)

        val blank = repository.searchItems("   ")
        assertEquals(emptyList<Long>(), blank.map { it.id })
        assertEquals(0, mediaDao.ftsSearchCalls)
    }

    @Test
    fun searchItems_fts_path_and_like_fallback_agree_for_word_prefix_queries() = runBlocking {
        val queries = listOf("alpha", "beta clip", "ALPHA SONG")
        for (query in queries) {
            val ftsDao = FakeMediaItemDao(items())
            val likeDao = FakeMediaItemDao(items()).apply {
                ftsSearchFailure = IllegalStateException("fts unavailable")
            }
            val ftsResult = repositoryWith(ftsDao).searchItems(query).map { it.id }
            val likeResult = repositoryWith(likeDao).searchItems(query).map { it.id }
            assertEquals("query=$query", likeResult, ftsResult)
        }
    }
}
