/*
[INPUT]: 依赖 JUnit 4；依赖主源码 domain.AudioEqualizerPolicy 与 domain.EqualizerPreset
[OUTPUT]: 导出 AudioEqualizerPolicyTest（预设增益表、增益范围与夹取、格式化、归一化与校验、非法预设回退、设备段数映射与常量的单元测试）
[POS]: domain 层音频均衡器纯规则的单元测试。锁定预设表数值、-15..+15 dB 边界、格式化与设备段数适配行为。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AudioEqualizerPolicyTest {
    @Test
    fun preset_values_match_fixed_five_band_tables() {
        assertEquals(listOf<Short>(0, 0, 0, 0, 0), AudioEqualizerPolicy.valuesFor(EqualizerPreset.FLAT))
        assertEquals(listOf<Short>(4, 2, -1, 2, 3), AudioEqualizerPolicy.valuesFor(EqualizerPreset.ROCK))
        assertEquals(listOf<Short>(-1, 2, 4, 2, -1), AudioEqualizerPolicy.valuesFor(EqualizerPreset.POP))
        assertEquals(listOf<Short>(4, 2, -2, 2, 4), AudioEqualizerPolicy.valuesFor(EqualizerPreset.CLASSICAL))
        assertEquals(listOf<Short>(6, 4, 1, 0, 0), AudioEqualizerPolicy.valuesFor(EqualizerPreset.BASS_BOOST))
        assertEquals(listOf<Short>(0, 0, 0, 0, 0), AudioEqualizerPolicy.valuesFor(EqualizerPreset.CUSTOM))
    }

    @Test
    fun band_center_frequencies_are_five_ascending_bands() {
        assertEquals(5, AudioEqualizerPolicy.BAND_COUNT)
        assertEquals(listOf(60, 230, 910, 3600, 14000), AudioEqualizerPolicy.BAND_CENTER_FREQUENCIES_HZ)
        assertEquals(
            true,
            AudioEqualizerPolicy.BAND_CENTER_FREQUENCIES_HZ.zipWithNext().all { (a, b) -> a < b },
        )
    }

    @Test
    fun every_preset_value_stays_within_gain_range() {
        EqualizerPreset.entries.forEach { preset ->
            val values = AudioEqualizerPolicy.valuesFor(preset)
            assertEquals(AudioEqualizerPolicy.BAND_COUNT, values.size)
            assertTrue(values.all { it in AudioEqualizerPolicy.MIN_GAIN_DB..AudioEqualizerPolicy.MAX_GAIN_DB })
        }
    }

    @Test
    fun format_gain_uses_sign_and_db_suffix() {
        assertEquals("+4 dB", AudioEqualizerPolicy.formatGain(4))
        assertEquals("+15 dB", AudioEqualizerPolicy.formatGain(15))
        assertEquals("0 dB", AudioEqualizerPolicy.formatGain(0))
        assertEquals("-2 dB", AudioEqualizerPolicy.formatGain(-2))
        assertEquals("-15 dB", AudioEqualizerPolicy.formatGain(-15))
    }

    @Test
    fun clamp_band_level_respects_default_and_custom_bounds() {
        assertEquals(15.toShort(), AudioEqualizerPolicy.clampBandLevel(30))
        assertEquals((-15).toShort(), AudioEqualizerPolicy.clampBandLevel(-30))
        assertEquals(3.toShort(), AudioEqualizerPolicy.clampBandLevel(3))
        assertEquals(6.toShort(), AudioEqualizerPolicy.clampBandLevel(9, 0, 6))
        assertEquals(0.toShort(), AudioEqualizerPolicy.clampBandLevel(-4, 0, 6))
        assertEquals(2.toShort(), AudioEqualizerPolicy.clampBandLevel(5, 4, 2))
    }

    @Test
    fun normalize_values_clamps_out_of_range_and_falls_back_on_bad_length() {
        assertEquals(
            listOf<Short>(15, -15, 0, 3, -1),
            AudioEqualizerPolicy.normalizeValues(
                EqualizerPreset.FLAT,
                listOf<Short>(99, -99, 0, 3, -1),
            ),
        )
        assertEquals(
            AudioEqualizerPolicy.valuesFor(EqualizerPreset.ROCK),
            AudioEqualizerPolicy.normalizeValues(EqualizerPreset.ROCK, listOf<Short>(1, 2)),
        )
        assertEquals(
            AudioEqualizerPolicy.valuesFor(EqualizerPreset.POP),
            AudioEqualizerPolicy.normalizeValues(EqualizerPreset.POP, null),
        )
    }

    @Test
    fun validate_values_requires_five_bands_within_range() {
        assertTrue(AudioEqualizerPolicy.isValidBandValues(AudioEqualizerPolicy.valuesFor(EqualizerPreset.ROCK)))
        assertTrue(AudioEqualizerPolicy.isValidBandValues(listOf<Short>(-15, 0, 15, 0, 0)))
        assertFalse(AudioEqualizerPolicy.isValidBandValues(null))
        assertFalse(AudioEqualizerPolicy.isValidBandValues(listOf<Short>(0, 0, 0, 0)))
        assertFalse(AudioEqualizerPolicy.isValidBandValues(listOf<Short>(0, 0, 0, 0, 16)))
        assertFalse(AudioEqualizerPolicy.isValidBandValues(listOf<Short>(0, 0, 0, 0, -16)))
    }

    @Test
    fun parse_preset_accepts_known_names_and_falls_back_to_flat() {
        assertEquals(EqualizerPreset.ROCK, AudioEqualizerPolicy.parsePreset("rock"))
        assertEquals(EqualizerPreset.BASS_BOOST, AudioEqualizerPolicy.parsePreset(" BASS_BOOST "))
        assertEquals(EqualizerPreset.CLASSICAL, AudioEqualizerPolicy.parsePreset("Classical"))
        assertEquals(EqualizerPreset.FLAT, AudioEqualizerPolicy.parsePreset(null))
        assertEquals(EqualizerPreset.FLAT, AudioEqualizerPolicy.parsePreset(""))
        assertEquals(EqualizerPreset.FLAT, AudioEqualizerPolicy.parsePreset("unknown"))
    }

    @Test
    fun preset_labels_cover_all_entries_in_chinese() {
        assertEquals("平坦", AudioEqualizerPolicy.presetLabelZh(EqualizerPreset.FLAT))
        assertEquals("摇滚", AudioEqualizerPolicy.presetLabelZh(EqualizerPreset.ROCK))
        assertEquals("流行", AudioEqualizerPolicy.presetLabelZh(EqualizerPreset.POP))
        assertEquals("古典", AudioEqualizerPolicy.presetLabelZh(EqualizerPreset.CLASSICAL))
        assertEquals("低音增强", AudioEqualizerPolicy.presetLabelZh(EqualizerPreset.BASS_BOOST))
        assertEquals("自定义", AudioEqualizerPolicy.presetLabelZh(EqualizerPreset.CUSTOM))
    }

    @Test
    fun selectable_presets_exclude_custom_and_keep_display_order() {
        assertEquals(
            listOf(
                EqualizerPreset.FLAT,
                EqualizerPreset.ROCK,
                EqualizerPreset.POP,
                EqualizerPreset.CLASSICAL,
                EqualizerPreset.BASS_BOOST,
            ),
            AudioEqualizerPolicy.SELECTABLE_PRESETS,
        )
        assertFalse(EqualizerPreset.CUSTOM in AudioEqualizerPolicy.SELECTABLE_PRESETS)
    }

    @Test
    fun defaults_are_flat_and_disabled() {
        assertEquals(EqualizerPreset.FLAT, AudioEqualizerPolicy.DEFAULT_PRESET)
        assertFalse(AudioEqualizerPolicy.DEFAULT_ENABLED)
        assertEquals((-15).toShort(), AudioEqualizerPolicy.MIN_GAIN_DB)
        assertEquals(15.toShort(), AudioEqualizerPolicy.MAX_GAIN_DB)
    }

    @Test
    fun map_values_to_band_count_scales_proportionally() {
        val source = AudioEqualizerPolicy.valuesFor(EqualizerPreset.ROCK)
        assertEquals(source, AudioEqualizerPolicy.mapValuesToBandCount(source, 5))
        assertEquals(listOf<Short>(4, -1, 3), AudioEqualizerPolicy.mapValuesToBandCount(source, 3))
        assertEquals(listOf<Short>(4), AudioEqualizerPolicy.mapValuesToBandCount(source, 1))
        assertEquals(
            listOf<Short>(4, 4, 2, 2, -1, -1, 2, 2, 3, 3),
            AudioEqualizerPolicy.mapValuesToBandCount(source, 10),
        )
        assertEquals(emptyList<Short>(), AudioEqualizerPolicy.mapValuesToBandCount(source, 0))
        assertEquals(emptyList<Short>(), AudioEqualizerPolicy.mapValuesToBandCount(emptyList(), 5))
    }
}
