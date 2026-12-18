/*
[INPUT]: 依赖 JUnit 4；依赖主源码 domain（ExternalFilePolicy、MediaType）
[OUTPUT]: 导出 ExternalFilePolicyTest（外部 URI 校验、多文件全部筛选与首项选择、selectIncomingUris 上限截断与丢弃计数、标题提取与截断、MIME 媒体类型推断测试）
[POS]: domain 层系统「打开方式」与分享音视频纯规则的单元测试。锁定 content/file 协议白名单、file:// 共享存储根路径校验与穿越拒绝、displayName 与路径末段清洗、回退标题与 80 码点截断、MIME 与扩展名回退。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

import com.liyifan.oneframe.testing.DomainStringsTestRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class ExternalFilePolicyTest {
    @get:Rule
    val domainStringsRule = DomainStringsTestRule()

    @Test
    fun isSupportedIncomingUri_accepts_content_and_file_uris() {
        assertTrue(ExternalFilePolicy.isSupportedIncomingUri("content://media/external/video/media/42"))
        assertTrue(
            ExternalFilePolicy.isSupportedIncomingUri(
                "content://com.example.provider/files/video%20one.mp4",
            ),
        )
        assertTrue(
            ExternalFilePolicy.isSupportedIncomingUri(
                "file:///storage/emulated/0/Movies/My%20Clip.mp4",
            ),
        )
        assertTrue(ExternalFilePolicy.isSupportedIncomingUri("CONTENT://media/external/audio/media/1"))
        assertTrue(ExternalFilePolicy.isSupportedIncomingUri("  file:///sdcard/song.mp3  "))
    }

    @Test
    fun isSupportedIncomingUri_rejects_null_empty_and_other_schemes() {
        assertFalse(ExternalFilePolicy.isSupportedIncomingUri(null))
        assertFalse(ExternalFilePolicy.isSupportedIncomingUri(""))
        assertFalse(ExternalFilePolicy.isSupportedIncomingUri("   \t\n "))
        assertFalse(ExternalFilePolicy.isSupportedIncomingUri("https://example.com/video.mp4"))
        assertFalse(ExternalFilePolicy.isSupportedIncomingUri("http://example.com/audio.mp3"))
        assertFalse(ExternalFilePolicy.isSupportedIncomingUri("javascript:alert(1)"))
        assertFalse(ExternalFilePolicy.isSupportedIncomingUri("rtsp://example.com/live"))
        assertFalse(ExternalFilePolicy.isSupportedIncomingUri("/sdcard/video.mp4"))
    }

    @Test
    fun isSupportedIncomingUri_rejects_malformed_content_and_file_uris() {
        assertFalse(ExternalFilePolicy.isSupportedIncomingUri("content://"))
        assertFalse(ExternalFilePolicy.isSupportedIncomingUri("content:///sdcard/video.mp4"))
        assertFalse(ExternalFilePolicy.isSupportedIncomingUri("content://bad authority/video.mp4"))
        assertFalse(ExternalFilePolicy.isSupportedIncomingUri("file://"))
        assertFalse(ExternalFilePolicy.isSupportedIncomingUri("file:///"))
        assertFalse(ExternalFilePolicy.isSupportedIncomingUri("content://media/a\u0000b.mp4"))
        assertFalse(ExternalFilePolicy.isSupportedIncomingUri("file:///sdcard/a\nb.mp4"))
    }

    @Test
    fun isSupportedIncomingUri_rejects_unsafe_or_traversal_file_uris() {
        listOf(
            "file:///data/data/com.liyifan.oneframe/files/secret.mp4",
            "file:///data/user/0/com.liyifan.oneframe/databases/a.mp3",
            "file:///etc/passwd",
            "file:///proc/self/maps",
            "file:///system/etc/hosts",
            "file:///sdcard/../data/data/com.liyifan.oneframe/files/a.mp4",
            "file:///storage/emulated/0/%2e%2e/%2e%2e/data/data/a.mp4",
            "file:///storage/emulated/0/Movies/./a.mp4",
            "file://evil.example/sdcard/a.mp4",
            "file://localhost/sdcard/a.mp4",
            "file:///sdcard/song.mp3?token=1",
            "file:///sdcard/song.mp3#frag",
            "file:///sdcard/",
            "file:///storage/",
            "file:///storage/emulated/0/..",
        ).forEach { uri ->
            assertFalse("不安全的 file:// 必须被拒绝: $uri", ExternalFilePolicy.isSupportedIncomingUri(uri))
        }
        assertTrue(
            ExternalFilePolicy.isSupportedIncomingUri("file:///storage/1234-5678/Movies/song.mp3"),
        )
        assertTrue(
            ExternalFilePolicy.isSupportedIncomingUri("file:///mnt/sdcard/Movies/a.mp4"),
        )
    }

    @Test
    fun isSupportedIncomingUri_rejects_overlong_uri() {
        val overlong = "file:///" + "a".repeat(ExternalFilePolicy.MAX_URI_LENGTH)
        assertFalse(ExternalFilePolicy.isSupportedIncomingUri(overlong))
    }

    @Test
    fun firstSupportedIncomingUri_picks_first_valid_candidate() {
        assertNull(ExternalFilePolicy.firstSupportedIncomingUri(emptyList()))
        assertNull(
            ExternalFilePolicy.firstSupportedIncomingUri(
                listOf(null, "https://example.com/a.mp4", "content://"),
            ),
        )
        assertEquals(
            "content://media/external/video/media/7",
            ExternalFilePolicy.firstSupportedIncomingUri(
                listOf(
                    null,
                    "https://example.com/a.mp4",
                    "  content://media/external/video/media/7  ",
                    "file:///sdcard/second.mp4",
                ),
            ),
        )
        assertEquals(
            "file:///sdcard/song.mp3",
            ExternalFilePolicy.firstSupportedIncomingUri(
                listOf("javascript:void(0)", "file:///sdcard/song.mp3"),
            ),
        )
    }

    @Test
    fun supportedIncomingUris_keeps_order_filters_invalid_and_deduplicates() {
        assertEquals(
            emptyList<String>(),
            ExternalFilePolicy.supportedIncomingUris(emptyList()),
        )
        assertEquals(
            emptyList<String>(),
            ExternalFilePolicy.supportedIncomingUris(
                listOf(null, "  ", "https://example.com/a.mp4", "content://"),
            ),
        )
        assertEquals(
            listOf(
                "content://media/external/video/media/1",
                "file:///sdcard/song.mp3",
                "content://media/external/video/media/2",
            ),
            ExternalFilePolicy.supportedIncomingUris(
                listOf(
                    "  content://media/external/video/media/1  ",
                    "https://example.com/ignored.mp4",
                    null,
                    "file:///sdcard/song.mp3",
                    "  content://media/external/video/media/1 ",
                    "content://media/external/video/media/2",
                ),
            ),
        )
    }

    @Test
    fun displayTitleFromUri_prefers_cleaned_display_name() {
        assertEquals(
            "My Movie",
            ExternalFilePolicy.displayTitleFromUri(
                uriString = "content://media/external/video/media/42",
                displayName = "  My\t Movie\n.mp4 ",
                fallbackType = MediaType.VIDEO,
            ),
        )
        assertEquals(
            "第1集 开场",
            ExternalFilePolicy.displayTitleFromUri(
                uriString = "content://media/external/video/media/1",
                displayName = "第1集\u0007 开场.mkv",
                fallbackType = MediaType.VIDEO,
            ),
        )
        assertEquals(
            "clip.master.v2",
            ExternalFilePolicy.displayTitleFromUri(
                uriString = "file:///sdcard/ignored.mp4",
                displayName = "clip.master.v2.mp4",
                fallbackType = MediaType.VIDEO,
            ),
        )
    }

    @Test
    fun displayTitleFromUri_falls_back_to_decoded_last_path_segment() {
        assertEquals(
            "视频 clip",
            ExternalFilePolicy.displayTitleFromUri(
                uriString = "file:///storage/emulated/0/%E8%A7%86%E9%A2%91%20clip.mp4",
                displayName = "  ",
                fallbackType = MediaType.VIDEO,
            ),
        )
        assertEquals(
            "My Song",
            ExternalFilePolicy.displayTitleFromUri(
                uriString = "content://media/external/audio/media/My%20Song.flac",
                displayName = null,
                fallbackType = MediaType.AUDIO,
            ),
        )
        assertEquals(
            "a b",
            ExternalFilePolicy.displayTitleFromUri(
                uriString = "file:///sdcard/a b.mp3",
                displayName = null,
                fallbackType = MediaType.AUDIO,
            ),
        )
        assertEquals(
            "42",
            ExternalFilePolicy.displayTitleFromUri(
                uriString = "content://media/external/video/media/42",
                displayName = " .mp4 ",
                fallbackType = MediaType.VIDEO,
            ),
        )
    }

    @Test
    fun displayTitleFromUri_uses_scheme_aware_fallback_when_no_name_available() {
        assertEquals(
            "共享媒体",
            ExternalFilePolicy.displayTitleFromUri(
                uriString = "content://authority",
                displayName = null,
                fallbackType = MediaType.VIDEO,
            ),
        )
        assertEquals(
            "共享媒体",
            ExternalFilePolicy.displayTitleFromUri(
                uriString = "content://authority",
                displayName = "   ",
                fallbackType = MediaType.AUDIO,
            ),
        )
        assertEquals(
            "未命名媒体",
            ExternalFilePolicy.displayTitleFromUri(
                uriString = "file:///",
                displayName = null,
                fallbackType = MediaType.VIDEO,
            ),
        )
        assertEquals(
            "未命名媒体",
            ExternalFilePolicy.displayTitleFromUri(
                uriString = "file:///",
                displayName = ".mp4",
                fallbackType = MediaType.AUDIO,
            ),
        )
    }

    @Test
    fun displayTitleFromUri_truncates_to_80_code_points_without_splitting_emoji() {
        val longName = "😀".repeat(100) + ".mp4"
        val title = ExternalFilePolicy.displayTitleFromUri(
            uriString = "content://media/external/video/media/1",
            displayName = longName,
            fallbackType = MediaType.VIDEO,
        )
        assertEquals(ExternalFilePolicy.MAX_TITLE_CODE_POINTS, title.codePointCount(0, title.length))
        assertEquals("😀".repeat(80), title)
    }

    @Test
    fun mediaTypeFromMime_uses_audio_and_video_prefixes() {
        assertEquals(MediaType.AUDIO, ExternalFilePolicy.mediaTypeFromMime("audio/mpeg", null, "content://x/1"))
        assertEquals(MediaType.AUDIO, ExternalFilePolicy.mediaTypeFromMime("Audio/MP3", null, "content://x/1"))
        assertEquals(MediaType.AUDIO, ExternalFilePolicy.mediaTypeFromMime("audio/*", null, "content://x/1"))
        assertEquals(MediaType.VIDEO, ExternalFilePolicy.mediaTypeFromMime("video/mp4", null, "content://x/1"))
        assertEquals(
            MediaType.VIDEO,
            ExternalFilePolicy.mediaTypeFromMime("VIDEO/MP4; codecs=avc1", null, "content://x/1"),
        )
    }

    @Test
    fun mediaTypeFromMime_treats_application_media_types_as_video() {
        assertEquals(
            MediaType.VIDEO,
            ExternalFilePolicy.mediaTypeFromMime("application/x-matroska", null, "content://x/1"),
        )
        assertEquals(
            MediaType.VIDEO,
            ExternalFilePolicy.mediaTypeFromMime("application/x-mpegURL", null, "content://x/1"),
        )
        assertEquals(
            MediaType.VIDEO,
            ExternalFilePolicy.mediaTypeFromMime(
                "application/vnd.apple.mpegurl",
                null,
                "content://x/1",
            ),
        )
    }

    @Test
    fun mediaTypeFromMime_falls_back_to_extension_for_missing_or_generic_mime() {
        assertEquals(
            MediaType.AUDIO,
            ExternalFilePolicy.mediaTypeFromMime(null, null, "file:///sdcard/song.mp3"),
        )
        assertEquals(
            MediaType.AUDIO,
            ExternalFilePolicy.mediaTypeFromMime(
                "",
                "song.mp3",
                "content://media/external/audio/media/1",
            ),
        )
        assertEquals(
            MediaType.AUDIO,
            ExternalFilePolicy.mediaTypeFromMime(
                "application/octet-stream",
                "song.flac",
                "content://media/external/audio/media/1",
            ),
        )
        assertEquals(
            MediaType.AUDIO,
            ExternalFilePolicy.mediaTypeFromMime(
                "application/octet-stream",
                null,
                "content://media/external/audio/media/song.opus",
            ),
        )
        assertEquals(
            MediaType.VIDEO,
            ExternalFilePolicy.mediaTypeFromMime(
                null,
                "clip.mp4",
                "content://media/external/video/media/1",
            ),
        )
        assertEquals(
            MediaType.VIDEO,
            ExternalFilePolicy.mediaTypeFromMime("application/octet-stream", null, "content://media/1"),
        )
    }

    @Test
    fun selectIncomingUris_truncates_to_limit_and_reports_dropped_count() {
        val candidates = listOf(
            "content://media/external/video/media/1",
            "https://example.com/ignored.mp4",
            "content://media/external/video/media/2",
            "content://media/external/video/media/3",
        )
        val limited = ExternalFilePolicy.selectIncomingUris(candidates, maxItems = 2)
        assertEquals(
            listOf(
                "content://media/external/video/media/1",
                "content://media/external/video/media/2",
            ),
            limited.uris,
        )
        assertEquals(1, limited.droppedCount)

        val unlimited = ExternalFilePolicy.selectIncomingUris(candidates, maxItems = 10)
        assertEquals(3, unlimited.uris.size)
        assertEquals(0, unlimited.droppedCount)

        val none = ExternalFilePolicy.selectIncomingUris(candidates, maxItems = 0)
        assertTrue(none.uris.isEmpty())
        assertEquals(3, none.droppedCount)
    }
}
