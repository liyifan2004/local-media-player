/*
[INPUT]: 依赖 JUnit 4；依赖主源码 domain.WidgetPlaybackPolicy、WidgetPlaybackAction 与 WidgetPlaybackIcon
[OUTPUT]: 导出 WidgetPlaybackPolicyTest（桌面小组件播放按钮动作解析、可见性、图标映射与动作谓词测试）
[POS]: domain 层桌面小组件播放按钮规则的单元测试。锁定播放中 PAUSE、已加载暂停 PLAY_CURRENT、无媒体有历史 PLAY_TARGET、无媒体无历史 OPEN_APP 的优先级与按钮隐藏规则。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetPlaybackPolicyTest {
    @Test
    fun resolveAction_no_media_and_no_target_returns_open_app() {
        assertEquals(
            WidgetPlaybackAction.OPEN_APP,
            WidgetPlaybackPolicy.resolveAction(
                isPlaying = false,
                hasLoadedMedia = false,
                hasResumableTarget = false,
            ),
        )
    }

    @Test
    fun resolveAction_playing_returns_pause_even_with_target() {
        assertEquals(
            WidgetPlaybackAction.PAUSE,
            WidgetPlaybackPolicy.resolveAction(
                isPlaying = true,
                hasLoadedMedia = true,
                hasResumableTarget = true,
            ),
        )
        assertEquals(
            WidgetPlaybackAction.PAUSE,
            WidgetPlaybackPolicy.resolveAction(
                isPlaying = true,
                hasLoadedMedia = false,
                hasResumableTarget = false,
            ),
        )
    }

    @Test
    fun resolveAction_loaded_media_paused_returns_play_current_and_prefers_current_over_target() {
        assertEquals(
            WidgetPlaybackAction.PLAY_CURRENT,
            WidgetPlaybackPolicy.resolveAction(
                isPlaying = false,
                hasLoadedMedia = true,
                hasResumableTarget = false,
            ),
        )
        assertEquals(
            WidgetPlaybackAction.PLAY_CURRENT,
            WidgetPlaybackPolicy.resolveAction(
                isPlaying = false,
                hasLoadedMedia = true,
                hasResumableTarget = true,
            ),
        )
    }

    @Test
    fun resolveAction_no_loaded_media_with_target_returns_play_target() {
        assertEquals(
            WidgetPlaybackAction.PLAY_TARGET,
            WidgetPlaybackPolicy.resolveAction(
                isPlaying = false,
                hasLoadedMedia = false,
                hasResumableTarget = true,
            ),
        )
    }

    @Test
    fun isButtonVisible_hides_only_open_app() {
        assertFalse(WidgetPlaybackPolicy.isButtonVisible(WidgetPlaybackAction.OPEN_APP))
        assertTrue(WidgetPlaybackPolicy.isButtonVisible(WidgetPlaybackAction.PLAY_TARGET))
        assertTrue(WidgetPlaybackPolicy.isButtonVisible(WidgetPlaybackAction.PLAY_CURRENT))
        assertTrue(WidgetPlaybackPolicy.isButtonVisible(WidgetPlaybackAction.PAUSE))
    }

    @Test
    fun icon_maps_each_action() {
        assertEquals(WidgetPlaybackIcon.NONE, WidgetPlaybackPolicy.icon(WidgetPlaybackAction.OPEN_APP))
        assertEquals(WidgetPlaybackIcon.PLAY, WidgetPlaybackPolicy.icon(WidgetPlaybackAction.PLAY_TARGET))
        assertEquals(WidgetPlaybackIcon.PLAY, WidgetPlaybackPolicy.icon(WidgetPlaybackAction.PLAY_CURRENT))
        assertEquals(WidgetPlaybackIcon.PAUSE, WidgetPlaybackPolicy.icon(WidgetPlaybackAction.PAUSE))
    }

    @Test
    fun action_predicates_are_mutually_exclusive() {
        for (action in WidgetPlaybackAction.entries) {
            val play = WidgetPlaybackPolicy.isPlayAction(action)
            val pause = WidgetPlaybackPolicy.isPauseAction(action)
            val openApp = WidgetPlaybackPolicy.opensApp(action)
            assertEquals(1, listOf(play, pause, openApp).count { it })
        }
        assertTrue(WidgetPlaybackPolicy.isPlayAction(WidgetPlaybackAction.PLAY_TARGET))
        assertTrue(WidgetPlaybackPolicy.isPlayAction(WidgetPlaybackAction.PLAY_CURRENT))
        assertTrue(WidgetPlaybackPolicy.isPauseAction(WidgetPlaybackAction.PAUSE))
        assertTrue(WidgetPlaybackPolicy.opensApp(WidgetPlaybackAction.OPEN_APP))
    }
}
