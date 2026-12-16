/*
[INPUT]: 依赖 domain 的 MediaFolderTree（normalizePath、leafName）、MediaCandidate、MediaType、PlannedImportFolder、PlannedImportItem；依赖同包 ScreenRecordingPolicy.RELATIVE_PATH 与 DIRECTORY_NAME
[OUTPUT]: 导出 RecordingSavedSegment（已保存录屏分段轻量数据）与 RecordingLibraryImportPolicy（buildPlan 把分段列表构建为单个 PlannedImportFolder，titleFromFileName 推导标题）
[POS]: recording 包的录屏入库纯规则。ScreenRecordingService 在 API 29+ 分段成功保存后收集 RecordingSavedSegment，经 buildPlan 生成指向 Movies/OneFrame 的导入计划交给 MediaRepository.importFolders；过滤非法/空白 URI 与空文件名、按出现顺序去重 URI、保持分段顺序，不依赖 Android。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.recording

import com.liyifan.oneframe.domain.MediaCandidate
import com.liyifan.oneframe.domain.MediaFolderTree
import com.liyifan.oneframe.domain.MediaType
import com.liyifan.oneframe.domain.PlannedImportFolder
import com.liyifan.oneframe.domain.PlannedImportItem

data class RecordingSavedSegment(
    val uri: String,
    val fileName: String,
    val sizeBytes: Long = 0L,
    val durationMs: Long = 0L,
    val dateAddedMs: Long = 0L,
)

object RecordingLibraryImportPolicy {
    fun buildPlan(
        segments: List<RecordingSavedSegment>,
        folderName: String,
        sourcePath: String = ScreenRecordingPolicy.RELATIVE_PATH,
    ): PlannedImportFolder? {
        val normalizedSourcePath = MediaFolderTree.normalizePath(sourcePath.trim())
        if (normalizedSourcePath.isEmpty()) return null
        val seenUris = mutableSetOf<String>()
        val items = segments.mapNotNull { segment ->
            val uri = segment.uri.trim()
            val fileName = segment.fileName.trim()
            if (!isImportableUri(uri) || fileName.isEmpty()) return@mapNotNull null
            if (!seenUris.add(uri)) return@mapNotNull null
            PlannedImportItem(
                candidate = MediaCandidate(
                    uri = uri,
                    fileName = fileName,
                    title = titleFromFileName(fileName),
                    directoryPath = normalizedSourcePath,
                    mediaType = MediaType.VIDEO,
                    durationMs = segment.durationMs.coerceAtLeast(0L),
                    sizeBytes = segment.sizeBytes.coerceAtLeast(0L),
                    dateModifiedMs = segment.dateAddedMs.coerceAtLeast(0L),
                ),
                relativePath = fileName,
                parentPath = "",
                fileName = fileName,
            )
        }
        if (items.isEmpty()) return null
        val resolvedFolderName = folderName.trim().ifEmpty {
            MediaFolderTree.leafName(normalizedSourcePath)
                .ifEmpty { ScreenRecordingPolicy.DIRECTORY_NAME }
        }
        return PlannedImportFolder(
            sourcePath = normalizedSourcePath,
            name = resolvedFolderName,
            items = items,
        )
    }

    fun titleFromFileName(fileName: String): String =
        fileName.substringBeforeLast('.').ifBlank { fileName }

    private fun isImportableUri(uri: String): Boolean =
        uri.length > CONTENT_SCHEME.length &&
            uri.startsWith(CONTENT_SCHEME, ignoreCase = true)

    private const val CONTENT_SCHEME: String = "content://"
}
