/*
[INPUT]: 依赖 JUnit 4、java.io.File 与 test/testing.KotlinSourceScanner；依赖主源码 domain（SettingsCodec、AppSettings）并读取 ui/settings/SettingsLabelMappings.kt、SettingsComponents.kt 与 values/values-en strings_settings.xml
[OUTPUT]: 导出 PreferredLanguageOptionsTest（扩充常用语言码与别名解析、标签映射与中英字符串键集一致、LanguagePreferenceSection 由 SettingsCodec.PREFERRED_LANGUAGE_CODES 驱动，3 个用例）
[POS]: test/ui/settings 的首选音轨/字幕语言选项回归门禁。锁定跟随默认/中/英/日/韩/法/德/西/俄/葡/意选项在纯规则、资源映射与中英文案间保持一致。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.settings

import com.liyifan.oneframe.domain.SettingsCodec
import com.liyifan.oneframe.testing.KotlinSourceScanner
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PreferredLanguageOptionsTest {
    private val workingDir: File = File(System.getProperty("user.dir") ?: ".").absoluteFile
    private val mainJavaDir: File by lazy { KotlinSourceScanner.resolveMainJavaDir(workingDir) }

    private fun source(path: String): String =
        KotlinSourceScanner.kotlinSources(mainJavaDir)
            .first { KotlinSourceScanner.relativePath(it, mainJavaDir) == path }
            .readText(Charsets.UTF_8)

    private fun resource(relativePath: String): String {
        val candidates = listOf(
            File(workingDir, "src/main/res/$relativePath"),
            File(workingDir, "app/src/main/res/$relativePath"),
        )
        return candidates.first { it.isFile }.readText(Charsets.UTF_8)
    }

    @Test
    fun supported_codes_cover_follow_default_and_common_languages() {
        assertEquals(
            listOf("", "zh", "en", "ja", "ko", "fr", "de", "es", "ru", "pt", "it"),
            SettingsCodec.PREFERRED_LANGUAGE_CODES,
        )
        listOf(
            "zh-Hans" to "zh",
            "eng" to "en",
            "jpn" to "ja",
            "ko-KR" to "ko",
            "fre" to "fr",
            "ger" to "de",
            "spa" to "es",
            "rus" to "ru",
            "por" to "pt",
            "ita" to "it",
            "ar" to "",
        ).forEach { (raw, expected) ->
            assertEquals("parseLanguagePreference($raw)", expected, SettingsCodec.parseLanguagePreference(raw))
        }
    }

    @Test
    fun label_mappings_and_strings_cover_every_supported_code() {
        val mappings = source("ui/settings/SettingsLabelMappings.kt")
        val expectedMappings = listOf(
            "\"zh\" -> R.string.settings_language_chinese",
            "\"en\" -> R.string.settings_language_english",
            "\"ja\" -> R.string.settings_language_japanese",
            "\"ko\" -> R.string.settings_language_korean",
            "\"fr\" -> R.string.settings_language_french",
            "\"de\" -> R.string.settings_language_german",
            "\"es\" -> R.string.settings_language_spanish",
            "\"ru\" -> R.string.settings_language_russian",
            "\"pt\" -> R.string.settings_language_portuguese",
            "\"it\" -> R.string.settings_language_italian",
        )
        val zh = resource("values/strings_settings.xml")
        val en = resource("values-en/strings_settings.xml")
        expectedMappings.forEach { mapping ->
            assertTrue("缺少映射 $mapping", mappings.contains(mapping))
            val key = mapping.substringAfter("R.string.")
            assertTrue("中文缺少 $key", zh.contains("name=\"$key\""))
            assertTrue("英文缺少 $key", en.contains("name=\"$key\""))
        }
        listOf(
            "settings_language_follow_default" to ("跟随默认" to "Follow default"),
            "settings_language_korean" to ("韩语" to "Korean"),
            "settings_language_french" to ("法语" to "French"),
            "settings_language_german" to ("德语" to "German"),
            "settings_language_spanish" to ("西班牙语" to "Spanish"),
            "settings_language_russian" to ("俄语" to "Russian"),
            "settings_language_portuguese" to ("葡萄牙语" to "Portuguese"),
            "settings_language_italian" to ("意大利语" to "Italian"),
        ).forEach { (key, values) ->
            assertTrue("中文文案不符 $key", zh.contains("<string name=\"$key\">${values.first}</string>"))
            assertTrue("英文文案不符 $key", en.contains("<string name=\"$key\">${values.second}</string>"))
        }
    }

    @Test
    fun language_preference_section_is_driven_by_shared_supported_codes() {
        val components = source("ui/settings/SettingsComponents.kt")
        val sectionStart = components.indexOf("internal fun LanguagePreferenceSection(")
        val sectionEnd = components.indexOf("@Composable\ninternal fun SwitchRow(", sectionStart)
        assertTrue("找不到 LanguagePreferenceSection 实现", sectionStart >= 0 && sectionEnd > sectionStart)
        val section = components.substring(sectionStart, sectionEnd)
        assertTrue(
            "首选语言选项必须遍历 SettingsCodec.PREFERRED_LANGUAGE_CODES 并经资源映射渲染",
            section.contains("SettingsCodec.PREFERRED_LANGUAGE_CODES.forEach") &&
                section.contains("stringResource(preferredLanguageLabelRes(code))") &&
                section.contains("FlowRow("),
        )
    }
}
