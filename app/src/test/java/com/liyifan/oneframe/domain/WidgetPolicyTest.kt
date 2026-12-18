/*
[INPUT]: 依赖 JUnit 4；依赖主源码 domain.WidgetPolicy
[OUTPUT]: 导出 WidgetPolicyTest（桌面小组件标题截断、进度百分比、剩余文案、未看完判定、时间与空态文案测试）
[POS]: domain 层桌面小组件展示规则的单元测试。锁定中文截断、负数/未知时长、片尾 3 秒阈值与相对时间边界。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

import com.liyifan.oneframe.testing.DomainStringsTestRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class WidgetPolicyTest {
    @get:Rule
    val domainStringsRule = DomainStringsTestRule()

    @Test
    fun displayTitle_keeps_short_title_and_collapses_whitespace() {
        assertEquals("我的视频", WidgetPolicy.displayTitle("  我的视频  "))
        assertEquals("我的 视频 标题", WidgetPolicy.displayTitle("我的\n视频\t\t标题"))
        assertEquals("abc", WidgetPolicy.displayTitle("abc", maxChars = 3))
    }

    @Test
    fun displayTitle_truncates_long_chinese_with_ellipsis_within_max_chars() {
        val longTitle = "这是一个非常非常长的中文视频标题名称测试"
        val result = WidgetPolicy.displayTitle(longTitle)
        assertEquals(18, result.length)
        assertTrue(result.endsWith("…"))
        assertEquals("这是一个非常非常长的中文视频标题名…", result)
    }

    @Test
    fun displayTitle_handles_blank_invalid_max_chars_and_surrogate_pairs() {
        assertEquals(WidgetPolicy.UNKNOWN_TITLE, WidgetPolicy.displayTitle(""))
        assertEquals(WidgetPolicy.UNKNOWN_TITLE, WidgetPolicy.displayTitle("   "))
        assertEquals("…", WidgetPolicy.displayTitle("标题", maxChars = 0))
        assertEquals("…", WidgetPolicy.displayTitle("标题", maxChars = -3))
        assertEquals("…", WidgetPolicy.displayTitle("标题", maxChars = 1))
        val emojiTitle = "🎬电影🎬"
        assertEquals("🎬电…", WidgetPolicy.displayTitle(emojiTitle, maxChars = 3))
        assertFalse(WidgetPolicy.displayTitle(emojiTitle, maxChars = 2).contains('�'))
    }

    @Test
    fun progressPercent_clamps_zero_negative_and_overflow() {
        assertEquals(0, WidgetPolicy.progressPercent(0L, 60_000L))
        assertEquals(0, WidgetPolicy.progressPercent(-500L, 60_000L))
        assertEquals(0, WidgetPolicy.progressPercent(1_000L, 0L))
        assertEquals(0, WidgetPolicy.progressPercent(1_000L, -60_000L))
        assertEquals(42, WidgetPolicy.progressPercent(42_000L, 100_000L))
        assertEquals(50, WidgetPolicy.progressPercent(30_000L, 60_000L))
        assertEquals(100, WidgetPolicy.progressPercent(60_000L, 60_000L))
        assertEquals(100, WidgetPolicy.progressPercent(90_000L, 60_000L))
        assertEquals(33, WidgetPolicy.progressPercent(1L, 3L))
        assertEquals(67, WidgetPolicy.progressPercent(2L, 3L))
    }

    @Test
    fun isResumable_requires_positive_progress_and_more_than_three_seconds_left() {
        assertTrue(WidgetPolicy.isResumable(1_000L, 60_000L))
        assertTrue(WidgetPolicy.isResumable(56_999L, 60_000L))
        assertFalse(WidgetPolicy.isResumable(57_000L, 60_000L))
        assertFalse(WidgetPolicy.isResumable(0L, 60_000L))
        assertFalse(WidgetPolicy.isResumable(-1L, 60_000L))
        assertFalse(WidgetPolicy.isResumable(1_000L, 3_000L))
        assertFalse(WidgetPolicy.isResumable(1_000L, 0L))
    }

    @Test
    fun formatClock_formats_minutes_and_hours_and_handles_negative() {
        assertEquals("0:00", WidgetPolicy.formatClock(0L))
        assertEquals("0:00", WidgetPolicy.formatClock(-5_000L))
        assertEquals("0:59", WidgetPolicy.formatClock(59_999L))
        assertEquals("12:34", WidgetPolicy.formatClock(754_000L))
        assertEquals("1:00:00", WidgetPolicy.formatClock(3_600_000L))
        assertEquals("1:01:01", WidgetPolicy.formatClock(3_661_000L))
    }

    @Test
    fun progressLabel_formats_percent_and_remaining_and_handles_unknown_duration() {
        assertEquals(
            "已播放 1% · 剩余 12:34",
            WidgetPolicy.progressLabel(positionMs = 10_000L, durationMs = 764_000L),
        )
        assertEquals(
            "已播放 100% · 剩余 0:00",
            WidgetPolicy.progressLabel(positionMs = 90_000L, durationMs = 60_000L),
        )
        assertEquals(
            "已播放 0% · 剩余 1:00",
            WidgetPolicy.progressLabel(positionMs = -1_000L, durationMs = 60_000L),
        )
        assertEquals(WidgetPolicy.UNKNOWN_DURATION_LABEL, WidgetPolicy.progressLabel(1_000L, 0L))
        assertEquals(WidgetPolicy.UNKNOWN_DURATION_LABEL, WidgetPolicy.progressLabel(1_000L, -1L))
    }

    @Test
    fun empty_copy_is_non_blank() {
        assertTrue(WidgetPolicy.emptyTitle().isNotBlank())
        assertTrue(WidgetPolicy.emptySubtitle().isNotBlank())
        assertEquals("还没有播放记录", WidgetPolicy.emptyTitle())
        assertEquals("点此打开一格", WidgetPolicy.emptySubtitle())
    }

    @Test
    fun formatUpdatedLabel_handles_missing_and_recent_timestamps() {
        val now = 10_000_000_000L
        assertEquals("", WidgetPolicy.formatUpdatedLabel(null, now))
        assertEquals("", WidgetPolicy.formatUpdatedLabel(0L, now))
        assertEquals("", WidgetPolicy.formatUpdatedLabel(-10L, now))
        assertEquals("刚刚播放", WidgetPolicy.formatUpdatedLabel(now, now))
        assertEquals("刚刚播放", WidgetPolicy.formatUpdatedLabel(now + 5_000L, now))
        assertEquals("刚刚播放", WidgetPolicy.formatUpdatedLabel(now - 59_000L, now))
        assertEquals("5 分钟前播放", WidgetPolicy.formatUpdatedLabel(now - 5 * 60_000L, now))
    }

    @Test
    fun formatUpdatedLabel_switches_at_hour_and_day_boundaries() {
        val now = 10_000_000_000L
        assertEquals("59 分钟前播放", WidgetPolicy.formatUpdatedLabel(now - 59 * 60_000L, now))
        assertEquals("1 小时前播放", WidgetPolicy.formatUpdatedLabel(now - 60 * 60_000L, now))
        assertEquals("23 小时前播放", WidgetPolicy.formatUpdatedLabel(now - 23 * 3_600_000L, now))
        assertEquals("1 天前播放", WidgetPolicy.formatUpdatedLabel(now - 24 * 3_600_000L, now))
        assertEquals("3 天前播放", WidgetPolicy.formatUpdatedLabel(now - 3 * 86_400_000L, now))
    }

    @Test
    fun displayTitle_enforces_configured_max_length_for_ascii_titles() {
        val result = WidgetPolicy.displayTitle("abcdefghijklmnopqrstuvwxyz", maxChars = 10)
        assertEquals(10, result.length)
        assertEquals("abcdefghi…", result)
    }

    @Test
    fun progressPercent_stays_within_progress_max_constant() {
        val samples = listOf(
            WidgetPolicy.progressPercent(25_000L, 100_000L),
            WidgetPolicy.progressPercent(1L, 999_999L),
            WidgetPolicy.progressPercent(999_999L, 1_000_000L),
        )
        assertTrue(samples.all { it in 0..WidgetPolicy.PROGRESS_MAX })
        assertEquals(0, WidgetPolicy.progressPercent(0L, 100_000L))
    }
}
