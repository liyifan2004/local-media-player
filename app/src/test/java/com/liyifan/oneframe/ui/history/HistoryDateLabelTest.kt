/*
[INPUT]: 依赖 JUnit 4；依赖 javax.xml.parsers 与 java.io.File 读取 strings_history 中英资源；依赖主源码 domain（HistoryGroupingPolicy、HistoryDateLabel）与 ui.history.formatHistoryDateLabel；使用 java.time / java.util.TimeZone
[OUTPUT]: 导出 HistoryDateLabelTest（结构化日期标题今天/昨天/月日/跨年/闰年/未知/非法日期键/非法 nowMs/午夜边界/时区差异，以及中文资源与 groupLabel 完全一致、英文资源自然格式的测试）
[POS]: ui/history 的日期标题本地化单元测试。锁定 dateLabel 判定与中英资源格式串渲染，防止中文默认输出漂移与英文占位符错位。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.history

import com.liyifan.oneframe.domain.HistoryDateLabel
import com.liyifan.oneframe.domain.HistoryGroupingPolicy
import com.liyifan.oneframe.testing.DomainStringsTestRule
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.w3c.dom.Element
import org.w3c.dom.Node
import java.io.File
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.TimeZone
import javax.xml.parsers.DocumentBuilderFactory

class HistoryDateLabelTest {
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

    private fun loadHistoryStrings(localeDir: String): Map<String, String> {
        val candidates = listOf(
            File("src/main/res/$localeDir/strings_history.xml"),
            File("app/src/main/res/$localeDir/strings_history.xml"),
        )
        val file = candidates.firstOrNull { it.isFile }
            ?: error("找不到 $localeDir/strings_history.xml，当前目录：${File(".").absolutePath}")
        val factory = DocumentBuilderFactory.newInstance()
        runCatching { factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true) }
        val root = factory.newDocumentBuilder().parse(file).documentElement
        val strings = mutableMapOf<String, String>()
        val nodes = root.childNodes
        for (index in 0 until nodes.length) {
            val node = nodes.item(index)
            if (node.nodeType != Node.ELEMENT_NODE) continue
            val element = node as Element
            if (element.tagName != "string") continue
            val name = element.getAttribute("name")
            if (name.isNotBlank()) strings[name] = element.textContent ?: ""
        }
        return strings
    }

    private fun render(
        label: HistoryDateLabel,
        strings: Map<String, String>,
    ): String = formatHistoryDateLabel(
        label = label,
        todayText = strings.getValue("history_date_today"),
        yesterdayText = strings.getValue("history_date_yesterday"),
        unknownText = strings.getValue("history_date_unknown"),
        monthDayFormat = strings.getValue("history_date_month_day_format"),
        fullDateFormat = strings.getValue("history_date_full_date_format"),
    )

    @Test
    fun dateLabel_maps_today_yesterday_month_day_and_cross_year() {
        val now = millis(2026, 12, 17, 12)
        assertEquals(
            HistoryDateLabel.Today,
            HistoryGroupingPolicy.dateLabel("2026-12-17", now, utc),
        )
        assertEquals(
            HistoryDateLabel.Yesterday,
            HistoryGroupingPolicy.dateLabel("2026-12-16", now, utc),
        )
        assertEquals(
            HistoryDateLabel.MonthDay(month = 12, day = 15),
            HistoryGroupingPolicy.dateLabel("2026-12-15", now, utc),
        )
        assertEquals(
            HistoryDateLabel.MonthDay(month = 11, day = 30),
            HistoryGroupingPolicy.dateLabel("2026-11-30", now, utc),
        )
        assertEquals(
            HistoryDateLabel.MonthDay(month = 1, day = 1),
            HistoryGroupingPolicy.dateLabel("2026-01-01", now, utc),
        )
        assertEquals(
            HistoryDateLabel.FullDate(year = 2025, month = 12, day = 31),
            HistoryGroupingPolicy.dateLabel("2025-12-31", now, utc),
        )
        assertEquals(
            HistoryDateLabel.FullDate(year = 2024, month = 2, day = 29),
            HistoryGroupingPolicy.dateLabel("2024-02-29", now, utc),
        )
    }

    @Test
    fun dateLabel_handles_unknown_and_invalid_inputs() {
        val now = millis(2026, 12, 17, 12)
        assertEquals(
            HistoryDateLabel.Unknown,
            HistoryGroupingPolicy.dateLabel(HistoryGroupingPolicy.UNKNOWN_DATE_KEY, now, utc),
        )
        assertEquals(
            HistoryDateLabel.Unknown,
            HistoryGroupingPolicy.dateLabel("not-a-date", now, utc),
        )
        assertEquals(
            HistoryDateLabel.Unknown,
            HistoryGroupingPolicy.dateLabel("", now, utc),
        )
        assertEquals(
            HistoryDateLabel.FullDate(year = 2026, month = 12, day = 17),
            HistoryGroupingPolicy.dateLabel("2026-12-17", 0L, utc),
        )
    }

    @Test
    fun dateLabel_respects_local_midnight_boundary() {
        val justAfterMidnight = millis(2026, 12, 17, 0, 0, 0)
        assertEquals(
            HistoryDateLabel.Today,
            HistoryGroupingPolicy.dateLabel("2026-12-17", justAfterMidnight, utc),
        )
        assertEquals(
            HistoryDateLabel.Yesterday,
            HistoryGroupingPolicy.dateLabel("2026-12-16", justAfterMidnight, utc),
        )
        assertEquals(
            HistoryDateLabel.MonthDay(month = 12, day = 16),
            HistoryGroupingPolicy.dateLabel("2026-12-16", millis(2026, 12, 18, 0, 0, 0), utc),
        )
    }

    @Test
    fun dateLabel_respects_time_zone_difference() {
        val now = millis(2026, 12, 17, 18, zone = "UTC")
        assertEquals(
            HistoryDateLabel.Yesterday,
            HistoryGroupingPolicy.dateLabel("2026-12-17", now, shanghai),
        )
        assertEquals(
            HistoryDateLabel.Today,
            HistoryGroupingPolicy.dateLabel("2026-12-17", now, utc),
        )
    }

    @Test
    fun chinese_resources_reproduce_groupLabel_exactly() {
        val now = millis(2026, 12, 17, 12)
        val zh = loadHistoryStrings("values")
        val cases = listOf(
            "2026-12-17" to millis(2026, 12, 17, 0),
            "2026-12-16" to millis(2026, 12, 16, 23),
            "2026-12-15" to millis(2026, 12, 15, 8),
            "2026-11-30" to millis(2026, 11, 30, 8),
            "2026-01-01" to millis(2026, 1, 1, 8),
            "2025-12-31" to millis(2025, 12, 31, 8),
            "2024-02-29" to millis(2024, 2, 29, 8),
            HistoryGroupingPolicy.UNKNOWN_DATE_KEY to 0L,
        )
        cases.forEach { (dateKey, epochMs) ->
            val label = HistoryGroupingPolicy.dateLabel(dateKey, now, utc)
            assertEquals(
                HistoryGroupingPolicy.groupLabel(epochMs, now, utc),
                render(label, zh),
            )
        }
        assertEquals("今天", render(HistoryDateLabel.Today, zh))
        assertEquals("昨天", render(HistoryDateLabel.Yesterday, zh))
        assertEquals("未知时间", render(HistoryDateLabel.Unknown, zh))
        assertEquals("12月15日", render(HistoryDateLabel.MonthDay(12, 15), zh))
        assertEquals("2025年12月31日", render(HistoryDateLabel.FullDate(2025, 12, 31), zh))
    }

    @Test
    fun english_resources_format_natural_labels() {
        val en = loadHistoryStrings("values-en")
        assertEquals("Today", render(HistoryDateLabel.Today, en))
        assertEquals("Yesterday", render(HistoryDateLabel.Yesterday, en))
        assertEquals("Unknown date", render(HistoryDateLabel.Unknown, en))
        assertEquals("12/15", render(HistoryDateLabel.MonthDay(12, 15), en))
        assertEquals("1/1", render(HistoryDateLabel.MonthDay(1, 1), en))
        assertEquals("12/31/2025", render(HistoryDateLabel.FullDate(2025, 12, 31), en))
        assertEquals("2/29/2024", render(HistoryDateLabel.FullDate(2024, 2, 29), en))
    }
}
