/*
[INPUT]: 依赖 android.app.Service、NotificationManager、NotificationCompat、PendingIntent、PowerManager、Media3 Player；依赖 androidx.core.content.ContextCompat；依赖同包 LocalPlaybackEngine 所需的 PlaybackEngine 与 OneFrameApplication
[OUTPUT]: 导出 PlaybackService（前台播放服务：媒体通知使用单色小图标 ic_notification_oneframe、播放/暂停/停止操作、ACTION_AUDIO_BECOMING_NOISY 拔耳机自动暂停、PARTIAL_WAKE_LOCK 保证息屏播放；前台启动与 startForeground 失败均降级不崩溃）
[POS]: playback 层的后台播放保障。PlayerScreen 在进入播放页时同步标题并启动它；服务持有唤醒锁并监听播放器状态与音频输出设备变化，暂停/停止时保留当前进度供续播，离开播放页时由 UI 停止服务。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.playback

import android.app.Notification
import android.content.BroadcastReceiver
import android.content.IntentFilter
import android.media.AudioManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.Manifest
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import com.liyifan.oneframe.OneFrameApplication
import com.liyifan.oneframe.MainActivity
import com.liyifan.oneframe.R

@androidx.annotation.OptIn(UnstableApi::class)
class PlaybackService : Service() {
    private val engine: PlaybackEngine
        get() = (application as OneFrameApplication).container.playbackEngine

    private var wakeLock: PowerManager.WakeLock? = null
    private var currentTitle: String = ""
    private var isForegroundStarted: Boolean = false
    private val noisyAudioReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == AudioManager.ACTION_AUDIO_BECOMING_NOISY) {
                handleBecomingNoisy()
            }
        }
    }

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            updateNotification()
            updateWakeLock()
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            updateNotification()
            updateWakeLock()
        }
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        engine.player.addListener(playerListener)
        registerReceiver(
            noisyAudioReceiver,
            IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY),
        )
        updateWakeLock()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_SYNC -> {
                currentTitle = intent.getStringExtra(EXTRA_TITLE) ?: currentTitle
                startForegroundWithNotification()
            }

            ACTION_TOGGLE -> {
                val player = engine.player
                if (player.playWhenReady) player.pause() else player.play()
            }

            ACTION_STOP -> {
                engine.player.pause()
                stopForegroundCompat()
                stopSelf()
            }
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        runCatching { unregisterReceiver(noisyAudioReceiver) }
        engine.player.removeListener(playerListener)
        wakeLock?.let { lock ->
            if (lock.isHeld) lock.release()
        }
        wakeLock = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun handleBecomingNoisy() {
        val player = engine.player
        if (player.playWhenReady) {
            player.pause()
            updateNotification()
            updateWakeLock()
        }
    }

    private fun updateWakeLock() {
        val shouldHold = engine.player.playWhenReady
        if (shouldHold) {
            if (wakeLock == null) {
                val powerManager = getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return
                wakeLock = powerManager
                    .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "oneframe-player:playback")
                    .apply { setReferenceCounted(false) }
            }
            val lock = wakeLock
            if (lock != null && !lock.isHeld) lock.acquire()
        } else {
            val lock = wakeLock
            if (lock != null && lock.isHeld) lock.release()
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "播放控制",
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = "一格播放器的播放状态与快捷控制"
            setShowBadge(false)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }
        manager.createNotificationChannel(channel)
    }

    private fun startForegroundWithNotification() {
        val notification = buildNotification()
        val started = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK,
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
        }.isSuccess
        isForegroundStarted = started
        if (!started) stopSelf()
    }

    private fun stopForegroundCompat() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } else {
            @Suppress("DEPRECATION")
            stopForeground(true)
        }
        isForegroundStarted = false
    }

    private fun updateNotification() {
        if (!isForegroundStarted) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        runCatching {
            NotificationManagerCompat.from(this).notify(NOTIFICATION_ID, buildNotification())
        }
    }

    private fun buildNotification(): Notification {
        val player = engine.player
        val isPlaying = player.playWhenReady
        val toggleIntent = PendingIntent.getService(
            this,
            REQUEST_TOGGLE,
            Intent(this, PlaybackService::class.java).setAction(ACTION_TOGGLE),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val stopIntent = PendingIntent.getService(
            this,
            REQUEST_STOP,
            Intent(this, PlaybackService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val contentIntent = PendingIntent.getActivity(
            this,
            REQUEST_OPEN,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_oneframe)
            .setContentTitle(currentTitle.ifBlank { "一格" })
            .setContentText(if (isPlaying) "正在播放" else "已暂停")
            .setContentIntent(contentIntent)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setCategory(NotificationCompat.CATEGORY_TRANSPORT)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .addAction(
                if (isPlaying) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play,
                if (isPlaying) "暂停" else "播放",
                toggleIntent,
            )
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "停止", stopIntent)
            .build()
    }

    companion object {
        private const val CHANNEL_ID = "playback_control"
        private const val NOTIFICATION_ID = 1001
        private const val ACTION_SYNC = "com.liyifan.oneframe.action.SYNC"
        private const val ACTION_TOGGLE = "com.liyifan.oneframe.action.TOGGLE"
        private const val ACTION_STOP = "com.liyifan.oneframe.action.STOP"
        private const val EXTRA_TITLE = "extra_title"
        private const val REQUEST_TOGGLE = 1
        private const val REQUEST_STOP = 2
        private const val REQUEST_OPEN = 3

        fun sync(context: Context, title: String) {
            val intent = Intent(context, PlaybackService::class.java)
                .setAction(ACTION_SYNC)
                .putExtra(EXTRA_TITLE, title)
            runCatching { ContextCompat.startForegroundService(context, intent) }
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, PlaybackService::class.java))
        }
    }
}
