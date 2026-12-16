/*
[INPUT]: 依赖 JUnit 4；依赖主源码 domain.FolderSearchPolicy
[OUTPUT]: 导出 FolderSearchPolicyTest（查询规范化与激活、关键词匹配、直属/递归目录归属、前缀边界与组合匹配测试）
[POS]: domain 层目录内搜索纯规则的单元测试。锁定空白查询不过滤、大小写不敏感、根目录与子目录递归归属及相似名称目录前缀边界。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FolderSearchPolicyTest {
    @Test
    fun normalizeQuery_trims_outer_whitespace_and_keeps_inner_text() {
        assertEquals("episode 1", FolderSearchPolicy.normalizeQuery("  episode 1  "))
    }

    @Test
    fun isSearchActive_treats_blank_and_whitespace_as_inactive() {
        assertFalse(FolderSearchPolicy.isSearchActive(""))
        assertFalse(FolderSearchPolicy.isSearchActive("   \t\n "))
        assertTrue(FolderSearchPolicy.isSearchActive(" a "))
    }

    @Test
    fun matchesKeyword_treats_blank_query_as_no_filter() {
        assertTrue(FolderSearchPolicy.matchesKeyword("Any Title", "file.mp4", ""))
        assertTrue(FolderSearchPolicy.matchesKeyword("Any Title", "file.mp4", "   "))
    }

    @Test
    fun matchesKeyword_is_case_insensitive_on_title_and_file_name() {
        assertTrue(FolderSearchPolicy.matchesKeyword("My Movie", "x.MP4", "MOVIE"))
        assertTrue(FolderSearchPolicy.matchesKeyword("标题", "Clip.MKV", "clip.mkv"))
        assertFalse(FolderSearchPolicy.matchesKeyword("标题", "Clip.MKV", "song"))
    }

    @Test
    fun belongsToDirectory_direct_only_matches_current_directory() {
        assertTrue(FolderSearchPolicy.belongsToDirectory("", "", recursive = false))
        assertFalse(FolderSearchPolicy.belongsToDirectory("dir", "", recursive = false))
        assertTrue(FolderSearchPolicy.belongsToDirectory("dir", "dir", recursive = false))
        assertFalse(FolderSearchPolicy.belongsToDirectory("dir/sub", "dir", recursive = false))
        assertFalse(FolderSearchPolicy.belongsToDirectory("dir", "dir/sub", recursive = false))
    }

    @Test
    fun belongsToDirectory_recursive_matches_current_and_descendants() {
        assertTrue(FolderSearchPolicy.belongsToDirectory("dir", "dir", recursive = true))
        assertTrue(FolderSearchPolicy.belongsToDirectory("dir/sub", "dir", recursive = true))
        assertTrue(FolderSearchPolicy.belongsToDirectory("dir/sub/deep", "dir", recursive = true))
        assertFalse(FolderSearchPolicy.belongsToDirectory("", "dir", recursive = true))
        assertFalse(FolderSearchPolicy.belongsToDirectory("other", "dir", recursive = true))
    }

    @Test
    fun belongsToDirectory_recursive_avoids_prefix_similar_directory_leak() {
        assertFalse(FolderSearchPolicy.belongsToDirectory("directory2", "dir", recursive = true))
        assertFalse(FolderSearchPolicy.belongsToDirectory("dir2", "dir", recursive = true))
        assertFalse(FolderSearchPolicy.belongsToDirectory("dir-sibling", "dir", recursive = true))
        assertFalse(FolderSearchPolicy.belongsToDirectory("Season10", "Season1", recursive = true))
        assertTrue(FolderSearchPolicy.belongsToDirectory("Season1/Extras", "Season1", recursive = true))
    }

    @Test
    fun belongsToDirectory_root_scope_handles_direct_and_recursive() {
        assertTrue(FolderSearchPolicy.belongsToDirectory("", "", recursive = true))
        assertTrue(FolderSearchPolicy.belongsToDirectory("dir", "", recursive = true))
        assertTrue(FolderSearchPolicy.belongsToDirectory("dir/sub", "", recursive = true))
        assertTrue(FolderSearchPolicy.belongsToDirectory("", "", recursive = false))
        assertFalse(FolderSearchPolicy.belongsToDirectory("dir", "", recursive = false))
    }

    @Test
    fun belongsToDirectory_normalizes_wrapping_slashes() {
        assertTrue(FolderSearchPolicy.belongsToDirectory("/dir/", "/dir", recursive = false))
        assertTrue(FolderSearchPolicy.belongsToDirectory("dir/sub/", "/dir/", recursive = true))
        assertTrue(FolderSearchPolicy.belongsToDirectory("/", "", recursive = false))
    }

    @Test
    fun matches_combines_directory_scope_and_case_insensitive_keyword() {
        assertTrue(
            FolderSearchPolicy.matches(
                title = "Episode 1",
                fileName = "ep01.mp4",
                parentPath = "dir/sub",
                currentPath = "dir",
                query = "EP01",
                recursive = true,
            ),
        )
        assertFalse(
            FolderSearchPolicy.matches(
                title = "Episode 1",
                fileName = "ep01.mp4",
                parentPath = "dir/sub",
                currentPath = "dir",
                query = "EP01",
                recursive = false,
            ),
        )
        assertFalse(
            FolderSearchPolicy.matches(
                title = "Episode 1",
                fileName = "ep01.mp4",
                parentPath = "dir/sub",
                currentPath = "dir",
                query = "song",
                recursive = true,
            ),
        )
    }

    @Test
    fun matches_with_blank_query_filters_only_by_scope() {
        assertTrue(
            FolderSearchPolicy.matches(
                title = "Any Title",
                fileName = "file.mp3",
                parentPath = "dir/sub",
                currentPath = "dir",
                query = "   ",
                recursive = true,
            ),
        )
        assertFalse(
            FolderSearchPolicy.matches(
                title = "Any Title",
                fileName = "file.mp3",
                parentPath = "dir/sub",
                currentPath = "dir",
                query = "   ",
                recursive = false,
            ),
        )
    }
}
