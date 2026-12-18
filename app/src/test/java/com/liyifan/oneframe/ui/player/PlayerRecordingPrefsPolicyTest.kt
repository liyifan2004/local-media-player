/*
[INPUT]: 依赖 JUnit 4、java.io.File 与 test.testing.KotlinSourceScanner；依赖主源码 ui.player.shouldShowRecordingResult、RecordingMicPermissionStep、resolveRecordingMicPermissionStep、RecordingMicDeniedChoice、RecordingMicDeniedAction、resolveRecordingMicDeniedAction
[OUTPUT]: 导出 PlayerRecordingPrefsPolicyTest（录屏结果提示去重纯规则、麦克风被拒弹窗重选决策、录音弹窗焦点归还接入调用方可见主播放键（无 0dp 焦点锚点）与 SharedPreferences 惰性异步读盘源码门禁）
[POS]: test/ui/player 的录屏偏好加载规则单元测试。锁定 player_recording_prefs 读取不阻塞主线程、异步加载完成前不误判提示、同结果只提示一次、麦克风权限被拒不静默开录并弹窗等待用户选择。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import com.liyifan.oneframe.testing.KotlinSourceScanner
import java.io.File
import org.junit.Assert.assertEquals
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
    fun mic_permission_denial_prompts_user_choice_before_recording() {
        assertEquals(
            RecordingMicPermissionStep.SHOW_MIC_DENIED_DIALOG,
            resolveRecordingMicPermissionStep(granted = false, hasPermission = false),
        )
        assertEquals(
            RecordingMicPermissionStep.SHOW_MIC_DENIED_DIALOG,
            resolveRecordingMicPermissionStep(granted = true, hasPermission = false),
        )
        assertEquals(
            RecordingMicPermissionStep.SHOW_MIC_DENIED_DIALOG,
            resolveRecordingMicPermissionStep(granted = false, hasPermission = true),
        )
        assertEquals(
            RecordingMicPermissionStep.LAUNCH_CONSENT_WITH_MIC,
            resolveRecordingMicPermissionStep(granted = true, hasPermission = true),
        )
        assertEquals(
            RecordingMicDeniedAction.REQUEST_MIC_PERMISSION,
            resolveRecordingMicDeniedAction(RecordingMicDeniedChoice.RETRY_WITH_MIC),
        )
        assertEquals(
            RecordingMicDeniedAction.LAUNCH_PROJECTION_WITHOUT_MIC,
            resolveRecordingMicDeniedAction(RecordingMicDeniedChoice.CONTINUE_WITHOUT_MIC),
        )
        assertEquals(
            RecordingMicDeniedAction.CANCEL_RECORDING,
            resolveRecordingMicDeniedAction(RecordingMicDeniedChoice.CANCEL),
        )
    }

    @Test
    fun mic_denied_dialog_keeps_saveable_state_heading_and_focus_return() {
        val workingDir = File(System.getProperty("user.dir") ?: ".").absoluteFile
        val mainJavaDir = KotlinSourceScanner.resolveMainJavaDir(workingDir)
        val source = KotlinSourceScanner.maskNonCode(
            File(mainJavaDir, "com/liyifan/oneframe/ui/player/PlayerScreenRecording.kt").readText(Charsets.UTF_8),
        )
        assertTrue(
            "麦克风被拒弹窗可见状态必须使用 rememberSaveable 抵抗 Activity 重建",
            source.contains("var showMicDeniedDialog by rememberSaveable { mutableStateOf(false) }"),
        )
        assertTrue(
            "权限被拒回调只弹窗等待用户选择，不得静默以降级无麦克风启动录屏",
            source.contains("RecordingMicPermissionStep.SHOW_MIC_DENIED_DIALOG -> showMicDeniedDialog = true") &&
                !source.contains("launchProjectionConsent(recordAudio)"),
        )
        assertTrue(
            "被拒弹窗标题必须声明 heading 语义",
            source.contains("PlayerRecordingMicDeniedDialog(") &&
                source.contains("modifier = Modifier.semantics { heading() }"),
        )
        assertTrue(
            "被拒弹窗必须传入 returnFocusRequester 归还焦点",
            source.contains("dialogReturnFocusRequester") &&
                source.contains("returnFocusRequester = dialogReturnFocusRequester"),
        )
        assertTrue(
            "被拒弹窗必须提供带麦克风重试、不带麦克风继续与取消三种选择",
            source.contains("R.string.player_record_audio_denied_retry") &&
                source.contains("R.string.player_record_audio_denied_continue") &&
                source.contains("R.string.player_record_audio_dialog_cancel"),
        )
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

    @Test
    fun recording_dialogs_share_attached_return_focus_requester() {
        val workingDir = File(System.getProperty("user.dir") ?: ".").absoluteFile
        val mainJavaDir = KotlinSourceScanner.resolveMainJavaDir(workingDir)
        val source = KotlinSourceScanner.maskNonCode(
            File(mainJavaDir, "com/liyifan/oneframe/ui/player/PlayerScreenRecording.kt").readText(Charsets.UTF_8),
        )
        val audioChoiceCallStart = source.indexOf("else if (showAudioChoiceDialog)")
        val audioChoiceCall = if (audioChoiceCallStart >= 0) {
            source.substring(audioChoiceCallStart, (audioChoiceCallStart + 1000).coerceAtMost(source.length))
        } else {
            ""
        }
        assertTrue(
            "录音选择弹窗必须接收并透传 returnFocusRequester",
            source.contains("returnFocusRequester: FocusRequester? = null") &&
                audioChoiceCall.contains("PlayerRecordingAudioChoiceDialog(") &&
                audioChoiceCall.contains("returnFocusRequester = dialogReturnFocusRequester") &&
                source.contains("returnFocusRequester = returnFocusRequester"),
        )
        assertTrue(
            "控制器由调用方传入实际可见触发节点的焦点归还器，不再挂载 0dp 不可见焦点锚点",
            source.contains("dialogReturnFocusRequester: FocusRequester,") &&
                !source.contains(".focusTarget()") &&
                !source.contains("Spacing.none"),
        )
        assertTrue(
            "控制器向调用方暴露焦点归还器",
            source.contains("val dialogReturnFocusRequester: FocusRequester")
                && source.contains("dialogReturnFocusRequester = dialogReturnFocusRequester"),
        )
        val screen = KotlinSourceScanner.maskNonCode(
            File(mainJavaDir, "com/liyifan/oneframe/ui/player/PlayerScreen.kt").readText(Charsets.UTF_8),
        )
        val layout = KotlinSourceScanner.maskNonCode(
            File(mainJavaDir, "com/liyifan/oneframe/ui/player/PlayerScreenLayout.kt").readText(Charsets.UTF_8),
        )
        assertTrue(
            "PlayerScreen 创建实例子焦点归还器并同时传入录制控制器与布局主播放键",
            screen.contains("val recordingDialogReturnFocusRequester = remember { FocusRequester() }") &&
                screen.contains("dialogReturnFocusRequester = recordingDialogReturnFocusRequester,") &&
                screen.contains("recordingDialogReturnFocusRequester = recordingDialogReturnFocusRequester,") &&
                layout.contains("recordingDialogReturnFocusRequester: FocusRequester? = null") &&
                layout.contains("FocusRequestTarget(recordingDialogReturnFocusRequester ?: FocusRequester())"),
        )
        assertFalse(
            "录音偏好在组合期不得调用 getSharedPreferences",
            source.contains("getSharedPreferences("),
        )
        assertTrue(
            "录音偏好在组合期使用 DeferredSharedPreferences 惰性获取",
            source.contains("DeferredSharedPreferences(appContext, RECORDING_PREFERENCES_NAME)")
                && source.contains("DeferredSharedPreferences(context.applicationContext, RECORDING_PREFERENCES_NAME)"),
        )
    }
}
