/*
[INPUT]: 依赖 JUnit 4、java.io.File 与 test/testing.KotlinSourceScanner；依赖主源码 ui.folder（PLAYLIST_IMPORT_CONFIRM_NOTE、PLAYLIST_IMPORT_FAILED_MESSAGE、PLAYLIST_IMPORT_INVALID_MESSAGE、PLAYLIST_IMPORT_MAX_BYTES、PLAYLIST_IMPORT_MIME_TYPES、PLAYLIST_IMPORT_NO_MATCH_MESSAGE、PLAYLIST_IMPORT_TOO_LARGE_MESSAGE、isValidM3uDocument、PendingPlaylistImport、PlaylistImportQueue、matchPlaylistToLibrary、pendingPlaylistImportFor、playlistImportSummaryMessage、shouldConfirmPlaylistImport）与 ui/folder/FolderPlaylistImporter.kt 源码；依赖 data.MediaItemEntity、domain.MediaType 与 domain.M3uPlaylistPolicy
[OUTPUT]: 导出 FolderPlaylistImportTest（导入 MIME、上限与文案常量、确认条件、待确认数据转换、摘要文案、匹配媒体 id 队列顺序与解析集成测试、无匹配文案去 URI 术语与文件选择器启动守卫源码门禁）
[POS]: ui/folder 的单元测试。锁定 M3U 播放列表导入的文件选择 MIME 列表、读取上限、无匹配/过大/失败/无效提示、#EXTM3U 头校验、需确认条件、摘要文案与播放列表到媒体 id 的顺序映射去重规则。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.folder

import com.liyifan.oneframe.data.MediaItemEntity
import com.liyifan.oneframe.domain.M3uEntry
import com.liyifan.oneframe.domain.M3uPlaylistPolicy
import com.liyifan.oneframe.domain.MediaType
import com.liyifan.oneframe.testing.KotlinSourceScanner
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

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
        assertEquals("不是有效的 M3U/M3U8 播放列表", PLAYLIST_IMPORT_INVALID_MESSAGE)
    }

    @Test
    fun confirm_only_when_matched_non_empty_and_has_unmatched_or_duplicates() {
        assertFalse(shouldConfirmPlaylistImport(PlaylistImportQueue(listOf(1L, 2L), 0, 0)))
        assertTrue(shouldConfirmPlaylistImport(PlaylistImportQueue(listOf(1L, 2L), 1, 0)))
        assertTrue(shouldConfirmPlaylistImport(PlaylistImportQueue(listOf(1L, 2L), 0, 2)))
        assertTrue(shouldConfirmPlaylistImport(PlaylistImportQueue(listOf(1L), 1, 2)))
        assertFalse(shouldConfirmPlaylistImport(PlaylistImportQueue(emptyList(), 3, 1)))
    }

    @Test
    fun pending_import_maps_queue_and_returns_null_for_empty_match() {
        assertNull(pendingPlaylistImportFor(PlaylistImportQueue(emptyList(), 2, 0)))
        assertEquals(
            PendingPlaylistImport(
                mediaIds = listOf(7L, 3L),
                firstMediaId = 7L,
                matchedCount = 2,
                unmatchedCount = 1,
                duplicateCount = 2,
            ),
            pendingPlaylistImportFor(PlaylistImportQueue(listOf(7L, 3L), 1, 2)),
        )
    }

    @Test
    fun summary_message_lists_non_zero_counts_and_confirm_note() {
        assertEquals("确认后将按播放列表顺序播放已匹配条目", PLAYLIST_IMPORT_CONFIRM_NOTE)
        assertEquals("已匹配 3 个条目", playlistImportSummaryMessage(3, 0, 0))
        assertEquals(
            "已匹配 2 个条目\n另有 1 个未在当前文件夹找到",
            playlistImportSummaryMessage(2, 1, 0),
        )
        assertEquals(
            "已匹配 2 个条目\n已跳过 2 个重复条目",
            playlistImportSummaryMessage(2, 0, 2),
        )
        assertEquals(
            "已匹配 2 个条目\n另有 1 个未在当前文件夹找到\n已跳过 2 个重复条目",
            playlistImportSummaryMessage(2, 1, 2),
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

    @Test
    fun valid_m3u_document_requires_extm3u_header() {
        assertTrue(isValidM3uDocument("#EXTM3U\n#EXTINF:1,A\ncontent://a"))
        assertTrue(isValidM3uDocument("\uFEFF\n  #extm3u  \r\ncontent://a"))
        assertFalse(isValidM3uDocument("content://a\ncontent://b"))
        assertFalse(isValidM3uDocument(""))
        assertFalse(isValidM3uDocument("#EXTINF:1,A\ncontent://a"))
    }

    @Test
    fun no_match_hint_avoids_uri_jargon_in_both_languages() {
        val workingDir = File(System.getProperty("user.dir") ?: ".").absoluteFile
        val resDir = listOf(
            File(workingDir, "src/main/res"),
            File(workingDir, "app/src/main/res"),
        ).first { File(it, "values").isDirectory && File(it, "values-en").isDirectory }
        val zh = File(resDir, "values/strings_folder.xml").readText(Charsets.UTF_8)
        val en = File(resDir, "values-en/strings_folder.xml").readText(Charsets.UTF_8)
        val zhLine = zh.lines().first { it.contains("name=\"folder_playlist_import_no_match\"") }
        val enLine = en.lines().first { it.contains("name=\"folder_playlist_import_no_match\"") }
        assertTrue("中文导入提示不得暴露 URI 术语", !zhLine.contains("URI"))
        assertTrue("英文导入提示不得暴露 URI 术语", !enLine.contains("URI"))
        assertTrue("中文提示改为用户可懂的文件位置表述", zhLine.contains("文件位置"))
        assertTrue("英文提示改为用户可懂的文件位置表述", enLine.contains("file location"))
    }

    @Test
    fun playlist_picker_uses_app_initiated_external_launch_guard() {
        val workingDir = File(System.getProperty("user.dir") ?: ".").absoluteFile
        val mainJavaDir = KotlinSourceScanner.resolveMainJavaDir(workingDir)
        val code = KotlinSourceScanner.kotlinSources(mainJavaDir)
            .first { KotlinSourceScanner.relativePath(it, mainJavaDir) == "ui/folder/FolderPlaylistImporter.kt" }
            .let { KotlinSourceScanner.maskNonCode(it.readText(Charsets.UTF_8)) }
        assertTrue(
            "文件选择器必须使用叠加 FLAG_ACTIVITY_NO_USER_ACTION 的 AppInitiatedOpenDocumentContract",
            code.contains("AppInitiatedOpenDocumentContract") &&
                !code.contains("ActivityResultContracts.OpenDocument()"),
        )
        assertTrue(
            "选择器启动必须经 launchAppInitiatedExternalActivity 标记抑制自动画中画误暂停",
            Regex("""launchAppInitiatedExternalActivity\s*\{\s*launcher\.launch\(PLAYLIST_IMPORT_MIME_TYPES\)\s*\}""")
                .containsMatchIn(code),
        )
    }
}
