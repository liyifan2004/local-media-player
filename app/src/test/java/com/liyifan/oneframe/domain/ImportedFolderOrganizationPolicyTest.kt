/*
[INPUT]: 依赖 JUnit 4；依赖主源码 domain.ImportedFolderOrganizationPolicy
[OUTPUT]: 导出 ImportedFolderOrganizationPolicyTest（pathKey 稳定性、按父路径分组、合并/拆分路径换算与直接子目录提取测试）
[POS]: domain 层已导入文件夹整理纯规则的单元测试。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

import com.liyifan.oneframe.testing.DomainStringsTestRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

class ImportedFolderOrganizationPolicyTest {
    @get:Rule
    val domainStringsRule = DomainStringsTestRule()

    @Test
    fun pathKey_is_stable_across_merge_and_split() {
        val original = ImportedFolderOrganizationPolicy.pathKey("Movies/A", "Season1/01.mp4")
        val merged = ImportedFolderOrganizationPolicy.mergedItemPaths(
            parentSourcePath = "Movies",
            childSourcePath = "Movies/A",
            relativePath = "Season1/01.mp4",
            parentPath = "Season1",
        )
        assertEquals("Movies/A/Season1/01.mp4", original)
        assertEquals("A/Season1/01.mp4" to "A/Season1", merged)
        assertEquals(
            original,
            ImportedFolderOrganizationPolicy.pathKey("Movies", merged.first),
        )
        val split = ImportedFolderOrganizationPolicy.splitItemPaths("A", merged.first, merged.second)
        assertEquals("Season1/01.mp4" to "Season1", split)
        assertEquals(
            original,
            ImportedFolderOrganizationPolicy.pathKey("Movies/A", split!!.first),
        )
    }

    @Test
    fun pathKey_handles_root_and_blank_segments() {
        assertEquals("a.mp4", ImportedFolderOrganizationPolicy.pathKey("", "/a.mp4"))
        assertEquals("Movies/a.mp4", ImportedFolderOrganizationPolicy.pathKey("/Movies/", "a.mp4"))
        assertEquals("内部存储", ImportedFolderOrganizationPolicy.mergeTargetName(""))
        assertEquals("Movies", ImportedFolderOrganizationPolicy.mergeTargetName("/Movies/"))
    }

    @Test
    fun groupIndices_groups_siblings_by_parent_and_preserves_order() {
        val groups = ImportedFolderOrganizationPolicy.groupIndices(
            listOf("Movies/A", "Music/Rock", "Movies/B", "Downloads", "Movies/A/Deep"),
        )
        assertEquals(listOf("Movies", "Music", "", "Movies/A"), groups.map { it.parentPath })
        assertEquals(listOf(0, 2), groups.first().indices)
        assertEquals(listOf(1), groups[1].indices)
        assertEquals(listOf(3), groups[2].indices)
        assertEquals(listOf(4), groups.last().indices)
    }

    @Test
    fun direct_child_subfolder_names_extracts_first_segment_and_sorts_naturally() {
        val names = ImportedFolderOrganizationPolicy.directChildSubfolderNames(
            listOf("第10集/01.mp4", "第2集/01.mp4", "root.mp4", "第2集/extra/02.mp4"),
        )
        assertEquals(listOf("第2集", "第10集"), names)
        assertNull(ImportedFolderOrganizationPolicy.splitItemPaths("A", "root.mp4", ""))
        assertNull(ImportedFolderOrganizationPolicy.splitItemPaths("A", "A", "A"))
    }

    @Test
    fun mergeTargetName_uses_localized_root_name_for_empty_parent() {
        assertEquals(
            "Internal storage",
            ImportedFolderOrganizationPolicy.mergeTargetName("", rootName = "Internal storage"),
        )
        assertEquals("Movies", ImportedFolderOrganizationPolicy.mergeTargetName("/Movies/", rootName = "Internal storage"))
    }
}
