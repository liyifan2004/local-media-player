/*
[INPUT]: 依赖同包的 MediaType
[OUTPUT]: 导出 MediaCandidate（扫描到的系统媒体）与 ImportSummary（导入结果汇总）
[POS]: domain 层的纯值对象。MediaStoreScanner 产出 MediaCandidate；MediaFolderTree 把它组织为目录树与导入计划；UI 只读取结果。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.localmediaplayer.domain

data class MediaCandidate(
    val uri: String,
    val fileName: String,
    val title: String,
    val directoryPath: String,
    val mediaType: MediaType,
    val durationMs: Long,
    val sizeBytes: Long,
    val dateModifiedMs: Long,
)

data class ImportSummary(
    val foldersImported: Int,
    val foldersReused: Int,
    val filesImported: Int,
    val filesSkipped: Int,
)
