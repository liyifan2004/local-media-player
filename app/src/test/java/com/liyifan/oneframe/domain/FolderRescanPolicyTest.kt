/*
[INPUT]: 依赖 JUnit 4；依赖主源码 domain.FolderRescanPolicy、MediaFolderTree、MediaCandidate、MediaType、ImportSummary
[OUTPUT]: 导出 FolderRescanPolicyTest（单文件夹重新扫描计划构建、失效条目筛选与结果文案测试）
[POS]: domain 层重新扫描规则的单元测试。锁定精确目录匹配、子目录递归、相似前缀排除、空候选、斜杠与大小写规范化及与首次导入计划一致的路径计算，以及重扫后失效条目识别（含扫描结果为空时全部失效）。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

import org.junit.Rule
import com.liyifan.oneframe.testing.DomainStringsTestRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FolderRescanPolicyTest {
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
        candidate("ep2.mp4", "Movies/Anime/Season1"),
        candidate("ep10.mp4", "Movies/Anime/Season1"),
        candidate("trailer.mp4", "Movies/Anime"),
        candidate("other.mp4", "Movies2"),
        candidate("song.mp3", "Music", MediaType.AUDIO),
        candidate("root.mp4", ""),
    )

    @Test
    fun buildPlan_matches_exact_directory_without_parent_media() {
        val plan = FolderRescanPolicy.buildPlan("Movies/Anime/Season1", "Season1", samples)

        assertEquals("Movies/Anime/Season1", plan?.sourcePath)
        assertEquals("Season1", plan?.name)
        assertEquals(listOf("ep2.mp4", "ep10.mp4"), plan?.items?.map { it.fileName })
        assertEquals(listOf("", ""), plan?.items?.map { it.parentPath })
    }

    @Test
    fun buildPlan_recurses_into_subdirectories_with_relative_paths() {
        val plan = FolderRescanPolicy.buildPlan("Movies/Anime", "Anime", samples)

        assertEquals(
            listOf(
                "Season1/ep2.mp4" to "Season1",
                "Season1/ep10.mp4" to "Season1",
                "trailer.mp4" to "",
            ),
            plan?.items?.map { it.relativePath to it.parentPath },
        )
        assertEquals(
            listOf("ep2.mp4", "ep10.mp4", "trailer.mp4"),
            plan?.items?.map { it.fileName },
        )
    }

    @Test
    fun buildPlan_excludes_similar_prefix_directory() {
        val plan = FolderRescanPolicy.buildPlan("Movies", "Movies", samples)

        assertEquals(
            listOf("Anime/Season1/ep2.mp4", "Anime/Season1/ep10.mp4", "Anime/trailer.mp4"),
            plan?.items?.map { it.relativePath },
        )
        assertEquals("Movies", plan?.sourcePath)
        assertNull(FolderRescanPolicy.buildPlan("Movie", "Movie", samples))
    }

    @Test
    fun buildPlan_handles_storage_root_path() {
        val plan = FolderRescanPolicy.buildPlan("", "内部存储", samples)

        assertEquals("", plan?.sourcePath)
        assertEquals(MediaFolderTree.STORAGE_ROOT_NAME, plan?.name)
        assertEquals(
            setOf(
                "Movies/Anime/Season1/ep2.mp4",
                "Movies/Anime/Season1/ep10.mp4",
                "Movies/Anime/trailer.mp4",
                "Movies2/other.mp4",
                "Music/song.mp3",
                "root.mp4",
            ),
            plan?.items?.map { it.relativePath }?.toSet(),
        )
    }

    @Test
    fun buildPlan_returns_null_without_matching_candidates() {
        assertNull(FolderRescanPolicy.buildPlan("Movies", "Movies", emptyList()))
        assertNull(
            FolderRescanPolicy.buildPlan(
                "Movies",
                "Movies",
                listOf(candidate("song.mp3", "Music", MediaType.AUDIO)),
            ),
        )
        assertNull(
            FolderRescanPolicy.buildPlan(
                "Deleted",
                "Deleted",
                listOf(candidate("other.mp4", "Movies")),
            ),
        )
    }

    @Test
    fun buildPlan_normalizes_leading_and_trailing_slashes() {
        val candidates = listOf(
            candidate("inside.mp4", "/Movies/Anime/"),
            candidate("nested.mp4", "Movies/Anime/Season1/"),
        )

        val plan = FolderRescanPolicy.buildPlan("/Movies/Anime/", "Anime", candidates)

        assertEquals("Movies/Anime", plan?.sourcePath)
        assertEquals(
            listOf("inside.mp4" to "", "Season1/nested.mp4" to "Season1"),
            plan?.items?.map { it.relativePath to it.parentPath },
        )
    }

    @Test
    fun buildPlan_is_case_sensitive_consistent_with_import_tree() {
        val candidates = listOf(candidate("inside.mp4", "movies/Anime"))

        assertNull(FolderRescanPolicy.buildPlan("Movies", "Movies", candidates))
        val plan = FolderRescanPolicy.buildPlan("movies", "movies", candidates)
        assertEquals(listOf("Anime/inside.mp4"), plan?.items?.map { it.relativePath })
    }

    @Test
    fun buildPlan_reuses_imported_name_and_falls_back_to_path_leaf() {
        val plan = FolderRescanPolicy.buildPlan("Movies/Anime", "自定义名称", samples)
        assertEquals("自定义名称", plan?.name)

        val fallback = FolderRescanPolicy.buildPlan("Movies/Anime", " ", samples)
        assertEquals("Anime", fallback?.name)
    }

    @Test
    fun buildPlan_matches_first_import_plan_paths() {
        val root = MediaFolderTree.build(samples)
        val firstImport = MediaFolderTree.planImport(root, setOf("Movies/Anime")).single()
        val rescan = FolderRescanPolicy.buildPlan("Movies/Anime", "Anime", samples)

        assertEquals(firstImport.sourcePath, rescan?.sourcePath)
        assertEquals(firstImport.name, rescan?.name)
        assertEquals(firstImport.items, rescan?.items)
    }

    @Test
    fun resultMessage_reports_added_count_or_up_to_date() {
        assertEquals(
            "扫描完成：新增 3 个媒体文件",
            FolderRescanPolicy.resultMessage(
                ImportSummary(
                    foldersImported = 0,
                    foldersReused = 1,
                    filesImported = 3,
                    filesSkipped = 2,
                ),
            ),
        )
        assertEquals(
            FolderRescanPolicy.MESSAGE_UP_TO_DATE,
            FolderRescanPolicy.resultMessage(
                ImportSummary(
                    foldersImported = 0,
                    foldersReused = 1,
                    filesImported = 0,
                    filesSkipped = 2,
                ),
            ),
        )
    }

    @Test
    fun staleMediaIds_marks_unscanned_existing_entries_and_all_when_scan_is_empty() {
        val existing = listOf(
            ExistingMediaIdentity(id = 1L, relativePath = "ep1.mp4"),
            ExistingMediaIdentity(id = 2L, relativePath = "ep2.mp4"),
            ExistingMediaIdentity(id = 3L, relativePath = "Season1/ep3.mp4"),
        )

        assertEquals(
            listOf(2L),
            FolderRescanPolicy.staleMediaIds(existing, setOf("ep1.mp4", "Season1/ep3.mp4")),
        )
        assertEquals(
            listOf(1L, 2L, 3L),
            FolderRescanPolicy.staleMediaIds(existing, emptySet()),
        )
        assertEquals(
            emptyList<Long>(),
            FolderRescanPolicy.staleMediaIds(existing, existing.map { it.relativePath }.toSet()),
        )
        assertEquals(
            emptyList<Long>(),
            FolderRescanPolicy.staleMediaIds(emptyList(), emptySet()),
        )
    }
}
