/*
[INPUT]: 依赖 kotlinx.coroutines；依赖 util.AppLog；依赖同包 ImportedFolderDao、MediaItemDao、TagDao、MediaTagRepository、MediaBackupRepository、ImportedFolderEntity、MediaItemEntity、ThumbnailStore、SubtitleAssociationAccess、SubtitleAssociationStore、LyricsAssociationAccess、LyricsAssociationStore、MediaAccessChecker、MissingMediaScanResult、MissingMediaAbortReason、scanMissingMediaItems、ImportTaskState，以及委托 MediaRepositoryModels、MediaResumeLedger、MediaAssociationDelegate、MediaFolderOrganizationDelegate、MediaImportDelegate、MediaSearchDelegate；依赖 domain 的 PlannedImportFolder、ImportSummary、MediaType、FolderAliasPolicy、MediaTitlePolicy、MediaTitleError、SubtitleAssociation、FolderInput、FolderTotalsInput、LibraryTotalsInput、LibraryStats、LibraryStatsPolicy
[OUTPUT]: 导出媒体库结果与快照模型（见 MediaRepositoryModels.kt）与 MediaRepository（持有 tags: MediaTagRepository、backup: MediaBackupRepository；负责文件夹与条目观察、播放历史观察、收藏条目观察、媒体库统计观察、按 id 列表批量查询、关键词搜索、兄弟条目查询、导入任务与落库、进度保存、标记已看完与重置观看进度、收藏/隐藏标记更新、清空最近播放、历史条目移除与恢复、文件夹删除与撤销恢复、合并/拆分/重命名文件夹、重命名媒体标题、批量移除媒体并清理缓存与关联、外挂字幕/歌词关联快照与写回、按实体快照恢复媒体条目、findMissingMediaIds 失效媒体扫描）
[POS]: data 层的媒体库主入口。Room DAO、ThumbnailStore、SubtitleAssociationStore、LyricsAssociationStore、MediaAccessChecker 与导入任务协作，对 UI 暴露 Flow 观察与挂起写操作；导入通过 MediaImportDelegate 在应用级作用域执行，恢复账本、关联快照、文件夹整理与搜索查询分别委托内部类；observeLibraryStats 的聚合计算经 flowOn(Dispatchers.Default) 在后台执行，不占用主线程；不删除设备原始文件。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.data

import com.liyifan.oneframe.domain.FolderInput
import com.liyifan.oneframe.domain.FolderTotalsInput
import com.liyifan.oneframe.domain.ImportSummary
import com.liyifan.oneframe.domain.LibraryStats
import com.liyifan.oneframe.domain.LibraryStatsPolicy
import com.liyifan.oneframe.domain.LibraryTotalsInput
import com.liyifan.oneframe.domain.MediaTitlePolicy
import com.liyifan.oneframe.domain.PlannedImportFolder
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

    private val resumeLedger = MediaResumeLedger(
        folderDao = folderDao,
        mediaItemDao = mediaItemDao,
        tagDao = tagDao,
        resumeStateDao = resumeStateDao,
    )
    private val associationDelegate = MediaAssociationDelegate(
        subtitleAssociationStore = subtitleAssociationStore,
        lyricsAssociationStore = lyricsAssociationStore,
        associationDispatcher = associationDispatcher,
    )
    private val folderOrganization = MediaFolderOrganizationDelegate(
        folderDao = folderDao,
        mediaItemDao = mediaItemDao,
    )
    private val searchDelegate = MediaSearchDelegate(mediaItemDao = mediaItemDao)
    private val importDelegate = MediaImportDelegate(
        folderDao = folderDao,
        mediaItemDao = mediaItemDao,
        resumeLedger = resumeLedger,
        externalScope = externalScope,
    )

    /** 后台导入任务状态：进行中、成功汇总与来源路径或失败详情；终态保留到页面消费。 */
    val importTaskState: StateFlow<ImportTaskState> = importDelegate.state

    /**
     * 在应用级作用域启动批量导入，离开页面后仍继续执行；重复提交或空计划返回 false。
     * 完成或失败写入 importTaskState，导入页观察状态并在重新进入时消费终态。
     */
    fun startImportFolders(plans: List<PlannedImportFolder>): Boolean = importDelegate.start(plans)

    /** 仅当状态仍等于 expected 时把终态清回 Idle，返回是否消费成功。 */
    fun consumeImportTaskState(expected: ImportTaskState): Boolean = importDelegate.consume(expected)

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
    fun observeRecentHistory(limit: Int = DEFAULT_RECENT_HISTORY_LIMIT): Flow<List<MediaItemEntity>> = mediaItemDao.observeRecentHistory(limit.coerceIn(1, MAX_RECENT_HISTORY_LIMIT))

    /**
     * 最近播放历史的有界快照（默认前 20 条，上限 50 条），供桌面挂件与快捷方式只取所需条目，
     * 避免把整张播放历史表反序列化到内存。
     */
    suspend fun getRecentHistory(limit: Int = DEFAULT_RECENT_HISTORY_LIMIT): List<MediaItemEntity> = mediaItemDao.getRecentHistory(limit.coerceIn(1, MAX_RECENT_HISTORY_LIMIT))

    /** 播放历史完整快照（含隐藏条目），供清空最近播放前快照以完整撤销隐藏条目的播放时间戳。 */
    suspend fun getHistoryIncludingHidden(): List<MediaItemEntity> = mediaItemDao.getHistoryIncludingHidden()

    fun observeFolderById(folderId: Long): Flow<ImportedFolderEntity?> = folderDao.observeById(folderId)

    fun observeItemsByFolder(folderId: Long): Flow<List<MediaItemEntity>> = mediaItemDao.observeByFolder(folderId)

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

    /** 多词 AND 子串搜索：标题或文件名需同时包含全部词元且排除隐藏条目，空白查询不访问数据库。 */
    suspend fun searchItems(query: String): List<MediaItemEntity> = searchDelegate.searchItems(query)

    suspend fun getSiblings(item: MediaItemEntity): List<MediaItemEntity> = searchDelegate.getSiblings(item)

    suspend fun importFolders(
        plans: List<PlannedImportFolder>,
        nowMs: Long = System.currentTimeMillis(),
    ): ImportSummary = importDelegate.importFolders(plans = plans, nowMs = nowMs)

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

    private suspend fun writePosition(mediaId: Long, positionMs: Long): PlaybackProgressResult = if (mediaItemDao.updatePosition(id = mediaId, positionMs = positionMs) > 0) {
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
        resumeLedger.persistResumeStates(items, System.currentTimeMillis())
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
    suspend fun restoreRemovedFolder(snapshot: RemovedFolderSnapshot): Boolean = try {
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

    /**
     * 把同一父路径下的已导入文件夹合并到父级文件夹：创建/复用父级 folder，把子文件夹条目的
     * relativePath/parentPath 加上前缀后迁入父级，仅删除子文件夹记录，不触碰原始文件与进度。
     */
    suspend fun mergeGroupIntoParent(
        parentSourcePath: String,
        nowMs: Long = System.currentTimeMillis(),
    ): FolderOrganizationResult = folderOrganization.mergeGroupIntoParent(parentSourcePath, nowMs)

    /**
     * 把已导入父文件夹按第一层子目录拆分为多个独立导入文件夹：每个子目录复用/新建文件夹并迁入其条目，
     * 父文件夹根目录直属条目保持不动；父文件夹搬空后删除空记录。不触碰原始文件与进度。
     */
    suspend fun expandFolderIntoChildren(
        folderId: Long,
        nowMs: Long = System.currentTimeMillis(),
    ): FolderOrganizationResult = folderOrganization.expandFolderIntoChildren(folderId, nowMs)

    /**
     * 仅更新媒体库中的文件夹显示名称，不改 sourcePath、媒体条目、进度、收藏与标签。
     * 非法 id 返回 NotFound；名称经 FolderAliasPolicy 校验，非法返回 Invalid；更新行数非正或异常返回 Failure。
     */
    suspend fun renameFolder(folderId: Long, newName: String): FolderRenameResult = folderOrganization.renameFolder(folderId, newName)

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
            if (mediaItemDao.updateTitle(mediaId, normalized) > 0) {
                MediaTitleRenameResult.Success
            } else {
                MediaTitleRenameResult.Failure
            }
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
        resumeLedger.persistResumeStates(items, System.currentTimeMillis())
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
    suspend fun snapshotMediaAssociations(mediaUris: Collection<String>): MediaAssociationSnapshot = associationDelegate.snapshotMediaAssociations(mediaUris)

    /**
     * 按快照写回外挂字幕与歌词关联；空快照返回 true。单条写入失败或存储未注入时记录 AppLog 并返回 false，
     * 其余条目继续写回，不向调用方抛出异常。
     */
    suspend fun restoreMediaAssociations(snapshot: MediaAssociationSnapshot): Boolean = associationDelegate.restoreMediaAssociations(snapshot)

    /**
     * 按移除快照恢复媒体库记录，保留原 id、folderId、进度与收藏字段。
     * 空列表直接返回且不访问数据库；缩略图缓存按需重建，外挂字幕/歌词关联经 restoreMediaAssociations 写回；写库异常向上抛出。
     */
    suspend fun restoreMediaItems(items: List<MediaItemEntity>) {
        if (items.isEmpty()) return
        mediaItemDao.restoreAll(items)
    }

    internal companion object {
        private const val TAG = "MediaRepository"
        private const val DEFAULT_RECENT_HISTORY_LIMIT = 20
        private const val MAX_RECENT_HISTORY_LIMIT = 50
        const val ITEM_QUERY_CHUNK_SIZE = 400
    }
}
