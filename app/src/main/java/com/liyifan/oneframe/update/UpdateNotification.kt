/*
[INPUT]: 依赖 android.Manifest、android.app（NotificationChannel、NotificationManager、PendingIntent）、android.content（BroadcastReceiver、Context、Intent）、android.content.pm.PackageManager、android.os.Build、androidx.core.app.NotificationCompat、androidx.core.content.ContextCompat、MainActivity、util.AppLog、util.withAppLocale、kotlinx.coroutines（CoroutineScope、Dispatchers、SupervisorJob、launch）、R.drawable.ic_notification_oneframe 与 R.string.update_notification_* 中英资源、同包 UpdateManager/UpdateScheduler/UpdateUiState
[OUTPUT]: 导出通知常量 UPDATE_NOTIFICATION_ID/UPDATE_NOTIFICATION_CHANNEL_ID/ACTION_INSTALL_READY_UPDATE/UPDATE_ACTION_EXTRA_VERSION、纯规则类型 UpdateNotificationKind（含 FAILED）/UpdateNotificationAction（含 RETRY_DOWNLOAD）/UpdateNotificationSpec 与函数 updateNotificationProgressPercent、resolveUpdateNotification、shouldShowDownloadFailureNotification、shouldPostUpdateNotification、cancelUpdateNotification，以及内部类 UpdateNotificationController（sync、dismiss、refreshLocalization）、UpdateNotificationActionReceiver（取消下载、重试下载与关闭广播动作）
[POS]: update 包的更新下载通知层。UpdateManager 在 IO 作用域收集状态流并调用 UpdateNotificationController.sync，把下载中、等待 Wi-Fi、下载失败/超时、就绪映射为 ongoing 进度通知、非 ongoing 失败重试通知或就绪安装通知并在取消/离线/无通知态清理残留；Android 13+ 未授权、通知总开关关闭或渠道被关闭时安全跳过（权限检查异常按不可发送处理）；安装动作经不可变 PendingIntent.getActivity 直开 MainActivity 并携带 ACTION_INSTALL_READY_UPDATE 由宿主调用 UpdateManager.startInstall，避开 Android 12+ 通知蹦床限制；取消下载、重试下载与关闭动作经显式不可变 PendingIntent 广播到导出关闭的 UpdateNotificationActionReceiver，取消动作附 UPDATE_ACTION_EXTRA_VERSION 携带目标版本；接收器立即 goAsync 并在 IO 协程执行动作与 finally finish，避免冷进程在 onReceive 主线程首次解析偏好；取消动作调用 UpdateManager.cancelWaitingDownloadFromNotification 等待初始化后写入取消记录（并取消 WorkManager 任务），重试与关闭动作分别触发 UpdateManager.retryDownload 与 dismissDownloadFailureNotification，渠道名称/描述、通知标题/正文/动作文案均经 withAppLocale 按当前应用语言本地化构建，渠道同名已存在时仍按本地化新值更新，refreshLocalization 重置同步状态并在应用语言切换后重发当前通知，渠道创建与通知发送异常记录 AppLog 不崩溃。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.update

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.liyifan.oneframe.MainActivity
import com.liyifan.oneframe.R
import com.liyifan.oneframe.util.AppLog
import com.liyifan.oneframe.util.withAppLocale
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

const val UPDATE_NOTIFICATION_ID: Int = 4100
const val UPDATE_NOTIFICATION_CHANNEL_ID: String = "updates"
const val ACTION_INSTALL_READY_UPDATE: String =
    "com.liyifan.oneframe.action.INSTALL_READY_UPDATE"
internal const val UPDATE_NOTIFICATION_PERMISSION_MIN_SDK: Int = 33
internal const val UPDATE_ACTION_CANCEL_DOWNLOAD: String =
    "com.liyifan.oneframe.update.action.CANCEL_DOWNLOAD"
internal const val UPDATE_ACTION_RETRY_DOWNLOAD: String =
    "com.liyifan.oneframe.update.action.RETRY_DOWNLOAD"
internal const val UPDATE_ACTION_DISMISS: String =
    "com.liyifan.oneframe.update.action.DISMISS"
internal const val UPDATE_ACTION_EXTRA_VERSION: String =
    "com.liyifan.oneframe.update.extra.VERSION_NAME"

enum class UpdateNotificationKind {
    DOWNLOADING,
    WAITING_FOR_WIFI,
    READY,
    FAILED,
}

enum class UpdateNotificationAction {
    CANCEL_DOWNLOAD,
    INSTALL,
    RETRY_DOWNLOAD,
}

/** 通知展示映射结果：由 UpdateUiState 纯映射得到，供控制器与纯 JVM 测试共用。 */
data class UpdateNotificationSpec(
    val kind: UpdateNotificationKind,
    val versionName: String,
    val progressPercent: Int?,
    val indeterminate: Boolean,
    val needsInstallPermission: Boolean,
    val ongoing: Boolean,
    val action: UpdateNotificationAction,
)

/** 将 0..1 下载进度映射为 0..100 整数百分比；空值、NaN 与无穷返回 null（未知总长）。 */
internal fun updateNotificationProgressPercent(progress: Float?): Int? {
    if (progress == null || !progress.isFinite()) return null
    return (progress.coerceIn(0f, 1f) * 100f).roundToInt().coerceIn(0, 100)
}

private val DOWNLOAD_FAILURE_NOTIFICATION_ERROR_KINDS = setOf(
    UpdateErrorKind.DOWNLOAD_FAILED,
    UpdateErrorKind.DOWNLOAD_TIMEOUT,
    UpdateErrorKind.NETWORK_UNAVAILABLE,
    UpdateErrorKind.DOWNLOAD_URL_INSECURE,
    UpdateErrorKind.DOWNLOAD_REDIRECT_INSECURE,
    UpdateErrorKind.DOWNLOAD_REDIRECT_MISSING,
    UpdateErrorKind.DOWNLOAD_TOO_MANY_REDIRECTS,
    UpdateErrorKind.DOWNLOAD_REDIRECT_INVALID,
    UpdateErrorKind.DOWNLOAD_HTTP_STATUS,
    UpdateErrorKind.DOWNLOAD_APK_EMPTY,
)

/** 当前错误是否属于应在通知栏保留失败反馈的下载失败类型。 */
internal fun isDownloadFailureNotificationErrorKind(kind: UpdateErrorKind?): Boolean =
    kind != null && kind in DOWNLOAD_FAILURE_NOTIFICATION_ERROR_KINDS

/** 下载失败或超时且无就绪版本、未离线、未忽略时保留非 ongoing 失败通知供重试。 */
internal fun shouldShowDownloadFailureNotification(state: UpdateUiState): Boolean {
    if (state.offlineMode) return false
    if (state.downloading || state.waitingForWifi) return false
    val available = state.availableVersionName ?: return false
    if (state.readyVersionName != null) return false
    if (state.skippedVersion == available) return false
    return isDownloadFailureNotificationErrorKind(state.errorKind)
}

/**
 * 更新状态到通知展示的纯映射：
 * 就绪版本优先展示安装通知（被忽略时就绪版本不打扰）；离线、已取消或检查中不展示通知；
 * 可下载版本在下载中展示进度通知（总长未知为 indeterminate），等待 Wi-Fi 时展示可取消的等待通知，
 * 下载失败或超时时保留非 ongoing 失败通知并提供重试与关闭动作。
 */
internal fun resolveUpdateNotification(state: UpdateUiState): UpdateNotificationSpec? {
    val readyVersion = state.readyVersionName
    if (readyVersion != null) {
        if (state.skippedVersion == readyVersion) return null
        return UpdateNotificationSpec(
            kind = UpdateNotificationKind.READY,
            versionName = readyVersion,
            progressPercent = null,
            indeterminate = false,
            needsInstallPermission = state.needsInstallPermission,
            ongoing = false,
            action = UpdateNotificationAction.INSTALL,
        )
    }
    if (state.offlineMode) return null
    val availableVersion = state.availableVersionName ?: return null
    if (state.downloading) {
        val percent = updateNotificationProgressPercent(state.downloadProgress)
        return UpdateNotificationSpec(
            kind = UpdateNotificationKind.DOWNLOADING,
            versionName = availableVersion,
            progressPercent = percent,
            indeterminate = percent == null,
            needsInstallPermission = false,
            ongoing = true,
            action = UpdateNotificationAction.CANCEL_DOWNLOAD,
        )
    }
    if (state.waitingForWifi) {
        return UpdateNotificationSpec(
            kind = UpdateNotificationKind.WAITING_FOR_WIFI,
            versionName = availableVersion,
            progressPercent = null,
            indeterminate = false,
            needsInstallPermission = false,
            ongoing = true,
            action = UpdateNotificationAction.CANCEL_DOWNLOAD,
        )
    }
    if (shouldShowDownloadFailureNotification(state)) {
        return UpdateNotificationSpec(
            kind = UpdateNotificationKind.FAILED,
            versionName = availableVersion,
            progressPercent = null,
            indeterminate = false,
            needsInstallPermission = false,
            ongoing = false,
            action = UpdateNotificationAction.RETRY_DOWNLOAD,
        )
    }
    return null
}

/** 通知展示准入纯规则：通知总开关开启、渠道未关闭且 Android 13+ 已授予通知权限。 */
internal fun shouldPostUpdateNotification(
    sdkInt: Int,
    hasPermission: Boolean,
    notificationsEnabled: Boolean,
    channelBlocked: Boolean,
): Boolean {
    if (!notificationsEnabled) return false
    if (channelBlocked) return false
    return sdkInt < UPDATE_NOTIFICATION_PERMISSION_MIN_SDK || hasPermission
}

internal fun canPostUpdateNotification(context: Context): Boolean {
    val notificationManager = context.getSystemService(NotificationManager::class.java) ?: return false
    val hasPermission = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
        PackageManager.PERMISSION_GRANTED
    val channel = notificationManager.getNotificationChannel(UPDATE_NOTIFICATION_CHANNEL_ID)
    return shouldPostUpdateNotification(
        sdkInt = Build.VERSION.SDK_INT,
        hasPermission = hasPermission,
        notificationsEnabled = notificationManager.areNotificationsEnabled(),
        channelBlocked = channel?.importance == NotificationManager.IMPORTANCE_NONE,
    )
}

/** 更新通知控制器：按 spec 变化幂等发送/取消通知，首次同步清理进程被杀遗留的旧通知。 */
internal class UpdateNotificationController(context: Context) {
    private val appContext = context.applicationContext
    private var lastSpec: UpdateNotificationSpec? = null
    private var hasSynced: Boolean = false

    @Synchronized
    fun sync(spec: UpdateNotificationSpec?) {
        if (hasSynced && spec == lastSpec) return
        val notificationManager = appContext.getSystemService(NotificationManager::class.java)
        if (notificationManager == null) {
            hasSynced = true
            lastSpec = spec
            return
        }
        if (spec == null) {
            hasSynced = true
            lastSpec = null
            cancelInternal(notificationManager)
            return
        }
        val canPost = runCatching { canPostUpdateNotification(appContext) }.getOrDefault(false)
        if (!canPost) {
            hasSynced = true
            lastSpec = null
            cancelInternal(notificationManager)
            return
        }
        hasSynced = true
        lastSpec = spec
        runCatching {
            ensureNotificationChannel(notificationManager)
            notificationManager.notify(UPDATE_NOTIFICATION_ID, buildNotification(spec))
        }.onFailure { AppLog.w(TAG, "更新通知发送失败 kind=${spec.kind}", it) }
    }

    /** 清理当前通知但保留最近 spec，避免同一失败状态在用户关闭后立即重新弹出。 */
    @Synchronized
    fun dismiss() {
        val notificationManager = appContext.getSystemService(NotificationManager::class.java) ?: return
        cancelInternal(notificationManager)
    }

    /**
     * 应用语言切换后刷新更新通知渠道与活跃通知：重置同步去重标记并按当前语言重建渠道名称/描述，
     * 由 UpdateManager 随后调用 sync 重发当前 spec（无通知时保持清理态）。
     */
    @Synchronized
    fun refreshLocalization() {
        hasSynced = false
        val notificationManager = appContext.getSystemService(NotificationManager::class.java) ?: return
        runCatching { ensureNotificationChannel(notificationManager) }
            .onFailure { AppLog.w(TAG, "刷新更新通知渠道失败", it) }
    }

    private fun cancelInternal(notificationManager: NotificationManager) {
        runCatching { notificationManager.cancel(UPDATE_NOTIFICATION_ID) }
            .onFailure { AppLog.w(TAG, "取消更新通知失败", it) }
    }

    private fun ensureNotificationChannel(notificationManager: NotificationManager) {
        val localizedContext = appContext.withAppLocale()
        val channelName = localizedContext.getString(R.string.update_notification_channel_name)
        val channelDescription = localizedContext.getString(
            R.string.update_notification_channel_description,
        )
        val existing = notificationManager.getNotificationChannel(UPDATE_NOTIFICATION_CHANNEL_ID)
        if (existing != null &&
            existing.name == channelName &&
            existing.description == channelDescription
        ) {
            return
        }
        val channel = NotificationChannel(
            UPDATE_NOTIFICATION_CHANNEL_ID,
            channelName,
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = channelDescription
            setShowBadge(false)
            setSound(null, null)
            enableVibration(false)
        }
        notificationManager.createNotificationChannel(channel)
    }

    private fun buildNotification(spec: UpdateNotificationSpec): Notification {
        val localizedContext = appContext.withAppLocale()
        val title = when (spec.kind) {
            UpdateNotificationKind.DOWNLOADING ->
                localizedContext.getString(R.string.update_notification_downloading_title, spec.versionName)
            UpdateNotificationKind.WAITING_FOR_WIFI ->
                localizedContext.getString(R.string.update_notification_waiting_wifi_title, spec.versionName)
            UpdateNotificationKind.READY ->
                localizedContext.getString(R.string.update_notification_ready_title, spec.versionName)
            UpdateNotificationKind.FAILED ->
                localizedContext.getString(R.string.update_notification_failed_title, spec.versionName)
        }
        val text = when (spec.kind) {
            UpdateNotificationKind.DOWNLOADING -> spec.progressPercent?.let { percent ->
                localizedContext.getString(R.string.update_notification_downloading_progress, percent)
            } ?: localizedContext.getString(R.string.update_notification_downloading_indeterminate)
            UpdateNotificationKind.WAITING_FOR_WIFI ->
                localizedContext.getString(R.string.update_notification_waiting_wifi_text)
            UpdateNotificationKind.READY -> if (spec.needsInstallPermission) {
                localizedContext.getString(R.string.update_notification_ready_permission_text)
            } else {
                localizedContext.getString(R.string.update_notification_ready_text)
            }
            UpdateNotificationKind.FAILED ->
                localizedContext.getString(R.string.update_notification_failed_text)
        }
        val builder = NotificationCompat.Builder(localizedContext, UPDATE_NOTIFICATION_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_oneframe)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(contentIntent())
            .setOngoing(spec.ongoing)
            .setAutoCancel(!spec.ongoing)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setCategory(
                if (spec.kind == UpdateNotificationKind.READY ||
                    spec.kind == UpdateNotificationKind.FAILED
                ) {
                    NotificationCompat.CATEGORY_STATUS
                } else {
                    NotificationCompat.CATEGORY_PROGRESS
                },
            )
            .setPriority(
                if (spec.ongoing) NotificationCompat.PRIORITY_LOW else NotificationCompat.PRIORITY_DEFAULT,
            )
        if (spec.kind == UpdateNotificationKind.DOWNLOADING) {
            if (spec.indeterminate) {
                builder.setProgress(0, 0, true)
            } else {
                builder.setProgress(100, spec.progressPercent ?: 0, false)
            }
        } else {
            builder.setProgress(0, 0, false)
        }
        when (spec.action) {
            UpdateNotificationAction.CANCEL_DOWNLOAD -> builder.addAction(
                0,
                localizedContext.getString(R.string.update_notification_cancel_download),
                actionIntent(REQUEST_CANCEL, UPDATE_ACTION_CANCEL_DOWNLOAD, spec.versionName),
            )
            UpdateNotificationAction.INSTALL -> builder.addAction(
                0,
                localizedContext.getString(
                    if (spec.needsInstallPermission) {
                        R.string.update_notification_open_install_permission
                    } else {
                        R.string.update_notification_install
                    },
                ),
                installReadyIntent(),
            )
            UpdateNotificationAction.RETRY_DOWNLOAD -> {
                builder.addAction(
                    0,
                    localizedContext.getString(R.string.update_notification_retry_download),
                    actionIntent(REQUEST_RETRY, UPDATE_ACTION_RETRY_DOWNLOAD),
                )
                builder.addAction(
                    0,
                    localizedContext.getString(R.string.update_notification_dismiss),
                    actionIntent(REQUEST_DISMISS, UPDATE_ACTION_DISMISS),
                )
            }
        }
        return builder.build()
    }

    private fun contentIntent(): PendingIntent = PendingIntent.getActivity(
        appContext,
        REQUEST_OPEN,
        Intent(appContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        },
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    /**
     * 安装动作直开 MainActivity 并携带一次性动作，由宿主前台调用 UpdateManager.startInstall，
     * 避开 Android 12+ 通知蹦床对广播接收器异步 startActivity 的限制。
     */
    private fun installReadyIntent(): PendingIntent = PendingIntent.getActivity(
        appContext,
        REQUEST_INSTALL,
        Intent(appContext, MainActivity::class.java).apply {
            action = ACTION_INSTALL_READY_UPDATE
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        },
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    private fun actionIntent(
        requestCode: Int,
        action: String,
        versionName: String? = null,
    ): PendingIntent = PendingIntent.getBroadcast(
        appContext,
        requestCode,
        Intent(appContext, UpdateNotificationActionReceiver::class.java).setAction(action).apply {
            if (versionName != null) putExtra(UPDATE_ACTION_EXTRA_VERSION, versionName)
        },
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    companion object {
        private const val TAG = "UpdateNotification"
        private const val REQUEST_OPEN = 20
        private const val REQUEST_CANCEL = 21
        private const val REQUEST_INSTALL = 22
        private const val REQUEST_RETRY = 23
        private const val REQUEST_DISMISS = 24
    }
}

private val updateNotificationActionScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
private val UPDATE_NOTIFICATION_ACTIONS = setOf(
    UPDATE_ACTION_CANCEL_DOWNLOAD,
    UPDATE_ACTION_RETRY_DOWNLOAD,
    UPDATE_ACTION_DISMISS,
)

/** 更新通知动作接收器：清单导出关闭，仅接收本应用通知 PendingIntent 的取消下载、重试下载与关闭广播。 */
class UpdateNotificationActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action !in UPDATE_NOTIFICATION_ACTIONS) return
        val cancelledVersion = intent?.getStringExtra(UPDATE_ACTION_EXTRA_VERSION)
        val appContext = context.applicationContext
        val pendingResult = goAsync()
        updateNotificationActionScope.launch {
            try {
                when (action) {
                    UPDATE_ACTION_CANCEL_DOWNLOAD -> {
                        UpdateManager.getInstance(appContext)
                            .cancelWaitingDownloadFromNotification(cancelledVersion)
                        UpdateScheduler.cancelDownload(appContext)
                        cancelUpdateNotification(appContext)
                    }
                    UPDATE_ACTION_RETRY_DOWNLOAD -> UpdateManager.getInstance(appContext).retryDownload()
                    UPDATE_ACTION_DISMISS -> UpdateManager.getInstance(appContext).dismissDownloadFailureNotification()
                }
            } catch (error: Exception) {
                AppLog.w("UpdateNotification", "处理更新通知动作失败 action=$action", error)
            } finally {
                pendingResult.finish()
            }
        }
    }
}

/** 取消当前进程任何实例发出的更新通知（供通知取消动作在冷启动场景直接清理）。 */
internal fun cancelUpdateNotification(context: Context) {
    val notificationManager = context.applicationContext
        .getSystemService(NotificationManager::class.java) ?: return
    runCatching { notificationManager.cancel(UPDATE_NOTIFICATION_ID) }
        .onFailure { AppLog.w("UpdateNotification", "取消更新通知失败", it) }
}
