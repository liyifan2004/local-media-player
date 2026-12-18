/*
[INPUT]: 依赖 JUnit 4；依赖主源码 domain.TileStatePolicy、domain.TilePlaybackState 与 domain.TilePlaybackIcon
[OUTPUT]: 导出 TileStatePolicyTest（磁贴状态判定、仅播放中激活、图标语义映射、打开应用判定与标签回退测试）
[POS]: domain 层快速设置磁贴纯规则单元测试。锁定播放中优先 PAUSE、有媒体未播放 PLAY、无媒体 OPEN_APP、播放中唯一激活态、三态图标互异与标签兜底行为。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

import org.junit.Rule
import com.liyifan.oneframe.testing.DomainStringsTestRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TileStatePolicyTest {
    @get:Rule
    val domainStringsRule = DomainStringsTestRule()

    @Test
    fun resolveTileState_playing_with_media_returns_pause() {
        assertEquals(
            TilePlaybackState.PAUSE,
            TileStatePolicy.resolveTileState(isPlaying = true, hasMedia = true),
        )
    }

    @Test
    fun resolveTileState_playing_without_media_still_returns_pause() {
        assertEquals(
            TilePlaybackState.PAUSE,
            TileStatePolicy.resolveTileState(isPlaying = true, hasMedia = false),
        )
    }

    @Test
    fun resolveTileState_paused_with_media_returns_play() {
        assertEquals(
            TilePlaybackState.PLAY,
            TileStatePolicy.resolveTileState(isPlaying = false, hasMedia = true),
        )
    }

    @Test
    fun resolveTileState_no_media_returns_open_app() {
        assertEquals(
            TilePlaybackState.OPEN_APP,
            TileStatePolicy.resolveTileState(isPlaying = false, hasMedia = false),
        )
    }

    @Test
    fun activeState_is_true_only_while_playing() {
        assertFalse(TileStatePolicy.activeState(TilePlaybackState.PLAY))
        assertTrue(TileStatePolicy.activeState(TilePlaybackState.PAUSE))
        assertFalse(TileStatePolicy.activeState(TilePlaybackState.OPEN_APP))
    }

    @Test
    fun icon_distinguishes_play_pause_and_open_app() {
        assertEquals(TilePlaybackIcon.PLAY, TileStatePolicy.icon(TilePlaybackState.PLAY))
        assertEquals(TilePlaybackIcon.PAUSE, TileStatePolicy.icon(TilePlaybackState.PAUSE))
        assertEquals(TilePlaybackIcon.APP, TileStatePolicy.icon(TilePlaybackState.OPEN_APP))
        assertEquals(
            TilePlaybackState.entries.size,
            TilePlaybackState.entries.map { TileStatePolicy.icon(it) }.toSet().size,
        )
    }

    @Test
    fun opensApp_is_true_for_open_app_only() {
        assertFalse(TileStatePolicy.opensApp(TilePlaybackState.PLAY))
        assertFalse(TileStatePolicy.opensApp(TilePlaybackState.PAUSE))
        assertTrue(TileStatePolicy.opensApp(TilePlaybackState.OPEN_APP))
    }

    @Test
    fun label_prefers_localized_text_and_falls_back_when_blank_or_missing() {
        assertEquals("Pause", TileStatePolicy.label(TilePlaybackState.PAUSE, "Pause"))
        assertEquals("暂停播放", TileStatePolicy.defaultLabelFor(TilePlaybackState.PAUSE))
        assertEquals("继续播放", TileStatePolicy.label(TilePlaybackState.PLAY, null))
        assertEquals("打开一格", TileStatePolicy.label(TilePlaybackState.OPEN_APP, "   "))
        assertEquals("打开一格", TileStatePolicy.label(TilePlaybackState.OPEN_APP))
    }

    @Test
    fun default_labels_are_non_blank_and_distinct() {
        val labels = TilePlaybackState.entries.map { it.defaultLabel }
        assertTrue(labels.all { it.isNotBlank() })
        assertEquals(labels.size, labels.toSet().size)
    }
}
