/*
[INPUT]: 依赖 JUnit 4；依赖主源码 ui.folder（PLAYLIST_IMPORT_FAILED_MESSAGE、PLAYLIST_IMPORT_MAX_BYTES、PLAYLIST_IMPORT_MIME_TYPES、PLAYLIST_IMPORT_NO_MATCH_MESSAGE、PLAYLIST_IMPORT_TOO_LARGE_MESSAGE、PlaylistImportQueue、matchPlaylistToLibrary、playlistImportSuccessMessage）；依赖 data.MediaItemEntity、domain.MediaType 与 domain.M3uPlaylistPolicy
[OUTPUT]: 导出 FolderPlaylistImportTest（导入 MIME、上限与文案常量、匹配媒体 id 队列顺序与解析集成测试）
[POS]: ui/folder 的单元测试。锁定 M3U 播放列表导入的文件选择 MIME 列表、读取上限、无匹配/过大/失败提示、成功数量文案与播放列表到媒体 id 的顺序映射去重规则。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.folder

import com.liyifan.oneframe.data.MediaItemEntity
import com.liyifan.oneframe.domain.M3uEntry
import com.liyifan.oneframe.domain.M3uPlaylistPolicy
import com.liyifan.oneframe.domain.MediaType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FolderPlaylistImportTest {
    private fun media(id: Long, uri: String): MediaItemEntity = MediaItemEntity(
        id = id,
        folderId = 1L,
        uri = uri,
        title = "媒体 $id",
        fileName = "media-$id.mp4",
        mediaType = MediaType.VIDEO,
        durationMs = 1_000L,
        sizeBytes = 100L,
        relativePath = "media-$id.mp4",
        parentPath = "",
        addedAt = id,
    )

    @Test
    fun mime_types_cover_m3u_variants_and_wildcard() {
        assertEquals(
            listOf(
                "audio/x-mpegurl",
                "application/x-mpegurl",
                "application/vnd.apple.mpegurl",
                "text/plain",
                "*/*",
            ),
            PLAYLIST_IMPORT_MIME_TYPES.toList(),
        )
    }

    @Test
    fun import_limits_and_messages_are_stable() {
        assertEquals(1_048_576, PLAYLIST_IMPORT_MAX_BYTES)
        assertEquals("读取播放列表失败，请重试", PLAYLIST_IMPORT_FAILED_MESSAGE)
        assertEquals("播放列表文件过大", PLAYLIST_IMPORT_TOO_LARGE_MESSAGE)
        assertEquals("播放列表中没有找到当前文件夹内的媒体", PLAYLIST_IMPORT_NO_MATCH_MESSAGE)
    }

    @Test
    fun success_message_reports_matched_unmatched_and_duplicate_counts() {
        assertEquals("已从播放列表匹配 3 个条目", playlistImportSuccessMessage(3, 0, 0))
        assertEquals(
            "已从播放列表匹配 2 个条目，另有 1 个条目未找到",
            playlistImportSuccessMessage(2, 1, 0),
        )
        assertEquals(
            "已从播放列表匹配 2 个条目，另有 1 个条目未找到，已跳过 2 个重复条目",
            playlistImportSuccessMessage(2, 1, 2),
        )
    }

    @Test
    fun match_maps_parsed_playlist_to_media_ids_in_playlist_order_with_trim_and_dedupe() {
        val entries = M3uPlaylistPolicy.parseM3u(
            listOf(
                "#EXTINF:1,Second",
                "content://b",
                "#EXTINF:2,Unknown",
                "content://x",
                "#EXTINF:3,First",
                " content://a ",
                "#EXTINF:4,Second duplicate",
                "content://b",
                "#EXTINF:5,Spaced",
                "content://c",
            ).joinToString("\n"),
        )
        val library = listOf(
            media(10L, "content://a"),
            media(20L, "content://b"),
            media(30L, " content://c "),
        )
        val queue = matchPlaylistToLibrary(entries, library)
        assertEquals(listOf(20L, 10L, 30L), queue.mediaIds)
        assertEquals(1, queue.unmatchedCount)
        assertEquals(1, queue.duplicateCount)
    }

    @Test
    fun match_with_empty_library_returns_no_ids_and_all_unmatched() {
        val entries = listOf(
            M3uEntry("A", "content://a"),
            M3uEntry("A duplicate", "content://a"),
        )
        val queue = matchPlaylistToLibrary(entries, emptyList())
        assertEquals(emptyList<Long>(), queue.mediaIds)
        assertEquals(2, queue.unmatchedCount)
        assertEquals(0, queue.duplicateCount)
        assertEquals(PlaylistImportQueue(emptyList(), 0, 0), matchPlaylistToLibrary(emptyList(), emptyList()))
    }

    @Test
    fun match_is_case_sensitive_and_ignores_blank_entries() {
        val entries = listOf(
            M3uEntry("Upper", "CONTENT://A"),
            M3uEntry("Blank", "  "),
            M3uEntry("Exact", "content://a"),
        )
        val queue = matchPlaylistToLibrary(entries, listOf(media(42L, "content://a")))
        assertEquals(listOf(42L), queue.mediaIds)
        assertEquals(2, queue.unmatchedCount)
        assertEquals(0, queue.duplicateCount)
        assertTrue(queue.mediaIds.isNotEmpty())
    }
}
