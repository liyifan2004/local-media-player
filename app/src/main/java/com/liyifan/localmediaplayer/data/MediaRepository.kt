/*
[INPUT]: 依赖 kotlinx.coroutines；依赖同包的 MediaItemDao、MediaItemEntity、MediaCandidate、ImportResult
[OUTPUT]: 导出 MediaRepository（媒体库观察、去重导入、进度保存、删除）
[POS]: data 层的唯一对外入口。ViewModel 只依赖它，不直接访问 DAO 或 ContentResolver。进度写入走 externalScope，保证界面关闭后仍能落盘。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.localmediaplayer.data

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

class MediaRepository(
    private val dao: MediaItemDao,
    private val externalScope: CoroutineScope,
) {
    fun observeLibrary(): Flow<List<MediaItemEntity>> = dao.observeAll()

    suspend fun getById(id: Long): MediaItemEntity? = dao.getById(id)

    suspend fun importCandidates(
        candidates: List<MediaCandidate>,
        nowMs: Long = System.currentTimeMillis(),
    ): ImportResult {
        if (candidates.isEmpty()) return ImportResult(importedCount = 0, skippedCount = 0)
        val entities = candidates.map { candidate ->
            MediaItemEntity(
                uri = candidate.uri,
                title = candidate.title,
                folderName = candidate.folderName,
                mediaType = candidate.mediaType,
                durationMs = candidate.durationMs,
                sizeBytes = candidate.sizeBytes,
                addedAt = nowMs,
            )
        }
        val rowIds = dao.insertAll(entities)
        val importedCount = rowIds.count { it != -1L }
        return ImportResult(
            importedCount = importedCount,
            skippedCount = entities.size - importedCount,
        )
    }

    /** 立即写入进度，调用方挂起等待结果。 */
    suspend fun saveProgress(id: Long, positionMs: Long, nowMs: Long = System.currentTimeMillis()) {
        dao.updateProgress(id = id, positionMs = positionMs, playedAt = nowMs)
    }

    /** 在应用级作用域写入进度，界面销毁时也能安全调用。 */
    fun saveProgressInBackground(id: Long, positionMs: Long) {
        externalScope.launch {
            dao.updateProgress(id = id, positionMs = positionMs, playedAt = System.currentTimeMillis())
        }
    }

    suspend fun deleteById(id: Long) {
        dao.deleteById(id)
    }
}
