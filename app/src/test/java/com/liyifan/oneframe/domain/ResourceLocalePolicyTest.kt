/*
[INPUT]: 依赖 JUnit 4、java.util.Locale、java.io.File、domain.resolveResourceLocaleOverride 与 Application/MainActivity 源码
[OUTPUT]: 导出 ResourceLocalePolicyTest，覆盖中/英文保留系统解析、其他语言回退英文、显式应用语言覆盖系统语言与宿主 attachBaseContext 接线门禁
[POS]: domain 资源语言回退与显式应用语言纯规则单测。与 OneFrameApplication/MainActivity 的 attachBaseContext 接线对应。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.domain

import java.io.File
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ResourceLocalePolicyTest {
    @Test
    fun chinese_and_english_keep_system_resolution() {
        assertNull(resolveResourceLocaleOverride(Locale.SIMPLIFIED_CHINESE))
        assertNull(resolveResourceLocaleOverride(Locale.TRADITIONAL_CHINESE))
        assertNull(resolveResourceLocaleOverride(Locale.CHINA))
        assertNull(resolveResourceLocaleOverride(Locale.ENGLISH))
        assertNull(resolveResourceLocaleOverride(Locale.US))
        assertNull(resolveResourceLocaleOverride(Locale.UK))
    }

    @Test
    fun other_languages_fall_back_to_english_resources() {
        assertEquals(Locale.ENGLISH, resolveResourceLocaleOverride(Locale.JAPANESE))
        assertEquals(Locale.ENGLISH, resolveResourceLocaleOverride(Locale.FRENCH))
        assertEquals(Locale.ENGLISH, resolveResourceLocaleOverride(Locale.KOREAN))
        assertEquals(Locale.ENGLISH, resolveResourceLocaleOverride(Locale.GERMANY))
        assertEquals(Locale.ENGLISH, resolveResourceLocaleOverride(null))
    }

    @Test
    fun explicit_app_language_overrides_system_locale() {
        assertEquals(
            Locale.SIMPLIFIED_CHINESE,
            resolveResourceLocaleOverride(Locale.US, AppLanguage.CHINESE),
        )
        assertEquals(
            Locale.SIMPLIFIED_CHINESE,
            resolveResourceLocaleOverride(Locale.JAPANESE, AppLanguage.CHINESE),
        )
        assertEquals(
            Locale.SIMPLIFIED_CHINESE,
            resolveResourceLocaleOverride(null, AppLanguage.CHINESE),
        )
        assertEquals(
            Locale.ENGLISH,
            resolveResourceLocaleOverride(Locale.SIMPLIFIED_CHINESE, AppLanguage.ENGLISH),
        )
        assertEquals(
            Locale.ENGLISH,
            resolveResourceLocaleOverride(Locale.JAPANESE, AppLanguage.ENGLISH),
        )
        assertEquals(
            Locale.ENGLISH,
            resolveResourceLocaleOverride(null, AppLanguage.ENGLISH),
        )
    }

    @Test
    fun system_choice_keeps_chinese_english_resolution_and_other_language_english_fallback() {
        assertNull(resolveResourceLocaleOverride(Locale.SIMPLIFIED_CHINESE, AppLanguage.SYSTEM))
        assertNull(resolveResourceLocaleOverride(Locale.ENGLISH, AppLanguage.SYSTEM))
        assertEquals(
            Locale.ENGLISH,
            resolveResourceLocaleOverride(Locale.JAPANESE, AppLanguage.SYSTEM),
        )
        assertEquals(
            Locale.ENGLISH,
            resolveResourceLocaleOverride(null, AppLanguage.SYSTEM),
        )
    }

    @Test
    fun application_and_activity_attach_english_fallback_context() {
        val root = listOf(File("src/main/java/com/liyifan/oneframe"), File("app/src/main/java/com/liyifan/oneframe"))
            .firstOrNull { it.exists() } ?: error("source root not found")
        listOf("OneFrameApplication.kt", "MainActivity.kt").forEach { name ->
            val source = File(root, name).readText()
            assertTrue("$name 应覆写 attachBaseContext", source.contains("override fun attachBaseContext("))
            assertTrue("$name 应调用 resolveResourceLocaleOverride", source.contains("resolveResourceLocaleOverride("))
            assertTrue(
                "$name 应在 attachBaseContext 读取持久化应用语言并传入解析规则",
                source.contains("AppSettingsRepository.readPersistedAppLanguage(") &&
                    Regex("""resolveResourceLocaleOverride\([\s\S]*?appLanguage,[\s\S]*?\)""")
                        .containsMatchIn(source),
            )
            assertTrue("$name 应用配置覆盖", source.contains("createConfigurationContext(configuration)"))
        }
    }
}
