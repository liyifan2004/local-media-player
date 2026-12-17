/*
[INPUT]: 依赖 JUnit 4、java.io.File 与 test.testing.KotlinSourceScanner；依赖主源码 ui.player.shouldShowRecordingResult
[OUTPUT]: 导出 PlayerRecordingPrefsPolicyTest（录屏结果提示去重纯规则与 SharedPreferences 异步读盘源码门禁）
[POS]: test/ui/player 的录屏偏好加载规则单元测试。锁定 player_recording_prefs 读取不阻塞主线程、异步加载完成前不误判提示、同结果只提示一次。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import com.liyifan.oneframe.testing.KotlinSourceScanner
import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayerRecordingPrefsPolicyTest {
    @Test
    fun result_hud_waits_for_async_preferences_and_dedupes_result_id() {
        assertFalse(shouldShowRecordingResult(currentResultId = 5L, lastShownResultId = 0L, preferencesLoaded = false))
        assertTrue(shouldShowRecordingResult(currentResultId = 5L, lastShownResultId = 0L, preferencesLoaded = true))
        assertFalse(shouldShowRecordingResult(currentResultId = 5L, lastShownResultId = 5L, preferencesLoaded = true))
        assertTrue(shouldShowRecordingResult(currentResultId = 6L, lastShownResultId = 5L, preferencesLoaded = true))
        assertFalse(shouldShowRecordingResult(currentResultId = 0L, lastShownResultId = 0L, preferencesLoaded = true))
    }

    @Test
    fun recording_preferences_are_loaded_asynchronously_off_main_thread() {
        val workingDir = File(System.getProperty("user.dir") ?: ".").absoluteFile
        val mainJavaDir = KotlinSourceScanner.resolveMainJavaDir(workingDir)
        val source = KotlinSourceScanner.maskNonCode(
            File(mainJavaDir, "com/liyifan/oneframe/ui/player/PlayerScreenRecording.kt").readText(Charsets.UTF_8),
        )
        assertTrue(
            "recordWithMic 初始值必须是轻量 saveable 常量，不得在 rememberSaveable 初始化读取磁盘",
            source.contains("var recordWithMic by rememberSaveable { mutableStateOf(false) }") &&
                !source.contains("mutableStateOf(preferences.getBoolean"),
        )
        assertTrue(
            "偏好与结果记录读取必须在 withContext(Dispatchers.IO) 中执行",
            Regex("withContext\\(Dispatchers\\.IO\\)\\s*\\{\\s*[^}]*preferences\\.getBoolean")
                .containsMatchIn(source) &&
                Regex("withContext\\(Dispatchers\\.IO\\)\\s*\\{\\s*[^}]*preferences\\.getLong")
                    .containsMatchIn(source),
        )
        assertTrue(
            "偏好写入必须下沉 IO 协程并记录失败日志",
            source.contains("ioScope.launch(Dispatchers.IO)") &&
                source.contains("preferences.edit().putBoolean(KEY_RECORD_WITH_MIC, includeMic).apply()") &&
                source.contains("preferences.edit().putLong(KEY_LAST_SHOWN_RESULT_ID, current.id).apply()"),
        )
        assertFalse(
            "不得再在主线程 toggle 时同步读取 record_with_mic",
            source.contains("recordWithMic = preferences.getBoolean"),
        )
    }
}
