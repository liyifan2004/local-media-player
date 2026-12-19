/*
[INPUT]: 依赖 JUnit 4 与主源码 domain（SubtitleAutoMatchCandidate、SubtitleAutoMatchPolicy、SubtitleAutoMatchSkipReason、SubtitleAutoMatchSelection）
[OUTPUT]: 导出 SubtitleAutoMatchPolicyTest（同名匹配大小写不敏感、语言/标记后缀与扩展名白名单、字幕/歌词分池、语言后缀与 srt 优先级、顺序无关确定性、跳过原因、mediaStem、存储根相对目录键/合成、SAF 目录树根提取与树内相对层级、文件名列表筛选与平台扫描能力矩阵测试）
[POS]: domain 层同目录同名字幕/歌词自动匹配纯规则单元测试。锁定媒体主干去扩展名、语言后缀识别、标记后缀容忍、字幕 srt 优先与语言后缀优先、存储根相对目录键比较（根目录空键仅匹配根目录、空白候选目录拒绝）、路径规范化与 sourcePath+parentPath 合成、SAF 授权树文档 ID 卷前缀剥离与媒体目录在树内/树外判定、selectFromFileNames 复用 select、目录扫描平台能力（MediaStore 仅 API ≤ 29、SAF 授权树仅 API ≥ 30）、非法候选跳过原因及确定性排序。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SubtitleAutoMatchPolicyTest {
    private fun candidate(
        fileName: String,
        relativePath: String = "Movies",
        uri: String = "content://media/external/file/$fileName",
    ) = SubtitleAutoMatchCandidate(uri = uri, fileName = fileName, relativePath = relativePath)

    @Test
    fun select_matches_plain_same_name_subtitle_and_lyrics() {
        val selection = SubtitleAutoMatchPolicy.select(
            mediaFileName = "Movie.mkv",
            mediaRelativePath = "Movies",
            candidates = listOf(candidate("Movie.srt"), candidate("Movie.lrc")),
        )
        assertEquals("Movie.srt", selection.subtitle?.fileName)
        assertEquals("Movie.lrc", selection.lyrics?.fileName)
        assertTrue(selection.skipped.isEmpty())
    }

    @Test
    fun select_is_case_insensitive_and_accepts_language_and_marker_suffixes() {
        val accepted = listOf(
            "MOVIE.SRT",
            "movie.zh.srt",
            "movie.chs.forced.srt",
            "movie.zh-Hans.srt",
            "movie.zh-CN.forced.srt",
            "movie.en.sdh.srt",
            "movie.forced.ass",
            "movie.sdh.vtt",
            "movie.zh.ttml",
        )
        accepted.forEach { fileName ->
            val selection = SubtitleAutoMatchPolicy.select(
                mediaFileName = "movie.mkv",
                mediaRelativePath = "Movies",
                candidates = listOf(candidate(fileName)),
            )
            assertEquals("应匹配 $fileName", fileName, selection.subtitle?.fileName)
            assertTrue("匹配候选不应被跳过：$fileName", selection.skipped.isEmpty())
        }
    }

    @Test
    fun select_prefers_language_suffix_then_srt_then_deterministic_name() {
        val languageFirst = SubtitleAutoMatchPolicy.select(
            mediaFileName = "movie.mkv",
            mediaRelativePath = "Movies",
            candidates = listOf(
                candidate("movie.srt"),
                candidate("movie.zh.ass"),
                candidate("movie.zh.ttml"),
                candidate("movie.en.sdh.srt"),
                candidate("movie.vtt"),
            ),
        )
        assertEquals("movie.en.sdh.srt", languageFirst.subtitle?.fileName)

        val srtFirst = SubtitleAutoMatchPolicy.select(
            mediaFileName = "movie.mkv",
            mediaRelativePath = "Movies",
            candidates = listOf(
                candidate("movie.zh.ttml"),
                candidate("movie.zh.ssa"),
                candidate("movie.zh.vtt"),
                candidate("movie.zh.ass"),
                candidate("movie.zh.srt"),
            ),
        )
        assertEquals("movie.zh.srt", srtFirst.subtitle?.fileName)

        val plainSrtFirst = SubtitleAutoMatchPolicy.select(
            mediaFileName = "movie.mkv",
            mediaRelativePath = "Movies",
            candidates = listOf(
                candidate("movie.ttml"),
                candidate("movie.vtt"),
                candidate("movie.ass"),
                candidate("movie.ssa"),
                candidate("movie.srt"),
            ),
        )
        assertEquals("movie.srt", plainSrtFirst.subtitle?.fileName)

        val markerBeforePlain = SubtitleAutoMatchPolicy.select(
            mediaFileName = "movie.mkv",
            mediaRelativePath = "Movies",
            candidates = listOf(candidate("movie.srt"), candidate("movie.forced.ass")),
        )
        assertEquals("movie.forced.ass", markerBeforePlain.subtitle?.fileName)

        val nameTieBreak = SubtitleAutoMatchPolicy.select(
            mediaFileName = "movie.mkv",
            mediaRelativePath = "Movies",
            candidates = listOf(
                candidate("movie.zh.srt", uri = "content://media/external/file/2"),
                candidate("movie.en.srt", uri = "content://media/external/file/1"),
            ),
        )
        assertEquals("movie.en.srt", nameTieBreak.subtitle?.fileName)

        val uriTieBreak = SubtitleAutoMatchPolicy.select(
            mediaFileName = "movie.mkv",
            mediaRelativePath = "Movies",
            candidates = listOf(
                candidate("movie.zh.srt", uri = "content://media/external/file/b"),
                candidate("movie.zh.srt", uri = "content://media/external/file/a"),
            ),
        )
        assertEquals("content://media/external/file/a", uriTieBreak.subtitle?.uri)
    }

    @Test
    fun select_order_independent_for_identical_candidate_sets() {
        val candidates = listOf(
            candidate("movie.zh.srt"),
            candidate("movie.en.srt"),
            candidate("movie.srt"),
            candidate("movie.zh.ass"),
        )
        val forward = SubtitleAutoMatchPolicy.select("movie.mkv", "Movies", candidates)
        val reversed = SubtitleAutoMatchPolicy.select("movie.mkv", "Movies", candidates.reversed())
        assertEquals(forward.subtitle, reversed.subtitle)
        assertEquals(forward.skipped, reversed.skipped)
    }

    @Test
    fun select_splits_subtitles_and_lyrics_and_skips_unsupported_extensions() {
        val selection = SubtitleAutoMatchPolicy.select(
            mediaFileName = "song.flac",
            mediaRelativePath = "Music",
            candidates = listOf(
                candidate("song.srt", relativePath = "Music"),
                candidate("song.zh.lrc", relativePath = "Music"),
                candidate("song.txt", relativePath = "Music"),
                candidate("song.webvtt", relativePath = "Music"),
                candidate("song.xml", relativePath = "Music"),
            ),
        )
        assertEquals("song.srt", selection.subtitle?.fileName)
        assertEquals("song.zh.lrc", selection.lyrics?.fileName)
        assertEquals(3, selection.skipped.size)
        assertTrue(
            selection.skipped.all { it.reason == SubtitleAutoMatchSkipReason.UNSUPPORTED_EXTENSION },
        )
    }

    @Test
    fun select_rejects_different_media_names_and_unrecognized_suffixes() {
        val names = listOf(
            "movie2.srt",
            "movie.extra.srt",
            "movie.2024.srt",
            "movie.zh.extra.srt",
            "movie.zh..srt",
        )
        val selection = SubtitleAutoMatchPolicy.select(
            mediaFileName = "movie.mkv",
            mediaRelativePath = "Movies",
            candidates = names.map { candidate(it) },
        )
        assertNull(selection.subtitle)
        assertEquals(names.size, selection.skipped.size)
        assertTrue(
            selection.skipped.all { it.reason == SubtitleAutoMatchSkipReason.NOT_SAME_NAME },
        )
    }

    @Test
    fun select_reports_directory_mismatch_using_shared_directory_keys() {
        val selection = SubtitleAutoMatchPolicy.select(
            mediaFileName = "movie.mkv",
            mediaRelativePath = "Movies/A/",
            candidates = listOf(
                candidate("movie.srt", relativePath = "Movies/A"),
                candidate("movie.ass", relativePath = "Movies/B"),
                candidate("movie.vtt", relativePath = ""),
                candidate("movie.lrc", relativePath = "/movies/a/"),
            ),
        )
        assertEquals("movie.srt", selection.subtitle?.fileName)
        assertEquals("movie.lrc", selection.lyrics?.fileName)
        assertEquals(2, selection.skipped.size)
        assertEquals(
            listOf("movie.ass", "movie.vtt"),
            selection.skipped.map { it.candidate.fileName },
        )
        assertTrue(
            selection.skipped.all { it.reason == SubtitleAutoMatchSkipReason.DIRECTORY_MISMATCH },
        )
    }

    @Test
    fun storage_relative_directory_combines_folder_and_parent_path_with_root_handling() {
        assertEquals("Show/Season 1", SubtitleAutoMatchPolicy.storageRelativeDirectory("Show", "Season 1"))
        assertEquals("Show", SubtitleAutoMatchPolicy.storageRelativeDirectory("Show", ""))
        assertEquals("Season 1", SubtitleAutoMatchPolicy.storageRelativeDirectory("", "Season 1"))
        assertEquals("", SubtitleAutoMatchPolicy.storageRelativeDirectory("", ""))
        assertEquals("Movies/Show", SubtitleAutoMatchPolicy.storageRelativeDirectory("/Movies/", "Show/"))
        assertEquals("", SubtitleAutoMatchPolicy.storageRelativeDirectory("/", "."))
        assertEquals("Show", SubtitleAutoMatchPolicy.storageRelativeDirectory("Show\\", ""))
    }

    @Test
    fun directory_key_normalizes_slashes_and_case_and_root_matches_only_root() {
        assertEquals("", SubtitleAutoMatchPolicy.normalizeDirectory(""))
        assertEquals("", SubtitleAutoMatchPolicy.normalizeDirectory("/"))
        assertEquals("", SubtitleAutoMatchPolicy.normalizeDirectory(" . "))
        assertEquals("Movies/Season 1", SubtitleAutoMatchPolicy.normalizeDirectory("/Movies//Season 1/"))
        assertEquals("movies/season 1", SubtitleAutoMatchPolicy.directoryKey("\\Movies\\Season 1\\"))
        assertEquals("", SubtitleAutoMatchPolicy.directoryKey(""))

        val rootSelection = SubtitleAutoMatchPolicy.select(
            mediaFileName = "ep1.mkv",
            mediaRelativePath = "",
            candidates = listOf(
                candidate("ep1.srt", relativePath = ""),
                candidate("ep1.ass", relativePath = "Show"),
            ),
        )
        assertEquals("ep1.srt", rootSelection.subtitle?.fileName)
        assertEquals(1, rootSelection.skipped.size)
        assertEquals(
            SubtitleAutoMatchSkipReason.DIRECTORY_MISMATCH,
            rootSelection.skipped.single().reason,
        )
    }

    @Test
    fun select_matches_real_storage_relative_directory_from_import_folder_and_parent_path() {
        val directory = SubtitleAutoMatchPolicy.storageRelativeDirectory("", "Show")
        val selection = SubtitleAutoMatchPolicy.select(
            mediaFileName = "ep1.mkv",
            mediaRelativePath = directory,
            candidates = listOf(
                candidate("ep1.srt", relativePath = "Show/"),
                candidate("ep1.lrc", relativePath = "Show"),
            ),
        )
        assertEquals("ep1.srt", selection.subtitle?.fileName)
        assertEquals("ep1.lrc", selection.lyrics?.fileName)
        assertTrue(selection.skipped.isEmpty())

        val nestedDirectory = SubtitleAutoMatchPolicy.storageRelativeDirectory("Movies", "Season 1")
        val nested = SubtitleAutoMatchPolicy.select(
            mediaFileName = "ep1.mkv",
            mediaRelativePath = nestedDirectory,
            candidates = listOf(candidate("ep1.zh.srt", relativePath = "Movies/Season 1/")),
        )
        assertEquals("ep1.zh.srt", nested.subtitle?.fileName)
    }

    @Test
    fun directory_scan_supported_only_through_api_29() {
        assertTrue(SubtitleAutoMatchPolicy.isSubtitleDirectoryScanSupported(26))
        assertTrue(SubtitleAutoMatchPolicy.isSubtitleDirectoryScanSupported(28))
        assertTrue(SubtitleAutoMatchPolicy.isSubtitleDirectoryScanSupported(29))
        assertFalse(SubtitleAutoMatchPolicy.isSubtitleDirectoryScanSupported(30))
        assertFalse(SubtitleAutoMatchPolicy.isSubtitleDirectoryScanSupported(33))
        assertFalse(SubtitleAutoMatchPolicy.isSubtitleDirectoryScanSupported(35))
    }

    @Test
    fun select_reports_missing_media_name_empty_file_name_and_bad_extension_candidates() {
        val missingMedia = SubtitleAutoMatchPolicy.select(
            mediaFileName = "",
            mediaRelativePath = "Movies",
            candidates = listOf(candidate("movie.srt")),
        )
        assertNull(missingMedia.subtitle)
        assertEquals(
            SubtitleAutoMatchSkipReason.MISSING_MEDIA_NAME,
            missingMedia.skipped.single().reason,
        )

        val badCandidates = listOf(
            candidate(""),
            candidate(".srt"),
            candidate("movie"),
            candidate("movie.srt."),
        )
        val selection = SubtitleAutoMatchPolicy.select(
            mediaFileName = "movie.mkv",
            mediaRelativePath = "Movies",
            candidates = badCandidates,
        )
        assertNull(selection.subtitle)
        assertEquals(
            listOf(
                SubtitleAutoMatchSkipReason.EMPTY_FILE_NAME,
                SubtitleAutoMatchSkipReason.UNSUPPORTED_EXTENSION,
                SubtitleAutoMatchSkipReason.UNSUPPORTED_EXTENSION,
                SubtitleAutoMatchSkipReason.UNSUPPORTED_EXTENSION,
            ),
            selection.skipped.map { it.reason },
        )
    }

    @Test
    fun select_accepts_candidate_file_name_with_directory_prefix() {
        val selection = SubtitleAutoMatchPolicy.select(
            mediaFileName = "Movies/Movie.mkv",
            mediaRelativePath = "Movies",
            candidates = listOf(candidate("Movies/Movie.zh.ass", relativePath = "Movies")),
        )
        assertEquals("Movies/Movie.zh.ass", selection.subtitle?.fileName)
        assertTrue(selection.skipped.isEmpty())
    }

    @Test
    fun media_stem_strips_directories_and_extension() {
        assertEquals("Movie.2024", SubtitleAutoMatchPolicy.mediaStem("Movies/Movie.2024.mkv"))
        assertEquals("movie", SubtitleAutoMatchPolicy.mediaStem("movie.mkv"))
        assertEquals("movie", SubtitleAutoMatchPolicy.mediaStem("movie"))
        assertEquals("", SubtitleAutoMatchPolicy.mediaStem(".hidden"))
        assertEquals("", SubtitleAutoMatchPolicy.mediaStem(""))
    }

    @Test
    fun tree_root_directory_extracts_storage_relative_path_from_document_id() {
        assertEquals("Movies/Season 1", SubtitleAutoMatchPolicy.treeRootDirectory("primary:Movies/Season 1"))
        assertEquals("", SubtitleAutoMatchPolicy.treeRootDirectory("primary:"))
        assertEquals("Music/Album", SubtitleAutoMatchPolicy.treeRootDirectory("1234-5678:Music/Album/"))
        assertEquals("Movies", SubtitleAutoMatchPolicy.treeRootDirectory("/Movies/"))
        assertEquals("", SubtitleAutoMatchPolicy.treeRootDirectory("primary:/"))
        assertEquals("", SubtitleAutoMatchPolicy.treeRootDirectory(""))
    }

    @Test
    fun relative_directory_within_tree_matches_covered_paths_and_rejects_outside() {
        assertEquals("", SubtitleAutoMatchPolicy.relativeDirectoryWithinTree("Movies", "Movies"))
        assertEquals("", SubtitleAutoMatchPolicy.relativeDirectoryWithinTree("Movies/Season 1", "movies/season 1"))
        assertEquals("Season 1", SubtitleAutoMatchPolicy.relativeDirectoryWithinTree("Movies/Season 1", "Movies"))
        assertEquals("Season 1/Sub", SubtitleAutoMatchPolicy.relativeDirectoryWithinTree("Movies/Season 1/Sub", "Movies"))
        assertEquals("Movies/Season 1", SubtitleAutoMatchPolicy.relativeDirectoryWithinTree("Movies/Season 1", ""))
        assertEquals("", SubtitleAutoMatchPolicy.relativeDirectoryWithinTree("", ""))
        assertNull(SubtitleAutoMatchPolicy.relativeDirectoryWithinTree("Movies/Season 1", "Music"))
        assertNull(SubtitleAutoMatchPolicy.relativeDirectoryWithinTree("Movies", "Movies/Season 1"))
        assertNull(SubtitleAutoMatchPolicy.relativeDirectoryWithinTree("Movies2", "Movie"))
        assertNull(SubtitleAutoMatchPolicy.relativeDirectoryWithinTree("Movies", "Movies2"))
        assertNull(SubtitleAutoMatchPolicy.relativeDirectoryWithinTree("", "Movies"))
    }

    @Test
    fun primary_volume_tree_gate_accepts_only_primary_or_prefixless_document_ids() {
        assertTrue(SubtitleAutoMatchPolicy.isPrimaryVolumeTree("primary:Movies"))
        assertTrue(SubtitleAutoMatchPolicy.isPrimaryVolumeTree("PRIMARY:Movies"))
        assertTrue(SubtitleAutoMatchPolicy.isPrimaryVolumeTree("/Movies"))
        assertTrue(SubtitleAutoMatchPolicy.isPrimaryVolumeTree(""))
        assertFalse(SubtitleAutoMatchPolicy.isPrimaryVolumeTree("1234-5678:Music"))
        assertFalse(SubtitleAutoMatchPolicy.isPrimaryVolumeTree("downloads:Download"))
    }

    @Test
    fun select_from_file_names_reuses_policy_ranking_and_reports_skips() {
        val selection = SubtitleAutoMatchPolicy.selectFromFileNames(
            mediaFileName = "ep1.mkv",
            mediaRelativePath = "Show/Season 1",
            fileNames = listOf(
                "ep1.ttml",
                "ep1.zh.srt",
                "ep1.en.srt",
                "ep1.lrc",
                "ep1.en.lrc",
                "ep1.txt",
                "ep2.srt",
                ".hidden",
            ),
        )
        assertEquals("ep1.en.srt", selection.subtitle?.fileName)
        assertEquals("ep1.en.lrc", selection.lyrics?.fileName)
        assertEquals(
            listOf("ep1.txt", "ep2.srt", ".hidden"),
            selection.skipped.map { skipped -> skipped.candidate.fileName },
        )
        assertEquals(
            listOf(
                SubtitleAutoMatchSkipReason.UNSUPPORTED_EXTENSION,
                SubtitleAutoMatchSkipReason.NOT_SAME_NAME,
                SubtitleAutoMatchSkipReason.UNSUPPORTED_EXTENSION,
            ),
            selection.skipped.map { skipped -> skipped.reason },
        )

        val reversed = SubtitleAutoMatchPolicy.selectFromFileNames(
            mediaFileName = "ep1.mkv",
            mediaRelativePath = "Show/Season 1",
            fileNames = listOf(".hidden", "ep2.srt", "ep1.txt", "ep1.en.lrc", "ep1.lrc", "ep1.en.srt", "ep1.zh.srt", "ep1.ttml"),
        )
        assertEquals(selection.subtitle, reversed.subtitle)
        assertEquals(selection.lyrics, reversed.lyrics)

        val emptyNames = SubtitleAutoMatchPolicy.selectFromFileNames("ep1.mkv", "Show", emptyList())
        assertNull(emptyNames.subtitle)
        assertNull(emptyNames.lyrics)
        assertTrue(emptyNames.skipped.isEmpty())
    }

    @Test
    fun authorized_tree_scan_supported_only_from_api_30() {
        assertFalse(SubtitleAutoMatchPolicy.isAuthorizedTreeScanSupported(26))
        assertFalse(SubtitleAutoMatchPolicy.isAuthorizedTreeScanSupported(29))
        assertTrue(SubtitleAutoMatchPolicy.isAuthorizedTreeScanSupported(30))
        assertTrue(SubtitleAutoMatchPolicy.isAuthorizedTreeScanSupported(35))
    }
}
