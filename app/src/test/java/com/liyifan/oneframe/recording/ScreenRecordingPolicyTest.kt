/*
[INPUT]: 依赖 JUnit 4；依赖主源码 recording（RecordingDimensions、ScreenRecordingError、ScreenRecordingOutcome、ScreenRecordingPolicy、toOutcome）
[OUTPUT]: 导出 ScreenRecordingPolicyTest（文件名时间格式/时区/前缀净化与码点截断、MIME 与路径常量、偶数尺寸缩放边界、MediaStore SDK 判定与错误到结果映射的单元测试）
[POS]: recording 包纯规则的单元测试。锁定屏幕录制输出文件名、分辨率约束与结果映射契约，不依赖 Android 运行时。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.recording

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale
import java.util.TimeZone

class ScreenRecordingPolicyTest {
    private val utc: TimeZone = TimeZone.getTimeZone("UTC")
    private val fixedTimestampMs: Long = 1_700_000_000_000L // 2023-11-14T22:13:20Z

    @Test
    fun build_file_name_uses_prefix_timestamp_and_mp4_extension() {
        assertEquals(
            "OneFrame_20231114_221320.mp4",
            ScreenRecordingPolicy.buildFileName(
                timestampMs = fixedTimestampMs,
                timeZone = utc,
                locale = Locale.US,
            ),
        )
    }

    @Test
    fun timestamp_respects_caller_time_zone() {
        val shanghai = TimeZone.getTimeZone("Asia/Shanghai")
        assertEquals(
            "OneFrame_20231115_061320.mp4",
            ScreenRecordingPolicy.buildFileName(
                timestampMs = fixedTimestampMs,
                timeZone = shanghai,
                locale = Locale.US,
            ),
        )
    }

    @Test
    fun different_timestamps_produce_distinct_file_names() {
        val first = ScreenRecordingPolicy.buildFileName(fixedTimestampMs, utc, Locale.US)
        val second = ScreenRecordingPolicy.buildFileName(fixedTimestampMs + 1_000L, utc, Locale.US)
        assertEquals("OneFrame_20231114_221321.mp4", second)
        assertTrue(first != second)
    }

    @Test
    fun illegal_characters_are_removed_from_prefix() {
        assertEquals("abc", ScreenRecordingPolicy.sanitizePrefix("a/b\\c"))
        assertEquals("Movie Part 1", ScreenRecordingPolicy.sanitizePrefix("Movie: Part 1?"))
        assertEquals("safe name", ScreenRecordingPolicy.sanitizePrefix("sa\"fe *<na>me|"))
    }

    @Test
    fun control_characters_and_edge_whitespace_or_dots_are_trimmed_from_prefix() {
        assertEquals("clip name", ScreenRecordingPolicy.sanitizePrefix(" \t..clip\nname..  "))
        assertEquals("hidden", ScreenRecordingPolicy.sanitizePrefix("...hidden..."))
        assertEquals("a b", ScreenRecordingPolicy.sanitizePrefix("a   b"))
    }

    @Test
    fun blank_or_illegal_only_prefix_falls_back_to_oneframe() {
        assertEquals("OneFrame", ScreenRecordingPolicy.sanitizePrefix("   "))
        assertEquals("OneFrame", ScreenRecordingPolicy.sanitizePrefix(""))
        assertEquals("OneFrame", ScreenRecordingPolicy.sanitizePrefix("/:*?\"<>|"))
        assertEquals("OneFrame", ScreenRecordingPolicy.sanitizePrefix("..."))
    }

    @Test
    fun overlong_prefix_is_truncated_without_splitting_surrogates() {
        val longPrefix = "a".repeat(80)
        val sanitized = ScreenRecordingPolicy.sanitizePrefix(longPrefix)
        assertEquals(ScreenRecordingPolicy.MAX_PREFIX_CODE_POINTS, sanitized.length)

        val emojiPrefix = "a".repeat(59) + "😀😀"
        val truncated = ScreenRecordingPolicy.sanitizePrefix(emojiPrefix)
        assertEquals(
            ScreenRecordingPolicy.MAX_PREFIX_CODE_POINTS,
            truncated.codePointCount(0, truncated.length),
        )
        assertFalse(truncated.last().isHighSurrogate())
        assertTrue(truncated.endsWith("😀"))

        val fileName = ScreenRecordingPolicy.buildFileName(
            timestampMs = fixedTimestampMs,
            timeZone = utc,
            locale = Locale.US,
            prefix = longPrefix,
        )
        assertTrue(
            fileName.length <= ScreenRecordingPolicy.MAX_PREFIX_CODE_POINTS + 1 + 15 + 1 + 3,
        )
    }

    @Test
    fun constants_describe_movies_oneframe_mp4_output() {
        assertEquals("OneFrame", ScreenRecordingPolicy.FILE_NAME_PREFIX)
        assertEquals("mp4", ScreenRecordingPolicy.FILE_EXTENSION)
        assertEquals("video/mp4", ScreenRecordingPolicy.MIME_TYPE)
        assertEquals("OneFrame", ScreenRecordingPolicy.DIRECTORY_NAME)
        assertEquals("Movies/OneFrame", ScreenRecordingPolicy.RELATIVE_PATH)
        assertEquals("yyyyMMdd_HHmmss", ScreenRecordingPolicy.TIMESTAMP_PATTERN)
        assertEquals(6_000_000, ScreenRecordingPolicy.VIDEO_BITRATE_BPS)
        assertEquals(30, ScreenRecordingPolicy.VIDEO_FRAME_RATE)
        assertEquals("screen_recording", ScreenRecordingPolicy.NOTIFICATION_CHANNEL_ID)
    }

    @Test
    fun even_dimensions_within_limit_are_preserved() {
        assertEquals(
            RecordingDimensions(1920, 1080),
            ScreenRecordingPolicy.scaleEven(1920, 1080),
        )
        assertEquals(
            RecordingDimensions(1080, 1920),
            ScreenRecordingPolicy.scaleEven(1080, 1920),
        )
    }

    @Test
    fun odd_dimensions_are_rounded_down_to_even() {
        assertEquals(
            RecordingDimensions(1920, 1080),
            ScreenRecordingPolicy.scaleEven(1921, 1081),
        )
        assertEquals(
            RecordingDimensions(1440, 1080),
            ScreenRecordingPolicy.scaleEven(1441, 1081),
        )
    }

    @Test
    fun oversized_dimensions_scale_down_proportionally_to_even_edges() {
        assertEquals(
            RecordingDimensions(1920, 1080),
            ScreenRecordingPolicy.scaleEven(3840, 2160),
        )
        assertEquals(
            RecordingDimensions(1080, 1920),
            ScreenRecordingPolicy.scaleEven(2160, 3840),
        )
        assertEquals(
            RecordingDimensions(1920, 1440),
            ScreenRecordingPolicy.scaleEven(4000, 3000),
        )
        val oddMaxEdge = ScreenRecordingPolicy.scaleEven(3000, 2000, maxEdge = 1001)
        assertEquals(RecordingDimensions(1000, 666), oddMaxEdge)
    }

    @Test
    fun extreme_aspect_ratios_keep_minimum_even_edges() {
        assertEquals(
            RecordingDimensions(2, 2),
            ScreenRecordingPolicy.scaleEven(1, 1),
        )
        assertEquals(
            RecordingDimensions(1920, 2),
            ScreenRecordingPolicy.scaleEven(10_000, 1),
        )
        assertEquals(
            RecordingDimensions(2, 1920),
            ScreenRecordingPolicy.scaleEven(1, 10_000),
        )
    }

    @Test
    fun invalid_dimensions_are_rejected() {
        assertNull(ScreenRecordingPolicy.scaleEven(0, 1080))
        assertNull(ScreenRecordingPolicy.scaleEven(1920, 0))
        assertNull(ScreenRecordingPolicy.scaleEven(-1, 1080))
        assertNull(ScreenRecordingPolicy.scaleEven(1080, -1))
        assertNull(ScreenRecordingPolicy.scaleEven(1920, 1080, maxEdge = 1))
        assertNull(ScreenRecordingPolicy.scaleEven(1920, 1080, maxEdge = -10))
        assertFalse(RecordingDimensions(0, 1080).isValid)
        assertTrue(RecordingDimensions(2, 2).isValid)
    }

    @Test
    fun media_store_is_used_from_api_29() {
        assertFalse(ScreenRecordingPolicy.usesMediaStore(26))
        assertFalse(ScreenRecordingPolicy.usesMediaStore(28))
        assertTrue(ScreenRecordingPolicy.usesMediaStore(29))
        assertTrue(ScreenRecordingPolicy.usesMediaStore(35))
    }

    @Test
    fun errors_map_to_expected_outcomes() {
        assertEquals(
            ScreenRecordingOutcome.PERMISSION_DENIED,
            ScreenRecordingError.PERMISSION_DENIED.toOutcome(),
        )
        assertEquals(
            ScreenRecordingOutcome.FAILED,
            ScreenRecordingError.PROJECTION_UNAVAILABLE.toOutcome(),
        )
        assertEquals(
            ScreenRecordingOutcome.FAILED,
            ScreenRecordingError.RECORDER_CONFIGURATION_FAILED.toOutcome(),
        )
        assertEquals(
            ScreenRecordingOutcome.FAILED,
            ScreenRecordingError.STORAGE_UNAVAILABLE.toOutcome(),
        )
        assertEquals(
            ScreenRecordingOutcome.FAILED,
            ScreenRecordingError.RECORDING_FAILED.toOutcome(),
        )
    }
}
