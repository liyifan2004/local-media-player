/*
[INPUT]: 依赖 JUnit 4 与主源码 ui.player（shouldHandlePlaybackEndedEvent、ActivePlaybackScreenRegistry）
[OUTPUT]: 导出 PlayerBackgroundPlaybackControllerTest（播放结束事件归属规则矩阵与活跃播放页登记回退测试）
[POS]: ui/player 后台播放结束协调器的纯规则单元测试。锁定多播放页实例共享 ExoPlayer 时旧 ViewModel 的静默边界，无需 Android 运行时。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayerBackgroundPlaybackControllerTest {
    @After
    fun tearDown() {
        ActivePlaybackScreenRegistry.clearForTest()
    }

    @Test
    fun active_screen_or_foreground_handler_owns_ended_event() {
        assertTrue(
            shouldHandlePlaybackEndedEvent(
                eventMediaId = null,
                viewModelItemId = null,
                hasForegroundHandler = false,
                isActivePlaybackScreen = true,
                hasOtherActivePlaybackScreen = false,
            ),
        )
        assertTrue(
            shouldHandlePlaybackEndedEvent(
                eventMediaId = 2L,
                viewModelItemId = 1L,
                hasForegroundHandler = true,
                isActivePlaybackScreen = false,
                hasOtherActivePlaybackScreen = false,
            ),
        )
    }

    @Test
    fun stale_screen_is_silenced_when_another_screen_is_active() {
        assertFalse(
            shouldHandlePlaybackEndedEvent(
                eventMediaId = 1L,
                viewModelItemId = 1L,
                hasForegroundHandler = false,
                isActivePlaybackScreen = false,
                hasOtherActivePlaybackScreen = true,
            ),
        )
        assertFalse(
            shouldHandlePlaybackEndedEvent(
                eventMediaId = 1L,
                viewModelItemId = 1L,
                hasForegroundHandler = true,
                isActivePlaybackScreen = false,
                hasOtherActivePlaybackScreen = true,
            ),
        )
    }

    @Test
    fun background_auto_advance_requires_matching_media_id_and_no_other_active_screen() {
        assertTrue(
            shouldHandlePlaybackEndedEvent(
                eventMediaId = 7L,
                viewModelItemId = 7L,
                hasForegroundHandler = false,
                isActivePlaybackScreen = false,
                hasOtherActivePlaybackScreen = false,
            ),
        )
        assertFalse(
            shouldHandlePlaybackEndedEvent(
                eventMediaId = 8L,
                viewModelItemId = 7L,
                hasForegroundHandler = false,
                isActivePlaybackScreen = false,
                hasOtherActivePlaybackScreen = false,
            ),
        )
        assertFalse(
            shouldHandlePlaybackEndedEvent(
                eventMediaId = null,
                viewModelItemId = 7L,
                hasForegroundHandler = false,
                isActivePlaybackScreen = false,
                hasOtherActivePlaybackScreen = false,
            ),
        )
        assertFalse(
            shouldHandlePlaybackEndedEvent(
                eventMediaId = 7L,
                viewModelItemId = null,
                hasForegroundHandler = false,
                isActivePlaybackScreen = false,
                hasOtherActivePlaybackScreen = false,
            ),
        )
    }

    @Test
    fun registry_only_keeps_latest_activated_owner_and_releases_on_deactivate() {
        val first = Any()
        val second = Any()
        ActivePlaybackScreenRegistry.activate(first)
        assertTrue(ActivePlaybackScreenRegistry.isActive(first))
        assertFalse(ActivePlaybackScreenRegistry.hasOtherActive(first))

        ActivePlaybackScreenRegistry.activate(second)
        assertFalse(ActivePlaybackScreenRegistry.isActive(first))
        assertTrue(ActivePlaybackScreenRegistry.hasOtherActive(first))
        assertTrue(ActivePlaybackScreenRegistry.isActive(second))
        assertFalse(ActivePlaybackScreenRegistry.hasOtherActive(second))

        ActivePlaybackScreenRegistry.deactivate(first)
        assertTrue(ActivePlaybackScreenRegistry.isActive(second))

        ActivePlaybackScreenRegistry.deactivate(second)
        assertFalse(ActivePlaybackScreenRegistry.isActive(second))
        assertFalse(ActivePlaybackScreenRegistry.hasOtherActive(first))
    }
}
