/*
[INPUT]: 依赖 JUnit 4 与主源码 playback.shouldPauseOnActivityStop、AppInitiatedActivityLaunchState
[OUTPUT]: 导出 PlaybackBackgroundPolicyTest（后台播放关闭时后台 STOP 暂停、配置重建与画中画不暂停、后台播放开启不暂停、应用内主动启动外部 Activity 抑制期间不暂停、暂停抑制短窗口过期与一次性消费、单向启动仅抑制 PiP 不抑制暂停与共享状态 mark/clear）
[POS]: test/playback 的后台暂停纯规则单元测试。锁定旋转/配置重建、画中画与应用内主动启动外部 Activity 不因 backgroundPlayback=false 暂停播放的回归行为。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.playback

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaybackBackgroundPolicyTest {
    @Test
    fun pauses_only_when_background_playback_disabled_on_real_background_stop() {
        assertTrue(
            shouldPauseOnActivityStop(
                backgroundPlayback = false,
                isInPictureInPicture = false,
                isChangingConfigurations = false,
            ),
        )
    }

    @Test
    fun configuration_change_never_pauses() {
        assertFalse(
            shouldPauseOnActivityStop(
                backgroundPlayback = false,
                isInPictureInPicture = false,
                isChangingConfigurations = true,
            ),
        )
    }

    @Test
    fun picture_in_picture_and_background_playback_do_not_pause() {
        assertFalse(
            shouldPauseOnActivityStop(
                backgroundPlayback = false,
                isInPictureInPicture = true,
                isChangingConfigurations = false,
            ),
        )
        assertFalse(
            shouldPauseOnActivityStop(
                backgroundPlayback = true,
                isInPictureInPicture = false,
                isChangingConfigurations = false,
            ),
        )
    }

    @Test
    fun app_initiated_activity_launch_does_not_pause() {
        assertFalse(
            shouldPauseOnActivityStop(
                backgroundPlayback = false,
                isInPictureInPicture = false,
                isChangingConfigurations = false,
                isAppInitiatedActivityLaunch = true,
            ),
        )
        assertTrue(
            shouldPauseOnActivityStop(
                backgroundPlayback = false,
                isInPictureInPicture = false,
                isChangingConfigurations = false,
                isAppInitiatedActivityLaunch = false,
            ),
        )
    }

    @Test
    fun shared_app_initiated_launch_state_tracks_mark_and_clear() {
        AppInitiatedActivityLaunchState.clear()
        assertFalse(AppInitiatedActivityLaunchState.isMarked())
        AppInitiatedActivityLaunchState.mark()
        assertTrue(AppInitiatedActivityLaunchState.isMarked())
        try {
            assertFalse(
                shouldPauseOnActivityStop(
                    backgroundPlayback = false,
                    isInPictureInPicture = false,
                    isChangingConfigurations = false,
                    isAppInitiatedActivityLaunch = AppInitiatedActivityLaunchState.isMarked(),
                ),
            )
        } finally {
            AppInitiatedActivityLaunchState.clear()
        }
        assertFalse(AppInitiatedActivityLaunchState.isMarked())
    }

    @Test
    fun pause_suppression_expires_after_window_and_consumes_once() {
        AppInitiatedActivityLaunchState.clear()
        try {
            val window = AppInitiatedActivityLaunchState.PAUSE_SUPPRESSION_WINDOW_MS
            AppInitiatedActivityLaunchState.mark(suppressPause = true, nowMs = 1_000L)
            assertTrue("标记后仍需用于 PiP 抑制", AppInitiatedActivityLaunchState.isMarked())
            assertTrue(
                "短窗口内首次后台 STOP 抑制暂停",
                AppInitiatedActivityLaunchState.isMarkedForPauseSuppression(nowMs = 1_000L),
            )
            assertTrue(
                "窗口边界前仍有效",
                AppInitiatedActivityLaunchState.isMarkedForPauseSuppression(nowMs = 1_000L + window - 1L),
            )
            assertFalse(
                "超过窗口后自动失效，避免长期抑制后台暂停",
                AppInitiatedActivityLaunchState.isMarkedForPauseSuppression(nowMs = 1_000L + window),
            )
            assertTrue(
                "消费一次返回有效抑制",
                AppInitiatedActivityLaunchState.consumeForPauseSuppression(nowMs = 1_500L),
            )
            assertFalse(
                "消费后后续后台 STOP 必须恢复正常暂停",
                AppInitiatedActivityLaunchState.consumeForPauseSuppression(nowMs = 1_500L),
            )
            assertTrue(
                "消费暂停抑制后 PiP 标记仍保留到返回或清除",
                AppInitiatedActivityLaunchState.isMarked(),
            )
            assertFalse(
                "消费后暂停抑制不再有效",
                AppInitiatedActivityLaunchState.isMarkedForPauseSuppression(nowMs = 1_500L),
            )
        } finally {
            AppInitiatedActivityLaunchState.clear()
        }
    }

    @Test
    fun expired_pause_suppression_does_not_consume_as_suppressed() {
        AppInitiatedActivityLaunchState.clear()
        try {
            val window = AppInitiatedActivityLaunchState.PAUSE_SUPPRESSION_WINDOW_MS
            AppInitiatedActivityLaunchState.mark(suppressPause = true, nowMs = 10_000L)
            assertFalse(
                "超过窗口的消费请求返回 false 以允许正常暂停",
                AppInitiatedActivityLaunchState.consumeForPauseSuppression(nowMs = 10_000L + window),
            )
        } finally {
            AppInitiatedActivityLaunchState.clear()
        }
    }

    @Test
    fun one_way_launch_suppresses_pip_only_not_background_pause() {
        AppInitiatedActivityLaunchState.clear()
        try {
            AppInitiatedActivityLaunchState.mark(suppressPause = false, nowMs = 5_000L)
            assertTrue("单向启动仍标记抑制自动画中画", AppInitiatedActivityLaunchState.isMarked())
            assertFalse(
                "分享/外部打开/浏览器/系统设置等单向启动不得抑制后台暂停",
                AppInitiatedActivityLaunchState.isMarkedForPauseSuppression(nowMs = 5_000L),
            )
            assertFalse(
                "单向启动消费暂停抑制返回 false，后台 STOP 正常按设置暂停",
                AppInitiatedActivityLaunchState.consumeForPauseSuppression(nowMs = 5_000L),
            )
        } finally {
            AppInitiatedActivityLaunchState.clear()
        }
    }
}
