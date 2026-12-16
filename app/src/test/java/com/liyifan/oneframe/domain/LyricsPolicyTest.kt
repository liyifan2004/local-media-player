/*
[INPUT]: 依赖 JUnit 4 与主源码 domain（LyricsPolicy、LrcLine）
[OUTPUT]: 导出 LyricsPolicyTest（LRC 时间格式、多时间标签、元数据忽略、offset 正负与延后应用、空文本间奏、BOM/CRLF/空白、排序稳定性、坏行忽略与当前行/下一行查找边界测试）
[POS]: domain 层 LRC 外挂歌词纯规则单元测试。锁定 parseLrc 的标签解析与 offset 语义，并验证 currentLineIndex 二分查找与 nextLine 在各边界的行为。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LyricsPolicyTest {
    @Test
    fun parse_supports_second_precision_and_fraction_digits_by_scale() {
        val lines = LyricsPolicy.parseLrc(
            """
            [00:05]A
            [00:06.7]B
            [00:07.25]C
            [00:08.125]D
            [01:00.001]E
            """.trimIndent(),
        )
        assertEquals(
            listOf(
                LrcLine(5_000L, "A"),
                LrcLine(6_700L, "B"),
                LrcLine(7_250L, "C"),
                LrcLine(8_125L, "D"),
                LrcLine(60_001L, "E"),
            ),
            lines,
        )
    }

    @Test
    fun parse_expands_multiple_time_tags_on_one_line_in_order() {
        val lines = LyricsPolicy.parseLrc("[00:20.00][00:10.50] refrain ")
        assertEquals(
            listOf(
                LrcLine(10_500L, "refrain"),
                LrcLine(20_000L, "refrain"),
            ),
            lines,
        )
    }

    @Test
    fun parse_accepts_spaces_between_leading_tags() {
        val lines = LyricsPolicy.parseLrc("[00:01] [00:03.00] hello")
        assertEquals(
            listOf(
                LrcLine(1_000L, "hello"),
                LrcLine(3_000L, "hello"),
            ),
            lines,
        )
    }

    @Test
    fun parse_ignores_metadata_tags_and_lines_without_valid_time_tags() {
        val lines = LyricsPolicy.parseLrc(
            """
            [ti:Title]
            [ar:Artist]
            [al:Album]
            [by:Maker]
            [re:Editor]
            no time tag here
            [00:12.00]valid
            [00:99.00]invalid seconds
            [00:13.1234]too many fraction digits
            [aa:bb]not a time
            """.trimIndent(),
        )
        assertEquals(listOf(LrcLine(12_000L, "valid")), lines)
    }

    @Test
    fun parse_applies_positive_offset_after_full_parse() {
        val lines = LyricsPolicy.parseLrc(
            """
            [00:10.00]before offset line
            [00:01.00]second
            [offset:+500]
            """.trimIndent(),
        )
        assertEquals(
            listOf(
                LrcLine(500L, "second"),
                LrcLine(9_500L, "before offset line"),
            ),
            lines,
        )
    }

    @Test
    fun parse_applies_negative_offset_as_delay_and_positive_offset_clamps_to_zero() {
        val delayed = LyricsPolicy.parseLrc(
            """
            [offset:-750]
            [00:00.20]first
            [00:02.00]later
            [00:00.90]second
            """.trimIndent(),
        )
        assertEquals(
            listOf(
                LrcLine(950L, "first"),
                LrcLine(1_650L, "second"),
                LrcLine(2_750L, "later"),
            ),
            delayed,
        )
        val clamped = LyricsPolicy.parseLrc(
            """
            [offset:+5000]
            [00:00.20]early
            [00:02.00]also early
            """.trimIndent(),
        )
        assertEquals(listOf(LrcLine(0L, "early"), LrcLine(0L, "also early")), clamped)
    }

    @Test
    fun parse_keeps_timed_blank_lines_as_interludes_and_trims_text() {
        val lines = LyricsPolicy.parseLrc(
            """
            [00:01.00]   first line
            [00:03.00]
            [00:05.00]  second   line
            """.trimIndent(),
        )
        assertEquals(
            listOf(
                LrcLine(1_000L, "first line"),
                LrcLine(3_000L, ""),
                LrcLine(5_000L, "second   line"),
            ),
            lines,
        )
    }

    @Test
    fun parse_handles_bom_crlf_and_lone_cr_newlines() {
        val raw = "﻿[00:02.00]two\r\n[00:01.00]one\r[00:03.00]three"
        assertEquals(
            listOf(
                LrcLine(1_000L, "one"),
                LrcLine(2_000L, "two"),
                LrcLine(3_000L, "three"),
            ),
            LyricsPolicy.parseLrc(raw),
        )
    }

    @Test
    fun parse_sorts_stably_and_keeps_duplicate_timestamp_order() {
        val lines = LyricsPolicy.parseLrc(
            """
            [00:05.00]late
            [00:02.00]dup first
            [00:01.00]early
            [00:02.00]dup second
            [00:02.00]dup third
            """.trimIndent(),
        )
        assertEquals(
            listOf(
                LrcLine(1_000L, "early"),
                LrcLine(2_000L, "dup first"),
                LrcLine(2_000L, "dup second"),
                LrcLine(2_000L, "dup third"),
                LrcLine(5_000L, "late"),
            ),
            lines,
        )
    }

    @Test
    fun parse_handles_single_digit_minutes_and_embedded_brackets_later_in_text() {
        val lines = LyricsPolicy.parseLrc(
            """
            [0:03]single digit minute
            [00:04.00]keep [00:09.00] inside text
            """.trimIndent(),
        )
        assertEquals(
            listOf(
                LrcLine(3_000L, "single digit minute"),
                LrcLine(4_000L, "keep [00:09.00] inside text"),
            ),
            lines,
        )
    }

    @Test
    fun parse_returns_empty_for_blank_or_metadata_only_input() {
        assertEquals(emptyList<LrcLine>(), LyricsPolicy.parseLrc(""))
        assertEquals(emptyList<LrcLine>(), LyricsPolicy.parseLrc("   \n\r\n"))
        assertEquals(emptyList<LrcLine>(), LyricsPolicy.parseLrc("[ti:Title]\n[offset:+100]"))
    }

    @Test
    fun parse_ignores_malformed_offset_tags() {
        val lines = LyricsPolicy.parseLrc("[offset:abc]\n[offset:+10]\n[offset:]\n[00:01.00]x")
        assertEquals(listOf(LrcLine(990L, "x")), lines)
    }

    @Test
    fun current_line_index_handles_empty_before_first_and_boundaries() {
        val lines = listOf(
            LrcLine(1_000L, "a"),
            LrcLine(3_000L, "b"),
            LrcLine(5_000L, "c"),
        )
        assertEquals(-1, LyricsPolicy.currentLineIndex(emptyList(), 0L))
        assertEquals(-1, LyricsPolicy.currentLineIndex(lines, -1L))
        assertEquals(-1, LyricsPolicy.currentLineIndex(lines, 999L))
        assertEquals(0, LyricsPolicy.currentLineIndex(lines, 1_000L))
        assertEquals(0, LyricsPolicy.currentLineIndex(lines, 2_999L))
        assertEquals(1, LyricsPolicy.currentLineIndex(lines, 3_000L))
        assertEquals(1, LyricsPolicy.currentLineIndex(lines, 4_999L))
        assertEquals(2, LyricsPolicy.currentLineIndex(lines, 5_000L))
        assertEquals(2, LyricsPolicy.currentLineIndex(lines, 999_999L))
    }

    @Test
    fun current_line_index_returns_last_duplicate_timestamp_index() {
        val lines = listOf(
            LrcLine(0L, "first at zero"),
            LrcLine(2_000L, "dup a"),
            LrcLine(2_000L, "dup b"),
            LrcLine(4_000L, "end"),
        )
        assertEquals(0, LyricsPolicy.currentLineIndex(lines, 0L))
        assertEquals(0, LyricsPolicy.currentLineIndex(lines, 1_999L))
        assertEquals(2, LyricsPolicy.currentLineIndex(lines, 2_000L))
        assertEquals(3, LyricsPolicy.currentLineIndex(lines, 4_000L))
    }

    @Test
    fun next_line_returns_first_line_in_prelude_then_following_lines() {
        val lines = listOf(
            LrcLine(1_000L, "a"),
            LrcLine(3_000L, "b"),
        )
        assertNull(LyricsPolicy.nextLine(emptyList(), 0L))
        assertEquals(LrcLine(1_000L, "a"), LyricsPolicy.nextLine(lines, -5L))
        assertEquals(LrcLine(1_000L, "a"), LyricsPolicy.nextLine(lines, 999L))
        assertEquals(LrcLine(3_000L, "b"), LyricsPolicy.nextLine(lines, 1_000L))
        assertNull(LyricsPolicy.nextLine(lines, 3_000L))
        assertNull(LyricsPolicy.nextLine(lines, 10_000L))
    }
}
