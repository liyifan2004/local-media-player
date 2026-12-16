/*
[INPUT]: 依赖 JUnit 4 断言与主源码 domain（FolderInput、MediaInput、FolderStats、LibraryStatsPolicy、MediaType）
[OUTPUT]: 导出 LibraryStatsPolicyTest（空库、混合音视频汇总、负数大小夹取、零条目文件夹、未知文件夹归属、文件夹排序与并列兜底、前 N 截取、重复文件夹 id 与总量一致测试）
[POS]: domain 层媒体库统计纯规则的单元测试。锁定总览计数、大小求和夹取、文件夹排序与未知 folderId 的处理边界。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LibraryStatsPolicyTest {
    @Test
    fun compute_empty_library_returns_zero_totals() {
        val stats = LibraryStatsPolicy.compute(folders = emptyList(), items = emptyList())

        assertEquals(0, stats.totalCount)
        assertEquals(0, stats.videoCount)
        assertEquals(0, stats.audioCount)
        assertEquals(0L, stats.totalSizeBytes)
        assertEquals(0, stats.folderCount)
        assertTrue(stats.folders.isEmpty())
        assertTrue(stats.topFolders().isEmpty())
    }

    @Test
    fun compute_aggregates_mixed_media_counts_and_sizes_per_folder() {
        val folders = listOf(
            FolderInput(id = 1L, name = "电影"),
            FolderInput(id = 2L, name = "音乐"),
        )
        val items = listOf(
            MediaInput(folderId = 1L, mediaType = MediaType.VIDEO, sizeBytes = 1_000L),
            MediaInput(folderId = 1L, mediaType = MediaType.AUDIO, sizeBytes = 300L),
            MediaInput(folderId = 2L, mediaType = MediaType.AUDIO, sizeBytes = 700L),
            MediaInput(folderId = 2L, mediaType = MediaType.AUDIO, sizeBytes = 0L),
        )

        val stats = LibraryStatsPolicy.compute(folders = folders, items = items)

        assertEquals(4, stats.totalCount)
        assertEquals(1, stats.videoCount)
        assertEquals(3, stats.audioCount)
        assertEquals(2_000L, stats.totalSizeBytes)
        assertEquals(2, stats.folderCount)
        val movieStats = stats.folders.first { it.folderId == 1L }
        val musicStats = stats.folders.first { it.folderId == 2L }
        assertEquals("电影", movieStats.folderName)
        assertEquals(2, movieStats.itemCount)
        assertEquals(1_300L, movieStats.totalSizeBytes)
        assertEquals("音乐", musicStats.folderName)
        assertEquals(2, musicStats.itemCount)
        assertEquals(700L, musicStats.totalSizeBytes)
    }

    @Test
    fun compute_clamps_negative_sizes_to_zero_in_totals_and_folders() {
        val folders = listOf(FolderInput(id = 1L, name = "异常大小"))
        val items = listOf(
            MediaInput(folderId = 1L, mediaType = MediaType.VIDEO, sizeBytes = -500L),
            MediaInput(folderId = 1L, mediaType = MediaType.VIDEO, sizeBytes = 250L),
            MediaInput(folderId = 1L, mediaType = MediaType.AUDIO, sizeBytes = -1L),
        )

        val stats = LibraryStatsPolicy.compute(folders = folders, items = items)

        assertEquals(3, stats.totalCount)
        assertEquals(2, stats.videoCount)
        assertEquals(1, stats.audioCount)
        assertEquals(250L, stats.totalSizeBytes)
        val folder = stats.folders.single()
        assertEquals(3, folder.itemCount)
        assertEquals(250L, folder.totalSizeBytes)
    }

    @Test
    fun compute_includes_zero_item_folders() {
        val folders = listOf(
            FolderInput(id = 1L, name = "空文件夹"),
            FolderInput(id = 2L, name = "有内容"),
        )
        val items = listOf(MediaInput(folderId = 2L, mediaType = MediaType.VIDEO, sizeBytes = 100L))

        val stats = LibraryStatsPolicy.compute(folders = folders, items = items)

        assertEquals(2, stats.folderCount)
        val emptyStats = stats.folders.first { it.folderId == 1L }
        assertEquals("空文件夹", emptyStats.folderName)
        assertEquals(0, emptyStats.itemCount)
        assertEquals(0L, emptyStats.totalSizeBytes)
    }

    @Test
    fun compute_counts_items_with_unknown_folder_only_in_totals() {
        val folders = listOf(FolderInput(id = 1L, name = "已知"))
        val items = listOf(
            MediaInput(folderId = 1L, mediaType = MediaType.VIDEO, sizeBytes = 400L),
            MediaInput(folderId = 999L, mediaType = MediaType.AUDIO, sizeBytes = 600L),
        )

        val stats = LibraryStatsPolicy.compute(folders = folders, items = items)

        assertEquals(2, stats.totalCount)
        assertEquals(1, stats.videoCount)
        assertEquals(1, stats.audioCount)
        assertEquals(1_000L, stats.totalSizeBytes)
        assertEquals(1, stats.folderCount)
        val folder = stats.folders.single()
        assertEquals(1, folder.itemCount)
        assertEquals(400L, folder.totalSizeBytes)
        assertEquals(1, stats.topFolders(limit = 5).sumOf { it.itemCount })
    }

    @Test
    fun compute_sorts_folders_by_size_then_count_then_natural_name_then_id() {
        val folders = listOf(
            FolderInput(id = 6L, name = "Same Name"),
            FolderInput(id = 7L, name = "Same Name"),
            FolderInput(id = 4L, name = "Season 10"),
            FolderInput(id = 5L, name = "Season 2"),
            FolderInput(id = 3L, name = "One Item"),
            FolderInput(id = 2L, name = "Two Items"),
            FolderInput(id = 1L, name = "Big"),
        )
        val items = listOf(
            MediaInput(folderId = 1L, mediaType = MediaType.VIDEO, sizeBytes = 500L),
            MediaInput(folderId = 1L, mediaType = MediaType.VIDEO, sizeBytes = 500L),
            MediaInput(folderId = 2L, mediaType = MediaType.VIDEO, sizeBytes = 200L),
            MediaInput(folderId = 2L, mediaType = MediaType.VIDEO, sizeBytes = 200L),
            MediaInput(folderId = 3L, mediaType = MediaType.VIDEO, sizeBytes = 400L),
            MediaInput(folderId = 4L, mediaType = MediaType.VIDEO, sizeBytes = 300L),
            MediaInput(folderId = 5L, mediaType = MediaType.VIDEO, sizeBytes = 300L),
            MediaInput(folderId = 6L, mediaType = MediaType.AUDIO, sizeBytes = 100L),
            MediaInput(folderId = 7L, mediaType = MediaType.AUDIO, sizeBytes = 100L),
        )

        val stats = LibraryStatsPolicy.compute(folders = folders, items = items)

        assertEquals(
            listOf(1L, 2L, 3L, 5L, 4L, 6L, 7L),
            stats.folders.map { it.folderId },
        )
        assertTrue(stats.folders.first().folderName == "Big")
    }

    @Test
    fun top_folders_uses_default_limit_and_rejects_non_positive_limit() {
        val folders = (1L..6L).map { id -> FolderInput(id = id, name = "Folder $id") }
        val items = folders.mapIndexed { index, folder ->
            MediaInput(
                folderId = folder.id,
                mediaType = MediaType.VIDEO,
                sizeBytes = (index + 1) * 100L,
            )
        }
        val stats = LibraryStatsPolicy.compute(folders = folders, items = items)

        assertEquals(3, stats.topFolders().size)
        assertEquals(listOf(6L, 5L, 4L), stats.topFolders().map { it.folderId })
        assertEquals(2, stats.topFolders(limit = 2).size)
        assertEquals(6, stats.topFolders(limit = 10).size)
        assertTrue(stats.topFolders(limit = 0).isEmpty())
        assertTrue(stats.topFolders(limit = -2).isEmpty())
    }

    @Test
    fun compute_deduplicates_repeated_folder_ids_keeping_first() {
        val folders = listOf(
            FolderInput(id = 1L, name = "First"),
            FolderInput(id = 1L, name = "Second"),
        )
        val items = listOf(MediaInput(folderId = 1L, mediaType = MediaType.AUDIO, sizeBytes = 50L))

        val stats = LibraryStatsPolicy.compute(folders = folders, items = items)

        assertEquals(1, stats.folderCount)
        val folder = stats.folders.single()
        assertEquals("First", folder.folderName)
        assertEquals(1, folder.itemCount)
        assertEquals(50L, folder.totalSizeBytes)
    }

    @Test
    fun folder_summaries_reconcile_with_library_totals() {
        val folders = listOf(
            FolderInput(id = 1L, name = "A"),
            FolderInput(id = 2L, name = "B"),
        )
        val items = listOf(
            MediaInput(folderId = 1L, mediaType = MediaType.VIDEO, sizeBytes = 120L),
            MediaInput(folderId = 1L, mediaType = MediaType.AUDIO, sizeBytes = 30L),
            MediaInput(folderId = 2L, mediaType = MediaType.AUDIO, sizeBytes = 80L),
            MediaInput(folderId = 404L, mediaType = MediaType.VIDEO, sizeBytes = 20L),
            MediaInput(folderId = 1L, mediaType = MediaType.VIDEO, sizeBytes = -10L),
        )

        val stats = LibraryStatsPolicy.compute(folders = folders, items = items)

        assertEquals(stats.totalCount, stats.videoCount + stats.audioCount)
        assertEquals(5, stats.totalCount)
        assertEquals(250L, stats.totalSizeBytes)
        assertEquals(230L, stats.folders.sumOf { it.totalSizeBytes })
        assertEquals(4, stats.folders.sumOf { it.itemCount })
        assertEquals(stats.totalSizeBytes - 20L, stats.folders.sumOf { it.totalSizeBytes })
    }
}
