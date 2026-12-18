/*
[INPUT]: 依赖 android.Manifest、android.app.Activity、android.content.Context/Intent、android.content.pm.PackageManager、android.media.projection.MediaProjectionManager、androidx.activity.compose.rememberLauncherForActivityResult、androidx.activity.result.contract.ActivityResultContracts、androidx.core.content.ContextCompat、androidx.lifecycle.compose.collectAsStateWithLifecycle；依赖 Compose（Composable、Stable、State、LaunchedEffect、getValue、mutableStateOf、remember、rememberCoroutineScope、rememberUpdatedState、rememberSaveable、setValue、LocalContext、foundation.layout.Arrangement、ui.focus.FocusRequester、ui.res.stringResource/pluralStringResource、ui.semantics（LiveRegionMode、heading、liveRegion、semantics）、ui.unit.dp）与 Material3（ButtonDefaults、Switch、SnackbarDuration、SnackbarHostState、SnackbarResult、Text、MaterialTheme）、按钮与对话框（AlertDialogInitialFocus、AppAlertDialog、AppTextButton、appSwitchColors）与图标；依赖 R.string.player_record_* / player_recording_* 资源、recording 包、util.AppLog、kotlinx.coroutines（Dispatchers、launch、withContext）与同包 PlayerHud、DeferredSharedPreferences、markAppInitiatedExternalIntent、launchAppInitiatedExternalActivity 与 AppInitiatedRequestPermissionContract
[OUTPUT]: 导出 internal ScreenRecordingController、rememberScreenRecordingController 可组合控制器、rememberScreenRecordingResultEffect 结果反馈副作用（可分享保存结果走带「分享」动作的 Snackbar，其余走 HUD）与纯规则 shouldShowRecordingResult、isRecordingShareable、RecordingMicPermissionStep、resolveRecordingMicPermissionStep、RecordingMicDeniedChoice、RecordingMicDeniedAction、resolveRecordingMicDeniedAction
[POS]: ui/player 的屏幕录制入口。点击录制先展示麦克风选择弹窗（record_with_mic 持久化，开关行经 rememberAppFocusIndicationForShape(small) 按形状绘制焦点环并以 toggleable(Role.Switch) 自带状态语义，不叠加重复 stateDescription，consentPending/pendingRecordAudio/showAudioChoiceDialog/showMicDeniedDialog 使用 rememberSaveable 抵抗 Activity 重建，recordWithMic 以轻量 rememberSaveable 初值并以 DeferredSharedPreferences 惰性获取 player_recording_prefs，经 Dispatchers.IO 异步读取并避免首次磁盘 XML 解析阻塞主线程，用户修改后不被迟到读取覆盖且写入在 IO 协程执行；麦克风选择弹窗与麦克风被拒弹窗均传入调用方提供的 dialogReturnFocusRequester 由 AppAlertDialog 关闭时归还焦点，该 FocusRequester 由调用方挂载在真实可见主播放键上并经 ScreenRecordingController 暴露，不再挂载 0dp 焦点锚点；麦克风选择弹窗按钮经 AppTextButton 与 ButtonDefaults.textButtonColors 规范配色并配禁用色；麦克风权限被拒后不静默降级开录，经 PlayerRecordingMicDeniedDialog（标题 heading、正文 polite liveRegion、returnFocusRequester 归还焦点，次按钮 Column 纵向间距取 AppSpacing.controlGap 满足 ≥8dp）让用户选择带麦克风重试/不带麦克风继续/取消，选择前保持 consentPending 且不启动录屏，决策由纯规则 resolveRecordingMicPermissionStep 与 resolveRecordingMicDeniedAction 判定；录屏分段结果文案经 plurals 资源；麦克风权限请求经 AppInitiatedRequestPermissionContract 叠加 FLAG_ACTIVITY_NO_USER_ACTION 并经 launchAppInitiatedExternalActivity 标记抑制自动画中画，MediaProjection 授权 Intent 经 markAppInitiatedExternalIntent 叠加该标志并经 launchAppInitiatedExternalActivity 启动，授权后启动 ScreenRecordingService 或发布失败/拒绝结果；结果副作用经 DeferredSharedPreferences 在 Dispatchers.IO 读取并写回 player_recording_prefs 的 last_shown_result_id，读取完成前不重复提示，离开播放页期间产生的保存/失败结果在返回后只提示一次且不被丢弃；保存成功且携带已保存分段 URI 时经调用方传入的 SnackbarHostState 展示带「分享」动作的 Long Snackbar（点击回调 onShareRecording 传回分段 URI，立即抢占当前提示且同一结果只展示一次），非分享结果仍以 HUD 展示；保存成功文案说明正在加入媒体库「录屏」（由录制服务异步导入）。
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.liyifan.oneframe.ui.theme.AppIcons
import com.liyifan.oneframe.R
import com.liyifan.oneframe.recording.ScreenRecordingOutcome
import com.liyifan.oneframe.recording.ScreenRecordingService
import com.liyifan.oneframe.recording.ScreenRecordingState
import com.liyifan.oneframe.ui.components.AlertDialogInitialFocus
import com.liyifan.oneframe.ui.components.AppAlertDialog
import com.liyifan.oneframe.ui.components.AppTextButton
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors
import com.liyifan.oneframe.ui.theme.appSwitchColors
import com.liyifan.oneframe.ui.theme.rememberAppFocusIndicationForShape
import com.liyifan.oneframe.ui.theme.AppComponentTokens
import com.liyifan.oneframe.util.AppLog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val RECORDING_PREFERENCES_NAME = "player_recording_prefs"
private const val KEY_RECORD_WITH_MIC = "record_with_mic"
private const val KEY_LAST_SHOWN_RESULT_ID = "last_shown_result_id"
private const val TAG = "PlayerScreenRecording"

@Stable
internal class ScreenRecordingController(
    val isRecording: State<Boolean>,
    val onToggleRecording: () -> Unit,
    val dialogReturnFocusRequester: FocusRequester,
)

private fun hasRecordAudioPermission(context: Context): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
        PackageManager.PERMISSION_GRANTED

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
    ScreenRecordingOutcome.SAVED_APP_STORAGE -> shareUris.any { uri -> uri.isNotBlank() }
    ScreenRecordingOutcome.STARTED,
    ScreenRecordingOutcome.FAILED,
    ScreenRecordingOutcome.PERMISSION_DENIED -> false
}

/** 麦克风权限返回后的下一步：授权才带麦克风进入录屏授权，拒绝必须弹窗等待用户重选而非静默降级。 */
internal enum class RecordingMicPermissionStep {
    LAUNCH_CONSENT_WITH_MIC,
    SHOW_MIC_DENIED_DIALOG,
}

internal fun resolveRecordingMicPermissionStep(
    granted: Boolean,
    hasPermission: Boolean,
): RecordingMicPermissionStep =
    if (granted && hasPermission) {
        RecordingMicPermissionStep.LAUNCH_CONSENT_WITH_MIC
    } else {
        RecordingMicPermissionStep.SHOW_MIC_DENIED_DIALOG
    }

/** 麦克风被拒弹窗的用户选择。 */
internal enum class RecordingMicDeniedChoice {
    RETRY_WITH_MIC,
    CONTINUE_WITHOUT_MIC,
    CANCEL,
}

/** 麦克风被拒后的下一步动作。 */
internal enum class RecordingMicDeniedAction {
    REQUEST_MIC_PERMISSION,
    LAUNCH_PROJECTION_WITHOUT_MIC,
    CANCEL_RECORDING,
}

internal fun resolveRecordingMicDeniedAction(choice: RecordingMicDeniedChoice): RecordingMicDeniedAction =
    when (choice) {
        RecordingMicDeniedChoice.RETRY_WITH_MIC -> RecordingMicDeniedAction.REQUEST_MIC_PERMISSION
        RecordingMicDeniedChoice.CONTINUE_WITHOUT_MIC ->
            RecordingMicDeniedAction.LAUNCH_PROJECTION_WITHOUT_MIC
        RecordingMicDeniedChoice.CANCEL -> RecordingMicDeniedAction.CANCEL_RECORDING
    }

@Composable
internal fun rememberScreenRecordingController(
    context: Context,
    dialogReturnFocusRequester: FocusRequester,
    onAudioPermissionDenied: () -> Unit = {},
): ScreenRecordingController {
    val appContext = context.applicationContext ?: context
    val preferences = remember(appContext) {
        DeferredSharedPreferences(appContext, RECORDING_PREFERENCES_NAME)
    }
    val isRecording = ScreenRecordingState.isRecording.collectAsStateWithLifecycle()
    val ioScope = rememberCoroutineScope()
    var consentPending by rememberSaveable { mutableStateOf(false) }
    var pendingRecordAudio by rememberSaveable { mutableStateOf(false) }
    var showAudioChoiceDialog by rememberSaveable { mutableStateOf(false) }
    var showMicDeniedDialog by rememberSaveable { mutableStateOf(false) }
    var recordWithMic by rememberSaveable { mutableStateOf(false) }
    var recordWithMicEdited by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(preferences) {
        val stored = withContext(Dispatchers.IO) {
            runCatching { preferences.getBoolean(KEY_RECORD_WITH_MIC, false) }
                .onFailure { AppLog.w(TAG, "读取录屏麦克风偏好失败", it) }
                .getOrDefault(false)
        }
        if (!recordWithMicEdited) {
            recordWithMic = stored
        }
    }
    val persistRecordWithMic: (Boolean) -> Unit = { includeMic ->
        ioScope.launch(Dispatchers.IO) {
            runCatching {
                preferences.edit().putBoolean(KEY_RECORD_WITH_MIC, includeMic).apply()
            }.onFailure { AppLog.w(TAG, "保存录屏麦克风偏好失败", it) }
        }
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
            projectionManager?.createScreenCaptureIntent()?.let { intent ->
                markAppInitiatedExternalIntent(intent)
            }
        }.getOrNull()
        if (captureIntent == null) {
            consentPending = false
            pendingRecordAudio = false
            ScreenRecordingState.publishOutcome(ScreenRecordingOutcome.FAILED)
        } else {
            pendingRecordAudio = recordAudio
            val launched = launchAppInitiatedExternalActivity {
                projectionLauncher.launch(captureIntent)
            }
            if (!launched) {
                consentPending = false
                pendingRecordAudio = false
                ScreenRecordingState.publishOutcome(ScreenRecordingOutcome.FAILED)
            }
        }
    }
    val audioPermissionLauncher = rememberLauncherForActivityResult(
        AppInitiatedRequestPermissionContract,
    ) { granted ->
        when (
            resolveRecordingMicPermissionStep(
                granted = granted,
                hasPermission = hasRecordAudioPermission(appContext),
            )
        ) {
            RecordingMicPermissionStep.LAUNCH_CONSENT_WITH_MIC -> launchProjectionConsent(true)
            RecordingMicPermissionStep.SHOW_MIC_DENIED_DIALOG -> showMicDeniedDialog = true
        }
    }
    val requestMicPermission: () -> Unit = {
        val requested = launchAppInitiatedExternalActivity {
            audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
        if (!requested) {
            showMicDeniedDialog = true
        }
    }
    val onMicDeniedChoice: (RecordingMicDeniedChoice) -> Unit = { choice ->
        when (resolveRecordingMicDeniedAction(choice)) {
            RecordingMicDeniedAction.REQUEST_MIC_PERMISSION -> {
                showMicDeniedDialog = false
                requestMicPermission()
            }

            RecordingMicDeniedAction.LAUNCH_PROJECTION_WITHOUT_MIC -> {
                showMicDeniedDialog = false
                persistRecordWithMic(false)
                onAudioPermissionDenied()
                launchProjectionConsent(false)
            }

            RecordingMicDeniedAction.CANCEL_RECORDING -> {
                showMicDeniedDialog = false
                consentPending = false
            }
        }
    }
    val startRecordingWithChoice: (Boolean) -> Unit = { includeMic ->
        showAudioChoiceDialog = false
        persistRecordWithMic(includeMic)
        consentPending = true
        if (!includeMic) {
            launchProjectionConsent(false)
        } else if (hasRecordAudioPermission(appContext)) {
            launchProjectionConsent(true)
        } else {
            requestMicPermission()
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
            showAudioChoiceDialog = true
        }
    }
    if (showMicDeniedDialog) {
        PlayerRecordingMicDeniedDialog(
            onRetryWithMic = { onMicDeniedChoice(RecordingMicDeniedChoice.RETRY_WITH_MIC) },
            onContinueWithoutMic = {
                onMicDeniedChoice(RecordingMicDeniedChoice.CONTINUE_WITHOUT_MIC)
            },
            onCancel = { onMicDeniedChoice(RecordingMicDeniedChoice.CANCEL) },
            returnFocusRequester = dialogReturnFocusRequester,
        )
    } else if (showAudioChoiceDialog) {
        PlayerRecordingAudioChoiceDialog(
            recordWithMic = recordWithMic,
            onRecordWithMicChange = {
                recordWithMic = it
                recordWithMicEdited = true
            },
            onConfirm = { startRecordingWithChoice(recordWithMic) },
            onDismiss = { showAudioChoiceDialog = false },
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
private fun PlayerRecordingAudioChoiceDialog(
    recordWithMic: Boolean,
    onRecordWithMicChange: (Boolean) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    returnFocusRequester: FocusRequester? = null,
) {
    val switchLabel = stringResource(R.string.player_record_audio_switch)
    AppAlertDialog(
        onDismissRequest = onDismiss,
        shape = MaterialTheme.shapes.extraLarge,
        returnFocusRequester = returnFocusRequester,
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
                val toggleShape = MaterialTheme.shapes.small
                val toggleInteractionSource = remember { MutableInteractionSource() }
                val toggleFocusIndication = rememberAppFocusIndicationForShape(toggleShape)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = AppComponentTokens.TouchTarget)
                        .clip(toggleShape)
                        .toggleable(
                            value = recordWithMic,
                            interactionSource = toggleInteractionSource,
                            indication = toggleFocusIndication,
                            role = Role.Switch,
                            onValueChange = onRecordWithMicChange,
                        ),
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
                modifier = Modifier.heightIn(min = AppComponentTokens.TouchTarget),
            ) {
                Text(
                    text = stringResource(R.string.player_record_audio_dialog_start),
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
                    text = stringResource(R.string.player_record_audio_dialog_cancel),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        },
    )
}

@Composable
private fun PlayerRecordingMicDeniedDialog(
    onRetryWithMic: () -> Unit,
    onContinueWithoutMic: () -> Unit,
    onCancel: () -> Unit,
    returnFocusRequester: FocusRequester? = null,
) {
    AppAlertDialog(
        onDismissRequest = onCancel,
        initialFocus = AlertDialogInitialFocus.CONFIRM,
        shape = MaterialTheme.shapes.extraLarge,
        containerColor = appColors.surfaceElevated,
        titleContentColor = appColors.textPrimary,
        textContentColor = appColors.textSecondary,
        returnFocusRequester = returnFocusRequester,
        title = {
            Text(
                text = stringResource(R.string.player_record_audio_denied_dialog_title),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.semantics { heading() },
            )
        },
        text = {
            Text(
                text = stringResource(R.string.player_record_audio_denied_dialog_message),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        },
        confirmButton = {
            AppTextButton(
                onClick = onRetryWithMic,
                modifier = Modifier.heightIn(min = AppComponentTokens.TouchTarget),
            ) {
                Text(
                    text = stringResource(R.string.player_record_audio_denied_retry),
                    color = appColors.accent,
                )
            }
        },
        dismissButton = {
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(AppSpacing.controlGap),
            ) {
                AppTextButton(
                    onClick = onContinueWithoutMic,
                    modifier = Modifier.heightIn(min = AppComponentTokens.TouchTarget),
                ) {
                    Text(
                        text = stringResource(R.string.player_record_audio_denied_continue),
                        color = appColors.textSecondary,
                    )
                }
                AppTextButton(
                    onClick = onCancel,
                    modifier = Modifier.heightIn(min = AppComponentTokens.TouchTarget),
                ) {
                    Text(
                        text = stringResource(R.string.player_record_audio_dialog_cancel),
                        color = appColors.textSecondary,
                    )
                }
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
