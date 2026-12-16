/*
[INPUT]: 依赖 Media3 MediaSessionService、MediaSession、DefaultMediaNotificationProvider；依赖 PendingIntent、Intent、Context；依赖同包 PlaybackEngine、OneFrameApplication、MainActivity 与资源 ic_notification_oneframe
[OUTPUT]: 导出 PlaybackService（MediaSessionService 子类：持有指向应用级 ExoPlayer 的 MediaSession，系统自动创建媒体通知、锁屏与系统媒体中心控制，小图标为 ic_notification_oneframe，点通知打开 MainActivity；companion 提供 sync(context, title) 与 stop(context)）
[POS]: playback 层的系统媒体会话与通知宿主。PlayerScreen 进入播放页时调用 sync 启动服务，播放时由 MediaSessionService 自动进入前台并发布媒体通知；离开播放页时 stop 停止服务，只释放 MediaSession 不释放应用级共享 ExoPlayer。播放内核仍由 PlaybackEngine 持有并设置本地唤醒模式与拔耳机暂停。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.playback

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.liyifan.oneframe.MainActivity
import com.liyifan.oneframe.OneFrameApplication
import com.liyifan.oneframe.R

@androidx.annotation.OptIn(UnstableApi::class)
class PlaybackService : MediaSessionService() {
    private val engine: PlaybackEngine
        get() = (application as OneFrameApplication).container.playbackEngine

    private var mediaSession: MediaSession? = null

    override fun onCreate() {
        super.onCreate()
        val sessionActivity = PendingIntent.getActivity(
            this,
            REQUEST_OPEN,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        mediaSession = MediaSession.Builder(this, engine.player)
            .setId(SESSION_ID)
            .setSessionActivity(sessionActivity)
            .build()
        val notificationProvider = DefaultMediaNotificationProvider.Builder(this).build()
        notificationProvider.setSmallIcon(R.drawable.ic_notification_oneframe)
        setMediaNotificationProvider(notificationProvider)
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? =
        mediaSession

    override fun onDestroy() {
        // ExoPlayer 由 AppContainer 单例持有并跨会话复用，仅释放 MediaSession。
        mediaSession?.release()
        mediaSession = null
        super.onDestroy()
    }

    companion object {
        private const val SESSION_ID = "oneframe-playback"
        private const val REQUEST_OPEN = 1

        fun sync(context: Context, title: String) {
            val intent = Intent(context, PlaybackService::class.java)
                .putExtra(EXTRA_TITLE, title)
            // 用 startService 而非 startForegroundService：进入播放页时播放器可能尚无媒体项，
            // MediaSessionService 会在真正播放时自行进入前台，避免 5 秒前台超时崩溃。
            runCatching { context.startService(intent) }
        }

        fun stop(context: Context) {
            runCatching { context.stopService(Intent(context, PlaybackService::class.java)) }
        }

        private const val EXTRA_TITLE = "extra_title"
    }
}
