/*
[INPUT]: 依赖 JUnit 4；依赖主源码 data.RemovedHistoryEntry 与 ui.history（HistoryMessage、HistoryUndoSlot、historyRemovalMessage、REMOVE_FAILED_MESSAGE、RESTORE_FAILED_MESSAGE、RESTORED_MESSAGE）
[OUTPUT]: 导出 HistoryRemovalUndoTest（按媒体 id 记录多条历史移除撤销快照、定向消费/清空、提示文案与消息文本纯逻辑测试）
[POS]: ui/history 的单元测试。锁定可撤销移除快照按媒体 id 保存并可定向消费、pending 为最近一条、清空、移除/恢复提示文案与 HistoryMessage 文本。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.history

import com.liyifan.oneframe.data.RemovedHistoryEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HistoryRemovalUndoTest {
    private fun removed(mediaId: Long, playedAt: Long) = RemovedHistoryEntry(
        mediaId = mediaId,
        title = "标题 $mediaId",
        previousLastPlayedAt = playedAt,
    )

    @Test
    fun removal_message_wraps_title_in_quotes() {
        assertEquals("已移除「标题 1」", historyRemovalMessage("标题 1"))
    }

    @Test
    fun undo_slot_records_entries_by_media_id_and_tracks_latest_pending() {
        val first = removed(mediaId = 1L, playedAt = 100L)
        val second = removed(mediaId = 2L, playedAt = 200L)
        val slot = HistoryUndoSlot.EMPTY.record(first).record(second)
        assertEquals(second, slot.pending)
        assertEquals(first, slot.find(1L))
        assertEquals(second, slot.find(2L))
        assertEquals(2L, slot.pending?.mediaId)
        assertEquals(200L, slot.pending?.previousLastPlayedAt)
    }

    @Test
    fun undo_slot_consume_removes_only_targeted_entry() {
        val first = removed(mediaId = 1L, playedAt = 100L)
        val second = removed(mediaId = 2L, playedAt = 200L)
        val slot = HistoryUndoSlot.EMPTY.record(first).record(second).consume(first)
        assertNull(slot.find(1L))
        assertEquals(second, slot.find(2L))
        assertEquals(second, slot.pending)
    }

    @Test
    fun undo_slot_clear_drops_pending_entry() {
        val slot = HistoryUndoSlot.EMPTY.record(removed(mediaId = 1L, playedAt = 100L))
        assertNull(slot.clear().pending)
        assertTrue(slot.clear().entries.isEmpty())
    }

    @Test
    fun messages_carry_expected_text() {
        val undoable: HistoryMessage = HistoryMessage.Undoable("已移除「标题 1」")
        assertEquals("已移除「标题 1」", undoable.text)
        val info: HistoryMessage = HistoryMessage.Info(RESTORED_MESSAGE)
        assertEquals("已恢复播放记录", info.text)
        assertEquals("移除记录失败，请重试", REMOVE_FAILED_MESSAGE)
        assertEquals("恢复失败，请重试", RESTORE_FAILED_MESSAGE)
    }
}
