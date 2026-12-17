/*
[INPUT]: 依赖同包 PlaybackResumePolicy.END_THRESHOLD_MS
[OUTPUT]: 导出 MediaWatchStatus（UNWATCHED / IN_PROGRESS / WATCHED）与 MediaWatchStatusPolicy（status、progressPercent）
[POS]: domain 层的媒体观看状态标注纯规则。目录、搜索、收藏与首页卡片据此显示「未看/观看中/已看完」徽标，并与片尾 3 秒判定保持一致。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

enum class MediaWatchStatus {
    UNWATCHED,
    IN_PROGRESS,
    WATCHED,
}

object MediaWatchStatusPolicy {
    /** 观看状态：正进度且距片尾 3 秒内为已看完；其余正进度为观看中；无进度为未看。 */
    fun status(positionMs: Long, durationMs: Long): MediaWatchStatus = when {
        positionMs <= 0L -> MediaWatchStatus.UNWATCHED
        durationMs > 0L && positionMs >= durationMs - PlaybackResumePolicy.END_THRESHOLD_MS ->
            MediaWatchStatus.WATCHED
        else -> MediaWatchStatus.IN_PROGRESS
    }

    /** 观看百分比（0..100），仅用于观看中状态；无有效时长返回 null。 */
    fun progressPercent(positionMs: Long, durationMs: Long): Int? {
        if (durationMs <= 0L || positionMs <= 0L) return null
        return ((positionMs.toDouble() / durationMs.toDouble()) * 100.0)
            .toInt().coerceIn(0, 100)
    }
}
