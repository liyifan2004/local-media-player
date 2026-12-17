/*
[INPUT]: 依赖 JUnit 4 与主源码 ui.navigation（shouldIgnorePlayerDeepLink、PLAYER_ROUTE_PATTERN）
[OUTPUT]: 导出 PlayerDeepLinkTargetTest（播放页同目标深链/通知深链忽略导航、不同目标或其他页面不忽略）
[POS]: test/ui/player 的深链同目标去重纯规则测试；锁定通知或同媒体深链不 pop 重建丢失队列/随机/循环状态。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import com.liyifan.oneframe.ui.navigation.PLAYER_ROUTE_PATTERN
import com.liyifan.oneframe.ui.navigation.shouldIgnorePlayerDeepLink
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayerDeepLinkTargetTest {
    @Test
    fun ignores_same_target_on_player_route_and_allows_other_targets_or_routes() {
        assertTrue(shouldIgnorePlayerDeepLink(PLAYER_ROUTE_PATTERN, 10L, 20L, 10L))
        assertTrue(shouldIgnorePlayerDeepLink(PLAYER_ROUTE_PATTERN, 10L, 20L, 20L))
        assertFalse(shouldIgnorePlayerDeepLink(PLAYER_ROUTE_PATTERN, 10L, 20L, 30L))
        assertFalse(shouldIgnorePlayerDeepLink("settings", 10L, 20L, 20L))
        assertFalse(shouldIgnorePlayerDeepLink(null, null, 20L, 20L))
    }
}
