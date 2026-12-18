/*
[INPUT]: 依赖 JUnit 4、kotlinx.coroutines.runBlocking、domain.MediaSearchPolicy 与 MediaType、data.MediaRepository 与 test/testing 的 FakeImportedFolderDao/FakeMediaItemDao/makeMediaItem
[OUTPUT]: 导出 MediaRepositorySearchTest（单次查询多词 AND 子串搜索、man 同时命中 Man 与 Batman 与 art 命中 Star Wars 的子串语义、跨标题/文件名匹配、隐藏过滤、排序、LIKE 通配符转义、空白查询不查库、与 MediaSearchPolicy.matchesQuery 语义一致测试）
[POS]: test/data 的搜索数据层单测。锁定 MediaRepository.searchItems 单次多模式 LIKE 查询保持完整子串匹配语义与 matchesQuery 一致，防止前缀匹配或多次扫表回退。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.data

import com.liyifan.oneframe.domain.MediaSearchPolicy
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
        makeMediaItem(
            id = 6L,
            title = "Man",
            fileName = "Man.mkv",
            mediaType = MediaType.VIDEO,
            addedAt = 650L,
        ),
        makeMediaItem(
            id = 7L,
            title = "Batman",
            fileName = "Batman.mkv",
            mediaType = MediaType.VIDEO,
            addedAt = 600L,
        ),
        makeMediaItem(
            id = 8L,
            title = "Star Wars",
            fileName = "Star Wars.mkv",
            mediaType = MediaType.VIDEO,
            addedAt = 550L,
        ),
    )

    private fun repositoryWith(mediaDao: FakeMediaItemDao): MediaRepository = MediaRepository(
        folderDao = FakeImportedFolderDao(),
        mediaItemDao = mediaDao,
        externalScope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined),
    )

    @Test
    fun searchItems_uses_single_query_for_single_and_multi_token_queries() = runBlocking {
        val mediaDao = FakeMediaItemDao(items())
        val repository = repositoryWith(mediaDao)

        val single = repository.searchItems("alpha")
        assertEquals(listOf(2L, 1L), single.map { it.id })
        assertEquals(1, mediaDao.searchCalls)

        val multi = repository.searchItems("alpha clip")
        assertEquals(listOf(1L), multi.map { it.id })
        assertEquals(2, mediaDao.searchCalls)

        val secondTokenClip = repository.searchItems("CLIP beta")
        assertEquals(listOf(4L), secondTokenClip.map { it.id })
        assertEquals(3, mediaDao.searchCalls)
    }

    @Test
    fun searchItems_matches_substrings_inside_words_and_across_fields() = runBlocking {
        val mediaDao = FakeMediaItemDao(items())
        val repository = repositoryWith(mediaDao)

        val man = repository.searchItems("man")
        assertEquals("man 应同时命中 Man 与 Batman", listOf(6L, 7L), man.map { it.id })

        val tar = repository.searchItems("tar")
        assertEquals("tar 应命中 Star Wars 中的词中子串", listOf(8L), tar.map { it.id })

        val art = repository.searchItems("art")
        assertEquals("art 不是 Star Wars 的子串，不应命中", emptyList<Long>(), art.map { it.id })

        val midWord = repository.searchItems("lpha")
        assertEquals(listOf(2L, 1L), midWord.map { it.id })

        val acrossFields = repository.searchItems("alpha mp3")
        assertEquals("词元可分别命中标题与文件名", listOf(2L), acrossFields.map { it.id })

        assertEquals(5, mediaDao.searchCalls)
    }

    @Test
    fun searchItems_requires_all_tokens_and_excludes_hidden_items() = runBlocking {
        val mediaDao = FakeMediaItemDao(items())
        val repository = repositoryWith(mediaDao)

        assertEquals(emptyList<Long>(), repository.searchItems("alpha 视频").map { it.id })
        assertEquals(listOf(1L), repository.searchItems("clip alpha").map { it.id })
        assertEquals(emptyList<Long>(), repository.searchItems("alpha hidden").map { it.id })
        assertEquals(listOf(5L), repository.searchItems("视频").map { it.id })
    }

    @Test
    fun searchItems_escapes_like_wildcards_and_skips_blank_queries() = runBlocking {
        val mediaDao = FakeMediaItemDao(items())
        val repository = repositoryWith(mediaDao)

        val blank = repository.searchItems("   ")
        assertEquals(emptyList<Long>(), blank.map { it.id })
        assertEquals("空白查询不应访问 DAO", 0, mediaDao.searchCalls)

        val percent = repository.searchItems("%%")
        assertEquals(emptyList<Long>(), percent.map { it.id })

        val underscore = repository.searchItems("_")
        assertEquals("下划线按字面量匹配文件名，不匹配全部条目", listOf(2L, 4L, 1L), underscore.map { it.id })

        val literalUnderscore = repository.searchItems("alpha_clip")
        assertEquals(listOf(1L), literalUnderscore.map { it.id })
    }

    @Test
    fun searchItems_agrees_with_matchesQuery_for_substring_and_multi_token_queries() = runBlocking {
        val queries = listOf("alpha", "lpha", "man", "art", "alpha clip", "CLIP beta", "视频", "alpha 视频", "%%", "a")
        for (query in queries) {
            val mediaDao = FakeMediaItemDao(items())
            val actual = repositoryWith(mediaDao).searchItems(query).map { it.id }
            val expected = items()
                .filter { !it.isHidden && MediaSearchPolicy.matchesQuery(it.title, it.fileName, query) }
                .sortedWith(
                    compareByDescending<MediaItemEntity> { it.addedAt }.thenByDescending { it.id },
                )
                .map { it.id }
            assertEquals("query=$query", expected, actual)
            if (query.isNotBlank()) {
                assertEquals("query=$query 应只发起一次查询", 1, mediaDao.searchCalls)
            }
        }
    }
}
