/*
[INPUT]: 依赖 Compose UI Test（createComposeRule、performTouchInput、waitUntil）与同包 PlayerGestureLayer/PlayerGestureHandlers；依赖 JUnit4 断言
[OUTPUT]: 导出 PlayerGestureLayerTest（单击立即响应、双击、无死区长按释放、长按起止、横向拖动、左半屏与右半屏纵向拖动、关闭横向滑动忽略横向拖动、关闭双击只触发单击 9 个仪器测试）
[POS]: androidTest 的手势识别层仪器测试。在真实 Compose 手势管线上验证 PlayerGestureLayer 的即时单击、双击窗口、无死区长按释放、位移阈值与横向滑动/双击开关禁用行为。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.click
import androidx.compose.ui.test.doubleClick
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class PlayerGestureLayerTest {
    @get:Rule
    val composeRule = createComposeRule()

    private class Recorder {
        var taps: Int = 0
        var doubleTaps: Int = 0
        var longPressStarts: Int = 0
        var longPressEnds: Int = 0
        var horizontalStarts: Int = 0
        var horizontalDrags: Int = 0
        var horizontalEnds: Int = 0
        var verticalStarts: Int = 0
        var verticalDrags: Int = 0
        var verticalEnds: Int = 0
        var verticalStartLeftHalf: Boolean? = null
    }

    private fun launchLayer(
        horizontalSeekEnabled: Boolean = true,
        doubleTapEnabled: Boolean = true,
        longPressEnabled: Boolean = true,
    ): Recorder {
        val recorder = Recorder()
        composeRule.setContent {
            Box(modifier = Modifier.fillMaxSize()) {
                PlayerGestureLayer(
                    horizontalSeekEnabled = horizontalSeekEnabled,
                    doubleTapEnabled = doubleTapEnabled,
                    longPressEnabled = longPressEnabled,
                    handlers = PlayerGestureHandlers(
                        onTap = { recorder.taps++ },
                        onDoubleTap = { _, _ -> recorder.doubleTaps++ },
                        onLongPressStart = { recorder.longPressStarts++ },
                        onLongPressEnd = { recorder.longPressEnds++ },
                        onHorizontalDragStart = { recorder.horizontalStarts++ },
                        onHorizontalDrag = { recorder.horizontalDrags++ },
                        onHorizontalDragEnd = { recorder.horizontalEnds++ },
                        onVerticalDragStart = {
                            recorder.verticalStarts++
                            recorder.verticalStartLeftHalf = it
                        },
                        onVerticalDrag = { recorder.verticalDrags++ },
                        onVerticalDragEnd = { recorder.verticalEnds++ },
                    ),
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        return recorder
    }

    @Test
    fun single_tap_fires_immediately_on_release() {
        val recorder = launchLayer()
        composeRule.onRoot().performTouchInput { click(center) }
        composeRule.waitForIdle()
        assertEquals(1, recorder.taps)
        assertEquals(0, recorder.doubleTaps)
    }

    @Test
    fun hold_between_single_tap_and_long_press_still_counts_as_tap() {
        val recorder = launchLayer()
        composeRule.onRoot().performTouchInput {
            down(center)
            advanceEventTime(350L)
            up()
        }
        composeRule.waitForIdle()
        assertEquals(1, recorder.taps)
        assertEquals(0, recorder.longPressStarts)
        assertEquals(0, recorder.doubleTaps)
    }

    @Test
    fun double_tap_fires_double_callback_after_first_tap() {
        val recorder = launchLayer()
        composeRule.onRoot().performTouchInput { doubleClick(center) }
        composeRule.waitUntil(timeoutMillis = 1_500L) { recorder.doubleTaps == 1 }
        composeRule.waitForIdle()
        assertEquals(1, recorder.doubleTaps)
        assertEquals(1, recorder.taps)
    }

    @Test
    fun long_press_reports_start_then_end() {
        val recorder = launchLayer()
        composeRule.onRoot().performTouchInput { down(center) }
        composeRule.waitUntil(timeoutMillis = 2_000L) { recorder.longPressStarts == 1 }
        composeRule.onRoot().performTouchInput { up() }
        composeRule.waitForIdle()
        assertEquals(1, recorder.longPressStarts)
        assertEquals(1, recorder.longPressEnds)
        assertEquals(0, recorder.taps)
    }

    @Test
    fun horizontal_drag_reports_start_drag_and_end() {
        val recorder = launchLayer()
        composeRule.onRoot().performTouchInput {
            val y = center.y
            swipe(
                start = Offset(width * 0.15f, y),
                end = Offset(width * 0.85f, y),
                durationMillis = 250L,
            )
        }
        composeRule.waitForIdle()
        assertTrue(recorder.horizontalStarts >= 1)
        assertTrue(recorder.horizontalDrags >= 1)
        assertEquals(1, recorder.horizontalEnds)
        assertEquals(0, recorder.verticalStarts)
        assertEquals(0, recorder.doubleTaps)
    }

    @Test
    fun vertical_drag_on_left_half_reports_left_side() {
        val recorder = launchLayer()
        composeRule.onRoot().performTouchInput {
            val x = width * 0.25f
            swipe(
                start = Offset(x, center.y + height * 0.2f),
                end = Offset(x, center.y - height * 0.2f),
                durationMillis = 250L,
            )
        }
        composeRule.waitForIdle()
        assertEquals(1, recorder.verticalStarts)
        assertEquals(true, recorder.verticalStartLeftHalf)
        assertTrue(recorder.verticalDrags >= 1)
        assertEquals(1, recorder.verticalEnds)
    }

    @Test
    fun disabled_horizontal_seek_ignores_horizontal_drag_without_tap() {
        val recorder = launchLayer(horizontalSeekEnabled = false)
        composeRule.onRoot().performTouchInput {
            val y = center.y
            swipe(
                start = Offset(width * 0.15f, y),
                end = Offset(width * 0.85f, y),
                durationMillis = 250L,
            )
        }
        composeRule.waitForIdle()
        assertEquals(0, recorder.horizontalStarts)
        assertEquals(0, recorder.horizontalDrags)
        assertEquals(0, recorder.horizontalEnds)
        assertEquals(0, recorder.taps)
        assertEquals(0, recorder.verticalStarts)
    }

    @Test
    fun disabled_double_tap_fires_single_taps_only() {
        val recorder = launchLayer(doubleTapEnabled = false)
        composeRule.onRoot().performTouchInput { doubleClick(center) }
        composeRule.waitForIdle()
        assertEquals(0, recorder.doubleTaps)
        assertEquals(2, recorder.taps)
    }

    @Test
    fun vertical_drag_on_right_half_reports_right_side() {
        val recorder = launchLayer()
        composeRule.onRoot().performTouchInput {
            val x = width * 0.75f
            swipe(
                start = Offset(x, center.y + height * 0.2f),
                end = Offset(x, center.y - height * 0.2f),
                durationMillis = 250L,
            )
        }
        composeRule.waitForIdle()
        assertEquals(1, recorder.verticalStarts)
        assertEquals(false, recorder.verticalStartLeftHalf)
        assertTrue(recorder.verticalDrags >= 1)
        assertEquals(1, recorder.verticalEnds)
    }
}
