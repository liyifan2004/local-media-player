/*
[INPUT]: 依赖 kotlinx.coroutines；依赖同包的 ImportedFolderDao、MediaItemDao、TagDao、TagEntity、MediaTagCrossRef、MediaItemEntity、ThumbnailStore、SubtitleAssociationStore、MediaAccessChecker、MissingMediaScanResult、MissingMediaAbortReason、scanMissingMediaItems；依赖 domain 的 PlannedImportFolder、ImportSummary、MediaType、MediaSearchPolicy、LibraryBackup、LibraryBackupEntry、MergeStats、TagSummary、TagPolicy、TagNameError
[OUTPUT]: 导出 MediaRemovalResult（含被移除实体快照 removedItems）、RemovedHistoryEntry（单条移除的播放历史快照：mediaId、title、previousLastPlayedAt）、PlaybackProgressResult（Success / DurationUnknown / NotFound / Failure）、TagWriteResult（成功返回标签实体，其余区分空名/超长/非法字符/重名/未找到）、TagMergeResult（成功含来源媒体数与新增归入数，其余区分同标签/来源缺失/目标缺失/失败）与 MediaRepository（文件夹与条目的观察、播放历史观察、收藏条目观察、标签摘要观察、全部媒体标签对观察、标签读写与合并、媒体标签批量关联/取消关联、按导入计划落库、兄弟条目查询、关键词搜索条目、进度保存、标记已看完与重置观看进度（仅写 positionMs）、单条与批量收藏标记更新、清空最近播放记录、单条移除播放历史记录与按快照恢复最近播放时间戳、删除文件夹、按 id 批量移除媒体条目并清理缓存与字幕关联、按实体快照恢复媒体条目、导出媒体库备份条目、按 URI 匹配导入媒体库备份、findMissingMediaIds 失效媒体扫描）
[POS]: data 层的唯一对外入口。ViewModel 只依赖它，不直接接触 DAO、Room 或 ContentResolver。失效媒体扫描在 IO 线程以固定并发 4 调用可选 MediaAccessChecker，未注入时返回 UNSUPPORTED，权限预检失败或无法判断比例过半时安全中止并清空候选；扫描结果只读不写库，移除仍经 removeMediaByIds。播放历史按 lastPlayedAt 大于 0 过滤并按最近播放倒序观察；搜索把查询词交由 MediaSearchPolicy 拆分词元并转义 LIKE 通配符，空白查询不访问数据库，多词查询对每个词元各发起一次本地查询（N ≤ MAX_QUERY_TOKENS=8）并按媒体 id 取交集、保持首个词元结果顺序；进度写入走应用级 externalScope，保证界面关闭后仍能落盘；DAO 侧对相同 positionMs 做条件跳过以减少无效写库；收藏标记更新按 id 写入 isFavorite，批量收藏去重后一次 UPDATE，空集合早返回；markAsWatched 按 id 查条目，时长非正返回 DurationUnknown，否则仅写 positionMs = durationMs；resetPlaybackProgress 按 id 查条目后写入 positionMs = 0 且 lastPlayedAt 置空（移出播放历史）；两者非法 id 或条目缺失返回 NotFound、更新行数非正返回 Failure，均不改 isFavorite；markAsWatched 不改 lastPlayedAt；标签名称写入前经 TagPolicy 规范化与校验，重名检查与唯一索引双保险，摘要观察经 TagPolicy.sortSummaries 排序，全部媒体标签对观察未注入 TagDao 时返回空流；getTagIdsForMedia 空集合早返回不访问数据库，否则为每个媒体返回关联 tagId 集合；addTagToMedia/removeTagFromMedia 对媒体 id 去重并空集合早返回，关联插入使用 IGNORE；setTagsForMedia 先清空这些媒体的关联再批量插入新关联；合并标签先经 TagPolicy.validateMerge 校验同 id 与来源/目标存在性，再调用 TagDao.mergeTag 单事务复制关联去重并删除来源标签，并发消失返回 Failure；删除媒体与删除标签的关联由外键级联清理；批量移除按 id 去重后先查询完整实体再删除 media_items 记录，只清理对应缩略图缓存与外挂字幕关联，不删除设备原始文件，空集合早返回，结果携带实际删除对应的实体快照；恢复按快照原 id REPLACE 写回完整实体（保留文件夹、路径、进度与收藏字段），空列表早返回，缩略图缓存不恢复（按需重建），已清除的外挂字幕关联不恢复；清空最近播放只清 lastPlayedAt，保留 positionMs 观看进度；removeHistoryEntry 按 id 查询条目，仅当 lastPlayedAt 为正时置空并返回带标题与原时间戳的快照，条目缺失或非历史条目返回 null，不改动 positionMs 与 isFavorite；restoreHistoryEntry 仅当快照时间戳为正时写回 lastPlayedAt，返回是否命中现存条目；导出备份包含 positionMs 大于 0、已收藏或至少有一个合法标签的条目并按 uri 排序，标签名经 TagDao.getAllMediaTagNames 关联查询与 LibraryBackup.sanitizeTags 规范化，不含文件名与路径；导入备份由 LibraryBackup.mergeIntoExisting 按 uri 匹配现有条目、跳过未知 URI，逐条写回进度、最近播放时间与收藏标记，并将匹配条目的标签名批量查找或新建标签（IGNORE 处理唯一名冲突并回查 id）、IGNORE 写入媒体关联（仅新增不删除），空集合早返回，标签阶段失败按块计入 MergeStats.tagFailures 不中断进度写回。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.data

import com.liyifan.oneframe.domain.ImportSummary
import com.liyifan.oneframe.domain.LibraryBackup
import com.liyifan.oneframe.domain.LibraryBackupEntry
import com.liyifan.oneframe.domain.MediaSearchPolicy
import com.liyifan.oneframe.domain.MediaTagPair
import com.liyifan.oneframe.domain.MediaType
import android.database.sqlite.SQLiteConstraintException
import com.liyifan.oneframe.domain.MergeStats
import com.liyifan.oneframe.domain.PlannedImportFolder
import com.liyifan.oneframe.domain.TagMergeError
import com.liyifan.oneframe.domain.TagNameError
import com.liyifan.oneframe.domain.TagPolicy
import com.liyifan.oneframe.domain.TagSummary
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** 批量移除结果：requestedCount 为去重后的请求数，removedCount 为实际删除数，removedItems 为被移除条目的完整快照。 */
data class MediaRemovalResult(
    val requestedCount: Int,
    val removedCount: Int,
    val removedItems: List<MediaItemEntity> = emptyList(),
) {
    val missingCount: Int
        get() = (requestedCount - removedCount).coerceAtLeast(0)
}

/** 单条播放历史移除快照：记录被清空条目的 id、标题与原 lastPlayedAt，供撤销写回。 */
data class RemovedHistoryEntry(
    val mediaId: Long,
    val title: String,
    val previousLastPlayedAt: Long,
)

/** 播放进度快捷操作结果：成功、时长未知无法标记、条目不存在或写库失败。 */
sealed interface PlaybackProgressResult {
    data object Success : PlaybackProgressResult

    data object DurationUnknown : PlaybackProgressResult

    data object NotFound : PlaybackProgressResult

    data object Failure : PlaybackProgressResult
}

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

/** 导入标签阶段的统计：tagsAdded 为新增媒体-标签关联数，tagFailures 为未恢复的标签关联数。 */
private data class BackupTagStats(
    val tagsAdded: Int,
    val tagFailures: Int,
)

class MediaRepository(
    private val folderDao: ImportedFolderDao,
    private val mediaItemDao: MediaItemDao,
    private val externalScope: CoroutineScope,
    private val thumbnailStore: ThumbnailStore? = null,
    private val subtitleAssociationStore: SubtitleAssociationStore? = null,
    private val tagDao: TagDao? = null,
    private val mediaAccessChecker: MediaAccessChecker? = null,
) {
    /**
     * 扫描媒体库中无法访问的条目，只读不写库。
     * 未注入检查器返回 UNSUPPORTED；权限预检失败返回 PERMISSION_DENIED 且不检查任何条目；
     * 逐条检查时 MISSING 进入 missingIds、UNKNOWN 只计数，无法判断比例过半时清空候选并返回 UNKNOWN_RATIO_TOO_HIGH。
     */
    suspend fun findMissingMediaIds(): MissingMediaScanResult = withContext(Dispatchers.IO) {
        val checker = mediaAccessChecker
            ?: return@withContext MissingMediaScanResult(
                abortReason = MissingMediaAbortReason.UNSUPPORTED,
            )
        val items = mediaItemDao.getAll()
        if (items.isEmpty()) {
            return@withContext MissingMediaScanResult()
        }
        if (!checker.hasRequiredAccess()) {
            return@withContext MissingMediaScanResult(
                totalCount = items.size,
                abortReason = MissingMediaAbortReason.PERMISSION_DENIED,
            )
        }
        scanMissingMediaItems(items = items, checker = checker)
    }

    fun observeFolders(): Flow<List<ImportedFolderEntity>> = folderDao.observeAll()

    fun observeAllItems(): Flow<List<MediaItemEntity>> = mediaItemDao.observeAll()

    fun observeHistory(): Flow<List<MediaItemEntity>> = mediaItemDao.observeHistory()

    fun observeFolderById(folderId: Long): Flow<ImportedFolderEntity?> = folderDao.observeById(folderId)

    fun observeItemsByFolder(folderId: Long): Flow<List<MediaItemEntity>> =
        mediaItemDao.observeByFolder(folderId)

    fun observeFavorites(): Flow<List<MediaItemEntity>> = mediaItemDao.observeFavorites()

    /** 观察全部标签摘要并按名称自然序排序；未注入标签 DAO 时返回空列表流。 */
    fun observeTagSummaries(): Flow<List<TagSummary>> =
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

    suspend fun getFolderById(folderId: Long): ImportedFolderEntity? = folderDao.getById(folderId)

    suspend fun getItemById(mediaId: Long): MediaItemEntity? = mediaItemDao.getById(mediaId)

    /**
     * 多词 AND 搜索：标题或文件名需同时包含全部词元（顺序与位置不限，不区分大小写）。
     * 空白查询直接返回空列表，不访问数据库；单词查询走单次 searchByPattern。
     * 多词查询会发起 N 次轻量本地查询（N ≤ MediaSearchPolicy.MAX_QUERY_TOKENS = 8），
     * 按媒体 id 对所有词元结果取交集，保持首个词元结果的原始顺序（DAO 按 addedAt 倒序）。
     */
    suspend fun searchItems(query: String): List<MediaItemEntity> {
        val tokens = MediaSearchPolicy.tokenizeQuery(query)
        if (tokens.isEmpty()) return emptyList()
        val firstPattern = MediaSearchPolicy.buildLikePattern(tokens.first()) ?: return emptyList()
        val firstResults = mediaItemDao.searchByPattern(firstPattern)
        if (tokens.size == 1 || firstResults.isEmpty()) return firstResults
        val matchedIds = firstResults.mapTo(HashSet()) { it.id }
        for (token in tokens.drop(1)) {
            val pattern = MediaSearchPolicy.buildLikePattern(token) ?: continue
            val tokenIds = mediaItemDao.searchByPattern(pattern).mapTo(HashSet()) { it.id }
            matchedIds.retainAll(tokenIds)
            if (matchedIds.isEmpty()) return emptyList()
        }
        return firstResults.filter { it.id in matchedIds }
    }

    suspend fun getSiblings(item: MediaItemEntity): List<MediaItemEntity> =
        mediaItemDao.getSiblings(
            folderId = item.folderId,
            parentPath = item.parentPath,
            mediaType = item.mediaType,
        )

    suspend fun importFolders(
        plans: List<PlannedImportFolder>,
        nowMs: Long = System.currentTimeMillis(),
    ): ImportSummary {
        var foldersImported = 0
        var foldersReused = 0
        var filesImported = 0
        var filesSkipped = 0
        for (plan in plans) {
            if (plan.items.isEmpty()) continue
            val insertedFolderId = folderDao.insert(
                ImportedFolderEntity(
                    name = plan.name,
                    sourcePath = plan.sourcePath,
                    importedAt = nowMs,
                ),
            )
            val folderId = if (insertedFolderId != -1L) {
                foldersImported++
                insertedFolderId
            } else {
                val existing = folderDao.getBySourcePath(plan.sourcePath) ?: continue
                foldersReused++
                existing.id
            }
            val entities = plan.items.map { item ->
                MediaItemEntity(
                    folderId = folderId,
                    uri = item.candidate.uri,
                    title = item.candidate.title,
                    fileName = item.fileName,
                    mediaType = item.candidate.mediaType,
                    durationMs = item.candidate.durationMs,
                    sizeBytes = item.candidate.sizeBytes,
                    relativePath = item.relativePath,
                    parentPath = item.parentPath,
                    addedAt = nowMs,
                )
            }
            val rowIds = mediaItemDao.insertAll(entities)
            val importedCount = rowIds.count { it != -1L }
            filesImported += importedCount
            filesSkipped += entities.size - importedCount
        }
        return ImportSummary(
            foldersImported = foldersImported,
            foldersReused = foldersReused,
            filesImported = filesImported,
            filesSkipped = filesSkipped,
        )
    }

    /** 立即写入进度，调用方挂起等待结果。 */
    suspend fun saveProgress(id: Long, positionMs: Long, nowMs: Long = System.currentTimeMillis()) {
        mediaItemDao.updateProgress(id = id, positionMs = positionMs, playedAt = nowMs)
    }

    /** 在应用级作用域写入进度，界面销毁时也能安全调用。 */
    fun saveProgressInBackground(id: Long, positionMs: Long) {
        externalScope.launch {
            mediaItemDao.updateProgress(
                id = id,
                positionMs = positionMs,
                playedAt = System.currentTimeMillis(),
            )
        }
    }

    /**
     * 标记为已看完：按 id 查条目，时长未知返回 DurationUnknown；
     * 仅写入 positionMs = durationMs，保持 lastPlayedAt 与 isFavorite 不变。
     */
    suspend fun markAsWatched(mediaId: Long): PlaybackProgressResult {
        if (mediaId <= 0L) return PlaybackProgressResult.NotFound
        val item = mediaItemDao.getById(mediaId) ?: return PlaybackProgressResult.NotFound
        if (item.durationMs <= 0L) return PlaybackProgressResult.DurationUnknown
        return writePosition(mediaId, item.durationMs)
    }

    /**
     * 重置观看进度：按 id 查条目后写入 positionMs = 0 且 lastPlayedAt 置空，
     * 不改变 isFavorite；条目移出播放历史并在媒体库中恢复为未观看。
     */
    suspend fun resetPlaybackProgress(mediaId: Long): PlaybackProgressResult {
        if (mediaId <= 0L) return PlaybackProgressResult.NotFound
        mediaItemDao.getById(mediaId) ?: return PlaybackProgressResult.NotFound
        return if (mediaItemDao.resetPlaybackProgress(mediaId) > 0) {
            PlaybackProgressResult.Success
        } else {
            PlaybackProgressResult.Failure
        }
    }

    private suspend fun writePosition(mediaId: Long, positionMs: Long): PlaybackProgressResult =
        if (mediaItemDao.updatePosition(id = mediaId, positionMs = positionMs) > 0) {
            PlaybackProgressResult.Success
        } else {
            PlaybackProgressResult.Failure
        }

    suspend fun setFavorite(id: Long, favorite: Boolean) {
        mediaItemDao.setFavorite(id = id, favorite = favorite)
    }

    /** 批量更新收藏标记；空集合直接返回，不访问数据库。 */
    suspend fun setFavoriteBatch(ids: Collection<Long>, favorite: Boolean) {
        if (ids.isEmpty()) return
        mediaItemDao.setFavoriteBatch(ids = ids.distinct(), favorite = favorite)
    }

    /** 清空最近播放记录：只把 lastPlayedAt 置空，观看进度 positionMs 保持不变。 */
    suspend fun clearRecentlyPlayed() {
        mediaItemDao.clearRecentPlayed()
    }

    /**
     * 从播放历史移除单条记录：只把 lastPlayedAt 置空，保留观看进度与收藏标记。
     * 条目不存在或 lastPlayedAt 非正时返回 null；成功返回被移除条目的快照供撤销。
     */
    suspend fun removeHistoryEntry(mediaId: Long): RemovedHistoryEntry? {
        val item = mediaItemDao.getById(mediaId) ?: return null
        val playedAt = item.lastPlayedAt
        if (playedAt == null || playedAt <= 0L) return null
        val cleared = mediaItemDao.clearLastPlayedAt(mediaId)
        if (cleared <= 0) return null
        return RemovedHistoryEntry(
            mediaId = item.id,
            title = item.title,
            previousLastPlayedAt = playedAt,
        )
    }

    /** 撤销单条历史移除：按快照写回 lastPlayedAt；时间戳非正或条目已不存在时返回 false。 */
    suspend fun restoreHistoryEntry(entry: RemovedHistoryEntry): Boolean {
        if (entry.previousLastPlayedAt <= 0L) return false
        return mediaItemDao.restoreLastPlayedAt(
            id = entry.mediaId,
            lastPlayedAt = entry.previousLastPlayedAt,
        ) > 0
    }

    suspend fun deleteFolder(folderId: Long) {
        folderDao.deleteFolderWithItems(folderId)
    }

    /**
     * 按 id 批量从媒体库移除条目，不触碰设备原始文件。
     * 空列表直接返回且不访问数据库；删除后按被移除条目的 uri 清理缩略图缓存与外挂字幕关联。
     */
    suspend fun removeMediaByIds(ids: Collection<Long>): MediaRemovalResult {
        val uniqueIds = ids.distinct()
        if (uniqueIds.isEmpty()) {
            return MediaRemovalResult(requestedCount = 0, removedCount = 0)
        }
        val items = mediaItemDao.getByIds(uniqueIds)
        if (items.isEmpty()) {
            return MediaRemovalResult(requestedCount = uniqueIds.size, removedCount = 0)
        }
        val removedCount = mediaItemDao.deleteByIds(items.map { it.id })
        val removedUris = items.map { it.uri }.distinct()
        thumbnailStore?.remove(removedUris)
        subtitleAssociationStore?.removeAll(removedUris)
        return MediaRemovalResult(
            requestedCount = uniqueIds.size,
            removedCount = removedCount,
            removedItems = if (removedCount > 0) items else emptyList(),
        )
    }

    /**
     * 按移除快照恢复媒体库记录，保留原 id、folderId、进度与收藏字段。
     * 空列表直接返回且不访问数据库；缩略图缓存按需重建，已清除的外挂字幕关联不恢复；写库异常向上抛出。
     */
    suspend fun restoreMediaItems(items: List<MediaItemEntity>) {
        if (items.isEmpty()) return
        mediaItemDao.restoreAll(items)
    }

    /** 导出有播放进度、收藏标记或标签的条目，按 uri 排序；不包含文件名与路径。 */
    suspend fun exportLibraryBackupEntries(): List<LibraryBackupEntry> {
        val entities = mediaItemDao.getAll()
        if (entities.isEmpty()) return emptyList()
        val tagNamesByMediaId = loadTagNamesByMediaId()
        return entities.asSequence()
            .map { entity ->
                LibraryBackup.sanitizeEntry(
                    LibraryBackupEntry(
                        uri = entity.uri,
                        positionMs = entity.positionMs,
                        lastPlayedAt = entity.lastPlayedAt,
                        isFavorite = entity.isFavorite,
                        tags = LibraryBackup.sanitizeTags(tagNamesByMediaId[entity.id].orEmpty()),
                    ),
                )
            }
            .filter(LibraryBackup::shouldExport)
            .sortedBy { entry -> entry.uri }
            .toList()
    }

    private suspend fun loadTagNamesByMediaId(): Map<Long, List<String>> {
        val dao = tagDao ?: return emptyMap()
        val result = HashMap<Long, MutableList<String>>()
        for (row in dao.getAllMediaTagNames()) {
            result.getOrPut(row.mediaId) { ArrayList() } += row.name
        }
        return result
    }

    private companion object {
        /** 单条 SQL 的 IN 绑定参数上限留出余量（SQLite 默认 999）。 */
        const val TAG_QUERY_CHUNK_SIZE = 900

        /** 单次批量关联插入的分块大小，控制内存峰值。 */
        const val TAG_INSERT_CHUNK_SIZE = 500
    }

    private fun requireTagDao(): TagDao =
        tagDao ?: error("MediaRepository 未注入 TagDao")

    private fun TagNameError.toTagWriteResult(): TagWriteResult = when (this) {
        TagNameError.EMPTY -> TagWriteResult.EmptyName
        TagNameError.TOO_LONG -> TagWriteResult.TooLong
        TagNameError.INVALID_CHARACTER -> TagWriteResult.InvalidCharacter
    }

    /**
     * 按 uri 匹配现有媒体库条目并写回进度、最近播放时间与收藏，同时恢复/合并标签：
     * 仅新增备份中的标签关联，缺失标签经 TagPolicy 规范化后批量创建并复用同名标签，不删除现有标签。
     * 未知 uri 跳过并计入 skipped；标签阶段按块容错，失败数计入 MergeStats.tagFailures。
     */
    suspend fun importLibraryBackup(entries: List<LibraryBackupEntry>): MergeStats {
        if (entries.isEmpty()) return MergeStats(updated = 0, skipped = 0)
        val mediaIdByUri = mediaItemDao.getAll().associate { entity -> entity.uri to entity.id }
        val plan = LibraryBackup.mergeIntoExisting(entries, mediaIdByUri.keys)
        for (entry in plan.entries) {
            mediaItemDao.applyBackupEntry(
                uri = entry.uri,
                positionMs = entry.positionMs,
                playedAt = entry.lastPlayedAt,
                isFavorite = entry.isFavorite,
            )
        }
        val tagStats = restoreBackupTags(plan.entries, mediaIdByUri)
        return plan.stats.copy(
            tagsAdded = tagStats.tagsAdded,
            tagFailures = tagStats.tagFailures,
        )
    }

    private suspend fun restoreBackupTags(
        entries: List<LibraryBackupEntry>,
        mediaIdByUri: Map<String, Long>,
    ): BackupTagStats {
        val tagsByMediaId = LinkedHashMap<Long, Set<String>>()
        for (entry in entries) {
            if (entry.tags.isEmpty()) continue
            val mediaId = mediaIdByUri[entry.uri] ?: continue
            tagsByMediaId[mediaId] = tagsByMediaId[mediaId].orEmpty() + entry.tags
        }
        if (tagsByMediaId.isEmpty()) return BackupTagStats(tagsAdded = 0, tagFailures = 0)
        val plannedAssociations = tagsByMediaId.values.sumOf { tags -> tags.size }
        val dao = tagDao ?: return BackupTagStats(tagsAdded = 0, tagFailures = plannedAssociations)
        val names = LinkedHashSet<String>().apply {
            tagsByMediaId.values.forEach { tags -> addAll(tags) }
        }.toList()
        val tagIdByName = try {
            resolveBackupTagIds(dao, names)
        } catch (error: Exception) {
            if (error is CancellationException) throw error
            return BackupTagStats(tagsAdded = 0, tagFailures = plannedAssociations)
        }
        val refs = ArrayList<MediaTagCrossRef>(plannedAssociations)
        var failed = 0
        for ((mediaId, tags) in tagsByMediaId) {
            for (name in tags) {
                val tagId = tagIdByName[name]
                if (tagId == null) {
                    failed++
                } else {
                    refs += MediaTagCrossRef(mediaId = mediaId, tagId = tagId)
                }
            }
        }
        var added = 0
        for (chunk in refs.chunked(TAG_INSERT_CHUNK_SIZE)) {
            try {
                added += dao.insertCrossRefs(chunk).count { rowId -> rowId != -1L }
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                failed += chunk.size
            }
        }
        return BackupTagStats(tagsAdded = added, tagFailures = failed)
    }

    /** 批量按名查询标签，缺失名称经 IGNORE 批量新建后回查 id；单块异常不中断其余块。 */
    private suspend fun resolveBackupTagIds(dao: TagDao, names: List<String>): Map<String, Long> {
        val resolved = HashMap<String, Long>()
        for (chunk in names.chunked(TAG_QUERY_CHUNK_SIZE)) {
            for (tag in dao.getByNames(chunk)) resolved[tag.name] = tag.id
        }
        val missing = names.filter { name -> name !in resolved }
        if (missing.isEmpty()) return resolved
        val createdAt = System.currentTimeMillis()
        for (chunk in missing.chunked(TAG_INSERT_CHUNK_SIZE)) {
            try {
                dao.insertTags(chunk.map { name -> TagEntity(name = name, createdAt = createdAt) })
            } catch (error: Exception) {
                if (error is CancellationException) throw error
            }
            val unresolved = chunk.filter { name -> name !in resolved }
            if (unresolved.isEmpty()) continue
            try {
                for (tag in dao.getByNames(unresolved)) resolved[tag.name] = tag.id
            } catch (error: Exception) {
                if (error is CancellationException) throw error
            }
        }
        return resolved
    }
}
