/*
[INPUT]: 依赖 JUnit 4；依赖主源码 domain.MediaFolderTree、MediaCandidate、MediaType
[OUTPUT]: 导出 MediaFolderTreeTest（构树、面包屑、勾选归一化、导入计划路径的测试）
[POS]: domain 层导入规则的单元测试。锁定层级保留、嵌套勾选去重与相对路径计算三条行为。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

import com.liyifan.oneframe.testing.DomainStringsTestRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class MediaFolderTreeTest {
    @get:Rule
    val domainStringsRule = DomainStringsTestRule()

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
        candidate("ep10.mp4", "Movies/Anime/Season1"),
        candidate("ep2.mp4", "Movies/Anime/Season1"),
        candidate("trailer.mp4", "Movies/Anime"),
        candidate("song.mp3", "Music", MediaType.AUDIO),
        candidate("root.mp4", ""),
    )

    @Test
    fun build_creates_hierarchy_with_sorted_children_and_recursive_counts() {
        val root = MediaFolderTree.build(samples)

        assertEquals("", root.path)
        assertEquals(MediaFolderTree.STORAGE_ROOT_NAME, root.name)
        assertEquals(5, root.recursiveMediaCount)
        assertEquals(listOf("Movies", "Music"), root.children.map { it.name })
        assertEquals(listOf("root.mp4"), root.directMedia.map { it.fileName })

        val movies = MediaFolderTree.findNode(root, "Movies")
        assertNotNull(movies)
        assertEquals(3, movies!!.recursiveMediaCount)
        val anime = MediaFolderTree.findNode(root, "Movies/Anime")
        assertNotNull(anime)
        assertEquals(listOf("Anime"), movies.children.map { it.name })
        assertEquals(listOf("trailer.mp4"), anime!!.directMedia.map { it.fileName })
        val season = anime.children.single()
        assertEquals("Season1", season.name)
        assertEquals(listOf("ep2.mp4", "ep10.mp4"), season.directMedia.map { it.fileName })
        assertEquals(2, season.recursiveMediaCount)
    }

    @Test
    fun findNode_returns_null_for_missing_path() {
        val root = MediaFolderTree.build(samples)
        assertNull(MediaFolderTree.findNode(root, "Movies/Unknown"))
        assertNotNull(MediaFolderTree.findNode(root, "Movies/Anime/Season1"))
        assertEquals(root, MediaFolderTree.findNode(root, ""))
    }

    @Test
    fun breadcrumbs_lists_root_and_each_segment() {
        val crumbs = MediaFolderTree.breadcrumbs("Movies/Anime/Season1")
        assertEquals(
            listOf(
                Breadcrumb("", MediaFolderTree.STORAGE_ROOT_NAME),
                Breadcrumb("Movies", "Movies"),
                Breadcrumb("Movies/Anime", "Anime"),
                Breadcrumb("Movies/Anime/Season1", "Season1"),
            ),
            crumbs,
        )
        assertEquals(listOf(Breadcrumb("", MediaFolderTree.STORAGE_ROOT_NAME)), MediaFolderTree.breadcrumbs(""))
    }

    @Test
    fun normalizeSelection_removes_descendants_of_selected_ancestor() {
        val normalized = MediaFolderTree.normalizeSelection(
            setOf("Movies/Anime/Season1", "Movies/Anime", "Music"),
        )
        assertEquals(setOf("Movies/Anime", "Music"), normalized)
    }

    @Test
    fun isCoveredBySelectedAncestor_detects_nested_selection() {
        val selected = setOf("Movies")
        assertTrue(MediaFolderTree.isCoveredBySelectedAncestor("Movies/Anime", selected))
        assertFalse(MediaFolderTree.isCoveredBySelectedAncestor("Movies", selected))
        assertFalse(MediaFolderTree.isCoveredBySelectedAncestor("Music", selected))
    }

    @Test
    fun planImport_preserves_relative_paths_and_hierarchy() {
        val root = MediaFolderTree.build(samples)
        val plans = MediaFolderTree.planImport(root, setOf("Movies/Anime", "Movies/Anime/Season1"))

        assertEquals(1, plans.size)
        val plan = plans.single()
        assertEquals("Movies/Anime", plan.sourcePath)
        assertEquals("Anime", plan.name)
        assertEquals(
            listOf(
                "Season1/ep2.mp4" to "Season1",
                "Season1/ep10.mp4" to "Season1",
                "trailer.mp4" to "",
            ),
            plan.items.map { it.relativePath to it.parentPath },
        )
    }

    @Test
    fun planImport_of_storage_root_keeps_top_level_directory_names() {
        val root = MediaFolderTree.build(samples)
        val plans = MediaFolderTree.planImport(root, setOf(""))

        assertEquals(1, plans.size)
        assertEquals(MediaFolderTree.STORAGE_ROOT_NAME, plans.single().name)
        assertEquals("", plans.single().sourcePath)
        val paths = plans.single().items.map { it.relativePath }.toSet()
        assertTrue("Movies/Anime/Season1/ep2.mp4" in paths)
        assertTrue("Music/song.mp3" in paths)
        assertTrue("root.mp4" in paths)
    }

    @Test
    fun countMediaInSubtree_avoids_double_counting_nested_selection() {
        val root = MediaFolderTree.build(samples)
        val count = MediaFolderTree.countMediaInSubtree(root, setOf("Movies/Anime", "Movies/Anime/Season1"))
        assertEquals(3, count)
    }

    @Test
    fun build_and_planImport_use_localized_root_name() {
        val root = MediaFolderTree.build(samples, rootName = "Internal storage")
        assertEquals("Internal storage", root.name)
        assertEquals("Internal storage", MediaFolderTree.breadcrumbs("", rootLabel = root.name).single().label)
        val plan = MediaFolderTree.planImport(root, setOf("")).single()
        assertEquals("Internal storage", plan.name)
    }
}
