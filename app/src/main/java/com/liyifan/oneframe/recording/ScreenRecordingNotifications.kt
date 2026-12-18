/*
[INPUT]: 依赖 android.Manifest、android.app（Notification、NotificationChannel、NotificationManager、PendingIntent、Service）、android.content（Context、Intent）、android.content.pm（PackageManager、ServiceInfo）、android.os.Build、androidx.core.app（NotificationCompat、ServiceCompat）、androidx.core.content.ContextCompat、MainActivity、util.AppLog、util.withAppLocale、R.string.player_recording_* / player_pause / player_play 与 R.drawable.ic_notification_oneframe；依赖同包 ScreenRecordingPolicy 与 ScreenRecordingForegroundMode
[OUTPUT]: 导出 internal class ScreenRecordingNotifications（startForeground 按前台服务类型启动通知并显示录制计时、update 刷新当前通知与计时基准；通知含暂停/继续与停止 Action，暂停时隐藏计时）与 areRecordingNotificationsVisible（判断系统是否会展示录屏前台通知：运行时通知权限、通知总开关与录屏渠道重要性）与 ensureRecordingNotificationChannel(context)（按当前应用语言创建或同名更新录屏通知渠道）
[POS]: recording 包的录屏通知构建器。ScreenRecordingService 持有它发送不可取消低优先级前台通知（含暂停/继续与「停止录制」Action、音频录制提示文案、基于 setUsesChronometer 的已录时长计时与通知渠道）；通知标题/正文/Action 文案与渠道名称均经 withAppLocale 按当前应用语言读取，渠道同名创建更新本地化名称，并在开始录制、暂停/继续或音频降级为仅视频后刷新通知，刷新失败记录 AppLog；不持有服务生命周期。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.recording

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.liyifan.oneframe.MainActivity
import com.liyifan.oneframe.R
import com.liyifan.oneframe.util.AppLog
import com.liyifan.oneframe.util.withAppLocale

private const val TAG = "ScreenRecordingNotifications"

/** 按当前应用语言创建或同名更新录屏通知渠道（保留既有用户渠道设置，仅刷新名称）。 */
internal fun ensureRecordingNotificationChannel(context: Context) {
    val notificationManager = context.getSystemService(NotificationManager::class.java) ?: return
    val localizedContext = context.withAppLocale()
    val channelName = localizedContext.getString(R.string.player_recording_channel_name)
    val existing = notificationManager.getNotificationChannel(
        ScreenRecordingPolicy.NOTIFICATION_CHANNEL_ID,
    )
    if (existing != null && existing.name == channelName) return
    val channel = NotificationChannel(
        ScreenRecordingPolicy.NOTIFICATION_CHANNEL_ID,
        channelName,
        NotificationManager.IMPORTANCE_LOW,
    ).apply {
        setShowBadge(false)
        setSound(null, null)
    }
    runCatching { notificationManager.createNotificationChannel(channel) }
        .onFailure { AppLog.w(TAG, "创建录屏通知渠道失败", it) }
}

/**
 * 录屏通知是否对用户可见：Android 13+ 需 POST_NOTIFICATIONS 权限，
 * 通知总开关需开启，已创建的录屏渠道不得被关闭（IMPORTANCE_NONE）。
 */
fun areRecordingNotificationsVisible(context: Context): Boolean {
    val notificationManager = context.getSystemService(NotificationManager::class.java) ?: return false
    if (!notificationManager.areNotificationsEnabled()) return false
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
        PackageManager.PERMISSION_GRANTED
    ) {
        return false
    }
    val channel = notificationManager.getNotificationChannel(
        ScreenRecordingPolicy.NOTIFICATION_CHANNEL_ID,
    )
    return channel == null || channel.importance != NotificationManager.IMPORTANCE_NONE
}

internal class ScreenRecordingNotifications(private val service: Service) {
    private val context: Context
        get() = service

    fun startForeground(
        recordAudio: Boolean,
        startedAtWallMs: Long = System.currentTimeMillis(),
        paused: Boolean = false,
    ) {
        val mode = ScreenRecordingPolicy.foregroundMode(recordAudio, Build.VERSION.SDK_INT)
        ServiceCompat.startForeground(
            service,
            ScreenRecordingPolicy.NOTIFICATION_ID,
            buildNotification(recordAudio, startedAtWallMs, paused),
            foregroundServiceTypeFor(mode),
        )
    }

    fun update(
        recordAudio: Boolean,
        startedAtWallMs: Long = System.currentTimeMillis(),
        paused: Boolean = false,
    ) {
        val notificationManager = context.getSystemService(NotificationManager::class.java) ?: return
        runCatching {
            notificationManager.notify(
                ScreenRecordingPolicy.NOTIFICATION_ID,
                buildNotification(recordAudio, startedAtWallMs, paused),
            )
        }.onFailure { AppLog.w(TAG, "刷新录屏通知失败 recordAudio=$recordAudio paused=$paused", it) }
    }

    private fun foregroundServiceTypeFor(mode: ScreenRecordingForegroundMode): Int = when (mode) {
        ScreenRecordingForegroundMode.NONE -> 0
        ScreenRecordingForegroundMode.MEDIA_PROJECTION ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
            } else {
                0
            }
        ScreenRecordingForegroundMode.MEDIA_PROJECTION_AND_MICROPHONE ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION or
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
            } else {
                0
            }
    }

    private fun buildNotification(
        recordAudio: Boolean,
        startedAtWallMs: Long,
        paused: Boolean,
    ): Notification {
        val localizedContext = context.withAppLocale()
        ensureRecordingNotificationChannel(localizedContext)
        val contentIntent = PendingIntent.getActivity(
            context,
            REQUEST_OPEN,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val stopIntent = serviceActionIntent(
            requestCode = REQUEST_STOP,
            action = ScreenRecordingService.ACTION_STOP,
        )
        val pauseResume = if (paused) {
            R.string.player_play to ScreenRecordingService.ACTION_RESUME
        } else {
            R.string.player_pause to ScreenRecordingService.ACTION_PAUSE
        }
        val pauseResumeIntent = serviceActionIntent(
            requestCode = if (paused) REQUEST_RESUME else REQUEST_PAUSE,
            action = pauseResume.second,
        )
        val contentText = if (recordAudio) {
            localizedContext.getString(R.string.player_recording_notification_text_with_audio)
        } else {
            localizedContext.getString(R.string.player_recording_notification_text)
        }
        val showTimer = !paused && startedAtWallMs > 0L
        return NotificationCompat.Builder(
            localizedContext,
            ScreenRecordingPolicy.NOTIFICATION_CHANNEL_ID,
        )
            .setSmallIcon(R.drawable.ic_notification_oneframe)
            .setContentTitle(
                localizedContext.getString(R.string.player_recording_notification_title),
            )
            .setContentText(contentText)
            .setContentIntent(contentIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setWhen(startedAtWallMs)
            .setShowWhen(showTimer)
            .setUsesChronometer(showTimer)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .addAction(
                0,
                localizedContext.getString(pauseResume.first),
                pauseResumeIntent,
            )
            .addAction(
                0,
                localizedContext.getString(R.string.player_recording_notification_stop),
                stopIntent,
            )
            .build()
    }

    private fun serviceActionIntent(requestCode: Int, action: String): PendingIntent =
        PendingIntent.getService(
            context,
            requestCode,
            Intent(context, ScreenRecordingService::class.java).apply {
                this.action = action
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    private companion object {
        private const val REQUEST_OPEN: Int = 3
        private const val REQUEST_STOP: Int = 4
        private const val REQUEST_PAUSE: Int = 5
        private const val REQUEST_RESUME: Int = 6
    }
}
