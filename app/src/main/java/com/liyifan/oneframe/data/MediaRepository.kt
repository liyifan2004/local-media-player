/*
[INPUT]: 依赖 kotlinx.coroutines；依赖同包的 ImportedFolderDao、MediaItemDao、两个实体、ThumbnailStore、SubtitleAssociationStore；依赖 domain 的 PlannedImportFolder、ImportSummary、MediaType、MediaSearchPolicy、LibraryBackup、LibraryBackupEntry、MergeStats
[OUTPUT]: 导出 MediaRemovalResult（含被移除实体快照 removedItems）与 MediaRepository（文件夹与条目的观察、播放历史观察、收藏条目观察、按导入计划落库、兄弟条目查询、关键词搜索条目、进度保存、单条与批量收藏标记更新、清空最近播放记录、删除文件夹、按 id 批量移除媒体条目并清理缓存与字幕关联、按实体快照恢复媒体条目、导出媒体库备份条目、按 URI 匹配导入媒体库备份）
[POS]: data 层的唯一对外入口。ViewModel 只依赖它，不直接接触 DAO、Room 或 ContentResolver。播放历史按 lastPlayedAt 大于 0 过滤并按最近播放倒序观察；搜索把查询词交由 MediaSearchPolicy 规范化并转义 LIKE 通配符，空白查询不访问数据库；进度写入走应用级 externalScope，保证界面关闭后仍能落盘；DAO 侧对相同 positionMs 做条件跳过以减少无效写库；收藏标记更新按 id 写入 isFavorite，批量收藏去重后一次 UPDATE，空集合早返回；批量移除按 id 去重后先查询完整实体再删除 media_items 记录，只清理对应缩略图缓存与外挂字幕关联，不删除设备原始文件，空集合早返回，结果携带实际删除对应的实体快照；恢复按快照原 id REPLACE 写回完整实体（保留文件夹、路径、进度与收藏字段），空列表早返回，缩略图缓存不恢复（按需重建），已清除的外挂字幕关联不恢复；清空最近播放只清 lastPlayedAt，保留 positionMs 观看进度；导出备份仅包含 positionMs 大于 0 或已收藏的条目并按 uri 排序，不含文件名与路径；导入备份由 LibraryBackup.mergeIntoExisting 按 uri 匹配现有条目、跳过未知 URI，并逐条写回进度、最近播放时间与收藏标记，返回 MergeStats。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.data

import com.liyifan.oneframe.domain.ImportSummary
import com.liyifan.oneframe.domain.LibraryBackup
import com.liyifan.oneframe.domain.LibraryBackupEntry
import com.liyifan.oneframe.domain.MediaSearchPolicy
import com.liyifan.oneframe.domain.MediaType
import com.liyifan.oneframe.domain.MergeStats
import com.liyifan.oneframe.domain.PlannedImportFolder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

/** 批量移除结果：requestedCount 为去重后的请求数，removedCount 为实际删除数，removedItems 为被移除条目的完整快照。 */
data class MediaRemovalResult(
    val requestedCount: Int,
    val removedCount: Int,
    val removedItems: List<MediaItemEntity> = emptyList(),
) {
    val missingCount: Int
        get() = (requestedCount - removedCount).coerceAtLeast(0)
}

class MediaRepository(
    private val folderDao: ImportedFolderDao,
    private val mediaItemDao: MediaItemDao,
    private val externalScope: CoroutineScope,
    private val thumbnailStore: ThumbnailStore? = null,
    private val subtitleAssociationStore: SubtitleAssociationStore? = null,
) {
    fun observeFolders(): Flow<List<ImportedFolderEntity>> = folderDao.observeAll()

    fun observeAllItems(): Flow<List<MediaItemEntity>> = mediaItemDao.observeAll()

    fun observeHistory(): Flow<List<MediaItemEntity>> = mediaItemDao.observeHistory()

    fun observeFolderById(folderId: Long): Flow<ImportedFolderEntity?> = folderDao.observeById(folderId)

    fun observeItemsByFolder(folderId: Long): Flow<List<MediaItemEntity>> =
        mediaItemDao.observeByFolder(folderId)

    fun observeFavorites(): Flow<List<MediaItemEntity>> = mediaItemDao.observeFavorites()

    suspend fun getFolderById(folderId: Long): ImportedFolderEntity? = folderDao.getById(folderId)

    suspend fun getItemById(mediaId: Long): MediaItemEntity? = mediaItemDao.getById(mediaId)

    /** 按标题或文件名不区分大小写搜索；空白查询直接返回空列表，不访问数据库。 */
    suspend fun searchItems(query: String): List<MediaItemEntity> {
        val pattern = MediaSearchPolicy.buildLikePattern(query) ?: return emptyList()
        return mediaItemDao.searchByPattern(pattern)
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

    /** 导出有播放进度或收藏标记的条目，按 uri 排序；不包含文件名与路径。 */
    suspend fun exportLibraryBackupEntries(): List<LibraryBackupEntry> =
        mediaItemDao.getAll()
            .asSequence()
            .filter { entity -> entity.positionMs > 0L || entity.isFavorite }
            .map { entity ->
                LibraryBackupEntry(
                    uri = entity.uri,
                    positionMs = entity.positionMs,
                    lastPlayedAt = entity.lastPlayedAt,
                    isFavorite = entity.isFavorite,
                )
            }
            .sortedBy { entry -> entry.uri }
            .toList()

    /** 按 uri 匹配现有媒体库条目并写回进度、最近播放时间与收藏；未知 uri 跳过并计入 skipped。 */
    suspend fun importLibraryBackup(entries: List<LibraryBackupEntry>): MergeStats {
        val existingUris = mediaItemDao.getAll().mapTo(HashSet()) { entity -> entity.uri }
        val plan = LibraryBackup.mergeIntoExisting(entries, existingUris)
        for (entry in plan.entries) {
            mediaItemDao.applyBackupEntry(
                uri = entry.uri,
                positionMs = entry.positionMs,
                playedAt = entry.lastPlayedAt,
                isFavorite = entry.isFavorite,
            )
        }
        return plan.stats
    }
}
