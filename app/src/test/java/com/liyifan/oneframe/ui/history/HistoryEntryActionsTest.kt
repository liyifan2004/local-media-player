/*
[INPUT]: 依赖 JUnit 4；依赖主源码 data.PlaybackProgressResult 与 ui.history（isHistoryFinished、canMarkWatched、canResetProgress、rowProgressKind、rowStateDescription、historyStats、markWatchedResultMessage、resetProgressResultMessage、HistoryRowProgressKind 与提示文案常量）；依赖 domain（HistoryRecord、MediaType）
[OUTPUT]: 导出 HistoryEntryActionsTest（片尾已播完判定、菜单禁用态、行进度分组与状态描述、统计摘要归一化与操作结果提示文案测试）
[POS]: ui/history 的纯规则单元测试。锁定标记已播完与重置进度后的进度分组、菜单可用性、统计汇总与 Snackbar 文案。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.history

import com.liyifan.oneframe.data.PlaybackProgressResult
import com.liyifan.oneframe.domain.HistoryRecord
import com.liyifan.oneframe.domain.HistoryStats
import com.liyifan.oneframe.domain.MediaType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HistoryEntryActionsTest {
    @Test
    fun isHistoryFinished_uses_end_threshold_and_full_length() {
        assertTrue(isHistoryFinished(positionMs = 57_000L, durationMs = 60_000L))
        assertTrue(isHistoryFinished(positionMs = 60_000L, durationMs = 60_000L))
        assertFalse(isHistoryFinished(positionMs = 56_999L, durationMs = 60_000L))
        assertTrue(isHistoryFinished(positionMs = 0L, durationMs = 60_000L))
        assertFalse(isHistoryFinished(positionMs = 10_000L, durationMs = 0L))
    }

    @Test
    fun menu_availability_disables_watched_mark_and_zero_reset() {
        assertFalse(canMarkWatched(positionMs = 60_000L, durationMs = 60_000L))
        assertFalse(canMarkWatched(positionMs = 58_000L, durationMs = 60_000L))
        assertTrue(canMarkWatched(positionMs = 10_000L, durationMs = 60_000L))
        assertFalse(canMarkWatched(positionMs = 0L, durationMs = 60_000L))
        assertTrue(canMarkWatched(positionMs = 10_000L, durationMs = 0L))
        assertTrue(canResetProgress(positionMs = 1L))
        assertTrue(canResetProgress(positionMs = 0L, durationMs = 60_000L))
        assertFalse(canResetProgress(positionMs = 0L, durationMs = 0L))
        assertFalse(canResetProgress(positionMs = -100L))
    }

    @Test
    fun rowProgressKind_distinguishes_finished_progress_and_played() {
        assertEquals(
            HistoryRowProgressKind.FINISHED,
            rowProgressKind(positionMs = 60_000L, durationMs = 60_000L),
        )
        assertEquals(
            HistoryRowProgressKind.IN_PROGRESS,
            rowProgressKind(positionMs = 10_000L, durationMs = 60_000L),
        )
        assertEquals(
            HistoryRowProgressKind.FINISHED,
            rowProgressKind(positionMs = 0L, durationMs = 60_000L),
        )
        assertEquals(
            HistoryRowProgressKind.FINISHED,
            rowProgressKind(positionMs = 57_000L, durationMs = 60_000L),
        )
        assertEquals(
            HistoryRowProgressKind.PLAYED,
            rowProgressKind(positionMs = 0L, durationMs = 0L),
        )
    }

    @Test
    fun rowStateDescription_matches_row_progress_kind() {
        assertEquals("已播完", rowStateDescription(positionMs = 60_000L, durationMs = 60_000L))
        assertEquals("未播完", rowStateDescription(positionMs = 1L, durationMs = 60_000L))
        assertEquals("已播完", rowStateDescription(positionMs = 0L, durationMs = 60_000L))
        assertEquals("已播放", rowStateDescription(positionMs = 0L, durationMs = 0L))
    }

    @Test
    fun historyStats_counts_marked_watched_as_finished_and_reset_as_unwatched() {
        val records = listOf(
            HistoryRecord(
                id = 1L,
                mediaType = MediaType.VIDEO,
                durationMs = 60_000L,
                positionMs = 60_000L,
                isFavorite = false,
            ),
            HistoryRecord(
                id = 2L,
                mediaType = MediaType.VIDEO,
                durationMs = 60_000L,
                positionMs = 0L,
                isFavorite = true,
            ),
            HistoryRecord(
                id = 3L,
                mediaType = MediaType.AUDIO,
                durationMs = 60_000L,
                positionMs = 30_000L,
                isFavorite = false,
            ),
            HistoryRecord(
                id = 4L,
                mediaType = MediaType.AUDIO,
                durationMs = 0L,
                positionMs = 8_000L,
                isFavorite = false,
            ),
            HistoryRecord(
                id = 5L,
                mediaType = MediaType.VIDEO,
                durationMs = 0L,
                positionMs = 0L,
                isFavorite = false,
            ),
        )
        assertEquals(
            HistoryStats(
                totalCount = 5,
                finishedCount = 2,
                inProgressCount = 2,
                favoriteCount = 1,
                watchedDurationMs = 158_000L,
            ),
            historyStats(records),
        )
    }

    @Test
    fun markWatched_result_messages_cover_success_duration_unknown_and_failure() {
        assertEquals(
            "已标记为已播完",
            markWatchedResultMessage(PlaybackProgressResult.Success),
        )
        assertEquals(
            "无法标记：时长未知",
            markWatchedResultMessage(PlaybackProgressResult.DurationUnknown),
        )
        assertEquals(
            "操作失败，请重试",
            markWatchedResultMessage(PlaybackProgressResult.NotFound),
        )
        assertEquals(
            "操作失败，请重试",
            markWatchedResultMessage(PlaybackProgressResult.Failure),
        )
    }

    @Test
    fun resetProgress_result_messages_cover_success_and_failure() {
        assertEquals(
            "已重置观看进度",
            resetProgressResultMessage(PlaybackProgressResult.Success),
        )
        assertEquals(
            "操作失败，请重试",
            resetProgressResultMessage(PlaybackProgressResult.DurationUnknown),
        )
        assertEquals(
            "操作失败，请重试",
            resetProgressResultMessage(PlaybackProgressResult.NotFound),
        )
        assertEquals(
            "操作失败，请重试",
            resetProgressResultMessage(PlaybackProgressResult.Failure),
        )
    }
}
