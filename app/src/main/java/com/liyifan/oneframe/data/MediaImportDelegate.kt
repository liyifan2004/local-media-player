/*
[INPUT]: 依赖同包 ImportedFolderDao、MediaItemDao、ImportedFolderEntity、MediaItemEntity、ImportTaskState、ImportTaskTracker、ImportTaskRunner、MediaResumeLedger；依赖 domain（PlannedImportFolder、ImportSummary）、kotlinx.coroutines（CoroutineScope、StateFlow）
[OUTPUT]: 导出 internal 类 MediaImportDelegate（state、start、consume、importFolders）
[POS]: data 层批量导入委托。importFolders 在单次 folderDao.runImportTransaction 事务内落库文件夹与条目并统计 ImportSummary，按 pathKey 经 MediaResumeLedger 恢复进度/收藏/隐藏/标签；后台导入经 ImportTaskRunner 在应用级作用域执行并暴露终态供页面消费。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.data

import com.liyifan.oneframe.domain.ImportSummary
import com.liyifan.oneframe.domain.PlannedImportFolder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.StateFlow

internal class MediaImportDelegate(
    private val folderDao: ImportedFolderDao,
    private val mediaItemDao: MediaItemDao,
    private val resumeLedger: MediaResumeLedger,
    externalScope: CoroutineScope,
) {
    private val importTaskTracker = ImportTaskTracker()

    private val importTaskRunner = ImportTaskRunner(
        scope = externalScope,
        tracker = importTaskTracker,
        execute = { plans -> importFolders(plans) },
    )

    /** 后台导入任务状态：进行中、成功汇总与来源路径或失败详情；终态保留到页面消费。 */
    val state: StateFlow<ImportTaskState> = importTaskRunner.state

    fun start(plans: List<PlannedImportFolder>): Boolean = importTaskRunner.start(plans)

    fun consume(expected: ImportTaskState): Boolean = importTaskRunner.consume(expected)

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
            resumeLedger.restoreImportedItemStates(
                sourcePath = plan.sourcePath,
                entities = entities,
                rowIds = rowIds,
                nowMs = nowMs,
            )
        }
        ImportSummary(
            foldersImported = foldersImported,
            foldersReused = foldersReused,
            filesImported = filesImported,
            filesSkipped = filesSkipped,
        )
    }
}
