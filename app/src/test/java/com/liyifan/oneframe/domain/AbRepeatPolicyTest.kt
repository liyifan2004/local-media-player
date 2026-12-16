/*
[INPUT]: 依赖 JUnit 4；依赖主源码 domain.AbRepeatPolicy、AbRepeatState、AbRepeatError
[OUTPUT]: 导出 AbRepeatPolicyTest（A/B 点设置、最小间隔、B 晚于 A、未知时长、越界与负位置校验、循环触发、清除与显示格式化测试）
[POS]: domain 层 A-B 循环片段规则的单元测试。锁定设置合法性、激活条件与 shouldLoop 边界。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AbRepeatPolicyTest {
    @Test
    fun start_is_inactive_and_clear_resets_points() {
        val state = AbRepeatPolicy.start()
        assertNull(state.aMs)
        assertNull(state.bMs)
        assertFalse(AbRepeatPolicy.isActive(state))

        val withPoints = AbRepeatState(aMs = 1_000L, bMs = 5_000L)
        assertTrue(AbRepeatPolicy.isActive(withPoints))
        val cleared = AbRepeatPolicy.clear()
        assertNull(cleared.aMs)
        assertNull(cleared.bMs)
        assertEquals(AbRepeatPolicy.start(), cleared)
    }

    @Test
    fun set_a_accepts_zero_and_positive_positions() {
        val atZero = AbRepeatPolicy.setA(AbRepeatPolicy.start(), 0L, durationMs = 60_000L)
        assertEquals(0L, atZero?.aMs)
        assertNull(atZero?.bMs)

        val fromScratch = AbRepeatPolicy.start()
        val updated = AbRepeatPolicy.setA(fromScratch, 12_345L, durationMs = 60_000L)
        assertEquals(12_345L, updated?.aMs)
        assertNull(updated?.bMs)
        // 原状态不可变
        assertNull(fromScratch.aMs)
    }

    @Test
    fun set_a_rejects_negative_and_position_past_known_duration() {
        val state = AbRepeatPolicy.start()
        assertNull(AbRepeatPolicy.setA(state, -1L, durationMs = 60_000L))
        assertEquals(AbRepeatError.INVALID_POSITION, AbRepeatPolicy.validateA(-1L, 60_000L))
        assertNull(AbRepeatPolicy.setA(state, 60_001L, durationMs = 60_000L))
        assertEquals(AbRepeatError.EXCEEDS_DURATION, AbRepeatPolicy.validateA(60_001L, 60_000L))
        assertEquals(60_000L, AbRepeatPolicy.setA(state, 60_000L, durationMs = 60_000L)?.aMs)
    }

    @Test
    fun set_a_allows_any_non_negative_position_when_duration_unknown() {
        val unknownNull = AbRepeatPolicy.setA(AbRepeatPolicy.start(), 999_999L, durationMs = null)
        assertEquals(999_999L, unknownNull?.aMs)
        val unknownZero = AbRepeatPolicy.setA(AbRepeatPolicy.start(), 500L, durationMs = 0L)
        assertEquals(500L, unknownZero?.aMs)
        val unknownNegative = AbRepeatPolicy.setA(AbRepeatPolicy.start(), 500L, durationMs = -1L)
        assertEquals(500L, unknownNegative?.aMs)
    }

    @Test
    fun set_a_resets_existing_b_point() {
        val state = AbRepeatState(aMs = 2_000L, bMs = 8_000L)
        val updated = AbRepeatPolicy.setA(state, 3_000L, durationMs = 30_000L)
        assertEquals(AbRepeatState(aMs = 3_000L, bMs = null), updated)
        assertFalse(AbRepeatPolicy.isActive(updated!!))
    }

    @Test
    fun set_b_requires_existing_a_point() {
        val state = AbRepeatPolicy.start()
        assertNull(AbRepeatPolicy.setB(state, 5_000L, durationMs = 30_000L))
        assertEquals(
            AbRepeatError.NO_A_POINT,
            AbRepeatPolicy.validateB(state, 5_000L, durationMs = 30_000L),
        )
    }

    @Test
    fun set_b_requires_at_least_min_gap_after_a() {
        val withA = AbRepeatState(aMs = 5_000L)
        assertNull(AbRepeatPolicy.setB(withA, 5_000L, durationMs = 30_000L))
        assertNull(AbRepeatPolicy.setB(withA, 5_999L, durationMs = 30_000L))
        assertEquals(
            AbRepeatError.TOO_CLOSE_TO_A,
            AbRepeatPolicy.validateB(withA, 5_999L, durationMs = 30_000L),
        )
        val exact = AbRepeatPolicy.setB(withA, 5_000L + AbRepeatPolicy.MIN_GAP_MS, durationMs = 30_000L)
        assertEquals(6_000L, exact?.bMs)
        assertEquals(5_000L, exact?.aMs)
        assertTrue(AbRepeatPolicy.isActive(exact!!))
    }

    @Test
    fun set_b_rejects_position_earlier_than_a() {
        val withA = AbRepeatState(aMs = 10_000L)
        assertNull(AbRepeatPolicy.setB(withA, 9_000L, durationMs = 60_000L))
        assertNull(AbRepeatPolicy.setB(withA, 0L, durationMs = 60_000L))
        assertEquals(
            AbRepeatError.TOO_CLOSE_TO_A,
            AbRepeatPolicy.validateB(withA, 9_000L, durationMs = 60_000L),
        )
    }

    @Test
    fun set_b_respects_known_duration_and_allows_unknown_duration() {
        val withA = AbRepeatState(aMs = 10_000L)
        assertNull(AbRepeatPolicy.setB(withA, 60_001L, durationMs = 60_000L))
        assertEquals(
            AbRepeatError.EXCEEDS_DURATION,
            AbRepeatPolicy.validateB(withA, 60_001L, durationMs = 60_000L),
        )
        assertEquals(60_000L, AbRepeatPolicy.setB(withA, 60_000L, durationMs = 60_000L)?.bMs)

        val unknownDuration = AbRepeatPolicy.setB(withA, 999_000L, durationMs = null)
        assertEquals(999_000L, unknownDuration?.bMs)
        val zeroDuration = AbRepeatPolicy.setB(withA, 999_000L, durationMs = 0L)
        assertEquals(999_000L, zeroDuration?.bMs)
    }

    @Test
    fun set_b_replaces_previous_b_when_valid() {
        val state = AbRepeatState(aMs = 1_000L, bMs = 5_000L)
        val updated = AbRepeatPolicy.setB(state, 9_000L, durationMs = 30_000L)
        assertEquals(AbRepeatState(aMs = 1_000L, bMs = 9_000L), updated)
    }

    @Test
    fun should_loop_triggers_at_or_past_b_only_when_active() {
        val active = AbRepeatState(aMs = 2_000L, bMs = 8_000L)
        assertFalse(AbRepeatPolicy.shouldLoop(0L, active))
        assertFalse(AbRepeatPolicy.shouldLoop(2_000L, active))
        assertFalse(AbRepeatPolicy.shouldLoop(7_999L, active))
        assertTrue(AbRepeatPolicy.shouldLoop(8_000L, active))
        assertTrue(AbRepeatPolicy.shouldLoop(8_001L, active))
        assertTrue(AbRepeatPolicy.shouldLoop(20_000L, active))
    }

    @Test
    fun should_loop_never_triggers_when_only_a_or_invalid_range() {
        val onlyA = AbRepeatState(aMs = 2_000L)
        assertFalse(AbRepeatPolicy.isActive(onlyA))
        assertFalse(AbRepeatPolicy.shouldLoop(10_000L, onlyA))

        val onlyB = AbRepeatState(bMs = 5_000L)
        assertFalse(AbRepeatPolicy.isActive(onlyB))
        assertFalse(AbRepeatPolicy.shouldLoop(10_000L, onlyB))

        val nonPositiveRange = AbRepeatState(aMs = 5_000L, bMs = 5_000L)
        assertFalse(AbRepeatPolicy.isActive(nonPositiveRange))
        assertFalse(AbRepeatPolicy.shouldLoop(10_000L, nonPositiveRange))

        val reversed = AbRepeatState(aMs = 9_000L, bMs = 3_000L)
        assertFalse(AbRepeatPolicy.isActive(reversed))
        assertFalse(AbRepeatPolicy.shouldLoop(10_000L, reversed))
    }

    @Test
    fun format_point_and_display_range_fall_back_to_placeholders() {
        val formatter: (Long) -> String = { ms ->
            val totalSeconds = ms / 1_000L
            "%02d:%02d".format(totalSeconds / 60L, totalSeconds % 60L)
        }
        assertEquals("--:--", AbRepeatPolicy.formatPoint(null, formatter))
        assertEquals("01:05", AbRepeatPolicy.formatPoint(65_000L, formatter))
        assertEquals(
            "A --:-- · B --:--",
            AbRepeatPolicy.displayRange(AbRepeatPolicy.start(), formatter),
        )
        assertEquals(
            "A 00:10 · B --:--",
            AbRepeatPolicy.displayRange(AbRepeatState(aMs = 10_000L), formatter),
        )
        assertEquals(
            "A 00:10 · B 01:05",
            AbRepeatPolicy.displayRange(AbRepeatState(aMs = 10_000L, bMs = 65_000L), formatter),
        )
    }
}
