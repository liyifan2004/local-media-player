/*
[INPUT]: 依赖同包的 TagDao、TagEntity、MediaTagCrossRef；依赖 domain 的 MediaTagPair、TagSummary、TagPolicy、TagNameError、TagMergeError；依赖 android.database.sqlite.SQLiteConstraintException；依赖 kotlinx.coroutines.flow.Flow、flowOf、map
[OUTPUT]: 导出 TagWriteResult（成功返回标签实体，其余区分空名/超长/非法字符/重名/未找到）、TagMergeResult（成功含来源媒体数与新增归入数，其余区分同标签/来源缺失/目标缺失/失败）、MediaTagRepository（标签摘要观察、全部媒体标签关联对观察、按媒体查询标签 id、标签新建/重命名/删除/合并、媒体标签批量关联/取消关联/覆盖设置）与包内分块常量 TAG_QUERY_CHUNK_SIZE、TAG_INSERT_CHUNK_SIZE
[POS]: data 层的标签读写边界。由 MediaRepository 持有并暴露为 tags；委托 TagDao 完成持久化，经 TagPolicy 规范化与校验标签名并判定合并前置；未注入 TagDao 时观察流返回空列表、按媒体查询返回空集合、写操作抛出缺失错误。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.data

import android.database.sqlite.SQLiteConstraintException
import com.liyifan.oneframe.domain.MediaTagPair
import com.liyifan.oneframe.domain.TagMergeError
import com.liyifan.oneframe.domain.TagNameError
import com.liyifan.oneframe.domain.TagPolicy
import com.liyifan.oneframe.domain.TagSummary
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

/** 单条 SQL 的 IN 绑定参数上限留出余量（SQLite 默认 999）。 */
internal const val TAG_QUERY_CHUNK_SIZE = 900

/** 单次批量关联插入的分块大小，控制内存峰值。 */
internal const val TAG_INSERT_CHUNK_SIZE = 500

sealed interface TagWriteResult {
    data class Success(val tag: TagEntity) : TagWriteResult
    data object EmptyName : TagWriteResult
    data object TooLong : TagWriteResult
    data object InvalidCharacter : TagWriteResult
    data object DuplicateName : TagWriteResult
    data object NotFound : TagWriteResult
}

sealed interface TagMergeResult {
    /** 合并成功：sourceMediaCount 为来源原有媒体数，addedMediaCount 为新归入目标的媒体数。 */
    data class Success(
        val sourceMediaCount: Int,
        val addedMediaCount: Int,
    ) : TagMergeResult

    data object SameTag : TagMergeResult
    data object SourceNotFound : TagMergeResult
    data object TargetNotFound : TagMergeResult
    data object Failure : TagMergeResult
}

class MediaTagRepository(
    private val tagDao: TagDao? = null,
) {
    /** 观察全部标签摘要并按名称自然序排序；未注入标签 DAO 时返回空列表流。 */
    fun observeSummaries(): Flow<List<TagSummary>> =
        tagDao?.observeSummaries()?.map(TagPolicy::sortSummaries) ?: flowOf(emptyList<TagSummary>())

    /** 观察全部媒体-标签关联对，供目录页按标签响应式过滤；未注入标签 DAO 时返回空列表流。 */
    fun observeMediaTagPairs(): Flow<List<MediaTagPair>> =
        tagDao?.observeAllMediaTagPairs() ?: flowOf(emptyList<MediaTagPair>())

    /** 查询每个媒体已关联的标签 id 集合；空集合早返回，不访问数据库。 */
    suspend fun getTagIdsForMedia(mediaIds: Collection<Long>): Map<Long, Set<Long>> {
        val uniqueIds = mediaIds.distinct()
        if (uniqueIds.isEmpty()) return emptyMap()
        val dao = tagDao ?: return uniqueIds.associateWith { emptySet<Long>() }
        val result: MutableMap<Long, Set<Long>> =
            uniqueIds.associateWithTo(LinkedHashMap()) { emptySet<Long>() }
        for (chunk in uniqueIds.chunked(TAG_QUERY_CHUNK_SIZE)) {
            for (ref in dao.getCrossRefsForMedia(chunk)) {
                result[ref.mediaId] = result[ref.mediaId].orEmpty() + ref.tagId
            }
        }
        return result
    }

    /** 新建标签：规范化并校验名称，重名返回 DuplicateName，成功后返回带 id 的实体。 */
    suspend fun createTag(rawName: String): TagWriteResult {
        val validation = TagPolicy.validateName(rawName)
        if (validation != null) return validation.toTagWriteResult()
        val dao = requireTagDao()
        val name = TagPolicy.normalizeName(rawName)
        if (dao.getByName(name) != null) return TagWriteResult.DuplicateName
        val entity = TagEntity(name = name, createdAt = System.currentTimeMillis())
        val id = dao.insertTag(entity)
        if (id == -1L) return TagWriteResult.DuplicateName
        return TagWriteResult.Success(entity.copy(id = id))
    }

    /** 重命名标签：规范化并校验名称，重名返回 DuplicateName，标签不存在返回 NotFound。 */
    suspend fun renameTag(tagId: Long, rawName: String): TagWriteResult {
        val validation = TagPolicy.validateName(rawName)
        if (validation != null) return validation.toTagWriteResult()
        val dao = requireTagDao()
        val existing = dao.getById(tagId) ?: return TagWriteResult.NotFound
        val name = TagPolicy.normalizeName(rawName)
        if (name == existing.name) return TagWriteResult.Success(existing)
        val duplicate = dao.getByName(name)
        if (duplicate != null && duplicate.id != tagId) return TagWriteResult.DuplicateName
        return try {
            dao.updateName(tagId, name)
            TagWriteResult.Success(existing.copy(name = name))
        } catch (_: SQLiteConstraintException) {
            TagWriteResult.DuplicateName
        }
    }

    /** 删除标签并级联清理媒体关联；标签不存在返回 false。 */
    suspend fun deleteTag(tagId: Long): Boolean = requireTagDao().deleteTag(tagId) > 0

    /**
     * 将来源标签合并到目标标签：来源的全部媒体关联去重后归入目标，随后删除来源标签。
     * 校验同 id 与来源/目标存在性；事务内来源或目标消失时返回 Failure。
     */
    suspend fun mergeTags(sourceId: Long, targetId: Long): TagMergeResult {
        val dao = requireTagDao()
        when (TagPolicy.validateMerge(sourceId, targetId, dao.getSummaries())) {
            TagMergeError.SAME_TAG -> return TagMergeResult.SameTag
            TagMergeError.SOURCE_NOT_FOUND -> return TagMergeResult.SourceNotFound
            TagMergeError.TARGET_NOT_FOUND -> return TagMergeResult.TargetNotFound
            null -> Unit
        }
        val stats = dao.mergeTag(sourceId, targetId) ?: return TagMergeResult.Failure
        return TagMergeResult.Success(
            sourceMediaCount = stats.sourceMediaCount,
            addedMediaCount = stats.addedMediaCount,
        )
    }

    /** 为多个媒体添加同一标签：媒体 id 去重、空集合早返回、重复关联由 IGNORE 忽略，返回新增关联数。 */
    suspend fun addTagToMedia(tagId: Long, mediaIds: Collection<Long>): Int {
        val uniqueIds = mediaIds.distinct()
        if (uniqueIds.isEmpty()) return 0
        val dao = requireTagDao()
        val refs = uniqueIds.map { mediaId -> MediaTagCrossRef(mediaId = mediaId, tagId = tagId) }
        return dao.insertCrossRefs(refs).count { rowId -> rowId != -1L }
    }

    /** 从多个媒体移除同一标签：媒体 id 去重、空集合早返回，返回移除的关联数。 */
    suspend fun removeTagFromMedia(tagId: Long, mediaIds: Collection<Long>): Int {
        val uniqueIds = mediaIds.distinct()
        if (uniqueIds.isEmpty()) return 0
        val dao = requireTagDao()
        return uniqueIds.chunked(TAG_QUERY_CHUNK_SIZE).sumOf { chunk ->
            dao.deleteCrossRefs(chunk, listOf(tagId))
        }
    }

    /** 覆盖设置多个媒体的标签集合：先清空这些媒体的关联，再批量写入新关联；空媒体集合早返回。 */
    suspend fun setTagsForMedia(mediaIds: Collection<Long>, tagIds: Collection<Long>) {
        val uniqueMediaIds = mediaIds.distinct()
        if (uniqueMediaIds.isEmpty()) return
        val uniqueTagIds = tagIds.distinct()
        val dao = requireTagDao()
        for (chunk in uniqueMediaIds.chunked(TAG_QUERY_CHUNK_SIZE)) {
            dao.deleteCrossRefsByMedia(chunk)
            if (uniqueTagIds.isEmpty()) continue
            val refs = chunk.flatMap { mediaId ->
                uniqueTagIds.map { tagId -> MediaTagCrossRef(mediaId = mediaId, tagId = tagId) }
            }
            for (refChunk in refs.chunked(TAG_INSERT_CHUNK_SIZE)) {
                dao.insertCrossRefs(refChunk)
            }
        }
    }

    private fun requireTagDao(): TagDao =
        tagDao ?: error("MediaRepository 未注入 TagDao")

    private fun TagNameError.toTagWriteResult(): TagWriteResult = when (this) {
        TagNameError.EMPTY -> TagWriteResult.EmptyName
        TagNameError.TOO_LONG -> TagWriteResult.TooLong
        TagNameError.INVALID_CHARACTER -> TagWriteResult.InvalidCharacter
    }
}
