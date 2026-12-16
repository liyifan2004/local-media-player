/*
[INPUT]: 依赖 JUnit 4；依赖主源码 domain.FrameStepPolicy
[OUTPUT]: 导出 FrameStepPolicyTest（帧率清洗、单帧时长、方向与多帧步进、边界夹取、未知时长与越界位置测试）
[POS]: domain 层视频逐帧步进纯规则的单元测试。锁定异常帧率回退、单帧毫秒精度与目标位置夹取边界。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class FrameStepPolicyTest {
    @Test
    fun sanitizeFrameRate_keeps_valid_values_including_boundaries() {
        assertEquals(30f, FrameStepPolicy.sanitizeFrameRate(30f), 0f)
        assertEquals(23.976f, FrameStepPolicy.sanitizeFrameRate(23.976f), 0f)
        assertEquals(FrameStepPolicy.MIN_FRAME_RATE, FrameStepPolicy.sanitizeFrameRate(1f), 0f)
        assertEquals(FrameStepPolicy.MAX_FRAME_RATE, FrameStepPolicy.sanitizeFrameRate(240f), 0f)
    }

    @Test
    fun sanitizeFrameRate_falls_back_to_30_for_missing_invalid_or_excessive() {
        assertEquals(30f, FrameStepPolicy.sanitizeFrameRate(null), 0f)
        assertEquals(30f, FrameStepPolicy.sanitizeFrameRate(0f), 0f)
        assertEquals(30f, FrameStepPolicy.sanitizeFrameRate(-1f), 0f)
        assertEquals(30f, FrameStepPolicy.sanitizeFrameRate(0.5f), 0f)
        assertEquals(30f, FrameStepPolicy.sanitizeFrameRate(Float.NaN), 0f)
        assertEquals(30f, FrameStepPolicy.sanitizeFrameRate(Float.POSITIVE_INFINITY), 0f)
        assertEquals(30f, FrameStepPolicy.sanitizeFrameRate(Float.NEGATIVE_INFINITY), 0f)
        assertEquals(30f, FrameStepPolicy.sanitizeFrameRate(240.1f), 0f)
        assertEquals(30f, FrameStepPolicy.sanitizeFrameRate(1000f), 0f)
    }

    @Test
    fun frameDurationMs_rounds_common_frame_rates() {
        assertEquals(33L, FrameStepPolicy.frameDurationMs(30f))
        assertEquals(40L, FrameStepPolicy.frameDurationMs(25f))
        assertEquals(17L, FrameStepPolicy.frameDurationMs(60f))
        assertEquals(42L, FrameStepPolicy.frameDurationMs(23.976f))
        assertEquals(4L, FrameStepPolicy.frameDurationMs(240f))
    }

    @Test
    fun frameDurationMs_uses_default_for_invalid_rate_and_never_below_one_ms() {
        assertEquals(33L, FrameStepPolicy.frameDurationMs(null))
        assertEquals(33L, FrameStepPolicy.frameDurationMs(0f))
        assertEquals(33L, FrameStepPolicy.frameDurationMs(-30f))
        assertEquals(33L, FrameStepPolicy.frameDurationMs(Float.NaN))
        assertEquals(33L, FrameStepPolicy.frameDurationMs(9999f))
        // 2000fps 超出 240 上限回退 30fps；240fps 为 1000/240≈4.17 取整 4ms。
        assertEquals(33L, FrameStepPolicy.frameDurationMs(2000f))
        assertEquals(4L, FrameStepPolicy.frameDurationMs(240f))
    }

    @Test
    fun stepTargetMs_moves_forward_and_backward_by_one_frame() {
        assertEquals(10_033L, FrameStepPolicy.stepTargetMs(10_000L, 60_000L, 1, 30f))
        assertEquals(9_967L, FrameStepPolicy.stepTargetMs(10_000L, 60_000L, -1, 30f))
        assertEquals(10_040L, FrameStepPolicy.stepTargetMs(10_000L, 60_000L, 1, 25f))
        assertEquals(9_960L, FrameStepPolicy.stepTargetMs(10_000L, 60_000L, -1, 25f))
        assertEquals(10_017L, FrameStepPolicy.stepTargetMs(10_000L, 60_000L, 1, 60f))
    }

    @Test
    fun stepTargetMs_supports_multiple_frames_and_zero_direction() {
        assertEquals(10_066L, FrameStepPolicy.stepTargetMs(10_000L, 60_000L, 2, 30f))
        assertEquals(9_934L, FrameStepPolicy.stepTargetMs(10_000L, 60_000L, -2, 30f))
        assertEquals(10_000L, FrameStepPolicy.stepTargetMs(10_000L, 60_000L, 0, 30f))
        assertEquals(10_000L, FrameStepPolicy.stepTargetMs(10_000L, 60_000L, 0, 60f))
    }

    @Test
    fun stepTargetMs_falls_back_to_30fps_for_unknown_or_invalid_rate() {
        assertEquals(10_033L, FrameStepPolicy.stepTargetMs(10_000L, 60_000L, 1, null))
        assertEquals(9_967L, FrameStepPolicy.stepTargetMs(10_000L, 60_000L, -1, 0f))
        assertEquals(10_033L, FrameStepPolicy.stepTargetMs(10_000L, 60_000L, 1, Float.NaN))
        assertEquals(10_033L, FrameStepPolicy.stepTargetMs(10_000L, 60_000L, 1, 999f))
    }

    @Test
    fun stepTargetMs_clamps_at_start_and_end() {
        assertEquals(0L, FrameStepPolicy.stepTargetMs(0L, 60_000L, -1, 30f))
        assertEquals(0L, FrameStepPolicy.stepTargetMs(10L, 60_000L, -1, 30f))
        assertEquals(33L, FrameStepPolicy.stepTargetMs(0L, 60_000L, 1, 30f))
        assertEquals(60_000L, FrameStepPolicy.stepTargetMs(60_000L, 60_000L, 1, 30f))
        assertEquals(59_967L, FrameStepPolicy.stepTargetMs(60_000L, 60_000L, -1, 30f))
        assertEquals(60_000L, FrameStepPolicy.stepTargetMs(59_990L, 60_000L, 1, 30f))
    }

    @Test
    fun stepTargetMs_treats_unknown_duration_as_unbounded_above_zero() {
        assertEquals(10_033L, FrameStepPolicy.stepTargetMs(10_000L, 0L, 1, 30f))
        assertEquals(9_967L, FrameStepPolicy.stepTargetMs(10_000L, 0L, -1, 30f))
        assertEquals(0L, FrameStepPolicy.stepTargetMs(0L, 0L, -1, 30f))
        assertEquals(10_033L, FrameStepPolicy.stepTargetMs(10_000L, -1L, 1, 30f))
        assertEquals(0L, FrameStepPolicy.stepTargetMs(5L, -1L, -1, 30f))
    }

    @Test
    fun stepTargetMs_handles_out_of_range_positions_and_huge_targets() {
        // 当前位置越界：低于 0 向正方向从 0 起算，高于时长向正/负方向夹取到时长。
        assertEquals(0L, FrameStepPolicy.stepTargetMs(-5_000L, 60_000L, 1, 30f))
        assertEquals(60_000L, FrameStepPolicy.stepTargetMs(70_000L, 60_000L, 1, 30f))
        assertEquals(60_000L, FrameStepPolicy.stepTargetMs(70_000L, 60_000L, -1, 30f))
        // 超大方向与超大位置不溢出。
        assertEquals(60_000L, FrameStepPolicy.stepTargetMs(10_000L, 60_000L, Int.MAX_VALUE, 30f))
        assertEquals(0L, FrameStepPolicy.stepTargetMs(10_000L, 60_000L, Int.MIN_VALUE, 30f))
        assertEquals(Long.MAX_VALUE, FrameStepPolicy.stepTargetMs(Long.MAX_VALUE, 0L, 1, 30f))
        assertEquals(0L, FrameStepPolicy.stepTargetMs(Long.MIN_VALUE, 0L, 1, 30f))
        // 零时长 + 越界位置仍保证结果非负。
        assertEquals(0L, FrameStepPolicy.stepTargetMs(-10L, 0L, -1, 30f))
    }
}
