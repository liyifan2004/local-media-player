/*
[INPUT]: 无外部依赖（纯 Kotlin），仅使用 kotlin.math.roundToInt；依赖同包 UserFacingText/DomainStringKey（及 DomainPluralKey）读取本地化用户文案资源
[OUTPUT]: 导出 WidgetPolicy（桌面小组件文案与进度规则：标题截断、进度百分比、经 UserFacingText 读取资源的剩余时长/更新时间/空态文案与回退标题属性、未看完判定、紧凑高度阈值 isCompactWidgetHeight 与进度上限常量）
[POS]: domain 层的桌面小组件展示规则唯一入口。ContinueWatchingWidgetProvider 通过它把媒体条目转换为挂件文案；不依赖 Android，也不接触 data 层实体。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

import kotlin.math.roundToInt

object WidgetPolicy {
    const val DEFAULT_MAX_TITLE_CHARS = 18
    const val PROGRESS_MAX = 100
    const val COMPLETION_THRESHOLD_MS = 3_000L
    val UNKNOWN_TITLE: String get() = UserFacingText.string(DomainStringKey.WIDGET_UNKNOWN_TITLE)
    val UNKNOWN_DURATION_LABEL: String
        get() = UserFacingText.string(DomainStringKey.WIDGET_UNKNOWN_DURATION)
    val EMPTY_TITLE: String get() = UserFacingText.string(DomainStringKey.WIDGET_EMPTY_TITLE)
    val EMPTY_SUBTITLE: String get() = UserFacingText.string(DomainStringKey.WIDGET_EMPTY_SUBTITLE)
    const val ELLIPSIS = "…"
    const val COMPACT_WIDGET_MIN_HEIGHT_DP = 120

    /** 挂件最小高度在 1..119dp 内视为紧凑布局并隐藏更新时间；0 表示 options 缺失按常规布局处理。 */
    fun isCompactWidgetHeight(minHeightDp: Int): Boolean =
        minHeightDp in 1 until COMPACT_WIDGET_MIN_HEIGHT_DP

    private const val MILLIS_PER_MINUTE = 60_000L
    private const val MILLIS_PER_HOUR = 3_600_000L
    private const val MILLIS_PER_DAY = 86_400_000L

    /** 折叠空白后按码点截断；超长时总长（含省略号）不超过 maxChars。 */
    fun displayTitle(title: String, maxChars: Int = DEFAULT_MAX_TITLE_CHARS): String {
        val normalized = title.trim().replace(Regex("\\s+"), " ")
        if (normalized.isEmpty()) return UNKNOWN_TITLE
        if (maxChars <= 0) return ELLIPSIS
        val codePointCount = normalized.codePointCount(0, normalized.length)
        if (codePointCount <= maxChars) return normalized
        if (maxChars == 1) return ELLIPSIS
        val cutIndex = normalized.offsetByCodePoints(0, maxChars - 1)
        return normalized.substring(0, cutIndex).trimEnd() + ELLIPSIS
    }

    /** 观看进度百分比，夹取到 0–100；时长未知或非法时返回 0。 */
    fun progressPercent(positionMs: Long, durationMs: Long): Int {
        if (durationMs <= 0L || positionMs <= 0L) return 0
        if (positionMs >= durationMs) return PROGRESS_MAX
        val percent = (positionMs.toDouble() / durationMs.toDouble() * 100.0).roundToInt()
        return percent.coerceIn(0, PROGRESS_MAX)
    }

    /** 可继续观看：有正进度、时长已知且距片尾超过 3 秒。 */
    fun isResumable(positionMs: Long, durationMs: Long): Boolean =
        positionMs > 0L &&
            durationMs > 0L &&
            positionMs < durationMs - COMPLETION_THRESHOLD_MS

    /** 把毫秒格式化为 m:ss 或 h:mm:ss，负数与零返回 0:00。 */
    fun formatClock(totalMs: Long): String {
        val totalSeconds = totalMs.coerceAtLeast(0L) / 1_000L
        val hours = totalSeconds / 3_600L
        val minutes = (totalSeconds % 3_600L) / 60L
        val seconds = totalSeconds % 60L
        return if (hours > 0L) {
            "$hours:${minutes.twoDigits()}:${seconds.twoDigits()}"
        } else {
            "$minutes:${seconds.twoDigits()}"
        }
    }

    /** 进度副文案，按 widget_progress_format 资源拼接；时长未知时返回本地化时长未知文案。 */
    fun progressLabel(positionMs: Long, durationMs: Long): String {
        if (durationMs <= 0L) return UNKNOWN_DURATION_LABEL
        val percent = progressPercent(positionMs, durationMs)
        val remainingMs = (durationMs - positionMs.coerceAtLeast(0L)).coerceAtLeast(0L)
        return UserFacingText.string(
            DomainStringKey.WIDGET_PROGRESS_FORMAT,
            percent,
            formatClock(remainingMs),
        )
    }

    fun emptyTitle(): String = EMPTY_TITLE

    fun emptySubtitle(): String = EMPTY_SUBTITLE

    /** 最近播放时间的相对文案；缺失或非正时间戳返回空串，未来时间按刚刚播放处理，文案按资源键解析。 */
    fun formatUpdatedLabel(lastPlayedAtMs: Long?, nowMs: Long): String {
        if (lastPlayedAtMs == null || lastPlayedAtMs <= 0L) return ""
        val elapsedMs = nowMs - lastPlayedAtMs
        if (elapsedMs <= 0L) return UserFacingText.string(DomainStringKey.WIDGET_UPDATED_JUST_NOW)
        val minutes = elapsedMs / MILLIS_PER_MINUTE
        return when {
            minutes < 1L -> UserFacingText.string(DomainStringKey.WIDGET_UPDATED_JUST_NOW)
            minutes < 60L -> UserFacingText.string(
                DomainStringKey.WIDGET_UPDATED_MINUTES_FORMAT,
                minutes,
            )
            elapsedMs < MILLIS_PER_DAY -> UserFacingText.string(
                DomainStringKey.WIDGET_UPDATED_HOURS_FORMAT,
                elapsedMs / MILLIS_PER_HOUR,
            )
            else -> UserFacingText.string(
                DomainStringKey.WIDGET_UPDATED_DAYS_FORMAT,
                elapsedMs / MILLIS_PER_DAY,
            )
        }
    }

    private fun Long.twoDigits(): String = toString().padStart(2, '0')
}
