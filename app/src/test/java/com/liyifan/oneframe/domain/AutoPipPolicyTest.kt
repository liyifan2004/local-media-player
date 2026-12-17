/*
[INPUT]: 依赖 JUnit 4；依赖主源码 domain.AutoPipPolicy、domain.PipAspectRatio
[OUTPUT]: 导出 AutoPipPolicyTest（自动进入画中画条件判定、各否决条件、配置重建否决、应用内主动启动外部 Activity 抑制否决、API 31+ AutoEnter 旧回调判定与宽高比安全换算测试）
[POS]: domain 层自动画中画纯规则的单元测试。锁定开启、视频活跃、正在播放、未在 PiP、未结束、非配置重建、非应用内主动启动外部 Activity 同时满足才触发，低版本才回退 onUserLeaveHint，以及宽高比未知回退与边界夹取。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AutoPipPolicyTest {
    @Test
    fun enters_when_enabled_video_active_playing_and_not_in_pip() {
        assertTrue(
            AutoPipPolicy.shouldEnterAutoPip(
                autoPipEnabled = true,
                videoActive = true,
                isPlaying = true,
                isInPip = false,
                isFinishing = false,
            ),
        )
    }

    @Test
    fun does_not_enter_when_setting_disabled() {
        assertFalse(
            AutoPipPolicy.shouldEnterAutoPip(
                autoPipEnabled = false,
                videoActive = true,
                isPlaying = true,
                isInPip = false,
                isFinishing = false,
            ),
        )
    }

    @Test
    fun does_not_enter_for_audio_or_non_player_screen() {
        assertFalse(
            AutoPipPolicy.shouldEnterAutoPip(
                autoPipEnabled = true,
                videoActive = false,
                isPlaying = true,
                isInPip = false,
                isFinishing = false,
            ),
        )
    }

    @Test
    fun does_not_enter_when_paused() {
        assertFalse(
            AutoPipPolicy.shouldEnterAutoPip(
                autoPipEnabled = true,
                videoActive = true,
                isPlaying = false,
                isInPip = false,
                isFinishing = false,
            ),
        )
    }

    @Test
    fun does_not_enter_when_already_in_pip() {
        assertFalse(
            AutoPipPolicy.shouldEnterAutoPip(
                autoPipEnabled = true,
                videoActive = true,
                isPlaying = true,
                isInPip = true,
                isFinishing = false,
            ),
        )
    }

    @Test
    fun does_not_enter_when_activity_is_finishing() {
        assertFalse(
            AutoPipPolicy.shouldEnterAutoPip(
                autoPipEnabled = true,
                videoActive = true,
                isPlaying = true,
                isInPip = false,
                isFinishing = true,
            ),
        )
    }

    @Test
    fun does_not_enter_during_configuration_change() {
        assertFalse(
            AutoPipPolicy.shouldEnterAutoPip(
                autoPipEnabled = true,
                videoActive = true,
                isPlaying = true,
                isInPip = false,
                isFinishing = false,
                isChangingConfigurations = true,
            ),
        )
    }

    @Test
    fun does_not_enter_while_app_initiated_external_activity_launch_is_in_progress() {
        assertFalse(
            AutoPipPolicy.shouldEnterAutoPip(
                autoPipEnabled = true,
                videoActive = true,
                isPlaying = true,
                isInPip = false,
                isFinishing = false,
                isChangingConfigurations = false,
                appInitiatedExternalLaunch = true,
            ),
        )
        assertTrue(
            AutoPipPolicy.shouldEnterAutoPip(
                autoPipEnabled = true,
                videoActive = true,
                isPlaying = true,
                isInPip = false,
                isFinishing = false,
                isChangingConfigurations = false,
                appInitiatedExternalLaunch = false,
            ),
        )
    }

    @Test
    fun legacy_user_leave_hint_only_used_below_api_31() {
        assertTrue(AutoPipPolicy.shouldUseLegacyUserLeaveHint(30))
        assertFalse(AutoPipPolicy.shouldUseLegacyUserLeaveHint(31))
        assertFalse(AutoPipPolicy.shouldUseLegacyUserLeaveHint(35))
    }

    @Test
    fun safe_aspect_ratio_falls_back_to_16_9_for_unknown_size() {
        assertEquals(PipAspectRatio(16, 9), AutoPipPolicy.safeAspectRatio(0, 0))
        assertEquals(PipAspectRatio(16, 9), AutoPipPolicy.safeAspectRatio(-1920, 1080))
        assertEquals(PipAspectRatio(16, 9), AutoPipPolicy.safeAspectRatio(1920, 0))
    }

    @Test
    fun safe_aspect_ratio_reduces_and_keeps_vertical_video() {
        assertEquals(PipAspectRatio(16, 9), AutoPipPolicy.safeAspectRatio(1920, 1080))
        assertEquals(PipAspectRatio(9, 16), AutoPipPolicy.safeAspectRatio(1080, 1920))
    }

    @Test
    fun safe_aspect_ratio_clamps_ultra_wide_and_ultra_tall_videos() {
        val ultraWide = AutoPipPolicy.safeAspectRatio(4000, 1000)
        assertEquals(PipAspectRatio(239, 100), ultraWide)
        val ultraTall = AutoPipPolicy.safeAspectRatio(500, 2000)
        assertEquals(PipAspectRatio(100, 239), ultraTall)
    }
}
