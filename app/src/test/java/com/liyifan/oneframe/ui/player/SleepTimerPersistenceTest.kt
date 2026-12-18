/*
[INPUT]: 依赖 JUnit 4、java.io.File、test/testing.KotlinSourceScanner 与主源码同包 SleepTimerPersistence
[OUTPUT]: 导出 SleepTimerPersistenceTest（elapsedRealtime 与 wall-clock 截止时间往返换算、已过期判定与剩余时间夹取、睡眠定时偏好惰性获取源码门禁）
[POS]: ui/player 睡眠定时持久化纯规则单元测试。锁定 wall-clock 截止时间在进程重建与设备重启后的恢复换算边界。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import com.liyifan.oneframe.testing.KotlinSourceScanner
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SleepTimerPersistenceTest {

    @Test
    fun elapsedDeadlineRoundTripsThroughWallClock() {
        val nowElapsed = 5_000L
        val nowWall = 1_700_000_000_000L
        val deadlineElapsed = nowElapsed + 15 * 60_000L
        val wallDeadline = SleepTimerPersistence.wallDeadlineFromElapsed(
            deadlineElapsedRealtimeMs = deadlineElapsed,
            nowElapsedRealtimeMs = nowElapsed,
            nowWallMs = nowWall,
        )
        assertEquals(nowWall + 15 * 60_000L, wallDeadline)

        // 设备重启后 elapsedRealtime 归零，但 wall-clock 仍可换算为新的 elapsed 截止点。
        val restoredElapsed = SleepTimerPersistence.elapsedDeadlineFromWall(
            wallDeadlineMs = wallDeadline,
            nowElapsedRealtimeMs = 20_000L,
            nowWallMs = nowWall + 5 * 60_000L,
        )
        assertEquals(20_000L + 10 * 60_000L, restoredElapsed)
    }

    @Test
    fun expiredWallDeadlineReturnsNull() {
        val wallDeadline = 1_700_000_000_000L
        assertNull(
            SleepTimerPersistence.elapsedDeadlineFromWall(
                wallDeadlineMs = wallDeadline,
                nowElapsedRealtimeMs = 42L,
                nowWallMs = wallDeadline + 1L,
            ),
        )
        assertNull(
            SleepTimerPersistence.elapsedDeadlineFromWall(
                wallDeadlineMs = wallDeadline,
                nowElapsedRealtimeMs = 42L,
                nowWallMs = wallDeadline,
            ),
        )
    }

    @Test
    fun alreadyPastElapsedDeadlineClampsToZeroRemaining() {
        val wallDeadline = SleepTimerPersistence.wallDeadlineFromElapsed(
            deadlineElapsedRealtimeMs = 1_000L,
            nowElapsedRealtimeMs = 5_000L,
            nowWallMs = 10_000L,
        )
        assertEquals(10_000L, wallDeadline)
        assertEquals(0L, SleepTimerPersistence.remainingMsFromWallDeadline(wallDeadline, 12_345L))
    }

    @Test
    fun shared_preferences_storage_is_lazy_and_does_not_read_disk_in_constructor() {
        val workingDir = File(System.getProperty("user.dir") ?: ".").absoluteFile
        val mainJavaDir = KotlinSourceScanner.resolveMainJavaDir(workingDir)
        val storage = KotlinSourceScanner.maskNonCode(
            File(mainJavaDir, "com/liyifan/oneframe/ui/player/SleepTimerPersistence.kt")
                .readText(Charsets.UTF_8),
        )
        assertTrue(
            "睡眠定时存储必须复用 DeferredSharedPreferences 惰性句柄",
            storage.contains("private val preferences = DeferredSharedPreferences(context, PREFERENCES_NAME)"),
        )
        assertFalse(
            "构造期不得同步调用 getSharedPreferences 读取磁盘",
            storage.contains("getSharedPreferences("),
        )
        val deferred = KotlinSourceScanner.maskNonCode(
            File(mainJavaDir, "com/liyifan/oneframe/ui/player/PlayerPreferenceStores.kt")
                .readText(Charsets.UTF_8),
        )
        assertTrue(
            "DeferredSharedPreferences 薄适配必须转发到 AppPreferences 惰性封装",
            deferred.contains("private val preferences = AppPreferences(context, fileName, PLAYER_PREFERENCES_TAG)") &&
                deferred.contains("private val fileName: String") &&
                !deferred.contains("getSharedPreferences("),
        )
        assertTrue(
            "DeferredSharedPreferences 必须向睡眠定时存储暴露 contains 与 getInt 能力",
            deferred.contains("fun contains(key: String): Boolean") &&
                deferred.contains("fun getInt(key: String, defaultValue: Int): Int"),
        )
    }
}
