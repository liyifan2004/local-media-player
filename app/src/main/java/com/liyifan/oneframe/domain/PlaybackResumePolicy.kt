/*
[INPUT]: 不依赖任何模块，仅使用 Kotlin 标准库
[OUTPUT]: 导出 PlaybackResumePolicy（续播起点含可选向前回退 rewindMs、进度落盘规则、5 秒落盘节流判定与暂停/seek 立即落盘准入 shouldPersistImmediately）和 END_THRESHOLD_MS / SAVE_INTERVAL_MS 常量
[POS]: domain 层的纯业务规则。PlayerViewModel 用 startPositionMs 计算续播起点（已保存进度未到片尾时向前回退 rewindMs 且不低于 0，首次播放与已看完仍从头），用 persistablePositionMs 处理落盘；PlaybackProgressEffect 用 shouldPersist 将数据库写入节流到 5 秒一次；PlaybackService 在播放转暂停与用户 seek 时用 shouldPersistImmediately 判定是否立即落盘。无 Android 依赖，可直接单元测试。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

/**
 * 续播与进度持久化的纯规则。
 *
 * 规则：距离片尾不足 [END_THRESHOLD_MS] 时视为已看完，下次从头播放。
 */
object PlaybackResumePolicy {
    const val END_THRESHOLD_MS: Long = 3_000L
    const val SAVE_INTERVAL_MS: Long = 5_000L

    /** 播放中进度落盘节流：每次写入至少间隔 [SAVE_INTERVAL_MS]，暂停/退出/切后台另行落盘。 */
    fun shouldPersist(nowElapsedMs: Long, lastSavedElapsedMs: Long, isPlaying: Boolean): Boolean =
        isPlaying && nowElapsedMs - lastSavedElapsedMs >= SAVE_INTERVAL_MS

    /** 暂停与 seek 立即落盘的准入条件：内部媒体（正 mediaId）、时长已知且非无痕。 */
    fun shouldPersistImmediately(
        mediaId: Long?,
        durationMs: Long,
        isIncognito: Boolean,
    ): Boolean {
        if (mediaId == null || mediaId <= 0L) return false
        if (durationMs <= 0L) return false
        return IncognitoPolicy.shouldPersistProgress(isIncognito)
    }

    /**
     * 计算进入播放器时的起始位置。
     * 仅对已保存进度且未到片尾的续播生效：向前回退 [rewindMs] 后不低于 0；首次播放与已看完仍从头。
     */
    fun startPositionMs(savedPositionMs: Long, durationMs: Long, rewindMs: Long = 0L): Long {
        if (savedPositionMs <= 0L) return 0L
        if (isNearEnd(savedPositionMs, durationMs)) return 0L
        return (savedPositionMs - rewindMs.coerceAtLeast(0L)).coerceAtLeast(0L)
    }

    /** 计算应写入数据库的进度；接近片尾或负数一律归零。 */
    fun persistablePositionMs(positionMs: Long, durationMs: Long): Long {
        if (positionMs <= 0L) return 0L
        if (isNearEnd(positionMs, durationMs)) return 0L
        return positionMs
    }

    private fun isNearEnd(positionMs: Long, durationMs: Long): Boolean =
        durationMs > 0L && positionMs >= durationMs - END_THRESHOLD_MS
}
