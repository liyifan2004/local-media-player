/*
[INPUT]: 依赖 JUnit 4；依赖主源码 domain.FolderTreeSearchPolicy、FolderTreeSearchRow、MediaFolderTree、MediaCandidate、MediaType
[OUTPUT]: 导出 FolderTreeSearchPolicyTest（文件夹树搜索查询规范化、名称与路径匹配、祖先上下文保留、空白恢复全量、多命中与无命中的测试）
[POS]: domain 层导入文件夹树搜索纯规则的单元测试。锁定命中节点只带祖先链、父名命中不含子节点、斜杠路径匹配与空白查询回退全量四条行为。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

import com.liyifan.oneframe.testing.DomainStringsTestRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class FolderTreeSearchPolicyTest {
    private fun candidate(
        fileName: String,
        directoryPath: String,
        mediaType: MediaType = MediaType.VIDEO,
    ): MediaCandidate = MediaCandidate(
        uri = "content://media/external/video/media/${fileName.hashCode()}",
        fileName = fileName,
        title = fileName.substringBeforeLast('.'),
        directoryPath = directoryPath,
        mediaType = mediaType,
        durationMs = 10_000L,
        sizeBytes = 1_000L,
        dateModifiedMs = 1_000L,
    )

    private val samples = listOf(
        candidate("ep2.mp4", "Movies/Anime/Season1"),
        candidate("trailer.mp4", "Movies/Anime"),
        candidate("clip.mp4", "Movies/Action"),
        candidate("song.mp3", "Music/Anime", MediaType.AUDIO),
        candidate("doc.mp4", "Download"),
        candidate("root.mp4", ""),
    )

    @get:Rule
    val domainStringsRule = DomainStringsTestRule()

    // 延迟到用例内构建：规则注入中文领域文案后根名才是资源值。
    private val root: ImportFolderTreeNode by lazy { MediaFolderTree.build(samples) }

    private fun List<FolderTreeSearchRow>.triples(): List<Triple<String, Int, Boolean>> =
        map { Triple(it.node.path, it.depth, it.matched) }

    @Test
    fun blank_query_returns_full_tree_preorder_with_matched_false() {
        val rows = FolderTreeSearchPolicy.visibleRows(root, "")

        assertEquals(
            listOf(
                Triple("", 0, false),
                Triple("Download", 1, false),
                Triple("Movies", 1, false),
                Triple("Movies/Action", 2, false),
                Triple("Movies/Anime", 2, false),
                Triple("Movies/Anime/Season1", 3, false),
                Triple("Music", 1, false),
                Triple("Music/Anime", 2, false),
            ),
            rows.triples(),
        )
    }

    @Test
    fun whitespace_query_is_treated_as_blank() {
        assertEquals(
            FolderTreeSearchPolicy.visibleRows(root, "").triples(),
            FolderTreeSearchPolicy.visibleRows(root, "   \t ").triples(),
        )
        assertFalse(FolderTreeSearchPolicy.isSearchActive("   "))
        assertTrue(FolderTreeSearchPolicy.isSearchActive("Anime"))
    }

    @Test
    fun child_match_keeps_only_its_ancestor_chain_as_context() {
        val rows = FolderTreeSearchPolicy.visibleRows(root, "Season1")

        assertEquals(
            listOf(
                Triple("", 0, false),
                Triple("Movies", 1, false),
                Triple("Movies/Anime", 2, false),
                Triple("Movies/Anime/Season1", 3, true),
            ),
            rows.triples(),
        )
    }

    @Test
    fun parent_name_match_does_not_include_unmatched_children() {
        val rows = FolderTreeSearchPolicy.visibleRows(root, "Movies")

        assertEquals(
            listOf(
                Triple("", 0, false),
                Triple("Movies", 1, true),
            ),
            rows.triples(),
        )
    }

    @Test
    fun case_insensitive_name_matching() {
        val lower = FolderTreeSearchPolicy.visibleRows(root, "anime")
        val mixed = FolderTreeSearchPolicy.visibleRows(root, "AnImE")

        val expected = listOf(
            Triple("", 0, false),
            Triple("Movies", 1, false),
            Triple("Movies/Anime", 2, true),
            Triple("Music", 1, false),
            Triple("Music/Anime", 2, true),
        )
        assertEquals(expected, lower.triples())
        assertEquals(expected, mixed.triples())
    }

    @Test
    fun shared_ancestor_appears_once_across_multiple_matches() {
        val rows = FolderTreeSearchPolicy.visibleRows(root, "Anime")

        assertEquals(1, rows.count { it.node.path == "" })
        assertEquals(1, rows.count { it.node.path == "Movies" })
        assertEquals(1, rows.count { it.node.path == "Music" })
        assertEquals(
            listOf("Movies/Anime", "Music/Anime"),
            rows.filter { it.matched }.map { it.node.path },
        )
        assertFalse(rows.any { it.node.path == "Movies/Anime/Season1" })
    }

    @Test
    fun path_query_with_slash_matches_relative_path_and_keeps_ancestors() {
        val rows = FolderTreeSearchPolicy.visibleRows(root, "Movies/Ani")

        assertEquals(
            listOf(
                Triple("", 0, false),
                Triple("Movies", 1, false),
                Triple("Movies/Anime", 2, true),
                Triple("Movies/Anime/Season1", 3, true),
            ),
            rows.triples(),
        )
    }

    @Test
    fun path_query_is_case_insensitive() {
        val rows = FolderTreeSearchPolicy.visibleRows(root, "movies/action")

        assertEquals(
            listOf(
                Triple("", 0, false),
                Triple("Movies", 1, false),
                Triple("Movies/Action", 2, true),
            ),
            rows.triples(),
        )
    }

    @Test
    fun query_without_slash_does_not_match_path_ancestor() {
        assertFalse(FolderTreeSearchPolicy.matchesNode(root, "Movies"))
        val movies = MediaFolderTree.findNode(root, "Movies")!!
        val anime = MediaFolderTree.findNode(root, "Movies/Anime")!!
        assertTrue(FolderTreeSearchPolicy.matchesNode(movies, "Movies"))
        assertFalse(FolderTreeSearchPolicy.matchesNode(anime, "Movies"))
    }

    @Test
    fun multiple_matches_under_shared_parent_keep_preorder_and_single_parent_context() {
        val rows = FolderTreeSearchPolicy.visibleRows(root, "Movies/A")

        assertEquals(
            listOf(
                Triple("", 0, false),
                Triple("Movies", 1, false),
                Triple("Movies/Action", 2, true),
                Triple("Movies/Anime", 2, true),
                Triple("Movies/Anime/Season1", 3, true),
            ),
            rows.triples(),
        )
    }

    @Test
    fun root_name_match_returns_only_root() {
        val rows = FolderTreeSearchPolicy.visibleRows(root, MediaFolderTree.STORAGE_ROOT_NAME)

        assertEquals(
            listOf(Triple("", 0, true)),
            rows.triples(),
        )
    }

    @Test
    fun no_match_returns_empty_list() {
        assertTrue(FolderTreeSearchPolicy.visibleRows(root, "不存在").isEmpty())
        assertTrue(FolderTreeSearchPolicy.visibleRows(root, "/").isEmpty())
    }

    @Test
    fun surrounding_whitespace_is_trimmed_before_matching() {
        assertEquals(
            FolderTreeSearchPolicy.visibleRows(root, "Anime").triples(),
            FolderTreeSearchPolicy.visibleRows(root, "  Anime \n").triples(),
        )
    }

    @Test
    fun matchesNode_blank_query_never_matches() {
        assertFalse(FolderTreeSearchPolicy.matchesNode(root, ""))
        assertFalse(FolderTreeSearchPolicy.matchesNode(root, "   "))
    }
}
