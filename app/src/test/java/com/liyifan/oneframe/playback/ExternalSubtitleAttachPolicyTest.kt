/*
[INPUT]: 依赖 JUnit 4 与主源码同包 EXTERNAL_SUBTITLE_TRACK_ID、isExternalSubtitleTrackId、ExternalSubtitleAttachTarget、isExternalSubtitleAttachTargetCurrent、ExternalSubtitleSelectionAction 与 resolveExternalSubtitleSelectionAction
[OUTPUT]: 导出 ExternalSubtitleAttachPolicyTest（附加目标身份与代际校验纯规则测试：匹配放行、切集 id 不同拒绝、同 id 换链接 URI 不同拒绝、请求代际过期拒绝、当前媒体为空拒绝；外挂字幕轨一次性强制选中、等待轨道出现、尊重用户关闭字幕或改选内嵌轨道、轨道 id 识别测试）
[POS]: playback 的外挂字幕附加目标校验与选中决策纯规则单元测试，锁定切换媒体时旧字幕附加协程必须静默中止及外挂轨仅强制选中一次，无需 Android 运行时。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.playback

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExternalSubtitleAttachPolicyTest {
    @Test
    fun acceptsMatchingMediaIdentityAndGeneration() {
        val expected = ExternalSubtitleAttachTarget(
            mediaId = "12",
            mediaUri = "content://media/12",
            generation = 3,
        )
        val current = ExternalSubtitleAttachTarget(
            mediaId = "12",
            mediaUri = "content://media/12",
            generation = 3,
        )
        assertTrue(isExternalSubtitleAttachTargetCurrent(expected, current))
    }

    @Test
    fun acceptsWhenGenerationIsOmittedByEngineCheck() {
        val expected = ExternalSubtitleAttachTarget(
            mediaId = "12",
            mediaUri = "content://media/12",
        )
        val current = ExternalSubtitleAttachTarget(
            mediaId = "12",
            mediaUri = "content://media/12",
            generation = 7,
        )
        assertTrue(isExternalSubtitleAttachTargetCurrent(expected, current))
    }

    @Test
    fun rejectsWhenMediaIdChangedAfterSwitch() {
        val expected = ExternalSubtitleAttachTarget(
            mediaId = "12",
            mediaUri = "content://media/12",
            generation = 3,
        )
        val current = ExternalSubtitleAttachTarget(
            mediaId = "13",
            mediaUri = "content://media/13",
            generation = 4,
        )
        assertFalse(isExternalSubtitleAttachTargetCurrent(expected, current))
    }

    @Test
    fun rejectsWhenSameIdSwitchesNetworkUrl() {
        val expected = ExternalSubtitleAttachTarget(
            mediaId = "-1",
            mediaUri = "https://example.com/old.mp4",
            generation = 2,
        )
        val current = ExternalSubtitleAttachTarget(
            mediaId = "-1",
            mediaUri = "https://example.com/new.mp4",
            generation = 2,
        )
        assertFalse(isExternalSubtitleAttachTargetCurrent(expected, current))
    }

    @Test
    fun rejectsWhenGenerationAdvancedByNewerRequest() {
        val expected = ExternalSubtitleAttachTarget(
            mediaId = "12",
            mediaUri = "content://media/12",
            generation = 3,
        )
        val current = ExternalSubtitleAttachTarget(
            mediaId = "12",
            mediaUri = "content://media/12",
            generation = 5,
        )
        assertFalse(isExternalSubtitleAttachTargetCurrent(expected, current))
    }

    @Test
    fun rejectsWhenCurrentMediaIsMissing() {
        val expected = ExternalSubtitleAttachTarget(
            mediaId = "12",
            mediaUri = "content://media/12",
            generation = 1,
        )
        assertFalse(isExternalSubtitleAttachTargetCurrent(expected, null))
    }

    @Test
    fun forcesExternalSubtitleSelectionOnlyOnceWhenTrackFirstAppears() {
        assertEquals(
            ExternalSubtitleSelectionAction.NONE,
            resolveExternalSubtitleSelectionAction(
                forceSelectionPending = false,
                externalSubtitleConfigured = true,
                externalTrackAvailable = true,
                hasExternalTextOverride = false,
                hasOtherTextOverride = false,
                textTracksDisabled = false,
            ),
        )
        assertEquals(
            ExternalSubtitleSelectionAction.NONE,
            resolveExternalSubtitleSelectionAction(
                forceSelectionPending = true,
                externalSubtitleConfigured = false,
                externalTrackAvailable = true,
                hasExternalTextOverride = false,
                hasOtherTextOverride = false,
                textTracksDisabled = false,
            ),
        )
        assertEquals(
            ExternalSubtitleSelectionAction.WAIT_FOR_TRACK,
            resolveExternalSubtitleSelectionAction(
                forceSelectionPending = true,
                externalSubtitleConfigured = true,
                externalTrackAvailable = false,
                hasExternalTextOverride = false,
                hasOtherTextOverride = false,
                textTracksDisabled = false,
            ),
        )
        assertEquals(
            ExternalSubtitleSelectionAction.SELECT_EXTERNAL,
            resolveExternalSubtitleSelectionAction(
                forceSelectionPending = true,
                externalSubtitleConfigured = true,
                externalTrackAvailable = true,
                hasExternalTextOverride = false,
                hasOtherTextOverride = false,
                textTracksDisabled = false,
            ),
        )
        assertEquals(
            ExternalSubtitleSelectionAction.ALREADY_SELECTED,
            resolveExternalSubtitleSelectionAction(
                forceSelectionPending = true,
                externalSubtitleConfigured = true,
                externalTrackAvailable = true,
                hasExternalTextOverride = true,
                hasOtherTextOverride = false,
                textTracksDisabled = false,
            ),
        )
    }

    @Test
    fun respectsUserSubtitlesOffOrEmbeddedSelectionOverride() {
        assertEquals(
            ExternalSubtitleSelectionAction.RESPECT_USER_SELECTION,
            resolveExternalSubtitleSelectionAction(
                forceSelectionPending = true,
                externalSubtitleConfigured = true,
                externalTrackAvailable = true,
                hasExternalTextOverride = false,
                hasOtherTextOverride = false,
                textTracksDisabled = true,
            ),
        )
        assertEquals(
            ExternalSubtitleSelectionAction.RESPECT_USER_SELECTION,
            resolveExternalSubtitleSelectionAction(
                forceSelectionPending = true,
                externalSubtitleConfigured = true,
                externalTrackAvailable = true,
                hasExternalTextOverride = false,
                hasOtherTextOverride = true,
                textTracksDisabled = false,
            ),
        )
    }

    @Test
    fun identifiesExternalSubtitleTrackId() {
        assertTrue(isExternalSubtitleTrackId(EXTERNAL_SUBTITLE_TRACK_ID))
        assertFalse(isExternalSubtitleTrackId("0:1"))
        assertFalse(isExternalSubtitleTrackId(null))
    }
}
