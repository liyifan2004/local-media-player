/*
[INPUT]: 依赖 JUnit 4 与主源码同包 ExternalSubtitleAttachTarget 与 isExternalSubtitleAttachTargetCurrent
[OUTPUT]: 导出 ExternalSubtitleAttachPolicyTest（附加目标身份与代际校验纯规则测试：匹配放行、切集 id 不同拒绝、同 id 换链接 URI 不同拒绝、请求代际过期拒绝、当前媒体为空拒绝）
[POS]: playback 的外挂字幕附加目标校验纯规则单元测试，锁定切换媒体时旧字幕附加协程必须静默中止的防竞态判定，无需 Android 运行时。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.playback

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
}
