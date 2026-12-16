/*
[INPUT]: 依赖 kotlinx.coroutines；依赖同包的 ImportedFolderDao、MediaItemDao、两个实体；依赖 domain 的 PlannedImportFolder、ImportSummary、MediaType、MediaSearchPolicy
[OUTPUT]: 导出 MediaRepository（文件夹与条目的观察、播放历史观察、收藏条目观察、按导入计划落库、兄弟条目查询、关键词搜索条目、进度保存、收藏标记更新、清空最近播放记录、删除文件夹）
[POS]: data 层的唯一对外入口。ViewModel 只依赖它，不直接接触 DAO、Room 或 ContentResolver。播放历史按 lastPlayedAt 大于 0 过滤并按最近播放倒序观察；搜索把查询词交由 MediaSearchPolicy 规范化并转义 LIKE 通配符，空白查询不访问数据库；进度写入走应用级 externalScope，保证界面关闭后仍能落盘；DAO 侧对相同 positionMs 做条件跳过以减少无效写库；收藏标记更新按 id 写入 isFavorite；清空最近播放只清 lastPlayedAt，保留 positionMs 观看进度。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.data

import com.liyifan.oneframe.domain.ImportSummary
import com.liyifan.oneframe.domain.MediaSearchPolicy
import com.liyifan.oneframe.domain.MediaType
import com.liyifan.oneframe.domain.PlannedImportFolder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

class MediaRepository(
    private val folderDao: ImportedFolderDao,
    private val mediaItemDao: MediaItemDao,
    private val externalScope: CoroutineScope,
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

    /** 清空最近播放记录：只把 lastPlayedAt 置空，观看进度 positionMs 保持不变。 */
    suspend fun clearRecentlyPlayed() {
        mediaItemDao.clearRecentPlayed()
    }

    suspend fun deleteFolder(folderId: Long) {
        folderDao.deleteFolderWithItems(folderId)
    }
}
