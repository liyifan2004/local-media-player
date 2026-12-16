/*
[INPUT]: 依赖 JUnit 4；依赖主源码 domain.HistoryPolicy、HistoryKey、HistoryProgressKind
[OUTPUT]: 导出 HistoryPolicyTest（播放历史条目过滤、空状态、去重倒序、进度分组与进度比例规则测试）
[POS]: domain 层播放历史纯规则的单元测试。覆盖 lastPlayedAt 有效性边界、空状态判断、同 id 去重保留最新、同时间戳 id 倒序兜底、进度分组与比例夹取。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HistoryPolicyTest {
    @Test
    fun isHistoryEntry_accepts_only_positive_timestamps() {
        assertTrue(HistoryPolicy.isHistoryEntry(1L))
        assertFalse(HistoryPolicy.isHistoryEntry(0L))
        assertFalse(HistoryPolicy.isHistoryEntry(-5L))
        assertFalse(HistoryPolicy.isHistoryEntry(null))
    }

    @Test
    fun isEmpty_detects_blank_and_valid_key_lists() {
        assertTrue(
            HistoryPolicy.isEmpty(
                listOf(
                    HistoryKey(id = 1L, lastPlayedAt = null),
                    HistoryKey(id = 2L, lastPlayedAt = 0L),
                ),
            ),
        )
        assertFalse(
            HistoryPolicy.isEmpty(
                listOf(
                    HistoryKey(id = 1L, lastPlayedAt = null),
                    HistoryKey(id = 2L, lastPlayedAt = 10L),
                ),
            ),
        )
    }

    @Test
    fun orderIds_filters_invalid_entries_and_sorts_desc_with_id_tie_break() {
        val ordered = HistoryPolicy.orderIds(
            listOf(
                HistoryKey(id = 1L, lastPlayedAt = 100L),
                HistoryKey(id = 2L, lastPlayedAt = null),
                HistoryKey(id = 3L, lastPlayedAt = 0L),
                HistoryKey(id = 4L, lastPlayedAt = 500L),
                HistoryKey(id = 5L, lastPlayedAt = 500L),
                HistoryKey(id = 6L, lastPlayedAt = 200L),
            ),
        )
        assertEquals(listOf(5L, 4L, 6L, 1L), ordered)
    }

    @Test
    fun orderIds_deduplicates_same_id_keeping_latest_timestamp() {
        val ordered = HistoryPolicy.orderIds(
            listOf(
                HistoryKey(id = 1L, lastPlayedAt = 100L),
                HistoryKey(id = 2L, lastPlayedAt = 300L),
                HistoryKey(id = 1L, lastPlayedAt = 500L),
                HistoryKey(id = 1L, lastPlayedAt = 200L),
            ),
        )
        assertEquals(listOf(1L, 2L), ordered)
    }

    @Test
    fun progressKind_groups_in_progress_finished_and_played() {
        assertEquals(
            HistoryProgressKind.IN_PROGRESS,
            HistoryPolicy.progressKind(positionMs = 10_000L, durationMs = 60_000L),
        )
        assertEquals(
            HistoryProgressKind.FINISHED,
            HistoryPolicy.progressKind(positionMs = 0L, durationMs = 60_000L),
        )
        assertEquals(
            HistoryProgressKind.PLAYED,
            HistoryPolicy.progressKind(positionMs = 0L, durationMs = 0L),
        )
    }

    @Test
    fun progressFraction_clamps_and_handles_invalid_inputs() {
        assertEquals(0.5f, HistoryPolicy.progressFraction(30_000L, 60_000L), 0.0001f)
        assertEquals(1f, HistoryPolicy.progressFraction(90_000L, 60_000L), 0.0001f)
        assertEquals(0f, HistoryPolicy.progressFraction(10_000L, 0L), 0.0001f)
        assertEquals(0f, HistoryPolicy.progressFraction(0L, 60_000L), 0.0001f)
        assertEquals(0f, HistoryPolicy.progressFraction(-1_000L, 60_000L), 0.0001f)
    }
}
