/*
[INPUT]: 依赖 JUnit 4；依赖主源码 domain（M3uEntry、M3uPlaylistPolicy）
[OUTPUT]: 导出 M3uPlaylistPolicyTest（M3U 文本构建、标题清洗、URI 清洗、时长转换、文件名净化与时间格式化测试）
[POS]: domain 层 M3U8 播放列表导出纯规则的单元测试。锁定输出格式、单行约束、码点截断与文件名边界。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.TimeZone

class M3uPlaylistPolicyTest {
    private val utc: TimeZone = TimeZone.getTimeZone("UTC")
    private val fixedTimestampMs: Long = 1_700_000_000_000L // 2023-11-14T22:13:20Z

    @Test
    fun empty_list_returns_header_only() {
        assertEquals("#EXTM3U\n", M3uPlaylistPolicy.buildM3u(emptyList()))
    }

    @Test
    fun single_entry_formats_extinf_and_uri_lines() {
        val output = M3uPlaylistPolicy.buildM3u(
            listOf(M3uEntry(title = "Song", uri = "content://media/1", durationMs = 125_000L)),
        )
        assertEquals(
            "#EXTM3U\n#EXTINF:125,Song\ncontent://media/1\n",
            output,
        )
    }

    @Test
    fun multiple_entries_preserve_order_and_end_with_newline() {
        val output = M3uPlaylistPolicy.buildM3u(
            listOf(
                M3uEntry("First", "file:///a.mp4", 61_000L),
                M3uEntry("Second", "file:///b.mp3", 5_000L),
                M3uEntry("Third", "content://media/3", -1L),
            ),
        )
        val expected = listOf(
            "#EXTM3U",
            "#EXTINF:61,First",
            "file:///a.mp4",
            "#EXTINF:5,Second",
            "file:///b.mp3",
            "#EXTINF:-1,Third",
            "content://media/3",
        ).joinToString(separator = "\n", postfix = "\n")
        assertEquals(expected, output)
        assertTrue(output.endsWith("\n"))
    }

    @Test
    fun title_whitespace_and_newlines_are_folded_to_single_line() {
        val output = M3uPlaylistPolicy.buildM3u(
            listOf(M3uEntry("  Line\nOne\tTwo  ", "content://media/1")),
        )
        assertEquals("#EXTM3U\n#EXTINF:-1,Line One Two\ncontent://media/1\n", output)
    }

    @Test
    fun title_commas_are_preserved() {
        val output = M3uPlaylistPolicy.buildM3u(
            listOf(M3uEntry("Hello, World, Again", "content://media/1")),
        )
        assertEquals("#EXTM3U\n#EXTINF:-1,Hello, World, Again\ncontent://media/1\n", output)
    }

    @Test
    fun blank_title_falls_back_to_default() {
        assertEquals("未命名媒体", M3uPlaylistPolicy.sanitizeTitle(""))
        assertEquals("未命名媒体", M3uPlaylistPolicy.sanitizeTitle("  \n\t "))
        val output = M3uPlaylistPolicy.buildM3u(listOf(M3uEntry("  ", "content://media/1")))
        assertEquals("#EXTM3U\n#EXTINF:-1,未命名媒体\ncontent://media/1\n", output)
    }

    @Test
    fun control_characters_in_title_become_spaces() {
        assertEquals("a b c", M3uPlaylistPolicy.sanitizeTitle("a\u0000b\u007Fc"))
    }

    @Test
    fun overlong_title_is_truncated_by_code_points_without_splitting_emoji() {
        val longTitle = "a".repeat(200)
        val truncated = M3uPlaylistPolicy.sanitizeTitle(longTitle)
        assertEquals(M3uPlaylistPolicy.MAX_TITLE_CODE_POINTS, truncated.length)

        val emojiTitle = "a".repeat(119) + "😀😀"
        val emojiTruncated = M3uPlaylistPolicy.sanitizeTitle(emojiTitle)
        assertEquals(
            M3uPlaylistPolicy.MAX_TITLE_CODE_POINTS,
            emojiTruncated.codePointCount(0, emojiTruncated.length),
        )
        assertFalse(emojiTruncated.last().isHighSurrogate())
        assertTrue(emojiTruncated.endsWith("😀"))
    }

    @Test
    fun title_truncation_trims_trailing_space() {
        val title = "a".repeat(119) + " bcd"
        assertEquals("a".repeat(119), M3uPlaylistPolicy.sanitizeTitle(title))
    }

    @Test
    fun uri_trims_surrounding_whitespace_and_newlines() {
        val output = M3uPlaylistPolicy.buildM3u(
            listOf(M3uEntry("A", "  content://media/1 \n")),
        )
        assertEquals("#EXTM3U\n#EXTINF:-1,A\ncontent://media/1\n", output)
    }

    @Test
    fun blank_or_invalid_uri_entries_are_skipped() {
        val output = M3uPlaylistPolicy.buildM3u(
            listOf(
                M3uEntry("Blank", "   "),
                M3uEntry("Broken", "content://media/\n1"),
                M3uEntry("Kept", "content://media/2"),
            ),
        )
        assertEquals("#EXTM3U\n#EXTINF:-1,Kept\ncontent://media/2\n", output)
        assertNull(M3uPlaylistPolicy.sanitizeUri(""))
        assertNull(M3uPlaylistPolicy.sanitizeUri("  \n "))
        assertNull(M3uPlaylistPolicy.sanitizeUri("content://a\rb"))
        assertNull(M3uPlaylistPolicy.sanitizeUri("content://a\u0000b"))
        assertEquals("content://media/1", M3uPlaylistPolicy.sanitizeUri(" content://media/1 "))
    }

    @Test
    fun duration_converts_flooring_milliseconds_and_unknown_to_minus_one() {
        assertEquals(-1L, M3uPlaylistPolicy.durationSeconds(-1L))
        assertEquals(-1L, M3uPlaylistPolicy.durationSeconds(-5_000L))
        assertEquals(-1L, M3uPlaylistPolicy.durationSeconds(0L))
        assertEquals(0L, M3uPlaylistPolicy.durationSeconds(999L))
        assertEquals(1L, M3uPlaylistPolicy.durationSeconds(1_999L))
        assertEquals(60L, M3uPlaylistPolicy.durationSeconds(60_000L))
        assertEquals(-1L, M3uEntry("x", "content://media/1").durationMs)
    }

    @Test
    fun build_does_not_modify_input() {
        val entries = listOf(
            M3uEntry("  A\nB ", "  content://media/1  ", 10_000L),
            M3uEntry("", "", -1L),
        )
        val snapshot = entries.toList()
        M3uPlaylistPolicy.buildM3u(entries)
        assertEquals(snapshot, entries)
    }

    @Test
    fun suggested_file_name_sanitizes_illegal_characters_and_formats_time() {
        assertEquals(
            "我的电影_20231114_2213.m3u8",
            M3uPlaylistPolicy.suggestedFileName("我的电影", fixedTimestampMs, utc),
        )
        assertEquals(
            "abcdefghij_20231114_2213.m3u8",
            M3uPlaylistPolicy.suggestedFileName("a/b\\c:d*e?f\"g<h>i|j", fixedTimestampMs, utc),
        )
        assertEquals(
            "clip name_20231114_2213.m3u8",
            M3uPlaylistPolicy.suggestedFileName("  clip\n\tname  ", fixedTimestampMs, utc),
        )
    }

    @Test
    fun suggested_file_name_respects_injected_time_zone() {
        val shanghai = TimeZone.getTimeZone("Asia/Shanghai")
        assertEquals(
            "我的电影_20231115_0613.m3u8",
            M3uPlaylistPolicy.suggestedFileName("我的电影", fixedTimestampMs, shanghai),
        )
    }

    @Test
    fun suggested_file_name_falls_back_when_folder_name_blank_or_illegal_only() {
        assertEquals(
            "播放列表_20231114_2213.m3u8",
            M3uPlaylistPolicy.suggestedFileName("", fixedTimestampMs, utc),
        )
        assertEquals(
            "播放列表_20231114_2213.m3u8",
            M3uPlaylistPolicy.suggestedFileName("   \n\t ", fixedTimestampMs, utc),
        )
        assertEquals(
            "播放列表_20231114_2213.m3u8",
            M3uPlaylistPolicy.suggestedFileName("/:*?\"<>|", fixedTimestampMs, utc),
        )
        assertEquals(
            "播放列表_20231114_2213.m3u8",
            M3uPlaylistPolicy.suggestedFileName("...", fixedTimestampMs, utc),
        )
    }

    @Test
    fun suggested_file_name_truncates_stem_to_40_code_points_safely() {
        val longName = "a".repeat(60)
        assertEquals(
            "a".repeat(40) + "_20231114_2213.m3u8",
            M3uPlaylistPolicy.suggestedFileName(longName, fixedTimestampMs, utc),
        )
        val emojiName = "a".repeat(39) + "😀😀"
        val stem = M3uPlaylistPolicy.sanitizeFileNameStem(emojiName)
        assertEquals(40, stem.codePointCount(0, stem.length))
        assertFalse(stem.last().isHighSurrogate())
        assertTrue(stem.endsWith("😀"))
    }

    @Test
    fun file_name_stem_removes_edge_dots_and_whitespace() {
        assertEquals("hidden", M3uPlaylistPolicy.sanitizeFileNameStem("  ..hidden... "))
        assertEquals("a b", M3uPlaylistPolicy.sanitizeFileNameStem("a   b"))
    }
}
