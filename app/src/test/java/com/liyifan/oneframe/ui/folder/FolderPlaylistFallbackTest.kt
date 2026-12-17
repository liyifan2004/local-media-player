/*
[INPUT]: 依赖 JUnit 4；依赖主源码 ui.folder（M3uEntry、matchPlaylistToLibrary、pendingPlaylistImportFor、PlaylistImportQueue、PendingPlaylistImport）与 data.MediaItemEntity、domain.MediaType
[OUTPUT]: 导出 FolderPlaylistFallbackTest（文件名兜底匹配、精确 URI 不重复计数、关闭兜底、未匹配标题摘要与待确认字段传递）
[POS]: ui/folder 的 M3U 导入兜底匹配单元测试。锁定外部设备产生的 M3U 按文件名/标题二级匹配、未匹配标题最多保留 5 条摘要以及文件名命中计数。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.folder

import com.liyifan.oneframe.data.MediaItemEntity
import com.liyifan.oneframe.domain.M3uEntry
import com.liyifan.oneframe.domain.MediaType
import org.junit.Assert.assertEquals
import org.junit.Test

class FolderPlaylistFallbackTest {
    private fun media(
        id: Long,
        uri: String,
        fileName: String,
        relativePath: String = fileName,
    ): MediaItemEntity = MediaItemEntity(
        id = id,
        folderId = 1L,
        uri = uri,
        title = "Title $id",
        fileName = fileName,
        mediaType = MediaType.VIDEO,
        durationMs = 1_000L,
        sizeBytes = 100L,
        relativePath = relativePath,
        parentPath = "",
        addedAt = id,
    )

    @Test
    fun matches_unmatched_uri_by_file_name_or_title_and_lists_unmatched_titles() {
        val library = listOf(
            media(1L, "content://media/1", "ep2.mp4", "Season/ep2.mp4"),
            media(2L, "content://media/2", "other.mkv"),
        )
        val entries = listOf(
            M3uEntry("ep2", "file:///other/device/ep2.mp4"),
            M3uEntry("other", "file:///other/device/unknown.bin"),
            M3uEntry("Missing", "file:///other/device/missing.mp4"),
        )
        val queue = matchPlaylistToLibrary(entries, library)
        assertEquals(listOf(1L, 2L), queue.mediaIds)
        assertEquals(2, queue.fileNameMatchedCount)
        assertEquals(1, queue.unmatchedCount)
        assertEquals(0, queue.duplicateCount)
        assertEquals(listOf("Missing"), queue.unmatchedTitles)
    }

    @Test
    fun exact_uri_match_is_not_counted_as_file_name_fallback() {
        val library = listOf(media(10L, "content://a", "a.mp4"))
        val entries = listOf(M3uEntry("A", "content://a"))
        val queue = matchPlaylistToLibrary(entries, library)
        assertEquals(listOf(10L), queue.mediaIds)
        assertEquals(0, queue.fileNameMatchedCount)
    }

    @Test
    fun disabling_file_name_fallback_keeps_exact_uri_matching_only() {
        val library = listOf(media(10L, "content://a", "a.mp4"))
        val entries = listOf(M3uEntry("a.mp4", "file:///other/a.mp4"))
        val queue = matchPlaylistToLibrary(entries, library, allowFileNameFallback = false)
        assertEquals(emptyList<Long>(), queue.mediaIds)
        assertEquals(1, queue.unmatchedCount)
        assertEquals(0, queue.fileNameMatchedCount)
    }

    @Test
    fun duplicate_file_name_matches_are_counted_once() {
        val library = listOf(media(10L, "content://a", "a.mp4"))
        val entries = listOf(
            M3uEntry("a", "file:///x/a.mp4"),
            M3uEntry("a again", "file:///y/a.mp4"),
        )
        val queue = matchPlaylistToLibrary(entries, library)
        assertEquals(listOf(10L), queue.mediaIds)
        assertEquals(1, queue.fileNameMatchedCount)
        assertEquals(1, queue.duplicateCount)
        assertEquals(0, queue.unmatchedCount)
    }

    @Test
    fun pending_import_carries_fallback_count_and_unmatched_title_preview() {
        val entries = (1..7).map { index -> M3uEntry("Missing $index", "file:///x/missing-$index.mp4") }
        val queue = PlaylistImportQueue(
            mediaIds = listOf(5L),
            unmatchedCount = 7,
            duplicateCount = 0,
            fileNameMatchedCount = 1,
            unmatchedTitles = entries.take(MAX_UNMATCHED_TITLE_PREVIEW).map { it.title },
        )
        val pending = pendingPlaylistImportFor(queue)!!
        assertEquals(5L, pending.firstMediaId)
        assertEquals(1, pending.fileNameMatchedCount)
        assertEquals(5, pending.unmatchedTitles.size)
        assertEquals(7, pending.unmatchedCount)
    }
}
