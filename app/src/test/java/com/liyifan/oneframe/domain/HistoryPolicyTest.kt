/*
[INPUT]: 依赖 JUnit 4；依赖主源码 domain.HistoryPolicy、HistoryKey、HistoryProgressKind
[OUTPUT]: 导出 HistoryPolicyTest（播放历史条目过滤、空状态、去重倒序、进度分组与进度比例、筛选匹配与过滤、累计观看时长与统计汇总规则测试）
[POS]: domain 层播放历史纯规则的单元测试。覆盖 lastPlayedAt 有效性边界、空状态判断、同 id 去重保留最新、同时间戳 id 倒序兜底、进度分组与比例夹取、五种筛选维度、未看完边界、累计观看时长夹取与统计摘要求值。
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

    @Test
    fun matchesFilter_covers_all_video_audio_favorite_and_unfinished() {
        val videoInProgress = historyRecord(
            id = 1L,
            mediaType = MediaType.VIDEO,
            positionMs = 10_000L,
            durationMs = 60_000L,
            isFavorite = true,
        )
        val audioFinished = historyRecord(
            id = 2L,
            mediaType = MediaType.AUDIO,
            positionMs = 0L,
            durationMs = 30_000L,
            isFavorite = false,
        )
        assertTrue(HistoryPolicy.matchesFilter(videoInProgress, HistoryFilter.ALL))
        assertTrue(HistoryPolicy.matchesFilter(videoInProgress, HistoryFilter.VIDEO))
        assertFalse(HistoryPolicy.matchesFilter(videoInProgress, HistoryFilter.AUDIO))
        assertTrue(HistoryPolicy.matchesFilter(videoInProgress, HistoryFilter.FAVORITE))
        assertTrue(HistoryPolicy.matchesFilter(videoInProgress, HistoryFilter.UNFINISHED))
        assertFalse(HistoryPolicy.matchesFilter(audioFinished, HistoryFilter.VIDEO))
        assertTrue(HistoryPolicy.matchesFilter(audioFinished, HistoryFilter.AUDIO))
        assertFalse(HistoryPolicy.matchesFilter(audioFinished, HistoryFilter.FAVORITE))
        assertFalse(HistoryPolicy.matchesFilter(audioFinished, HistoryFilter.UNFINISHED))
    }

    @Test
    fun filter_preserves_order_and_unfinished_boundaries() {
        val records = listOf(
            historyRecord(1L, MediaType.VIDEO, positionMs = 10_000L, durationMs = 60_000L),
            historyRecord(2L, MediaType.VIDEO, positionMs = 60_000L, durationMs = 60_000L),
            historyRecord(3L, MediaType.VIDEO, positionMs = 5_000L, durationMs = 0L),
            historyRecord(4L, MediaType.VIDEO, positionMs = 0L, durationMs = 60_000L),
        )
        val unfinished = HistoryPolicy.filter(records, HistoryFilter.UNFINISHED)
        assertEquals(listOf(1L, 3L), unfinished.map { it.id })
        assertEquals(4, HistoryPolicy.filter(records, HistoryFilter.ALL).size)
        assertEquals(records, HistoryPolicy.filter(records, HistoryFilter.ALL))
    }

    @Test
    fun watchedDurationMs_uses_full_length_clamps_progress_and_ignores_played() {
        assertEquals(
            60_000L,
            HistoryPolicy.watchedDurationMs(positionMs = 0L, durationMs = 60_000L),
        )
        assertEquals(
            12_000L,
            HistoryPolicy.watchedDurationMs(positionMs = 12_000L, durationMs = 60_000L),
        )
        assertEquals(
            60_000L,
            HistoryPolicy.watchedDurationMs(positionMs = 90_000L, durationMs = 60_000L),
        )
        assertEquals(
            8_000L,
            HistoryPolicy.watchedDurationMs(positionMs = 8_000L, durationMs = 0L),
        )
        assertEquals(
            0L,
            HistoryPolicy.watchedDurationMs(positionMs = 0L, durationMs = 0L),
        )
        assertEquals(
            0L,
            HistoryPolicy.watchedDurationMs(positionMs = 0L, durationMs = -100L),
        )
    }

    @Test
    fun stats_aggregates_counts_and_total_watched_duration() {
        val stats = HistoryPolicy.stats(
            listOf(
                historyRecord(
                    id = 1L,
                    mediaType = MediaType.VIDEO,
                    positionMs = 0L,
                    durationMs = 120_000L,
                    isFavorite = true,
                ),
                historyRecord(
                    id = 2L,
                    mediaType = MediaType.AUDIO,
                    positionMs = 30_000L,
                    durationMs = 60_000L,
                    isFavorite = true,
                ),
                historyRecord(
                    id = 3L,
                    mediaType = MediaType.VIDEO,
                    positionMs = 45_000L,
                    durationMs = 50_000L,
                    isFavorite = false,
                ),
                historyRecord(
                    id = 4L,
                    mediaType = MediaType.AUDIO,
                    positionMs = 0L,
                    durationMs = 0L,
                    isFavorite = true,
                ),
            ),
        )
        assertEquals(
            HistoryStats(
                totalCount = 4,
                finishedCount = 1,
                inProgressCount = 2,
                favoriteCount = 3,
                watchedDurationMs = 195_000L,
            ),
            stats,
        )
    }

    @Test
    fun stats_returns_zeros_for_empty_records() {
        assertEquals(
            HistoryStats(
                totalCount = 0,
                finishedCount = 0,
                inProgressCount = 0,
                favoriteCount = 0,
                watchedDurationMs = 0L,
            ),
            HistoryPolicy.stats(emptyList()),
        )
    }

    @Test
    fun filter_favorite_and_stats_use_all_records_not_filtered_subset() {
        val records = listOf(
            historyRecord(
                id = 1L,
                mediaType = MediaType.VIDEO,
                positionMs = 0L,
                durationMs = 40_000L,
                isFavorite = true,
            ),
            historyRecord(
                id = 2L,
                mediaType = MediaType.AUDIO,
                positionMs = 20_000L,
                durationMs = 80_000L,
                isFavorite = false,
            ),
        )
        val favorites = HistoryPolicy.filter(records, HistoryFilter.FAVORITE)
        assertEquals(listOf(1L), favorites.map { it.id })
        val stats = HistoryPolicy.stats(records)
        assertEquals(2, stats.totalCount)
        assertEquals(1, stats.finishedCount)
        assertEquals(1, stats.inProgressCount)
        assertEquals(1, stats.favoriteCount)
        assertEquals(60_000L, stats.watchedDurationMs)
    }

    private fun historyRecord(
        id: Long,
        mediaType: MediaType,
        positionMs: Long,
        durationMs: Long,
        isFavorite: Boolean = false,
    ): HistoryRecord = HistoryRecord(
        id = id,
        mediaType = mediaType,
        durationMs = durationMs,
        positionMs = positionMs,
        isFavorite = isFavorite,
    )
}
