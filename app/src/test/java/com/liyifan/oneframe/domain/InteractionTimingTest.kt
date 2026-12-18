/*
[INPUT]: 依赖 JUnit 4、domain.InteractionTiming 与 domain.PlayerControlMath
[OUTPUT]: 导出 InteractionTimingTest（交互时序常量值与 PlayerControlMath 长按常量引用一致性 2 个用例）
[POS]: test/domain 的交互时序 token 单测。锁定 HUD/自动隐藏/长按重复时长数值，并确认 PlayerControlMath 引用 InteractionTiming 单一真相源。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class InteractionTimingTest {
    @Test
    fun interaction_timings_match_expected_milliseconds() {
        assertEquals(350L, InteractionTiming.PressRepeatDelayMs)
        assertEquals(150L, InteractionTiming.PressRepeatIntervalMs)
        assertEquals(1_100L, InteractionTiming.HudVisibleMs)
        assertEquals(5_000L, InteractionTiming.ControlsAutoHideMs)
        assertEquals(3_000L, InteractionTiming.LockAutoHideMs)
    }

    @Test
    fun player_control_math_uses_interaction_timing_source() {
        assertEquals(InteractionTiming.PressRepeatDelayMs, PlayerControlMath.PRESS_REPEAT_DELAY_MS)
        assertEquals(InteractionTiming.PressRepeatIntervalMs, PlayerControlMath.PRESS_REPEAT_INTERVAL_MS)
    }
}
