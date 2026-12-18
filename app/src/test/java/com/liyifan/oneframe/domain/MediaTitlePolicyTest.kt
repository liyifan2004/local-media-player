/*
[INPUT]: 依赖 JUnit 4；依赖主源码 domain（MediaTitleError、MediaTitlePolicy）
[OUTPUT]: 导出 MediaTitlePolicyTest（媒体库显示标题规范化、校验、文案与 displayTitle 回退测试）
[POS]: domain 层媒体显示标题规则的单元测试。锁定空白折叠、中文与 Emoji、80 码点按码点计数、控制字符拒绝与斜杠允许、错误文案及显示标题回退。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

import com.liyifan.oneframe.testing.DomainStringsTestRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

class MediaTitlePolicyTest {
    @get:Rule
    val domainStringsRule = DomainStringsTestRule()

    @Test
    fun normalizeTitle_trims_and_collapses_whitespace() {
        assertEquals("我的 电影 收藏", MediaTitlePolicy.normalizeTitle("  我的\t电影\n\n收藏  "))
        assertEquals("A B C", MediaTitlePolicy.normalizeTitle("A\r\n B\t\tC"))
        assertEquals("", MediaTitlePolicy.normalizeTitle(""))
        assertEquals("", MediaTitlePolicy.normalizeTitle(" \t\n\r "))
    }

    @Test
    fun normalizeTitle_preserves_chinese_emoji_and_slashes() {
        val emoji = "🎬"
        assertEquals("电影 $emoji 合集", MediaTitlePolicy.normalizeTitle("  电影   $emoji\t合集 "))
        assertEquals(emoji, MediaTitlePolicy.normalizeTitle(emoji))
        assertEquals(2, MediaTitlePolicy.normalizeTitle(emoji).length)
        assertEquals("剧集/第一季\\合集", MediaTitlePolicy.normalizeTitle(" 剧集/第一季\\合集 "))
    }

    @Test
    fun validateTitle_rejects_blank_input_as_empty() {
        assertEquals(MediaTitleError.EMPTY, MediaTitlePolicy.validateTitle(""))
        assertEquals(MediaTitleError.EMPTY, MediaTitlePolicy.validateTitle(" \t\n "))
        assertEquals("标题不能为空", MediaTitlePolicy.titleErrorMessage(MediaTitleError.EMPTY))
    }

    @Test
    fun validateTitle_counts_length_by_code_points_not_utf16_units() {
        val eightyEmoji = "🎬".repeat(80)
        val eightyOneEmoji = "🎬".repeat(81)
        assertEquals(160, MediaTitlePolicy.normalizeTitle(eightyEmoji).length)
        assertNull(MediaTitlePolicy.validateTitle(eightyEmoji))
        assertEquals(MediaTitleError.TOO_LONG, MediaTitlePolicy.validateTitle(eightyOneEmoji))
        assertEquals(
            "标题不能超过 80 个字",
            MediaTitlePolicy.titleErrorMessage(MediaTitleError.TOO_LONG),
        )
    }

    @Test
    fun validateTitle_accepts_mixed_chinese_emoji_at_code_point_boundary() {
        val title = "中".repeat(40) + "🎬".repeat(40)
        assertNull(MediaTitlePolicy.validateTitle(title))
        assertEquals(
            MediaTitleError.TOO_LONG,
            MediaTitlePolicy.validateTitle(title + "a"),
        )
    }

    @Test
    fun validateTitle_folds_newlines_and_tabs_and_allows_slashes() {
        assertNull(MediaTitlePolicy.validateTitle("第一季\n第二部\t合集"))
        assertNull(MediaTitlePolicy.validateTitle("剧集/第一季\\合集"))
        assertEquals("中文 标题", MediaTitlePolicy.normalizeTitle("中文\n标题"))
    }

    @Test
    fun validateTitle_rejects_remaining_control_characters() {
        assertEquals(
            MediaTitleError.INVALID_CHARACTER,
            MediaTitlePolicy.validateTitle("bad\u0000name"),
        )
        assertEquals(
            MediaTitleError.INVALID_CHARACTER,
            MediaTitlePolicy.validateTitle("bad\u0007name"),
        )
        assertEquals(
            MediaTitleError.INVALID_CHARACTER,
            MediaTitlePolicy.validateTitle("bad\u007Fname"),
        )
        assertEquals(
            "标题不能包含控制字符",
            MediaTitlePolicy.titleErrorMessage(MediaTitleError.INVALID_CHARACTER),
        )
    }

    @Test
    fun validateTitle_treats_only_whitespace_as_empty_before_length_check() {
        assertEquals(
            MediaTitleError.EMPTY,
            MediaTitlePolicy.validateTitle("   " + " ".repeat(120)),
        )
    }

    @Test
    fun displayTitle_prefers_normalized_title() {
        assertEquals(
            "我的 电影",
            MediaTitlePolicy.displayTitle("  我的\t电影  ", "movie.mp4"),
        )
    }

    @Test
    fun displayTitle_falls_back_to_file_name_then_fallback_title() {
        assertEquals("movie.mp4", MediaTitlePolicy.displayTitle("   ", "movie.mp4"))
        assertEquals("my movie.mp4", MediaTitlePolicy.displayTitle("", "  my   movie.mp4 "))
        assertEquals(MediaTitlePolicy.FALLBACK_TITLE, MediaTitlePolicy.displayTitle("", ""))
        assertEquals("未命名媒体", MediaTitlePolicy.displayTitle(" \n ", "  \t "))
    }
}
