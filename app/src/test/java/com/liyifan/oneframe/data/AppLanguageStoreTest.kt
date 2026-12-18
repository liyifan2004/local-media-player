/*
[INPUT]: 依赖 JUnit 4、java.io.File 与 test/testing.KotlinSourceScanner；读取主源码 data/AppLanguageStore.kt、data/AppSettingsRepository.kt 与 OneFrameApplication.kt
[OUTPUT]: 导出 AppLanguageStoreTest（独立极小 app_language 单键文件与进程内缓存源码门禁、仓库语言写入/备份恢复/恢复默认同步小文件与 attach 委托读取门禁、Application 后台 IO 迁移旧 app_settings 语言键门禁，3 个用例）
[POS]: test/data 的应用语言轻量存储回归门禁。锁定 attachBaseContext 不再主线程解析整个 app_settings，小文件单键与缓存、旧键兼容迁移、备份/重置同步与 Application 后台迁移接线。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.data

import com.liyifan.oneframe.testing.KotlinSourceScanner
import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

class AppLanguageStoreTest {
    private val workingDir: File = File(System.getProperty("user.dir") ?: ".").absoluteFile
    private val mainJavaDir: File by lazy { KotlinSourceScanner.resolveMainJavaDir(workingDir) }

    private fun rawSource(path: String): String =
        KotlinSourceScanner.kotlinSources(mainJavaDir)
            .first { KotlinSourceScanner.relativePath(it, mainJavaDir) == path }
            .readText(Charsets.UTF_8)

    private fun codeOf(path: String): String = KotlinSourceScanner.maskNonCode(rawSource(path))

    @Test
    fun store_uses_dedicated_tiny_preferences_single_key_and_process_cache() {
        val raw = rawSource("data/AppLanguageStore.kt")
        val code = codeOf("data/AppLanguageStore.kt")
        assertTrue(
            "语言存储必须使用独立极小 app_language 文件与单一 app_language 键",
            raw.contains("const val PREFERENCES_NAME: String = \"app_language\"") &&
                raw.contains("KEY_APP_LANGUAGE: String = \"app_language\""),
        )
        assertTrue(
            "小文件与小键读取必须经传入 Context 直接 getSharedPreferences，避免依赖 ApplicationContext",
            code.contains("context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)") &&
                code.contains("context.getSharedPreferences(SettingsCodec.PREFERENCES_NAME, Context.MODE_PRIVATE)"),
        )
        assertTrue(
            "current 必须优先返回进程内缓存，仅在缓存缺失时读盘",
            code.contains("cachedLanguage?.let { return it }") &&
                code.indexOf("cachedLanguage?.let { return it }") < code.indexOf("private fun readPersisted("),
        )
        assertTrue(
            "小文件缺失时必须一次性回退读取旧 app_settings 的 app_language 键",
            code.contains("if (small.contains(KEY_APP_LANGUAGE))") &&
                raw.contains("KEY_APP_LANGUAGE: String = \"app_language\"") &&
                code.contains("readLegacyPersisted(context)") &&
                code.contains("preferences.getString(SettingsCodec.KEY_APP_LANGUAGE, null)"),
        )
        assertTrue(
            "写入必须同步进程内缓存并只写单键小文件，异常记录 AppLog 并回滚缓存",
            code.contains("smallPreferences(context).edit()") &&
                code.contains(".putString(KEY_APP_LANGUAGE, AppLanguagePolicy.storageKey(normalized))") &&
                code.contains("cachedLanguage = previous") &&
                raw.contains("AppLog.w(TAG,"),
        )
    }

    @Test
    fun repository_mirrors_language_changes_backup_restore_and_reset_to_small_store() {
        val repository = codeOf("data/AppSettingsRepository.kt")
        assertTrue(
            "仓库构造读取、setAppLanguage 与语言变化均同步写入小文件",
            repository.contains("AppLanguageStore.update(appContext, _settings.value.appLanguage)") &&
                repository.contains("fun setAppLanguage(") &&
                repository.contains("AppLanguageStore.update(appContext, next.appLanguage)") &&
                repository.contains("if (next.appLanguage != _settings.value.appLanguage)"),
        )
        assertTrue(
            "applyBackup 仍在 update 内清洗 appLanguage，因此恢复备份同步写入小文件",
            repository.contains("appLanguage = AppLanguagePolicy.parse(") &&
                repository.contains("SettingsCodec.encodeAppLanguageKey(next.appLanguage)") &&
                repository.contains("AppLanguageStore.update(appContext, next.appLanguage)"),
        )
        assertTrue(
            "resetToDefaults 清空 app_settings 后把小文件恢复为默认 SYSTEM",
            repository.contains("val defaults = AppSettings()") &&
                repository.contains("AppLanguageStore.update(appContext, defaults.appLanguage)") &&
                repository.indexOf("AppLanguageStore.update(appContext, defaults.appLanguage)") <
                repository.indexOf("_settings.value = defaults"),
        )
        assertTrue(
            "attachBaseContext 读取入口委托 AppLanguageStore.current 并在异常时回退默认 SYSTEM",
            repository.contains("fun readPersistedAppLanguage(context: Context): AppLanguage") &&
                repository.contains("AppLanguageStore.current(context)") &&
                repository.contains("AppLanguagePolicy.DEFAULT_OPTION"),
        )
    }

    @Test
    fun application_migrates_legacy_language_on_background_io() {
        val application = codeOf("OneFrameApplication.kt")
        assertTrue(
            "Application.attachBaseContext 必须经 withAppLocale 包装资源上下文",
            application.contains("override fun attachBaseContext(base: Context)") &&
                application.contains("super.attachBaseContext(base.withAppLocale())"),
        )
        val startupIndex = application.indexOf("startupScope.launch")
        val migrationIndex = application.indexOf("AppLanguageStore.migrateLegacyIfNeeded(this@OneFrameApplication)")
        assertTrue(
            "旧 app_settings 语言键迁移必须在后台 IO 启动作用域执行一次",
            startupIndex >= 0 && migrationIndex > startupIndex &&
                application.contains("AppLanguageStore.migrateLegacyIfNeeded("),
        )
    }
}
