/*
[INPUT]: 依赖 android.Manifest、android.app.Activity、android.content.Context/Intent、android.content.pm.PackageManager、android.media.projection.MediaProjectionManager、androidx.activity.compose.rememberLauncherForActivityResult、androidx.activity.result.contract.ActivityResultContracts、androidx.core.content.ContextCompat、androidx.lifecycle.compose.collectAsStateWithLifecycle；依赖 Compose（Composable、Stable、State、getValue、mutableStateOf、remember、LaunchedEffect、ui.res.stringResource）与图标（Icons.Rounded.Videocam/VideocamOff）；依赖 R.string.player_record_screen_* 资源；依赖 recording 包（ScreenRecordingOutcome、ScreenRecordingService、ScreenRecordingState）与同包 PlayerHud
[OUTPUT]: 导出 internal ScreenRecordingController、rememberScreenRecordingController 可组合控制器与 rememberScreenRecordingResultEffect 结果 HUD 副作用
[POS]: ui/player 的屏幕录制入口。点击录制时先检查 RECORD_AUDIO：已授权直接走 MediaProjection 授权并传 recordAudio=true；未授权先用 RequestPermission launcher 请求麦克风，回调后无论允许（recordAudio=true）或拒绝（先回调 onAudioPermissionDenied 提示仅录画面，再传 recordAudio=false）都链式启动 MediaProjection 授权（createScreenCaptureIntent），consentPending 覆盖整条链路防重复且任一启动失败及时复位；授权成功且回调时 Activity 可见再经 ContextCompat.startForegroundService 启动 ScreenRecordingService（携带 recordAudio），录制中点击则向服务发送 ACTION_STOP；暴露收集自 ScreenRecordingState 的 isRecording；结果副作用把服务发布的 STARTED/SAVED/SAVED_APP_STORAGE/FAILED/PERMISSION_DENIED 转为 HUD 文案（多段分段保存按 segmentCount 提示段数）且不重放进入页面前的历史结果。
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VideocamOff
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.liyifan.oneframe.R
import com.liyifan.oneframe.recording.ScreenRecordingOutcome
import com.liyifan.oneframe.recording.ScreenRecordingService
import com.liyifan.oneframe.recording.ScreenRecordingState
import java.util.Locale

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
    val isRecording = ScreenRecordingState.isRecording.collectAsStateWithLifecycle()
    var consentPending by remember { mutableStateOf(false) }
    var pendingRecordAudio by remember { mutableStateOf(false) }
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
    val onToggleRecording: () -> Unit = {
        if (ScreenRecordingState.isRecording.value) {
            val stopped = runCatching {
                appContext.startService(ScreenRecordingService.stopIntent(appContext))
            }.isSuccess
            if (!stopped) {
                ScreenRecordingState.publishOutcome(ScreenRecordingOutcome.FAILED)
            }
        } else if (!consentPending) {
            consentPending = true
            if (hasRecordAudioPermission(appContext)) {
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
    }
    return ScreenRecordingController(
        isRecording = isRecording,
        onToggleRecording = onToggleRecording,
    )
}

@Composable
internal fun rememberScreenRecordingResultEffect(showHud: (PlayerHud) -> Unit) {
    val result by ScreenRecordingState.result.collectAsStateWithLifecycle()
    val successIcon = Icons.Rounded.Videocam
    val failureIcon = Icons.Rounded.VideocamOff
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
