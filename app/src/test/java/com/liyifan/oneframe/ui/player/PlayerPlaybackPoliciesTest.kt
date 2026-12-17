/*
[INPUT]: 依赖 JUnit 4 与主源码同包 SubtitleSafeAreaPolicy、hiddenControlsSeekDeltaMs、abRepeatEndLoopTargetMs、isEngineAlreadyPreparedForItem、shouldReusePreparedEngine、isCompactDeviceConfiguration、canApplyPlayerOrientation、shouldPrepareQueueSwitchInSession、queueSwitchProgressToPersist、subtitleViewFractionalTextSize、DEFAULT_SUBTITLE_TEXT_SIZE_FRACTION、playerErrorPrimaryAction、shouldOfferRemoveFromLibrary、formatPlaybackDurationLabel、playerMediaAssociationKey、shouldResetExternalSubtitleForItem 与 shouldRestoreMediaAssociation，以及 domain（PlaybackErrorCategory、PlaybackErrorPolicy）
[OUTPUT]: 导出 PlayerPlaybackPoliciesTest（字幕安全区适应屏幕/铺满裁剪/控制层高度、控制层隐藏方向键 RTL 镜像、A-B 片尾回环判定、配置重建复用已准备引擎与用户重播重新准备判定、同 id 换 URI 拒绝复用、横竖屏紧凑设备宽度与 TV 排除判定、方向生效统一判定、后台队列命令直接准备引擎判定、切集前进度落盘准入与字幕 fraction 换算、错误恢复主操作与移除准入、未知时长分隔符文案、itemId+uri 媒体键与字幕引擎清理守卫）
[POS]: ui/player 播放页纯规则单元测试。锁定字幕底部安全区计算、盲操方向键增量、A-B 片尾行为、后台队列切集与进度保存策略、错误恢复动作、未知时长分隔与换链接字幕/歌词守卫，无需 Android 运行时。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import com.liyifan.oneframe.domain.PlaybackErrorCategory
import com.liyifan.oneframe.domain.PlaybackErrorPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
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

    @Test
    fun errorRetryabilityOnlyAllowsTransientCategories() {
        listOf(
            PlaybackErrorCategory.NETWORK_CONNECTION_FAILED,
            PlaybackErrorCategory.NETWORK_TIMEOUT,
            PlaybackErrorCategory.NETWORK_HTTP_ERROR,
            PlaybackErrorCategory.READ_FAILED,
            PlaybackErrorCategory.UNKNOWN,
            null,
        ).forEach { category ->
            assertTrue("$category 应可重试", PlaybackErrorPolicy.isRetryable(category))
        }
        assertFalse(PlaybackErrorPolicy.isRetryable(PlaybackErrorCategory.FILE_UNAVAILABLE))
        assertFalse(PlaybackErrorPolicy.isRetryable(PlaybackErrorCategory.UNSUPPORTED_FORMAT))
    }

    @Test
    fun nonRetryableErrorsPreferDirectoryThenNextThenBack() {
        assertEquals(
            PlayerErrorPrimaryAction.RETRY,
            playerErrorPrimaryAction(PlaybackErrorCategory.NETWORK_TIMEOUT, canOpenDirectory = true, hasNext = true),
        )
        assertEquals(
            PlayerErrorPrimaryAction.OPEN_DIRECTORY,
            playerErrorPrimaryAction(PlaybackErrorCategory.FILE_UNAVAILABLE, canOpenDirectory = true, hasNext = true),
        )
        assertEquals(
            PlayerErrorPrimaryAction.NEXT,
            playerErrorPrimaryAction(PlaybackErrorCategory.UNSUPPORTED_FORMAT, canOpenDirectory = false, hasNext = true),
        )
        assertEquals(
            PlayerErrorPrimaryAction.BACK,
            playerErrorPrimaryAction(PlaybackErrorCategory.FILE_UNAVAILABLE, canOpenDirectory = false, hasNext = false),
        )
    }

    @Test
    fun removeFromLibraryOfferedOnlyForNonRetryableInternalMedia() {
        assertTrue(shouldOfferRemoveFromLibrary(PlaybackErrorCategory.FILE_UNAVAILABLE, isInternalMedia = true))
        assertTrue(shouldOfferRemoveFromLibrary(PlaybackErrorCategory.UNSUPPORTED_FORMAT, isInternalMedia = true))
        assertFalse(shouldOfferRemoveFromLibrary(PlaybackErrorCategory.FILE_UNAVAILABLE, isInternalMedia = false))
        assertFalse(shouldOfferRemoveFromLibrary(PlaybackErrorCategory.NETWORK_TIMEOUT, isInternalMedia = true))
        assertFalse(shouldOfferRemoveFromLibrary(null, isInternalMedia = true))
    }

    @Test
    fun unknownDurationLabelUsesSeparatorInChineseAndEnglish() {
        assertEquals(" · 时长未知", formatPlaybackDurationLabel(0L, "时长未知", "·"))
        assertEquals(" · Duration unknown", formatPlaybackDurationLabel(0L, "Duration unknown", "·"))
        assertEquals(" / 01:05", formatPlaybackDurationLabel(65_000L, "时长未知", "·"))
        assertEquals(" / 01:05", formatPlaybackDurationLabel(65_000L, "Duration unknown", "·"))
        assertFalse("00:00" + formatPlaybackDurationLabel(0L, "时长未知", "·") == "00:00时长未知")
        assertEquals("00:00 · 时长未知", "00:00" + formatPlaybackDurationLabel(0L, "时长未知", "·"))
    }

    @Test
    fun preparedEngineReuseRejectsSameIdDifferentUri() {
        assertTrue(
            shouldReusePreparedEngine(
                itemId = -1L,
                currentMediaId = "-1",
                mediaItemCount = 1,
                isIdle = false,
                isEnded = false,
                playRequestId = 1,
                handledPlayRequestId = 0,
                itemUri = "https://example.com/new.mp4",
                currentMediaUri = "https://example.com/new.mp4",
            ),
        )
        assertFalse(
            shouldReusePreparedEngine(
                itemId = -1L,
                currentMediaId = "-1",
                mediaItemCount = 1,
                isIdle = false,
                isEnded = false,
                playRequestId = 1,
                handledPlayRequestId = 0,
                itemUri = "https://example.com/new.mp4",
                currentMediaUri = "https://example.com/old.mp4",
            ),
        )
        assertFalse(
            isEngineAlreadyPreparedForItem(
                itemId = -1L,
                currentMediaId = "-1",
                mediaItemCount = 1,
                isIdle = false,
                itemUri = "https://example.com/new.mp4",
                currentMediaUri = "https://example.com/old.mp4",
            ),
        )
    }

    @Test
    fun mediaAssociationKeyAndGuardsReactToUriChangeWithSameId() {
        val oldUri = "https://example.com/old.mp4"
        val newUri = "https://example.com/new.mp4"
        val oldKey = playerMediaAssociationKey(-1L, oldUri)
        val newKey = playerMediaAssociationKey(-1L, newUri)
        assertNotEquals(oldKey, newKey)
        assertEquals(oldKey, playerMediaAssociationKey(-1L, oldUri))

        assertTrue(shouldRestoreMediaAssociation(oldKey, -1L, newUri))
        assertFalse(shouldRestoreMediaAssociation(newKey, -1L, newUri))
        assertTrue(shouldRestoreMediaAssociation(null, 3L, "content://media/3"))

        // 同 id 换链接必须清理引擎待附加字幕；同 itemId+uri 且引擎已准备时保留。
        assertTrue(
            shouldResetExternalSubtitleForItem(
                itemId = -1L,
                mediaUri = newUri,
                previousKey = oldKey,
                engineMediaId = "-1",
                engineMediaUri = oldUri,
            ),
        )
        assertFalse(
            shouldResetExternalSubtitleForItem(
                itemId = -1L,
                mediaUri = newUri,
                previousKey = newKey,
                engineMediaId = "-1",
                engineMediaUri = newUri,
            ),
        )
        assertTrue(
            shouldResetExternalSubtitleForItem(
                itemId = 2L,
                mediaUri = "content://media/2",
                previousKey = playerMediaAssociationKey(1L, "content://media/1"),
                engineMediaId = "1",
                engineMediaUri = "content://media/1",
            ),
        )
        assertFalse(
            shouldResetExternalSubtitleForItem(
                itemId = 1L,
                mediaUri = "content://media/1",
                previousKey = null,
                engineMediaId = "1",
                engineMediaUri = "content://media/1",
            ),
        )
        assertTrue(
            shouldResetExternalSubtitleForItem(
                itemId = 1L,
                mediaUri = "content://media/1",
                previousKey = null,
                engineMediaId = null,
                engineMediaUri = null,
            ),
        )
    }
}
