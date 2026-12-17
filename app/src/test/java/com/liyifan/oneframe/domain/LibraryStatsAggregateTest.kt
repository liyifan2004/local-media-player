/*
[INPUT]: 依赖 JUnit 4；依赖主源码 domain.LibraryStatsPolicy 及输入类型 FolderInput/LibraryTotalsInput/FolderTotalsInput
[OUTPUT]: 导出 LibraryStatsAggregateTest（computeAggregated 从 SQL 聚合值组装媒体库统计、缺失汇总补零、重复文件夹去重与同序排序测试）
[POS]: domain 层的媒体库聚合统计单元测试。锁定设置页轻量统计路径与逐条目 compute 的排序/夹取规则一致。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LibraryStatsAggregateTest {
    @Test
    fun computeAggregated_assembles_totals_and_sorts_folder_stats_like_compute() {
        val folders = listOf(
            FolderInput(1L, "B"),
            FolderInput(2L, "A"),
            FolderInput(3L, "Empty"),
            FolderInput(1L, "Duplicate"),
        )
        val totals = LibraryTotalsInput(
            totalCount = 5,
            videoCount = 3,
            audioCount = 2,
            totalSizeBytes = 1_000L,
        )
        val summaries = listOf(
            FolderTotalsInput(folderId = 2L, itemCount = 2, totalSizeBytes = 600L),
            FolderTotalsInput(folderId = 1L, itemCount = 2, totalSizeBytes = 600L),
            FolderTotalsInput(folderId = 99L, itemCount = 1, totalSizeBytes = 400L),
        )
        val stats = LibraryStatsPolicy.computeAggregated(folders, totals, summaries)
        assertEquals(5, stats.totalCount)
        assertEquals(3, stats.videoCount)
        assertEquals(2, stats.audioCount)
        assertEquals(1_000L, stats.totalSizeBytes)
        assertEquals(3, stats.folderCount)
        assertEquals(listOf("A", "B", "Empty"), stats.folders.map { it.folderName })
        assertEquals(
            listOf(2L, 1L, 3L),
            stats.folders.map { it.folderId },
        )
        assertEquals(0, stats.folders.last().itemCount)
        assertEquals(0L, stats.folders.last().totalSizeBytes)
    }

    @Test
    fun computeAggregated_clamps_negative_values_and_handles_empty() {
        val stats = LibraryStatsPolicy.computeAggregated(
            folders = emptyList(),
            totals = LibraryTotalsInput(-1, -1, -1, -50L),
            folderSummaries = listOf(FolderTotalsInput(1L, -3, -10L)),
        )
        assertTrue(stats.folders.isEmpty())
        assertEquals(0, stats.totalCount)
        assertEquals(0L, stats.totalSizeBytes)
    }
}
