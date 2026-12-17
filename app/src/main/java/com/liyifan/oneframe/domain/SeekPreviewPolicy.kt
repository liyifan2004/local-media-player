/*
[INPUT]: 不依赖其它模块，仅 Kotlin 标准库
[OUTPUT]: 导出 SeekPreviewPolicy（时间桶大小、预加载帧数、bucketFor、bucketStartMs、timelineBuckets、nearestBucket）
[POS]: domain 层的进度条缩略图时间轴纯规则。ui/player/PlayerSeekPreview 用它确定磁盘/内存缓存键与预加载采样点，保证拖动时能连续展示最近缓存帧。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

object SeekPreviewPolicy {
    const val BUCKET_MS: Long = 400L
    const val PRELOAD_FRAMES: Int = 20
    const val MAX_WIDTH_PX: Int = 640
    const val CACHE_ENTRIES: Int = 32

    fun bucketFor(positionMs: Long): Long =
        positionMs.coerceAtLeast(0L) / BUCKET_MS

    fun bucketStartMs(bucket: Long): Long =
        bucket.coerceAtLeast(0L) * BUCKET_MS

    /** 按视频时长均匀选取最多 PRELOAD_FRAMES 个时间桶，短时长则覆盖全部桶。 */
    fun timelineBuckets(durationMs: Long, maxFrames: Int = PRELOAD_FRAMES): List<Long> {
        if (durationMs <= 0L || maxFrames <= 0) return emptyList()
        val lastBucket = bucketFor(durationMs)
        if (lastBucket <= maxFrames) {
            return (0L..lastBucket).toList()
        }
        if (maxFrames == 1) return listOf(0L, lastBucket).distinct()
        return (0 until maxFrames).map { index ->
            (lastBucket.toDouble() * index / (maxFrames - 1)).toLong()
        }.distinct().sorted()
    }

    /** 在已有缓存键中找出离目标时间最近的时间桶。 */
    fun nearestBucket(positionMs: Long, cachedBuckets: Collection<Long>): Long? {
        val target = bucketFor(positionMs)
        return cachedBuckets.minByOrNull { bucket -> kotlin.math.abs(bucket - target) }
    }
}
