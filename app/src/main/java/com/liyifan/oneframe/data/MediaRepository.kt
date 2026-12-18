/*
[INPUT]: 依赖 kotlinx.coroutines；依赖 util.AppLog；依赖同包的 ImportedFolderDao、MediaItemDao、TagDao、MediaTagRepository、MediaBackupRepository、ImportedFolderEntity、MediaItemEntity、ThumbnailStore、SubtitleAssociationAccess、SubtitleAssociationStore、LyricsAssociationAccess、LyricsAssociationStore、MediaAccessChecker、MissingMediaScanResult、MissingMediaAbortReason、scanMissingMediaItems、ImportTaskState、ImportTaskTracker、ImportTaskRunner；依赖 domain 的 PlannedImportFolder、ImportSummary、MediaType、MediaSearchPolicy、FolderAliasPolicy、MediaTitlePolicy、MediaTitleError、SubtitleAssociation、FolderInput、FolderTotalsInput、LibraryTotalsInput、LibraryStats、LibraryStatsPolicy
[OUTPUT]: 导出 MediaRemovalResult（含被移除实体快照 removedItems）、MediaAssociationSnapshot（按媒体 URI 索引的外挂字幕与歌词关联快照及 limitedTo 过滤）、RemovedHistoryEntry（单条移除的播放历史快照：mediaId、title、previousLastPlayedAt）、RemovedFolderSnapshot（移除文件夹前的目录实体、条目、标签关联与外挂关联快照）、PlaybackProgressResult（Success / DurationUnknown / NotFound / Failure）、MediaTitleRenameResult（Success / Invalid(error) / NotFound / Failure）、FolderOrganizationFailure（NOT_FOUND / TARGET_UNAVAILABLE / DATABASE_ERROR）与 MediaRepository（持有 tags: MediaTagRepository 提供标签读写与合并、backup: MediaBackupRepository 提供媒体库备份导出与导入；负责文件夹与条目的观察、播放历史观察（observeRecentHistory 有界 Flow、getRecentHistory 有界前 N 条快照与 getHistoryIncludingHidden 含隐藏条目的完整历史快照）、收藏条目观察、媒体库统计观察（observeLibraryStats 经 flowOn(Dispatchers.Default) 在后台聚合组装）、按导入计划落库（importFolders 整批单事务原子落库，startImportFolders 在应用级 externalScope 后台执行并暴露 importTaskState / consumeImportTaskState 终态供页面跨生命周期读取）、兄弟条目查询、按 id 列表批量查询（getItemsByIds 分块保序）、关键词搜索条目（优先 media_items_fts MATCH 单次取 id 后取实体，FTS 不适用或抛错时回退 LIKE 多词交集）、进度保存、标记已看完与重置观看进度（仅写 positionMs）、单条与批量收藏标记更新（按 400 分块）、单条与批量隐藏标记更新（分块汇总受影响行数）、清空最近播放记录（配合含隐藏条目的历史快照支持完整撤销）、单条移除播放历史记录与按快照恢复最近播放时间戳、删除文件夹并返回撤销快照（deleteFolder）、按快照事务恢复已移除文件夹（restoreRemovedFolder，恢复目录、条目、标签关联与外挂关联，失败记录 AppLog 返回 false）、重命名文件夹显示名、重命名媒体显示标题（仅写 title）、移除前快照与撤销时恢复外挂字幕/歌词关联（失败记录 AppLog 不抛异常）、按 id 批量移除媒体条目（分块查询与删除并汇总删除数）并清理缓存、字幕与歌词关联、按实体快照恢复媒体条目、findMissingMediaIds 失效媒体扫描；导入恢复、标签快照、后台进度、批量写库与文件夹整理异常记录 AppLog 后安全降级）
[POS]: data 层的媒体库主入口。Room DAO、ThumbnailStore、SubtitleAssociationStore、LyricsAssociationStore、MediaAccessChecker 与导入任务协作，对 UI 暴露 Flow 观察与挂起写操作；observeLibraryStats 的聚合计算经 flowOn(Dispatchers.Default) 在后台执行，不占用主线程；不删除设备原始文件。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.data

import com.liyifan.oneframe.domain.FolderAliasPolicy
import com.liyifan.oneframe.domain.ImportSummary
import com.liyifan.oneframe.domain.FolderInput
import com.liyifan.oneframe.domain.FolderTotalsInput
import com.liyifan.oneframe.domain.ImportedFolderOrganizationPolicy
import com.liyifan.oneframe.domain.LibraryStats
import com.liyifan.oneframe.domain.LibraryStatsPolicy
import com.liyifan.oneframe.domain.LibraryTotalsInput
import com.liyifan.oneframe.domain.MediaFolderTree
import com.liyifan.oneframe.domain.TagPolicy
import com.liyifan.oneframe.domain.MediaSearchPolicy
import com.liyifan.oneframe.domain.MediaTitleError
import com.liyifan.oneframe.domain.MediaTitlePolicy
import com.liyifan.oneframe.domain.MediaType
import com.liyifan.oneframe.domain.PlannedImportFolder
import com.liyifan.oneframe.domain.SubtitleAssociation
import com.liyifan.oneframe.util.AppLog
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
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

/** 移除前捕获的外挂字幕与歌词关联快照；按媒体 URI 索引，供撤销时写回。 */
data class MediaAssociationSnapshot(
    val subtitlesByUri: Map<String, SubtitleAssociation> = emptyMap(),
    val lyricsByUri: Map<String, String> = emptyMap(),
) {
    val isEmpty: Boolean
        get() = subtitlesByUri.isEmpty() && lyricsByUri.isEmpty()

    /** 仅保留属于给定媒体 URI 集合的关联，避免撤销时写回不属于被移除条目的记录。 */
    fun limitedTo(mediaUris: Collection<String>): MediaAssociationSnapshot {
        if (isEmpty || mediaUris.isEmpty()) return MediaAssociationSnapshot()
        val allowed = mediaUris.toSet()
        return MediaAssociationSnapshot(
            subtitlesByUri = subtitlesByUri.filterKeys { uri -> uri in allowed },
            lyricsByUri = lyricsByUri.filterKeys { uri -> uri in allowed },
        )
    }
}

/** 单条播放历史移除快照：记录被清空条目的 id、标题与原 lastPlayedAt，供撤销写回。 */
data class RemovedHistoryEntry(
    val mediaId: Long,
    val title: String,
    val previousLastPlayedAt: Long,
)

/** 移除文件夹前的完整撤销快照：目录实体、其下媒体条目（含进度/收藏/隐藏）、标签关联与外挂字幕/歌词关联。 */
data class RemovedFolderSnapshot(
    val folder: ImportedFolderEntity,
    val items: List<MediaItemEntity>,
    val tagIdsByMedia: Map<Long, Set<Long>> = emptyMap(),
    val associations: MediaAssociationSnapshot = MediaAssociationSnapshot(),
)

/** 播放进度快捷操作结果：成功、时长未知无法标记、条目不存在或写库失败。 */
sealed interface PlaybackProgressResult {
    data object Success : PlaybackProgressResult

    data object DurationUnknown : PlaybackProgressResult

    data object NotFound : PlaybackProgressResult

    data object Failure : PlaybackProgressResult
}

/** 媒体显示标题更新结果：成功、标题校验失败、条目不存在或写库失败。 */
sealed interface MediaTitleRenameResult {
    data object Success : MediaTitleRenameResult

    data class Invalid(val error: MediaTitleError) : MediaTitleRenameResult

    data object NotFound : MediaTitleRenameResult

    data object Failure : MediaTitleRenameResult
}

/** 文件夹整理失败的稳定原因，供调用方映射提示与日志而不只看到布尔失败。 */
enum class FolderOrganizationFailure {
    /** 目标文件夹不存在（例如拆分时文件夹已被移除）。 */
    NOT_FOUND,

    /** 创建/复用父级或子级文件夹记录失败。 */
    TARGET_UNAVAILABLE,

    /** 数据库事务或迁移过程抛出异常（原始异常已记录 AppLog）。 */
    DATABASE_ERROR,
}

/** 文件夹合并/拆分结果：变更的文件夹数、移动的媒体数、目标显示名与可选失败原因。 */
data class FolderOrganizationResult(
    val foldersChanged: Int = 0,
    val itemsMoved: Int = 0,
    val targetName: String? = null,
    val success: Boolean = true,
    val failureReason: FolderOrganizationFailure? = null,
)

class MediaRepository(
    private val folderDao: ImportedFolderDao,
    private val mediaItemDao: MediaItemDao,
    private val externalScope: CoroutineScope,
    private val thumbnailStore: ThumbnailStore? = null,
    private val subtitleAssociationStore: SubtitleAssociationAccess? = null,
    private val lyricsAssociationStore: LyricsAssociationAccess? = null,
    private val tagDao: TagDao? = null,
    private val mediaAccessChecker: MediaAccessChecker? = null,
    private val resumeStateDao: MediaResumeStateDao? = null,
    private val associationDispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    /** 标签读写边界：摘要与关联对观察、标签校验与合并、媒体批量关联。 */
    val tags: MediaTagRepository = MediaTagRepository(tagDao)

    /** 媒体库备份边界：导出备份条目与按 uri 导入恢复进度、收藏与标签。 */
    val backup: MediaBackupRepository = MediaBackupRepository(mediaItemDao, tagDao)

    private val importTaskTracker = ImportTaskTracker()

    private val importTaskRunner = ImportTaskRunner(
        scope = externalScope,
        tracker = importTaskTracker,
        execute = { plans -> importFolders(plans) },
    )

    /** 后台导入任务状态：进行中、成功汇总与来源路径或失败详情；终态保留到页面消费。 */
    val importTaskState: StateFlow<ImportTaskState> = importTaskRunner.state

    /**
     * 在应用级作用域启动批量导入，离开页面后仍继续执行；重复提交或空计划返回 false。
     * 完成或失败写入 importTaskState，导入页观察状态并在重新进入时消费终态。
     */
    fun startImportFolders(plans: List<PlannedImportFolder>): Boolean =
        importTaskRunner.start(plans)

    /** 仅当状态仍等于 expected 时把终态清回 Idle，返回是否消费成功。 */
    fun consumeImportTaskState(expected: ImportTaskState): Boolean =
        importTaskRunner.consume(expected)

    /**
     * 扫描媒体库中无法访问的条目（含隐藏媒体），只读不写库。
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

    /** 最近播放历史的有界 Flow（默认前 20 条，上限 50 条），供动态快捷方式在 SQL 层限定行数。 */
    fun observeRecentHistory(limit: Int = DEFAULT_RECENT_HISTORY_LIMIT): Flow<List<MediaItemEntity>> =
        mediaItemDao.observeRecentHistory(limit.coerceIn(1, MAX_RECENT_HISTORY_LIMIT))

    /**
     * 最近播放历史的有界快照（默认前 20 条，上限 50 条），供桌面挂件与快捷方式只取所需条目，
     * 避免把整张播放历史表反序列化到内存。
     */
    suspend fun getRecentHistory(limit: Int = DEFAULT_RECENT_HISTORY_LIMIT): List<MediaItemEntity> =
        mediaItemDao.getRecentHistory(limit.coerceIn(1, MAX_RECENT_HISTORY_LIMIT))

    /** 播放历史完整快照（含隐藏条目），供清空最近播放前快照以完整撤销隐藏条目的播放时间戳。 */
    suspend fun getHistoryIncludingHidden(): List<MediaItemEntity> =
        mediaItemDao.getHistoryIncludingHidden()

    fun observeFolderById(folderId: Long): Flow<ImportedFolderEntity?> = folderDao.observeById(folderId)

    fun observeItemsByFolder(folderId: Long): Flow<List<MediaItemEntity>> =
        mediaItemDao.observeByFolder(folderId)

    fun observeFavorites(): Flow<List<MediaItemEntity>> = mediaItemDao.observeFavorites()

    /** 观察全部已隐藏条目，供隐藏管理页恢复显示。 */
    fun observeHiddenItems(): Flow<List<MediaItemEntity>> = mediaItemDao.observeHidden()

    /** 隐藏媒体数量，仅 SELECT COUNT(*)，供设置页入口计数。 */
    fun observeHiddenCount(): Flow<Int> = mediaItemDao.observeHiddenCount()

    /**
     * 轻量媒体库统计：SQL 只返回 COUNT/SUM 聚合与按文件夹分组计数，避免把整表实体读入 UI 内存；
     * 组装与排序复用 LibraryStatsPolicy.computeAggregated，并经 flowOn(Dispatchers.Default) 移出主线程。
     */
    fun observeLibraryStats(): Flow<LibraryStats> = combine(
        folderDao.observeAll(),
        mediaItemDao.observeVisibleTotals(),
        mediaItemDao.observeVisibleFolderSummaries(),
    ) { folders, totals, summaries ->
        LibraryStatsPolicy.computeAggregated(
            folders = folders.map { FolderInput(id = it.id, name = it.name) },
            totals = LibraryTotalsInput(
                totalCount = totals.totalCount,
                videoCount = totals.videoCount,
                audioCount = totals.audioCount,
                totalSizeBytes = totals.totalSizeBytes,
            ),
            folderSummaries = summaries.map {
                FolderTotalsInput(
                    folderId = it.folderId,
                    itemCount = it.itemCount,
                    totalSizeBytes = it.totalSizeBytes,
                )
            },
        )
    }.flowOn(Dispatchers.Default)

    suspend fun getFolderById(folderId: Long): ImportedFolderEntity? = folderDao.getById(folderId)

    suspend fun getItemById(mediaId: Long): MediaItemEntity? = mediaItemDao.getById(mediaId)

    /**
     * 按 id 列表批量查询媒体条目，分块查询以避免 SQLite 变量上限；
     * 返回顺序与入参一致，缺失 id 跳过，重复 id 不重复返回。
     */
    suspend fun getItemsByIds(ids: List<Long>): List<MediaItemEntity> {
        if (ids.isEmpty()) return emptyList()
        val uniqueIds = ids.distinct()
        val byId = LinkedHashMap<Long, MediaItemEntity>(uniqueIds.size)
        for (chunk in uniqueIds.chunked(ITEM_QUERY_CHUNK_SIZE)) {
            mediaItemDao.getByIds(chunk).forEach { item -> byId[item.id] = item }
        }
        val seen = HashSet<Long>(uniqueIds.size)
        return buildList(uniqueIds.size) {
            for (id in ids) {
                if (!seen.add(id)) continue
                byId[id]?.let { add(it) }
            }
        }
    }

    /**
     * 多词 AND 搜索：标题或文件名需同时包含全部词元（顺序与位置不限，不区分大小写）。
     * 空白查询直接返回空列表，不访问数据库。
     * 查询词元适合 FTS 时（见 MediaSearchPolicy.buildFtsMatchExpression）优先单次 MATCH 查询 id 列表，
     * 再按 id 取回实体、按原 SQL 排序返回，并用 matchesQuery 过滤 FTS 命中以避免超出子串匹配语义；
     * 查询词为空、仅特殊字符、长度小于 2、含非 ASCII 词元、迁移未完成（FTS 表不可用）或 MATCH 抛错时，
     * 回退逐词 LIKE 搜索：首个词元读取实体，后续词元只投影 id（searchIdsByPattern）取交集，
     * 保持首个词元结果的原始顺序（DAO 按 addedAt 倒序），最多 N ≤ 8 次串行查询。
     */
    suspend fun searchItems(query: String): List<MediaItemEntity> {
        val tokens = MediaSearchPolicy.tokenizeQuery(query)
        if (tokens.isEmpty()) return emptyList()
        val matchExpression = MediaSearchPolicy.buildFtsMatchExpression(query)
        if (matchExpression != null) {
            val ftsIds = searchIdsByFtsOrNull(matchExpression)
            if (ftsIds != null) {
                if (ftsIds.isNotEmpty()) {
                    return getItemsByIds(ftsIds).filter { item ->
                        MediaSearchPolicy.matchesQuery(item.title, item.fileName, query)
                    }
                }
                // FTS 只做词首前缀匹配；零命中时回退 LIKE，保留既有非词首子串语义（如 lpha 命中 Alpha）。
                return searchItemsByLike(tokens)
            }
        }
        return searchItemsByLike(tokens)
    }

    private suspend fun searchIdsByFtsOrNull(matchExpression: String): List<Long>? =
        try {
            mediaItemDao.searchIdsByFts(matchExpression)
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            AppLog.w(TAG, "FTS 搜索不可用，回退 LIKE 搜索", error)
            null
        }

    private suspend fun searchItemsByLike(tokens: List<String>): List<MediaItemEntity> {
        val firstPattern = MediaSearchPolicy.buildLikePattern(tokens.first()) ?: return emptyList()
        val firstResults = mediaItemDao.searchByPattern(firstPattern)
        if (tokens.size == 1 || firstResults.isEmpty()) return firstResults
        val matchedIds = firstResults.mapTo(HashSet()) { it.id }
        for (token in tokens.drop(1)) {
            val pattern = MediaSearchPolicy.buildLikePattern(token) ?: continue
            val tokenIds = mediaItemDao.searchIdsByPattern(pattern).toHashSet()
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
    ): ImportSummary = folderDao.runImportTransaction {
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
            if (resumeStateDao != null) {
                val keys = entities.map { entity ->
                    ImportedFolderOrganizationPolicy.pathKey(plan.sourcePath, entity.relativePath)
                }
                val restoredStates = loadResumeStates(keys)
                entities.forEachIndexed { index, entity ->
                    val rowId = rowIds.getOrNull(index) ?: -1L
                    if (rowId == -1L) return@forEachIndexed
                    val state = restoredStates[
                        ImportedFolderOrganizationPolicy.pathKey(plan.sourcePath, entity.relativePath)
                    ] ?: return@forEachIndexed
                    try {
                        mediaItemDao.applyResumeState(
                            id = rowId,
                            positionMs = state.positionMs,
                            lastPlayedAt = state.lastPlayedAt,
                            isFavorite = state.isFavorite,
                            isHidden = state.isHidden,
                        )
                        restoreTagNames(rowId, state.tagNames, nowMs)
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (error: Exception) {
                        AppLog.w(
                            TAG,
                            "导入恢复进度失败 mediaId=$rowId relativePath=${entity.relativePath}",
                            error,
                        )
                    }
                }
            }
        }
        ImportSummary(
            foldersImported = foldersImported,
            foldersReused = foldersReused,
            filesImported = filesImported,
            filesSkipped = filesSkipped,
        )
    }

    private suspend fun loadResumeStates(keys: List<String>): Map<String, MediaResumeStateEntity> {
        val dao = resumeStateDao ?: return emptyMap()
        val distinct = keys.distinct().filter { it.isNotBlank() }
        if (distinct.isEmpty()) return emptyMap()
        val result = HashMap<String, MediaResumeStateEntity>()
        distinct.chunked(400).forEach { chunk ->
            dao.getByPathKeys(chunk).forEach { result[it.pathKey] = it }
        }
        return result
    }

    private suspend fun restoreTagNames(mediaId: Long, rawTagNames: String, nowMs: Long) {
        val dao = tagDao ?: return
        val names = rawTagNames.split('\n')
            .map { TagPolicy.normalizeName(it) }
            .filter { it.isNotEmpty() && TagPolicy.isValidName(it) }
            .distinct()
        if (names.isEmpty()) return
        names.forEach { name ->
            val existing = dao.getByName(name)
            val tagId = existing?.id ?: dao.insertTag(
                TagEntity(name = name, createdAt = nowMs),
            ).takeIf { it != -1L } ?: dao.getByName(name)?.id
            if (tagId != null && tagId > 0L) {
                dao.insertCrossRefs(listOf(MediaTagCrossRef(mediaId = mediaId, tagId = tagId)))
            }
        }
    }

    private suspend fun persistResumeStates(items: List<MediaItemEntity>, nowMs: Long) {
        val dao = resumeStateDao ?: return
        if (items.isEmpty()) return
        val foldersById = items.map { it.folderId }.distinct().associateWith { folderId ->
            folderDao.getById(folderId)?.sourcePath.orEmpty()
        }
        val tagNamesByMedia = tagDao?.let { dao ->
            val tagRows = try {
                dao.getAllMediaTagNames()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                AppLog.w(TAG, "读取媒体标签快照失败 count=${items.size}", error)
                emptyList<MediaTagName>()
            }
            tagRows.groupBy({ it.mediaId }, { it.name })
        } ?: emptyMap()
        val states = items.mapNotNull { item ->
            val sourcePath = foldersById[item.folderId].orEmpty()
            val key = ImportedFolderOrganizationPolicy.pathKey(sourcePath, item.relativePath)
            if (key.isBlank()) return@mapNotNull null
            MediaResumeStateEntity(
                pathKey = key,
                positionMs = item.positionMs,
                lastPlayedAt = item.lastPlayedAt,
                isFavorite = item.isFavorite,
                isHidden = item.isHidden,
                tagNames = tagNamesByMedia[item.id].orEmpty().joinToString("\n"),
                updatedAt = nowMs,
            )
        }
        if (states.isEmpty()) return
        try {
            dao.upsertAll(states)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            AppLog.e(TAG, "持久化恢复账本失败 count=${states.size}", error)
        }
    }

    /** 立即写入进度，调用方挂起等待结果。 */
    suspend fun saveProgress(id: Long, positionMs: Long, nowMs: Long = System.currentTimeMillis()) {
        mediaItemDao.updateProgress(id = id, positionMs = positionMs, playedAt = nowMs)
    }

    /** 在应用级作用域写入进度，界面销毁时也能安全调用。 */
    fun saveProgressInBackground(id: Long, positionMs: Long) {
        externalScope.launch {
            try {
                mediaItemDao.updateProgress(
                    id = id,
                    positionMs = positionMs,
                    playedAt = System.currentTimeMillis(),
                )
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                AppLog.w(TAG, "后台保存播放进度失败 mediaId=$id positionMs=$positionMs", error)
            }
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

    /** 批量更新收藏标记；空集合直接返回，去重后按 ITEM_QUERY_CHUNK_SIZE 分块更新避免 SQLite 变量上限。 */
    suspend fun setFavoriteBatch(ids: Collection<Long>, favorite: Boolean) {
        val distinct = ids.distinct()
        if (distinct.isEmpty()) return
        for (chunk in distinct.chunked(ITEM_QUERY_CHUNK_SIZE)) {
            mediaItemDao.setFavoriteBatch(ids = chunk, favorite = favorite)
        }
    }

    /** 批量标记为未观看：进度归零并移出历史，去重后按 ITEM_QUERY_CHUNK_SIZE 分块 UPDATE 并汇总受影响行数。 */
    suspend fun resetWatchedBatch(ids: Collection<Long>): Int {
        val distinct = ids.distinct()
        if (distinct.isEmpty()) return 0
        return try {
            var affected = 0
            for (chunk in distinct.chunked(ITEM_QUERY_CHUNK_SIZE)) {
                affected += mediaItemDao.resetWatchedBatch(chunk)
            }
            affected
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            AppLog.w(TAG, "批量重置观看进度失败 count=${distinct.size}", error)
            0
        }
    }

    /** 批量标记为已看完，去重后分块 UPDATE 并汇总受影响行数（时长未知条目跳过）。 */
    suspend fun setWatchedBatch(ids: Collection<Long>): Int {
        val distinct = ids.distinct()
        if (distinct.isEmpty()) return 0
        return try {
            var affected = 0
            for (chunk in distinct.chunked(ITEM_QUERY_CHUNK_SIZE)) {
                affected += mediaItemDao.setWatchedBatch(chunk)
            }
            affected
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            AppLog.w(TAG, "批量标记已看完失败 count=${distinct.size}", error)
            0
        }
    }

    /** 批量设置隐藏标记，去重后按 ITEM_QUERY_CHUNK_SIZE 分块 UPDATE 并汇总受影响行数。 */
    suspend fun setHiddenBatch(ids: Collection<Long>, hidden: Boolean): Int {
        val distinct = ids.distinct()
        if (distinct.isEmpty()) return 0
        return try {
            var affected = 0
            for (chunk in distinct.chunked(ITEM_QUERY_CHUNK_SIZE)) {
                affected += mediaItemDao.setHiddenBatch(ids = chunk, hidden = hidden)
            }
            affected
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            AppLog.w(TAG, "批量设置隐藏失败 hidden=$hidden count=${distinct.size}", error)
            0
        }
    }

    /** 单条设置隐藏标记，返回是否成功写入。 */
    suspend fun setHidden(mediaId: Long, hidden: Boolean): Boolean {
        if (mediaId <= 0L) return false
        return try {
            mediaItemDao.setHidden(id = mediaId, hidden = hidden) > 0
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            AppLog.w(TAG, "设置隐藏失败 mediaId=$mediaId hidden=$hidden", error)
            false
        }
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

    /**
     * 从媒体库移除文件夹及其条目，不触碰设备原始文件；删除前快照目录、条目、标签与外挂关联供撤销恢复。
     * 文件夹记录不存在时仍清理残留条目并返回 null。
     */
    suspend fun deleteFolder(folderId: Long): RemovedFolderSnapshot? {
        val folder = folderDao.getById(folderId)
        val items = mediaItemDao.getByFolder(folderId)
        val tagIdsByMedia = if (items.isEmpty()) {
            emptyMap()
        } else {
            try {
                tags.getTagIdsForMedia(items.map { it.id })
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                AppLog.w(TAG, "读取文件夹标签快照失败 folderId=$folderId", error)
                emptyMap()
            }
        }
        val uris = items.map { it.uri }.distinct()
        val associations = snapshotMediaAssociations(uris).limitedTo(uris)
        persistResumeStates(items, System.currentTimeMillis())
        if (uris.isNotEmpty()) {
            thumbnailStore?.remove(uris)
            subtitleAssociationStore?.removeAll(uris)
            lyricsAssociationStore?.removeAll(uris)
        }
        folderDao.deleteFolderWithItems(folderId)
        return folder?.let { removed ->
            RemovedFolderSnapshot(
                folder = removed,
                items = items,
                tagIdsByMedia = tagIdsByMedia,
                associations = associations,
            )
        }
    }

    /**
     * 按快照撤销文件夹移除：在单次事务内恢复目录记录、媒体条目（保留原 id、进度、收藏与隐藏）与标签关联，
     * 随后写回外挂字幕/歌词关联。目标路径被其他文件夹占用或写库异常记录 AppLog 并返回 false；可安全重试。
     */
    suspend fun restoreRemovedFolder(snapshot: RemovedFolderSnapshot): Boolean {
        return try {
            folderDao.runImportTransaction {
                val existingById = folderDao.getById(snapshot.folder.id)
                val restoredFolderId = if (existingById != null) {
                    existingById.id
                } else {
                    val conflicting = folderDao.getBySourcePath(snapshot.folder.sourcePath)
                    if (conflicting != null) {
                        error("目标路径已被其他文件夹占用 sourcePath=${snapshot.folder.sourcePath}")
                    }
                    val insertedId = folderDao.insert(snapshot.folder)
                    if (insertedId == -1L) {
                        error("恢复文件夹记录失败 folderId=${snapshot.folder.id}")
                    }
                    insertedId
                }
                mediaItemDao.restoreAll(
                    snapshot.items.map { item ->
                        if (item.folderId == restoredFolderId) item else item.copy(folderId = restoredFolderId)
                    },
                )
                snapshot.tagIdsByMedia.forEach { (mediaId, tagIds) ->
                    if (tagIds.isNotEmpty()) {
                        tags.setTagsForMedia(listOf(mediaId), tagIds)
                    }
                }
                ImportSummary(
                    foldersImported = if (existingById == null) 1 else 0,
                    foldersReused = if (existingById == null) 0 else 1,
                    filesImported = snapshot.items.size,
                    filesSkipped = 0,
                )
            }
            val associationsRestored = restoreMediaAssociations(snapshot.associations)
            if (!associationsRestored) {
                AppLog.w(TAG, "恢复文件夹外挂关联部分失败 folderId=${snapshot.folder.id}")
            }
            true
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            AppLog.e(TAG, "恢复已移除文件夹失败 folderId=${snapshot.folder.id}", error)
            false
        }
    }

    /**
     * 把同一父路径下的已导入文件夹合并到父级文件夹：创建/复用父级 folder，把子文件夹条目的
     * relativePath/parentPath 加上前缀后迁入父级，仅删除子文件夹记录，不触碰原始文件与进度。
     */
    suspend fun mergeGroupIntoParent(
        parentSourcePath: String,
        nowMs: Long = System.currentTimeMillis(),
    ): FolderOrganizationResult {
        return try {
            val parentPath = MediaFolderTree.normalizePath(parentSourcePath)
            val allFolders = folderDao.getAll()
            val children = allFolders.filter { folder ->
                val source = MediaFolderTree.normalizePath(folder.sourcePath)
                source.isNotEmpty() && ImportedFolderOrganizationPolicy.parentGroupKey(source) == parentPath
            }
            if (children.isEmpty()) return FolderOrganizationResult()
            val parentFolder = allFolders.firstOrNull {
                MediaFolderTree.normalizePath(it.sourcePath) == parentPath
            } ?: run {
                val targetName = ImportedFolderOrganizationPolicy.mergeTargetName(parentPath)
                val insertedId = folderDao.insert(
                    ImportedFolderEntity(name = targetName, sourcePath = parentPath, importedAt = nowMs),
                )
                if (insertedId != -1L) {
                    ImportedFolderEntity(id = insertedId, name = targetName, sourcePath = parentPath, importedAt = nowMs)
                } else {
                    folderDao.getBySourcePath(parentPath)
                }
            } ?: return FolderOrganizationResult(
                success = false,
                failureReason = FolderOrganizationFailure.TARGET_UNAVAILABLE,
            )
            var moved = 0
            children.forEach { child ->
                val childItems = mediaItemDao.getByFolder(child.id)
                childItems.forEach { item ->
                    val (newRelative, newParent) = ImportedFolderOrganizationPolicy.mergedItemPaths(
                        parentSourcePath = parentPath,
                        childSourcePath = child.sourcePath,
                        relativePath = item.relativePath,
                        parentPath = item.parentPath,
                    )
                    mediaItemDao.moveToFolder(
                        id = item.id,
                        folderId = parentFolder.id,
                        relativePath = newRelative,
                        parentPath = newParent,
                    )
                    moved++
                }
                folderDao.deleteFolderRow(child.id)
            }
            FolderOrganizationResult(
                foldersChanged = children.size,
                itemsMoved = moved,
                targetName = parentFolder.name,
                success = true,
            )
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            AppLog.e(TAG, "合并文件夹失败 parentSourcePath=$parentSourcePath", error)
            FolderOrganizationResult(
                success = false,
                failureReason = FolderOrganizationFailure.DATABASE_ERROR,
            )
        }
    }

    /**
     * 把已导入父文件夹按第一层子目录拆分为多个独立导入文件夹：每个子目录复用/新建文件夹并迁入其条目，
     * 父文件夹根目录直属条目保持不动；父文件夹搬空后删除空记录。不触碰原始文件与进度。
     */
    suspend fun expandFolderIntoChildren(
        folderId: Long,
        nowMs: Long = System.currentTimeMillis(),
    ): FolderOrganizationResult {
        return try {
            val folder = folderDao.getById(folderId)
                ?: return FolderOrganizationResult(
                    success = false,
                    failureReason = FolderOrganizationFailure.NOT_FOUND,
                )
            val items = mediaItemDao.getByFolder(folderId)
            val childNames = ImportedFolderOrganizationPolicy.directChildSubfolderNames(
                items.map { it.relativePath },
            )
            if (childNames.isEmpty()) return FolderOrganizationResult()
            var createdOrReused = 0
            var moved = 0
            childNames.forEach { childName ->
                val childSourcePath = ImportedFolderOrganizationPolicy.pathKey(
                    folder.sourcePath,
                    childName,
                )
                val existing = folderDao.getBySourcePath(childSourcePath)
                val childFolderId = existing?.id ?: run {
                    val inserted = folderDao.insert(
                        ImportedFolderEntity(
                            name = childName,
                            sourcePath = childSourcePath,
                            importedAt = nowMs,
                        ),
                    )
                    if (inserted != -1L) inserted else folderDao.getBySourcePath(childSourcePath)?.id
                } ?: return@forEach
                createdOrReused++
                items.forEach { item ->
                    val split = ImportedFolderOrganizationPolicy.splitItemPaths(
                        childName = childName,
                        relativePath = item.relativePath,
                        parentPath = item.parentPath,
                    ) ?: return@forEach
                    mediaItemDao.moveToFolder(
                        id = item.id,
                        folderId = childFolderId,
                        relativePath = split.first,
                        parentPath = split.second,
                    )
                    moved++
                }
            }
            if (mediaItemDao.getByFolder(folderId).isEmpty()) {
                folderDao.deleteFolderRow(folderId)
            }
            FolderOrganizationResult(
                foldersChanged = createdOrReused,
                itemsMoved = moved,
                success = true,
            )
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            AppLog.e(TAG, "拆分文件夹失败 folderId=$folderId", error)
            FolderOrganizationResult(
                success = false,
                failureReason = FolderOrganizationFailure.DATABASE_ERROR,
            )
        }
    }

    /**
     * 仅更新媒体库中的文件夹显示名称，不改 sourcePath、媒体条目、进度、收藏与标签。
     * 非法 id 返回 NotFound；名称经 FolderAliasPolicy 校验，非法返回 Invalid；更新行数非正或异常返回 Failure。
     */
    suspend fun renameFolder(folderId: Long, newName: String): FolderRenameResult {
        if (folderId <= 0L) return FolderRenameResult.NotFound
        val validation = FolderAliasPolicy.validateAlias(newName)
        if (validation != null) return FolderRenameResult.Invalid(validation)
        val normalized = FolderAliasPolicy.normalizeAlias(newName)
        return try {
            val existing = folderDao.getById(folderId) ?: return FolderRenameResult.NotFound
            if (existing.name == normalized) return FolderRenameResult.Success
            if (folderDao.updateName(folderId, normalized) > 0) FolderRenameResult.Success
            else FolderRenameResult.Failure
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            AppLog.w(TAG, "重命名文件夹失败 folderId=$folderId", error)
            FolderRenameResult.Failure
        }
    }

    /**
     * 仅更新媒体库中媒体的显示标题，不改 fileName、uri、路径、原始文件、进度、收藏与标签。
     * 非法 id 返回 NotFound；标题经 MediaTitlePolicy 校验，非法返回 Invalid；更新行数非正或异常返回 Failure。
     */
    suspend fun renameMediaTitle(mediaId: Long, newTitle: String): MediaTitleRenameResult {
        if (mediaId <= 0L) return MediaTitleRenameResult.NotFound
        val validation = MediaTitlePolicy.validateTitle(newTitle)
        if (validation != null) return MediaTitleRenameResult.Invalid(validation)
        val normalized = MediaTitlePolicy.normalizeTitle(newTitle)
        return try {
            val existing = mediaItemDao.getById(mediaId) ?: return MediaTitleRenameResult.NotFound
            if (existing.title == normalized) return MediaTitleRenameResult.Success
            if (mediaItemDao.updateTitle(mediaId, normalized) > 0) MediaTitleRenameResult.Success
            else MediaTitleRenameResult.Failure
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            AppLog.w(TAG, "重命名媒体标题失败 mediaId=$mediaId", error)
            MediaTitleRenameResult.Failure
        }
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
        val items = getItemsByIds(uniqueIds)
        if (items.isEmpty()) {
            return MediaRemovalResult(requestedCount = uniqueIds.size, removedCount = 0)
        }
        persistResumeStates(items, System.currentTimeMillis())
        var removedCount = 0
        for (chunk in items.map { it.id }.chunked(ITEM_QUERY_CHUNK_SIZE)) {
            removedCount += mediaItemDao.deleteByIds(chunk)
        }
        val removedUris = items.map { it.uri }.distinct()
        thumbnailStore?.remove(removedUris)
        subtitleAssociationStore?.removeAll(removedUris)
        lyricsAssociationStore?.removeAll(removedUris)
        return MediaRemovalResult(
            requestedCount = uniqueIds.size,
            removedCount = removedCount,
            removedItems = if (removedCount > 0) items else emptyList(),
        )
    }

    /**
     * 在移除媒体条目前读取外挂字幕与歌词关联快照；空 URI 集合直接返回空快照。
     * 单个 URI 读取异常记录 AppLog 后跳过，不向调用方抛出，写入在 IO 线程执行。
     */
    suspend fun snapshotMediaAssociations(mediaUris: Collection<String>): MediaAssociationSnapshot {
        val uris = mediaUris.filter { it.isNotBlank() }.distinct()
        if (uris.isEmpty()) return MediaAssociationSnapshot()
        if (subtitleAssociationStore == null && lyricsAssociationStore == null) {
            return MediaAssociationSnapshot()
        }
        return withContext(associationDispatcher) {
            val subtitles = LinkedHashMap<String, SubtitleAssociation>()
            val lyrics = LinkedHashMap<String, String>()
            for (uri in uris) {
                subtitleAssociationStore?.let { store ->
                    try {
                        store.get(uri)?.let { association -> subtitles[uri] = association }
                    } catch (cancellation: CancellationException) {
                        throw cancellation
                    } catch (error: Exception) {
                        AppLog.failure(TAG, "snapshotSubtitleAssociation", error, "uriLength=${uri.length}")
                    }
                }
                lyricsAssociationStore?.let { store ->
                    try {
                        store.get(uri)?.let { lyricsUri -> lyrics[uri] = lyricsUri }
                    } catch (cancellation: CancellationException) {
                        throw cancellation
                    } catch (error: Exception) {
                        AppLog.failure(TAG, "snapshotLyricsAssociation", error, "uriLength=${uri.length}")
                    }
                }
            }
            MediaAssociationSnapshot(subtitlesByUri = subtitles, lyricsByUri = lyrics)
        }
    }

    /**
     * 按快照写回外挂字幕与歌词关联；空快照返回 true。单条写入失败或存储未注入时记录 AppLog 并返回 false，
     * 其余条目继续写回，不向调用方抛出异常。
     */
    suspend fun restoreMediaAssociations(snapshot: MediaAssociationSnapshot): Boolean {
        if (snapshot.isEmpty) return true
        return withContext(associationDispatcher) {
            var allRestored = true
            for ((uri, association) in snapshot.subtitlesByUri) {
                val store = subtitleAssociationStore
                if (store == null) {
                    AppLog.w(TAG, "恢复字幕关联失败：存储未注入 length=${uri.length}")
                    allRestored = false
                    continue
                }
                val restored = try {
                    store.put(uri, association)
                } catch (cancellation: CancellationException) {
                    throw cancellation
                } catch (error: Exception) {
                    AppLog.failure(TAG, "restoreSubtitleAssociation", error, "uriLength=${uri.length}")
                    false
                }
                if (!restored) {
                    AppLog.w(TAG, "恢复字幕关联失败 length=${uri.length}")
                    allRestored = false
                }
            }
            for ((uri, lyricsUri) in snapshot.lyricsByUri) {
                val store = lyricsAssociationStore
                if (store == null) {
                    AppLog.w(TAG, "恢复歌词关联失败：存储未注入 length=${uri.length}")
                    allRestored = false
                    continue
                }
                val restored = try {
                    store.put(uri, lyricsUri)
                } catch (cancellation: CancellationException) {
                    throw cancellation
                } catch (error: Exception) {
                    AppLog.failure(TAG, "restoreLyricsAssociation", error, "uriLength=${uri.length}")
                    false
                }
                if (!restored) {
                    AppLog.w(TAG, "恢复歌词关联失败 length=${uri.length}")
                    allRestored = false
                }
            }
            allRestored
        }
    }

    /**
     * 按移除快照恢复媒体库记录，保留原 id、folderId、进度与收藏字段。
     * 空列表直接返回且不访问数据库；缩略图缓存按需重建，外挂字幕/歌词关联经 restoreMediaAssociations 写回；写库异常向上抛出。
     */
    suspend fun restoreMediaItems(items: List<MediaItemEntity>) {
        if (items.isEmpty()) return
        mediaItemDao.restoreAll(items)
    }

    private companion object {
        const val TAG = "MediaRepository"
        const val DEFAULT_RECENT_HISTORY_LIMIT = 20
        const val MAX_RECENT_HISTORY_LIMIT = 50
        const val ITEM_QUERY_CHUNK_SIZE = 400
    }
}
