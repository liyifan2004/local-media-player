/*
[INPUT]: 依赖 JUnit 4；依赖主源码 domain.SettingsCodec、AppThemeId、SpeedApplyScope、AppSettings
[OUTPUT]: 导出 SettingsCodecTest（主题、倍速作用域、双击步长与数值设置解析回退测试）
[POS]: domain 层设置编解码规则的单元测试。锁定未知存储值回退默认值、非法步长回退 10 秒与速度夹取。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.localmediaplayer.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsCodecTest {
    @Test
    fun theme_id_parses_known_keys_and_falls_back_to_aurora() {
        assertEquals(AppThemeId.AURORA, SettingsCodec.parseThemeId("aurora"))
        assertEquals(AppThemeId.OBSIDIAN, SettingsCodec.parseThemeId("obsidian"))
        assertEquals(AppThemeId.AMBER_DUSK, SettingsCodec.parseThemeId("amber_dusk"))
        assertEquals(AppThemeId.JADE_MIST, SettingsCodec.parseThemeId("jade_mist"))
        assertEquals(AppThemeId.AURORA, SettingsCodec.parseThemeId("unknown"))
        assertEquals(AppThemeId.AURORA, SettingsCodec.parseThemeId(null))
    }

    @Test
    fun speed_scope_parses_known_keys_and_falls_back_to_remember_globally() {
        assertEquals(SpeedApplyScope.CURRENT_MEDIA, SettingsCodec.parseSpeedScope("current_media"))
        assertEquals(SpeedApplyScope.REMEMBER_GLOBALLY, SettingsCodec.parseSpeedScope("remember_globally"))
        assertEquals(SpeedApplyScope.REMEMBER_GLOBALLY, SettingsCodec.parseSpeedScope("bogus"))
        assertEquals(SpeedApplyScope.REMEMBER_GLOBALLY, SettingsCodec.parseSpeedScope(null))
    }

    @Test
    fun double_tap_step_accepts_only_supported_values() {
        assertEquals(5_000L, SettingsCodec.parseDoubleTapStep(5_000L))
        assertEquals(10_000L, SettingsCodec.parseDoubleTapStep(10_000L))
        assertEquals(15_000L, SettingsCodec.parseDoubleTapStep(15_000L))
        assertEquals(30_000L, SettingsCodec.parseDoubleTapStep(30_000L))
        assertEquals(10_000L, SettingsCodec.parseDoubleTapStep(12_000L))
        assertEquals(10_000L, SettingsCodec.parseDoubleTapStep(null))
    }

    @Test
    fun app_volume_level_parses_clamps_and_defaults_to_normal() {
        assertEquals(1f, SettingsCodec.parseAppVolumeLevel(null), 0.0001f)
        assertEquals(1.5f, SettingsCodec.parseAppVolumeLevel(1.5f), 0.0001f)
        assertEquals(2f, SettingsCodec.parseAppVolumeLevel(9f), 0.0001f)
        assertEquals(0f, SettingsCodec.parseAppVolumeLevel(-1f), 0.0001f)
        assertEquals(1f, SettingsCodec.parseAppVolumeLevel(Float.NaN), 0.0001f)
        assertEquals(1f, AppSettings().appVolumeLevel, 0.0001f)
    }

    @Test
    fun booleans_and_speed_use_defaults_and_clamping() {
        assertTrue(SettingsCodec.parseBoolean(null, default = true))
        assertFalse(SettingsCodec.parseBoolean(false, default = true))
        assertEquals(1f, SettingsCodec.sanitizeSpeed(Float.NaN), 0.0001f)
        assertEquals(4f, SettingsCodec.sanitizeSpeed(8f), 0.0001f)
        assertEquals(0.25f, SettingsCodec.sanitizeSpeed(0.1f), 0.0001f)
        assertEquals(AppThemeId.AURORA, AppSettings().themeId)
        assertEquals(10_000L, AppSettings().doubleTapSeekStepMs)
        assertEquals(2f, AppSettings().longPressSpeed, 0.0001f)
    }
}
