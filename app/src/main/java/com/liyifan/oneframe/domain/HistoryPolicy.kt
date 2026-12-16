/*
[INPUT]: 不依赖任何模块，仅使用 Kotlin 标准库
[OUTPUT]: 导出 HistoryKey、HistoryProgressKind 与 HistoryPolicy（播放历史条目过滤/去重/倒序、空状态判断、进度分组与进度比例）
[POS]: domain 层的播放历史纯规则。HistoryViewModel 用 isEmpty 与 orderIds 生成全部历史顺序，HistoryScreen 用 progressKind 与 progressFraction 展示观看进度文案与续播进度条；无 Android 依赖，可直接单元测试。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

/** 播放历史排序与去重所需的最小键；与 data 层实体解耦。 */
data class HistoryKey(
    val id: Long,
    val lastPlayedAt: Long?,
)

/** 观看进度文案分组：播放中、已看完（进度归零且有全长）、已播放（时长未知）。 */
enum class HistoryProgressKind {
    IN_PROGRESS,
    FINISHED,
    PLAYED,
}

object HistoryPolicy {
    /** lastPlayedAt 为正数才视为播放历史条目。 */
    fun isHistoryEntry(lastPlayedAt: Long?): Boolean =
        lastPlayedAt != null && lastPlayedAt > 0L

    /** 没有任何有效播放历史条目时为空状态。 */
    fun isEmpty(entries: List<HistoryKey>): Boolean =
        entries.none { isHistoryEntry(it.lastPlayedAt) }

    /**
     * 历史条目 id 顺序：过滤无效时间戳，按 id 去重并保留最大时间戳，
     * 按 lastPlayedAt 倒序、id 倒序兜底。
     */
    fun orderIds(entries: List<HistoryKey>): List<Long> {
        val latestById = LinkedHashMap<Long, Long>()
        entries.forEach { entry ->
            val playedAt = entry.lastPlayedAt
            if (!isHistoryEntry(playedAt)) return@forEach
            val safePlayedAt = playedAt ?: return@forEach
            val existing = latestById[entry.id]
            if (existing == null || safePlayedAt > existing) {
                latestById[entry.id] = safePlayedAt
            }
        }
        return latestById.entries
            .sortedWith(
                compareByDescending<Map.Entry<Long, Long>> { it.value }
                    .thenByDescending { it.key },
            )
            .map { it.key }
    }

    /** 播放进度分组：正进度为进行中，零进度且有全长为已看完，其余为已播放。 */
    fun progressKind(positionMs: Long, durationMs: Long): HistoryProgressKind = when {
        positionMs > 0L -> HistoryProgressKind.IN_PROGRESS
        durationMs > 0L -> HistoryProgressKind.FINISHED
        else -> HistoryProgressKind.PLAYED
    }

    /** 续播进度比例（0..1）；进度或时长非正时返回 0。 */
    fun progressFraction(positionMs: Long, durationMs: Long): Float {
        if (positionMs <= 0L || durationMs <= 0L) return 0f
        return (positionMs.toDouble() / durationMs.toDouble()).toFloat().coerceIn(0f, 1f)
    }
}
