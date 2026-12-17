/*
[INPUT]: 依赖 JUnit 4；依赖主源码 domain（DeepLinkPolicy、DeepLinkTarget、PlayerLaunchRoutePolicy）
[OUTPUT]: 导出 PlayerSessionDeepLinkTest（MediaSession 通知点击目标：正 id 库内深链、外部媒体/空 id 会话深链、deep link 解析往返与非法路径拒绝 3 个用例）
[POS]: test/ui/player 的 MediaSession 会话跳转纯规则测试；锁定外部媒体（负值 id/网络媒体）通知点击始终可路由回播放页。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import com.liyifan.oneframe.domain.DeepLinkPolicy
import com.liyifan.oneframe.domain.DeepLinkTarget
import com.liyifan.oneframe.domain.PlayerLaunchRoutePolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PlayerSessionDeepLinkTest {
    @Test
    fun positiveLibraryMediaIdUsesLibraryPlayerDeepLink() {
        assertEquals("oneframe://player/42", PlayerLaunchRoutePolicy.sessionActivityDeepLink(42L))
        assertEquals(DeepLinkTarget.Player(42L), DeepLinkPolicy.parseDeepLink("oneframe://player/42"))
    }

    @Test
    fun externalOrMissingMediaIdUsesRoutableSessionDeepLink() {
        val sessionLink = DeepLinkPolicy.playerSessionDeepLink()
        assertEquals("oneframe://player/external", sessionLink)
        assertEquals(sessionLink, PlayerLaunchRoutePolicy.sessionActivityDeepLink(null))
        assertEquals(sessionLink, PlayerLaunchRoutePolicy.sessionActivityDeepLink(0L))
        assertEquals(sessionLink, PlayerLaunchRoutePolicy.sessionActivityDeepLink(-1L))
        assertEquals(sessionLink, PlayerLaunchRoutePolicy.sessionActivityDeepLink(-7L))
        assertEquals(DeepLinkTarget.PlayerSession, DeepLinkPolicy.parseDeepLink(sessionLink))
        assertEquals(DeepLinkTarget.PlayerSession, DeepLinkPolicy.parseDeepLink("oneframe://player/external"))
        assertEquals(DeepLinkTarget.PlayerSession, DeepLinkPolicy.parseDeepLink("oneframe://player/external/"))
        assertEquals(DeepLinkTarget.PlayerSession, DeepLinkPolicy.parseDeepLink("OneFrame://PLAYER/External"))
    }

    @Test
    fun malformedSessionPathsRemainRejected() {
        assertNull(DeepLinkPolicy.parseDeepLink("oneframe://player/ext"))
        assertNull(DeepLinkPolicy.parseDeepLink("oneframe://player/external/extra"))
        assertNull(DeepLinkPolicy.parseDeepLink("oneframe://player/-1"))
        assertNull(DeepLinkPolicy.parseDeepLink("oneframe://folder/external"))
    }
}
