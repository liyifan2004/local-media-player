/*
[INPUT]: 依赖 JUnit 4 与主源码同包 PlayerMediaSharePolicy/PlayerMediaShareActions
[OUTPUT]: 导出 PlayerMediaSharePolicyTest（http/https 网络直链与 content/file/自定义 scheme 本地媒体的动作分流断言）
[POS]: test/ui/player 的媒体外部动作纯规则单元测试；锁定 R1B-01 网络直链不得走文件分享与媒体 MIME 外部打开。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayerMediaSharePolicyTest {
    @Test
    fun https_and_http_links_share_link_and_open_in_browser() {
        listOf(
            "https://example.com/video.mp4",
            "HTTP://example.com/live/stream.m3u8",
            "  https://example.com/a.mp3?sig=abc#frag  ",
        ).forEach { uri ->
            assertTrue("应识别为网络媒体: $uri", PlayerMediaSharePolicy.isNetworkMediaUri(uri))
            val actions = PlayerMediaSharePolicy.actionsForUri(uri)
            assertTrue(actions.isNetwork)
            assertFalse(actions.shareFile)
            assertFalse(actions.openExternally)
            assertTrue(actions.shareLink)
            assertTrue(actions.openInBrowser)
        }
    }

    @Test
    fun local_content_and_file_uris_keep_file_actions() {
        listOf(
            "content://com.android.providers.media.documents/document/video%3A42",
            "file:///storage/emulated/0/Movies/demo.mp4",
            "content://media/external/audio/media/7",
            "unsupported:opaque",
        ).forEach { uri ->
            assertFalse("应视为本地媒体: $uri", PlayerMediaSharePolicy.isNetworkMediaUri(uri))
            val actions = PlayerMediaSharePolicy.actionsForUri(uri)
            assertFalse(actions.isNetwork)
            assertTrue(actions.shareFile)
            assertTrue(actions.openExternally)
            assertFalse(actions.shareLink)
            assertFalse(actions.openInBrowser)
        }
    }

    @Test
    fun actionsForUri_is_consistent_with_isNetworkMediaUri() {
        val expected = PlayerMediaShareActions(
            isNetwork = true,
            shareFile = false,
            openExternally = false,
            shareLink = true,
            openInBrowser = true,
        )
        assertEquals(expected, PlayerMediaSharePolicy.actionsForUri("https://example.com/a"))
    }
}
