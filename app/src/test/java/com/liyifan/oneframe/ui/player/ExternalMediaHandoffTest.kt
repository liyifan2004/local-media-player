/*
[INPUT]: 依赖 JUnit 4；依赖主源码 domain.MediaType 与同包 EXTERNAL_MEDIA_ID、MAX_EXTERNAL_MEDIA_ITEMS、ExternalMediaItem、ExternalMediaRequest、ExternalMediaHandoff、externalMediaItemId、isExternalMediaId
[OUTPUT]: 导出 ExternalMediaHandoffTest（外部条目负值 id 分配与识别、单条目兼容构造、队列交接截断与 startIndex 夹取、空列表无效、consume 一次性消费测试）
[POS]: ui/player 外部媒体交接与队列 id 纯规则单元测试。锁定每个外部条目获得唯一负值 id、单条目构造兼容网络媒体、set 规范化与 consume 清空语义。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import com.liyifan.oneframe.domain.MediaType
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.assertNull
import org.junit.Test

class ExternalMediaHandoffTest {
    @After
    fun tearDown() {
        ExternalMediaHandoff.clear()
    }

    @Test
    fun externalMediaItemId_assigns_unique_negative_ids_from_minus_one() {
        assertEquals(EXTERNAL_MEDIA_ID, externalMediaItemId(0))
        assertEquals(-1L, externalMediaItemId(0))
        assertEquals(-2L, externalMediaItemId(1))
        assertEquals(-3L, externalMediaItemId(2))
        val ids = (0 until 200).map { externalMediaItemId(it) }
        assertEquals(200, ids.toSet().size)
        assertTrue(ids.all { it < 0L })
    }

    @Test
    fun isExternalMediaId_accepts_only_negative_ids() {
        assertTrue(isExternalMediaId(EXTERNAL_MEDIA_ID))
        assertTrue(isExternalMediaId(-2L))
        assertTrue(isExternalMediaId(externalMediaItemId(199)))
        assertFalse(isExternalMediaId(0L))
        assertFalse(isExternalMediaId(1L))
        assertFalse(isExternalMediaId(Long.MAX_VALUE))
    }

    @Test
    fun singleItemConstructor_matchesLegacyShape() {
        val request = ExternalMediaRequest(
            uri = "https://example.com/video.mp4",
            title = "示例视频",
            mediaType = MediaType.VIDEO,
        )
        assertEquals(1, request.items.size)
        assertEquals("https://example.com/video.mp4", request.items[0].uri)
        assertEquals("示例视频", request.items[0].title)
        assertEquals(MediaType.VIDEO, request.items[0].mediaType)
        assertEquals(0, request.startIndex)
    }

    @Test
    fun handoff_setConsume_roundTripsItemsAndIsOneShot() {
        val items = listOf(
            ExternalMediaItem("content://media/1", "一", MediaType.VIDEO),
            ExternalMediaItem("content://media/2", "二", MediaType.AUDIO),
        )
        ExternalMediaHandoff.set(ExternalMediaRequest(items = items, startIndex = 1))
        val consumed = ExternalMediaHandoff.consume()
        assertEquals(items, consumed?.items)
        assertEquals(1, consumed?.startIndex)
        assertNull(ExternalMediaHandoff.consume())
    }

    @Test
    fun handoff_setTruncatesOverlongQueueAndClampsStartIndex() {
        val items = (0 until MAX_EXTERNAL_MEDIA_ITEMS + 5).map { index ->
            ExternalMediaItem("content://media/$index", "媒体$index", MediaType.VIDEO)
        }
        ExternalMediaHandoff.set(ExternalMediaRequest(items = items, startIndex = items.lastIndex))
        val consumed = ExternalMediaHandoff.consume()
        assertEquals(MAX_EXTERNAL_MEDIA_ITEMS, consumed?.items?.size)
        assertEquals(MAX_EXTERNAL_MEDIA_ITEMS - 1, consumed?.startIndex)
        assertEquals(items.take(MAX_EXTERNAL_MEDIA_ITEMS), consumed?.items)
        assertNotEquals(externalMediaItemId(0), externalMediaItemId(1))
    }

    @Test
    fun handoff_emptyListIsIgnoredAndClearsPending() {
        ExternalMediaHandoff.set(
            ExternalMediaRequest(
                items = listOf(ExternalMediaItem("content://media/1", "一", MediaType.VIDEO)),
            ),
        )
        ExternalMediaHandoff.set(ExternalMediaRequest(items = emptyList()))
        assertNull(ExternalMediaHandoff.consume())
    }

    @Test
    fun handoff_clearDropsPendingRequest() {
        ExternalMediaHandoff.set(
            ExternalMediaRequest(
                uri = "content://media/1",
                title = "一",
                mediaType = MediaType.AUDIO,
            ),
        )
        ExternalMediaHandoff.clear()
        assertNull(ExternalMediaHandoff.consume())
    }
}
