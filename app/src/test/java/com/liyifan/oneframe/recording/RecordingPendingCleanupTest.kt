/*
[INPUT]: 依赖 JUnit 4、java.io.File 与 test/testing.KotlinSourceScanner；依赖 recording.ScreenRecordingPolicy.remainingPendingUris 与主源码 OneFrameApplication.kt、recording/ScreenRecordingDevice.kt
[OUTPUT]: 导出 RecordingPendingCleanupTest（遗留 IS_PENDING 待清理集合移除幂等纯规则测试、应用启动后台 IO 执行清理与异常记录 AppLog 源码门禁）
[POS]: test/recording 的录屏遗留 IS_PENDING 条目启动清理测试。锁定应用启动即清理且并发新增 URI 不丢失、重复清理幂等等边界。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.recording

import com.liyifan.oneframe.testing.KotlinSourceScanner
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RecordingPendingCleanupTest {
    @Test
    fun remaining_pending_uris_removes_only_resolved_and_is_idempotent() {
        val current = setOf("content://media/video/1", "content://media/video/2", "content://media/video/3")
        val resolved = setOf("content://media/video/1", "content://media/video/3")
        val afterFirst = ScreenRecordingPolicy.remainingPendingUris(current, resolved)
        assertEquals(setOf("content://media/video/2"), afterFirst)
        assertEquals(
            "重复应用同一处置结果保持幂等",
            afterFirst,
            ScreenRecordingPolicy.remainingPendingUris(afterFirst, resolved),
        )
        assertEquals(
            "处置集合为空时保留全部当前条目",
            current,
            ScreenRecordingPolicy.remainingPendingUris(current, emptySet()),
        )
    }

    @Test
    fun remaining_pending_uris_preserves_concurrently_added_uris() {
        val currentDuringCleanup = setOf("content://media/video/1", "content://media/video/new")
        val resolvedFromSnapshot = setOf("content://media/video/1", "content://media/video/gone")
        assertEquals(
            setOf("content://media/video/new"),
            ScreenRecordingPolicy.remainingPendingUris(currentDuringCleanup, resolvedFromSnapshot),
        )
    }

    @Test
    fun app_startup_and_device_cleanup_are_background_idempotent_and_logged() {
        val workingDir = File(System.getProperty("user.dir") ?: ".").absoluteFile
        val mainJavaDir = KotlinSourceScanner.resolveMainJavaDir(workingDir)
        fun rawSource(path: String): String = KotlinSourceScanner.kotlinSources(mainJavaDir)
            .first { KotlinSourceScanner.relativePath(it, mainJavaDir) == path }
            .readText(Charsets.UTF_8)

        val applicationRaw = rawSource("OneFrameApplication.kt")
        val application = KotlinSourceScanner.maskNonCode(applicationRaw)
        val startupBlock = application.substringAfter("startupScope.launch")
        assertTrue(
            "应用启动必须经后台 IO 启动作用域调用 ScreenRecordingDevice.cleanupStalePendingOutputs",
            application.contains("Dispatchers.IO") &&
                startupBlock.contains("ScreenRecordingDevice(") &&
                startupBlock.contains("cleanupStalePendingOutputs()"),
        )
        assertTrue(
            "启动清理异常必须记录 AppLog",
            startupBlock.contains("ScreenRecordingDevice(") &&
                applicationRaw.contains("清理遗留 IS_PENDING 录屏条目失败") &&
                application.contains("AppLog.w(TAG"),
        )
        val deviceRaw = rawSource("recording/ScreenRecordingDevice.kt")
        val device = KotlinSourceScanner.maskNonCode(deviceRaw)
        assertTrue(
            "清理只按本次已处置集合更新当前待清理集合",
            device.contains("ScreenRecordingPolicy.remainingPendingUris(current, resolved)"),
        )
        assertTrue(
            "清理异常必须记录 AppLog 且不抛出",
            device.contains("catch (error: RuntimeException)") &&
                deviceRaw.contains("清理遗留 IS_PENDING 录屏条目失败"),
        )
    }
}
