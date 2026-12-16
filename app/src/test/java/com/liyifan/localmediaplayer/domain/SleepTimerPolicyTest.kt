/*
[INPUT]: 依赖 JUnit 4；依赖主源码 domain.SleepTimerPolicy、SleepTimerOption、SleepTimerState
[OUTPUT]: 导出 SleepTimerPolicyTest（定时停止截止时间、到期判断、倒计时格式化与播完当前停止测试）
[POS]: domain 层定时停止规则的单元测试。锁定定时选项、剩余时间不为负与显示格式。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.localmediaplayer.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SleepTimerPolicyTest {
    @Test
    fun start_timed_option_sets_deadline() {
        val state = SleepTimerPolicy.start(SleepTimerOption.THIRTY, nowElapsedRealtimeMs = 1_000L)
        assertEquals(SleepTimerOption.THIRTY, state.option)
        assertEquals(1_000L + 30 * 60_000L, state.deadlineElapsedRealtimeMs)
    }

    @Test
    fun start_end_of_current_has_no_deadline() {
        val state = SleepTimerPolicy.start(SleepTimerOption.END_OF_CURRENT, nowElapsedRealtimeMs = 1_000L)
        assertNull(state.deadlineElapsedRealtimeMs)
        assertTrue(SleepTimerPolicy.isEndOfCurrent(state))
        assertFalse(SleepTimerPolicy.isExpired(state, nowElapsedRealtimeMs = 999_999_999L))
    }

    @Test
    fun remaining_never_negative_and_expires_at_deadline() {
        val state = SleepTimerPolicy.start(SleepTimerOption.FIFTEEN, nowElapsedRealtimeMs = 0L)
        assertEquals(15 * 60_000L, SleepTimerPolicy.remainingMs(state, 0L))
        assertEquals(0L, SleepTimerPolicy.remainingMs(state, 15 * 60_000L + 5_000L))
        assertFalse(SleepTimerPolicy.isExpired(state, 15 * 60_000L - 1L))
        assertTrue(SleepTimerPolicy.isExpired(state, 15 * 60_000L))
        assertNull(SleepTimerPolicy.remainingMs(SleepTimerState(), 0L))
    }

    @Test
    fun format_remaining_uses_minutes_and_hours_with_ceiling_seconds() {
        assertEquals("15:00", SleepTimerPolicy.formatRemaining(15 * 60_000L))
        assertEquals("14:59", SleepTimerPolicy.formatRemaining(14 * 60_000L + 59_000L))
        assertEquals("00:01", SleepTimerPolicy.formatRemaining(200L))
        assertEquals("00:00", SleepTimerPolicy.formatRemaining(0L))
        assertEquals("1:00:00", SleepTimerPolicy.formatRemaining(60 * 60_000L))
        assertEquals("1:05:09", SleepTimerPolicy.formatRemaining(65 * 60_000L + 8_500L))
    }
}
