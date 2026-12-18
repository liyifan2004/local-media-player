/*
[INPUT]: 依赖 JUnit 4；依赖主源码 domain.ImportedFolderMarkerPolicy、ImportedFolderStatus
[OUTPUT]: 导出 ImportedFolderMarkerPolicyTest（已导入标记状态判定与文案的单元测试）
[POS]: domain 层导入标记规则的单元测试。锁定 EXACT、ANCESTOR_IMPORTED、NONE、相似前缀目录、根目录、首尾斜杠、多层子目录、多个已导入文件夹与大小写敏感行为。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

import com.liyifan.oneframe.testing.DomainStringsTestRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

class ImportedFolderMarkerPolicyTest {
    @get:Rule
    val domainStringsRule = DomainStringsTestRule()

    @Test
    fun exact_path_is_imported() {
        assertEquals(
            ImportedFolderStatus.EXACT,
            ImportedFolderMarkerPolicy.importedStatus("Movies", setOf("Movies")),
        )
        assertEquals(
            ImportedFolderStatus.EXACT,
            ImportedFolderMarkerPolicy.importedStatus("Movies/Anime/Season1", setOf("Movies/Anime/Season1")),
        )
    }

    @Test
    fun descendant_of_imported_folder_is_ancestor_imported() {
        assertEquals(
            ImportedFolderStatus.ANCESTOR_IMPORTED,
            ImportedFolderMarkerPolicy.importedStatus("Movies/Anime", setOf("Movies")),
        )
        assertEquals(
            ImportedFolderStatus.ANCESTOR_IMPORTED,
            ImportedFolderMarkerPolicy.importedStatus("Movies/Anime/Season1", setOf("Movies")),
        )
    }

    @Test
    fun similar_prefix_directory_is_not_matched() {
        assertEquals(
            ImportedFolderStatus.NONE,
            ImportedFolderMarkerPolicy.importedStatus("Movies2", setOf("Movies")),
        )
        assertEquals(
            ImportedFolderStatus.NONE,
            ImportedFolderMarkerPolicy.importedStatus("Movies2/Sub", setOf("Movies")),
        )
        assertEquals(
            ImportedFolderStatus.EXACT,
            ImportedFolderMarkerPolicy.importedStatus("Movies2", setOf("Movies2")),
        )
    }

    @Test
    fun unrelated_and_ancestor_of_imported_path_are_not_marked() {
        assertEquals(
            ImportedFolderStatus.NONE,
            ImportedFolderMarkerPolicy.importedStatus("Music", setOf("Movies")),
        )
        assertEquals(
            ImportedFolderStatus.NONE,
            ImportedFolderMarkerPolicy.importedStatus("Movies", setOf("Movies/Anime")),
        )
    }

    @Test
    fun root_imported_marks_every_subpath_as_ancestor_imported() {
        assertEquals(
            ImportedFolderStatus.EXACT,
            ImportedFolderMarkerPolicy.importedStatus("", setOf("")),
        )
        assertEquals(
            ImportedFolderStatus.ANCESTOR_IMPORTED,
            ImportedFolderMarkerPolicy.importedStatus("Movies", setOf("")),
        )
        assertEquals(
            ImportedFolderStatus.ANCESTOR_IMPORTED,
            ImportedFolderMarkerPolicy.importedStatus("Movies/Anime", setOf("")),
        )
    }

    @Test
    fun leading_and_trailing_slashes_are_normalized() {
        assertEquals(
            ImportedFolderStatus.EXACT,
            ImportedFolderMarkerPolicy.importedStatus("Movies", setOf("/Movies/")),
        )
        assertEquals(
            ImportedFolderStatus.EXACT,
            ImportedFolderMarkerPolicy.importedStatus("/Movies/", setOf("Movies")),
        )
        assertEquals(
            ImportedFolderStatus.ANCESTOR_IMPORTED,
            ImportedFolderMarkerPolicy.importedStatus("/Movies/Anime/", setOf("Movies/")),
        )
    }

    @Test
    fun multiple_imported_folders_are_all_considered() {
        val imported = setOf("Movies", "Music/Albums")
        assertEquals(
            ImportedFolderStatus.EXACT,
            ImportedFolderMarkerPolicy.importedStatus("Movies", imported),
        )
        assertEquals(
            ImportedFolderStatus.ANCESTOR_IMPORTED,
            ImportedFolderMarkerPolicy.importedStatus("Music/Albums/Live", imported),
        )
        assertEquals(
            ImportedFolderStatus.NONE,
            ImportedFolderMarkerPolicy.importedStatus("Music", imported),
        )
        assertEquals(
            ImportedFolderStatus.NONE,
            ImportedFolderMarkerPolicy.importedStatus("Downloads", imported),
        )
    }

    @Test
    fun empty_imported_set_marks_nothing() {
        assertEquals(
            ImportedFolderStatus.NONE,
            ImportedFolderMarkerPolicy.importedStatus("Movies", emptySet()),
        )
    }

    @Test
    fun matching_is_case_sensitive_like_import_plan() {
        assertEquals(
            ImportedFolderStatus.NONE,
            ImportedFolderMarkerPolicy.importedStatus("movies", setOf("Movies")),
        )
        assertEquals(
            ImportedFolderStatus.NONE,
            ImportedFolderMarkerPolicy.importedStatus("Movies/Anime", setOf("movies")),
        )
    }

    @Test
    fun labels_map_status_to_user_facing_text() {
        assertEquals("已导入", ImportedFolderMarkerPolicy.label(ImportedFolderStatus.EXACT))
        assertEquals("已包含在已导入中", ImportedFolderMarkerPolicy.label(ImportedFolderStatus.ANCESTOR_IMPORTED))
        assertNull(ImportedFolderMarkerPolicy.label(ImportedFolderStatus.NONE))
    }
}
