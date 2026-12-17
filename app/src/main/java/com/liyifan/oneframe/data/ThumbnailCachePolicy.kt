/*
[INPUT]: 无外部依赖（纯 Kotlin）
[OUTPUT]: 导出 ThumbnailCacheFile（name/sizeBytes/lastModifiedMs）与 ThumbnailCachePolicy（MAX_CACHE_BYTES 128MB、TRIM_TARGET_BYTES 85%、filesToEvict 按最旧修改时间淘汰至目标上限）
[POS]: data 层的缩略图磁盘缓存淘汰纯规则。ThumbnailStore 在写入新缩略图后调用 filesToEvict 选出最久未修改的 JPEG 文件删除，把 cacheDir/thumbnails 上限控制在 128MB 以内；不依赖 Android，可直接单元测试。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.data

data class ThumbnailCacheFile(
    val name: String,
    val sizeBytes: Long,
    val lastModifiedMs: Long,
)

object ThumbnailCachePolicy {
    const val MAX_CACHE_BYTES: Long = 128L * 1024L * 1024L
    const val TRIM_TARGET_BYTES: Long = MAX_CACHE_BYTES * 85L / 100L

    /**
     * 选出需要删除的缓存文件名：总大小不超过 maxBytes 时返回空列表；
     * 超过时按 lastModifiedMs 升序（同时间按 name）淘汰，直到剩余大小不超过 trimTargetBytes。
     */
    fun filesToEvict(
        entries: List<ThumbnailCacheFile>,
        maxBytes: Long = MAX_CACHE_BYTES,
    ): List<String> {
        val safeEntries = entries.filter { it.sizeBytes > 0L }
        val totalBytes = safeEntries.sumOf { it.sizeBytes }
        if (totalBytes <= maxBytes) return emptyList()
        val targetBytes = if (maxBytes == MAX_CACHE_BYTES) {
            TRIM_TARGET_BYTES
        } else {
            maxBytes * 85L / 100L
        }
        var remainingBytes = totalBytes
        val evicted = mutableListOf<String>()
        val oldestFirst = safeEntries.sortedWith(
            compareBy<ThumbnailCacheFile> { it.lastModifiedMs }.thenBy { it.name },
        )
        for (entry in oldestFirst) {
            if (remainingBytes <= targetBytes) break
            evicted += entry.name
            remainingBytes -= entry.sizeBytes
        }
        return evicted
    }
}
