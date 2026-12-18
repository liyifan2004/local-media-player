/*
[INPUT]: 依赖 JUnit 4 与主源码 domain（SubtitleAutoMatchCandidate、SubtitleAutoMatchPolicy、SubtitleAutoMatchSkipReason、SubtitleAutoMatchSelection）
[OUTPUT]: 导出 SubtitleAutoMatchPolicyTest（同名匹配大小写不敏感、语言/标记后缀与扩展名白名单、字幕/歌词分池、语言后缀与 srt 优先级、顺序无关确定性、跳过原因、mediaStem 测试）
[POS]: domain 层同目录同名字幕/歌词自动匹配纯规则单元测试。锁定媒体主干去扩展名、语言后缀识别、标记后缀容忍、字幕 srt 优先与语言后缀优先、目录校验、非法候选跳过原因及确定性排序。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

import org.junit.Assert.assertEquals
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
    fun select_reports_directory_mismatch_while_accepting_trailing_slash_and_blank_candidate_path() {
        val selection = SubtitleAutoMatchPolicy.select(
            mediaFileName = "movie.mkv",
            mediaRelativePath = "Movies/A/",
            candidates = listOf(
                candidate("movie.srt", relativePath = "Movies/A"),
                candidate("movie.ass", relativePath = "Movies/B"),
                candidate("movie.vtt", relativePath = ""),
            ),
        )
        assertEquals("movie.srt", selection.subtitle?.fileName)
        assertEquals(1, selection.skipped.size)
        assertEquals("movie.ass", selection.skipped.single().candidate.fileName)
        assertEquals(
            SubtitleAutoMatchSkipReason.DIRECTORY_MISMATCH,
            selection.skipped.single().reason,
        )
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
}
