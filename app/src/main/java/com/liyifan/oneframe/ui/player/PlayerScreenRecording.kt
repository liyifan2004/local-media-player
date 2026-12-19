/*
[INPUT]: 依赖 android.app.Activity、android.content（Context、Intent）、android.media.projection.MediaProjectionManager、android.os.Build、androidx.activity.compose.rememberLauncherForActivityResult、androidx.activity.result.contract.ActivityResultContracts、androidx.core.content.ContextCompat、androidx.lifecycle.compose.collectAsStateWithLifecycle；依赖 Compose（Composable、Stable、State、LaunchedEffect、getValue、mutableStateOf、remember、rememberCoroutineScope、rememberUpdatedState、rememberSaveable、setValue、LocalContext、foundation.layout.heightIn、ui.focus.FocusRequester、ui.res.stringResource/pluralStringResource、ui.semantics（LiveRegionMode、heading、liveRegion、semantics））与 Material3（ButtonDefaults、MaterialTheme、SnackbarDuration、SnackbarHostState、SnackbarResult、Text）、按钮与对话框（AlertDialogInitialFocus、AppAlertDialog、AppTextButton）与图标；依赖 R.string.player_record_* / player_recording_* 资源、recording 包（ScreenRecordingAudioMode、ScreenRecordingOutcome、ScreenRecordingPolicy、ScreenRecordingService、ScreenRecordingState）、util.AppLog、kotlinx.coroutines（Dispatchers、launch、withContext）与同包 PlayerHud、DeferredSharedPreferences、markAppInitiatedExternalIntent、launchAppInitiatedExternalActivity
[OUTPUT]: 导出 internal ScreenRecordingController、rememberScreenRecordingController 可组合控制器、rememberScreenRecordingResultEffect 结果反馈副作用（可分享保存结果走带「分享」动作的 Snackbar，其余走 HUD）与纯规则 shouldShowRecordingResult、isRecordingShareable
[POS]: ui/player 的屏幕录制入口。点击录制在 API 29+ 先经应用内守卫请求 RECORD_AUDIO 权限（已授予则跳过），再经 markAppInitiatedExternalIntent 叠加 NO_USER_ACTION 并通过 launchAppInitiatedExternalActivity 发起 MediaProjection 授权（标记抑制自动画中画），授权后启动无音频参数的 ScreenRecordingService 或发布失败/拒绝结果；权限被拒时经 PlayerRecordingAudioPermissionDeniedDialog 提供仅录画面或取消；API 26–28 先经 PlayerRecordingLegacyAudioDialog（标题 heading、正文 polite liveRegion、returnFocusRequester 归还焦点、confirm 开始仅录画面 / dismiss 取消）提示「此系统版本不支持录制内部声音」，确认后进入同一授权流程。录制不采集麦克风、不展示麦克风选择流程；consentPending 与 showLegacyAudioDialog 使用 rememberSaveable 抵抗 Activity 重建；弹窗共用调用方传入的 dialogReturnFocusRequester 由 AppAlertDialog 关闭时归还焦点（该 FocusRequester 由调用方挂载在真实可见主播放键上，无 0dp 焦点锚点），控制器同时暴露该归还器；弹窗按钮经 AppTextButton 与 ButtonDefaults.textButtonColors 规范配色并配禁用色。录屏分段结果文案经 plurals 资源；结果副作用经 DeferredSharedPreferences 在 Dispatchers.IO 读取并写回 player_recording_prefs 的 last_shown_result_id，读取完成前不重复提示，离开播放页期间产生的保存/失败结果在返回后只提示一次且不被丢弃；保存成功且携带已保存分段 URI 时经调用方传入的 SnackbarHostState 展示带「分享」动作的 Long Snackbar（点击回调 onShareRecording 传回分段 URI，立即抢占当前提示且同一结果只展示一次），非分享结果仍以 HUD 展示；保存成功文案说明正在加入媒体库「录屏」（由录制服务异步导入）。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.projection.MediaProjectionManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.liyifan.oneframe.R
import com.liyifan.oneframe.recording.ScreenRecordingAudioMode
import com.liyifan.oneframe.recording.ScreenRecordingOutcome
import com.liyifan.oneframe.recording.ScreenRecordingPolicy
import com.liyifan.oneframe.recording.ScreenRecordingService
import com.liyifan.oneframe.recording.ScreenRecordingState
import com.liyifan.oneframe.ui.components.AlertDialogInitialFocus
import com.liyifan.oneframe.ui.components.AppAlertDialog
import com.liyifan.oneframe.ui.components.AppTextButton
import com.liyifan.oneframe.ui.theme.AppComponentTokens
import com.liyifan.oneframe.ui.theme.AppIcons
import com.liyifan.oneframe.ui.theme.appColors
import com.liyifan.oneframe.util.AppLog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val RECORDING_PREFERENCES_NAME = "player_recording_prefs"
private const val KEY_LAST_SHOWN_RESULT_ID = "last_shown_result_id"
private const val TAG = "PlayerScreenRecording"

@Stable
internal class ScreenRecordingController(
    val isRecording: State<Boolean>,
    val onToggleRecording: () -> Unit,
    val dialogReturnFocusRequester: FocusRequester,
)

/** 是否展示录屏结果 HUD：异步读取已完成且该结果 id 尚未展示过。 */
internal fun shouldShowRecordingResult(
    currentResultId: Long,
    lastShownResultId: Long,
    preferencesLoaded: Boolean,
): Boolean = preferencesLoaded && currentResultId != lastShownResultId

/** 保存完成的录屏结果是否提供「分享」下一步：仅已保存且携带至少一个非空分段 URI 时为 true。 */
internal fun isRecordingShareable(
    outcome: ScreenRecordingOutcome,
    shareUris: List<String>,
): Boolean = when (outcome) {
    ScreenRecordingOutcome.SAVED,
    ScreenRecordingOutcome.SAVED_APP_STORAGE,
    -> shareUris.any { uri -> uri.isNotBlank() }
    ScreenRecordingOutcome.STARTED,
    ScreenRecordingOutcome.FAILED,
    ScreenRecordingOutcome.PERMISSION_DENIED,
    -> false
}

@Composable
internal fun rememberScreenRecordingController(
    context: Context,
    dialogReturnFocusRequester: FocusRequester,
): ScreenRecordingController {
    val appContext = context.applicationContext ?: context
    val isRecording = ScreenRecordingState.isRecording.collectAsStateWithLifecycle()
    var consentPending by rememberSaveable { mutableStateOf(false) }
    var showLegacyAudioDialog by rememberSaveable { mutableStateOf(false) }
    val projectionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        consentPending = false
        val data: Intent? = result.data
        if (result.resultCode == Activity.RESULT_OK && data != null) {
            val started = runCatching {
                ContextCompat.startForegroundService(
                    appContext,
                    ScreenRecordingService.startIntent(appContext, result.resultCode, data),
                )
            }.isSuccess
            if (!started) {
                ScreenRecordingState.publishOutcome(ScreenRecordingOutcome.FAILED)
            }
        } else {
            ScreenRecordingState.publishOutcome(ScreenRecordingOutcome.PERMISSION_DENIED)
        }
    }
    val launchProjectionConsent: () -> Unit = {
        val projectionManager = appContext.getSystemService(MediaProjectionManager::class.java)
        val captureIntent = runCatching {
            projectionManager?.createScreenCaptureIntent()?.let { intent ->
                markAppInitiatedExternalIntent(intent)
            }
        }.getOrNull()
        if (captureIntent == null) {
            consentPending = false
            ScreenRecordingState.publishOutcome(ScreenRecordingOutcome.FAILED)
        } else {
            val launched = launchAppInitiatedExternalActivity {
                projectionLauncher.launch(captureIntent)
            }
            if (!launched) {
                consentPending = false
                ScreenRecordingState.publishOutcome(ScreenRecordingOutcome.FAILED)
            }
        }
    }
    var showAudioPermissionDeniedDialog by rememberSaveable { mutableStateOf(false) }
    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = AppInitiatedRequestPermissionContract,
    ) { granted ->
        if (granted) {
            consentPending = true
            launchProjectionConsent()
        } else {
            consentPending = false
            showAudioPermissionDeniedDialog = true
        }
    }
    val launchConsentWithInternalAudioPermission: () -> Unit = {
        consentPending = true
        if (ContextCompat.checkSelfPermission(appContext, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        ) {
            launchProjectionConsent()
        } else {
            // 内部播放采集的配置构建要求录音权限；应用不采集麦克风。
            val launched = launchAppInitiatedExternalActivity {
                audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
            if (!launched) {
                consentPending = false
                ScreenRecordingState.publishOutcome(ScreenRecordingOutcome.FAILED)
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
            if (ScreenRecordingPolicy.audioMode(Build.VERSION.SDK_INT) == ScreenRecordingAudioMode.INTERNAL_PLAYBACK) {
                launchConsentWithInternalAudioPermission()
            } else {
                showLegacyAudioDialog = true
            }
        }
    }
    if (showLegacyAudioDialog) {
        PlayerRecordingLegacyAudioDialog(
            onConfirm = {
                showLegacyAudioDialog = false
                consentPending = true
                launchProjectionConsent()
            },
            onDismiss = { showLegacyAudioDialog = false },
            returnFocusRequester = dialogReturnFocusRequester,
        )
    }
    if (showAudioPermissionDeniedDialog) {
        PlayerRecordingAudioPermissionDeniedDialog(
            onRecordVideoOnly = {
                showAudioPermissionDeniedDialog = false
                consentPending = true
                launchProjectionConsent()
            },
            onDismiss = { showAudioPermissionDeniedDialog = false },
            returnFocusRequester = dialogReturnFocusRequester,
        )
    }
    return ScreenRecordingController(
        isRecording = isRecording,
        onToggleRecording = onToggleRecording,
        dialogReturnFocusRequester = dialogReturnFocusRequester,
    )
}

@Composable
private fun PlayerRecordingLegacyAudioDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    returnFocusRequester: FocusRequester? = null,
) {
    PlayerRecordingNoticeDialog(
        notice = PlayerRecordingNotice(
            titleRes = R.string.player_record_internal_audio_unsupported_title,
            messageRes = R.string.player_record_internal_audio_unsupported_message,
            confirmRes = R.string.player_record_internal_audio_unsupported_continue,
            dismissRes = R.string.player_record_internal_audio_unsupported_cancel,
        ),
        onConfirm = onConfirm,
        onDismiss = onDismiss,
        returnFocusRequester = returnFocusRequester,
    )
}

@Composable
private fun PlayerRecordingAudioPermissionDeniedDialog(
    onRecordVideoOnly: () -> Unit,
    onDismiss: () -> Unit,
    returnFocusRequester: FocusRequester? = null,
) {
    PlayerRecordingNoticeDialog(
        notice = PlayerRecordingNotice(
            titleRes = R.string.player_record_audio_permission_denied_title,
            messageRes = R.string.player_record_audio_permission_denied_message,
            confirmRes = R.string.player_record_internal_audio_unsupported_continue,
            dismissRes = R.string.player_record_internal_audio_unsupported_cancel,
        ),
        onConfirm = onRecordVideoOnly,
        onDismiss = onDismiss,
        returnFocusRequester = returnFocusRequester,
    )
}

private data class PlayerRecordingNotice(
    val titleRes: Int,
    val messageRes: Int,
    val confirmRes: Int,
    val dismissRes: Int,
)

@Composable
private fun PlayerRecordingNoticeDialog(
    notice: PlayerRecordingNotice,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    returnFocusRequester: FocusRequester? = null,
) {
    AppAlertDialog(
        onDismissRequest = onDismiss,
        initialFocus = AlertDialogInitialFocus.CONFIRM,
        shape = MaterialTheme.shapes.extraLarge,
        containerColor = appColors.surfaceElevated,
        titleContentColor = appColors.textPrimary,
        textContentColor = appColors.textSecondary,
        returnFocusRequester = returnFocusRequester,
        title = {
            Text(
                text = stringResource(notice.titleRes),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.semantics { heading() },
            )
        },
        text = {
            Text(
                text = stringResource(notice.messageRes),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        },
        confirmButton = {
            AppTextButton(
                onClick = onConfirm,
                modifier = Modifier.heightIn(min = AppComponentTokens.TouchTarget),
            ) {
                Text(
                    text = stringResource(notice.confirmRes),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        },
        dismissButton = {
            AppTextButton(
                onClick = onDismiss,
                colors = ButtonDefaults.textButtonColors(
                    contentColor = appColors.textSecondary,
                    disabledContentColor = appColors.textTertiary,
                ),
                modifier = Modifier.heightIn(min = AppComponentTokens.TouchTarget),
            ) {
                Text(
                    text = stringResource(notice.dismissRes),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        },
    )
}

@Composable
internal fun rememberScreenRecordingResultEffect(
    showHud: (PlayerHud) -> Unit,
    snackbarHostState: SnackbarHostState? = null,
    onShareRecording: ((List<String>) -> Unit)? = null,
) {
    val result by ScreenRecordingState.result.collectAsStateWithLifecycle()
    val successIcon = AppIcons.Videocam
    val failureIcon = AppIcons.VideocamOff
    val startedText = stringResource(R.string.player_record_screen_started)
    val savedText = stringResource(R.string.player_record_screen_saved)
    val savedAppStorageText = stringResource(R.string.player_record_screen_saved_app_storage)
    val failedText = stringResource(R.string.player_record_screen_failed)
    val permissionDeniedText = stringResource(R.string.player_record_screen_permission_denied)
    val shareActionLabel = stringResource(R.string.player_record_screen_share_action)
    val currentOnShareRecording by rememberUpdatedState(onShareRecording)
    val resultSegmentCount = (result?.segmentCount ?: 1).coerceAtLeast(1)
    val savedSegmentsText = pluralStringResource(
        R.plurals.player_record_screen_saved_segments,
        resultSegmentCount,
        resultSegmentCount,
    )
    val savedSegmentsAppStorageText = pluralStringResource(
        R.plurals.player_record_screen_saved_segments_app_storage,
        resultSegmentCount,
        resultSegmentCount,
    )
    val context = LocalContext.current
    val ioScope = rememberCoroutineScope()
    val preferences = remember(context.applicationContext) {
        DeferredSharedPreferences(context.applicationContext, RECORDING_PREFERENCES_NAME)
    }
    var lastShownResultId by rememberSaveable { mutableStateOf(0L) }
    var persistedResultId by remember { mutableStateOf(0L) }
    var persistedResultIdLoaded by remember { mutableStateOf(false) }
    LaunchedEffect(preferences) {
        persistedResultId = withContext(Dispatchers.IO) {
            runCatching { preferences.getLong(KEY_LAST_SHOWN_RESULT_ID, 0L) }
                .onFailure { AppLog.w(TAG, "读取录屏结果提示记录失败", it) }
                .getOrDefault(0L)
        }
        persistedResultIdLoaded = true
    }
    LaunchedEffect(result?.id, persistedResultIdLoaded) {
        val current = result ?: return@LaunchedEffect
        val baselineResultId = maxOf(persistedResultId, lastShownResultId)
        if (!shouldShowRecordingResult(current.id, baselineResultId, persistedResultIdLoaded)) {
            return@LaunchedEffect
        }
        lastShownResultId = current.id
        ioScope.launch(Dispatchers.IO) {
            runCatching {
                preferences.edit().putLong(KEY_LAST_SHOWN_RESULT_ID, current.id).apply()
            }.onFailure { AppLog.w(TAG, "写入录屏结果提示记录失败", it) }
        }
        val segmented = current.isSegmented || current.segmentCount > 1
        val (icon, text) = when (current.outcome) {
            ScreenRecordingOutcome.STARTED -> successIcon to startedText
            ScreenRecordingOutcome.SAVED -> successIcon to if (segmented) {
                savedSegmentsText
            } else {
                savedText
            }
            ScreenRecordingOutcome.SAVED_APP_STORAGE -> successIcon to if (segmented) {
                savedSegmentsAppStorageText
            } else {
                savedAppStorageText
            }
            ScreenRecordingOutcome.FAILED -> failureIcon to failedText
            ScreenRecordingOutcome.PERMISSION_DENIED -> failureIcon to permissionDeniedText
        }
        val shareable = isRecordingShareable(current.outcome, current.shareUris) &&
            snackbarHostState != null &&
            currentOnShareRecording != null
        if (shareable) {
            val hostState = snackbarHostState ?: return@LaunchedEffect
            hostState.currentSnackbarData?.dismiss()
            val snackbarResult = hostState.showSnackbar(
                message = text,
                actionLabel = shareActionLabel,
                duration = SnackbarDuration.Long,
            )
            if (snackbarResult == SnackbarResult.ActionPerformed) {
                currentOnShareRecording?.invoke(current.shareUris)
            }
        } else {
            showHud(PlayerHud(icon, text))
        }
    }
}
