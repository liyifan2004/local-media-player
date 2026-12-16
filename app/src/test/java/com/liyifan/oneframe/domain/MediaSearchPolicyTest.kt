/*
[INPUT]: 依赖 JUnit 4；依赖主源码 domain.MediaSearchPolicy、MediaSearchFilter、MediaType
[OUTPUT]: 导出 MediaSearchPolicyTest（搜索词规范化、LIKE 转义、匹配过滤与位置标签测试）
[POS]: domain 层搜索规则的单元测试。锁定空白查询、大小写不敏感、通配符转义、筛选条件与目录标签边界。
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
    fun matchesFilter_selects_unfinished_items_only() {
        assertTrue(
            MediaSearchPolicy.matchesFilter(
                MediaType.VIDEO,
                positionMs = 5_000L,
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
}
