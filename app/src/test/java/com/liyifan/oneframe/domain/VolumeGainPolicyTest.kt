/*
[INPUT]: 依赖 JUnit 4；依赖主源码 domain.VolumeGainPolicy
[OUTPUT]: 导出 VolumeGainPolicyTest（应用内音量 0–300% 映射、拖拽调节、关键档位磁吸、1x 直通与 0 静音、PCM16/PCM Float 软限幅与非有限值保护测试）
[POS]: domain 层音量增益规则的单元测试。锁定低音量衰减、超 100% 软件增益、关键档位磁吸、1x 采样原样直通、0 增益静音、软限幅防失真与非有限值保护。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VolumeGainPolicyTest {
    @Test
    fun level_maps_to_player_volume_and_software_gain() {
        assertEquals(0f, VolumeGainPolicy.playerVolume(0f), 0.0001f)
        assertEquals(0.6f, VolumeGainPolicy.playerVolume(0.6f), 0.0001f)
        assertEquals(1f, VolumeGainPolicy.playerVolume(1.5f), 0.0001f)
        assertEquals(1f, VolumeGainPolicy.softwareGain(0.5f), 0.0001f)
        assertEquals(1f, VolumeGainPolicy.softwareGain(1f), 0.0001f)
        assertEquals(1.5f, VolumeGainPolicy.softwareGain(1.5f), 0.0001f)
        assertEquals(2f, VolumeGainPolicy.softwareGain(2f), 0.0001f)
        assertEquals(3f, VolumeGainPolicy.softwareGain(3f), 0.0001f)
        assertEquals(3f, VolumeGainPolicy.softwareGain(4f), 0.0001f)
        assertEquals(1f, VolumeGainPolicy.playerVolume(3f), 0.0001f)
        assertEquals(3f, VolumeGainPolicy.MAX_LEVEL, 0.0001f)
        assertEquals(3f, VolumeGainPolicy.DRAG_RANGE, 0.0001f)
    }

    @Test
    fun drag_up_increases_level_down_decreases_and_clamps() {
        assertEquals(1.75f, VolumeGainPolicy.adjustByDrag(1f, -0.25f), 0.0001f)
        assertEquals(0.25f, VolumeGainPolicy.adjustByDrag(1f, 0.25f), 0.0001f)
        assertEquals(3f, VolumeGainPolicy.adjustByDrag(2.8f, -1f), 0.0001f)
        assertEquals(0f, VolumeGainPolicy.adjustByDrag(0.2f, 1f), 0.0001f)
        assertEquals(3f, VolumeGainPolicy.adjustByDrag(1f, -2f / 3f), 0.0001f)
        assertEquals(0f, VolumeGainPolicy.adjustByDrag(1f, 1f / 3f), 0.0001f)
    }

    @Test
    fun percent_label_rounds_to_integer() {
        assertEquals("100%", VolumeGainPolicy.percentLabel(1f))
        assertEquals("150%", VolumeGainPolicy.percentLabel(1.5f))
        assertEquals("250%", VolumeGainPolicy.percentLabel(2.5f))
        assertEquals("0%", VolumeGainPolicy.percentLabel(0f))
        assertEquals("300%", VolumeGainPolicy.percentLabel(3f))
        assertEquals("300%", VolumeGainPolicy.percentLabel(4f))
        assertEquals("300%", VolumeGainPolicy.percentLabel(VolumeGainPolicy.MAX_LEVEL))
    }

    @Test
    fun pcm_gain_scales_samples_with_soft_limit_without_wrapping() {
        assertEquals(1000.toShort(), VolumeGainPolicy.applyGainPcm16(500.toShort(), 2f))
        assertEquals((-1000).toShort(), VolumeGainPolicy.applyGainPcm16((-500).toShort(), 2f))
        val loudPositive = VolumeGainPolicy.applyGainPcm16(30000.toShort(), 2f)
        val loudNegative = VolumeGainPolicy.applyGainPcm16((-30000).toShort(), 2f)
        assertTrue(loudPositive in 30001..Short.MAX_VALUE.toInt())
        assertTrue(loudNegative in Short.MIN_VALUE.toInt()..(-30001))
        assertTrue(kotlin.math.abs(loudPositive + loudNegative) <= 1)
        assertTrue(loudPositive < Short.MAX_VALUE)
        assertEquals(0.toShort(), VolumeGainPolicy.applyGainPcm16(0.toShort(), 2f))
        assertArrayEquals(
            shortArrayOf(100, -200, loudPositive),
            VolumeGainPolicy.applyGain(shortArrayOf(50, -100, 30000), 2f),
        )
    }


    @Test
    fun snapToKeyLevel_pulls_near_zero_full_and_max_levels() {
        assertEquals(0f, VolumeGainPolicy.snapToKeyLevel(0.015f), 0.0001f)
        assertEquals(1f, VolumeGainPolicy.snapToKeyLevel(0.985f), 0.0001f)
        assertEquals(2f, VolumeGainPolicy.snapToKeyLevel(1.99f), 0.0001f)
        assertEquals(3f, VolumeGainPolicy.snapToKeyLevel(2.985f), 0.0001f)
        assertEquals(1.4f, VolumeGainPolicy.snapToKeyLevel(1.4f), 0.0001f)
        assertEquals(2.4f, VolumeGainPolicy.snapToKeyLevel(2.4f), 0.0001f)
        assertEquals(1f, VolumeGainPolicy.snapToKeyLevel(Float.NaN), 0.0001f)
    }

    @Test
    fun pcm_float_gain_scales_linearly_below_knee_and_soft_limits_above_knee() {
        assertEquals(0.5f, VolumeGainPolicy.applyGainPcmFloat(0.25f, 2f), 0.0001f)
        assertEquals(-0.5f, VolumeGainPolicy.applyGainPcmFloat(-0.25f, 2f), 0.0001f)
        val positive = VolumeGainPolicy.applyGainPcmFloat(0.75f, 2f)
        val negative = VolumeGainPolicy.applyGainPcmFloat(-0.75f, 2f)
        assertEquals(0.5f + 0.5f * kotlin.math.tanh(2f), positive, 0.0005f)
        assertEquals(-positive, negative, 0.0001f)
        assertTrue(positive in 0.5f..1f)
        assertTrue(positive < 1f)
        assertEquals(0f, VolumeGainPolicy.applyGainPcmFloat(0f, 2f), 0.0001f)
        assertEquals(0.5f + 0.5f * kotlin.math.tanh(0.5f), VolumeGainPolicy.applyGainPcmFloat(0.25f, 3f), 0.0005f)
        val boosted = VolumeGainPolicy.applyGainPcmFloat(0.75f, 3f)
        assertTrue(boosted > positive && boosted < 1f)
    }

    @Test
    fun soft_limit_is_monotonic_and_never_hard_clips() {
        val samples = listOf(0.4f, 0.5f, 0.75f, 0.9f, 1.5f, 2f, 5f)
        val limited = samples.map(VolumeGainPolicy::softLimit)
        for (index in 1 until limited.size) {
            assertTrue(limited[index] > limited[index - 1])
        }
        assertTrue(limited.all { it > 0f && it < 1f })
        assertEquals(0.4f, VolumeGainPolicy.softLimit(0.4f), 0.0001f)
        assertTrue(VolumeGainPolicy.applyGainPcmFloat(0.9f, 2f) > 0.9f)
    }


    @Test
    fun unity_gain_passes_samples_through_without_soft_limiting() {
        assertEquals(0.75f, VolumeGainPolicy.applyGainPcmFloat(0.75f, 1f), 0.00001f)
        assertEquals(-0.9f, VolumeGainPolicy.applyGainPcmFloat(-0.9f, 1f), 0.00001f)
        assertEquals(30000.toShort(), VolumeGainPolicy.applyGainPcm16(30000.toShort(), 1f))
        assertEquals((-30000).toShort(), VolumeGainPolicy.applyGainPcm16((-30000).toShort(), 1f))
        assertEquals(0.75f, VolumeGainPolicy.applyGainPcmFloat(0.75f, 0.5f), 0.00001f)
        assertEquals(30000.toShort(), VolumeGainPolicy.applyGainPcm16(30000.toShort(), 0.5f))
        assertArrayEquals(
            shortArrayOf(30000, -30000),
            VolumeGainPolicy.applyGain(shortArrayOf(30000, -30000), 1f),
        )
    }

    @Test
    fun zero_gain_outputs_silence_not_passthrough() {
        assertEquals(0.toShort(), VolumeGainPolicy.applyGainPcm16(30000.toShort(), 0f))
        assertEquals(0.toShort(), VolumeGainPolicy.applyGainPcm16((-30000).toShort(), 0f))
        assertEquals(0f, VolumeGainPolicy.applyGainPcmFloat(0.75f, 0f), 0f)
        assertEquals(0f, VolumeGainPolicy.applyGainPcmFloat(-0.9f, 0f), 0f)
        assertArrayEquals(
            shortArrayOf(0, 0),
            VolumeGainPolicy.applyGain(shortArrayOf(30000, -30000), 0f),
        )
    }

    @Test
    fun boost_gain_still_soft_limits_above_knee() {
        val half = VolumeGainPolicy.applyGainPcmFloat(0.75f, 1.5f)
        val triple = VolumeGainPolicy.applyGainPcmFloat(0.75f, 3f)
        assertEquals(0.5f + 0.5f * kotlin.math.tanh(1.25f), half, 0.0005f)
        assertTrue(half > 0.75f && half < 1f)
        assertTrue(triple > half && triple < 1f)
        val pcmHalf = VolumeGainPolicy.applyGainPcm16(30000.toShort(), 1.5f)
        val pcmTriple = VolumeGainPolicy.applyGainPcm16(30000.toShort(), 3f)
        assertTrue(pcmHalf.toInt() > 30000)
        assertTrue(pcmTriple > pcmHalf)
        assertTrue(pcmTriple < Short.MAX_VALUE)
    }

    @Test
    fun pcm_float_handles_non_finite_values_safely() {
        assertEquals(0f, VolumeGainPolicy.applyGainPcmFloat(Float.NaN, 2f), 0.0001f)
        assertEquals(0f, VolumeGainPolicy.applyGainPcmFloat(Float.POSITIVE_INFINITY, 2f), 0.0001f)
        assertEquals(0f, VolumeGainPolicy.applyGainPcmFloat(Float.NEGATIVE_INFINITY, 2f), 0.0001f)
        assertEquals(0.5f, VolumeGainPolicy.applyGainPcmFloat(0.5f, Float.NaN), 0.0001f)
        assertEquals(0.5f, VolumeGainPolicy.applyGainPcmFloat(0.5f, Float.POSITIVE_INFINITY), 0.0001f)
        assertEquals(0f, VolumeGainPolicy.applyGainPcmFloat(0.5f, -1f), 0.0001f)
    }
}
