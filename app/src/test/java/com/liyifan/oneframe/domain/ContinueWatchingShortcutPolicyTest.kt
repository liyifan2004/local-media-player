/*
[INPUT]: 依赖 JUnit 4；依赖主源码 domain.ContinueWatchingPolicy、ResumeHistoryEntry
[OUTPUT]: 导出 ContinueWatchingShortcutPolicyTest（静态快捷方式继续观看目标选取规则测试）
[POS]: domain 层继续观看快捷方式纯规则的单元测试。覆盖空列表、无有效历史、最近未看完选择、已看完跳过、未知时长、片尾 3 秒边界、乱序输入、去重保留最新与时间戳并列兜底。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ContinueWatchingShortcutPolicyTest {
    private fun entry(
        id: Long,
        lastPlayedAtMs: Long?,
        positionMs: Long = 10_000L,
        durationMs: Long = 60_000L,
    ): ResumeHistoryEntry = ResumeHistoryEntry(
        id = id,
        lastPlayedAtMs = lastPlayedAtMs,
        positionMs = positionMs,
        durationMs = durationMs,
    )

    @Test
    fun latest_resumable_returns_null_for_empty_history() {
        assertNull(ContinueWatchingPolicy.latestResumable(emptyList()))
    }

    @Test
    fun latest_resumable_ignores_null_zero_and_negative_timestamps() {
        val result = ContinueWatchingPolicy.latestResumable(
            listOf(
                entry(1, null),
                entry(2, 0L),
                entry(3, -5L),
            ),
        )
        assertNull(result)
    }

    @Test
    fun latest_resumable_picks_most_recent_unfinished_item_regardless_of_input_order() {
        val result = ContinueWatchingPolicy.latestResumable(
            listOf(
                entry(1, 100L),
                entry(3, 300L),
                entry(2, 200L),
            ),
        )
        assertEquals(3L, result)
    }

    @Test
    fun latest_resumable_skips_newer_finished_and_zero_progress_items() {
        val result = ContinueWatchingPolicy.latestResumable(
            listOf(
                entry(1, 100L, positionMs = 15_000L),
                entry(2, 200L, positionMs = 0L),
                entry(3, 300L, positionMs = 0L),
            ),
        )
        assertEquals(1L, result)
    }

    @Test
    fun latest_resumable_skips_items_with_unknown_duration() {
        val result = ContinueWatchingPolicy.latestResumable(
            listOf(
                entry(1, 100L, positionMs = 15_000L),
                entry(2, 200L, positionMs = 15_000L, durationMs = 0L),
                entry(3, 300L, positionMs = 15_000L, durationMs = -1L),
            ),
        )
        assertEquals(1L, result)
    }

    @Test
    fun latest_resumable_treats_progress_within_three_seconds_of_end_as_finished() {
        val result = ContinueWatchingPolicy.latestResumable(
            listOf(
                entry(1, 100L, positionMs = 20_000L, durationMs = 60_000L),
                entry(2, 200L, positionMs = 57_000L, durationMs = 60_000L),
            ),
        )
        assertEquals(1L, result)
    }

    @Test
    fun latest_resumable_accepts_progress_one_ms_before_finished_threshold() {
        val result = ContinueWatchingPolicy.latestResumable(
            listOf(
                entry(1, 100L, positionMs = 20_000L, durationMs = 60_000L),
                entry(2, 200L, positionMs = 56_999L, durationMs = 60_000L),
            ),
        )
        assertEquals(2L, result)
    }

    @Test
    fun latest_resumable_deduplicates_same_id_keeping_latest_timestamp() {
        val newestFinishedShadowsOlderResumable = ContinueWatchingPolicy.latestResumable(
            listOf(
                entry(1, 100L, positionMs = 20_000L),
                entry(1, 300L, positionMs = 0L),
            ),
        )
        assertNull(newestFinishedShadowsOlderResumable)

        val newestResumableWins = ContinueWatchingPolicy.latestResumable(
            listOf(
                entry(1, 100L, positionMs = 0L),
                entry(1, 300L, positionMs = 20_000L),
                entry(2, 200L, positionMs = 20_000L),
            ),
        )
        assertEquals(1L, newestResumableWins)
    }

    @Test
    fun latest_resumable_breaks_timestamp_ties_by_larger_id() {
        val result = ContinueWatchingPolicy.latestResumable(
            listOf(
                entry(4, 500L),
                entry(9, 500L),
                entry(2, 500L),
            ),
        )
        assertEquals(9L, result)
    }

    @Test
    fun latest_resumable_returns_null_when_all_entries_are_finished() {
        val result = ContinueWatchingPolicy.latestResumable(
            listOf(
                entry(1, 100L, positionMs = 0L),
                entry(2, 200L, positionMs = 60_000L),
            ),
        )
        assertNull(result)
    }
}
