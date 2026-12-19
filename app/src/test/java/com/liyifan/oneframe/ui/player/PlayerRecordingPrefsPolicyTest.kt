/*
[INPUT]: 依赖 JUnit 4、java.io.File 与 test.testing.KotlinSourceScanner；依赖主源码 ui.player.shouldShowRecordingResult 与 recording.ScreenRecordingAudioMode/ScreenRecordingPolicy
[OUTPUT]: 导出 PlayerRecordingPrefsPolicyTest（录屏结果提示去重纯规则、API 26–28 内部声音不支持提示弹窗与焦点归还门禁、麦克风权限与流程彻底移除门禁、player_recording_prefs 仅记录 last_shown_result_id 且 IO 异步读写源码门禁）
[POS]: test/ui/player 的录屏入口规则单元测试。锁定 player_recording_prefs 读取不阻塞主线程、异步加载完成前不误判提示、同结果只提示一次、录屏不再请求麦克风权限且 API 26–28 给出内部声音不支持提示并归还焦点。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import com.liyifan.oneframe.testing.KotlinSourceScanner
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class PlayerRecordingPrefsPolicyTest {
    private val workingDir: File = File(System.getProperty("user.dir") ?: ".").absoluteFile
    private val mainJavaDir: File by lazy { KotlinSourceScanner.resolveMainJavaDir(workingDir) }

    private fun rawSource(relativePath: String): String {
        val file = File(mainJavaDir, "com/liyifan/oneframe/$relativePath")
        assertTrue("找不到源码：$relativePath", file.isFile)
        return file.readText(Charsets.UTF_8)
    }

    private fun source(relativePath: String): String = KotlinSourceScanner.maskNonCode(rawSource(relativePath))

    @Test
    fun result_hud_waits_for_async_preferences_and_dedupes_result_id() {
        assertFalse(shouldShowRecordingResult(currentResultId = 5L, lastShownResultId = 0L, preferencesLoaded = false))
        assertTrue(shouldShowRecordingResult(currentResultId = 5L, lastShownResultId = 0L, preferencesLoaded = true))
        assertFalse(shouldShowRecordingResult(currentResultId = 5L, lastShownResultId = 5L, preferencesLoaded = true))
        assertTrue(shouldShowRecordingResult(currentResultId = 6L, lastShownResultId = 5L, preferencesLoaded = true))
        assertFalse(shouldShowRecordingResult(currentResultId = 0L, lastShownResultId = 0L, preferencesLoaded = true))
    }

    @Test
    fun legacy_audio_unsupported_dialog_guides_api_26_to_28_and_returns_focus() {
        val recording = source("ui/player/PlayerScreenRecording.kt")
        assertTrue(
            "API 29+ 以内部播放音频模式直接授权，API 26–28 先展示版本提示弹窗",
            recording.contains("ScreenRecordingPolicy.audioMode(Build.VERSION.SDK_INT) == ScreenRecordingAudioMode.INTERNAL_PLAYBACK") &&
                recording.contains("var showLegacyAudioDialog by rememberSaveable { mutableStateOf(false) }") &&
                recording.contains("PlayerRecordingLegacyAudioDialog(") &&
                recording.contains("showLegacyAudioDialog = true"),
        )
        assertTrue(
            "弹窗确认后保持 consentPending 并启动屏幕捕获授权",
            recording.contains("showLegacyAudioDialog = false") &&
                recording.contains("consentPending = true") &&
                recording.contains("launchProjectionConsent()"),
        )
        assertTrue(
            "版本提示弹窗包含 heading、polite liveRegion 与四项文案资源",
            recording.contains("modifier = Modifier.semantics { heading() }") &&
                recording.contains("modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }") &&
                recording.contains("R.string.player_record_internal_audio_unsupported_title") &&
                recording.contains("R.string.player_record_internal_audio_unsupported_message") &&
                recording.contains("R.string.player_record_internal_audio_unsupported_continue") &&
                recording.contains("R.string.player_record_internal_audio_unsupported_cancel"),
        )
        assertTrue(
            "版本提示弹窗接收并透传 returnFocusRequester",
            recording.contains("returnFocusRequester: FocusRequester? = null") &&
                recording.contains("returnFocusRequester = returnFocusRequester") &&
                recording.contains("returnFocusRequester = dialogReturnFocusRequester"),
        )
    }

    @Test
    fun recording_flow_removes_microphone_permissions_and_dialogs() {
        val recordingRaw = rawSource("ui/player/PlayerScreenRecording.kt")
        val recording = source("ui/player/PlayerScreenRecording.kt")
        assertTrue(
            "PlayerScreenRecording 按 API 要求请求 RECORD_AUDIO 权限",
            recordingRaw.contains("Manifest.permission.RECORD_AUDIO"),
        )
        assertFalse("PlayerScreenRecording 不得保留麦克风偏好键", recordingRaw.contains("record_with_mic"))
        assertTrue(
            "PlayerScreenRecording 经应用内主动启动守卫请求录音权限",
            recording.contains("AppInitiatedRequestPermissionContract") &&
                recording.contains("launchAppInitiatedExternalActivity"),
        )
        assertFalse(
            "PlayerScreenRecording 不得保留麦克风选择或麦克风被拒流程",
            recording.contains("RecordingMic") ||
                recording.contains("PlayerRecordingAudioChoiceDialog") ||
                recording.contains("PlayerRecordingMicDeniedDialog"),
        )
        assertTrue(
            "屏幕捕获授权仍经应用内主动启动守卫",
            recording.contains("markAppInitiatedExternalIntent") &&
                recording.contains("launchAppInitiatedExternalActivity") &&
                !recording.contains("ActivityResultContracts.RequestPermission()"),
        )
    }

    @Test
    fun recording_result_preferences_are_loaded_asynchronously_off_main_thread() {
        val source = source("ui/player/PlayerScreenRecording.kt")
        assertTrue(
            "结果记录读取必须在 withContext(Dispatchers.IO) 中执行",
            Regex("withContext\\(Dispatchers\\.IO\\)\\s*\\{\\s*[^}]*preferences\\.getLong")
                .containsMatchIn(source),
        )
        assertTrue(
            "结果记录写入必须下沉 IO 协程并记录失败日志",
            source.contains("ioScope.launch(Dispatchers.IO)") &&
                source.contains("preferences.edit().putLong(KEY_LAST_SHOWN_RESULT_ID, current.id).apply()"),
        )
        assertFalse(
            "录屏偏好不得在组合期调用 getSharedPreferences",
            source.contains("getSharedPreferences("),
        )
        assertTrue(
            "录屏结果偏好在组合期使用 DeferredSharedPreferences 惰性获取",
            source.contains("DeferredSharedPreferences(context.applicationContext, RECORDING_PREFERENCES_NAME)"),
        )
        assertFalse(
            "结果副作用初始状态不得同步读盘",
            source.contains("mutableStateOf(preferences.getLong"),
        )
    }

    @Test
    fun recording_dialog_shares_attached_return_focus_requester() {
        val source = source("ui/player/PlayerScreenRecording.kt")
        assertTrue(
            "版本提示弹窗调用点透传 dialogReturnFocusRequester",
            source.contains("PlayerRecordingLegacyAudioDialog(") &&
                source.contains("returnFocusRequester = dialogReturnFocusRequester"),
        )
        assertTrue(
            "控制器由调用方传入实际可见触发节点的焦点归还器，不再挂载 0dp 不可见焦点锚点",
            source.contains("dialogReturnFocusRequester: FocusRequester,") &&
                !source.contains(".focusTarget()") &&
                !source.contains("Spacing.none"),
        )
        assertTrue(
            "控制器向调用方暴露焦点归还器",
            source.contains("val dialogReturnFocusRequester: FocusRequester") &&
                source.contains("dialogReturnFocusRequester = dialogReturnFocusRequester"),
        )
        val screen = source("ui/player/PlayerScreen.kt")
        val layout = KotlinSourceScanner.playerScreenLayoutSource(mainJavaDir)
        assertTrue(
            "PlayerScreen 创建焦点归还器并同时传入录制控制器与布局主播放键",
            screen.contains("val recordingDialogReturnFocusRequester = remember { FocusRequester() }") &&
                screen.contains("dialogReturnFocusRequester = recordingDialogReturnFocusRequester,") &&
                screen.contains("recordingDialogReturnFocusRequester = recordingDialogReturnFocusRequester,") &&
                layout.contains("recordingDialogReturnFocusRequester: FocusRequester? = null") &&
                layout.contains("FocusRequestTarget(recordingDialogReturnFocusRequester ?: FocusRequester())"),
        )
        assertFalse(
            "PlayerScreen 不再保留麦克风被拒 HUD 回调",
            screen.contains("onAudioPermissionDenied") ||
                screen.contains("player_record_screen_audio_denied"),
        )
    }
}
