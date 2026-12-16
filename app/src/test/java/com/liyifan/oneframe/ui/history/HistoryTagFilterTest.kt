/*
[INPUT]: 依赖 JUnit 4；依赖主源码 ui.history（effectiveHistoryTagId、filterHistoryByTag、filterHistoryRecords）与 domain（HistoryFilter、HistoryRecord、MediaTagPair、MediaType、TagSummary）
[OUTPUT]: 导出 HistoryTagFilterTest（标签删除回落、空集全不匹配、null 不筛选、与 HistoryFilter 叠加与保序测试）
[POS]: ui/history 的标签筛选纯规则单元测试。锁定标签筛选在既有 HistoryFilter 之后叠加、保持倒序顺序，以及选中标签被删除时回落 null 的行为。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.history

import com.liyifan.oneframe.domain.HistoryFilter
import com.liyifan.oneframe.domain.HistoryRecord
import com.liyifan.oneframe.domain.MediaTagPair
import com.liyifan.oneframe.domain.MediaType
import com.liyifan.oneframe.domain.TagSummary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HistoryTagFilterTest {
    private val videoFinished = HistoryRecord(
        id = 1L,
        mediaType = MediaType.VIDEO,
        durationMs = 60_000L,
        positionMs = 60_000L,
        isFavorite = false,
    )
    private val videoInProgress = HistoryRecord(
        id = 2L,
        mediaType = MediaType.VIDEO,
        durationMs = 60_000L,
        positionMs = 10_000L,
        isFavorite = true,
    )
    private val audioFinished = HistoryRecord(
        id = 3L,
        mediaType = MediaType.AUDIO,
        durationMs = 30_000L,
        positionMs = 0L,
        isFavorite = true,
    )
    private val records = listOf(videoFinished, videoInProgress, audioFinished)

    @Test
    fun filterHistoryByTag_null_allowed_set_keeps_all_records_in_order() {
        assertEquals(records, filterHistoryByTag(records, null))
    }

    @Test
    fun filterHistoryByTag_empty_allowed_set_drops_every_record() {
        assertEquals(emptyList<HistoryRecord>(), filterHistoryByTag(records, emptySet()))
    }

    @Test
    fun filterHistoryByTag_keeps_only_allowed_ids_preserving_order() {
        assertEquals(
            listOf(videoFinished, audioFinished),
            filterHistoryByTag(records, setOf(1L, 3L)),
        )
    }

    @Test
    fun filterHistoryRecords_without_tag_matches_history_policy_filter() {
        assertEquals(
            listOf(audioFinished),
            filterHistoryRecords(records, HistoryFilter.AUDIO, null, emptyList()),
        )
    }

    @Test
    fun filterHistoryRecords_combines_filter_and_tag_and_preserves_order() {
        val pairs = listOf(
            MediaTagPair(mediaId = 1L, tagId = 10L),
            MediaTagPair(mediaId = 2L, tagId = 10L),
            MediaTagPair(mediaId = 3L, tagId = 20L),
        )
        assertEquals(
            listOf(videoInProgress),
            filterHistoryRecords(records, HistoryFilter.FAVORITE, 10L, pairs),
        )
        assertEquals(
            emptyList<HistoryRecord>(),
            filterHistoryRecords(records, HistoryFilter.AUDIO, 10L, pairs),
        )
        assertEquals(
            listOf(videoFinished, videoInProgress),
            filterHistoryRecords(records, HistoryFilter.ALL, 10L, pairs),
        )
    }

    @Test
    fun filterHistoryRecords_tag_without_pairs_matches_nothing() {
        assertEquals(
            emptyList<HistoryRecord>(),
            filterHistoryRecords(records, HistoryFilter.ALL, 99L, emptyList()),
        )
    }

    @Test
    fun effectiveHistoryTagId_falls_back_when_tag_deleted() {
        val tags = listOf(TagSummary(id = 10L, name = "课程", mediaCount = 2))
        assertEquals(10L, effectiveHistoryTagId(10L, tags))
        assertNull(effectiveHistoryTagId(99L, tags))
        assertNull(effectiveHistoryTagId(null, tags))
    }
}
