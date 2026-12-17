/*
[INPUT]: 依赖 android.Manifest、android.app.Activity、android.content.Context/Intent、android.content.pm.PackageManager、android.media.projection.MediaProjectionManager、androidx.activity.compose.rememberLauncherForActivityResult、androidx.activity.result.contract.ActivityResultContracts、androidx.core.content.ContextCompat、androidx.lifecycle.compose.collectAsStateWithLifecycle；依赖 Compose（Composable、Stable、State、getValue、mutableStateOf、remember、LaunchedEffect、ui.res.stringResource）与 Material3（MaterialTheme、Switch、Text）、按钮与对话框（AppAlertDialog、AppTextButton、appSwitchColors）与图标（AppIcons.Videocam/VideocamOff）；依赖 R.string.player_record_* / player_recording_* 资源；依赖 recording 包（ScreenRecordingOutcome、ScreenRecordingService、ScreenRecordingState）与同包 PlayerHud
[OUTPUT]: 导出 internal ScreenRecordingController、rememberScreenRecordingController 可组合控制器与 rememberScreenRecordingResultEffect 结果 HUD 副作用
[POS]: ui/player 的屏幕录制入口。点击录制先展示经 AppAlertDialog 包装的麦克风选择弹窗（「同时录制麦克风声音」开关，默认值取自 player_recording_prefs 的 record_with_mic 并在确认时写回），确认后开始录制流程：选择仅画面直接走 MediaProjection 授权并传 recordAudio=false；选择麦克风且无权限时请求 RECORD_AUDIO，拒绝则回调 onAudioPermissionDenied 并降级 recordAudio=false，允许则传 recordAudio=true；consentPending 覆盖整条链路防重复且任一启动失败及时复位；授权成功且回调时 Activity 可见再经 ContextCompat.startForegroundService 启动 ScreenRecordingService（携带 recordAudio），录制中点击则向服务发送 ACTION_STOP；暴露收集自 ScreenRecordingState 的 isRecording；结果副作用把服务发布的 STARTED/SAVED/SAVED_APP_STORAGE/FAILED/PERMISSION_DENIED 转为 HUD 文案（多段分段保存按 segmentCount 提示段数）且不重放进入页面前的历史结果。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.projection.MediaProjectionManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.liyifan.oneframe.ui.theme.AppIcons
import com.liyifan.oneframe.R
import com.liyifan.oneframe.recording.ScreenRecordingOutcome
import com.liyifan.oneframe.recording.ScreenRecordingService
import com.liyifan.oneframe.recording.ScreenRecordingState
import com.liyifan.oneframe.ui.components.AppAlertDialog
import com.liyifan.oneframe.ui.components.AppTextButton
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors
import com.liyifan.oneframe.ui.theme.appSwitchColors
import java.util.Locale

private const val RECORDING_PREFERENCES_NAME = "player_recording_prefs"
private const val KEY_RECORD_WITH_MIC = "record_with_mic"

@Stable
internal class ScreenRecordingController(
    val isRecording: State<Boolean>,
    val onToggleRecording: () -> Unit,
)

private fun hasRecordAudioPermission(context: Context): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
        PackageManager.PERMISSION_GRANTED

@Composable
internal fun rememberScreenRecordingController(
    context: Context,
    onAudioPermissionDenied: () -> Unit = {},
): ScreenRecordingController {
    val appContext = context.applicationContext ?: context
    val preferences = remember(appContext) {
        appContext.getSharedPreferences(RECORDING_PREFERENCES_NAME, 0)
    }
    val isRecording = ScreenRecordingState.isRecording.collectAsStateWithLifecycle()
    var consentPending by remember { mutableStateOf(false) }
    var pendingRecordAudio by remember { mutableStateOf(false) }
    var showAudioChoiceDialog by remember { mutableStateOf(false) }
    var recordWithMic by remember {
        mutableStateOf(preferences.getBoolean(KEY_RECORD_WITH_MIC, false))
    }
    val projectionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        consentPending = false
        val recordAudio = pendingRecordAudio
        pendingRecordAudio = false
        val data: Intent? = result.data
        if (result.resultCode == Activity.RESULT_OK && data != null) {
            val started = runCatching {
                ContextCompat.startForegroundService(
                    appContext,
                    ScreenRecordingService.startIntent(
                        appContext,
                        result.resultCode,
                        data,
                        recordAudio = recordAudio,
                    ),
                )
            }.isSuccess
            if (!started) {
                ScreenRecordingState.publishOutcome(ScreenRecordingOutcome.FAILED)
            }
        } else {
            ScreenRecordingState.publishOutcome(ScreenRecordingOutcome.PERMISSION_DENIED)
        }
    }
    val launchProjectionConsent: (Boolean) -> Unit = { recordAudio ->
        val projectionManager = appContext.getSystemService(MediaProjectionManager::class.java)
        val captureIntent = runCatching {
            projectionManager?.createScreenCaptureIntent()
        }.getOrNull()
        if (captureIntent == null) {
            consentPending = false
            pendingRecordAudio = false
            ScreenRecordingState.publishOutcome(ScreenRecordingOutcome.FAILED)
        } else {
            pendingRecordAudio = recordAudio
            val launched = runCatching { projectionLauncher.launch(captureIntent) }.isSuccess
            if (!launched) {
                consentPending = false
                pendingRecordAudio = false
                ScreenRecordingState.publishOutcome(ScreenRecordingOutcome.FAILED)
            }
        }
    }
    val audioPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        val recordAudio = granted && hasRecordAudioPermission(appContext)
        if (!recordAudio) {
            onAudioPermissionDenied()
        }
        launchProjectionConsent(recordAudio)
    }
    val startRecordingWithChoice: (Boolean) -> Unit = { includeMic ->
        showAudioChoiceDialog = false
        runCatching {
            preferences.edit().putBoolean(KEY_RECORD_WITH_MIC, includeMic).apply()
        }
        consentPending = true
        if (!includeMic) {
            launchProjectionConsent(false)
        } else if (hasRecordAudioPermission(appContext)) {
            launchProjectionConsent(true)
        } else {
            val requested = runCatching {
                audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }.isSuccess
            if (!requested) {
                launchProjectionConsent(false)
            }
        }
    }
    val onToggleRecording: () -> Unit = {
        if (ScreenRecordingState.isRecording.value) {
            val stopped = runCatching {
                appContext.startService(ScreenRecordingService.stopIntent(appContext))
            }.isSuccess
            if (!stopped) {
                ScreenRecordingState.publishOutcome(ScreenRecordingOutcome.FAILED)
            }
        } else if (!consentPending) {
            recordWithMic = preferences.getBoolean(KEY_RECORD_WITH_MIC, false)
            showAudioChoiceDialog = true
        }
    }
    if (showAudioChoiceDialog) {
        PlayerRecordingAudioChoiceDialog(
            recordWithMic = recordWithMic,
            onRecordWithMicChange = { recordWithMic = it },
            onConfirm = { startRecordingWithChoice(recordWithMic) },
            onDismiss = { showAudioChoiceDialog = false },
        )
    }
    return ScreenRecordingController(
        isRecording = isRecording,
        onToggleRecording = onToggleRecording,
    )
}

@Composable
private fun PlayerRecordingAudioChoiceDialog(
    recordWithMic: Boolean,
    onRecordWithMicChange: (Boolean) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val switchLabel = stringResource(R.string.player_record_audio_switch)
    val switchState = stringResource(
        if (recordWithMic) {
            R.string.player_record_audio_switch_on
        } else {
            R.string.player_record_audio_switch_off
        },
    )
    AppAlertDialog(
        onDismissRequest = onDismiss,
        shape = MaterialTheme.shapes.extraLarge,
        containerColor = appColors.surfaceElevated,
        titleContentColor = appColors.textPrimary,
        textContentColor = appColors.textSecondary,
        title = {
            Text(
                text = stringResource(R.string.player_record_audio_dialog_title),
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Column {
                Text(
                    text = stringResource(R.string.player_record_audio_dialog_message),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Spacer(Modifier.height(Spacing.s12))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(MaterialTheme.shapes.small)
                        .toggleable(
                            value = recordWithMic,
                            role = Role.Switch,
                            onValueChange = onRecordWithMicChange,
                        )
                        .semantics { stateDescription = switchState },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = switchLabel,
                        style = MaterialTheme.typography.titleSmall,
                        color = appColors.textPrimary,
                        modifier = Modifier.weight(1f),
                    )
                    Switch(
                        checked = recordWithMic,
                        onCheckedChange = null,
                        colors = appSwitchColors(),
                    )
                }
            }
        },
        confirmButton = {
            AppTextButton(
                onClick = onConfirm,
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text(
                    text = stringResource(R.string.player_record_audio_dialog_start),
                    color = appColors.accent,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        },
        dismissButton = {
            AppTextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = 48.dp),
            ) {
                Text(
                    text = stringResource(R.string.player_record_audio_dialog_cancel),
                    color = appColors.textSecondary,
                )
            }
        },
    )
}

@Composable
internal fun rememberScreenRecordingResultEffect(showHud: (PlayerHud) -> Unit) {
    val result by ScreenRecordingState.result.collectAsStateWithLifecycle()
    val successIcon = AppIcons.Videocam
    val failureIcon = AppIcons.VideocamOff
    val startedText = stringResource(R.string.player_record_screen_started)
    val savedText = stringResource(R.string.player_record_screen_saved)
    val savedAppStorageText = stringResource(R.string.player_record_screen_saved_app_storage)
    val savedSegmentsTemplate = stringResource(R.string.player_record_screen_saved_segments)
    val savedSegmentsAppStorageTemplate = stringResource(
        R.string.player_record_screen_saved_segments_app_storage,
    )
    val failedText = stringResource(R.string.player_record_screen_failed)
    val permissionDeniedText = stringResource(R.string.player_record_screen_permission_denied)
    var lastShownResultId by remember {
        mutableStateOf(ScreenRecordingState.result.value?.id ?: 0L)
    }
    LaunchedEffect(result?.id) {
        val current = result ?: return@LaunchedEffect
        if (current.id == lastShownResultId) return@LaunchedEffect
        lastShownResultId = current.id
        val segmented = current.isSegmented || current.segmentCount > 1
        val segmentCount = current.segmentCount.coerceAtLeast(1)
        val (icon, text) = when (current.outcome) {
            ScreenRecordingOutcome.STARTED -> successIcon to startedText
            ScreenRecordingOutcome.SAVED -> successIcon to if (segmented) {
                String.format(Locale.getDefault(), savedSegmentsTemplate, segmentCount)
            } else {
                savedText
            }
            ScreenRecordingOutcome.SAVED_APP_STORAGE -> successIcon to if (segmented) {
                String.format(Locale.getDefault(), savedSegmentsAppStorageTemplate, segmentCount)
            } else {
                savedAppStorageText
            }
            ScreenRecordingOutcome.FAILED -> failureIcon to failedText
            ScreenRecordingOutcome.PERMISSION_DENIED -> failureIcon to permissionDeniedText
        }
        showHud(PlayerHud(icon, text))
    }
}
