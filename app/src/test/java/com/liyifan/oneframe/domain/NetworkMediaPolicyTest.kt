/*
[INPUT]: 依赖 JUnit 4；依赖主源码 domain（NetworkMediaPolicy、NetworkUrlError、MediaType）
[OUTPUT]: 导出 NetworkMediaPolicyTest（HTTPS 直链校验、标题提取与媒体类型推断测试）
[POS]: domain 层网络媒体直链纯规则的单元测试。锁定空串、超长、格式错误、http 明文、非 https 协议、缺主机、合法 URL、标题解码清洗与音频扩展名判断。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

import com.liyifan.oneframe.testing.DomainStringsTestRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class NetworkMediaPolicyTest {
    @get:Rule
    val domainStringsRule = DomainStringsTestRule()

    @Test
    fun validate_rejects_empty_and_blank_as_empty() {
        assertEquals(NetworkUrlError.EMPTY, NetworkMediaPolicy.validateNetworkUrl(""))
        assertEquals(NetworkUrlError.EMPTY, NetworkMediaPolicy.validateNetworkUrl("   \t\n "))
    }

    @Test
    fun validate_accepts_https_urls_with_queries_fragments_ports_and_chinese_paths() {
        assertNull(NetworkMediaPolicy.validateNetworkUrl("https://example.com/video.mp4"))
        assertNull(NetworkMediaPolicy.validateNetworkUrl("  https://example.com/a/b/c.m3u8?token=abc&x=1#part  "))
        assertNull(NetworkMediaPolicy.validateNetworkUrl("https://example.com:8443/live/stream.mpd"))
        assertNull(
            NetworkMediaPolicy.validateNetworkUrl(
                "https://example.com/%E8%A7%86%E9%A2%91.mp4",
            ),
        )
        assertNull(NetworkMediaPolicy.validateNetworkUrl("https://example.com/中文视频.mp4"))
        assertNull(NetworkMediaPolicy.validateNetworkUrl("https://[::1]:8443/a.mp4"))
        assertNull(NetworkMediaPolicy.validateNetworkUrl("HTTPS://EXAMPLE.COM/A.MP4"))
    }

    @Test
    fun validate_rejects_http_plaintext_with_insecure_scheme() {
        assertEquals(
            NetworkUrlError.INSECURE_SCHEME,
            NetworkMediaPolicy.validateNetworkUrl("http://example.com/video.mp4"),
        )
        assertEquals(
            NetworkUrlError.INSECURE_SCHEME,
            NetworkMediaPolicy.validateNetworkUrl("HTTP://example.com/video.mp4"),
        )
    }

    @Test
    fun validate_rejects_other_schemes_as_unsupported() {
        assertEquals(
            NetworkUrlError.UNSUPPORTED_SCHEME,
            NetworkMediaPolicy.validateNetworkUrl("ftp://example.com/video.mp4"),
        )
        assertEquals(
            NetworkUrlError.UNSUPPORTED_SCHEME,
            NetworkMediaPolicy.validateNetworkUrl("file:///sdcard/video.mp4"),
        )
        assertEquals(
            NetworkUrlError.UNSUPPORTED_SCHEME,
            NetworkMediaPolicy.validateNetworkUrl("rtsp://example.com/live"),
        )
    }

    @Test
    fun validate_rejects_malformed_urls_as_invalid_format() {
        assertEquals(
            NetworkUrlError.INVALID_FORMAT,
            NetworkMediaPolicy.validateNetworkUrl("example.com/video.mp4"),
        )
        assertEquals(
            NetworkUrlError.INVALID_FORMAT,
            NetworkMediaPolicy.validateNetworkUrl("https://example.com/a b.mp4"),
        )
        assertEquals(
            NetworkUrlError.INVALID_FORMAT,
            NetworkMediaPolicy.validateNetworkUrl("https://example.com/a\tb.mp4"),
        )
        assertEquals(
            NetworkUrlError.INVALID_FORMAT,
            NetworkMediaPolicy.validateNetworkUrl("https://example.com/%ZZ"),
        )
        assertEquals(
            NetworkUrlError.INVALID_FORMAT,
            NetworkMediaPolicy.validateNetworkUrl("https://example.com:99999/a.mp4"),
        )
        assertEquals(
            NetworkUrlError.INVALID_FORMAT,
            NetworkMediaPolicy.validateNetworkUrl("https://example.com:abc/a.mp4"),
        )
    }

    @Test
    fun validate_rejects_missing_host() {
        assertEquals(
            NetworkUrlError.MISSING_HOST,
            NetworkMediaPolicy.validateNetworkUrl("https:///video.mp4"),
        )
        assertEquals(
            NetworkUrlError.MISSING_HOST,
            NetworkMediaPolicy.validateNetworkUrl("https://"),
        )
        assertEquals(
            NetworkUrlError.MISSING_HOST,
            NetworkMediaPolicy.validateNetworkUrl("https://?x=1"),
        )
        assertEquals(
            NetworkUrlError.MISSING_HOST,
            NetworkMediaPolicy.validateNetworkUrl("https://:8443/video.mp4"),
        )
    }

    @Test
    fun validate_enforces_max_url_length_inclusive() {
        val prefix = "https://example.com/"
        val maxValid = prefix + "a".repeat(NetworkMediaPolicy.MAX_URL_LENGTH - prefix.length)
        assertEquals(NetworkMediaPolicy.MAX_URL_LENGTH, maxValid.length)
        assertNull(NetworkMediaPolicy.validateNetworkUrl(maxValid))
        assertEquals(
            NetworkUrlError.TOO_LONG,
            NetworkMediaPolicy.validateNetworkUrl(maxValid + "a"),
        )
    }

    @Test
    fun error_message_returns_readable_chinese_for_every_error() {
        for (error in NetworkUrlError.entries) {
            val message = NetworkMediaPolicy.errorMessage(error)
            assertTrue("缺少错误文案：$error", message.isNotBlank())
        }
    }

    @Test
    fun title_from_url_uses_decoded_last_segment() {
        assertEquals(
            "视频.mp4",
            NetworkMediaPolicy.titleFromUrl("https://example.com/path/%E8%A7%86%E9%A2%91.mp4"),
        )
        assertEquals(
            "movie.mp4",
            NetworkMediaPolicy.titleFromUrl("https://example.com/movie.mp4?token=1#t=10"),
        )
        assertEquals(
            "中文 标题.mp4",
            NetworkMediaPolicy.titleFromUrl("https://example.com/中文%20标题.mp4"),
        )
        assertEquals(
            "track",
            NetworkMediaPolicy.titleFromUrl("https://example.com/a/b/track"),
        )
    }

    @Test
    fun title_from_url_falls_back_when_empty_or_trailing_slash() {
        assertEquals(
            NetworkMediaPolicy.FALLBACK_TITLE,
            NetworkMediaPolicy.titleFromUrl(""),
        )
        assertEquals(
            NetworkMediaPolicy.FALLBACK_TITLE,
            NetworkMediaPolicy.titleFromUrl("https://example.com/"),
        )
        assertEquals(
            NetworkMediaPolicy.FALLBACK_TITLE,
            NetworkMediaPolicy.titleFromUrl("https://example.com/a/b/?x=1"),
        )
        assertEquals(
            NetworkMediaPolicy.FALLBACK_TITLE,
            NetworkMediaPolicy.titleFromUrl("https://example.com"),
        )
    }

    @Test
    fun title_from_url_cleans_control_characters_and_truncates_by_code_points() {
        val cleaned = NetworkMediaPolicy.titleFromUrl("https://example.com/a%0Ab%00c.mp4")
        assertEquals("a b c.mp4", cleaned)

        val longEmoji = "🎬".repeat(100)
        val title = NetworkMediaPolicy.titleFromUrl("https://example.com/$longEmoji.mp4")
        assertEquals(NetworkMediaPolicy.MAX_TITLE_CODE_POINTS, title.codePointCount(0, title.length))
        assertEquals("🎬".repeat(NetworkMediaPolicy.MAX_TITLE_CODE_POINTS), title)
    }

    @Test
    fun media_type_detects_audio_extensions_ignoring_case_and_query() {
        val audioUrls = listOf(
            "https://example.com/a.mp3",
            "https://example.com/a.M4A?token=1",
            "https://example.com/a.aac",
            "https://example.com/path/a.FLAC#frag",
            "https://example.com/a.ogg",
            "https://example.com/a.opus",
            "https://example.com/a.wav",
            "https://example.com/a.wma",
            "https://example.com/a.amr",
        )
        for (url in audioUrls) {
            assertEquals(url, MediaType.AUDIO, NetworkMediaPolicy.mediaTypeFromUrl(url))
        }
    }

    @Test
    fun media_type_defaults_to_video_for_video_unknown_and_missing_extensions() {
        val videoUrls = listOf(
            "https://example.com/a.mp4",
            "https://example.com/a.MKV?x=.mp3",
            "https://example.com/a.webm",
            "https://example.com/a.mov",
            "https://example.com/a.avi",
            "https://example.com/a.ts",
            "https://example.com/live/index.m3u8",
            "https://example.com/live/manifest.mpd",
            "https://example.com/stream",
            "https://example.com/?file=a.mp3",
        )
        for (url in videoUrls) {
            assertEquals(url, MediaType.VIDEO, NetworkMediaPolicy.mediaTypeFromUrl(url))
        }
    }
}
