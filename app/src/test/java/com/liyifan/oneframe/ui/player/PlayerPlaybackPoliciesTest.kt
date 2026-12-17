/*
[INPUT]: 依赖 JUnit 4 与主源码同包 SubtitleSafeAreaPolicy、hiddenControlsSeekDeltaMs、abRepeatEndLoopTargetMs、isEngineAlreadyPreparedForItem、shouldReusePreparedEngine、isCompactDeviceConfiguration、canApplyPlayerOrientation、shouldPrepareQueueSwitchInSession、queueSwitchProgressToPersist、subtitleViewFractionalTextSize 与 DEFAULT_SUBTITLE_TEXT_SIZE_FRACTION
[OUTPUT]: 导出 PlayerPlaybackPoliciesTest（字幕安全区适应屏幕/铺满裁剪/控制层高度、控制层隐藏方向键 RTL 镜像、A-B 片尾回环判定、配置重建复用已准备引擎与用户重播重新准备判定、横竖屏紧凑设备宽度与 TV 排除判定、方向生效统一判定、后台队列命令直接准备引擎判定、切集前进度落盘准入与字幕 fraction 换算）
[POS]: ui/player 播放页纯规则单元测试。锁定字幕底部安全区计算、盲操方向键增量、A-B 片尾行为、后台队列切集与进度保存策略，无需 Android 运行时。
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

    @Test
    fun replayAfterEndedRequiresFreshPreparationWhileConfigRebuildReusesEndedState() {
        // 配置重建/返回页面：同一 playRequestId 已处理过，复用引擎并显示结束态
        assertTrue(
            shouldReusePreparedEngine(
                itemId = 12L,
                currentMediaId = "12",
                mediaItemCount = 1,
                isIdle = false,
                isEnded = true,
                playRequestId = 3,
                handledPlayRequestId = 3,
            ),
        )
        // 用户点击重播/播放：playRequestId 递增，必须重新 prepareAndPlay
        assertFalse(
            shouldReusePreparedEngine(
                itemId = 12L,
                currentMediaId = "12",
                mediaItemCount = 1,
                isIdle = false,
                isEnded = true,
                playRequestId = 4,
                handledPlayRequestId = 3,
            ),
        )
        // 播放中或暂停未结束可继续复用
        assertTrue(
            shouldReusePreparedEngine(
                itemId = 12L,
                currentMediaId = "12",
                mediaItemCount = 1,
                isIdle = false,
                isEnded = false,
                playRequestId = 4,
                handledPlayRequestId = 3,
            ),
        )
        // 错误后进入 IDLE 或后台已准备标记时按规则处理
        assertFalse(
            shouldReusePreparedEngine(
                itemId = 12L,
                currentMediaId = "12",
                mediaItemCount = 1,
                isIdle = true,
                isEnded = false,
                playRequestId = 4,
                handledPlayRequestId = 4,
            ),
        )
        assertTrue(
            shouldReusePreparedEngine(
                itemId = 12L,
                currentMediaId = "12",
                mediaItemCount = 1,
                isIdle = false,
                isEnded = true,
                playRequestId = 5,
                handledPlayRequestId = 4,
                preparedExternally = true,
            ),
        )
    }

    @Test
    fun landscapePhoneStaysCompactUsingShorterDimension() {
        assertTrue(isCompactDeviceConfiguration(widthDp = 800f, heightDp = 360f))
        assertTrue(isCompactDeviceConfiguration(widthDp = 360f, heightDp = 800f))
        assertTrue(isCompactDeviceConfiguration(widthDp = 599f, heightDp = 599f))
        // 平板/折叠屏较短边达到 600dp 不误判为紧凑手机
        assertTrue(!isCompactDeviceConfiguration(widthDp = 1280f, heightDp = 800f))
        assertTrue(!isCompactDeviceConfiguration(widthDp = 800f, heightDp = 600f))
        // TV（如 960×540dp）即使短边紧凑也不按手机处理
        assertTrue(isCompactDeviceConfiguration(widthDp = 960f, heightDp = 540f))
        assertTrue(!isCompactDeviceConfiguration(widthDp = 960f, heightDp = 540f, isTv = true))
    }

    @Test
    fun orientationRequiresCompactPhoneWithoutTvMultiWindowOrPip() {
        assertTrue(canApplyPlayerOrientation(360f, 800f, isTv = false, isInMultiWindow = false))
        assertTrue(canApplyPlayerOrientation(800f, 360f, isTv = false, isInMultiWindow = false))
        assertTrue(!canApplyPlayerOrientation(360f, 800f, isTv = true, isInMultiWindow = false))
        assertTrue(!canApplyPlayerOrientation(360f, 800f, isTv = false, isInMultiWindow = true))
        assertTrue(!canApplyPlayerOrientation(360f, 800f, isTv = false, isInMultiWindow = false, isInPip = true))
        assertTrue(!canApplyPlayerOrientation(800f, 600f, isTv = false, isInMultiWindow = false))
    }

    @Test
    fun queueSwitchPreparesInSessionWhenEngineAndSettingsAreAvailable() {
        assertTrue(shouldPrepareQueueSwitchInSession(true, true))
        assertTrue(!shouldPrepareQueueSwitchInSession(false, true))
        assertTrue(!shouldPrepareQueueSwitchInSession(true, false))
    }

    @Test
    fun queueSwitchProgressPersistsOnlyForValidNonIncognitoMedia() {
        assertEquals(30_000L, queueSwitchProgressToPersist(7L, 30_000L, 60_000L, false))
        assertEquals(0L, queueSwitchProgressToPersist(7L, 59_500L, 60_000L, false))
        assertNull(queueSwitchProgressToPersist(7L, 30_000L, 60_000L, true))
        assertNull(queueSwitchProgressToPersist(0L, 30_000L, 60_000L, false))
        assertNull(queueSwitchProgressToPersist(7L, 30_000L, 0L, false))
        assertEquals(15_000L, queueSwitchProgressToPersist(-1L, 15_000L, 60_000L, false))
    }

    @Test
    fun subtitleFractionUsesMedia3DefaultTextSizeFactor() {
        assertEquals(0.0533f, DEFAULT_SUBTITLE_TEXT_SIZE_FRACTION, 0.00001f)
        assertEquals(0.0533f, subtitleViewFractionalTextSize(1f), 0.00001f)
        assertEquals(0.066625f, subtitleViewFractionalTextSize(1.25f), 0.0001f)
    }
}
