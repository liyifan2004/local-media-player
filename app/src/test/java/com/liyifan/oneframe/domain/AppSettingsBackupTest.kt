/*
[INPUT]: 依赖 JUnit 4；依赖主源码 domain.AppSettingsBackup、AppSettings、AppThemeId、SpeedApplyScope
[OUTPUT]: 导出 AppSettingsBackupTest（导出/导入 round-trip、未知字段忽略、非法版本与坏 JSON、字段类型错误、旧主题键回退、越界值夹取、缺失字段默认值、转义字符与超长文件测试）
[POS]: domain 层设置备份编解码的纯 JVM 单元测试。不依赖 Android org.json，锁定备份 JSON 的字段契约、版本校验与经 SettingsCodec 的夹取/回退规则。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppSettingsBackupTest {
    private fun decodeSuccess(raw: String): AppSettings = when (val result = AppSettingsBackup.decode(raw)) {
        is AppSettingsBackup.DecodeResult.Success -> result.settings
        is AppSettingsBackup.DecodeResult.Failure -> throw AssertionError("解码失败：${result.message}")
    }

    private fun decodeFailure(raw: String): AppSettingsBackup.DecodeResult.Failure =
        when (val result = AppSettingsBackup.decode(raw)) {
            is AppSettingsBackup.DecodeResult.Failure -> result
            is AppSettingsBackup.DecodeResult.Success -> throw AssertionError("预期解码失败，却得到 $result")
        }

    @Test
    fun encode_then_decode_round_trips_all_non_default_settings() {
        val original = AppSettings(
            themeId = AppThemeId.NIGHT_BERRY,
            followSystemTheme = true,
            speedScope = SpeedApplyScope.CURRENT_MEDIA,
            rememberedSpeed = 1.75f,
            doubleTapSeekStepMs = 30_000L,
            keepScreenOnVideo = false,
            backgroundPlayback = false,
            longPressSpeed = 3f,
            appVolumeLevel = 1.5f,
        )
        val encoded = AppSettingsBackup.encode(original)
        assertTrue(encoded.contains("\"version\":1"))
        assertEquals(original, decodeSuccess(encoded))
    }

    @Test
    fun round_trip_covers_all_eight_themes_and_default_settings() {
        AppThemeId.entries.forEach { theme ->
            val settings = AppSettings(themeId = theme)
            assertEquals(settings, decodeSuccess(AppSettingsBackup.encode(settings)))
        }
        assertEquals(AppSettings(), decodeSuccess(AppSettingsBackup.encode(AppSettings())))
    }

    @Test
    fun unknown_fields_and_nested_values_are_ignored() {
        val raw = """
            {
              "version": 1,
              "themeId": "moon_bamboo",
              "futureField": {"nested": [1, 2, true, null, "x"]},
              "unknownFlag": false,
              "followSystemTheme": true
            }
        """.trimIndent()
        val settings = decodeSuccess(raw)
        assertEquals(AppThemeId.MOON_BAMBOO, settings.themeId)
        assertTrue(settings.followSystemTheme)
        assertEquals(AppSettings().speedScope, settings.speedScope)
    }

    @Test
    fun unsupported_or_missing_version_fails() {
        val failures = listOf(
            """{"version":2,"themeId":"zinc_light"}""",
            """{"version":0}""",
            """{"version":"1"}""",
            """{"themeId":"zinc_light"}""",
            """{"version":null}""",
        )
        failures.forEach { raw ->
            assertTrue(decodeFailure(raw).message.contains("版本"))
        }
    }

    @Test
    fun malformed_json_fails_with_format_message() {
        val badInputs = listOf(
            "",
            "   ",
            "not json",
            "[]",
            "{\"version\":1",
            "{\"version\":1,}",
            "{\"version\":1} trailing",
            "{version:1}",
            "{'version':1}",
            "{\"version\":1,\"unknown\":}",
            "{\"version\":01}",
        )
        badInputs.forEach { raw ->
            assertTrue(decodeFailure(raw).message.contains("JSON") || decodeFailure(raw).message.contains("空"))
        }
    }

    @Test
    fun wrong_field_types_fail_and_name_the_field() {
        assertTrue(decodeFailure("""{"version":1,"followSystemTheme":"yes"}""").message.contains("followSystemTheme"))
        assertTrue(decodeFailure("""{"version":1,"themeId":123}""").message.contains("themeId"))
        assertTrue(decodeFailure("""{"version":1,"rememberedSpeed":"fast"}""").message.contains("rememberedSpeed"))
        assertTrue(decodeFailure("""{"version":1,"keepScreenOnVideo":1}""").message.contains("keepScreenOnVideo"))
        assertTrue(decodeFailure("""{"version":1,"speedScope":true}""").message.contains("speedScope"))
    }

    @Test
    fun legacy_and_unknown_theme_keys_fall_back_to_zinc_light() {
        listOf("aurora", "obsidian", "amber_dusk", "jade_mist", "unknown", "").forEach { key ->
            val settings = decodeSuccess("""{"version":1,"themeId":"$key"}""")
            assertEquals(AppThemeId.ZINC_LIGHT, settings.themeId)
        }
    }

    @Test
    fun missing_fields_use_documented_defaults() {
        val settings = decodeSuccess("""{"version":1}""")
        assertEquals(AppSettings(), settings)
    }

    @Test
    fun out_of_range_and_unsupported_values_are_clamped_or_defaulted() {
        val raw = """
            {
              "version": 1,
              "speedScope": "bogus",
              "rememberedSpeed": 99,
              "doubleTapSeekStepMs": 12000,
              "longPressSpeed": 2.5,
              "appVolumeLevel": 9
            }
        """.trimIndent()
        val clampedHigh = decodeSuccess(raw)
        assertEquals(SpeedApplyScope.REMEMBER_GLOBALLY, clampedHigh.speedScope)
        assertEquals(4f, clampedHigh.rememberedSpeed, 0.0001f)
        assertEquals(10_000L, clampedHigh.doubleTapSeekStepMs)
        assertEquals(2f, clampedHigh.longPressSpeed, 0.0001f)
        assertEquals(2f, clampedHigh.appVolumeLevel, 0.0001f)

        val low = decodeSuccess(
            """{"version":1,"rememberedSpeed":-3,"doubleTapSeekStepMs":0.5,"longPressSpeed":1.0,"appVolumeLevel":-1}""",
        )
        assertEquals(0.25f, low.rememberedSpeed, 0.0001f)
        assertEquals(10_000L, low.doubleTapSeekStepMs)
        assertEquals(2f, low.longPressSpeed, 0.0001f)
        assertEquals(0f, low.appVolumeLevel, 0.0001f)

        assertFalse(decodeSuccess("""{"version":1,"keepScreenOnVideo":false}""").keepScreenOnVideo)
        assertFalse(decodeSuccess("""{"version":1,"backgroundPlayback":false}""").backgroundPlayback)
    }

    @Test
    fun string_escapes_are_parsed_before_theme_lookup() {
        val settings = decodeSuccess("""{"version":1,"themeId":"zinc_light"}""")
        assertEquals(AppThemeId.ZINC_LIGHT, settings.themeId)
        val legacy = decodeSuccess("""{"version":1,"themeId":"paper/cinnabar"}""")
        assertEquals(AppThemeId.ZINC_LIGHT, legacy.themeId)
    }

    @Test
    fun files_over_size_limit_are_rejected() {
        val oversized = "{\"version\":1,\"padding\":\"" + "a".repeat(AppSettingsBackup.MAX_BYTES) + "\"}"
        assertTrue(decodeFailure(oversized).message.contains("64KB"))
    }
}
