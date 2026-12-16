/*
[INPUT]: 依赖 JUnit 4；依赖主源码 ui.components（exportableM3uEntries、suggestedM3uPlaylistExportFileName、createM3uPlaylistExportPayload）与 domain（M3uEntry、M3uPlaylistPolicy）
[OUTPUT]: 导出 M3uPlaylistExportControllerTest（可导出条目过滤、空条目返回 null、建议文件名规则与载荷快照测试）
[POS]: ui/components 的公共 M3U 导出控制器单元测试。锁定空白/控制字符 URI 过滤、条目顺序与数量、建议文件名复用 M3uPlaylistPolicy 规则。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.components

import com.liyifan.oneframe.domain.M3uEntry
import com.liyifan.oneframe.domain.M3uPlaylistPolicy
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class M3uPlaylistExportControllerTest {
    private val utc: TimeZone = TimeZone.getTimeZone("UTC")

    @Test
    fun exportable_entries_filter_blank_and_control_uris_keeping_order() {
        val entries = listOf(
            M3uEntry(title = "一", uri = "content://media/1"),
            M3uEntry(title = "空白", uri = "   "),
            M3uEntry(title = "二", uri = "content://media/2"),
            M3uEntry(title = "控制", uri = "content://media/\n3"),
        )
        assertEquals(
            listOf(
                M3uEntry(title = "一", uri = "content://media/1"),
                M3uEntry(title = "二", uri = "content://media/2"),
            ),
            exportableM3uEntries(entries),
        )
    }

    @Test
    fun payload_is_null_when_no_exportable_entries_remain() {
        assertNull(
            createM3uPlaylistExportPayload(
                entries = listOf(
                    M3uEntry(title = "空白", uri = ""),
                    M3uEntry(title = "控制", uri = "content://media/\t1"),
                ),
                suggestedFileName = "x.m3u8",
            ),
        )
        assertNull(
            createM3uPlaylistExportPayload(
                entries = emptyList(),
                suggestedFileName = "x.m3u8",
            ),
        )
    }

    @Test
    fun payload_filters_entries_and_keeps_suggested_file_name() {
        val payload = createM3uPlaylistExportPayload(
            entries = listOf(
                M3uEntry(title = "第一集", uri = "content://media/1", durationMs = 12_500L),
                M3uEntry(title = "无效", uri = " "),
                M3uEntry(title = "第二集", uri = "content://media/2", durationMs = -1L),
            ),
            suggestedFileName = "我的收藏_20261217_1200.m3u8",
        )!!
        assertEquals(2, payload.entries.size)
        assertEquals("我的收藏_20261217_1200.m3u8", payload.suggestedFileName)
        assertEquals(
            "#EXTM3U\n#EXTINF:12,第一集\ncontent://media/1\n#EXTINF:-1,第二集\ncontent://media/2\n",
            M3uPlaylistPolicy.buildM3u(payload.entries),
        )
    }

    @Test
    fun suggested_file_name_sanitizes_source_name_with_given_time_zone() {
        assertEquals(
            "我的收藏测试_19700101_0000.m3u8",
            suggestedM3uPlaylistExportFileName(
                sourceName = "我的收藏/测试",
                nowMs = 0L,
                timeZone = utc,
            ),
        )
        assertEquals(
            M3uPlaylistPolicy.suggestedFileName("播放历史", 1_766_000_000_000L, utc),
            suggestedM3uPlaylistExportFileName("播放历史", 1_766_000_000_000L, utc),
        )
    }
}
