/*
[INPUT]: 依赖 JUnit 4、kotlinx.coroutines（runBlocking、flow.first）、testing（FakeTagDao）、主源码 data（MediaTagRepository、TagDao、TagWriteResult、TagMergeResult、TagEntity、MediaTagCrossRef、TAG_QUERY_CHUNK_SIZE）与 domain（TagNameError、TagSummary、MediaTagPair）
[OUTPUT]: 导出 MediaTagRepositoryTest（未注入 DAO 空流与空查询回退、观察摘要自然序与关联对、按媒体查询标签 id 空集合早返回与 900 分块、新建标签校验/规范化/重名、重命名 NotFound/同名短路/重名/成功、删除标签、合并同标签/缺失/成功统计、批量添加去重与已存在忽略、移除关联 900 分块、覆盖设置清理并重建关联、覆盖设置按 900/500 分块写入，11 个用例）
[POS]: test/data 的标签职责仓库单测。用内存 FakeTagDao 驱动真实 MediaTagRepository，锁定名称校验映射、批量分块与标签合并统计行为。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.data

import com.liyifan.oneframe.domain.MediaTagPair
import com.liyifan.oneframe.domain.TagSummary
import com.liyifan.oneframe.testing.FakeTagDao
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MediaTagRepositoryTest {
    private class RecordingTagDao(private val delegate: TagDao) : TagDao by delegate {
        val queryChunks = mutableListOf<Int>()
        val deleteRefChunks = mutableListOf<Int>()
        val deleteByMediaChunks = mutableListOf<Int>()
        val insertRefChunks = mutableListOf<Int>()

        override suspend fun getCrossRefsForMedia(mediaIds: List<Long>): List<MediaTagPair> {
            queryChunks += mediaIds.size
            return delegate.getCrossRefsForMedia(mediaIds)
        }

        override suspend fun deleteCrossRefs(mediaIds: List<Long>, tagIds: List<Long>): Int {
            deleteRefChunks += mediaIds.size
            return delegate.deleteCrossRefs(mediaIds, tagIds)
        }

        override suspend fun deleteCrossRefsByMedia(mediaIds: List<Long>): Int {
            deleteByMediaChunks += mediaIds.size
            return delegate.deleteCrossRefsByMedia(mediaIds)
        }

        override suspend fun insertCrossRefs(refs: List<MediaTagCrossRef>): List<Long> {
            insertRefChunks += refs.size
            return delegate.insertCrossRefs(refs)
        }
    }

    @Test
    fun without_dao_observations_and_queries_fall_back_safely() = runBlocking {
        val repository = MediaTagRepository()

        assertTrue(repository.observeSummaries().first().isEmpty())
        assertTrue(repository.observeMediaTagPairs().first().isEmpty())
        assertTrue(repository.getTagIdsForMedia(emptyList()).isEmpty())
        assertEquals(
            mapOf(1L to emptySet<Long>(), 2L to emptySet<Long>()),
            repository.getTagIdsForMedia(listOf(1L, 2L, 1L)),
        )
        assertEquals(0, repository.addTagToMedia(1L, emptyList()))
        assertEquals(0, repository.removeTagFromMedia(1L, emptyList()))
        repository.setTagsForMedia(emptyList(), listOf(1L))
        assertTrue(runCatching { repository.createTag("动作") }.exceptionOrNull() is IllegalStateException)
    }

    @Test
    fun observe_summaries_sorts_naturally_and_pairs_stream_reflects_refs() = runBlocking {
        val dao = FakeTagDao(
            initialTags = listOf(
                TagEntity(id = 1L, name = "Ep10", createdAt = 1L),
                TagEntity(id = 2L, name = "Ep2", createdAt = 1L),
                TagEntity(id = 3L, name = "动作", createdAt = 1L),
            ),
            initialRefs = listOf(
                MediaTagCrossRef(mediaId = 10L, tagId = 1L),
                MediaTagCrossRef(mediaId = 11L, tagId = 1L),
                MediaTagCrossRef(mediaId = 10L, tagId = 3L),
            ),
        )
        val repository = MediaTagRepository(dao)

        assertEquals(
            listOf(
                TagSummary(id = 2L, name = "Ep2", mediaCount = 0),
                TagSummary(id = 1L, name = "Ep10", mediaCount = 2),
                TagSummary(id = 3L, name = "动作", mediaCount = 1),
            ),
            repository.observeSummaries().first(),
        )
        assertEquals(
            setOf(
                MediaTagPair(mediaId = 10L, tagId = 1L),
                MediaTagPair(mediaId = 11L, tagId = 1L),
                MediaTagPair(mediaId = 10L, tagId = 3L),
            ),
            repository.observeMediaTagPairs().first().toSet(),
        )
    }

    @Test
    fun getTagIdsForMedia_dedupes_keeps_missing_keys_and_chunks_at_900() = runBlocking {
        val refs = (1..950).map { id -> MediaTagCrossRef(mediaId = id.toLong(), tagId = ((id - 1) % 3 + 1).toLong()) }
        val recording = RecordingTagDao(FakeTagDao(initialRefs = refs))
        val repository = MediaTagRepository(recording)

        val result = repository.getTagIdsForMedia((1..950).map { it.toLong() } + 999L)

        assertEquals(listOf(TAG_QUERY_CHUNK_SIZE, 51), recording.queryChunks)
        assertEquals(setOf(1L), result[1L])
        assertEquals(setOf(2L), result[2L])
        assertEquals(setOf(3L), result[3L])
        assertEquals(emptySet<Long>(), result[999L])
        assertEquals(951, result.size)
    }

    @Test
    fun createTag_validates_normalizes_and_rejects_duplicates() = runBlocking {
        val dao = FakeTagDao(initialTags = listOf(TagEntity(id = 1L, name = "动作", createdAt = 1L)))
        val repository = MediaTagRepository(dao)

        assertEquals(TagWriteResult.EmptyName, repository.createTag("   "))
        assertEquals(TagWriteResult.TooLong, repository.createTag("字".repeat(25)))
        assertEquals(TagWriteResult.InvalidCharacter, repository.createTag("a/b"))
        assertEquals(TagWriteResult.InvalidCharacter, repository.createTag("bad\u0001tag"))
        assertEquals(TagWriteResult.DuplicateName, repository.createTag(" 动作 "))
        assertEquals(TagWriteResult.DuplicateName, repository.createTag("动作"))

        val created = repository.createTag("  科幻   电影 ")
        assertTrue(created is TagWriteResult.Success)
        val tag = (created as TagWriteResult.Success).tag
        assertEquals("科幻 电影", tag.name)
        assertTrue(tag.id > 1L)
        assertTrue(dao.currentTags().any { it.id == tag.id && it.name == "科幻 电影" })
    }

    @Test
    fun renameTag_covers_validation_not_found_same_name_duplicate_and_success() = runBlocking {
        val dao = FakeTagDao(
            initialTags = listOf(
                TagEntity(id = 1L, name = "动作", createdAt = 1L),
                TagEntity(id = 2L, name = "科幻", createdAt = 1L),
            ),
            initialRefs = listOf(
                MediaTagCrossRef(mediaId = 10L, tagId = 1L),
                MediaTagCrossRef(mediaId = 11L, tagId = 2L),
            ),
        )
        val repository = MediaTagRepository(dao)

        assertEquals(TagWriteResult.EmptyName, repository.renameTag(1L, " "))
        assertEquals(TagWriteResult.TooLong, repository.renameTag(1L, "a".repeat(25)))
        assertEquals(TagWriteResult.InvalidCharacter, repository.renameTag(1L, "a\\b"))
        assertEquals(TagWriteResult.NotFound, repository.renameTag(99L, "新名"))
        assertEquals(TagWriteResult.Success(TagEntity(1L, "动作", 1L)), repository.renameTag(1L, " 动作 "))
        assertEquals(TagWriteResult.DuplicateName, repository.renameTag(1L, " 科幻 "))

        val renamed = repository.renameTag(1L, "  经典 影片 ")
        assertEquals(TagWriteResult.Success(TagEntity(1L, "经典 影片", 1L)), renamed)
        assertEquals(
            listOf(1L to "经典 影片", 2L to "科幻"),
            dao.currentTags().sortedBy { it.id }.map { tag -> tag.id to tag.name },
        )
    }

    @Test
    fun deleteTag_removes_tag_and_its_refs_only() = runBlocking {
        val dao = FakeTagDao(
            initialTags = listOf(
                TagEntity(id = 1L, name = "动作", createdAt = 1L),
                TagEntity(id = 2L, name = "科幻", createdAt = 1L),
            ),
            initialRefs = listOf(
                MediaTagCrossRef(mediaId = 10L, tagId = 1L),
                MediaTagCrossRef(mediaId = 10L, tagId = 2L),
            ),
        )
        val repository = MediaTagRepository(dao)

        assertTrue(repository.deleteTag(1L))
        assertFalse(repository.deleteTag(1L))
        assertFalse(repository.deleteTag(99L))
        assertEquals(listOf(2L), dao.currentTags().map { it.id })
        assertEquals(setOf(2L), repository.getTagIdsForMedia(listOf(10L))[10L])
    }

    @Test
    fun mergeTags_validates_and_merges_refs_with_stats() = runBlocking {
        val dao = FakeTagDao(
            initialTags = listOf(
                TagEntity(id = 1L, name = "来源", createdAt = 1L),
                TagEntity(id = 2L, name = "目标", createdAt = 1L),
            ),
            initialRefs = listOf(
                MediaTagCrossRef(mediaId = 10L, tagId = 1L),
                MediaTagCrossRef(mediaId = 11L, tagId = 1L),
                MediaTagCrossRef(mediaId = 10L, tagId = 2L),
            ),
        )
        val repository = MediaTagRepository(dao)

        assertEquals(TagMergeResult.SameTag, repository.mergeTags(1L, 1L))
        assertEquals(TagMergeResult.SourceNotFound, repository.mergeTags(99L, 2L))
        assertEquals(TagMergeResult.TargetNotFound, repository.mergeTags(1L, 99L))

        val merged = repository.mergeTags(1L, 2L)
        assertEquals(TagMergeResult.Success(sourceMediaCount = 2, addedMediaCount = 1), merged)
        assertEquals(listOf(2L), dao.currentTags().map { it.id })
        assertEquals(setOf(2L), repository.getTagIdsForMedia(listOf(10L))[10L])
        assertEquals(setOf(2L), repository.getTagIdsForMedia(listOf(11L))[11L])
    }

    @Test
    fun addTagToMedia_dedupes_and_ignores_existing_refs() = runBlocking {
        val dao = FakeTagDao(
            initialRefs = listOf(MediaTagCrossRef(mediaId = 10L, tagId = 1L)),
        )
        val repository = MediaTagRepository(dao)

        val added = repository.addTagToMedia(1L, listOf(10L, 11L, 11L, 12L))

        assertEquals("重复 id 去重且已存在关联由 IGNORE 忽略", 2, added)
        assertEquals(setOf(1L), repository.getTagIdsForMedia(listOf(10L))[10L])
        assertEquals(setOf(1L), repository.getTagIdsForMedia(listOf(11L))[11L])
        assertEquals(setOf(1L), repository.getTagIdsForMedia(listOf(12L))[12L])
    }

    @Test
    fun removeTagFromMedia_dedupes_and_chunks_at_900() = runBlocking {
        val refs = (1..950).map { id -> MediaTagCrossRef(mediaId = id.toLong(), tagId = 1L) }
        val recording = RecordingTagDao(FakeTagDao(initialRefs = refs))
        val repository = MediaTagRepository(recording)

        val removed = repository.removeTagFromMedia(1L, (1..950).map { it.toLong() } + 1L)

        assertEquals(950, removed)
        assertEquals(listOf(TAG_QUERY_CHUNK_SIZE, 50), recording.deleteRefChunks)
        assertTrue(MediaTagRepository(recording).observeMediaTagPairs().first().isEmpty())
    }

    @Test
    fun setTagsForMedia_replaces_existing_refs_and_clears_when_empty() = runBlocking {
        val dao = FakeTagDao(
            initialRefs = listOf(
                MediaTagCrossRef(mediaId = 10L, tagId = 1L),
                MediaTagCrossRef(mediaId = 11L, tagId = 1L),
            ),
        )
        val repository = MediaTagRepository(dao)

        repository.setTagsForMedia(listOf(10L, 10L), listOf(2L, 3L, 2L))

        assertEquals(setOf(2L, 3L), repository.getTagIdsForMedia(listOf(10L))[10L])
        assertEquals(setOf(1L), repository.getTagIdsForMedia(listOf(11L))[11L])

        repository.setTagsForMedia(listOf(10L), emptyList())
        assertEquals(emptySet<Long>(), repository.getTagIdsForMedia(listOf(10L))[10L])
        assertEquals(setOf(1L), repository.getTagIdsForMedia(listOf(11L))[11L])
    }

    @Test
    fun setTagsForMedia_chunks_delete_at_900_and_insert_at_500() = runBlocking {
        val recording = RecordingTagDao(
            FakeTagDao(initialTags = listOf(TagEntity(id = 1L, name = "动作", createdAt = 1L))),
        )
        val repository = MediaTagRepository(recording)
        val mediaIds = (1..950).map { it.toLong() }

        repository.setTagsForMedia(mediaIds, listOf(1L))

        assertEquals(listOf(900, 50), recording.deleteByMediaChunks)
        assertEquals(listOf(500, 400, 50), recording.insertRefChunks)
        assertEquals(listOf(TagSummary(id = 1L, name = "动作", mediaCount = 950)), recording.getSummaries())
    }
}
