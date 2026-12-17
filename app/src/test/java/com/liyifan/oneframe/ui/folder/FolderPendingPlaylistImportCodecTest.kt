/*
[INPUT]: 依赖 JUnit 4；依赖主源码 ui.folder 的 PendingPlaylistImport、encodePendingPlaylistImport、decodePendingPlaylistImport
[OUTPUT]: 导出 FolderPendingPlaylistImportCodecTest（空值、完整往返含逗号竖线中文标题、损坏文本回退 null 3 个用例）
[POS]: ui/folder 的单元测试。锁定待确认播放列表导入的 rememberSaveable 编码格式与恢复缺失语义。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.folder

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FolderPendingPlaylistImportCodecTest {
    @Test
    fun null_pending_import_round_trips() {
        assertNull(encodePendingPlaylistImport(null))
        assertNull(decodePendingPlaylistImport(null))
    }

    @Test
    fun pending_import_round_trips_titles_with_separators() {
        val pending = PendingPlaylistImport(
            mediaIds = listOf(11L, 22L, 33L),
            firstMediaId = 11L,
            matchedCount = 3,
            unmatchedCount = 2,
            duplicateCount = 1,
            fileNameMatchedCount = 1,
            unmatchedTitles = listOf("第一集, 序章", "A|B 特别篇", "标题%100"),
        )
        val encoded = encodePendingPlaylistImport(pending)
        assertEquals(pending, decodePendingPlaylistImport(encoded))
    }

    @Test
    fun malformed_payload_restores_as_null() {
        assertNull(decodePendingPlaylistImport("1|2"))
        assertNull(decodePendingPlaylistImport("x|2|3|4|5|6|7"))
        assertNull(decodePendingPlaylistImport("1|2|3|4|5|a,b|"))
        assertNull(decodePendingPlaylistImport("1|2|3|4|5||bad%ZZ"))
    }
}
