/*
[INPUT]: 依赖 java.time（Instant、LocalDate、DateTimeException）与 java.util.TimeZone；仅使用 Kotlin 标准库
[OUTPUT]: 导出 HistoryGroupKey、HistoryDateGroup 与 HistoryGroupingPolicy（dateKey 本地日期键、groupLabel 今天/昨天/M月d日/yyyy年M月d日 标签、groupHistoryPages 按本地播放日期分组）
[POS]: domain 层的播放历史日期分组纯规则。HistoryScreen 把筛选后的 HistoryEntry 映射为 HistoryGroupKey 并调用 groupHistoryPages 生成日期分组标题；无 Android 依赖，时区与 nowMs 由调用方注入，可直接单元测试。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

import java.time.DateTimeException
import java.time.Instant
import java.time.LocalDate
import java.util.TimeZone

/** 播放历史日期分组所需的最小键；按 id 与条目列表关联，playedAtMs 非正视为非法时间。 */
data class HistoryGroupKey(
    val id: Long,
    val playedAtMs: Long,
)

/** 单个本地播放日期分组；entries 保持输入顺序，count 为该组条数。 */
data class HistoryDateGroup(
    val dateKey: String,
    val label: String,
    val entries: List<HistoryGroupKey>,
) {
    val count: Int get() = entries.size
}

object HistoryGroupingPolicy {
    const val UNKNOWN_DATE_KEY: String = "unknown"
    const val UNKNOWN_LABEL: String = "未知时间"
    const val TODAY_LABEL: String = "今天"
    const val YESTERDAY_LABEL: String = "昨天"

    /** 按指定时区把 epoch 毫秒转换为 yyyy-MM-dd 本地日期键；非正或越界时间返回 [UNKNOWN_DATE_KEY]。 */
    fun dateKey(epochMs: Long, timeZone: TimeZone): String {
        val date = localDateOrNull(epochMs, timeZone) ?: return UNKNOWN_DATE_KEY
        return date.toString()
    }

    /**
     * 相对 nowMs 的本地日期标签：
     * 同一本地日为「今天」，前一日为「昨天」，同年为「M月d日」，跨年为「yyyy年M月d日」；
     * epoch 非法返回「未知时间」，nowMs 非法时回退完整日期。
     */
    fun groupLabel(
        epochMs: Long,
        nowMs: Long,
        timeZone: TimeZone = TimeZone.getDefault(),
    ): String {
        val date = localDateOrNull(epochMs, timeZone) ?: return UNKNOWN_LABEL
        val today = localDateOrNull(nowMs, timeZone)
        return labelFor(date, today)
    }

    /**
     * 按本地播放日期分组：每组内保持输入顺序，组按本地日期倒序；
     * 同日合并，非法时间归入末尾「未知时间」组；空列表返回空；不修改输入。
     */
    fun groupHistoryPages(
        entries: List<HistoryGroupKey>,
        nowMs: Long,
        timeZone: TimeZone = TimeZone.getDefault(),
    ): List<HistoryDateGroup> {
        if (entries.isEmpty()) return emptyList()
        val today = localDateOrNull(nowMs, timeZone)
        val validByDate = LinkedHashMap<LocalDate, MutableList<HistoryGroupKey>>()
        val invalidEntries = ArrayList<HistoryGroupKey>()
        entries.forEach { entry ->
            val date = localDateOrNull(entry.playedAtMs, timeZone)
            if (date == null) {
                invalidEntries.add(entry)
            } else {
                validByDate.getOrPut(date) { ArrayList() }.add(entry)
            }
        }
        val groups = validByDate.entries
            .sortedByDescending { it.key }
            .map { (date, members) ->
                HistoryDateGroup(
                    dateKey = date.toString(),
                    label = labelFor(date, today),
                    entries = members.toList(),
                )
            }
            .toMutableList()
        if (invalidEntries.isNotEmpty()) {
            groups.add(
                HistoryDateGroup(
                    dateKey = UNKNOWN_DATE_KEY,
                    label = UNKNOWN_LABEL,
                    entries = invalidEntries.toList(),
                ),
            )
        }
        return groups
    }

    private fun localDateOrNull(epochMs: Long, timeZone: TimeZone): LocalDate? {
        if (epochMs <= 0L) return null
        return try {
            Instant.ofEpochMilli(epochMs)
                .atZone(timeZone.toZoneId())
                .toLocalDate()
        } catch (_: DateTimeException) {
            null
        } catch (_: ArithmeticException) {
            null
        }
    }

    private fun labelFor(date: LocalDate, today: LocalDate?): String = when {
        today == null -> fullDateLabel(date)
        date == today -> TODAY_LABEL
        date == today.minusDays(1) -> YESTERDAY_LABEL
        date.year == today.year -> "${date.monthValue}月${date.dayOfMonth}日"
        else -> fullDateLabel(date)
    }

    private fun fullDateLabel(date: LocalDate): String =
        "${date.year}年${date.monthValue}月${date.dayOfMonth}日"
}
