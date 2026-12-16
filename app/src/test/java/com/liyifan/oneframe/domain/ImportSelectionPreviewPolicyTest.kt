/*
[INPUT]: 依赖 JUnit 4；依赖主源码 domain.ImportSelectionPreviewPolicy、MediaFolderTree、MediaCandidate、MediaType
[OUTPUT]: 导出 ImportSelectionPreviewPolicyTest（选中总大小累加与字节格式化的单元测试）
[POS]: domain 层的导入选择预览规则测试。锁定空选择、单/多选、父子归一去重、负大小夹取、根目录、无媒体文件夹与格式化边界。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class ImportSelectionPreviewPolicyTest {
    private fun candidate(
        fileName: String,
        directoryPath: String,
        sizeBytes: Long,
        mediaType: MediaType = MediaType.VIDEO,
    ): MediaCandidate = MediaCandidate(
        uri = "content://media/external/video/media/${fileName.hashCode()}",
        fileName = fileName,
        title = fileName.substringBeforeLast('.'),
        directoryPath = directoryPath,
        mediaType = mediaType,
        durationMs = 10_000L,
        sizeBytes = sizeBytes,
        dateModifiedMs = 1_000L,
    )

    private val samples = listOf(
        candidate("ep10.mp4", "Movies/Anime/Season1", 2_000L),
        candidate("ep2.mp4", "Movies/Anime/Season1", 3_000L),
        candidate("trailer.mp4", "Movies/Anime", 5_000L),
        candidate("song.mp3", "Music", 7_000L, MediaType.AUDIO),
        candidate("root.mp4", "", 11_000L),
    )

    @Test
    fun totalSelectedSizeBytes_returns_zero_for_empty_selection() {
        val root = MediaFolderTree.build(samples)
        assertEquals(0L, ImportSelectionPreviewPolicy.totalSelectedSizeBytes(root, emptySet()))
    }

    @Test
    fun totalSelectedSizeBytes_sums_single_folder_subtree() {
        val root = MediaFolderTree.build(samples)
        assertEquals(10_000L, ImportSelectionPreviewPolicy.totalSelectedSizeBytes(root, setOf("Movies/Anime")))
        assertEquals(5_000L, ImportSelectionPreviewPolicy.totalSelectedSizeBytes(root, setOf("Movies/Anime/Season1")))
        assertEquals(7_000L, ImportSelectionPreviewPolicy.totalSelectedSizeBytes(root, setOf("Music")))
    }

    @Test
    fun totalSelectedSizeBytes_sums_multiple_folders() {
        val root = MediaFolderTree.build(samples)
        val total = ImportSelectionPreviewPolicy.totalSelectedSizeBytes(root, setOf("Movies/Anime", "Music"))
        assertEquals(17_000L, total)
    }

    @Test
    fun totalSelectedSizeBytes_avoids_double_counting_nested_selection() {
        val root = MediaFolderTree.build(samples)
        val total = ImportSelectionPreviewPolicy.totalSelectedSizeBytes(
            root,
            setOf("Movies/Anime", "Movies/Anime/Season1", "Music"),
        )
        assertEquals(17_000L, total)
    }

    @Test
    fun totalSelectedSizeBytes_clamps_negative_media_size_to_zero() {
        val root = MediaFolderTree.build(
            listOf(
                candidate("ok.mp4", "Movies", 1_500L),
                candidate("negative.mp4", "Movies", -3_000L),
            ),
        )
        assertEquals(1_500L, ImportSelectionPreviewPolicy.totalSelectedSizeBytes(root, setOf("Movies")))
    }

    @Test
    fun totalSelectedSizeBytes_includes_everything_when_storage_root_selected() {
        val root = MediaFolderTree.build(samples)
        assertEquals(28_000L, ImportSelectionPreviewPolicy.totalSelectedSizeBytes(root, setOf("")))
    }

    @Test
    fun totalSelectedSizeBytes_returns_zero_for_folder_without_media_and_unknown_path() {
        val root = MediaFolderTree.build(
            listOf(
                candidate("a.mp4", "Movies/A", 1_000L),
                candidate("b.mp4", "Movies/B", 2_000L),
            ),
        )
        assertEquals(0L, ImportSelectionPreviewPolicy.totalSelectedSizeBytes(root, setOf("Empty")))
        assertEquals(0L, ImportSelectionPreviewPolicy.totalSelectedSizeBytes(root, setOf("Movies/Unknown")))
    }

    @Test
    fun formatSelectionSize_handles_zero_and_negative_bytes() {
        assertEquals("0 B", ImportSelectionPreviewPolicy.formatSelectionSize(0L))
        assertEquals("0 B", ImportSelectionPreviewPolicy.formatSelectionSize(-1L))
        assertEquals("0 B", ImportSelectionPreviewPolicy.formatSelectionSize(Long.MIN_VALUE))
    }

    @Test
    fun formatSelectionSize_formats_bytes_below_kilobyte_as_integer() {
        assertEquals("1 B", ImportSelectionPreviewPolicy.formatSelectionSize(1L))
        assertEquals("512 B", ImportSelectionPreviewPolicy.formatSelectionSize(512L))
        assertEquals("1023 B", ImportSelectionPreviewPolicy.formatSelectionSize(1023L))
    }

    @Test
    fun formatSelectionSize_formats_kilobytes_and_strips_trailing_zero() {
        assertEquals("1 KB", ImportSelectionPreviewPolicy.formatSelectionSize(1024L))
        assertEquals("1.5 KB", ImportSelectionPreviewPolicy.formatSelectionSize(1536L))
        assertEquals("2 KB", ImportSelectionPreviewPolicy.formatSelectionSize(2048L))
    }

    @Test
    fun formatSelectionSize_formats_megabytes_and_gigabytes() {
        assertEquals("1 MB", ImportSelectionPreviewPolicy.formatSelectionSize(1024L * 1024L))
        assertEquals("1.5 MB", ImportSelectionPreviewPolicy.formatSelectionSize(1024L * 1024L + 512L * 1024L))
        assertEquals("1 GB", ImportSelectionPreviewPolicy.formatSelectionSize(1024L * 1024L * 1024L))
        assertEquals(
            "1.5 GB",
            ImportSelectionPreviewPolicy.formatSelectionSize(1024L * 1024L * 1024L + 512L * 1024L * 1024L),
        )
    }

    @Test
    fun formatSelectionSize_promotes_units_when_rounding_reaches_next_unit() {
        assertEquals("1 MB", ImportSelectionPreviewPolicy.formatSelectionSize(1024L * 1024L - 1L))
        assertEquals("1 GB", ImportSelectionPreviewPolicy.formatSelectionSize(1024L * 1024L * 1024L - 1L))
    }

    @Test
    fun formatSelectionSize_keeps_large_values_in_gigabytes() {
        assertEquals(
            "2048 GB",
            ImportSelectionPreviewPolicy.formatSelectionSize(2L * 1024L * 1024L * 1024L * 1024L),
        )
    }
}
