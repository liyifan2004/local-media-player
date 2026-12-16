/*
[INPUT]: 依赖 JUnit 4；依赖主源码 domain.PlayerLockPolicy、domain.LockBackAction
[OUTPUT]: 导出 PlayerLockPolicyTest（锁定态手势判定、锁徽标可见性、返回键动作、切集解锁与 PiP 解锁测试）
[POS]: domain 层播放页防误触锁定纯规则的单元测试。覆盖锁定/解锁分支与切集、PiP 自动解锁边界。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayerLockPolicyTest {
    @Test
    fun blocks_gestures_when_locked() {
        assertFalse(PlayerLockPolicy.canHandleGesture(locked = true))
    }

    @Test
    fun allows_gestures_when_unlocked() {
        assertTrue(PlayerLockPolicy.canHandleGesture(locked = false))
    }

    @Test
    fun shows_lock_badge_only_when_locked_without_controls() {
        assertTrue(PlayerLockPolicy.shouldShowLockBadge(locked = true, controlsVisible = false))
        assertFalse(PlayerLockPolicy.shouldShowLockBadge(locked = true, controlsVisible = true))
        assertFalse(PlayerLockPolicy.shouldShowLockBadge(locked = false, controlsVisible = false))
        assertFalse(PlayerLockPolicy.shouldShowLockBadge(locked = false, controlsVisible = true))
    }

    @Test
    fun back_consumes_to_unlock_when_locked() {
        assertEquals(LockBackAction.UNLOCK, PlayerLockPolicy.consumeBackWhenLocked(locked = true))
    }

    @Test
    fun back_defaults_when_unlocked() {
        assertEquals(LockBackAction.DEFAULT, PlayerLockPolicy.consumeBackWhenLocked(locked = false))
    }

    @Test
    fun media_change_clears_lock() {
        assertFalse(PlayerLockPolicy.resolveLockStateAfterMediaChange(locked = true, mediaChanged = true))
        assertFalse(PlayerLockPolicy.resolveLockStateAfterMediaChange(locked = false, mediaChanged = true))
    }

    @Test
    fun same_media_keeps_lock_state() {
        assertTrue(PlayerLockPolicy.resolveLockStateAfterMediaChange(locked = true, mediaChanged = false))
        assertFalse(PlayerLockPolicy.resolveLockStateAfterMediaChange(locked = false, mediaChanged = false))
    }

    @Test
    fun pip_enter_unlocks_only_in_pip() {
        assertTrue(PlayerLockPolicy.shouldUnlockOnPipEnter(isInPip = true))
        assertFalse(PlayerLockPolicy.shouldUnlockOnPipEnter(isInPip = false))
    }
}
