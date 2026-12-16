/*
[INPUT]: 依赖 JUnit 4；依赖主源码 domain.PipAspectPolicy 与 domain.PipAspectRatio
[OUTPUT]: 导出 PipAspectPolicyTest（画中画宽高比约分、竖屏视频保留、超宽/超窄夹取、未知尺寸回退与边界合法性测试）
[POS]: domain 层画中画宽高比规则的单元测试。锁定 Android PiP 允许范围 0.418410–2.39 与 16:9 回退行为。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PipAspectPolicyTest {
    @Test
    fun standard_landscape_dimensions_are_reduced() {
        assertEquals(PipAspectRatio(16, 9), PipAspectPolicy.computeAspectRatio(1920, 1080))
        assertEquals(PipAspectRatio(4, 3), PipAspectPolicy.computeAspectRatio(1440, 1080))
        assertEquals(PipAspectRatio(64, 27), PipAspectPolicy.computeAspectRatio(2560, 1080))
    }

    @Test
    fun portrait_video_keeps_vertical_ratio_within_bounds() {
        val portrait = PipAspectPolicy.computeAspectRatio(1080, 1920)
        assertEquals(PipAspectRatio(9, 16), portrait)
        assertTrue(portrait.ratio in PipAspectPolicy.MIN_ASPECT_RATIO..PipAspectPolicy.MAX_ASPECT_RATIO)
    }

    @Test
    fun ultra_wide_video_clamps_to_max_aspect_ratio() {
        val clamped = PipAspectPolicy.computeAspectRatio(3840, 1080)
        assertEquals(PipAspectRatio(239, 100), clamped)
        assertEquals(PipAspectPolicy.MAX_ASPECT_RATIO, clamped.ratio, 0.0001f)
    }

    @Test
    fun ultra_tall_video_clamps_to_min_aspect_ratio() {
        val clamped = PipAspectPolicy.computeAspectRatio(1080, 3840)
        assertEquals(PipAspectRatio(100, 239), clamped)
        assertTrue(clamped.ratio >= PipAspectPolicy.MIN_ASPECT_RATIO)
        assertTrue(clamped.ratio <= PipAspectPolicy.MAX_ASPECT_RATIO)
    }

    @Test
    fun unknown_or_invalid_dimensions_fall_back_to_16_9() {
        assertEquals(PipAspectRatio(16, 9), PipAspectPolicy.computeAspectRatio(0, 0))
        assertEquals(PipAspectRatio(16, 9), PipAspectPolicy.computeAspectRatio(1920, 0))
        assertEquals(PipAspectRatio(16, 9), PipAspectPolicy.computeAspectRatio(-1, 1080))
        assertEquals(PipAspectPolicy.FALLBACK, PipAspectPolicy.computeAspectRatio(0, 1080))
    }

    @Test
    fun every_computed_ratio_stays_in_system_bounds_with_positive_terms() {
        val samples = listOf(
            16 to 9,
            9 to 16,
            21 to 9,
            32 to 9,
            1 to 5,
            1000 to 1,
            1 to 1000,
            720 to 1280,
            4096 to 2160,
        )
        samples.forEach { (width, height) ->
            val computed = PipAspectPolicy.computeAspectRatio(width, height)
            assertTrue("width > 0 for $width x $height", computed.width > 0)
            assertTrue("height > 0 for $width x $height", computed.height > 0)
            assertTrue(
                "ratio in bounds for $width x $height: ${computed.ratio}",
                computed.ratio >= PipAspectPolicy.MIN_ASPECT_RATIO - 0.000001f &&
                    computed.ratio <= PipAspectPolicy.MAX_ASPECT_RATIO + 0.000001f,
            )
        }
    }
}
