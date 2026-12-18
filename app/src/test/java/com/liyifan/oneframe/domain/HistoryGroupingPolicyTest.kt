/*
[INPUT]: 依赖 JUnit 4；依赖主源码 domain（HistoryGroupKey、HistoryGroupingPolicy、HistoryDateGroup）与 java.time / java.util.TimeZone
[OUTPUT]: 导出 HistoryGroupingPolicyTest（dateKey、groupLabel、groupHistoryPages 的今天/昨天/同月/跨月/跨年、午夜边界、时区差异、空列表、非法时间、组内顺序与输入不变性规则测试）
[POS]: domain 层播放历史日期分组纯规则的单元测试。用固定时区与固定 nowMs 锁定本地日期边界与分组排序行为。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

import org.junit.Rule
import com.liyifan.oneframe.testing.DomainStringsTestRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.TimeZone

class HistoryGroupingPolicyTest {
    @get:Rule
    val domainStringsRule = DomainStringsTestRule()

    private val utc: TimeZone = TimeZone.getTimeZone("UTC")
    private val shanghai: TimeZone = TimeZone.getTimeZone("Asia/Shanghai")

    private fun millis(
        year: Int,
        month: Int,
        day: Int,
        hour: Int = 0,
        minute: Int = 0,
        second: Int = 0,
        zone: String = "UTC",
    ): Long = LocalDateTime.of(year, month, day, hour, minute, second)
        .atZone(ZoneId.of(zone))
        .toInstant()
        .toEpochMilli()

    @Test
    fun groupLabel_covers_today_yesterday_same_year_cross_month_and_cross_year() {
        val now = millis(2026, 12, 17, 12)
        assertEquals("今天", HistoryGroupingPolicy.groupLabel(millis(2026, 12, 17, 0), now, utc))
        assertEquals("昨天", HistoryGroupingPolicy.groupLabel(millis(2026, 12, 16, 23), now, utc))
        assertEquals("12月15日", HistoryGroupingPolicy.groupLabel(millis(2026, 12, 15, 8), now, utc))
        assertEquals("11月30日", HistoryGroupingPolicy.groupLabel(millis(2026, 11, 30, 8), now, utc))
        assertEquals("1月1日", HistoryGroupingPolicy.groupLabel(millis(2026, 1, 1, 8), now, utc))
        assertEquals("2025年12月31日", HistoryGroupingPolicy.groupLabel(millis(2025, 12, 31, 8), now, utc))
        assertEquals("2024年2月29日", HistoryGroupingPolicy.groupLabel(millis(2024, 2, 29, 8), now, utc))
    }

    @Test
    fun groupLabel_respects_local_midnight_boundary() {
        val justAfterMidnight = millis(2026, 12, 17, 0, 0, 0)
        val oneSecondBefore = millis(2026, 12, 16, 23, 59, 59)
        assertEquals("今天", HistoryGroupingPolicy.groupLabel(justAfterMidnight, justAfterMidnight, utc))
        assertEquals("昨天", HistoryGroupingPolicy.groupLabel(oneSecondBefore, justAfterMidnight, utc))
        assertEquals(
            "12月16日",
            HistoryGroupingPolicy.groupLabel(oneSecondBefore, millis(2026, 12, 18, 0, 0, 0), utc),
        )
    }

    @Test
    fun groupLabel_and_dateKey_respect_time_zone_difference() {
        val now = millis(2026, 12, 17, 10, zone = "Asia/Shanghai")
        val entry = millis(2026, 12, 16, 16, 30, zone = "UTC")
        assertEquals("今天", HistoryGroupingPolicy.groupLabel(entry, now, shanghai))
        assertEquals("昨天", HistoryGroupingPolicy.groupLabel(entry, now, utc))
        assertEquals("2026-12-17", HistoryGroupingPolicy.dateKey(entry, shanghai))
        assertEquals("2026-12-16", HistoryGroupingPolicy.dateKey(entry, utc))
    }

    @Test
    fun dateKey_formats_iso_date_and_handles_invalid_timestamp() {
        assertEquals("2026-12-17", HistoryGroupingPolicy.dateKey(millis(2026, 12, 17, 5), utc))
        assertEquals("2026-01-05", HistoryGroupingPolicy.dateKey(millis(2026, 1, 5, 5), utc))
        assertEquals(
            HistoryGroupingPolicy.UNKNOWN_DATE_KEY,
            HistoryGroupingPolicy.dateKey(0L, utc),
        )
        assertEquals(
            HistoryGroupingPolicy.UNKNOWN_DATE_KEY,
            HistoryGroupingPolicy.dateKey(-1L, utc),
        )
    }

    @Test
    fun invalid_timestamp_labels_as_unknown_time() {
        val now = millis(2026, 12, 17, 12)
        assertEquals(
            HistoryGroupingPolicy.UNKNOWN_LABEL,
            HistoryGroupingPolicy.groupLabel(0L, now, utc),
        )
        assertEquals(
            HistoryGroupingPolicy.UNKNOWN_LABEL,
            HistoryGroupingPolicy.groupLabel(-100L, now, utc),
        )
        assertEquals(
            "2026年12月17日",
            HistoryGroupingPolicy.groupLabel(millis(2026, 12, 17, 12), 0L, utc),
        )
    }

    @Test
    fun groupHistoryPages_empty_input_returns_empty_list() {
        assertTrue(
            HistoryGroupingPolicy.groupHistoryPages(emptyList(), millis(2026, 12, 17, 12), utc).isEmpty(),
        )
    }

    @Test
    fun groupHistoryPages_merges_same_day_and_sorts_groups_desc() {
        val now = millis(2026, 12, 17, 12)
        val entries = listOf(
            HistoryGroupKey(1L, millis(2026, 12, 17, 11)),
            HistoryGroupKey(2L, millis(2026, 12, 17, 9)),
            HistoryGroupKey(3L, millis(2026, 12, 16, 23)),
            HistoryGroupKey(4L, millis(2026, 11, 30, 8)),
            HistoryGroupKey(5L, millis(2025, 12, 31, 8)),
        )
        val groups = HistoryGroupingPolicy.groupHistoryPages(entries, now, utc)
        assertEquals(listOf("今天", "昨天", "11月30日", "2025年12月31日"), groups.map { it.label })
        assertEquals(
            listOf("2026-12-17", "2026-12-16", "2026-11-30", "2025-12-31"),
            groups.map { it.dateKey },
        )
        assertEquals(listOf(1L, 2L), groups[0].entries.map { it.id })
        assertEquals(2, groups[0].count)
        assertEquals(listOf(3L), groups[1].entries.map { it.id })
    }

    @Test
    fun groupHistoryPages_preserves_within_group_order_and_input_unchanged() {
        val now = millis(2026, 12, 17, 12)
        val entries = listOf(
            HistoryGroupKey(10L, millis(2026, 12, 17, 11)),
            HistoryGroupKey(20L, millis(2026, 12, 17, 10)),
            HistoryGroupKey(30L, millis(2026, 12, 17, 9)),
        )
        val snapshot = entries.toList()
        val groups = HistoryGroupingPolicy.groupHistoryPages(entries, now, utc)
        assertEquals(listOf(10L, 20L, 30L), groups.single().entries.map { it.id })
        assertEquals(snapshot, entries)
    }

    @Test
    fun groupHistoryPages_places_invalid_entries_in_trailing_unknown_group() {
        val now = millis(2026, 12, 17, 12)
        val entries = listOf(
            HistoryGroupKey(1L, millis(2026, 12, 17, 11)),
            HistoryGroupKey(2L, 0L),
            HistoryGroupKey(3L, -50L),
            HistoryGroupKey(4L, millis(2026, 12, 16, 11)),
        )
        val groups = HistoryGroupingPolicy.groupHistoryPages(entries, now, utc)
        assertEquals(listOf("今天", "昨天", "未知时间"), groups.map { it.label })
        assertEquals(HistoryGroupingPolicy.UNKNOWN_DATE_KEY, groups.last().dateKey)
        assertEquals(listOf(2L, 3L), groups.last().entries.map { it.id })
    }
}
