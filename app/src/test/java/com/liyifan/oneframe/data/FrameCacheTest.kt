/*
[INPUT]: 依赖 JUnit 4、TemporaryFolder 与主源码 data.FrameDiskCache/MediaFrameExtractor；纯 JVM 临时目录测试
[OUTPUT]: 导出 FrameCacheTest（SHA-1 文件名与预览目录/桶文件命名、flat/recursive 文件收集与用量统计、平铺/递归清理语义、按最旧时间与字节/文件数上限淘汰、自定义策略淘汰、最大宽度等比高度计算、bindOrRelease 绑定失败先释放再原样抛出且释放异常不掩盖原始错误）
[POS]: test/data 的共享帧缓存内核纯 JVM 单测。锁定 thumbnails 与 seek_previews 两种目录布局共用的命名、统计、清理与淘汰行为，以及 retriever 绑定失败时的安全释放语义，不依赖 Android。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class FrameCacheTest {
    @get:Rule
    val tempFolder = TemporaryFolder()

    private companion object {
        const val T0: Long = 1_700_000_000_000L
    }

    private fun cacheRoot(): File = tempFolder.newFolder("cache")

    private fun writeFile(directory: File, name: String, bytes: Int, modifiedAt: Long): File {
        val file = File(directory, name)
        file.parentFile?.mkdirs()
        file.writeBytes(ByteArray(bytes) { 1 })
        file.setLastModified(modifiedAt)
        return file
    }

    @Test
    fun sha1_file_name_is_lowercase_hex_plus_suffix() {
        assertEquals(
            "a9993e364706816aba3e25717850c26c9cd0d89d.jpg",
            FrameDiskCache.sha1FileName("abc", ".jpg"),
        )
        assertEquals(
            "a9993e364706816aba3e25717850c26c9cd0d89d",
            FrameDiskCache.sha1FileName("abc", ""),
        )
    }

    @Test
    fun preview_naming_keeps_uri_hash_directory_and_bucket_file() {
        val uri = "content://media/external/video/media/42"
        assertEquals(uri.hashCode().toUInt().toString(16), FrameDiskCache.previewDirectoryName(uri))
        assertEquals("0.jpg", FrameDiskCache.previewFileName(0L))
        assertEquals("125.jpg", FrameDiskCache.previewFileName(125L))
    }

    @Test
    fun collect_files_supports_flat_and_recursive_modes() {
        val root = cacheRoot()
        val flat = writeFile(root, "a.jpg", 10, T0)
        writeFile(root, "note.txt", 5, T0)
        val nested = writeFile(File(root, "bucket"), "0.jpg", 20, T0)

        val flatFiles = FrameDiskCache.collectFiles(
            root = root,
            recursive = false,
            accept = { file -> file.name.endsWith(".jpg") },
        )
        assertEquals(listOf(flat.name), flatFiles.map { it.name })

        val recursiveFiles = FrameDiskCache.collectFiles(
            root = root,
            recursive = true,
            accept = { file -> file.name.endsWith(".jpg") },
        ).toSet()
        assertEquals(setOf(flat.name, nested.name), recursiveFiles.map { it.name }.toSet())
        assertTrue(FrameDiskCache.collectFiles(File(root, "missing"), recursive = true).isEmpty())
    }

    @Test
    fun usage_sums_nested_files_and_missing_directory_is_zero() {
        val root = cacheRoot()
        writeFile(root, "a/0.jpg", 100, T0)
        writeFile(root, "a/1.jpg", 250, T0)
        writeFile(root, "b/0.jpg", 50, T0)

        val usage = FrameDiskCache.usage(root = root, recursive = true)
        assertEquals(400L, usage.bytes)
        assertEquals(3, usage.fileCount)

        val flatUsage = FrameDiskCache.usage(
            root = root,
            recursive = false,
            accept = { file -> file.name.endsWith(".jpg") },
        )
        assertEquals(0L, flatUsage.bytes)
        assertEquals(0, flatUsage.fileCount)

        val missing = FrameDiskCache.usage(root = File(root, "missing"), recursive = true)
        assertEquals(0L, missing.bytes)
        assertEquals(0, missing.fileCount)
    }

    @Test
    fun clear_flat_removes_only_matching_files_and_keeps_directory() {
        val root = cacheRoot()
        val first = writeFile(root, "a.jpg", 100, T0)
        val second = writeFile(root, "b.jpg", 200, T0)
        val note = writeFile(root, "note.txt", 50, T0)
        val nested = writeFile(File(root, "nested"), "c.jpg", 75, T0)

        val result = FrameDiskCache.clearFlat(root) { file -> file.name.endsWith(".jpg") }
        assertTrue(result.isSuccess)
        assertEquals(300L, result.clearedBytes)
        assertEquals(2, result.clearedFiles)
        assertEquals(0, result.failedFiles)
        assertFalse(first.exists())
        assertFalse(second.exists())
        assertTrue(note.exists())
        assertTrue(nested.exists())
        assertTrue(root.exists())
    }

    @Test
    fun clear_flat_on_missing_directory_succeeds_with_zero_counts() {
        val result = FrameDiskCache.clearFlat(File(cacheRoot(), "missing"))
        assertTrue(result.isSuccess)
        assertEquals(0L, result.clearedBytes)
        assertEquals(0, result.clearedFiles)
    }

    @Test
    fun clear_recursive_removes_files_and_subdirectories_but_keeps_root() {
        val root = cacheRoot()
        writeFile(root, "a/0.jpg", 100, T0)
        writeFile(root, "b/1.jpg", 200, T0)

        val result = FrameDiskCache.clearRecursive(root)
        assertTrue(result.isSuccess)
        assertEquals(300L, result.clearedBytes)
        assertEquals(2, result.clearedFiles)
        assertTrue(root.exists())
        assertEquals(0, root.listFiles()?.size ?: 0)
    }

    @Test
    fun trim_to_limits_evicts_oldest_until_byte_and_file_limits_met() {
        val root = cacheRoot()
        val oldest = writeFile(File(root, "a"), "0.jpg", 400, T0)
        val middle = writeFile(File(root, "b"), "0.jpg", 400, T0 + 1_000L)
        val newest = writeFile(File(root, "c"), "0.jpg", 400, T0 + 2_000L)

        val byteResult = FrameDiskCache.trimToLimits(
            root = root,
            maxBytes = 500L,
            maxFiles = 10,
            recursive = true,
            pruneEmptyDirs = true,
        )
        assertEquals(2, byteResult.deletedFiles)
        assertEquals(800L, byteResult.deletedBytes)
        assertFalse(oldest.exists())
        assertFalse(middle.exists())
        assertTrue(newest.exists())
        assertFalse(File(root, "a").exists())
        assertTrue(File(root, "c").exists())

        val countRoot = tempFolder.newFolder("count-cache")
        writeFile(File(countRoot, "a"), "0.jpg", 10, T0)
        writeFile(File(countRoot, "a"), "1.jpg", 10, T0 + 1_000L)
        val kept = writeFile(File(countRoot, "b"), "0.jpg", 10, T0 + 2_000L)
        val countResult = FrameDiskCache.trimToLimits(
            root = countRoot,
            maxBytes = 1_000L,
            maxFiles = 1,
            recursive = true,
            pruneEmptyDirs = true,
        )
        assertEquals(2, countResult.deletedFiles)
        assertTrue(kept.exists())
        assertFalse(File(countRoot, "a").exists())
    }

    @Test
    fun trim_to_limits_is_noop_within_limits_or_negative_bounds() {
        val root = cacheRoot()
        val file = writeFile(root, "a.jpg", 100, T0)
        val within = FrameDiskCache.trimToLimits(root, maxBytes = 1_000L, maxFiles = 10, recursive = false)
        assertEquals(0, within.deletedFiles)
        assertEquals(0L, within.deletedBytes)
        assertTrue(file.exists())

        val negative = FrameDiskCache.trimToLimits(root, maxBytes = -1L, maxFiles = 10, recursive = false)
        assertEquals(0, negative.deletedFiles)
        assertTrue(file.exists())
    }

    @Test
    fun oldest_first_sorts_by_timestamp_then_path() {
        val root = cacheRoot()
        val b = writeFile(root, "b.jpg", 10, T0)
        val a = writeFile(root, "a.jpg", 10, T0)
        val newer = writeFile(root, "c.jpg", 10, T0 + 1L)
        assertEquals(listOf(a, b, newer), FrameDiskCache.oldestFirst(listOf(newer, b, a)))
    }

    @Test
    fun trim_selected_deletes_only_files_chosen_by_policy() {
        val root = cacheRoot()
        val oldest = writeFile(root, "oldest.jpg", 300, T0)
        val middle = writeFile(root, "middle.jpg", 300, T0 + 1_000L)
        val newest = writeFile(root, "newest.jpg", 300, T0 + 2_000L)
        val selected = FrameDiskCache.trimSelected(
            root = root,
            recursive = false,
            accept = { file -> file.name.endsWith(".jpg") },
            select = { files -> files.sortedBy { it.lastModified() }.take(2) },
        )
        assertEquals(2, selected.deletedFiles)
        assertEquals(600L, selected.deletedBytes)
        assertFalse(oldest.exists())
        assertFalse(middle.exists())
        assertTrue(newest.exists())
    }

    @Test
    fun scaled_height_for_max_width_preserves_aspect_and_clamps_to_one() {
        assertEquals(360, MediaFrameExtractor.scaledHeightForMaxWidth(1280, 720, 640))
        assertEquals(853, MediaFrameExtractor.scaledHeightForMaxWidth(1080, 1440, 640))
        assertEquals(1, MediaFrameExtractor.scaledHeightForMaxWidth(1000, 1, 640))
    }

    @Test
    fun bind_or_release_returns_bound_resource_without_releasing() {
        var released = false
        var bound = false
        val resource = MediaFrameExtractor.bindOrRelease(
            create = { "retriever" },
            bind = { bound = true },
            release = { released = true },
        )
        assertEquals("retriever", resource)
        assertTrue(bound)
        assertFalse("绑定成功不得提前释放", released)
    }

    @Test
    fun bind_or_release_releases_resource_before_rethrowing_bind_failure() {
        var released = false
        val failure = IllegalStateException("setDataSource failed")
        val thrown = runCatching {
            MediaFrameExtractor.bindOrRelease(
                create = { "retriever" },
                bind = { throw failure },
                release = { released = true },
            )
        }.exceptionOrNull()
        assertTrue(released)
        assertTrue("必须原样抛出 setDataSource 异常", thrown === failure)
    }

    @Test
    fun bind_or_release_does_not_mask_original_failure_when_release_also_fails() {
        var releaseAttempted = false
        val failure = IllegalArgumentException("network uri")
        val thrown = runCatching {
            MediaFrameExtractor.bindOrRelease(
                create = { "retriever" },
                bind = { throw failure },
                release = {
                    releaseAttempted = true
                    throw IllegalStateException("release failed")
                },
            )
        }.exceptionOrNull()
        assertTrue(releaseAttempted)
        assertTrue("释放异常不得掩盖原始绑定异常", thrown === failure)
    }
}
