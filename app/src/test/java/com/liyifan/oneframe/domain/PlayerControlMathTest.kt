/*
[INPUT]: 依赖 JUnit 4；依赖主源码 domain.PlayerControlMath
[OUTPUT]: 导出 PlayerControlMathTest（手势进度、边缘磁吸、亮度、音量与长按连续跳转时序计算规则测试）
[POS]: domain 层播放器手势计算的单元测试。锁定比例换算、方向、边界夹取、进度边缘磁吸与长按连续跳转阈值/间隔。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayerControlMathTest {
    @Test
    fun pressRepeat_constants_use_350ms_delay_and_150ms_interval() {
        assertEquals(350L, PlayerControlMath.PRESS_REPEAT_DELAY_MS)
        assertEquals(150L, PlayerControlMath.PRESS_REPEAT_INTERVAL_MS)
    }

    @Test
    fun shouldStartRepeating_only_at_or_after_delay_threshold() {
        assertFalse(PlayerControlMath.shouldStartRepeating(-1L))
        assertFalse(PlayerControlMath.shouldStartRepeating(0L))
        assertFalse(PlayerControlMath.shouldStartRepeating(PlayerControlMath.PRESS_REPEAT_DELAY_MS - 1L))
        assertTrue(PlayerControlMath.shouldStartRepeating(PlayerControlMath.PRESS_REPEAT_DELAY_MS))
        assertTrue(PlayerControlMath.shouldStartRepeating(PlayerControlMath.PRESS_REPEAT_DELAY_MS + 1L))
    }

    @Test
    fun stepsAfterHold_counts_repeats_after_initial_jump_at_exact_boundaries() {
        assertEquals(0L, PlayerControlMath.stepsAfterHold(-10L))
        assertEquals(0L, PlayerControlMath.stepsAfterHold(0L))
        assertEquals(0L, PlayerControlMath.stepsAfterHold(349L))
        assertEquals(1L, PlayerControlMath.stepsAfterHold(350L))
        assertEquals(1L, PlayerControlMath.stepsAfterHold(499L))
        assertEquals(2L, PlayerControlMath.stepsAfterHold(500L))
        assertEquals(2L, PlayerControlMath.stepsAfterHold(649L))
        assertEquals(3L, PlayerControlMath.stepsAfterHold(650L))
        assertEquals(5L, PlayerControlMath.stepsAfterHold(1000L))
    }

    @Test
    fun stepsAfterHold_matches_shouldStartRepeating_for_large_holds() {
        assertTrue(PlayerControlMath.shouldStartRepeating(10_000L))
        assertEquals(65L, PlayerControlMath.stepsAfterHold(10_000L))
        assertTrue(PlayerControlMath.stepsAfterHold(Long.MAX_VALUE) > 0L)
    }

    @Test
    fun seekTarget_moves_by_fraction_of_duration_and_clamps() {
        assertEquals(70_000L, PlayerControlMath.seekTargetMs(40_000L, 120_000L, 0.25f))
        assertEquals(0L, PlayerControlMath.seekTargetMs(10_000L, 120_000L, -0.5f))
        assertEquals(120_000L, PlayerControlMath.seekTargetMs(110_000L, 120_000L, 0.5f))
        assertEquals(0L, PlayerControlMath.seekTargetMs(10_000L, 0L, 0.5f))
    }

    @Test
    fun adjustBrightness_up_raises_down_lowers_and_clamps() {
        assertEquals(0.7f, PlayerControlMath.adjustBrightness(0.5f, -0.2f), 0.0001f)
        assertEquals(0.3f, PlayerControlMath.adjustBrightness(0.5f, 0.2f), 0.0001f)
        assertEquals(1f, PlayerControlMath.adjustBrightness(0.9f, -0.5f), 0.0001f)
        assertEquals(0.01f, PlayerControlMath.adjustBrightness(0.05f, 0.5f), 0.0001f)
    }

    @Test
    fun resolveDoubleTapAction_splits_screen_into_rewind_center_forward_zones() {
        assertEquals(DoubleTapAction.REWIND, PlayerControlMath.resolveDoubleTapAction(100f, 1000f))
        assertEquals(DoubleTapAction.REWIND, PlayerControlMath.resolveDoubleTapAction(249f, 1000f))
        assertEquals(DoubleTapAction.TOGGLE_PLAY, PlayerControlMath.resolveDoubleTapAction(250f, 1000f))
        assertEquals(DoubleTapAction.TOGGLE_PLAY, PlayerControlMath.resolveDoubleTapAction(500f, 1000f))
        assertEquals(DoubleTapAction.TOGGLE_PLAY, PlayerControlMath.resolveDoubleTapAction(750f, 1000f))
        assertEquals(DoubleTapAction.FORWARD, PlayerControlMath.resolveDoubleTapAction(751f, 1000f))
        assertEquals(DoubleTapAction.FORWARD, PlayerControlMath.resolveDoubleTapAction(900f, 1000f))
    }

    @Test
    fun adjustVolume_rounds_to_step_and_clamps() {
        assertEquals(7, PlayerControlMath.adjustVolumeIndex(5, -0.2f, 10))
        assertEquals(3, PlayerControlMath.adjustVolumeIndex(5, 0.2f, 10))
        assertEquals(10, PlayerControlMath.adjustVolumeIndex(9, -1f, 10))
        assertEquals(0, PlayerControlMath.adjustVolumeIndex(1, 1f, 10))
        assertEquals(0, PlayerControlMath.adjustVolumeIndex(3, -0.5f, 0))
    }


    @Test
    fun snapSeekFraction_snaps_near_edges_only() {
        assertEquals(0f, PlayerControlMath.snapSeekFraction(0.005f), 0.0001f)
        assertEquals(0f, PlayerControlMath.snapSeekFraction(0.012f), 0.0001f)
        assertEquals(1f, PlayerControlMath.snapSeekFraction(0.992f), 0.0001f)
        assertEquals(0.5f, PlayerControlMath.snapSeekFraction(0.5f), 0.0001f)
        assertEquals(0f, PlayerControlMath.snapSeekFraction(-1f), 0.0001f)
        assertEquals(1f, PlayerControlMath.snapSeekFraction(2f), 0.0001f)
        assertEquals(0f, PlayerControlMath.snapSeekFraction(Float.NaN), 0.0001f)
    }
}
