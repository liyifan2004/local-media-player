/*
[INPUT]: 依赖 JUnit 4；依赖主源码 data（MediaAssociationSnapshot、MediaRemovalResult、MediaItemEntity）、domain（MediaType、SubtitleAssociation）、ui.folder（mediaUndoFor、removalMessage、restoredMessage、FolderMessage、toAppUndoSnackbarMessage）与 ui.components.AppUndoSnackbarMessage
[OUTPUT]: 导出 FolderRemovalUndoTest（批量移除撤销快照、外挂字幕/歌词关联快照过滤、提示文案与共享 AppUndoSnackbarMessage 映射纯逻辑测试）
[POS]: ui/folder 的单元测试。锁定移除结果快照转换、可撤销判定、标签与关联快照按被移除条目过滤、移除/缺失/恢复提示文案、消息文本与共享提示模型映射。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.folder

import com.liyifan.oneframe.data.MediaAssociationSnapshot
import com.liyifan.oneframe.data.MediaItemEntity
import com.liyifan.oneframe.data.MediaRemovalResult
import com.liyifan.oneframe.domain.MediaType
import com.liyifan.oneframe.domain.SubtitleAssociation
import com.liyifan.oneframe.ui.components.AppUndoSnackbarMessage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FolderRemovalUndoTest {
    private fun item(id: Long) = MediaItemEntity(
        id = id,
        folderId = 7L,
        uri = "content://media/$id",
        title = "标题 $id",
        fileName = "$id.mp4",
        mediaType = MediaType.VIDEO,
        durationMs = 1_000L,
        sizeBytes = 2_000L,
        relativePath = "$id.mp4",
        parentPath = "",
        addedAt = 100L,
        positionMs = 500L,
        lastPlayedAt = 900L,
        isFavorite = true,
    )

    @Test
    fun removal_message_reports_removed_and_missing_counts() {
        assertEquals(
            "所选媒体已不在媒体库中",
            removalMessage(MediaRemovalResult(requestedCount = 2, removedCount = 0)),
        )
        assertEquals(
            "已移除 1 项媒体，另有 1 项未找到",
            removalMessage(MediaRemovalResult(requestedCount = 2, removedCount = 1)),
        )
        assertEquals(
            "已从媒体库移除 2 项媒体",
            removalMessage(MediaRemovalResult(requestedCount = 2, removedCount = 2)),
        )
    }

    @Test
    fun removal_result_defaults_to_empty_snapshot() {
        val result = MediaRemovalResult(requestedCount = 1, removedCount = 1)
        assertTrue(result.removedItems.isEmpty())
    }

    @Test
    fun media_undo_keeps_snapshot_only_when_items_were_removed() {
        val removed = listOf(item(1L), item(2L))
        val undo = mediaUndoFor(
            result = MediaRemovalResult(
                requestedCount = 2,
                removedCount = 2,
                removedItems = removed,
            ),
            message = "已从媒体库移除 2 项媒体",
        )
        assertEquals(removed, undo?.items)
        assertEquals("已从媒体库移除 2 项媒体", undo?.message)
    }

    @Test
    fun media_undo_is_null_when_no_entity_snapshot_exists() {
        assertNull(
            mediaUndoFor(
                result = MediaRemovalResult(requestedCount = 2, removedCount = 0),
                message = "所选媒体已不在媒体库中",
            ),
        )
    }

    @Test
    fun media_undo_keeps_tag_snapshot_for_removed_items_only() {
        val removed = listOf(item(1L))
        val undo = mediaUndoFor(
            result = MediaRemovalResult(
                requestedCount = 2,
                removedCount = 1,
                removedItems = removed,
            ),
            message = "已从媒体库移除 1 项媒体",
            tagIdsByMedia = mapOf(1L to setOf(5L), 9L to setOf(7L)),
        )
        assertEquals(mapOf(1L to setOf(5L)), undo?.tagIdsByMedia)
    }

    @Test
    fun restored_message_reports_restored_count() {
        assertEquals("已恢复 3 项媒体", restoredMessage(3))
    }

    @Test
    fun media_undo_keeps_association_snapshot_filtered_to_removed_uris() {
        val removed = listOf(item(1L))
        val subtitle = SubtitleAssociation(
            uri = "content://subtitles/1.srt",
            mimeType = "application/x-subrip",
            language = "zh",
            label = "中文",
        )
        val snapshot = MediaAssociationSnapshot(
            subtitlesByUri = mapOf(
                "content://media/1" to subtitle,
                "content://media/2" to subtitle,
            ),
            lyricsByUri = mapOf(
                "content://media/1" to "content://lyrics/1.lrc",
                "content://media/9" to "content://lyrics/9.lrc",
            ),
        )
        val undo = mediaUndoFor(
            result = MediaRemovalResult(
                requestedCount = 1,
                removedCount = 1,
                removedItems = removed,
            ),
            message = "已从媒体库移除 1 项媒体",
            associations = snapshot,
        )
        assertEquals(mapOf("content://media/1" to subtitle), undo?.associations?.subtitlesByUri)
        assertEquals(mapOf("content://media/1" to "content://lyrics/1.lrc"), undo?.associations?.lyricsByUri)
    }

    @Test
    fun undoable_message_carries_text() {
        val message: FolderMessage = FolderMessage.Undoable("已从媒体库移除 1 项媒体")
        assertEquals("已从媒体库移除 1 项媒体", message.text)
    }

    @Test
    fun folder_messages_map_to_shared_undo_snackbar_model() {
        var undoInvoked = false
        val undoable = FolderMessage.LocalizedUndoable(resId = 1, undoAction = FolderUndoAction.HIDE)
            .toAppUndoSnackbarMessage(
                text = "已隐藏 1 项媒体",
                undoLabel = "撤销",
                onUndo = { undoInvoked = true },
            )
        assertTrue("Undoable/LocalizedUndoable 必须映射为 Undoable", undoable is AppUndoSnackbarMessage.Undoable)
        val mappedUndoable = undoable as AppUndoSnackbarMessage.Undoable
        assertEquals("已隐藏 1 项媒体", mappedUndoable.text)
        assertEquals("撤销", mappedUndoable.undoLabel)
        mappedUndoable.onUndo?.invoke()
        assertTrue(undoInvoked)

        val info = FolderMessage.LocalizedInfo(resId = 2).toAppUndoSnackbarMessage(
            text = "已恢复 2 项媒体",
            undoLabel = "撤销",
            onUndo = { undoInvoked = true },
        )
        assertTrue("Info/LocalizedInfo 必须映射为 Info", info is AppUndoSnackbarMessage.Info)
        assertNull("Info 不得携带撤销回调", info.onUndo)
    }
}
