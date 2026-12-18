/*
[INPUT]: 依赖 JUnit 4、java.io.File 与 test/testing.KotlinSourceScanner；依赖 data.ThumbnailDecodePolicy/ThumbnailSize 与主源码 data/ThumbnailStore.kt、data/FrameCache.kt
[OUTPUT]: 导出 ThumbnailDecodePolicyTest（缩放目标尺寸、已知/未知源抽帧包围、OOM 降级阶梯、磁盘采样率纯规则测试与 ThumbnailStore/共享帧内核的缩放抽帧、采样解码与 OOM 捕获源码门禁）
[POS]: test/data 的缩略图解码尺寸与内存不足降级测试。锁定 4K/8K 视频不解码全尺寸与 OutOfMemoryError 降级不崩溃边界。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.data

import com.liyifan.oneframe.testing.KotlinSourceScanner
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ThumbnailDecodePolicyTest {
    @Test
    fun scaled_size_limits_target_width_and_preserves_aspect_ratio() {
        assertEquals(ThumbnailSize(480, 270), ThumbnailDecodePolicy.scaledSize(3840, 2160))
        assertEquals(ThumbnailSize(480, 270), ThumbnailDecodePolicy.scaledSize(8000, 4500))
        assertEquals(ThumbnailSize(480, 853), ThumbnailDecodePolicy.scaledSize(2160, 3840))
        assertEquals(ThumbnailSize(320, 240), ThumbnailDecodePolicy.scaledSize(320, 240))
        assertEquals(ThumbnailSize(480, 1), ThumbnailDecodePolicy.scaledSize(1000, 1))
        assertNull(ThumbnailDecodePolicy.scaledSize(0, 1080))
        assertNull(ThumbnailDecodePolicy.scaledSize(1920, 0))
        assertNull(ThumbnailDecodePolicy.scaledSize(1920, 1080, targetWidth = 0))
    }

    @Test
    fun frame_bounds_use_scaled_size_or_square_envelope_when_source_unknown() {
        assertEquals(
            ThumbnailSize(480, 270),
            ThumbnailDecodePolicy.frameBounds(3840, 2160),
        )
        assertEquals(
            ThumbnailSize(480, 480),
            ThumbnailDecodePolicy.frameBounds(0, 0),
        )
        assertEquals(
            ThumbnailSize(240, 240),
            ThumbnailDecodePolicy.frameBounds(0, 2160, targetWidth = 240),
        )
        assertEquals(
            ThumbnailSize(1, 1),
            ThumbnailDecodePolicy.frameBounds(0, 0, targetWidth = 0),
        )
    }

    @Test
    fun fallback_ladder_halves_width_until_minimum_then_stops() {
        assertEquals(240, ThumbnailDecodePolicy.fallbackWidth(480))
        assertEquals(120, ThumbnailDecodePolicy.fallbackWidth(240))
        assertNull(ThumbnailDecodePolicy.fallbackWidth(120))
        assertNull(ThumbnailDecodePolicy.fallbackWidth(239))
        assertNull(ThumbnailDecodePolicy.fallbackWidth(0))

        val first = ThumbnailDecodePolicy.fallbackFrameBounds(ThumbnailSize(480, 270))
        assertEquals(ThumbnailSize(240, 135), first)
        val second = first?.let { ThumbnailDecodePolicy.fallbackFrameBounds(it) }
        assertEquals(ThumbnailSize(120, 67), second)
        val third = second?.let { ThumbnailDecodePolicy.fallbackFrameBounds(it) }
        assertNull(third)
        assertNull(ThumbnailDecodePolicy.fallbackFrameBounds(ThumbnailSize(100, 100)))
    }

    @Test
    fun sample_size_keeps_decoded_width_at_least_target() {
        assertEquals(1, ThumbnailDecodePolicy.sampleSizeForWidth(480))
        assertEquals(1, ThumbnailDecodePolicy.sampleSizeForWidth(479))
        assertEquals(2, ThumbnailDecodePolicy.sampleSizeForWidth(960))
        assertEquals(4, ThumbnailDecodePolicy.sampleSizeForWidth(1920))
        assertEquals(8, ThumbnailDecodePolicy.sampleSizeForWidth(3840))
        assertEquals(16, ThumbnailDecodePolicy.sampleSizeForWidth(8000))
        assertEquals(1, ThumbnailDecodePolicy.sampleSizeForWidth(0))
        assertEquals(1, ThumbnailDecodePolicy.sampleSizeForWidth(1920, targetWidth = 0))
    }

    @Test
    fun thumbnail_store_uses_scaled_frames_and_catches_out_of_memory_errors() {
        val workingDir = File(System.getProperty("user.dir") ?: ".").absoluteFile
        val mainJavaDir = KotlinSourceScanner.resolveMainJavaDir(workingDir)
        val sources = KotlinSourceScanner.kotlinSources(mainJavaDir).associateBy {
            KotlinSourceScanner.relativePath(it, mainJavaDir)
        }
        val storeCode = sources.getValue("data/ThumbnailStore.kt").readText(Charsets.UTF_8)
        val kernelCode = sources.getValue("data/FrameCache.kt").readText(Charsets.UTF_8)
        val code = storeCode + "\n" + kernelCode
        assertTrue("视频抽帧必须使用缩放抽帧 API", kernelCode.contains("getScaledFrameAtTime("))
        assertTrue(
            "视频抽帧必须按降级阶梯重试",
            storeCode.contains("ThumbnailDecodePolicy.fallbackFrameBounds(target)"),
        )
        assertTrue(
            "磁盘与封面解码必须使用采样/缩放策略",
            storeCode.contains("ThumbnailDecodePolicy.sampleSizeForWidth(") &&
                storeCode.contains("ThumbnailDecodePolicy.scaledSize("),
        )
        assertTrue(
            "提取与解码路径必须捕获 OutOfMemoryError 并记录 AppLog",
            Regex("""catch\s*\(\s*\w+\s*:\s*OutOfMemoryError\s*\)""").findAll(code).count() >= 5 &&
                code.contains("内存不足"),
        )
    }
}
