/*
[INPUT]: 依赖 JUnit 4；依赖主源码 domain（CaptureDimensions、CaptureImageFormat、MediaCapturePolicy）
[OUTPUT]: 导出 MediaCapturePolicyTest（标题清洗、空标题回退、时间戳文件名、扩展名与 MIME、超长截断、尺寸缩放上限与非法尺寸测试）
[POS]: domain 层视频截图纯规则的单元测试。锁定文件名净化、时间格式与尺寸缩放边界。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

import org.junit.Rule
import com.liyifan.oneframe.testing.DomainStringsTestRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale
import java.util.TimeZone

class MediaCapturePolicyTest {
    @get:Rule
    val domainStringsRule = DomainStringsTestRule()

    private val utc: TimeZone = TimeZone.getTimeZone("UTC")
    private val fixedTimestampMs: Long = 1_700_000_000_000L // 2023-11-14T22:13:20Z

    @Test
    fun illegal_characters_are_removed_from_title() {
        assertEquals("abc", MediaCapturePolicy.sanitizeTitle("a/b\\c"))
        assertEquals("Movie Part 1", MediaCapturePolicy.sanitizeTitle("Movie: Part 1?"))
        assertEquals(
            "safe name",
            MediaCapturePolicy.sanitizeTitle("sa\"fe *<na>me|"),
        )
    }

    @Test
    fun control_characters_and_edge_whitespace_or_dots_are_removed() {
        assertEquals(
            "clip name",
            MediaCapturePolicy.sanitizeTitle(" \t..clip\nname..  "),
        )
        assertEquals("hidden", MediaCapturePolicy.sanitizeTitle("...hidden..."))
        assertEquals("a b", MediaCapturePolicy.sanitizeTitle("a   b"))
    }

    @Test
    fun blank_or_illegal_only_title_falls_back_to_default() {
        assertEquals(MediaCapturePolicy.FALLBACK_TITLE, MediaCapturePolicy.sanitizeTitle("   "))
        assertEquals(MediaCapturePolicy.FALLBACK_TITLE, MediaCapturePolicy.sanitizeTitle(""))
        assertEquals(
            MediaCapturePolicy.FALLBACK_TITLE,
            MediaCapturePolicy.sanitizeTitle("/:*?\"<>|"),
        )
        assertEquals(MediaCapturePolicy.FALLBACK_TITLE, MediaCapturePolicy.sanitizeTitle("..."))
    }

    @Test
    fun build_file_name_uses_sanitized_title_timestamp_and_extension() {
        assertEquals(
            "My Movie Part 1_20231114_221320.png",
            MediaCapturePolicy.buildFileName(
                title = "My Movie: Part 1?",
                timestampMs = fixedTimestampMs,
                format = CaptureImageFormat.PNG,
                timeZone = utc,
                locale = Locale.US,
            ),
        )
        assertEquals(
            "截图_20231114_221320.jpg",
            MediaCapturePolicy.buildFileName(
                title = "   ",
                timestampMs = fixedTimestampMs,
                format = CaptureImageFormat.JPEG,
                timeZone = utc,
                locale = Locale.US,
            ),
        )
    }

    @Test
    fun timestamp_respects_caller_time_zone() {
        val shanghai = TimeZone.getTimeZone("Asia/Shanghai")
        assertEquals(
            "clip_20231115_061320.png",
            MediaCapturePolicy.buildFileName(
                title = "clip",
                timestampMs = fixedTimestampMs,
                timeZone = shanghai,
                locale = Locale.US,
            ),
        )
    }

    @Test
    fun format_exposes_extension_and_mime_type() {
        assertEquals("png", CaptureImageFormat.PNG.extension)
        assertEquals("image/png", CaptureImageFormat.PNG.mimeType)
        assertEquals("jpg", CaptureImageFormat.JPEG.extension)
        assertEquals("image/jpeg", CaptureImageFormat.JPEG.mimeType)
        assertEquals("image/png", MediaCapturePolicy.PNG_MIME_TYPE)
        assertEquals("image/jpeg", MediaCapturePolicy.JPEG_MIME_TYPE)
    }

    @Test
    fun overlong_title_is_truncated_without_splitting_surrogates() {
        val longTitle = "a".repeat(80)
        val sanitized = MediaCapturePolicy.sanitizeTitle(longTitle)
        assertEquals(MediaCapturePolicy.MAX_TITLE_LENGTH, sanitized.length)

        val emojiTitle = "a".repeat(59) + "😀😀"
        val truncated = MediaCapturePolicy.sanitizeTitle(emojiTitle)
        assertEquals(MediaCapturePolicy.MAX_TITLE_LENGTH, truncated.codePointCount(0, truncated.length))
        assertFalse(truncated.last().isHighSurrogate())
        assertTrue(truncated.endsWith("😀"))
    }

    @Test
    fun dimensions_within_limit_are_unchanged() {
        assertEquals(CaptureDimensions(1920, 1080), MediaCapturePolicy.fitDimensions(1920, 1080))
        assertEquals(
            CaptureDimensions(MediaCapturePolicy.MAX_EDGE_PX, 1080),
            MediaCapturePolicy.fitDimensions(MediaCapturePolicy.MAX_EDGE_PX, 1080),
        )
    }

    @Test
    fun oversized_dimensions_scale_down_proportionally_to_max_edge() {
        assertEquals(
            CaptureDimensions(MediaCapturePolicy.MAX_EDGE_PX, 2160),
            MediaCapturePolicy.fitDimensions(8192, 4320),
        )
        assertEquals(
            CaptureDimensions(2160, MediaCapturePolicy.MAX_EDGE_PX),
            MediaCapturePolicy.fitDimensions(4320, 8192),
        )
        assertEquals(
            CaptureDimensions(MediaCapturePolicy.MAX_EDGE_PX, MediaCapturePolicy.MAX_EDGE_PX),
            MediaCapturePolicy.fitDimensions(5000, 5000),
        )
        assertEquals(
            CaptureDimensions(MediaCapturePolicy.MAX_EDGE_PX, 1),
            MediaCapturePolicy.fitDimensions(100_000, 1),
        )
    }

    @Test
    fun scaled_dimensions_keep_at_least_one_pixel() {
        val fitted = MediaCapturePolicy.fitDimensions(8192, 1)
        assertNotNull(fitted)
        assertEquals(MediaCapturePolicy.MAX_EDGE_PX, fitted!!.width)
        assertTrue(fitted.height >= 1)
        assertTrue(fitted.width <= MediaCapturePolicy.MAX_EDGE_PX)
        assertTrue(fitted.height <= MediaCapturePolicy.MAX_EDGE_PX)
    }

    @Test
    fun invalid_dimensions_are_rejected() {
        assertNull(MediaCapturePolicy.fitDimensions(0, 1080))
        assertNull(MediaCapturePolicy.fitDimensions(1920, 0))
        assertNull(MediaCapturePolicy.fitDimensions(-1, 1080))
        assertNull(MediaCapturePolicy.fitDimensions(1080, -1))
        assertNull(MediaCapturePolicy.fitDimensions(1920, 1080, maxEdge = 0))
        assertNull(MediaCapturePolicy.fitDimensions(1920, 1080, maxEdge = -10))
        assertFalse(MediaCapturePolicy.isValidDimensions(0, 1080))
        assertFalse(MediaCapturePolicy.isValidDimensions(1920, 0))
        assertTrue(MediaCapturePolicy.isValidDimensions(1920, 1080))
        assertFalse(CaptureDimensions(0, 1080).isValid)
        assertTrue(CaptureDimensions(1, 1).isValid)
    }

    @Test
    fun storage_constants_describe_pictures_oneframe() {
        assertEquals("OneFrame", MediaCapturePolicy.DIRECTORY_NAME)
        assertEquals("Pictures/OneFrame", MediaCapturePolicy.RELATIVE_PATH)
        assertEquals(90, MediaCapturePolicy.JPEG_QUALITY)
        assertEquals(4096, MediaCapturePolicy.MAX_EDGE_PX)
    }
}
