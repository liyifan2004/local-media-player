/*
[INPUT]: 依赖 JUnit 4；依赖主源码 ui.folder（PLAYLIST_EXPORT_FAILED_MESSAGE、PLAYLIST_EXPORT_MIME_TYPE、playlistExportSuccessMessage、playlistSourceName）
[OUTPUT]: 导出 FolderPlaylistExportTest（导出结果文案、MIME 常量与来源文件夹名回退测试）
[POS]: ui/folder 的单元测试。锁定播放列表导出成功/失败文案、M3U8 的 SAF MIME 与文件名来源回退规则。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.folder

import org.junit.Assert.assertEquals
import org.junit.Test

class FolderPlaylistExportTest {
    @Test
    fun success_message_includes_entry_count() {
        assertEquals("已导出 3 个条目到播放列表", playlistExportSuccessMessage(3))
        assertEquals("已导出 0 个条目到播放列表", playlistExportSuccessMessage(0))
    }

    @Test
    fun failure_message_and_mime_are_stable() {
        assertEquals("导出播放列表失败，请重试", PLAYLIST_EXPORT_FAILED_MESSAGE)
        assertEquals("audio/x-mpegurl", PLAYLIST_EXPORT_MIME_TYPE)
    }

    @Test
    fun source_name_prefers_folder_name_then_last_path_segment() {
        assertEquals("电影", playlistSourceName("电影", "动画/合集"))
        assertEquals("合集", playlistSourceName(null, "动画/合集"))
        assertEquals("合集", playlistSourceName("   ", "动画/合集"))
        assertEquals("合集", playlistSourceName(null, "合集"))
        assertEquals("", playlistSourceName(null, ""))
    }
}
