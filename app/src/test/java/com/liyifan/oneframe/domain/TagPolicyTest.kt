/*
[INPUT]: 依赖 JUnit 4；依赖主源码 domain（TagPolicy、TagSummary、TagNameError、TagSelection）
[OUTPUT]: 导出 TagPolicyTest（名称规范化、校验与错误文案、搜索匹配、自然序排序、三态判定与切换纯规则测试）
[POS]: domain 层媒体标签纯规则的单元测试。锁定空白折叠、按码点长度限制与 emoji 安全、非法字符拒绝、排序与多选三态切换语义。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TagPolicyTest {
    @Test
    fun normalizeName_trims_and_collapses_consecutive_whitespace() {
        assertEquals("动作 电影", TagPolicy.normalizeName("  动作 \t  电影  "))
        assertEquals("a b c", TagPolicy.normalizeName("a　　b\nc"))
        assertEquals("", TagPolicy.normalizeName("   \t\n  "))
        assertEquals("", TagPolicy.normalizeName(""))
    }

    @Test
    fun validateName_reports_empty_for_blank_input() {
        assertEquals(TagNameError.EMPTY, TagPolicy.validateName(""))
        assertEquals(TagNameError.EMPTY, TagPolicy.validateName("   "))
        assertFalse(TagPolicy.isValidName("   "))
    }

    @Test
    fun validateName_accepts_normalized_name_at_code_point_limit() {
        val exactlyLimit = "标".repeat(TagPolicy.MAX_NAME_CODE_POINTS)
        assertNull(TagPolicy.validateName(exactlyLimit))
        assertTrue(TagPolicy.isValidName("  动作 电影  "))
    }

    @Test
    fun validateName_measures_length_by_code_points_and_keeps_emoji_intact() {
        val emoji = "🎬"
        val exactlyLimit = emoji.repeat(TagPolicy.MAX_NAME_CODE_POINTS)
        assertNull(TagPolicy.validateName(exactlyLimit))

        val tooLong = emoji.repeat(TagPolicy.MAX_NAME_CODE_POINTS + 1)
        assertEquals(TagNameError.TOO_LONG, TagPolicy.validateName(tooLong))

        val paddedSpaces = "  ${"a".repeat(TagPolicy.MAX_NAME_CODE_POINTS)}  "
        assertNull(TagPolicy.validateName(paddedSpaces))
    }

    @Test
    fun validateName_rejects_control_characters_newlines_and_slashes() {
        assertEquals(TagNameError.INVALID_CHARACTER, TagPolicy.validateName("a/b"))
        assertEquals(TagNameError.INVALID_CHARACTER, TagPolicy.validateName("a\\b"))
        assertEquals(TagNameError.INVALID_CHARACTER, TagPolicy.validateName("a\nb"))
        assertEquals(TagNameError.INVALID_CHARACTER, TagPolicy.validateName("a\tb"))
        assertEquals(TagNameError.INVALID_CHARACTER, TagPolicy.validateName("a\u0001b"))
        assertFalse(TagPolicy.isValidName("A/B"))
    }

    @Test
    fun validateName_prioritizes_too_long_over_invalid_character_order() {
        val longValid = "a".repeat(TagPolicy.MAX_NAME_CODE_POINTS + 1)
        assertEquals(TagNameError.TOO_LONG, TagPolicy.validateName(longValid))
    }

    @Test
    fun nameErrorMessage_is_readable_for_each_error() {
        assertTrue(TagPolicy.nameErrorMessage(TagNameError.EMPTY).isNotBlank())
        assertTrue(TagPolicy.nameErrorMessage(TagNameError.TOO_LONG).contains("24"))
        assertTrue(TagPolicy.nameErrorMessage(TagNameError.INVALID_CHARACTER).isNotBlank())
    }

    @Test
    fun matchesQuery_treats_blank_query_as_match_and_is_case_insensitive() {
        assertTrue(TagPolicy.matchesQuery("Anime", ""))
        assertTrue(TagPolicy.matchesQuery("Anime", "   "))
        assertTrue(TagPolicy.matchesQuery("Anime", "  ani  "))
        assertTrue(TagPolicy.matchesQuery("动作 电影", "动作"))
        assertFalse(TagPolicy.matchesQuery("Anime", "music"))
    }

    @Test
    fun sortSummaries_uses_natural_order_and_id_as_tiebreaker() {
        val summaries = listOf(
            TagSummary(id = 3L, name = "Ep10", mediaCount = 0),
            TagSummary(id = 2L, name = "ep2", mediaCount = 1),
            TagSummary(id = 4L, name = "Ep2", mediaCount = 2),
            TagSummary(id = 1L, name = "动作", mediaCount = 3),
        )
        val sorted = TagPolicy.sortSummaries(summaries)
        assertEquals(listOf("ep2", "Ep2", "Ep10", "动作"), sorted.map { it.name })
        assertEquals(listOf(2L, 4L, 3L, 1L), sorted.map { it.id })
    }

    @Test
    fun tagSelectionState_returns_all_some_and_none() {
        val map = mapOf(
            1L to setOf(10L, 20L),
            2L to setOf(10L),
            3L to setOf(20L),
            4L to emptySet(),
        )
        assertEquals(TagSelection.ALL, TagPolicy.tagSelectionState(listOf(1L, 2L), map, 10L))
        assertEquals(TagSelection.SOME, TagPolicy.tagSelectionState(listOf(1L, 2L, 3L), map, 10L))
        assertEquals(TagSelection.NONE, TagPolicy.tagSelectionState(listOf(3L, 4L), map, 10L))
        assertEquals(TagSelection.NONE, TagPolicy.tagSelectionState(listOf(1L), map, 30L))
    }

    @Test
    fun tagSelectionState_handles_missing_media_entries_and_duplicates() {
        val map = mapOf(1L to setOf(10L))
        assertEquals(TagSelection.ALL, TagPolicy.tagSelectionState(listOf(1L, 1L), map, 10L))
        assertEquals(
            TagSelection.SOME,
            TagPolicy.tagSelectionState(listOf(1L, 2L), map, 10L),
        )
        assertEquals(TagSelection.NONE, TagPolicy.tagSelectionState(listOf(2L), map, 10L))
    }

    @Test
    fun tagSelectionState_returns_none_for_empty_media_selection() {
        val map = mapOf(1L to setOf(10L))
        assertEquals(TagSelection.NONE, TagPolicy.tagSelectionState(emptyList(), map, 10L))
        assertEquals(TagSelection.NONE, TagPolicy.tagSelectionState(emptySet(), emptyMap(), 10L))
    }

    @Test
    fun applyToggle_removes_only_when_all_selected_and_adds_otherwise() {
        val current = setOf(10L, 20L)
        assertEquals(setOf(20L), TagPolicy.applyToggle(TagSelection.ALL, current, 10L))
        assertEquals(setOf(10L, 20L, 30L), TagPolicy.applyToggle(TagSelection.SOME, current, 30L))
        assertEquals(setOf(10L, 20L), TagPolicy.applyToggle(TagSelection.SOME, current, 10L))
        assertEquals(setOf(30L), TagPolicy.applyToggle(TagSelection.NONE, emptySet(), 30L))
    }

    @Test
    fun applyToggle_on_all_applied_to_each_media_clears_tag_for_whole_selection() {
        val selected = listOf(1L, 2L, 3L)
        val map = mapOf(
            1L to setOf(10L),
            2L to setOf(10L),
            3L to setOf(10L),
        )
        val state = TagPolicy.tagSelectionState(selected, map, 10L)
        assertEquals(TagSelection.ALL, state)
        val after = selected.associateWith { mediaId ->
            TagPolicy.applyToggle(state, map[mediaId].orEmpty(), 10L)
        }
        assertEquals(TagSelection.NONE, TagPolicy.tagSelectionState(selected, after, 10L))
    }
}
