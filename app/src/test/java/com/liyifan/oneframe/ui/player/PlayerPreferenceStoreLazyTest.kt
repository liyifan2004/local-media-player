/*
[INPUT]: 依赖 JUnit 4、java.io.File 与 test.testing.KotlinSourceScanner；读取主源码 ui/player/PlayerPreferenceStores.kt
[OUTPUT]: 导出 PlayerPreferenceStoreLazyTest（播放器三套 SharedPreferences 存储惰性获取、构造期不读盘与 IO 预热门禁）
[POS]: test/ui/player 的播放器偏好存储结构门禁，锁定构造期不触发 getSharedPreferences 磁盘加载。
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
            "SharedPreferences 必须经 lazy 同步初始化代理获取",
            source.contains("private val delegate: SharedPreferences by lazy(LazyThreadSafetyMode.SYNCHRONIZED)"),
        )
        assertTrue(
            "三套存储适配器构造期只创建惰性代理",
            Regex("private val preferences = DeferredSharedPreferences\\(context, PREFERENCES_NAME\\)")
                .findAll(source).count() == 3,
        )
        val eagerAccess = Regex("private val preferences = context\\.applicationContext\\s*\\n?\\s*\\.getSharedPreferences")
        assertFalse("不得保留构造期急切 getSharedPreferences", eagerAccess.containsMatchIn(source))
        assertFalse(
            "不得在类成员初始化中直接调用 getSharedPreferences",
            Regex("private val \\w+ = [^\\n]*getSharedPreferences\\(").containsMatchIn(source),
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
            "预热异常经 AppLog 记录不抛出",
            source.contains("AppLog.w(PLAYER_PREFERENCES_TAG, "),
        )
    }
}
