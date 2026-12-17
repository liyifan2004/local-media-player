/*
[INPUT]: 依赖 JUnit 4；依赖主源码 domain.PlayerLaunchRoute 与 PlayerLaunchRoutePolicy
[OUTPUT]: 导出 PlayerLaunchRoutePolicyTest（库内正 mediaId 深链优先、外部媒体负 id 回退 URI、null/非法 URI 回退首页、深链生成与播放器 mediaId 解析 5 个用例）
[POS]: domain 层挂件/磁贴回退打开页面路由纯规则测试。锁定库内媒体必须走 oneframe://player/{id} 保留续播，仅 null/外部媒体才回退外部 URI。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PlayerLaunchRoutePolicyTest {
    @Test
    fun library_media_id_prefers_deep_link_route() {
        assertEquals(
            PlayerLaunchRoute.LibraryMedia(42L),
            PlayerLaunchRoutePolicy.resolve(
                mediaId = 42L,
                mediaUri = "content://media/external/video/42",
            ),
        )
    }

    @Test
    fun null_media_id_with_supported_uri_uses_external_media_route() {
        assertEquals(
            PlayerLaunchRoute.ExternalMedia("content://media/external/video/7"),
            PlayerLaunchRoutePolicy.resolve(
                mediaId = null,
                mediaUri = "content://media/external/video/7",
            ),
        )
        assertEquals(
            PlayerLaunchRoute.ExternalMedia("file:///storage/emulated/0/Movies/a.mp4"),
            PlayerLaunchRoutePolicy.resolve(
                mediaId = -1L,
                mediaUri = "file:///storage/emulated/0/Movies/a.mp4",
            ),
        )
    }

    @Test
    fun null_id_and_unsupported_or_missing_uri_falls_back_to_app_home() {
        assertEquals(
            PlayerLaunchRoute.AppHome,
            PlayerLaunchRoutePolicy.resolve(mediaId = null, mediaUri = null),
        )
        assertEquals(
            PlayerLaunchRoute.AppHome,
            PlayerLaunchRoutePolicy.resolve(
                mediaId = -2L,
                mediaUri = "https://example.com/video.mp4",
            ),
        )
        assertEquals(
            PlayerLaunchRoute.AppHome,
            PlayerLaunchRoutePolicy.resolve(mediaId = 0L, mediaUri = "content://"),
        )
    }

    @Test
    fun deep_link_matches_shortcut_policy_contract() {
        assertEquals(
            "oneframe://player/42",
            PlayerLaunchRoutePolicy.deepLinkForLibraryMedia(42L),
        )
        assertNull(PlayerLaunchRoutePolicy.deepLinkForLibraryMedia(0L))
        assertNull(PlayerLaunchRoutePolicy.deepLinkForLibraryMedia(-1L))
    }

    @Test
    fun player_media_id_string_parses_only_positive_library_ids() {
        assertEquals(42L, PlayerLaunchRoutePolicy.mediaIdFromPlayerString("42"))
        assertNull(PlayerLaunchRoutePolicy.mediaIdFromPlayerString("0"))
        assertNull(PlayerLaunchRoutePolicy.mediaIdFromPlayerString("-1"))
        assertNull(PlayerLaunchRoutePolicy.mediaIdFromPlayerString("external"))
        assertNull(PlayerLaunchRoutePolicy.mediaIdFromPlayerString(null))
    }
}
