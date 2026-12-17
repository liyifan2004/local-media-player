/*
[INPUT]: 依赖 JUnit 4；依赖主源码 ui.folder（PLAYLIST_EXPORT_MIME_TYPE、playlistSourceName）
[OUTPUT]: 导出 FolderPlaylistExportTest（MIME 常量与来源文件夹名回退测试）
[POS]: ui/folder 的单元测试。锁定 M3U8 的 SAF MIME 与文件名来源回退规则。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.folder

import org.junit.Assert.assertEquals
import org.junit.Test

class FolderPlaylistExportTest {
    @Test
    fun mime_is_stable() {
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
