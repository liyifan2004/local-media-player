/*
[INPUT]: 依赖 JUnit 4 与 TemporaryFolder；依赖主源码 ui.player.SeekPreviewDiskCache
[OUTPUT]: 导出 SeekPreviewDiskCacheTest（目录大小统计、按最近修改时间裁剪到字节/文件上限、空子目录清理、清理结果与写入裁剪节流测试）
[POS]: ui/player 进度预览磁盘缓存策略的纯 JVM 单元测试，使用临时目录验证 seek_previews 缓存边界与清理行为。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class SeekPreviewDiskCacheTest {
    @get:Rule
    val tempFolder = TemporaryFolder()

    private companion object {
        const val T0: Long = 1_700_000_000_000L
    }

    private fun cacheDir(): File = tempFolder.newFolder("cache")

    private fun writeFrame(cacheDir: File, bucketDir: String, name: String, bytes: Int, modifiedAt: Long): File {
        val directory = File(SeekPreviewDiskCache.rootDirectory(cacheDir), bucketDir).apply { mkdirs() }
        val file = File(directory, name).apply { writeBytes(ByteArray(bytes) { 1 }) }
        file.setLastModified(modifiedAt)
        return file
    }

    @Test
    fun usage_of_missing_directory_is_zero() {
        val usage = SeekPreviewDiskCache.usage(cacheDir())
        assertEquals(0L, usage.bytes)
        assertEquals(0, usage.fileCount)
    }

    @Test
    fun usage_sums_nested_frame_files() {
        val cacheDir = cacheDir()
        writeFrame(cacheDir, "a", "0.jpg", 100, T0)
        writeFrame(cacheDir, "a", "1.jpg", 250, T0)
        writeFrame(cacheDir, "b", "0.jpg", 50, T0)
        val usage = SeekPreviewDiskCache.usage(cacheDir)
        assertEquals(400L, usage.bytes)
        assertEquals(3, usage.fileCount)
    }

    @Test
    fun trim_is_noop_when_within_limits() {
        val cacheDir = cacheDir()
        writeFrame(cacheDir, "a", "0.jpg", 100, T0)
        val result = SeekPreviewDiskCache.trim(cacheDir, maxBytes = 1_000L, maxFiles = 10)
        assertEquals(0, result.deletedFiles)
        assertEquals(0L, result.deletedBytes)
        assertEquals(1, SeekPreviewDiskCache.usage(cacheDir).fileCount)
    }

    @Test
    fun trim_evicts_oldest_files_until_byte_limit_met() {
        val cacheDir = cacheDir()
        val oldest = writeFrame(cacheDir, "a", "0.jpg", 400, T0)
        val middle = writeFrame(cacheDir, "b", "0.jpg", 400, T0 + 1_000L)
        val newest = writeFrame(cacheDir, "c", "0.jpg", 400, T0 + 2_000L)
        val result = SeekPreviewDiskCache.trim(cacheDir, maxBytes = 500L, maxFiles = 10)
        assertEquals(2, result.deletedFiles)
        assertEquals(800L, result.deletedBytes)
        assertFalse(oldest.exists())
        assertFalse(middle.exists())
        assertTrue(newest.exists())
        assertEquals(400L, SeekPreviewDiskCache.usage(cacheDir).bytes)
    }

    @Test
    fun trim_evicts_by_file_count_and_removes_empty_bucket_directories() {
        val cacheDir = cacheDir()
        writeFrame(cacheDir, "a", "0.jpg", 10, T0)
        writeFrame(cacheDir, "a", "1.jpg", 10, T0 + 1_000L)
        val kept = writeFrame(cacheDir, "b", "0.jpg", 10, T0 + 2_000L)
        val result = SeekPreviewDiskCache.trim(cacheDir, maxBytes = 1_000L, maxFiles = 1)
        assertEquals(2, result.deletedFiles)
        assertTrue(kept.exists())
        assertEquals(1, SeekPreviewDiskCache.usage(cacheDir).fileCount)
        assertFalse(File(SeekPreviewDiskCache.rootDirectory(cacheDir), "a").exists())
        assertTrue(File(SeekPreviewDiskCache.rootDirectory(cacheDir), "b").exists())
    }

    @Test
    fun clear_removes_all_files_and_bucket_directories_but_keeps_root() {
        val cacheDir = cacheDir()
        writeFrame(cacheDir, "a", "0.jpg", 100, T0)
        writeFrame(cacheDir, "b", "1.jpg", 200, T0)
        val result = SeekPreviewDiskCache.clear(cacheDir)
        assertTrue(result.isSuccess)
        assertEquals(300L, result.clearedBytes)
        assertEquals(2, result.clearedFiles)
        val root = SeekPreviewDiskCache.rootDirectory(cacheDir)
        assertTrue(root.exists())
        assertEquals(0, root.listFiles()?.size ?: 0)
        assertEquals(0L, SeekPreviewDiskCache.usage(cacheDir).bytes)
    }

    @Test
    fun clear_on_missing_directory_succeeds_with_zero_counts() {
        val result = SeekPreviewDiskCache.clear(cacheDir())
        assertTrue(result.isSuccess)
        assertEquals(0L, result.clearedBytes)
        assertEquals(0, result.clearedFiles)
    }

    @Test
    fun write_counter_triggers_trim_once_every_interval() {
        var triggers = 0
        repeat(SeekPreviewDiskCache.TRIM_EVERY_WRITES) {
            if (SeekPreviewDiskCache.recordWriteAndShouldTrim()) triggers++
        }
        assertEquals(1, triggers)
    }
}
