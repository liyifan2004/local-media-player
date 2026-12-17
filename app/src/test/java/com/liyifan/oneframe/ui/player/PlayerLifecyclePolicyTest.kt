/*
[INPUT]: 依赖 JUnit 4；依赖主源码 ui.player.shouldStopPlaybackOnDispose、ui.player.shouldAutoHideLockOverlay 与 playback.shouldServicePersistProgress
[OUTPUT]: 导出 PlayerLifecyclePolicyTest（退出清理判定含系统回收后台 Activity 不停止、服务端进度落盘准入与锁屏浮层自动隐藏规则 3 组用例）
[POS]: test/ui/player 的播放生命周期与 TV 锁屏纯规则单元测试；锁定 PL-07 离开播放页清理边界（仅用户退出或 Activity finishing，系统回收后台 Activity 不停止）、PL-08 挂件进度落盘准入与 TV-21 解锁浮层自动隐藏分支，不依赖 Android 运行时或播放器实例。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import com.liyifan.oneframe.playback.shouldServicePersistProgress
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayerLifecyclePolicyTest {
    @Test
    fun dispose_cleanup_only_stops_when_exiting_or_activity_finishing() {
        assertFalse(
            "页面离开但 Activity 未 finishing 保持后台播放",
            shouldStopPlaybackOnDispose(
                exitRequested = false,
                isChangingConfigurations = false,
                isFinishing = false,
            ),
        )
        assertFalse(
            "系统回收后台 Activity（isFinishing=false）不得停止后台播放",
            shouldStopPlaybackOnDispose(
                exitRequested = false,
                isChangingConfigurations = false,
                isFinishing = false,
            ),
        )
        assertFalse(
            "配置重建保持播放会话",
            shouldStopPlaybackOnDispose(
                exitRequested = false,
                isChangingConfigurations = true,
                isFinishing = false,
            ),
        )
        assertTrue(
            "用户显式退出总是停止会话",
            shouldStopPlaybackOnDispose(
                exitRequested = true,
                isChangingConfigurations = true,
                isFinishing = false,
            ),
        )
        assertTrue(
            "Activity 真正 finishing 时停止会话",
            shouldStopPlaybackOnDispose(
                exitRequested = false,
                isChangingConfigurations = false,
                isFinishing = true,
            ),
        )
    }

    @Test
    fun service_progress_persist_requires_positive_media_known_duration_and_no_foreground_observer() {
        assertTrue(shouldServicePersistProgress(12L, 60_000L, false, false))
        assertFalse(shouldServicePersistProgress(null, 60_000L, false, false))
        assertFalse(shouldServicePersistProgress(0L, 60_000L, false, false))
        assertFalse(shouldServicePersistProgress(-1L, 60_000L, false, false))
        assertFalse(shouldServicePersistProgress(12L, 0L, false, false))
        assertFalse(shouldServicePersistProgress(12L, 60_000L, true, false))
        assertFalse(shouldServicePersistProgress(12L, 60_000L, false, true))
    }

    @Test
    fun lock_overlay_auto_hide_only_on_touch_without_touch_exploration() {
        assertTrue(shouldAutoHideLockOverlay(keyboardOrTelevisionInput = false, touchExplorationEnabled = false))
        assertFalse(shouldAutoHideLockOverlay(keyboardOrTelevisionInput = true, touchExplorationEnabled = false))
        assertFalse(shouldAutoHideLockOverlay(keyboardOrTelevisionInput = false, touchExplorationEnabled = true))
        assertFalse(shouldAutoHideLockOverlay(keyboardOrTelevisionInput = true, touchExplorationEnabled = true))
    }
}
