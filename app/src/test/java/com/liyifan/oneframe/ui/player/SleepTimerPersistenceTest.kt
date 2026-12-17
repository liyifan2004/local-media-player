/*
[INPUT]: 依赖 JUnit 4 与主源码同包 SleepTimerPersistence
[OUTPUT]: 导出 SleepTimerPersistenceTest（elapsedRealtime 与 wall-clock 截止时间往返换算、已过期判定与剩余时间夹取）
[POS]: ui/player 睡眠定时持久化纯规则单元测试。锁定 wall-clock 截止时间在进程重建与设备重启后的恢复换算边界。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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
}
