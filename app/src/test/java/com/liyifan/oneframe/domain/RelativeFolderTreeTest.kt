/*
[INPUT]: 依赖 JUnit 4；依赖主源码 domain.RelativeFolderTree
[OUTPUT]: 导出 RelativeFolderTreeTest（已导入文件夹内的子目录计算、isWithinDirectory 子树归属与管理路径测试）
[POS]: domain 层目录浏览规则的单元测试。覆盖无直属文件的中间目录、递归媒体数与自然排序。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RelativeFolderTreeTest {
    private val parentPaths = listOf(
        "",
        "Season1",
        "Season1/Extras",
        "Season10",
        "Season2",
        "Season2/Extras/Deleted",
    )

    @Test
    fun isWithinDirectory_matches_self_descendants_and_root() {
        assertTrue(RelativeFolderTree.isWithinDirectory("Season1", "Season1"))
        assertTrue(RelativeFolderTree.isWithinDirectory("Season1/Extras", "Season1"))
        assertTrue(RelativeFolderTree.isWithinDirectory("/Season1/Extras/", "Season1"))
        assertTrue(RelativeFolderTree.isWithinDirectory("Season1", ""))
        assertTrue(RelativeFolderTree.isWithinDirectory("", ""))
        assertFalse(RelativeFolderTree.isWithinDirectory("Season10", "Season1"))
        assertFalse(RelativeFolderTree.isWithinDirectory("Season2", "Season1"))
        assertFalse(RelativeFolderTree.isWithinDirectory("", "Season1"))
    }

    @Test
    fun childDirectories_of_root_returns_immediate_children_with_recursive_counts() {
        val children = RelativeFolderTree.childDirectories(parentPaths, "")
        assertEquals(listOf("Season1", "Season2", "Season10"), children.map { it.name })

        val season1 = children.first()
        assertEquals("Season1", season1.path)
        assertEquals(2, season1.mediaCount)
        assertEquals(1, season1.subfolderCount)

        val season2 = children.first { it.name == "Season2" }
        assertEquals(2, season2.mediaCount)
        assertEquals(2, season2.subfolderCount)
    }

    @Test
    fun childDirectories_includes_intermediate_directory_with_no_direct_files() {
        val children = RelativeFolderTree.childDirectories(parentPaths, "Season2")
        assertEquals(listOf("Extras"), children.map { it.name })
        val extras = children.single()
        assertEquals("Season2/Extras", extras.path)
        assertEquals(1, extras.mediaCount)
        assertEquals(1, extras.subfolderCount)
    }

    @Test
    fun childDirectories_returns_empty_when_no_deeper_directories() {
        assertEquals(
            emptyList<FolderDirectoryNode>(),
            RelativeFolderTree.childDirectories(parentPaths, "Season1/Extras"),
        )
    }

    @Test
    fun parentDirectory_steps_up_one_level() {
        assertEquals("Season1", RelativeFolderTree.parentDirectory("Season1/Extras"))
        assertEquals("", RelativeFolderTree.parentDirectory("Season1"))
        assertEquals("", RelativeFolderTree.parentDirectory(""))
    }
}
