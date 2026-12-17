/*
[INPUT]: 依赖 JUnit 4；依赖主源码 ui.settings.isPlayerOrientationApplicable
[OUTPUT]: 导出 PlayerOrientationVisibilityTest（紧凑手机显示、横屏紧凑、平板/宽屏/多窗口/TV 隐藏与 600dp 边界 6 个用例）
[POS]: ui/settings 的单元测试。锁定播放器屏幕方向设置仅在紧凑手机（最短边 < 600dp）非 TV 非多窗口时显示，与播放器代理判定一致。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.settings

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayerOrientationVisibilityTest {
    @Test
    fun compact_phone_shows_orientation_setting() {
        assertTrue(
            isPlayerOrientationApplicable(
                televisionDevice = false,
                windowWidthDp = 360f,
                windowHeightDp = 800f,
            ),
        )
    }

    @Test
    fun compact_phone_landscape_uses_shortest_edge() {
        assertTrue(
            isPlayerOrientationApplicable(
                televisionDevice = false,
                windowWidthDp = 800f,
                windowHeightDp = 360f,
            ),
        )
    }

    @Test
    fun tablet_hides_orientation_setting() {
        assertFalse(
            isPlayerOrientationApplicable(
                televisionDevice = false,
                windowWidthDp = 800f,
                windowHeightDp = 1280f,
            ),
        )
    }

    @Test
    fun expanded_screen_hides_orientation_setting() {
        assertFalse(
            isPlayerOrientationApplicable(
                televisionDevice = false,
                windowWidthDp = 1280f,
                windowHeightDp = 800f,
            ),
        )
    }

    @Test
    fun television_and_multi_window_hide_orientation_setting() {
        assertFalse(
            isPlayerOrientationApplicable(
                televisionDevice = true,
                windowWidthDp = 360f,
                windowHeightDp = 800f,
            ),
        )
        assertFalse(
            isPlayerOrientationApplicable(
                televisionDevice = false,
                windowWidthDp = 360f,
                windowHeightDp = 800f,
                inMultiWindow = true,
            ),
        )
    }

    @Test
    fun compact_boundary_is_exclusive_at_600dp() {
        assertTrue(
            isPlayerOrientationApplicable(
                televisionDevice = false,
                windowWidthDp = 599f,
                windowHeightDp = 900f,
            ),
        )
        assertFalse(
            isPlayerOrientationApplicable(
                televisionDevice = false,
                windowWidthDp = 600f,
                windowHeightDp = 900f,
            ),
        )
    }
}
