/*
[INPUT]: 依赖同包的 MediaType
[OUTPUT]: 导出 MediaCandidate（扫描到的待导入媒体）与 ImportResult（导入结果计数）
[POS]: data 层的值对象。MediaStoreScanner 产出 MediaCandidate，ImportViewModel 展示它，MediaRepository 把它转换为 MediaItemEntity。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.localmediaplayer.data

data class MediaCandidate(
    val uri: String,
    val title: String,
    val folderName: String,
    val folderKey: String,
    val mediaType: MediaType,
    val durationMs: Long,
    val sizeBytes: Long,
    val dateModifiedMs: Long,
)

data class ImportResult(
    val importedCount: Int,
    val skippedCount: Int,
)
