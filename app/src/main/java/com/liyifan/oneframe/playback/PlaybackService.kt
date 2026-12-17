/*
[INPUT]: 依赖 Media3 MediaSessionService、MediaSession、DefaultMediaNotificationProvider；依赖 PendingIntent、Intent、Context、Log、ContextCompat；依赖同包 PlaybackEngine、OneFrameApplication、MainActivity 与资源 ic_notification_oneframe
[OUTPUT]: 导出 PlaybackService（MediaSessionService 子类：持有指向应用级 ExoPlayer 的 MediaSession，onCreate 经 addSession 挂入服务并设置媒体通知提供者，系统自动创建媒体通知、锁屏与系统媒体中心控制，小图标为 ic_notification_oneframe，点通知打开 MainActivity；companion 提供 isRunning、sync(context, title) 前台同步启动、ensureRunning(context) 尽力以 startForegroundService 启动、stop(context)）
[POS]: playback 层的系统媒体会话与通知宿主。PlayerScreen 进入播放页时调用 sync 启动服务，播放时由 MediaSessionService 自动进入前台并发布媒体通知；桌面小组件切到后台给播放命令时调用 ensureRunning 以 startForegroundService 尝试拉起服务，失败返回 false 由调用方转交前台界面；离开播放页时 stop 停止服务，只释放 MediaSession 不释放应用级共享 ExoPlayer。启动与停止异常记录日志并降级，不静默吞错也不崩溃。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.playback

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.content.ContextCompat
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
        running = true
        val sessionActivity = PendingIntent.getActivity(
            this,
            REQUEST_OPEN,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notificationProvider = DefaultMediaNotificationProvider.Builder(this).build()
        notificationProvider.setSmallIcon(R.drawable.ic_notification_oneframe)
        setMediaNotificationProvider(notificationProvider)
        val session = MediaSession.Builder(this, engine.player)
            .setId(SESSION_ID)
            .setSessionActivity(sessionActivity)
            .build()
        mediaSession = session
        addSession(session)
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? =
        mediaSession

    override fun onDestroy() {
        running = false
        val session = mediaSession
        mediaSession = null
        if (session != null) {
            try {
                removeSession(session)
            } catch (error: RuntimeException) {
                Log.w(TAG, "从 PlaybackService 移除媒体会话失败", error)
            }
            session.release()
        }
        super.onDestroy()
    }

    companion object {
        private const val TAG = "PlaybackService"
        private const val SESSION_ID = "oneframe-playback"
        private const val REQUEST_OPEN = 1

        @Volatile
        private var running: Boolean = false

        fun isRunning(): Boolean = running

        /**
         * 供前台播放页同步启动服务：应用处于前台时允许 startService；
         * 服务已运行直接返回 true；失败记录日志并返回 false。
         * title 参数保留以兼容既有调用，标题由 MediaItem.MediaMetadata 承载。
         */
        @Suppress("UNUSED_PARAMETER")
        fun sync(context: Context, title: String): Boolean {
            if (running) return true
            val intent = Intent(context, PlaybackService::class.java)
            return try {
                context.startService(intent)
                true
            } catch (error: IllegalStateException) {
                Log.w(TAG, "无法启动 PlaybackService（应用可能处于后台）", error)
                false
            } catch (error: SecurityException) {
                Log.w(TAG, "无权限启动 PlaybackService", error)
                false
            }
        }

        /**
         * 供桌面小组件与快速设置磁贴尝试拉起服务：已运行直接成功；
         * 否则使用 startForegroundService 以满足 Android O+ 后台启动约束，
         * 被系统拒绝（如 Android 12+ 后台前台服务限制）时记录日志并返回 false。
         */
        fun ensureRunning(context: Context): Boolean {
            if (running) return true
            val intent = Intent(context, PlaybackService::class.java)
            return try {
                ContextCompat.startForegroundService(context, intent)
                true
            } catch (error: IllegalStateException) {
                Log.w(TAG, "无法在后台启动 PlaybackService", error)
                false
            } catch (error: SecurityException) {
                Log.w(TAG, "无权限启动 PlaybackService", error)
                false
            }
        }

        fun stop(context: Context) {
            try {
                context.stopService(Intent(context, PlaybackService::class.java))
            } catch (error: RuntimeException) {
                Log.w(TAG, "停止 PlaybackService 失败", error)
            }
        }
    }
}
