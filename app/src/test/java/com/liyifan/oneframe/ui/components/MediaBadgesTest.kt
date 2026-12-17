/*
[INPUT]: 依赖 JUnit 4、ui.graphics.Color 与 ui.theme.MediaOverlayTokens；依赖主源码 ui.components.shouldDrawTrackOverlay
[OUTPUT]: 导出 MediaBadgesTest（透明叠加轨不绘制、同色叠加轨不绘制避免双重轨道、异色叠加轨绘制 3 个用例）
[POS]: test/ui/components 的续播进度条纯逻辑单测。锁定 PlaybackProgressBar 传同色 ProgressTrack 时只绘制单层底轨，防止半透明轨道叠加变深。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.components

import androidx.compose.ui.graphics.Color
import com.liyifan.oneframe.ui.theme.MediaOverlayTokens
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MediaBadgesTest {
    @Test
    fun transparent_overlay_is_not_drawn() {
        assertFalse(shouldDrawTrackOverlay(MediaOverlayTokens.ProgressTrack, Color.Transparent))
    }

    @Test
    fun overlay_matching_track_color_is_not_drawn_to_avoid_double_track() {
        assertFalse(
            shouldDrawTrackOverlay(
                trackColor = MediaOverlayTokens.ProgressTrack,
                trackOverlayColor = MediaOverlayTokens.ProgressTrack,
            ),
        )
    }

    @Test
    fun distinct_overlay_color_is_drawn() {
        assertTrue(
            shouldDrawTrackOverlay(
                trackColor = Color.Black,
                trackOverlayColor = MediaOverlayTokens.ProgressTrack,
            ),
        )
    }
}
