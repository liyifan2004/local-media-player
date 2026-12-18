/*
[INPUT]: 依赖 android.Manifest/Build/PackageManager/Context/Intent/Uri/Settings、ContextCompat、Compose foundation.layout（ExperimentalLayoutApi、FlowRow、heightIn、Arrangement）、Material3（ButtonDefaults、MaterialTheme、Text）与 runtime（Composable、LaunchedEffect、getValue、mutableStateOf、remember、setValue）、activity.compose.rememberLauncherForActivityResult、lifecycle-runtime-compose（LifecycleResumeEffect、collectAsStateWithLifecycle）、ui.focus.FocusRequester、semantics（LiveRegionMode、heading、liveRegion、semantics、stateDescription）、ui.res.stringResource 与 R.string.player_notification_* / player_recording_* 资源、ui.theme（AppSpacing、appColors、MotionDuration、AppComponentTokens）、ui.components（AlertDialogInitialFocus、AppAlertDialog、AppTextButton）、recording（ScreenRecordingState、ScreenRecordingService、areRecordingNotificationsVisible）、同包 PipModeState、AppInitiatedRequestPermissionContract、markAppInitiatedExternalIntent 与 launchAppInitiatedExternalActivity
[OUTPUT]: 导出 POST_NOTIFICATIONS_MIN_SDK、shouldShowRationale、shouldAutoRequest、shouldRequestPermissionOnAllow、NotificationPermissionStore、SharedPreferencesNotificationPermissionStore、PlayerNotificationPermissionEffect（含 playbackStarted 触发门槛）与内部对话框
[POS]: ui/player 的通知权限单次引导与录屏通知缺失兜底边界。纯规则只判断 Android 13+ 未授权且从未说明/询问时展示引导；SharedPreferences（player_permission_prefs）持久化已提示标记；PlayerNotificationPermissionEffect 在首帧后经 IO 协程异步读取提示标记、权限与录屏通知可见性（读取完成前不展示权限说明），仅在非 PiP 且用户已产生播放意图（playbackStarted）后展示说明弹窗，点「允许」才经 AppInitiatedRequestPermissionContract（叠加 FLAG_ACTIVITY_NO_USER_ACTION）与 launchAppInitiatedExternalActivity 启动系统权限请求并标记抑制自动画中画，暂不/关闭/系统回调均写入 prompted 标记；录屏进行中且系统不会展示录屏通知时优先弹出停止录制/打开通知设置/继续录制弹窗（按钮行改用 FlowRow 防 200% 字号溢出，横纵间距取 AppSpacing.controlGap 满足相邻可点控件 ≥8dp 并支持 returnFocusRequester），通知设置与详情设置 Intent 经 markAppInitiatedExternalIntent 叠加 FLAG_ACTIVITY_NO_USER_ACTION 并经 launchAppInitiatedExternalActivity(suppressPause = false) 启动，仅标记抑制自动画中画不抑制后台暂停，双回退均失败时清除。两个弹窗标题带 heading 语义且不叠加 liveRegion，仅正文做 polite 播报；弹窗按钮经 AppTextButton 与 ButtonDefaults.textButtonColors 规范配色（终止录屏 error、次要操作 textSecondary，禁用统一 textTertiary），文案继承主题字重。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.liyifan.oneframe.ui.components.AlertDialogInitialFocus
import com.liyifan.oneframe.ui.components.AppAlertDialog
import com.liyifan.oneframe.ui.components.AppTextButton
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.liyifan.oneframe.R
import com.liyifan.oneframe.recording.ScreenRecordingService
import com.liyifan.oneframe.recording.ScreenRecordingState
import com.liyifan.oneframe.recording.areRecordingNotificationsVisible
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.appColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.liyifan.oneframe.ui.theme.AppComponentTokens

const val POST_NOTIFICATIONS_MIN_SDK: Int = 33

fun shouldShowRationale(
    hasPermission: Boolean,
    sdkInt: Int,
    alreadyExplained: Boolean,
): Boolean = sdkInt >= POST_NOTIFICATIONS_MIN_SDK && !hasPermission && !alreadyExplained

fun shouldAutoRequest(
    hasPermission: Boolean,
    sdkInt: Int,
    alreadyPrompted: Boolean,
): Boolean = shouldShowRationale(
    hasPermission = hasPermission,
    sdkInt = sdkInt,
    alreadyExplained = alreadyPrompted,
)

fun shouldRequestPermissionOnAllow(
    sdkInt: Int,
    hasPermission: Boolean,
): Boolean = sdkInt >= POST_NOTIFICATIONS_MIN_SDK && !hasPermission

interface NotificationPermissionStore {
    fun isPrompted(): Boolean
    fun markPrompted()
}

class SharedPreferencesNotificationPermissionStore(context: Context) : NotificationPermissionStore {
    private val appContext = context.applicationContext
    private val preferences by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        appContext.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
    }

    override fun isPrompted(): Boolean = runCatching {
        preferences.getBoolean(KEY_NOTIFICATION_PERMISSION_PROMPTED, false)
    }.getOrDefault(false)

    override fun markPrompted() {
        runCatching {
            preferences.edit()
                .putBoolean(KEY_NOTIFICATION_PERMISSION_PROMPTED, true)
                .apply()
        }
    }

    companion object {
        const val PREFERENCES_NAME = "player_permission_prefs"
        const val KEY_NOTIFICATION_PERMISSION_PROMPTED = "notification_permission_prompted"
    }
}

private fun hasNotificationPermission(context: Context): Boolean =
    Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
        PackageManager.PERMISSION_GRANTED

@Composable
fun PlayerNotificationPermissionEffect(
    context: Context,
    isInPip: Boolean = false,
    playbackStarted: Boolean = true,
) {
    val store = remember(context) { SharedPreferencesNotificationPermissionStore(context) }
    val resumeScope = rememberCoroutineScope()
    var hasPermission by remember(context) { mutableStateOf(true) }
    var notificationsVisible by remember(context) { mutableStateOf(true) }
    var prompted by remember(store) { mutableStateOf(false) }
    var promptedLoaded by remember(store) { mutableStateOf(false) }
    var rationaleVisible by remember { mutableStateOf(false) }
    val isRecording by ScreenRecordingState.isRecording.collectAsStateWithLifecycle()
    var recordingNoticeDismissed by remember { mutableStateOf(false) }
    val markPrompted: () -> Unit = {
        prompted = true
        store.markPrompted()
    }
    val launcher = rememberLauncherForActivityResult(
        contract = AppInitiatedRequestPermissionContract,
    ) {
        hasPermission = hasNotificationPermission(context)
        markPrompted()
        rationaleVisible = false
    }
    LaunchedEffect(store, context) {
        val loadedPrompted = withContext(Dispatchers.IO) {
            runCatching { store.isPrompted() }.getOrDefault(false)
        }
        val permission = withContext(Dispatchers.IO) { hasNotificationPermission(context) }
        val visible = withContext(Dispatchers.IO) {
            runCatching { areRecordingNotificationsVisible(context) }.getOrDefault(true)
        }
        prompted = loadedPrompted
        promptedLoaded = true
        hasPermission = permission
        notificationsVisible = visible
    }
    LifecycleResumeEffect(context) {
        resumeScope.launch {
            val permission = withContext(Dispatchers.IO) { hasNotificationPermission(context) }
            val visible = withContext(Dispatchers.IO) {
                runCatching { areRecordingNotificationsVisible(context) }.getOrDefault(true)
            }
            hasPermission = permission
            notificationsVisible = visible
        }
        onPauseOrDispose { }
    }
    LaunchedEffect(isRecording) {
        if (!isRecording) recordingNoticeDismissed = false
    }
    LaunchedEffect(isInPip, hasPermission, prompted, promptedLoaded, playbackStarted) {
        // 仅在用户产生真实播放意图且首选项读取完成后才展示通知权限说明，避免首次打开播放页即打断。
        rationaleVisible = promptedLoaded && !isInPip && playbackStarted && shouldShowRationale(
            hasPermission = hasPermission,
            sdkInt = Build.VERSION.SDK_INT,
            alreadyExplained = prompted,
        )
    }
    val showRecordingNotice = isRecording &&
        !isInPip &&
        !notificationsVisible &&
        !recordingNoticeDismissed
    if (showRecordingNotice) {
        RecordingNotificationMissingDialog(
            onStop = {
                runCatching {
                    context.applicationContext.startService(
                        ScreenRecordingService.stopIntent(context.applicationContext),
                    )
                }
            },
            onOpenSettings = {
                recordingNoticeDismissed = true
                openNotificationSettings(context.applicationContext)
            },
            onKeepRecording = { recordingNoticeDismissed = true },
        )
    } else if (rationaleVisible && !isInPip) {
        val requestPermission = {
            rationaleVisible = false
            markPrompted()
            if (shouldRequestPermissionOnAllow(Build.VERSION.SDK_INT, hasPermission)) {
                launchAppInitiatedExternalActivity {
                    launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
        }
        PlayerNotificationPermissionDialog(
            onAllow = requestPermission,
            onLater = {
                rationaleVisible = false
                markPrompted()
            },
        )
    }
}

private fun openNotificationSettings(context: Context) {
    val notificationIntent = markAppInitiatedExternalIntent(
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
    )
    PipModeState.markAppInitiatedActivityLaunch(pauseSuppression = false)
    val opened = launchAppInitiatedExternalActivity(suppressPause = false) {
        context.startActivity(notificationIntent)
    }
    if (!opened) {
        val fallbackIntent = markAppInitiatedExternalIntent(
            Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.parse("package:${context.packageName}"),
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
        val fallbackOpened = launchAppInitiatedExternalActivity(suppressPause = false) {
            context.startActivity(fallbackIntent)
        }
        if (!fallbackOpened) {
            PipModeState.clearAppInitiatedActivityLaunch()
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RecordingNotificationMissingDialog(
    onStop: () -> Unit,
    onOpenSettings: () -> Unit,
    onKeepRecording: () -> Unit,
    returnFocusRequester: FocusRequester? = null,
) {
    AppAlertDialog(
        onDismissRequest = onKeepRecording,
        initialFocus = AlertDialogInitialFocus.DISMISS,
        shape = MaterialTheme.shapes.extraLarge,
        containerColor = appColors.surfaceElevated,
        titleContentColor = appColors.textPrimary,
        textContentColor = appColors.textSecondary,
        returnFocusRequester = returnFocusRequester,
        title = {
            Text(
                text = stringResource(R.string.player_recording_notification_missing_title),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.semantics { heading() },
            )
        },
        text = {
            Text(
                text = stringResource(R.string.player_recording_notification_missing_message),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        },
        confirmButton = {
            AppTextButton(
                onClick = onStop,
                colors = ButtonDefaults.textButtonColors(
                    contentColor = appColors.error,
                    disabledContentColor = appColors.textTertiary,
                ),
                modifier = Modifier.heightIn(min = AppComponentTokens.TouchTarget),
            ) {
                Text(
                    text = stringResource(R.string.player_recording_notification_stop),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        },
        dismissButton = {
            FlowRow(
                verticalArrangement = Arrangement.spacedBy(AppSpacing.controlGap),
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.controlGap),
            ) {
                AppTextButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.heightIn(min = AppComponentTokens.TouchTarget),
                ) {
                    Text(
                        text = stringResource(R.string.player_recording_notification_settings),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
                AppTextButton(
                    onClick = onKeepRecording,
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = appColors.textSecondary,
                        disabledContentColor = appColors.textTertiary,
                    ),
                    modifier = Modifier.heightIn(min = AppComponentTokens.TouchTarget),
                ) {
                    Text(
                        text = stringResource(R.string.player_recording_notification_keep),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        },
    )
}

@Composable
internal fun PlayerNotificationPermissionDialog(
    onAllow: () -> Unit,
    onLater: () -> Unit,
    returnFocusRequester: FocusRequester? = null,
) {
    val allowStateDescription = stringResource(R.string.player_notification_allow_state)
    val laterStateDescription = stringResource(R.string.player_notification_later_state)
    AppAlertDialog(
        onDismissRequest = onLater,
        initialFocus = AlertDialogInitialFocus.CONFIRM,
        shape = MaterialTheme.shapes.extraLarge,
        containerColor = appColors.surfaceElevated,
        titleContentColor = appColors.textPrimary,
        textContentColor = appColors.textSecondary,
        returnFocusRequester = returnFocusRequester,
        title = {
            Text(
                text = stringResource(R.string.player_notification_rationale_title),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.semantics { heading() },
            )
        },
        text = {
            Text(
                text = stringResource(R.string.player_notification_rationale_message),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        },
        confirmButton = {
            AppTextButton(
                onClick = onAllow,
                modifier = Modifier
                    .heightIn(min = AppComponentTokens.TouchTarget)
                    .semantics { stateDescription = allowStateDescription },
            ) {
                Text(
                    text = stringResource(R.string.player_notification_allow),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        },
        dismissButton = {
            AppTextButton(
                onClick = onLater,
                colors = ButtonDefaults.textButtonColors(
                    contentColor = appColors.textSecondary,
                    disabledContentColor = appColors.textTertiary,
                ),
                modifier = Modifier
                    .heightIn(min = AppComponentTokens.TouchTarget)
                    .semantics { stateDescription = laterStateDescription },
            ) {
                Text(
                    text = stringResource(R.string.player_notification_later),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        },
    )
}
