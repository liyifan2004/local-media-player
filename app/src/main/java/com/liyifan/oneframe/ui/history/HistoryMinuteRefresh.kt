/*
[INPUT]: Kotlin 标准库（Math.floorDiv、Math.floorMod）
[OUTPUT]: 导出 HISTORY_MINUTE_MS、HISTORY_MINUTE_MIN_WAIT_MS、historyMinuteWaitMs(nowMs) 与 shouldRefreshHistoryMinute(previousMs, currentMs)
[POS]: ui/history 的整分钟刷新时间规则。HistoryScreen 的 HistoryList 生命周期感知定时器调用它等待下一整分钟，并仅在分钟桶变化时更新日期分组时间基准。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.history

internal const val HISTORY_MINUTE_MS: Long = 60_000L
internal const val HISTORY_MINUTE_MIN_WAIT_MS: Long = 1_000L

/** 距离下一整分钟的毫秒数，最低等待 1 秒避免刚过整分钟时立即循环更新。 */
internal fun historyMinuteWaitMs(nowMs: Long): Long =
    (HISTORY_MINUTE_MS - Math.floorMod(nowMs, HISTORY_MINUTE_MS))
        .coerceAtLeast(HISTORY_MINUTE_MIN_WAIT_MS)

/** 当前时间与上次刷新时间是否落在不同分钟桶，只有跨分钟才触发界面时间基准更新。 */
internal fun shouldRefreshHistoryMinute(previousMs: Long, currentMs: Long): Boolean =
    Math.floorDiv(previousMs, HISTORY_MINUTE_MS) != Math.floorDiv(currentMs, HISTORY_MINUTE_MS)
