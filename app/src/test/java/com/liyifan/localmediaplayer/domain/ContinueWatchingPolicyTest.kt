/*
[INPUT]: 依赖 JUnit 4；依赖主源码 domain.ContinueWatchingPolicy、ContinueCandidate
[OUTPUT]: 导出 ContinueWatchingPolicyTest（首页继续观看建议规则测试）
[POS]: domain 层续播入口规则的单元测试。覆盖未看完继续、未看完给下一个、已看完跳到下一个、目录隔离与自然排序。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.localmediaplayer.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ContinueWatchingPolicyTest {
    private fun item(
        id: Long,
        fileName: String,
        positionMs: Long = 0L,
        lastPlayedAtMs: Long? = null,
        folderId: Long = 1L,
        parentPath: String = "",
        mediaType: String = "VIDEO",
    ): ContinueCandidate = ContinueCandidate(
        id = id,
        folderId = folderId,
        parentPath = parentPath,
        fileName = fileName,
        mediaType = mediaType,
        positionMs = positionMs,
        durationMs = 60_000L,
        lastPlayedAtMs = lastPlayedAtMs,
    )

    @Test
    fun suggest_returns_null_when_nothing_was_played() {
        val result = ContinueWatchingPolicy.suggest(
            listOf(item(1, "ep1.mp4"), item(2, "ep2.mp4")),
        )
        assertNull(result)
    }

    @Test
    fun suggest_resumes_latest_unfinished_item_and_offers_next() {
        val result = ContinueWatchingPolicy.suggest(
            listOf(
                item(1, "ep1.mp4", positionMs = 5_000L, lastPlayedAtMs = 100L),
                item(2, "ep2.mp4", positionMs = 20_000L, lastPlayedAtMs = 200L),
                item(3, "ep10.mp4", positionMs = 10_000L, lastPlayedAtMs = 50L),
            ),
        )
        val suggestion = result!!
        assertEquals(2L, suggestion.primaryItemId)
        assertEquals(3L, suggestion.nextItemId)
        assertTrue(suggestion.primaryIsResume)
        assertEquals(2L, suggestion.lastPlayedItemId)
        assertEquals(20_000L, suggestion.lastPlayedPositionMs)
    }

    @Test
    fun suggest_uses_natural_file_name_order_for_next_item() {
        val result = ContinueWatchingPolicy.suggest(
            listOf(
                item(1, "ep2.mp4", positionMs = 1_000L, lastPlayedAtMs = 100L),
                item(2, "ep10.mp4", positionMs = 2_000L, lastPlayedAtMs = 200L),
                item(3, "ep11.mp4"),
            ),
        )
        val suggestion = result!!
        assertEquals(2L, suggestion.primaryItemId)
        assertEquals(3L, suggestion.nextItemId)
    }

    @Test
    fun suggest_offers_next_in_directory_when_latest_finished() {
        val result = ContinueWatchingPolicy.suggest(
            listOf(
                item(1, "ep1.mp4", positionMs = 0L, lastPlayedAtMs = 100L),
                item(2, "ep2.mp4", positionMs = 0L, lastPlayedAtMs = null),
                item(3, "ep3.mp4"),
            ),
        )
        val suggestion = result!!
        assertEquals(2L, suggestion.primaryItemId)
        assertEquals(3L, suggestion.nextItemId)
        assertFalse(suggestion.primaryIsResume)
        assertEquals(1L, suggestion.lastPlayedItemId)
    }

    @Test
    fun suggest_returns_null_when_latest_finished_and_it_was_last_in_directory() {
        val result = ContinueWatchingPolicy.suggest(
            listOf(
                item(1, "ep1.mp4", positionMs = 0L, lastPlayedAtMs = 100L),
                item(2, "ep2.mp4", positionMs = 0L, lastPlayedAtMs = 200L),
            ),
        )
        assertNull(result)
    }

    @Test
    fun suggest_falls_back_to_latest_unfinished_item_when_latest_finished_last_in_directory() {
        val result = ContinueWatchingPolicy.suggest(
            listOf(
                item(1, "ep1.mp4", positionMs = 30_000L, lastPlayedAtMs = 100L),
                item(2, "ep2.mp4", positionMs = 0L, lastPlayedAtMs = 200L),
                item(3, "other.mp4", folderId = 2L, positionMs = 5_000L, lastPlayedAtMs = 50L),
            ),
        )
        val suggestion = result!!
        assertEquals(1L, suggestion.primaryItemId)
        assertEquals(2L, suggestion.nextItemId)
        assertTrue(suggestion.primaryIsResume)
        assertEquals(1L, suggestion.lastPlayedItemId)
    }

    @Test
    fun suggest_returns_null_when_latest_finished_last_and_nothing_else_unfinished() {
        val result = ContinueWatchingPolicy.suggest(
            listOf(
                item(1, "ep1.mp4", positionMs = 0L, lastPlayedAtMs = 100L),
                item(2, "ep2.mp4", positionMs = 0L, lastPlayedAtMs = 200L),
            ),
        )
        assertNull(result)
    }

    @Test
    fun suggest_only_considers_siblings_in_same_folder_path_and_media_type() {
        val result = ContinueWatchingPolicy.suggest(
            listOf(
                item(1, "ep1.mp4", positionMs = 10_000L, lastPlayedAtMs = 100L, parentPath = "Season1"),
                item(2, "ep2.mp4", parentPath = "Season2"),
                item(3, "ep1.mp3", parentPath = "Season1", mediaType = "AUDIO"),
                item(4, "ep2.mp4", positionMs = 15_000L, lastPlayedAtMs = 200L, parentPath = "Season1"),
            ),
        )
        val suggestion = result!!
        assertEquals(4L, suggestion.primaryItemId)
        assertNull(suggestion.nextItemId)
    }
}
