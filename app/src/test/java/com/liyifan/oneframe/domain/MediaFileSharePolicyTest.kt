/*
[INPUT]: 依赖 JUnit 4；依赖主源码 domain.MediaFileSharePolicy 与 domain.MediaType
[OUTPUT]: 导出 MediaFileSharePolicyTest（MIME 解析与分享主题测试：有效/规范化/通用 MIME 与空值回退视频与音频、标题回退文件名与未命名、空白折叠、超长按码点截断、emoji 不切坏、常量）
[POS]: domain 层媒体文件分享纯规则的单元测试。锁定 MIME 回退与主题文案边界。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

import org.junit.Rule
import com.liyifan.oneframe.testing.DomainStringsTestRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class MediaFileSharePolicyTest {
    @get:Rule
    val domainStringsRule = DomainStringsTestRule()

    @Test
    fun detected_mime_type_is_used_after_trim() {
        assertEquals(
            "video/mp4",
            MediaFileSharePolicy.resolveMimeType("video/mp4", MediaType.VIDEO),
        )
        assertEquals(
            "audio/flac",
            MediaFileSharePolicy.resolveMimeType("  audio/flac  ", MediaType.AUDIO),
        )
        assertEquals(
            "video/mp4",
            MediaFileSharePolicy.resolveMimeType("Video/MP4; charset=binary", MediaType.VIDEO),
        )
    }

    @Test
    fun generic_mime_types_fall_back_by_media_type() {
        assertEquals(
            "video/*",
            MediaFileSharePolicy.resolveMimeType("application/octet-stream", MediaType.VIDEO),
        )
        assertEquals(
            "audio/*",
            MediaFileSharePolicy.resolveMimeType("APPLICATION/OCTET-STREAM", MediaType.AUDIO),
        )
        assertEquals(
            "video/*",
            MediaFileSharePolicy.resolveMimeType("*/*", MediaType.VIDEO),
        )
        assertEquals(
            "audio/*",
            MediaFileSharePolicy.resolveMimeType("*/*", MediaType.AUDIO),
        )
    }

    @Test
    fun null_or_blank_detected_mime_falls_back_by_media_type() {
        assertEquals(
            "video/*",
            MediaFileSharePolicy.resolveMimeType(null, MediaType.VIDEO),
        )
        assertEquals(
            "video/*",
            MediaFileSharePolicy.resolveMimeType("", MediaType.VIDEO),
        )
        assertEquals(
            "video/*",
            MediaFileSharePolicy.resolveMimeType("   \n\t ", MediaType.VIDEO),
        )
        assertEquals(
            "audio/*",
            MediaFileSharePolicy.resolveMimeType(null, MediaType.AUDIO),
        )
        assertEquals(
            "audio/*",
            MediaFileSharePolicy.resolveMimeType("  ", MediaType.AUDIO),
        )
    }

    @Test
    fun share_subject_uses_title_or_file_name_fallback() {
        assertEquals(
            "分享《标题》",
            MediaFileSharePolicy.shareSubject("标题", "file.mp4"),
        )
        assertEquals(
            "分享《file.mp4》",
            MediaFileSharePolicy.shareSubject("   ", "file.mp4"),
        )
    }

    @Test
    fun blank_title_and_file_name_falls_back_to_default_title() {
        assertEquals(
            "分享《未命名媒体》",
            MediaFileSharePolicy.shareSubject(" \n\t ", "   "),
        )
        assertEquals(
            "分享《未命名媒体》",
            MediaFileSharePolicy.shareSubject("", ""),
        )
    }

    @Test
    fun whitespace_and_newlines_are_collapsed_in_title_and_fallback() {
        assertEquals(
            "分享《第一行 第二行 第三段》",
            MediaFileSharePolicy.shareSubject("  第一行\n第二行   第三段\t", "fallback.mp4"),
        )
        assertEquals(
            "分享《文件 名.mp4》",
            MediaFileSharePolicy.shareSubject(" ", " 文件 \n 名.mp4 "),
        )
    }

    @Test
    fun overlong_title_is_truncated_by_code_points_with_ellipsis() {
        val longTitle = "标".repeat(120)
        val subject = MediaFileSharePolicy.shareSubject(longTitle, "fallback.mp4")
        val expected = "分享《${"标".repeat(MediaFileSharePolicy.MAX_TITLE_CODE_POINTS)}…》"
        assertEquals(expected, subject)
    }

    @Test
    fun overlong_file_name_fallback_is_truncated_by_code_points() {
        val longFileName = "a".repeat(MediaFileSharePolicy.MAX_TITLE_CODE_POINTS + 10)
        val subject = MediaFileSharePolicy.shareSubject("", longFileName)
        val expected = "分享《${"a".repeat(MediaFileSharePolicy.MAX_TITLE_CODE_POINTS)}…》"
        assertEquals(expected, subject)
    }

    @Test
    fun emoji_title_is_not_split_at_surrogate_boundary() {
        val emojiTitle = "😀".repeat(100)
        val subject = MediaFileSharePolicy.shareSubject(emojiTitle, "fallback.mp4")
        val kept = "😀".repeat(MediaFileSharePolicy.MAX_TITLE_CODE_POINTS)
        assertEquals("分享《$kept…》", subject)
        assertFalse(hasUnpairedSurrogate(subject))
    }

    @Test
    fun policy_constants_are_stable() {
        assertEquals("video/*", MediaFileSharePolicy.VIDEO_FALLBACK_MIME)
        assertEquals("audio/*", MediaFileSharePolicy.AUDIO_FALLBACK_MIME)
        assertEquals("分享媒体文件", MediaFileSharePolicy.SHARE_CHOOSER_TITLE)
        assertEquals("用其他应用打开", MediaFileSharePolicy.OPEN_CHOOSER_TITLE)
        assertEquals("未命名媒体", MediaFileSharePolicy.FALLBACK_TITLE)
        assertEquals(80, MediaFileSharePolicy.MAX_TITLE_CODE_POINTS)
    }

    private fun hasUnpairedSurrogate(text: String): Boolean {
        var index = 0
        while (index < text.length) {
            val character = text[index]
            if (character.isHighSurrogate()) {
                if (index + 1 >= text.length || !text[index + 1].isLowSurrogate()) return true
                index += 2
            } else if (character.isLowSurrogate()) {
                return true
            } else {
                index++
            }
        }
        return false
    }
}
