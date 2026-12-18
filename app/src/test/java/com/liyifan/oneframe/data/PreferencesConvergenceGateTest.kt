/*
[INPUT]: 依赖 JUnit 4、java.io.File 与 test.testing.KotlinSourceScanner；读取主源码 data/AppPreferences.kt、data/AppSettingsRepository.kt、data/LyricsAssociationStore.kt、data/SubtitleAssociationStore.kt、data/AppLanguageStore.kt 与 ui 层六处偏好存储（FolderPreferences、NetworkMediaHistoryStore、ImportBrowseStateStore、PlayerNotificationPermission、SearchViewModel、PlayerPreferenceStores）
[OUTPUT]: 导出 PreferencesConvergenceGateTest（data 层与 UI 层 SharedPreferences 收敛门禁：统一经 AppPreferences 惰性获取与安全编辑、禁止急切 getSharedPreferences、AppLanguageStore 保留 attach 上下文直接读取例外、store 经 AppPreferences 共享异常与提交语义并保留测试注入入口）
[POS]: test/data 的 ENG-11 偏好存储源码门禁。锁定延迟获取、异常记录、apply/commit 语义唯一来源与测试可替换入口，覆盖数据层与 UI 层存储。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.data

import com.liyifan.oneframe.testing.KotlinSourceScanner
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PreferencesConvergenceGateTest {
    private val workingDir: File = File(System.getProperty("user.dir") ?: ".").absoluteFile
    private val mainJavaDir: File by lazy { KotlinSourceScanner.resolveMainJavaDir(workingDir) }

    private fun rawSource(relativePath: String): String =
        File(mainJavaDir, "com/liyifan/oneframe/$relativePath").readText(Charsets.UTF_8)

    private fun code(relativePath: String): String =
        KotlinSourceScanner.maskNonCode(rawSource(relativePath))

    @Test
    fun app_preferences_is_lazy_exception_logged_and_test_replaceable() {
        val storeCode = code("data/AppPreferences.kt")
        assertTrue(
            "偏好后端必须经 lazy(SYNCHRONIZED) 在首次读写时获取",
            storeCode.contains("private val file: PreferenceFile by lazy(LazyThreadSafetyMode.SYNCHRONIZED)"),
        )
        assertTrue(
            "构造期不得直接 getSharedPreferences，唯一调用位于惰性 provider 内",
            Regex("""getSharedPreferences\(""").findAll(storeCode).count() == 1 &&
                storeCode.indexOf("by lazy(LazyThreadSafetyMode.SYNCHRONIZED)") <
                storeCode.indexOf("getSharedPreferences("),
        )
        assertTrue(
            "统一封装必须提供类型读写、安全编辑与 apply/commit 两种提交语义",
            storeCode.contains("fun getString(") &&
                storeCode.contains("fun readString(") &&
                storeCode.contains("fun getBoolean(") &&
                storeCode.contains("fun getLong(") &&
                storeCode.contains("fun getInt(") &&
                storeCode.contains("fun getFloat(") &&
                storeCode.contains("fun contains(") &&
                storeCode.contains("fun edit(") &&
                storeCode.contains("fun commit(): Boolean") &&
                storeCode.contains("fun apply(): Boolean") &&
                storeCode.contains("suspend fun <T> readOnIo(") &&
                storeCode.contains("suspend fun editOnIo("),
        )
        assertTrue(
            "异常必须经 AppLog 记录并返回安全回退",
            rawSource("data/AppPreferences.kt").contains("AppLog.w(") &&
                storeCode.contains("catch (error: Exception)"),
        )
        assertTrue(
            "提供内部 backend/provider 构造供单测注入假偏好文件",
            storeCode.contains("internal interface PreferenceFile") &&
                storeCode.contains("internal interface PreferenceEditor") &&
                storeCode.contains("internal constructor(") &&
                storeCode.contains("fileProvider: () -> PreferenceFile"),
        )
    }

    @Test
    fun data_stores_route_shared_preferences_through_app_preferences() {
        val repository = rawSource("data/AppSettingsRepository.kt")
        val repositoryCode = code("data/AppSettingsRepository.kt")
        assertFalse(
            "AppSettingsRepository 不得直接 getSharedPreferences",
            repositoryCode.contains("getSharedPreferences("),
        )
        assertTrue(
            "AppSettingsRepository 必须经 AppPreferences 读写并在保存/清空时传入失败日志",
            repositoryCode.contains("AppPreferences(appContext, SettingsCodec.PREFERENCES_NAME, TAG)") &&
                repository.contains("preferences.edit(\"保存应用设置失败\")") &&
                repository.contains("preferences.edit(\"清空应用设置失败\").clear().commit()"),
        )
        listOf(
            "data/LyricsAssociationStore.kt",
            "data/SubtitleAssociationStore.kt",
        ).forEach { path ->
            val storeCode = code(path)
            assertTrue(
                "$path 必须经 AppPreferences 封装偏好读写",
                storeCode.contains("AppPreferences(context, PREFERENCES_NAME, TAG)") &&
                    !storeCode.contains("getSharedPreferences(") &&
                    !storeCode.contains("runCatching"),
            )
            assertTrue(
                "$path 必须提供可注入 AppPreferences 的内部构造供测试替换",
                storeCode.contains("internal constructor(") &&
                    storeCode.contains("preferences: AppPreferences"),
            )
        }
    }

    @Test
    fun ui_stores_route_shared_preferences_through_app_preferences() {
        val stores = listOf(
            "ui/folder/FolderPreferences.kt",
            "ui/home/NetworkMediaHistoryStore.kt",
            "ui/importflow/ImportBrowseStateStore.kt",
            "ui/player/PlayerNotificationPermission.kt",
            "ui/search/SearchViewModel.kt",
        )
        stores.forEach { path ->
            val storeCode = code(path)
            assertFalse(
                "$path 不得直接 getSharedPreferences",
                storeCode.contains("getSharedPreferences("),
            )
        }
        listOf(
            "ui/folder/FolderPreferences.kt",
            "ui/home/NetworkMediaHistoryStore.kt",
            "ui/importflow/ImportBrowseStateStore.kt",
            "ui/player/PlayerNotificationPermission.kt",
            "ui/search/SearchViewModel.kt",
        ).forEach { path ->
            val storeCode = code(path)
            assertTrue(
                "$path 必须经 AppPreferences 构造偏好后端",
                storeCode.contains("AppPreferences(") &&
                    storeCode.contains("preferences: AppPreferences"),
            )
        }
        val playerStores = code("ui/player/PlayerPreferenceStores.kt")
        assertFalse(
            "ui/player/PlayerPreferenceStores.kt 不得直接 getSharedPreferences",
            playerStores.contains("getSharedPreferences("),
        )
        assertTrue(
            "ui/player/PlayerPreferenceStores.kt 经 AppPreferences 薄适配与直接注入读写三套播放器偏好",
            playerStores.contains("private val preferences = AppPreferences(context, fileName, PLAYER_PREFERENCES_TAG)") &&
                Regex("""AppPreferences\(context, PREFERENCES_NAME, PLAYER_PREFERENCES_TAG\)""")
                    .findAll(playerStores).count() == 3 &&
                playerStores.contains("fun edit(): AppPreferencesEditor"),
        )
    }

    @Test
    fun app_language_store_keeps_attach_context_direct_read_exception() {
        val storeCode = code("data/AppLanguageStore.kt")
        assertEquals(
            "AppLanguageStore 必须保留经传入 Context 直接读取小文件与旧 app_settings 两个入口",
            2,
            Regex("""getSharedPreferences\(""").findAll(storeCode).count(),
        )
        assertTrue(
            "AppLanguageStore 不得改用 applicationContext 或 AppPreferences 惰性后端，避免 attachBaseContext 语义变化",
            storeCode.contains("context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)") &&
                storeCode.contains("context.getSharedPreferences(SettingsCodec.PREFERENCES_NAME, Context.MODE_PRIVATE)") &&
                !storeCode.contains("AppPreferences("),
        )
    }
}
