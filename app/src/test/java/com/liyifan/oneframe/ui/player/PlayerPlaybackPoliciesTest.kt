/*
[INPUT]: 依赖 JUnit 4 与主源码同包 SubtitleSafeAreaPolicy、hiddenControlsSeekDeltaMs、abRepeatEndLoopTargetMs、isEngineAlreadyPreparedForItem
[OUTPUT]: 导出 PlayerPlaybackPoliciesTest（字幕安全区适应屏幕/铺满裁剪/控制层高度、控制层隐藏方向键 RTL 镜像、A-B 片尾回环判定、配置重建复用已准备引擎判定）
[POS]: ui/player 播放页纯规则单元测试。锁定字幕底部安全区计算、盲操方向键增量与 A-B 片尾行为，无需 Android 运行时。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayerPlaybackPoliciesTest {
    @Test
    fun fitModeUsesVisibleVideoRectForLetterboxedVideo() {
        val rect = SubtitleSafeAreaPolicy.visibleVideoRect(
            resizeMode = 0,
            videoAspectRatio = 16f / 9f,
            viewAspectRatio = 9f / 16f,
        )
        assertTrue(rect.heightFraction in 0.31f..0.32f)
        assertTrue(rect.bottomInsetFraction in 0.34f..0.35f)
        val padding = SubtitleSafeAreaPolicy.bottomPaddingFraction(
            positionFraction = 0.08f,
            controlsVisible = false,
            sheetVisible = false,
            controlsHeightFraction = 0f,
            resizeMode = 0,
            videoAspectRatio = 16f / 9f,
            viewAspectRatio = 9f / 16f,
        )
        assertTrue(padding in 0.36f..0.38f)
    }

    @Test
    fun zoomAndFillModesUseFullViewHeightAndMeasuredControlsClearance() {
        val zoomRect = SubtitleSafeAreaPolicy.visibleVideoRect(
            resizeMode = 4,
            videoAspectRatio = 16f / 9f,
            viewAspectRatio = 9f / 16f,
        )
        assertEquals(0f, zoomRect.bottomInsetFraction, 0.0001f)
        assertEquals(1f, zoomRect.heightFraction, 0.0001f)
        val fillPadding = SubtitleSafeAreaPolicy.bottomPaddingFraction(
            positionFraction = 0.08f,
            controlsVisible = true,
            sheetVisible = false,
            controlsHeightFraction = 0.20f,
            resizeMode = 3,
            videoAspectRatio = 16f / 9f,
            viewAspectRatio = 9f / 16f,
        )
        assertEquals(0.28f, fillPadding, 0.0001f)
    }

    @Test
    fun safeAreaClampsAndFallsBackWhenControlsHeightMissing() {
        val fallback = SubtitleSafeAreaPolicy.bottomPaddingFraction(
            positionFraction = 0.18f,
            controlsVisible = true,
            sheetVisible = true,
            controlsHeightFraction = 0f,
            resizeMode = 0,
            videoAspectRatio = 16f / 9f,
            viewAspectRatio = 16f / 9f,
        )
        assertEquals(0.34f, fallback, 0.0001f)
        val clamped = SubtitleSafeAreaPolicy.bottomPaddingFraction(
            positionFraction = 0.5f,
            controlsVisible = true,
            sheetVisible = true,
            controlsHeightFraction = 0.5f,
            resizeMode = 0,
            videoAspectRatio = 16f / 9f,
            viewAspectRatio = 16f / 9f,
        )
        assertEquals(0.6f, clamped, 0.0001f)
    }

    @Test
    fun hiddenControlsSeekRespectsRtlAndStep() {
        assertEquals(-10_000L, hiddenControlsSeekDeltaMs(true, false, 10_000L))
        assertEquals(10_000L, hiddenControlsSeekDeltaMs(false, false, 10_000L))
        assertEquals(10_000L, hiddenControlsSeekDeltaMs(true, true, 10_000L))
        assertEquals(-10_000L, hiddenControlsSeekDeltaMs(false, true, 10_000L))
        assertNull(hiddenControlsSeekDeltaMs(true, false, 0L))
    }

    @Test
    fun abRepeatEndLoopsToAOnlyWhenActiveAndNotSleepTimerStop() {
        assertEquals(5_000L, abRepeatEndLoopTargetMs(true, 5_000L, 9_000L, false))
        assertNull(abRepeatEndLoopTargetMs(false, 5_000L, 9_000L, false))
        assertNull(abRepeatEndLoopTargetMs(true, 5_000L, 9_000L, true))
        assertNull(abRepeatEndLoopTargetMs(true, 9_000L, 5_000L, false))
        assertNull(abRepeatEndLoopTargetMs(true, 5_000L, null, false))
    }

    @Test
    fun enginePreparedReuseMatchesCurrentMediaIncludingNegativeExternalIds() {
        assertTrue(isEngineAlreadyPreparedForItem(12L, "12", 1, isIdle = false))
        assertTrue(isEngineAlreadyPreparedForItem(-2L, "-2", 3, isIdle = false))
        assertFalse(isEngineAlreadyPreparedForItem(12L, "12", 1, isIdle = true))
        assertFalse(isEngineAlreadyPreparedForItem(12L, "13", 1, isIdle = false))
        assertFalse(isEngineAlreadyPreparedForItem(-1L, null, 1, isIdle = false))
        assertFalse(isEngineAlreadyPreparedForItem(12L, "12", 0, isIdle = false))
    }
}
