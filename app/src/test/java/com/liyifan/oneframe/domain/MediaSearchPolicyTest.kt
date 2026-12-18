/*
[INPUT]: 依赖 JUnit 4；依赖主源码 domain.MediaSearchPolicy、MediaSearchFilter、MediaType
[OUTPUT]: 导出 MediaSearchPolicyTest（搜索词规范化、词元拆分 tokenizeQuery 与上限、LIKE 转义、FTS4 MATCH 表达式构造与不适用词元判定、多词 AND 匹配、匹配过滤（含仅收藏与标签组合筛选）、位置标签、匹配区间与搜索历史规范化/去重/限制/删除/编解码测试）
[POS]: domain 层搜索规则的单元测试。锁定空白查询、多词拆分与大小写不敏感去重、词元上限、FTS 前缀表达式引号转义与回退边界、多词 AND 跨字段匹配、通配符转义、筛选条件、目录标签、关键词高亮区间边界与最近搜索历史边界。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MediaSearchPolicyTest {
    @Test
    fun normalizeQuery_trims_outer_whitespace_and_keeps_inner_text() {
        assertEquals("hello world", MediaSearchPolicy.normalizeQuery("  hello world  "))
    }

    @Test
    fun normalizeQuery_returns_empty_for_blank_input() {
        assertEquals("", MediaSearchPolicy.normalizeQuery(""))
        assertEquals("", MediaSearchPolicy.normalizeQuery("   \t\n  "))
    }

    @Test
    fun escapeLikePattern_escapes_percent_underscore_and_backslash() {
        assertEquals("100\\%\\_a\\\\b", MediaSearchPolicy.escapeLikePattern("100%_a\\b"))
    }

    @Test
    fun escapeLikePattern_leaves_plain_characters_untouched() {
        assertEquals("第一集 Ep 02", MediaSearchPolicy.escapeLikePattern("第一集 Ep 02"))
    }

    @Test
    fun buildLikePattern_wraps_escaped_query_and_returns_null_for_blank() {
        assertEquals("%50\\%\\_x%", MediaSearchPolicy.buildLikePattern("  50%_x "))
        assertNull(MediaSearchPolicy.buildLikePattern("   "))
    }

    @Test
    fun matchesQuery_is_case_insensitive_for_title_and_file_name() {
        assertTrue(MediaSearchPolicy.matchesQuery("My Movie", "my_movie.MP4", "movie"))
        assertTrue(MediaSearchPolicy.matchesQuery("第一集", "EP01.MKV", "ep01"))
        assertFalse(MediaSearchPolicy.matchesQuery("My Movie", "my_movie.MP4", "song"))
    }

    @Test
    fun matchesQuery_trims_query_and_rejects_blank() {
        assertTrue(MediaSearchPolicy.matchesQuery("Episode 2", "ep2.mp4", "  episode  "))
        assertFalse(MediaSearchPolicy.matchesQuery("Episode 2", "ep2.mp4", "   "))
    }

    @Test
    fun tokenizeQuery_splits_on_any_whitespace_and_drops_outer_blanks() {
        assertEquals(
            listOf("foo", "bar", "baz"),
            MediaSearchPolicy.tokenizeQuery("  foo\t bar\n\nbaz  "),
        )
        assertEquals(listOf("第一集", "EP01"), MediaSearchPolicy.tokenizeQuery(" 第一集   EP01 "))
    }

    @Test
    fun tokenizeQuery_returns_empty_for_blank_input() {
        assertEquals(emptyList<String>(), MediaSearchPolicy.tokenizeQuery(""))
        assertEquals(emptyList<String>(), MediaSearchPolicy.tokenizeQuery("   \t\n  "))
    }

    @Test
    fun tokenizeQuery_deduplicates_case_insensitively_keeping_first_occurrence() {
        assertEquals(
            listOf("Foo", "BAR"),
            MediaSearchPolicy.tokenizeQuery("Foo foo BAR bar FOO"),
        )
        assertEquals(
            listOf("Épisode", "EP02"),
            MediaSearchPolicy.tokenizeQuery("Épisode épisode EP02"),
        )
    }

    @Test
    fun tokenizeQuery_caps_token_count_at_max_query_tokens() {
        assertEquals(8, MediaSearchPolicy.MAX_QUERY_TOKENS)
        val query = (1..12).joinToString(" ") { "t$it" }
        assertEquals(
            (1..8).map { "t$it" },
            MediaSearchPolicy.tokenizeQuery(query),
        )
    }

    @Test
    fun tokenizeQuery_duplicates_do_not_consume_token_limit() {
        val query = "a A a b c d e f g h i"
        assertEquals(
            listOf("a", "b", "c", "d", "e", "f", "g", "h"),
            MediaSearchPolicy.tokenizeQuery(query),
        )
    }

    @Test
    fun matchesQuery_matches_multi_word_queries_in_any_order() {
        assertTrue(MediaSearchPolicy.matchesQuery("The Bar of Foo", "clip.mp4", "foo bar"))
        assertTrue(MediaSearchPolicy.matchesQuery("The Bar of Foo", "clip.mp4", "BAR foo"))
        assertFalse(MediaSearchPolicy.matchesQuery("The Bar of Foo", "clip.mp4", "foo baz"))
    }

    @Test
    fun matchesQuery_allows_tokens_to_match_across_title_and_file_name() {
        assertTrue(MediaSearchPolicy.matchesQuery("Episode Alpha", "beta_1080p.mp4", "alpha beta"))
        assertTrue(MediaSearchPolicy.matchesQuery("Episode Alpha", "beta_1080p.mp4", "beta ALPHA"))
        assertFalse(MediaSearchPolicy.matchesQuery("Episode Alpha", "beta_1080p.mp4", "alpha gamma"))
    }

    @Test
    fun matchesQuery_multi_word_is_case_insensitive_and_tolerates_whitespace_and_duplicates() {
        assertTrue(MediaSearchPolicy.matchesQuery("My Foo Movie", "foo_bar.MP4", "  FOO\tBar  foo "))
        assertFalse(MediaSearchPolicy.matchesQuery("My Foo Movie", "foo_bar.MP4", "foo qux"))
        assertFalse(MediaSearchPolicy.matchesQuery("My Foo Movie", "foo_bar.MP4", "   "))
    }

    @Test
    fun isUnfinished_requires_positive_progress_below_duration() {
        assertTrue(MediaSearchPolicy.isUnfinished(positionMs = 10_000L, durationMs = 60_000L))
        assertFalse(MediaSearchPolicy.isUnfinished(positionMs = 0L, durationMs = 60_000L))
        assertFalse(MediaSearchPolicy.isUnfinished(positionMs = 60_000L, durationMs = 60_000L))
        assertTrue(MediaSearchPolicy.isUnfinished(positionMs = 5_000L, durationMs = 0L))
    }

    @Test
    fun matchesFilter_selects_video_audio_and_all() {
        assertTrue(MediaSearchPolicy.matchesFilter(MediaType.AUDIO, 0L, 1_000L, MediaSearchFilter.ALL))
        assertTrue(MediaSearchPolicy.matchesFilter(MediaType.VIDEO, 0L, 1_000L, MediaSearchFilter.VIDEO))
        assertFalse(MediaSearchPolicy.matchesFilter(MediaType.AUDIO, 0L, 1_000L, MediaSearchFilter.VIDEO))
        assertTrue(MediaSearchPolicy.matchesFilter(MediaType.AUDIO, 0L, 1_000L, MediaSearchFilter.AUDIO))
        assertFalse(MediaSearchPolicy.matchesFilter(MediaType.VIDEO, 0L, 1_000L, MediaSearchFilter.AUDIO))
    }

    @Test
    fun matchesFilter_unfinished_includes_unwatched_and_in_progress_but_excludes_watched() {
        assertTrue(
            MediaSearchPolicy.matchesFilter(
                MediaType.VIDEO,
                positionMs = 5_000L,
                durationMs = 10_000L,
                filter = MediaSearchFilter.UNFINISHED,
            ),
        )
        assertTrue(
            MediaSearchPolicy.matchesFilter(
                MediaType.VIDEO,
                positionMs = 0L,
                durationMs = 10_000L,
                filter = MediaSearchFilter.UNFINISHED,
            ),
        )
        assertFalse(
            MediaSearchPolicy.matchesFilter(
                MediaType.AUDIO,
                positionMs = 10_000L,
                durationMs = 10_000L,
                filter = MediaSearchFilter.UNFINISHED,
            ),
        )
        assertFalse(
            MediaSearchPolicy.matchesFilter(
                MediaType.VIDEO,
                positionMs = 9_000L,
                durationMs = 10_000L,
                filter = MediaSearchFilter.UNFINISHED,
            ),
        )
        assertFalse(
            MediaSearchPolicy.matchesFilter(
                MediaType.VIDEO,
                positionMs = 0L,
                durationMs = 10_000L,
                filter = MediaSearchFilter.UNFINISHED,
                lastPlayedAt = 1_700_000_000_000L,
            ),
        )
    }

    @Test
    fun buildLocationLabel_joins_folder_and_parent_path() {
        assertEquals("电影 / 动画/第一季", MediaSearchPolicy.buildLocationLabel("电影", "动画/第一季"))
        assertEquals("电影", MediaSearchPolicy.buildLocationLabel("电影", ""))
        assertEquals("动画", MediaSearchPolicy.buildLocationLabel("", "/动画/"))
    }

    @Test
    fun buildLocationLabel_falls_back_to_root() {
        assertEquals("根目录", MediaSearchPolicy.buildLocationLabel("", ""))
        assertEquals("根目录", MediaSearchPolicy.buildLocationLabel("  ", " / "))
    }

    @Test
    fun normalizeHistoryQuery_trims_and_returns_null_for_blank() {
        assertEquals("movie", MediaSearchPolicy.normalizeHistoryQuery("  movie  "))
        assertNull(MediaSearchPolicy.normalizeHistoryQuery(""))
        assertNull(MediaSearchPolicy.normalizeHistoryQuery("   \t\n "))
    }

    @Test
    fun updateHistory_puts_new_query_first_and_trims_it() {
        val updated = MediaSearchPolicy.updateHistory(listOf("电影", "music"), "  anime  ")
        assertEquals(listOf("anime", "电影", "music"), updated)
    }

    @Test
    fun updateHistory_deduplicates_case_insensitively_and_moves_existing_to_front() {
        val updated = MediaSearchPolicy.updateHistory(listOf("Movie", "music", "movie"), "MOVIE")
        assertEquals(listOf("MOVIE", "music"), updated)
    }

    @Test
    fun updateHistory_ignores_blank_query_and_limit_defaults_to_ten() {
        val history = listOf("a", "b")
        assertEquals(history, MediaSearchPolicy.updateHistory(history, "   "))
        val overflow = (1..12).map { "q$it" }
        val limited = MediaSearchPolicy.updateHistory(overflow, "new")
        assertEquals(10, limited.size)
        assertEquals("new", limited.first())
        assertEquals("q9", limited.last())
        assertEquals(emptyList<String>(), MediaSearchPolicy.updateHistory(history, "x", maxItems = 0))
    }

    @Test
    fun removeHistory_removes_matching_entry_case_insensitively_and_keeps_others() {
        assertEquals(
            listOf("beta", "gamma"),
            MediaSearchPolicy.removeHistory(listOf("Alpha", "beta", "gamma"), "  alpha "),
        )
        assertEquals(
            listOf("beta"),
            MediaSearchPolicy.removeHistory(listOf("beta"), "  "),
        )
    }

    @Test
    fun encodeHistory_then_decodeHistory_round_trips_queries_with_escapes_and_unicode() {
        val history = listOf("第一集", "line1\\line2", "a\nb", "带\\反斜杠\t值")
        val encoded = MediaSearchPolicy.encodeHistory(history)
        assertEquals(history, MediaSearchPolicy.decodeHistory(encoded))
        assertEquals(history.size, encoded.lines().size)
    }

    @Test
    fun decodeHistory_handles_null_empty_malformed_and_duplicates() {
        assertEquals(emptyList<String>(), MediaSearchPolicy.decodeHistory(null))
        assertEquals(emptyList<String>(), MediaSearchPolicy.decodeHistory(""))
        assertEquals(
            listOf("keep", "second"),
            MediaSearchPolicy.decodeHistory(" keep \n\nsecond\nSECOND"),
        )
        assertEquals(listOf("bad\\"), MediaSearchPolicy.decodeHistory("bad\\"))
    }

    @Test
    fun matchRanges_returns_empty_for_blank_query_or_empty_text() {
        assertEquals(emptyList<MatchRange>(), MediaSearchPolicy.matchRanges("Hello", ""))
        assertEquals(emptyList<MatchRange>(), MediaSearchPolicy.matchRanges("Hello", "   \t\n"))
        assertEquals(emptyList<MatchRange>(), MediaSearchPolicy.matchRanges("", "hello"))
    }

    @Test
    fun matchRanges_finds_single_and_multiple_non_overlapping_occurrences() {
        assertEquals(
            listOf(MatchRange(3, 8)),
            MediaSearchPolicy.matchRanges("🎬 Movie", "movie"),
        )
        assertEquals(
            listOf(MatchRange(0, 3), MatchRange(8, 11)),
            MediaSearchPolicy.matchRanges("foo bar foo", "foo"),
        )
        assertEquals(
            listOf(MatchRange(0, 2)),
            MediaSearchPolicy.matchRanges("aaa", "aa"),
        )
    }

    @Test
    fun matchRanges_is_case_insensitive_with_root_locale() {
        assertEquals(
            listOf(MatchRange(6, 11)),
            MediaSearchPolicy.matchRanges("Hello WORLD", "world"),
        )
        assertEquals(
            listOf(MatchRange(0, 4), MatchRange(5, 9)),
            MediaSearchPolicy.matchRanges("Café CAFÉ", "café"),
        )
    }

    @Test
    fun matchRanges_matches_all_whitespace_separated_tokens() {
        assertEquals(
            listOf(MatchRange(0, 2), MatchRange(8, 10), MatchRange(13, 15), MatchRange(16, 18)),
            MediaSearchPolicy.matchRanges("Episode 02 - Ep 02", " ep   02 "),
        )
        assertEquals(
            listOf(MatchRange(0, 2), MatchRange(3, 5)),
            MediaSearchPolicy.matchRanges("ab cd", "ab\tcd"),
        )
    }

    @Test
    fun matchRanges_merges_overlapping_and_adjacent_ranges() {
        assertEquals(
            listOf(MatchRange(0, 3)),
            MediaSearchPolicy.matchRanges("abc", "a bc"),
        )
        assertEquals(
            listOf(MatchRange(0, 5)),
            MediaSearchPolicy.matchRanges("abcde", "abc cde"),
        )
        assertEquals(
            listOf(MatchRange(0, 4)),
            MediaSearchPolicy.matchRanges("aaaa", "aa"),
        )
    }

    @Test
    fun matchRanges_returns_empty_when_nothing_matches() {
        assertEquals(emptyList<MatchRange>(), MediaSearchPolicy.matchRanges("Hello", "world"))
        assertEquals(emptyList<MatchRange>(), MediaSearchPolicy.matchRanges("short", "longer query"))
    }

    @Test
    fun matchRanges_treats_query_as_literal_text_including_regex_metacharacters() {
        assertEquals(
            listOf(MatchRange(0, 4)),
            MediaSearchPolicy.matchRanges("a.b*", "a.b*"),
        )
        assertEquals(
            listOf(MatchRange(1, 3)),
            MediaSearchPolicy.matchRanges("a.*b", " .* "),
        )
        assertEquals(
            listOf(MatchRange(7, 11), MatchRange(14, 17)),
            MediaSearchPolicy.matchRanges("file(1).mp4 + [x]*", "[x] .mp4"),
        )
    }

    @Test
    fun matchRanges_keeps_surrogate_pairs_intact() {
        assertEquals(
            listOf(MatchRange(1, 3)),
            MediaSearchPolicy.matchRanges("x😀y", "😀"),
        )
        assertEquals(
            listOf(MatchRange(3, 8), MatchRange(12, 17)),
            MediaSearchPolicy.matchRanges("🎬 Movie 🎥 Movie", "movie"),
        )
    }

    @Test
    fun matchRanges_handles_long_text_without_overflow() {
        val text = "a".repeat(50_000) + "Needle" + "b".repeat(10_000)
        assertEquals(
            listOf(MatchRange(50_000, 50_006)),
            MediaSearchPolicy.matchRanges(text, "needle"),
        )
    }

    @Test
    fun matchRanges_deduplicates_repeated_tokens_and_handles_bounds() {
        assertEquals(
            listOf(MatchRange(0, 3)),
            MediaSearchPolicy.matchRanges("foo", "foo foo"),
        )
        assertEquals(
            listOf(MatchRange(0, 1)),
            MediaSearchPolicy.matchRanges("a", "a a a"),
        )
        assertEquals(emptyList<MatchRange>(), MediaSearchPolicy.matchRanges("ab", "abc"))
    }

    @Test
    fun matchRanges_handles_case_folding_length_changes() {
        assertEquals(
            listOf(MatchRange(0, 1)),
            MediaSearchPolicy.matchRanges("ß", "ss"),
        )
        assertEquals(
            listOf(MatchRange(0, 6)),
            MediaSearchPolicy.matchRanges("Straße", "STRASSE"),
        )
    }

    @Test
    fun matchesFilter_favorites_matches_only_favorited_items_and_is_exclusive() {
        assertTrue(
            MediaSearchPolicy.matchesFilter(
                MediaType.VIDEO,
                positionMs = 0L,
                durationMs = 10_000L,
                filter = MediaSearchFilter.FAVORITES,
                isFavorite = true,
            ),
        )
        assertTrue(
            MediaSearchPolicy.matchesFilter(
                MediaType.AUDIO,
                positionMs = 0L,
                durationMs = 10_000L,
                filter = MediaSearchFilter.FAVORITES,
                isFavorite = true,
            ),
        )
        assertFalse(
            MediaSearchPolicy.matchesFilter(
                MediaType.VIDEO,
                positionMs = 0L,
                durationMs = 10_000L,
                filter = MediaSearchFilter.FAVORITES,
                isFavorite = false,
            ),
        )
        assertFalse(
            MediaSearchPolicy.matchesFilter(
                MediaType.AUDIO,
                positionMs = 0L,
                durationMs = 10_000L,
                filter = MediaSearchFilter.VIDEO,
                isFavorite = true,
            ),
        )
        assertTrue(
            MediaSearchPolicy.matchesFilter(
                MediaType.VIDEO,
                positionMs = 5_000L,
                durationMs = 10_000L,
                filter = MediaSearchFilter.UNFINISHED,
                isFavorite = true,
            ),
        )
        assertTrue(
            MediaSearchPolicy.matchesFilter(
                MediaType.VIDEO,
                positionMs = 5_000L,
                durationMs = 10_000L,
                filter = MediaSearchFilter.UNFINISHED,
                isFavorite = false,
            ),
        )
    }

    @Test
    fun combinedFilter_null_tag_does_not_filter_and_empty_set_matches_nothing() {
        assertTrue(
            MediaSearchPolicy.matchesFilter(
                mediaId = 1L,
                mediaType = MediaType.VIDEO,
                positionMs = 0L,
                durationMs = 1_000L,
                isFavorite = false,
                filter = MediaSearchFilter.ALL,
                allowedMediaIds = null,
            ),
        )
        assertFalse(
            MediaSearchPolicy.matchesFilter(
                mediaId = 1L,
                mediaType = MediaType.VIDEO,
                positionMs = 0L,
                durationMs = 1_000L,
                isFavorite = true,
                filter = MediaSearchFilter.ALL,
                allowedMediaIds = emptySet(),
            ),
        )
    }

    @Test
    fun combinedFilter_requires_tag_membership_and_stacks_filters() {
        val pairs = listOf(
            MediaTagPair(mediaId = 1L, tagId = 7L),
            MediaTagPair(mediaId = 2L, tagId = 7L),
            MediaTagPair(mediaId = 1L, tagId = 9L),
        )
        val allowed = MediaBrowsePolicy.mediaIdsForTag(7L, pairs)
        assertEquals(setOf(1L, 2L), allowed)
        assertTrue(
            MediaSearchPolicy.matchesFilter(
                mediaId = 1L,
                mediaType = MediaType.VIDEO,
                positionMs = 5_000L,
                durationMs = 10_000L,
                isFavorite = true,
                filter = MediaSearchFilter.VIDEO,
                favoritesOnly = true,
                allowedMediaIds = allowed,
            ),
        )
        assertFalse(
            MediaSearchPolicy.matchesFilter(
                mediaId = 3L,
                mediaType = MediaType.VIDEO,
                positionMs = 5_000L,
                durationMs = 10_000L,
                isFavorite = true,
                filter = MediaSearchFilter.VIDEO,
                favoritesOnly = true,
                allowedMediaIds = allowed,
            ),
        )
        assertFalse(
            MediaSearchPolicy.matchesFilter(
                mediaId = 1L,
                mediaType = MediaType.VIDEO,
                positionMs = 5_000L,
                durationMs = 10_000L,
                isFavorite = false,
                filter = MediaSearchFilter.ALL,
                favoritesOnly = true,
                allowedMediaIds = allowed,
            ),
        )
        assertFalse(
            MediaSearchPolicy.matchesFilter(
                mediaId = 1L,
                mediaType = MediaType.VIDEO,
                positionMs = 5_000L,
                durationMs = 10_000L,
                isFavorite = true,
                filter = MediaSearchFilter.AUDIO,
                favoritesOnly = true,
                allowedMediaIds = allowed,
            ),
        )
        assertTrue(
            MediaSearchPolicy.matchesFilter(
                mediaId = 2L,
                mediaType = MediaType.VIDEO,
                positionMs = 0L,
                durationMs = 10_000L,
                isFavorite = true,
                filter = MediaSearchFilter.UNFINISHED,
                favoritesOnly = true,
                allowedMediaIds = allowed,
            ),
        )
        assertFalse(
            MediaSearchPolicy.matchesFilter(
                mediaId = 2L,
                mediaType = MediaType.VIDEO,
                positionMs = 0L,
                durationMs = 10_000L,
                isFavorite = true,
                filter = MediaSearchFilter.UNFINISHED,
                favoritesOnly = true,
                allowedMediaIds = allowed,
                lastPlayedAt = 1_700_000_000_000L,
            ),
        )
        assertTrue(
            MediaSearchPolicy.matchesFilter(
                mediaId = 2L,
                mediaType = MediaType.VIDEO,
                positionMs = 5_000L,
                durationMs = 10_000L,
                isFavorite = true,
                filter = MediaSearchFilter.FAVORITES,
                allowedMediaIds = allowed,
            ),
        )
    }

    @Test
    fun buildFtsMatchExpression_quotes_terms_escapes_quotes_and_uses_prefix_wildcard() {
        assertEquals(
            "\"Alpha\"* \"beta\"*",
            MediaSearchPolicy.buildFtsMatchExpression("  alpha   BETA alpha "),
        )
        assertEquals(
            "\"foo\"\"bar\"*",
            MediaSearchPolicy.buildFtsMatchExpression("foo\"bar"),
        )
        assertEquals(
            "\"foo-bar\"* \"100%\"*",
            MediaSearchPolicy.buildFtsMatchExpression("foo-bar 100%"),
        )
        assertEquals(
            "\"AND\"*",
            MediaSearchPolicy.buildFtsMatchExpression("AND"),
        )
    }

    @Test
    fun buildFtsMatchExpression_returns_null_for_queries_that_need_like_fallback() {
        assertNull(MediaSearchPolicy.buildFtsMatchExpression(""))
        assertNull(MediaSearchPolicy.buildFtsMatchExpression("   \t\n "))
        assertNull(MediaSearchPolicy.buildFtsMatchExpression("a"))
        assertNull(MediaSearchPolicy.buildFtsMatchExpression("a album"))
        assertNull(MediaSearchPolicy.buildFtsMatchExpression("%% __"))
        assertNull(MediaSearchPolicy.buildFtsMatchExpression("视频"))
        assertNull(MediaSearchPolicy.buildFtsMatchExpression("alpha 视频"))
        assertNull(MediaSearchPolicy.buildFtsMatchExpression("épisode"))
        assertTrue(MediaSearchPolicy.isFtsEligibleToken("ab"))
        assertTrue(MediaSearchPolicy.isFtsEligibleToken("ep01"))
        assertFalse(MediaSearchPolicy.isFtsEligibleToken("a"))
        assertFalse(MediaSearchPolicy.isFtsEligibleToken("--"))
        assertFalse(MediaSearchPolicy.isFtsEligibleToken("视频"))
    }
}
