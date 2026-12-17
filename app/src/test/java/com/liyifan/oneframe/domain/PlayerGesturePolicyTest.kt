/*
[INPUT]: 依赖 JUnit 4；依赖主源码 domain.PlayerGesturePolicy 与 DoubleTapAction
[OUTPUT]: 导出 PlayerGesturePolicyTest（双击快进/快退关闭时保留中间播放暂停、两侧返回 null、横向滑动开关与非法位移判断、长按倍速开关判断测试）
[POS]: domain 层播放手势开关纯规则的单元测试。锁定三个手势开关关闭时不触发对应手势，且非法位移不执行横向 seek。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayerGesturePolicyTest {
    @Test
    fun effectiveDoubleTapAction_keeps_center_toggle_when_seek_disabled() {
        DoubleTapAction.entries.forEach { action ->
            assertEquals(action, PlayerGesturePolicy.effectiveDoubleTapAction(true, action))
        }
        assertNull(PlayerGesturePolicy.effectiveDoubleTapAction(false, DoubleTapAction.REWIND))
        assertNull(PlayerGesturePolicy.effectiveDoubleTapAction(false, DoubleTapAction.FORWARD))
        assertEquals(
            DoubleTapAction.TOGGLE_PLAY,
            PlayerGesturePolicy.effectiveDoubleTapAction(false, DoubleTapAction.TOGGLE_PLAY),
        )
    }

    @Test
    fun shouldSeekHorizontally_requires_enabled_and_nonzero_finite_delta() {
        assertTrue(PlayerGesturePolicy.shouldSeekHorizontally(true, 0.25f))
        assertTrue(PlayerGesturePolicy.shouldSeekHorizontally(true, -0.25f))
        assertFalse(PlayerGesturePolicy.shouldSeekHorizontally(false, 0.25f))
        assertFalse(PlayerGesturePolicy.shouldSeekHorizontally(true, 0f))
        assertFalse(PlayerGesturePolicy.shouldSeekHorizontally(true, Float.NaN))
        assertFalse(PlayerGesturePolicy.shouldSeekHorizontally(true, Float.POSITIVE_INFINITY))
        assertFalse(PlayerGesturePolicy.shouldSeekHorizontally(true, Float.NEGATIVE_INFINITY))
    }

    @Test
    fun shouldEnterLongPressSpeed_follows_enabled_switch() {
        assertTrue(PlayerGesturePolicy.shouldEnterLongPressSpeed(true))
        assertFalse(PlayerGesturePolicy.shouldEnterLongPressSpeed(false))
    }
}
