/*
[INPUT]: 依赖 JUnit 4；依赖主源码 recording（RecordingDimensions、ScreenRecordingAudioMode、ScreenRecordingError、ScreenRecordingForegroundMode、ScreenRecordingOutcome、ScreenRecordingPolicy、toOutcome）
[OUTPUT]: 导出 ScreenRecordingPolicyTest（文件名时间格式/时区/前缀净化与码点截断、分段唯一文件名、按旋转方向尺寸换算、MIME 与路径常量、偶数尺寸缩放边界、MediaStore SDK 判定、内部播放音频模式与编码参数、无 RECORD_AUDIO 权限规则、前台服务类型模式判定、暂停继续计时起点修正、错误到结果映射、遗留 IS_PENDING 条目处置判定的单元测试）
[POS]: recording 包纯规则的单元测试。锁定屏幕录制输出文件名、分辨率约束、内部播放音频模式契约（API 29+ 内部声音、API 26–28 不录音频、不需要麦克风权限）与前台服务类型判定，不依赖 Android 运行时。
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
    fun unique_segment_file_name_inserts_suffix_only_from_second_segment() {
        val base = "OneFrame_20231114_221320.mp4"
        assertEquals(base, ScreenRecordingPolicy.uniqueSegmentFileName(base, 1))
        assertEquals(base, ScreenRecordingPolicy.uniqueSegmentFileName(base, 0))
        assertEquals(base, ScreenRecordingPolicy.uniqueSegmentFileName(base, -3))
        assertEquals(
            "OneFrame_20231114_221320_2.mp4",
            ScreenRecordingPolicy.uniqueSegmentFileName(base, 2),
        )
        assertEquals(
            "OneFrame_20231114_221320_12.mp4",
            ScreenRecordingPolicy.uniqueSegmentFileName(base, 12),
        )
    }

    @Test
    fun unique_segment_file_name_handles_missing_extension_blank_and_multiple_dots() {
        assertEquals("clip_2", ScreenRecordingPolicy.uniqueSegmentFileName("clip", 2))
        assertEquals("a.b_2.mp4", ScreenRecordingPolicy.uniqueSegmentFileName("a.b.mp4", 2))
        assertEquals("   ", ScreenRecordingPolicy.uniqueSegmentFileName("   ", 2))
        val first = ScreenRecordingPolicy.buildFileName(fixedTimestampMs, utc, Locale.US)
        val second = ScreenRecordingPolicy.uniqueSegmentFileName(first, 2)
        val third = ScreenRecordingPolicy.uniqueSegmentFileName(first, 3)
        assertTrue(first != second && second != third)
    }

    @Test
    fun oriented_size_swaps_axes_for_quarter_turns_and_preserves_half_turns() {
        // Portrait-natural display 1080x2400, max edge 1920.
        assertEquals(
            RecordingDimensions(864, 1920),
            ScreenRecordingPolicy.orientedSize(1080, 2400, 0),
        )
        assertEquals(
            RecordingDimensions(1920, 864),
            ScreenRecordingPolicy.orientedSize(1080, 2400, 1),
        )
        assertEquals(
            RecordingDimensions(864, 1920),
            ScreenRecordingPolicy.orientedSize(1080, 2400, 2),
        )
        assertEquals(
            RecordingDimensions(1920, 864),
            ScreenRecordingPolicy.orientedSize(1080, 2400, 3),
        )
    }

    @Test
    fun oriented_size_keeps_even_edges_and_respects_landscape_natural_displays() {
        assertEquals(
            RecordingDimensions(1920, 1080),
            ScreenRecordingPolicy.orientedSize(1920, 1080, 0),
        )
        assertEquals(
            RecordingDimensions(1080, 1920),
            ScreenRecordingPolicy.orientedSize(1920, 1080, 1),
        )
        assertEquals(
            RecordingDimensions(1920, 864),
            ScreenRecordingPolicy.orientedSize(1081, 2401, 1),
        )
        assertEquals(
            RecordingDimensions(1080, 1920),
            ScreenRecordingPolicy.orientedSize(1921, 1081, 1),
        )
        assertEquals(
            RecordingDimensions(1080, 1920),
            ScreenRecordingPolicy.orientedSize(1920, 1080, 3),
        )
    }

    @Test
    fun oriented_size_rejects_invalid_rotation_or_dimensions() {
        assertNull(ScreenRecordingPolicy.orientedSize(1080, 2400, -1))
        assertNull(ScreenRecordingPolicy.orientedSize(1080, 2400, 4))
        assertNull(ScreenRecordingPolicy.orientedSize(0, 2400, 1))
        assertNull(ScreenRecordingPolicy.orientedSize(1080, -1, 2))
        assertNull(ScreenRecordingPolicy.orientedSize(1080, 2400, 1, maxEdge = 1))
    }

    @Test
    fun media_store_is_used_from_api_29() {
        assertFalse(ScreenRecordingPolicy.usesMediaStore(26))
        assertFalse(ScreenRecordingPolicy.usesMediaStore(28))
        assertTrue(ScreenRecordingPolicy.usesMediaStore(29))
        assertTrue(ScreenRecordingPolicy.usesMediaStore(35))
    }

    @Test
    fun audio_constants_describe_internal_playback_aac_mono_output() {
        assertEquals(44_100, ScreenRecordingPolicy.AUDIO_SAMPLING_RATE_HZ)
        assertEquals(128_000, ScreenRecordingPolicy.AUDIO_ENCODING_BITRATE_BPS)
        assertEquals(1, ScreenRecordingPolicy.AUDIO_CHANNEL_COUNT)
        assertEquals(29, ScreenRecordingPolicy.AUDIO_PLAYBACK_CAPTURE_MIN_SDK)
        assertEquals(29, ScreenRecordingPolicy.FOREGROUND_SERVICE_TYPE_MIN_SDK)
    }

    @Test
    fun audio_mode_is_internal_playback_from_api_29_and_none_before() {
        assertEquals(ScreenRecordingAudioMode.NONE, ScreenRecordingPolicy.audioMode(26))
        assertEquals(ScreenRecordingAudioMode.NONE, ScreenRecordingPolicy.audioMode(28))
        assertEquals(ScreenRecordingAudioMode.INTERNAL_PLAYBACK, ScreenRecordingPolicy.audioMode(29))
        assertEquals(ScreenRecordingAudioMode.INTERNAL_PLAYBACK, ScreenRecordingPolicy.audioMode(35))
        assertFalse(ScreenRecordingPolicy.shouldRecordAudio(26))
        assertFalse(ScreenRecordingPolicy.shouldRecordAudio(28))
        assertTrue(ScreenRecordingPolicy.shouldRecordAudio(29))
        assertTrue(ScreenRecordingPolicy.shouldRecordAudio(35))
    }

    @Test
    fun internal_playback_requires_record_audio_permission_for_capture_configuration() {
        assertFalse(ScreenRecordingPolicy.requiresRecordAudioPermission(ScreenRecordingAudioMode.NONE))
        assertTrue(
            ScreenRecordingPolicy.requiresRecordAudioPermission(
                ScreenRecordingAudioMode.INTERNAL_PLAYBACK,
            ),
        )
    }

    @Test
    fun foreground_mode_uses_no_type_before_api_29() {
        assertEquals(
            ScreenRecordingForegroundMode.NONE,
            ScreenRecordingPolicy.foregroundMode(sdkInt = 26),
        )
        assertEquals(
            ScreenRecordingForegroundMode.NONE,
            ScreenRecordingPolicy.foregroundMode(sdkInt = 28),
        )
    }

    @Test
    fun foreground_mode_uses_media_projection_only_from_api_29() {
        assertEquals(
            ScreenRecordingForegroundMode.MEDIA_PROJECTION,
            ScreenRecordingPolicy.foregroundMode(sdkInt = 29),
        )
        assertEquals(
            ScreenRecordingForegroundMode.MEDIA_PROJECTION,
            ScreenRecordingPolicy.foregroundMode(sdkInt = 35),
        )
    }

    @Test
    fun pending_media_disposition_keeps_on_query_failure_forgets_missing_or_committed_and_deletes_pending() {
        assertEquals(
            PendingMediaDisposition.KEEP,
            ScreenRecordingPolicy.pendingMediaDisposition(
                queryFailed = true,
                entryFound = false,
                isPending = false,
            ),
        )
        assertEquals(
            PendingMediaDisposition.FORGET,
            ScreenRecordingPolicy.pendingMediaDisposition(
                queryFailed = false,
                entryFound = false,
                isPending = false,
            ),
        )
        assertEquals(
            PendingMediaDisposition.DELETE,
            ScreenRecordingPolicy.pendingMediaDisposition(
                queryFailed = false,
                entryFound = true,
                isPending = true,
            ),
        )
        assertEquals(
            PendingMediaDisposition.FORGET,
            ScreenRecordingPolicy.pendingMediaDisposition(
                queryFailed = false,
                entryFound = true,
                isPending = false,
            ),
        )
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

    @Test
    fun adjusted_chronometer_start_excludes_paused_duration() {
        assertEquals(
            10_000L + 5_000L,
            ScreenRecordingPolicy.adjustedChronometerStartMs(
                startedAtWallMs = 10_000L,
                pausedAtWallMs = 20_000L,
                resumedAtWallMs = 25_000L,
            ),
        )
        assertEquals(
            10_000L,
            ScreenRecordingPolicy.adjustedChronometerStartMs(
                startedAtWallMs = 10_000L,
                pausedAtWallMs = 0L,
                resumedAtWallMs = 25_000L,
            ),
        )
        assertEquals(
            10_000L,
            ScreenRecordingPolicy.adjustedChronometerStartMs(
                startedAtWallMs = 10_000L,
                pausedAtWallMs = 25_000L,
                resumedAtWallMs = 20_000L,
            ),
        )
        assertEquals(
            0L,
            ScreenRecordingPolicy.adjustedChronometerStartMs(
                startedAtWallMs = 0L,
                pausedAtWallMs = 20_000L,
                resumedAtWallMs = 25_000L,
            ),
        )
    }
}
