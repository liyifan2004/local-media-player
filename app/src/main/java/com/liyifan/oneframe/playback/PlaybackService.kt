/*
[INPUT]: 依赖 android.os.SystemClock、Media3 MediaSessionService、MediaSession、DefaultMediaNotificationProvider；依赖 PendingIntent、Intent、Context、util.AppLog、ContextCompat；依赖 OneFrameApplication、MainActivity、domain.IncognitoPolicy、domain.PlaybackResumePolicy、同包 PlaybackEngine 与资源 ic_notification_oneframe；依赖 kotlinx.coroutines（CoroutineScope、Dispatchers.Main.immediate、SupervisorJob、Job、delay、isActive、cancel、launch）
[OUTPUT]: 导出 PlaybackService（MediaSessionService 子类：持有指向应用级 ExoPlayer 的 MediaSession，onCreate 经 addSession 挂入服务并设置媒体通知提供者，并启动服务端兜底进度观察协程；系统自动创建媒体通知、锁屏与系统媒体中心控制，小图标为 ic_notification_oneframe，点通知打开 MainActivity；companion 提供 isRunning、sync(context, title) 前台同步启动、ensureRunning(context) 尽力以 startForegroundService 启动、stop(context)）与 internal 纯规则 shouldServicePersistProgress(mediaId, durationMs, isScreenProgressObserverActive, isIncognito)
[POS]: playback 层的系统媒体会话与通知宿主。PlayerScreen 进入播放页时调用 sync 启动服务，播放时由 MediaSessionService 自动进入前台并发布媒体通知；桌面小组件切到后台给播放命令时调用 ensureRunning 以 startForegroundService 尝试拉起服务，失败返回 false 由调用方转交前台界面。服务内兜底进度观察仅在无前台播放页观察者、正 mediaId、时长已知且非无痕时，按 PlaybackResumePolicy 5 秒节流与暂停/媒体切换时写入 repository.saveProgressInBackground，onDestroy 取消协程并落盘一次；离开播放页时 stop 停止服务，只释放 MediaSession 不释放应用级共享 ExoPlayer。启动与停止异常记录日志并降级，不静默吞错也不崩溃。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.playback

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import androidx.core.content.ContextCompat
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.liyifan.oneframe.MainActivity
import com.liyifan.oneframe.OneFrameApplication
import com.liyifan.oneframe.R
import com.liyifan.oneframe.domain.IncognitoPolicy
import com.liyifan.oneframe.domain.PlaybackResumePolicy
import com.liyifan.oneframe.util.AppLog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

@androidx.annotation.OptIn(UnstableApi::class)
class PlaybackService : MediaSessionService() {
    private val engine: PlaybackEngine
        get() = (application as OneFrameApplication).container.playbackEngine

    private var mediaSession: MediaSession? = null
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var progressObserverJob: Job? = null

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
        startProgressObserver()
    }

    /**
     * 服务端兜底进度观察：无前台播放页观察者时（桌面挂件起播或播放页已跳到设置/目录），
     * 为正 mediaId 媒体按 5 秒节流落盘，并在播放转暂停时补写一次；播放页在前台时由播放页负责，
     * 避免同一媒体重复写入。协程随服务销毁取消，不持有界面引用。
     */
    private fun startProgressObserver() {
        progressObserverJob?.cancel()
        progressObserverJob = serviceScope.launch {
            var lastSavedAtElapsedMs = 0L
            var wasPlaying = false
            var lastObservedMediaId: Long? = null
            while (isActive) {
                try {
                    val container = (application as? OneFrameApplication)?.container
                    if (container != null) {
                        val engine = container.playbackEngine
                        val player = engine.player
                        val nowElapsedMs = SystemClock.elapsedRealtime()
                        val mediaId = player.currentMediaItem?.mediaId?.toLongOrNull()?.takeIf { it > 0L }
                        val durationMs = player.duration
                        val isPlaying = player.isPlaying
                        if (mediaId != lastObservedMediaId) {
                            lastSavedAtElapsedMs = 0L
                            lastObservedMediaId = mediaId
                        }
                        val incognito = container.settingsRepository.settings.value.incognitoPlayback
                        val canPersist = shouldServicePersistProgress(
                            mediaId = mediaId,
                            durationMs = durationMs,
                            isScreenProgressObserverActive = engine.isScreenProgressObserverActive(),
                            isIncognito = incognito,
                        )
                        if (canPersist && mediaId != null) {
                            val pausedAfterPlaying = wasPlaying && !isPlaying
                            if (PlaybackResumePolicy.shouldPersist(nowElapsedMs, lastSavedAtElapsedMs, isPlaying) ||
                                pausedAfterPlaying
                            ) {
                                val persistable = PlaybackResumePolicy.persistablePositionMs(
                                    positionMs = player.currentPosition,
                                    durationMs = durationMs,
                                )
                                container.repository.saveProgressInBackground(mediaId, persistable)
                                lastSavedAtElapsedMs = nowElapsedMs
                            }
                        }
                        wasPlaying = isPlaying
                    }
                } catch (error: RuntimeException) {
                    AppLog.w(TAG, "PlaybackService 读取播放进度失败", error)
                }
                delay(PROGRESS_POLL_INTERVAL_MS)
            }
        }
    }

    /** 服务销毁前补写一次当前进度；失败仅记录日志不阻塞销毁流程。 */
    private fun persistProgressBeforeDestroy() {
        try {
            val container = (application as? OneFrameApplication)?.container ?: return
            val engine = container.playbackEngine
            val player = engine.player
            val mediaId = player.currentMediaItem?.mediaId?.toLongOrNull()?.takeIf { it > 0L } ?: return
            val durationMs = player.duration
            val incognito = container.settingsRepository.settings.value.incognitoPlayback
            if (!shouldServicePersistProgress(
                    mediaId = mediaId,
                    durationMs = durationMs,
                    isScreenProgressObserverActive = engine.isScreenProgressObserverActive(),
                    isIncognito = incognito,
                )
            ) {
                return
            }
            val persistable = PlaybackResumePolicy.persistablePositionMs(
                positionMs = player.currentPosition,
                durationMs = durationMs,
            )
            container.repository.saveProgressInBackground(mediaId, persistable)
        } catch (error: RuntimeException) {
            AppLog.w(TAG, "PlaybackService 销毁前写入进度失败", error)
        }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? =
        mediaSession

    override fun onDestroy() {
        running = false
        progressObserverJob?.cancel()
        progressObserverJob = null
        persistProgressBeforeDestroy()
        serviceScope.cancel()
        val session = mediaSession
        mediaSession = null
        if (session != null) {
            try {
                removeSession(session)
            } catch (error: RuntimeException) {
                AppLog.w(TAG, "从 PlaybackService 移除媒体会话失败", error)
            }
            session.release()
        }
        super.onDestroy()
    }

    companion object {
        private const val TAG = "PlaybackService"
        private const val SESSION_ID = "oneframe-playback"
        private const val REQUEST_OPEN = 1
        private const val PROGRESS_POLL_INTERVAL_MS = 500L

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
                AppLog.w(TAG, "无法启动 PlaybackService（应用可能处于后台）", error)
                false
            } catch (error: SecurityException) {
                AppLog.w(TAG, "无权限启动 PlaybackService", error)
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
                AppLog.w(TAG, "无法在后台启动 PlaybackService", error)
                false
            } catch (error: SecurityException) {
                AppLog.w(TAG, "无权限启动 PlaybackService", error)
                false
            }
        }

        fun stop(context: Context) {
            try {
                context.stopService(Intent(context, PlaybackService::class.java))
            } catch (error: RuntimeException) {
                AppLog.w(TAG, "停止 PlaybackService 失败", error)
            }
        }
    }
}

/**
 * 服务端兜底进度落盘准入规则：仅正 mediaId（内部媒体）、时长已知（>0）、
 * 无前台播放页进度观察者且非无痕播放时允许写入。
 */
internal fun shouldServicePersistProgress(
    mediaId: Long?,
    durationMs: Long,
    isScreenProgressObserverActive: Boolean,
    isIncognito: Boolean,
): Boolean {
    if (mediaId == null || mediaId <= 0L) return false
    if (durationMs <= 0L) return false
    if (isScreenProgressObserverActive) return false
    return IncognitoPolicy.shouldPersistProgress(isIncognito)
}
