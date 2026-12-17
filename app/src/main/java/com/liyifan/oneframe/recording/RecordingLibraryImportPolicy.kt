/*
[INPUT]: 依赖 domain 的 MediaFolderTree（normalizePath、leafName）、MediaCandidate、MediaType、PlannedImportFolder、PlannedImportItem；依赖同包 ScreenRecordingPolicy.RELATIVE_PATH 与 DIRECTORY_NAME
[OUTPUT]: 导出 RecordingSavedSegment（已保存录屏分段轻量数据）与 RecordingLibraryImportPolicy（buildPlan 把分段列表构建为单个 PlannedImportFolder，titleFromFileName 推导标题，encodeSegment/decodeSegment/encodeSegments/decodeSegments 长度前缀编解码供 WorkManager 载荷传递）
[POS]: recording 包的录屏入库纯规则。ScreenRecordingService 在 API 29+ 分段成功保存后收集 RecordingSavedSegment，RecordingLibraryImporter 经编码载荷交给后台 Worker 或直接构建指向 Movies/OneFrame 的导入计划交给 MediaRepository.importFolders；过滤非法/空白 URI 与空文件名、按出现顺序去重 URI、保持分段顺序，解码拒绝截断/非法数字，不依赖 Android。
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

    fun encodeSegments(segments: List<RecordingSavedSegment>): List<String> =
        segments.map(::encodeSegment)

    fun decodeSegments(encoded: List<String>): List<RecordingSavedSegment> =
        encoded.mapNotNull(::decodeSegment)

    /** 长度前缀编码五个字段，任意字符（含分隔符与换行）均可安全往返。 */
    fun encodeSegment(segment: RecordingSavedSegment): String = buildString {
        appendField(segment.uri)
        appendField(segment.fileName)
        appendField(segment.sizeBytes.toString())
        appendField(segment.durationMs.toString())
        appendField(segment.dateAddedMs.toString())
    }

    fun decodeSegment(encoded: String): RecordingSavedSegment? {
        var cursor = 0
        val fields = ArrayList<String>(SEGMENT_FIELD_COUNT)
        while (fields.size < SEGMENT_FIELD_COUNT) {
            val separatorIndex = encoded.indexOf(':', cursor)
            if (separatorIndex <= cursor) return null
            val length = encoded.substring(cursor, separatorIndex).toIntOrNull() ?: return null
            if (length < 0) return null
            val start = separatorIndex + 1
            val end = start + length
            if (end > encoded.length) return null
            fields += encoded.substring(start, end)
            cursor = end
        }
        if (cursor != encoded.length) return null
        val sizeBytes = fields[2].toLongOrNull() ?: return null
        val durationMs = fields[3].toLongOrNull() ?: return null
        val dateAddedMs = fields[4].toLongOrNull() ?: return null
        return RecordingSavedSegment(
            uri = fields[0],
            fileName = fields[1],
            sizeBytes = sizeBytes,
            durationMs = durationMs,
            dateAddedMs = dateAddedMs,
        )
    }

    private fun StringBuilder.appendField(value: String) {
        append(value.length)
        append(':')
        append(value)
    }

    private fun isImportableUri(uri: String): Boolean =
        uri.length > CONTENT_SCHEME.length &&
            uri.startsWith(CONTENT_SCHEME, ignoreCase = true)

    private const val CONTENT_SCHEME: String = "content://"
    private const val SEGMENT_FIELD_COUNT = 5
}
