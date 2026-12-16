/*
[INPUT]: 依赖 JUnit 4；依赖主源码 domain.SpeedScopePolicy、SpeedApplyScope
[OUTPUT]: 导出 SpeedScopePolicyTest（倍速仅当前媒体 / 全局记忆两种策略测试）
[POS]: domain 层倍速作用域规则的单元测试。锁定切换下一个媒体时的初始倍速与是否持久化。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.localmediaplayer.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SpeedScopePolicyTest {
    @Test
    fun current_media_scope_resets_next_media_to_normal_speed() {
        assertEquals(1f, SpeedScopePolicy.speedForNewMedia(SpeedApplyScope.CURRENT_MEDIA, 2f), 0.0001f)
        assertFalse(SpeedScopePolicy.shouldPersistSelectedSpeed(SpeedApplyScope.CURRENT_MEDIA))
    }

    @Test
    fun remember_globally_scope_reuses_remembered_speed_clamped() {
        assertEquals(1.5f, SpeedScopePolicy.speedForNewMedia(SpeedApplyScope.REMEMBER_GLOBALLY, 1.5f), 0.0001f)
        assertEquals(4f, SpeedScopePolicy.speedForNewMedia(SpeedApplyScope.REMEMBER_GLOBALLY, 9f), 0.0001f)
        assertTrue(SpeedScopePolicy.shouldPersistSelectedSpeed(SpeedApplyScope.REMEMBER_GLOBALLY))
    }
}
