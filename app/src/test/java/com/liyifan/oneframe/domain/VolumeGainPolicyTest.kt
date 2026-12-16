/*
[INPUT]: 依赖 JUnit 4；依赖主源码 domain.VolumeGainPolicy
[OUTPUT]: 导出 VolumeGainPolicyTest（应用内音量 0–200% 映射、拖拽调节、关键档位磁吸与 PCM16/PCM Float 增益削波测试）
[POS]: domain 层音量增益规则的单元测试。锁定低音量衰减、超 100% 软件增益、关键档位磁吸与削波保护。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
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
    }

    @Test
    fun drag_up_increases_level_down_decreases_and_clamps() {
        assertEquals(1.5f, VolumeGainPolicy.adjustByDrag(1f, -0.25f), 0.0001f)
        assertEquals(0.5f, VolumeGainPolicy.adjustByDrag(1f, 0.25f), 0.0001f)
        assertEquals(2f, VolumeGainPolicy.adjustByDrag(1.8f, -1f), 0.0001f)
        assertEquals(0f, VolumeGainPolicy.adjustByDrag(0.2f, 1f), 0.0001f)
    }

    @Test
    fun percent_label_rounds_to_integer() {
        assertEquals("100%", VolumeGainPolicy.percentLabel(1f))
        assertEquals("150%", VolumeGainPolicy.percentLabel(1.5f))
        assertEquals("0%", VolumeGainPolicy.percentLabel(0f))
        assertEquals("200%", VolumeGainPolicy.percentLabel(3f))
    }

    @Test
    fun pcm_gain_scales_samples_and_clips_without_wrapping() {
        assertEquals(1000.toShort(), VolumeGainPolicy.applyGainPcm16(500.toShort(), 2f))
        assertEquals((-1000).toShort(), VolumeGainPolicy.applyGainPcm16((-500).toShort(), 2f))
        assertEquals(Short.MAX_VALUE, VolumeGainPolicy.applyGainPcm16(30000.toShort(), 2f))
        assertEquals(Short.MIN_VALUE, VolumeGainPolicy.applyGainPcm16((-30000).toShort(), 2f))
        assertEquals(0.toShort(), VolumeGainPolicy.applyGainPcm16(0.toShort(), 2f))
        assertArrayEquals(
            shortArrayOf(100, -200, Short.MAX_VALUE),
            VolumeGainPolicy.applyGain(shortArrayOf(50, -100, 30000), 2f),
        )
    }


    @Test
    fun snapToKeyLevel_pulls_near_zero_full_and_max_levels() {
        assertEquals(0f, VolumeGainPolicy.snapToKeyLevel(0.015f), 0.0001f)
        assertEquals(1f, VolumeGainPolicy.snapToKeyLevel(0.985f), 0.0001f)
        assertEquals(2f, VolumeGainPolicy.snapToKeyLevel(1.99f), 0.0001f)
        assertEquals(1.4f, VolumeGainPolicy.snapToKeyLevel(1.4f), 0.0001f)
        assertEquals(1f, VolumeGainPolicy.snapToKeyLevel(Float.NaN), 0.0001f)
    }

    @Test
    fun pcm_float_gain_scales_and_clips_to_unit_range() {
        assertEquals(0.5f, VolumeGainPolicy.applyGainPcmFloat(0.25f, 2f), 0.0001f)
        assertEquals(-0.5f, VolumeGainPolicy.applyGainPcmFloat(-0.25f, 2f), 0.0001f)
        assertEquals(1f, VolumeGainPolicy.applyGainPcmFloat(0.75f, 2f), 0.0001f)
        assertEquals(-1f, VolumeGainPolicy.applyGainPcmFloat(-0.75f, 2f), 0.0001f)
        assertEquals(0f, VolumeGainPolicy.applyGainPcmFloat(0f, 2f), 0.0001f)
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
