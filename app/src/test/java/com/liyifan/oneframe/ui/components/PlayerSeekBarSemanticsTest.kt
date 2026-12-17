/*
[INPUT]: 依赖 JUnit 4；依赖主源码 ui.components.SemanticProgressThrottle、clampSeekBubbleOffset 与 ui.theme.AppComponentTokens
[OUTPUT]: 导出 PlayerSeekBarSemanticsTest（TalkBack 语义进度 1 秒节流边界、拖动实时更新、松手恢复节流与气泡偏移夹取 5 个用例）
[POS]: test/ui/components 的进度条纯逻辑单测。锁定语义进度节流在非拖动时按 1 秒差值更新、拖动时实时更新，以及气泡在两端不溢出进度条。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.components

import com.liyifan.oneframe.ui.theme.AppComponentTokens
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayerSeekBarSemanticsTest {
    @Test
    fun initial_position_is_returned_unchanged() {
        val throttle = SemanticProgressThrottle(initialPositionMs = 5_000L, initialScrubbing = false)
        assertEquals(5_000L, throttle.update(5_400L, isScrubbing = false))
    }

    @Test
    fun non_scrubbing_updates_after_one_second_delta() {
        val throttle = SemanticProgressThrottle(initialPositionMs = 0L, initialScrubbing = false)
        assertEquals(0L, throttle.update(999L, isScrubbing = false))
        assertEquals(1_000L, throttle.update(1_000L, isScrubbing = false))
    }

    @Test
    fun scrubbing_updates_immediately_and_releases_after_stop() {
        val throttle = SemanticProgressThrottle(initialPositionMs = 0L, initialScrubbing = false)
        assertEquals(1_250L, throttle.update(1_250L, isScrubbing = true))
        assertEquals(1_300L, throttle.update(1_300L, isScrubbing = true))
        assertEquals(1_700L, throttle.update(1_700L, isScrubbing = false))
        assertEquals(1_700L, throttle.update(2_100L, isScrubbing = false))
    }

    @Test
    fun bubble_offset_clamps_to_track_bounds() {
        fun assertOffset(expected: Float, actual: Float) {
            assertEquals(expected.toDouble(), actual.toDouble(), 0.001)
        }
        assertOffset(0f, clampSeekBubbleOffset(barWidthPx = 320f, bubbleWidthPx = 80f, fraction = 0f))
        assertOffset(
            120f,
            clampSeekBubbleOffset(barWidthPx = 320f, bubbleWidthPx = 80f, fraction = 0.5f),
        )
        assertOffset(
            240f,
            clampSeekBubbleOffset(barWidthPx = 320f, bubbleWidthPx = 80f, fraction = 1f),
        )
        assertOffset(
            0f,
            clampSeekBubbleOffset(barWidthPx = 60f, bubbleWidthPx = 80f, fraction = 0.5f),
        )
    }

    @Test
    fun scrub_bubble_tokens_remain_minimum_widths() {
        assertTrue(AppComponentTokens.ScrubBubbleWidth.value >= 76f)
        assertTrue(AppComponentTokens.ScrubBubblePreviewWidth.value >= 188f)
        assertTrue(AppComponentTokens.ProgressSeparatorWidth.value >= 1f)
    }
}
