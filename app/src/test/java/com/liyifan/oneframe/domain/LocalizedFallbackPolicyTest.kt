/*
[INPUT]: 依赖 JUnit 4；依赖主源码 domain（NetworkMediaPolicy、ExternalFilePolicy、M3uPlaylistPolicy、MediaFileSharePolicy、PlaybackSharePolicy、M3uEntry、MediaType）
[OUTPUT]: 导出 LocalizedFallbackPolicyTest（网络、外部、M3U 与分享规则可注入本地化回退标题测试）
[POS]: domain 层回退文案本地化单元测试。锁定中文默认回退不变，调用层可传入英文回退标题与文件名主干。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

import com.liyifan.oneframe.testing.DomainStringsTestRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.util.TimeZone

class LocalizedFallbackPolicyTest {
    @get:Rule
    val domainStringsRule = DomainStringsTestRule()

    @Test
    fun network_media_fallback_accepts_localized_title() {
        assertEquals("网络媒体", NetworkMediaPolicy.titleFromUrl("https://example.com/"))
        assertEquals(
            "Network Media",
            NetworkMediaPolicy.titleFromUrl("https://example.com/", fallbackTitle = "Network Media"),
        )
    }

    @Test
    fun external_file_fallbacks_accept_localized_titles() {
        assertEquals(
            "Shared Media",
            ExternalFilePolicy.displayTitleFromUri(
                uriString = "content://authority",
                displayName = null,
                fallbackType = MediaType.VIDEO,
                fallbackTitle = "Untitled Media",
                sharedFallbackTitle = "Shared Media",
            ),
        )
        assertEquals(
            "Untitled Media",
            ExternalFilePolicy.displayTitleFromUri(
                uriString = "file:///",
                displayName = null,
                fallbackType = MediaType.AUDIO,
                fallbackTitle = "Untitled Media",
                sharedFallbackTitle = "Shared Media",
            ),
        )
    }

    @Test
    fun m3u_title_and_file_stem_fallbacks_accept_localized_values() {
        assertEquals(
            "Untitled Media",
            M3uPlaylistPolicy.sanitizeTitle("  ", fallbackTitle = "Untitled Media"),
        )
        val m3u = M3uPlaylistPolicy.buildM3u(
            entries = listOf(M3uEntry(title = "", uri = "content://media/1")),
            fallbackTitle = "Untitled Media",
        )
        assertTrue(m3u.contains("#EXTINF:-1,Untitled Media"))
        assertEquals(
            "Playlist_19700101_0000.m3u8",
            M3uPlaylistPolicy.suggestedFileName(
                folderName = "",
                nowMs = 0L,
                timeZone = TimeZone.getTimeZone("UTC"),
                fallbackStem = "Playlist",
            ),
        )
    }

    @Test
    fun share_policies_accept_localized_fallback_title() {
        assertTrue(
            MediaFileSharePolicy.shareSubject("", "", fallbackTitle = "Untitled Media")
                .contains("Untitled Media"),
        )
        assertTrue(
            PlaybackSharePolicy.shareSubject("", "", fallbackTitle = "Untitled Media")
                .contains("Untitled Media"),
        )
        assertTrue(
            PlaybackSharePolicy.buildShareText(
                title = "",
                fileName = "",
                relativePath = "",
                positionMs = 0L,
                durationMs = 0L,
                fallbackTitle = "Untitled Media",
            ).contains("Untitled Media"),
        )
    }
}
