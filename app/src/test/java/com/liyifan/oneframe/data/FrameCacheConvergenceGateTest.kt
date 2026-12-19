/*
[INPUT]: 依赖 JUnit 4、java.io.File 与 test.testing.KotlinSourceScanner；读取主源码 data/FrameCache.kt、data/ThumbnailStore.kt 与 ui/player/PlayerSeekPreview.kt
[OUTPUT]: 导出 FrameCacheConvergenceGateTest（两套帧缓存共享内核接线门禁：不直接构造 MediaMetadataRetriever/LruCache、共享抽帧解码与 OOM 捕获、createRetriever 绑定失败先释放再抛出、目录名与上限常量不变、SeekPreviewDiskCache 委托共享磁盘内核）
[POS]: test/data 的 ENG-10 共享帧提取/缓存源码门禁。锁定 ThumbnailStore 与 PlayerSeekPreview 只保留策略参数，基础设施唯一来源于 FrameCache。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.data

import com.liyifan.oneframe.testing.KotlinSourceScanner
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class FrameCacheConvergenceGateTest {
    private val workingDir: File = File(System.getProperty("user.dir") ?: ".").absoluteFile
    private val mainJavaDir: File by lazy { KotlinSourceScanner.resolveMainJavaDir(workingDir) }

    private fun rawSource(relativePath: String): String = File(mainJavaDir, "com/liyifan/oneframe/$relativePath").readText(Charsets.UTF_8)

    private fun code(relativePath: String): String = KotlinSourceScanner.maskNonCode(rawSource(relativePath))

    @Test
    fun thumbnail_and_seek_preview_share_frame_extraction_and_memory_cache() {
        val thumbnail = code("data/ThumbnailStore.kt")
        val seekPreview = code("ui/player/PlayerSeekPreview.kt")
        listOf("ThumbnailStore.kt" to thumbnail, "PlayerSeekPreview.kt" to seekPreview).forEach { (name, source) ->
            assertFalse(
                "$name 不得直接构造 MediaMetadataRetriever()，统一走 MediaFrameExtractor",
                source.contains("MediaMetadataRetriever()"),
            )
            assertFalse(
                "$name 不得直接定义 LruCache，统一走 FrameMemoryCache",
                source.contains("LruCache<") || source.contains("object : LruCache"),
            )
            assertFalse(
                "$name 不得直接调用 Bitmap.createScaledBitmap，统一走 MediaFrameExtractor 缩放",
                source.contains("createScaledBitmap("),
            )
        }
        assertTrue(
            "ThumbnailStore 必须使用共享内存/磁盘内核与抽帧器",
            thumbnail.contains("FrameMemoryCache<String>") &&
                thumbnail.contains("FrameDiskCache.") &&
                thumbnail.contains("MediaFrameExtractor."),
        )
        assertTrue(
            "PlayerSeekPreview 必须使用共享内存/磁盘内核与抽帧器",
            seekPreview.contains("FrameMemoryCache<Long>") &&
                seekPreview.contains("FrameDiskCache.") &&
                seekPreview.contains("MediaFrameExtractor."),
        )
        assertTrue(
            "SeekPreviewDiskCache 统计/清理/淘汰委托 FrameDiskCache",
            seekPreview.contains("FrameDiskCache.usage(") &&
                seekPreview.contains("FrameDiskCache.clearRecursive(") &&
                seekPreview.contains("FrameDiskCache.trimToLimits("),
        )
    }

    @Test
    fun frame_cache_kernel_keeps_ooms_degradation_and_release() {
        val cacheRaw = rawSource("data/FrameCache.kt")
        val cache = code("data/FrameCache.kt")
        val callers = rawSource("data/ThumbnailStore.kt") + rawSource("ui/player/PlayerSeekPreview.kt")
        assertTrue(
            "共享抽帧/解码内核必须捕获 OutOfMemoryError 并经调用方记录内存不足日志",
            Regex("""catch\s*\(\s*\w+\s*:\s*OutOfMemoryError\s*\)""").findAll(cache).count() >= 5 &&
                (cacheRaw + callers).contains("内存不足"),
        )
        assertTrue(
            "共享抽帧内核必须使用缩放抽帧 API 与降档回调",
            cache.contains("getScaledFrameAtTime(") &&
                cache.contains("getFrameAtTime(") &&
                cache.contains("fallbackBounds(target)"),
        )
        assertTrue(
            "共享内核必须统一释放 MediaMetadataRetriever 并捕获释放异常",
            cache.contains("fun releaseSafely(") && cache.contains("retriever.release()"),
        )
        assertTrue(
            "createRetriever 必须经 bindOrRelease 在 setDataSource 失败时先安全释放再抛出",
            cache.contains("fun createRetriever(") &&
                cache.contains("bindOrRelease(") &&
                cache.contains("bind = { retriever -> retriever.setDataSource(context, uri) }") &&
                cache.contains("release = { retriever -> releaseSafely(retriever) }") &&
                cache.contains("catch (error: Throwable)") &&
                cache.contains("release(resource)") &&
                cache.contains("throw error") &&
                !cache.contains("MediaMetadataRetriever().also { retriever -> retriever.setDataSource(context, uri) }"),
        )
        assertTrue(
            "共享内核必须保留 SHA-1 命名、RGB 采样与 JPEG 落盘入口",
            cache.contains("MessageDigest.getInstance(HASH_ALGORITHM)") &&
                cache.contains("BitmapFactory.Options") &&
                cache.contains("Bitmap.CompressFormat.JPEG"),
        )
    }

    @Test
    fun cache_directory_names_limits_and_preview_policy_constants_stay_unchanged() {
        val thumbnailRaw = rawSource("data/ThumbnailStore.kt")
        val framePolicyRaw = rawSource("data/ThumbnailFramePolicy.kt")
        val seekRaw = rawSource("ui/player/PlayerSeekPreview.kt")
        assertTrue(
            "thumbnails 目录名、16MB 内存预算、1 秒关键帧与 128MB 策略保持",
            thumbnailRaw.contains("File(appContext.cacheDir, \"thumbnails\")") &&
                thumbnailRaw.contains("MEMORY_CACHE_BYTES = 16 * 1024 * 1024") &&
                framePolicyRaw.contains("FIRST_FRAME_TIME_US: Long = 1_000_000L") &&
                thumbnailRaw.contains("CACHE_FILE_SUFFIX = \".jpg\"") &&
                thumbnailRaw.contains("JPEG_QUALITY = 82") &&
                thumbnailRaw.contains("ThumbnailCachePolicy.filesToEvict("),
        )
        assertTrue(
            "seek_previews 目录名、64MB/2048 文件上限、16 次写入裁剪与 8MB 内存预算保持",
            seekRaw.contains("DIRECTORY_NAME: String = \"seek_previews\"") &&
                seekRaw.contains("MAX_BYTES: Long = 64L * 1024L * 1024L") &&
                seekRaw.contains("MAX_FILES: Int = 2048") &&
                seekRaw.contains("TRIM_EVERY_WRITES: Int = 16") &&
                seekRaw.contains("PREVIEW_MEMORY_BUDGET_BYTES: Int = 8 * 1024 * 1024") &&
                seekRaw.contains("inPreferredConfig = Bitmap.Config.RGB_565") &&
                seekRaw.contains("quality = 84"),
        )
    }
}
