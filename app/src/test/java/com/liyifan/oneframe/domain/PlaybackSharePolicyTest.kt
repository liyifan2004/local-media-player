/*
[INPUT]: 依赖 JUnit 4；依赖主源码 domain.PlaybackSharePolicy
[OUTPUT]: 导出 PlaybackSharePolicyTest（分享正文与主题测试：正常格式、标题空回退文件名、时长未知/零/负、小时级、相对路径空与有、空白折叠、超长按码点截断、emoji 不切坏）
[POS]: domain 层播放时间点分享纯规则的单元测试。锁定分享文案格式与边界回退。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

import org.junit.Rule
import com.liyifan.oneframe.testing.DomainStringsTestRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaybackSharePolicyTest {
    @get:Rule
    val domainStringsRule = DomainStringsTestRule()

    @Test
    fun normal_share_text_contains_title_progress_and_location() {
        val text = PlaybackSharePolicy.buildShareText(
            title = "星际穿越",
            fileName = "Interstellar.mkv",
            relativePath = "电影/科幻/Interstellar.mkv",
            positionMs = 754_000L,
            durationMs = 2_700_000L,
        )
        assertEquals(
            "我正在用一格播放《星际穿越》\n进度 12:34 / 45:00\n位置 电影/科幻/Interstellar.mkv",
            text,
        )
    }

    @Test
    fun blank_title_falls_back_to_file_name() {
        val text = PlaybackSharePolicy.buildShareText(
            title = "   ",
            fileName = "episode01.mp4",
            relativePath = "",
            positionMs = 0L,
            durationMs = 120_000L,
        )
        assertEquals(
            "我正在用一格播放《episode01.mp4》\n进度 0:00 / 2:00",
            text,
        )
        assertEquals(
            "分享《episode01.mp4》播放时间点",
            PlaybackSharePolicy.shareSubject("", "episode01.mp4"),
        )
    }

    @Test
    fun blank_title_and_file_name_falls_back_to_default_title() {
        assertEquals(
            "分享《未命名媒体》播放时间点",
            PlaybackSharePolicy.shareSubject("  ", " \n "),
        )
    }

    @Test
    fun zero_negative_and_unknown_duration_show_unknown_label() {
        val zero = PlaybackSharePolicy.buildShareText(
            title = "A",
            fileName = "a.mp3",
            relativePath = "",
            positionMs = 30_000L,
            durationMs = 0L,
        )
        assertEquals("我正在用一格播放《A》\n进度 0:30 / 时长未知", zero)

        val negative = PlaybackSharePolicy.buildShareText(
            title = "A",
            fileName = "a.mp3",
            relativePath = "",
            positionMs = -5_000L,
            durationMs = -1L,
        )
        assertEquals("我正在用一格播放《A》\n进度 0:00 / 时长未知", negative)
    }

    @Test
    fun hour_level_positions_and_durations_use_h_mm_ss() {
        val text = PlaybackSharePolicy.buildShareText(
            title = "长片",
            fileName = "long.mkv",
            relativePath = "电影/long.mkv",
            positionMs = 3_723_000L,
            durationMs = 7_384_000L,
        )
        assertEquals(
            "我正在用一格播放《长片》\n进度 1:02:03 / 2:03:04\n位置 电影/long.mkv",
            text,
        )
    }

    @Test
    fun blank_relative_path_omits_location_line() {
        val text = PlaybackSharePolicy.buildShareText(
            title = "歌",
            fileName = "song.flac",
            relativePath = "   ",
            positionMs = 5_000L,
            durationMs = 65_000L,
        )
        assertEquals("我正在用一格播放《歌》\n进度 0:05 / 1:05", text)
        assertTrue(!text.contains("位置"))
    }

    @Test
    fun whitespace_and_newlines_are_collapsed_in_title_and_path() {
        val text = PlaybackSharePolicy.buildShareText(
            title = "  第一行\n第二行   第三段\t",
            fileName = "x.mp4",
            relativePath = " 剧集 /\n 第1季 / a b.mp4 ",
            positionMs = 1_000L,
            durationMs = 2_000L,
        )
        assertEquals(
            "我正在用一格播放《第一行 第二行 第三段》\n进度 0:01 / 0:02\n位置 剧集 / 第1季 / a b.mp4",
            text,
        )
    }

    @Test
    fun overlong_title_is_truncated_by_code_points_with_ellipsis() {
        val longTitle = "标".repeat(120)
        val subject = PlaybackSharePolicy.shareSubject(longTitle, "fallback.mp4")
        val expected = "分享《${"标".repeat(PlaybackSharePolicy.MAX_TITLE_CODE_POINTS)}…》播放时间点"
        assertEquals(expected, subject)
    }

    @Test
    fun emoji_title_is_not_split_at_surrogate_boundary() {
        val emojiTitle = "😀".repeat(100)
        val subject = PlaybackSharePolicy.shareSubject(emojiTitle, "fallback.mp4")
        val kept = "😀".repeat(PlaybackSharePolicy.MAX_TITLE_CODE_POINTS)
        assertEquals("分享《$kept…》播放时间点", subject)
        // 截断后不得残留孤立代理项（合法 Unicode）
        assertFalse(hasUnpairedSurrogate(subject))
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

    @Test
    fun share_subject_uses_title_or_fallback() {
        assertEquals("分享《标题》播放时间点", PlaybackSharePolicy.shareSubject("标题", "file.mp4"))
        assertEquals("分享《file.mp4》播放时间点", PlaybackSharePolicy.shareSubject("  ", "file.mp4"))
    }
}
