/*
[INPUT]: 不依赖任何模块，仅使用 Kotlin 标准库
[OUTPUT]: 导出 PlaybackResumePolicy（续播起点与进度落盘规则）和 END_THRESHOLD_MS 常量
[POS]: domain 层的纯业务规则。PlayerScreen 启动播放时调用 startPositionMs，进度落盘前调用 persistablePositionMs。无 Android 依赖，可直接单元测试。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.localmediaplayer.domain

/**
 * 续播与进度持久化的纯规则。
 *
 * 规则：距离片尾不足 [END_THRESHOLD_MS] 时视为已看完，下次从头播放。
 */
object PlaybackResumePolicy {
    const val END_THRESHOLD_MS: Long = 3_000L

    /** 计算进入播放器时的起始位置。 */
    fun startPositionMs(savedPositionMs: Long, durationMs: Long): Long {
        if (savedPositionMs <= 0L) return 0L
        if (isNearEnd(savedPositionMs, durationMs)) return 0L
        return savedPositionMs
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
