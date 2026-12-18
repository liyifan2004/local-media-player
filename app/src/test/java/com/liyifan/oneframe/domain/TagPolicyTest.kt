/*
[INPUT]: 依赖 JUnit 4；依赖主源码 domain（TagPolicy、TagSummary、TagNameError、TagSelection、TagMergeError、TagMergeStats）
[OUTPUT]: 导出 TagPolicyTest（名称规范化、校验与错误文案、合并校验与文案、合并目标候选、搜索匹配与摘要过滤、自然序排序、三态判定与切换纯规则测试）
[POS]: domain 层媒体标签纯规则的单元测试。锁定空白折叠、按码点长度限制与 emoji 安全、非法字符拒绝、合并参数校验与目标过滤、排序与多选三态切换语义。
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

class TagPolicyTest {
    @get:Rule
    val domainStringsRule = DomainStringsTestRule()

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
    fun validateMerge_rejects_same_source_and_target() {
        val tags = listOf(
            TagSummary(id = 1L, name = "动作", mediaCount = 2),
            TagSummary(id = 2L, name = "电影", mediaCount = 1),
        )
        assertEquals(TagMergeError.SAME_TAG, TagPolicy.validateMerge(1L, 1L, tags))
        assertEquals(TagMergeError.SAME_TAG, TagPolicy.validateMerge(9L, 9L, emptyList()))
    }

    @Test
    fun validateMerge_reports_missing_source_or_target() {
        val tags = listOf(
            TagSummary(id = 1L, name = "动作", mediaCount = 2),
            TagSummary(id = 2L, name = "电影", mediaCount = 1),
        )
        assertEquals(TagMergeError.SOURCE_NOT_FOUND, TagPolicy.validateMerge(9L, 2L, tags))
        assertEquals(TagMergeError.TARGET_NOT_FOUND, TagPolicy.validateMerge(1L, 9L, tags))
        assertEquals(TagMergeError.SOURCE_NOT_FOUND, TagPolicy.validateMerge(1L, 2L, emptyList()))
    }

    @Test
    fun validateMerge_accepts_existing_distinct_pair() {
        val tags = listOf(
            TagSummary(id = 1L, name = "动作", mediaCount = 2),
            TagSummary(id = 2L, name = "电影", mediaCount = 1),
        )
        assertNull(TagPolicy.validateMerge(1L, 2L, tags))
    }

    @Test
    fun mergeErrorMessage_is_readable_for_each_error() {
        assertTrue(TagPolicy.mergeErrorMessage(TagMergeError.SAME_TAG).isNotBlank())
        assertTrue(TagPolicy.mergeErrorMessage(TagMergeError.SOURCE_NOT_FOUND).isNotBlank())
        assertTrue(TagPolicy.mergeErrorMessage(TagMergeError.TARGET_NOT_FOUND).isNotBlank())
    }

    @Test
    fun mergeTargets_excludes_source_and_preserves_order() {
        val tags = listOf(
            TagSummary(id = 1L, name = "动作", mediaCount = 2),
            TagSummary(id = 2L, name = "电影", mediaCount = 1),
            TagSummary(id = 3L, name = "纪录片", mediaCount = 0),
        )
        assertEquals(listOf(2L, 3L), TagPolicy.mergeTargets(tags, 1L).map { it.id })
        assertEquals(emptyList<TagSummary>(), TagPolicy.mergeTargets(tags.take(1), 1L))
    }

    @Test
    fun mergeDescription_mentions_source_and_explains_merge() {
        val description = TagPolicy.mergeDescription("动作")
        assertTrue(description.contains("「动作」"))
        assertTrue(description.contains("删除来源标签"))
    }

    @Test
    fun mergeStats_computes_already_tagged_count() {
        assertEquals(2, TagMergeStats(sourceMediaCount = 5, addedMediaCount = 3).alreadyTaggedCount)
        assertEquals(0, TagMergeStats(sourceMediaCount = 1, addedMediaCount = 4).alreadyTaggedCount)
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
    fun filterSummaries_returns_all_tags_for_blank_query_in_original_order() {
        val tags = listOf(
            TagSummary(id = 3L, name = "Ep10", mediaCount = 0),
            TagSummary(id = 1L, name = "动作", mediaCount = 2),
            TagSummary(id = 2L, name = "Anime", mediaCount = 1),
        )
        assertEquals(tags, TagPolicy.filterSummaries(tags, ""))
        assertEquals(tags, TagPolicy.filterSummaries(tags, " \t\n "))
    }

    @Test
    fun filterSummaries_matches_case_insensitive_and_chinese_substring_without_reordering() {
        val tags = listOf(
            TagSummary(id = 3L, name = "动作 电影", mediaCount = 0),
            TagSummary(id = 1L, name = "Anime", mediaCount = 2),
            TagSummary(id = 2L, name = "anime movie", mediaCount = 1),
        )
        assertEquals(
            listOf(1L, 2L),
            TagPolicy.filterSummaries(tags, "  ANI  ").map { it.id },
        )
        assertEquals(
            listOf(3L),
            TagPolicy.filterSummaries(tags, "电影").map { it.id },
        )
    }

    @Test
    fun filterSummaries_returns_empty_when_nothing_matches() {
        val tags = listOf(
            TagSummary(id = 1L, name = "动作", mediaCount = 2),
            TagSummary(id = 2L, name = "Anime", mediaCount = 1),
        )
        assertTrue(TagPolicy.filterSummaries(tags, "music").isEmpty())
        assertTrue(TagPolicy.filterSummaries(emptyList(), "动作").isEmpty())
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
