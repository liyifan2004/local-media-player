/*
[INPUT]: 依赖 JUnit 4、java.io.File 与 test.testing.KotlinSourceScanner；读取主源码 ui/player/PlayerPreferenceStores.kt
[OUTPUT]: 导出 PlayerPreferenceStoreLazyTest（播放器传输存储经 AppPreferences 惰性获取、构造期不读盘、薄适配转发与 IO 预热门禁）
[POS]: test/ui/player 的播放器偏好存储结构门禁，锁定构造期不触发偏好文件磁盘加载且统一经 AppPreferences 读写。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import com.liyifan.oneframe.testing.KotlinSourceScanner
import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayerPreferenceStoreLazyTest {
    private val source: String by lazy {
        val workingDir = File(System.getProperty("user.dir") ?: ".").absoluteFile
        val mainJavaDir = KotlinSourceScanner.resolveMainJavaDir(workingDir)
        KotlinSourceScanner.maskNonCode(
            File(mainJavaDir, "com/liyifan/oneframe/ui/player/PlayerPreferenceStores.kt")
                .readText(Charsets.UTF_8),
        )
    }

    @Test
    fun shared_preferences_are_obtained_lazily() {
        assertTrue(
            "三套存储适配器经 AppPreferences 惰性封装并保留测试注入构造",
            Regex("private val preferences = AppPreferences\\(context, PREFERENCES_NAME, PLAYER_PREFERENCES_TAG\\)")
                .findAll(source).count() == 3 &&
                Regex("internal constructor\\(\\s*private val preferences: AppPreferences")
                    .findAll(source).count() == 3,
        )
        assertTrue(
            "DeferredSharedPreferences 薄适配必须转发到 AppPreferences",
            source.contains("private val preferences = AppPreferences(context, fileName, PLAYER_PREFERENCES_TAG)") &&
                source.contains("fun edit(): AppPreferencesEditor = preferences.edit("),
        )
        assertFalse(
            "ui/player 偏好适配不得直接调用 getSharedPreferences",
            source.contains("getSharedPreferences("),
        )
    }

    @Test
    fun warm_up_runs_on_io_dispatcher_and_probes_three_files() {
        assertTrue(
            "预热入口必须在 Dispatchers.IO 上执行",
            source.contains("internal object PlayerPreferenceStoreWarmUp") &&
                Regex("withContext\\(Dispatchers\\.IO\\)\\s*\\{").containsMatchIn(source),
        )
        assertTrue(
            "预热覆盖亮度、轨道与外挂字幕三套偏好文件名",
            source.contains("SharedPreferencesPlayerBrightnessStorage.PREFERENCES_NAME") &&
                source.contains("SharedPreferencesPlayerTrackPreferenceStorage.PREFERENCES_NAME") &&
                source.contains("SharedPreferencesExternalSubtitleTransformStore.PREFERENCES_NAME"),
        )
        assertTrue(
            "预热经 DeferredSharedPreferences 转发到 AppPreferences（异常由 AppPreferences 记录 AppLog 不抛出）",
            source.contains("DeferredSharedPreferences(appContext, fileName).warmUp()"),
        )
    }
}
