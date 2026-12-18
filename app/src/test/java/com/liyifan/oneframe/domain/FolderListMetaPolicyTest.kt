/*
[INPUT]: 依赖 JUnit 4；依赖主源码 domain.FolderListMetaPolicy、MediaSortField
[OUTPUT]: 导出 FolderListMetaPolicyTest（日期格式化、公开 nameMeta 与按排序字段生成列表元信息文本的单元测试）
[POS]: domain 层的目录列表元信息纯规则测试。锁定五种排序字段的文案、时区日期、非法输入回退、公开 nameMeta 的 null/空白回退与路径规范化、进度四舍五入与 0..100 夹取。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

import com.liyifan.oneframe.testing.DomainStringsTestRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import java.util.TimeZone

class FolderListMetaPolicyTest {
    @get:Rule
    val domainStringsRule = DomainStringsTestRule()

    private val utc = TimeZone.getTimeZone("UTC")
    private val shanghai = TimeZone.getTimeZone("Asia/Shanghai")

    // 2023-11-14 22:13:20 UTC（上海为 2023-11-15 06:13:20）
    private val sampleEpochMs = 1_700_000_000_000L

    private fun meta(
        sortField: MediaSortField,
        sizeBytes: Long = 0L,
        addedAtMs: Long = 0L,
        positionMs: Long = 0L,
        durationMs: Long = 0L,
        relativePath: String = "",
        fileName: String = "",
        timeZone: TimeZone = utc,
    ): String = FolderListMetaPolicy.listMetaText(
        sortField = sortField,
        sizeBytes = sizeBytes,
        addedAtMs = addedAtMs,
        positionMs = positionMs,
        durationMs = durationMs,
        relativePath = relativePath,
        fileName = fileName,
        timeZone = timeZone,
    )

    @Test
    fun formatAddedDate_formats_epoch_as_local_date() {
        assertEquals("2023-11-14", FolderListMetaPolicy.formatAddedDate(sampleEpochMs, utc))
        assertEquals("2023-11-15", FolderListMetaPolicy.formatAddedDate(sampleEpochMs, shanghai))
    }

    @Test
    fun formatAddedDate_returns_unknown_for_non_positive_input() {
        assertEquals("未知", FolderListMetaPolicy.formatAddedDate(0L, utc))
        assertEquals("未知", FolderListMetaPolicy.formatAddedDate(-1L, utc))
    }

    @Test
    fun added_time_meta_uses_prefixed_date() {
        assertEquals(
            "添加于 2023-11-14",
            meta(MediaSortField.ADDED_AT, addedAtMs = sampleEpochMs, timeZone = utc),
        )
        assertEquals(
            "添加于 2023-11-15",
            meta(MediaSortField.ADDED_AT, addedAtMs = sampleEpochMs, timeZone = shanghai),
        )
    }

    @Test
    fun added_time_meta_returns_unknown_label_for_invalid_timestamp() {
        assertEquals("添加时间未知", meta(MediaSortField.ADDED_AT, addedAtMs = 0L))
        assertEquals("添加时间未知", meta(MediaSortField.ADDED_AT, addedAtMs = -5L))
    }

    @Test
    fun size_meta_formats_bytes_and_clamps_non_positive_to_zero() {
        assertEquals("大小 0 B", meta(MediaSortField.SIZE, sizeBytes = 0L))
        assertEquals("大小 0 B", meta(MediaSortField.SIZE, sizeBytes = -100L))
        assertEquals("大小 512 B", meta(MediaSortField.SIZE, sizeBytes = 512L))
        assertEquals("大小 2 KB", meta(MediaSortField.SIZE, sizeBytes = 2_048L))
        assertEquals("大小 1.5 MB", meta(MediaSortField.SIZE, sizeBytes = 1_572_864L))
    }

    @Test
    fun name_meta_shows_directory_part_of_relative_path() {
        assertEquals(
            "Movies/Anime",
            meta(
                MediaSortField.NAME,
                relativePath = "Movies/Anime/ep01.mp4",
                fileName = "ep01.mp4",
            ),
        )
    }

    @Test
    fun name_meta_falls_back_to_file_name_and_empty_string() {
        assertEquals(
            "ep01.mp4",
            meta(MediaSortField.NAME, relativePath = "ep01.mp4", fileName = "ep01.mp4"),
        )
        assertEquals(
            "song.mp3",
            meta(MediaSortField.NAME, relativePath = "", fileName = "song.mp3"),
        )
        assertEquals(
            "song.mp3",
            meta(MediaSortField.NAME, relativePath = "   ", fileName = "  song.mp3  "),
        )
        assertEquals(
            "",
            meta(MediaSortField.NAME, relativePath = "", fileName = ""),
        )
        assertEquals(
            "",
            meta(MediaSortField.NAME, relativePath = "  ", fileName = "  "),
        )
    }

    @Test
    fun name_meta_normalizes_surrounding_and_back_slashes() {
        assertEquals(
            "Movies/Anime",
            meta(
                MediaSortField.NAME,
                relativePath = "\\Movies\\Anime\\ep01.mp4",
                fileName = "ep01.mp4",
            ),
        )
    }

    @Test
    fun name_meta_handles_null_relative_path_by_falling_back_to_file_name() {
        assertEquals("song.mp3", FolderListMetaPolicy.nameMeta(relativePath = null, fileName = "  song.mp3  "))
        assertEquals("", FolderListMetaPolicy.nameMeta(relativePath = null, fileName = "   "))
    }

    @Test
    fun name_meta_returns_nested_directory_for_public_function() {
        assertEquals(
            "Movies/Anime",
            FolderListMetaPolicy.nameMeta(relativePath = "/Movies/Anime/ep01.mp4", fileName = "ep01.mp4"),
        )
    }

    @Test
    fun duration_meta_is_empty_because_badge_and_subtitle_already_show_duration() {
        assertEquals("", meta(MediaSortField.DURATION, durationMs = 90_000L))
        assertEquals("", meta(MediaSortField.DURATION, durationMs = 0L))
    }

    @Test
    fun progress_meta_shows_unwatched_for_zero_or_negative_position() {
        assertEquals(
            "未播放",
            meta(MediaSortField.PROGRESS, positionMs = 0L, durationMs = 10_000L),
        )
        assertEquals(
            "未播放",
            meta(MediaSortField.PROGRESS, positionMs = -1L, durationMs = 10_000L),
        )
    }

    @Test
    fun progress_meta_is_empty_when_duration_unknown() {
        assertEquals("", meta(MediaSortField.PROGRESS, positionMs = 5_000L, durationMs = 0L))
        assertEquals("", meta(MediaSortField.PROGRESS, positionMs = 5_000L, durationMs = -10L))
    }

    @Test
    fun progress_meta_rounds_percentage_and_clamps_to_hundred() {
        assertEquals("播放中 25%", meta(MediaSortField.PROGRESS, positionMs = 2_500L, durationMs = 10_000L))
        assertEquals("播放中 33%", meta(MediaSortField.PROGRESS, positionMs = 10_000L, durationMs = 30_000L))
        assertEquals("播放中 67%", meta(MediaSortField.PROGRESS, positionMs = 20_000L, durationMs = 30_000L))
        assertEquals("播放中 1%", meta(MediaSortField.PROGRESS, positionMs = 100L, durationMs = 10_000L))
        assertEquals("已播完", meta(MediaSortField.PROGRESS, positionMs = 12_000L, durationMs = 10_000L))
    }

    @Test
    fun progress_percent_returns_null_for_unknown_duration_and_clamps_range() {
        assertNull(FolderListMetaPolicy.progressPercent(positionMs = 5_000L, durationMs = 0L))
        assertNull(FolderListMetaPolicy.progressPercent(positionMs = 5_000L, durationMs = -1L))
        assertEquals(0, FolderListMetaPolicy.progressPercent(positionMs = -1_000L, durationMs = 10_000L))
        assertEquals(100, FolderListMetaPolicy.progressPercent(positionMs = 20_000L, durationMs = 10_000L))
    }
}
