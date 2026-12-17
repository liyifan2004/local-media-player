/*
[INPUT]: 依赖 android.os.SystemClock、android.net.Uri、android.view.KeyEvent、android.content.Intent、android.content.Context、Media3 MediaSessionService、MediaSession、SessionResult、DefaultMediaNotificationProvider、Player；依赖 PendingIntent、util.AppLog、ContextCompat、java.util.UUID；依赖 OneFrameApplication、MainActivity、domain.IncognitoPolicy、domain.PlaybackResumePolicy、domain.PlayerLaunchRoutePolicy、同包 PlaybackEngine/PlaybackQueueCommands/QueueAwarePlaybackPlayer/PlaybackSessionLifecycle 与资源 ic_notification_oneframe；依赖 kotlinx.coroutines（CoroutineScope、Dispatchers.Main.immediate、SupervisorJob、Job、delay、isActive、cancel、launch）
[OUTPUT]: 导出 PlaybackService（MediaSessionService 子类：持有包装 QueueAwarePlaybackPlayer 的 MediaSession，onConnect 仅接受可信系统/本应用控制者并拒绝未知第三方并按 PlaybackQueueCommands 可执行性动态暴露上一首/下一首可用命令，监听 PlaybackQueueCommands 可用性变化对已连接控制者经 setAvailableCommands 刷新命令，上一首/下一首经 QueueAwarePlaybackPlayer 转发队列桥而不触发 ExoPlayer 默认 seekTo(0)，onPlayerCommandRequest 按队列可切性返回成功或 RESULT_ERROR_NOT_SUPPORTED，onMediaButtonEvent 将媒体上一首/下一首键转发给队列桥并消费事件；sessionActivity 经 PlayerLaunchRoutePolicy.sessionActivityDeepLink 生成：正 mediaId 用 oneframe://player/{id}，外部媒体或空 id 用 oneframe://player/external 回到栈顶播放页，并随媒体切换更新，onCreate 经 addSession 挂入服务并设置媒体通知提供者，注册 Player 监听在暂停与用户 seek 时立即落盘并启动服务端兜底进度观察协程，onStartCommand 先经 isAuthorizedPlaybackServiceCommand 校验每次启动 Intent 携带的进程私有命令令牌与动作白名单（仅应用内命令可执行，避免任意应用发送动作暂停/seek），再处理画中画 RemoteAction 的播放/暂停与 ACTION_ENSURE_RUNNING 启动时（经 PlaybackEngine.ensurePreparedForPlayback 从结束态先回到开头）与 ±10 秒 seek 动作；companion 提供 isRunning、createCommandIntent(context, action)（注入私有命令令牌，供画中画 PendingIntent 与应用内启动统一使用）、sync(context, title)、ensureRunning(context)（以 ACTION_ENSURE_RUNNING 启动并在服务端 3.5 秒看门狗确认进入播放，否则 stopSelf 防前台服务超时）、stop(context) 以及 ACTION_PIP_TOGGLE_PLAYBACK/ACTION_PIP_REWIND/ACTION_PIP_FORWARD、ACTION_ENSURE_RUNNING 与 PIP_SEEK_STEP_MS）与 internal 纯规则 shouldServicePersistProgress(mediaId, durationMs, isScreenProgressObserverActive, isIncognito)、buildQueueAwarePlayerCommands、isAuthorizedPlaybackServiceCommand(action, commandToken, expectedToken)
[POS]: playback 层的系统媒体会话与通知宿主。PlayerScreen 进入播放页时调用 sync 启动服务，播放时由 MediaSessionService 自动进入前台并发布媒体通知；桌面小组件切到后台给播放命令时调用 ensureRunning 以 startForegroundService 尝试拉起服务，失败返回 false 由调用方转交前台界面，启动后未进入播放由服务端看门狗主动 stopSelf 避免前台服务超时；画中画 RemoteAction 经 PendingIntent 触发服务动作直接控制共享 ExoPlayer。清单将 PlaybackService 声明为 exported=false 并附加 signature 权限，第三方应用无法启动或绑定服务；系统媒体通知、锁屏、蓝牙与媒体按键通过 MediaSession 会话令牌由 MediaSessionService 的 MediaSession 回调处理，不依赖服务导出；应用内启动 Intent 统一经 createCommandIntent 附带进程私有令牌，onStartCommand 仅执行令牌匹配且动作在白名单内的命令。MediaSession 仅在 PlaybackQueueCommands 可执行时暴露上一首/下一首命令并经其转发到播放页队列，使锁屏、通知、蓝牙与车机的切集生效；不可切时拒绝命令避免无反应。服务内兜底进度观察仅在无前台播放页观察者、正 mediaId、时长已知且非无痕时，按 PlaybackResumePolicy 5 秒节流与暂停/媒体切换时写入 repository.saveProgressInBackground，播放转暂停与 seek 时经 shouldPersistImmediately 立即写入（不要求无前台播放页观察者），onDestroy 取消协程、落盘一次并经 PlaybackSessionLifecycle 广播会话结束以清理睡眠定时持久化与后台任务，只释放 MediaSession 不释放应用级共享 ExoPlayer。启动与停止异常记录 AppLog 并降级，不静默吞错也不崩溃。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.playback

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.SystemClock
import android.view.KeyEvent
import androidx.core.content.ContextCompat
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionResult
import com.liyifan.oneframe.MainActivity
import com.liyifan.oneframe.OneFrameApplication
import com.liyifan.oneframe.R
import com.liyifan.oneframe.domain.IncognitoPolicy
import com.liyifan.oneframe.domain.PlaybackResumePolicy
import com.liyifan.oneframe.domain.PlayerLaunchRoutePolicy
import com.liyifan.oneframe.util.AppLog
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.UUID

@androidx.annotation.OptIn(UnstableApi::class)
class PlaybackService : MediaSessionService() {
    private val engine: PlaybackEngine
        get() = (application as OneFrameApplication).container.playbackEngine

    private var mediaSession: MediaSession? = null
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var progressObserverJob: Job? = null
    private var foregroundWatchdogJob: Job? = null
    private var lastSeekPersistElapsedMs: Long = 0L
    private val queueCommandsListener: () -> Unit = { refreshQueueCommands() }

    private val sessionCallback = object : MediaSession.Callback {
        override fun onConnect(
            session: MediaSession,
            controller: MediaSession.ControllerInfo,
        ): MediaSession.ConnectionResult {
            val trusted = controller.isTrusted || controller.packageName == packageName
            if (!trusted) return MediaSession.ConnectionResult.reject()
            val availableCommands = buildQueueAwarePlayerCommands(
                baseCommands = session.player.availableCommands,
                canGoNext = PlaybackQueueCommands.canGoNext(),
                canGoPrevious = PlaybackQueueCommands.canGoPrevious(),
            )
            return MediaSession.ConnectionResult.AcceptedResultBuilder(session)
                .setAvailablePlayerCommands(availableCommands)
                .build()
        }

        override fun onPlayerCommandRequest(
            session: MediaSession,
            controller: MediaSession.ControllerInfo,
            playerCommand: Int,
        ): Int = when (playerCommand) {
            Player.COMMAND_SEEK_TO_NEXT,
            Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM,
            Player.COMMAND_SEEK_TO_NEXT_WINDOW -> if (PlaybackQueueCommands.canGoNext()) {
                SessionResult.RESULT_SUCCESS
            } else {
                SessionResult.RESULT_ERROR_NOT_SUPPORTED
            }

            Player.COMMAND_SEEK_TO_PREVIOUS,
            Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM,
            Player.COMMAND_SEEK_TO_PREVIOUS_WINDOW -> if (PlaybackQueueCommands.canGoPrevious()) {
                SessionResult.RESULT_SUCCESS
            } else {
                SessionResult.RESULT_ERROR_NOT_SUPPORTED
            }

            else -> SessionResult.RESULT_SUCCESS
        }

        @Suppress("DEPRECATION")
        override fun onMediaButtonEvent(
            session: MediaSession,
            controller: MediaSession.ControllerInfo,
            mediaButtonIntent: Intent,
        ): Boolean {
            if (mediaButtonIntent.action != Intent.ACTION_MEDIA_BUTTON) return false
            val keyEvent = mediaButtonIntent.getParcelableExtra<KeyEvent>(Intent.EXTRA_KEY_EVENT)
                ?: return false
            if (keyEvent.action != KeyEvent.ACTION_DOWN) return false
            return when (keyEvent.keyCode) {
                KeyEvent.KEYCODE_MEDIA_NEXT -> {
                    PlaybackQueueCommands.goNext()
                    true
                }

                KeyEvent.KEYCODE_MEDIA_PREVIOUS -> {
                    PlaybackQueueCommands.goPrevious()
                    true
                }

                else -> false
            }
        }
    }

    private val playerListener = object : Player.Listener {
        override fun onMediaItemTransition(mediaItem: androidx.media3.common.MediaItem?, reason: Int) {
            updateSessionActivity()
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            if (isPlaying) {
                foregroundWatchdogJob?.cancel()
                foregroundWatchdogJob = null
            } else {
                persistProgressOnPause()
            }
        }

        override fun onPositionDiscontinuity(
            oldPosition: Player.PositionInfo,
            newPosition: Player.PositionInfo,
            reason: Int,
        ) {
            if (reason == Player.DISCONTINUITY_REASON_SEEK) {
                persistProgressAfterSeek(newPosition.positionMs)
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        running = true
        val playbackEngine = engine
        val notificationProvider = DefaultMediaNotificationProvider.Builder(this).build()
        notificationProvider.setSmallIcon(R.drawable.ic_notification_oneframe)
        setMediaNotificationProvider(notificationProvider)
        val session = MediaSession.Builder(this, QueueAwarePlaybackPlayer(playbackEngine.player))
            .setId(SESSION_ID)
            .setSessionActivity(buildSessionActivity(currentMediaId()))
            .setCallback(sessionCallback)
            .build()
        mediaSession = session
        addSession(session)
        playbackEngine.player.addListener(playerListener)
        PlaybackQueueCommands.addListener(queueCommandsListener)
        refreshQueueCommands()
        updateSessionActivity()
        startProgressObserver()
    }

    /** 依据当前队列是否可上一首/下一首动态刷新 MediaSession 对已连接控制者暴露的播放器命令。 */
    private fun refreshQueueCommands() {
        val session = mediaSession ?: return
        val commands = buildQueueAwarePlayerCommands(
            baseCommands = session.player.availableCommands,
            canGoNext = PlaybackQueueCommands.canGoNext(),
            canGoPrevious = PlaybackQueueCommands.canGoPrevious(),
        )
        val sessionCommands = MediaSession.ConnectionResult.DEFAULT_SESSION_COMMANDS
        session.connectedControllers.forEach { controller ->
            runCatching {
                session.setAvailableCommands(controller, sessionCommands, commands)
            }.onFailure { AppLog.w(TAG, "刷新媒体会话队列命令失败", it) }
        }
    }

    /** 当前播放媒体正 id；外部媒体（负值 id）或空媒体返回 null，由会话深链回退到播放页栈顶。 */
    private fun currentMediaId(): Long? =
        (application as? OneFrameApplication)?.container?.playbackEngine?.player
            ?.currentMediaItem?.mediaId?.toLongOrNull()?.takeIf { it > 0L }

    /**
     * 通知/锁屏点击目标：正 id 媒体走 oneframe://player/{id} 深链；
     * 外部媒体（负值 id / 网络媒体）与空 id 走 oneframe://player/external 会话深链回到栈顶播放页。
     */
    private fun buildSessionActivity(mediaId: Long?): PendingIntent {
        val deepLink = PlayerLaunchRoutePolicy.sessionActivityDeepLink(mediaId)
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            action = Intent.ACTION_VIEW
            data = Uri.parse(deepLink)
        }
        return PendingIntent.getActivity(
            this,
            REQUEST_OPEN,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun updateSessionActivity() {
        val session = mediaSession ?: return
        runCatching { session.setSessionActivity(buildSessionActivity(currentMediaId())) }
            .onFailure { AppLog.w(TAG, "更新媒体会话跳转目标失败", it) }
    }

    private fun persistProgressOnPause() {
        try {
            val container = (application as? OneFrameApplication)?.container ?: return
            val player = container.playbackEngine.player
            val mediaId = player.currentMediaItem?.mediaId?.toLongOrNull()?.takeIf { it > 0L }
            val durationMs = player.duration
            val incognito = container.settingsRepository.settings.value.incognitoPlayback
            if (!PlaybackResumePolicy.shouldPersistImmediately(mediaId, durationMs, incognito) ||
                mediaId == null
            ) {
                return
            }
            val persistable = PlaybackResumePolicy.persistablePositionMs(
                positionMs = player.currentPosition,
                durationMs = durationMs,
            )
            container.repository.saveProgressInBackground(mediaId, persistable)
        } catch (error: RuntimeException) {
            AppLog.w(TAG, "播放暂停时写入进度失败", error)
        }
    }

    private fun persistProgressAfterSeek(positionMs: Long) {
        try {
            val nowElapsedMs = SystemClock.elapsedRealtime()
            if (nowElapsedMs - lastSeekPersistElapsedMs < SEEK_PERSIST_THROTTLE_MS) return
            val container = (application as? OneFrameApplication)?.container ?: return
            val player = container.playbackEngine.player
            val mediaId = player.currentMediaItem?.mediaId?.toLongOrNull()?.takeIf { it > 0L }
            val durationMs = player.duration
            val incognito = container.settingsRepository.settings.value.incognitoPlayback
            if (!PlaybackResumePolicy.shouldPersistImmediately(mediaId, durationMs, incognito) ||
                mediaId == null
            ) {
                return
            }
            lastSeekPersistElapsedMs = nowElapsedMs
            val persistable = PlaybackResumePolicy.persistablePositionMs(
                positionMs = positionMs,
                durationMs = durationMs,
            )
            container.repository.saveProgressInBackground(mediaId, persistable)
        } catch (error: RuntimeException) {
            AppLog.w(TAG, "seek 后写入进度失败", error)
        }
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

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action
        val commandToken = intent?.getStringExtra(EXTRA_COMMAND_TOKEN)
        val result = super.onStartCommand(intent, flags, startId)
        if (!isAuthorizedPlaybackServiceCommand(action, commandToken, processCommandToken)) {
            if (intent != null) {
                AppLog.w(TAG, "忽略未授权的 PlaybackService 命令 action=$action")
            }
            return result
        }
        when (action) {
            ACTION_PIP_TOGGLE_PLAYBACK -> togglePlaybackFromPip()
            ACTION_PIP_REWIND -> seekFromPip(-PIP_SEEK_STEP_MS)
            ACTION_PIP_FORWARD -> seekFromPip(PIP_SEEK_STEP_MS)
            ACTION_ENSURE_RUNNING -> {
                armForegroundStartWatchdog()
                // 结束态先回到开头、空闲态重新准备，使挂件/磁贴随后的 play() 可真正起播。
                if (!engine.ensurePreparedForPlayback()) {
                    AppLog.d(TAG, "后台启动时无已加载媒体或无需恢复准备")
                }
            }
        }
        return result
    }

    /**
     * 监视 startForegroundService 拉起后的启动窗口：若调用方准备失败或未真正进入播放，
     * 在系统 5 秒前台服务超时前主动停止服务，避免 RemoteServiceException 崩溃。
     */
    private fun armForegroundStartWatchdog() {
        foregroundWatchdogJob?.cancel()
        foregroundWatchdogJob = serviceScope.launch {
            delay(FOREGROUND_START_GUARD_MS)
            val player = runCatching { engine.player }.getOrNull()
            val stopped = player == null ||
                player.playbackState == Player.STATE_IDLE ||
                player.playbackState == Player.STATE_ENDED ||
                (!player.isPlaying && !player.playWhenReady)
            if (stopped) {
                AppLog.w(TAG, "前台服务启动后未进入播放，主动停止以避免超时")
                stopSelf()
            }
        }
    }

    private fun togglePlaybackFromPip() {
        val player = engine.player
        if (player.isPlaying) {
            player.pause()
        } else if (player.mediaItemCount > 0) {
            val prepared = engine.ensurePreparedForPlayback()
            if (!prepared) {
                AppLog.w(TAG, "画中画恢复播放准备失败")
                return
            }
            player.play()
        }
    }

    private fun seekFromPip(deltaMs: Long) {
        val player = engine.player
        val durationMs = player.duration
        val currentMs = player.currentPosition.coerceAtLeast(0L)
        val targetMs = if (durationMs > 0L) {
            (currentMs + deltaMs).coerceIn(0L, durationMs)
        } else {
            (currentMs + deltaMs).coerceAtLeast(0L)
        }
        runCatching { player.seekTo(targetMs) }
            .onFailure { AppLog.w(TAG, "画中画跳转失败 targetMs=$targetMs", it) }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? =
        mediaSession

    override fun onDestroy() {
        running = false
        PlaybackSessionLifecycle.notifySessionStopped()
        progressObserverJob?.cancel()
        progressObserverJob = null
        foregroundWatchdogJob?.cancel()
        foregroundWatchdogJob = null
        PlaybackQueueCommands.removeListener(queueCommandsListener)
        runCatching {
            (application as? OneFrameApplication)?.container?.playbackEngine?.player
                ?.removeListener(playerListener)
        }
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
        private const val FOREGROUND_START_GUARD_MS = 3_500L
        private const val SEEK_PERSIST_THROTTLE_MS = 1_000L
        private const val EXTRA_COMMAND_TOKEN = "com.liyifan.oneframe.playback.extra.COMMAND_TOKEN"
        const val ACTION_PIP_TOGGLE_PLAYBACK = "com.liyifan.oneframe.action.PIP_TOGGLE_PLAYBACK"
        const val ACTION_PIP_REWIND = "com.liyifan.oneframe.action.PIP_REWIND"
        const val ACTION_PIP_FORWARD = "com.liyifan.oneframe.action.PIP_FORWARD"
        internal const val ACTION_ENSURE_RUNNING = "com.liyifan.oneframe.action.ENSURE_RUNNING"
        const val PIP_SEEK_STEP_MS: Long = 10_000L

        private val processCommandToken: String by lazy { UUID.randomUUID().toString() }

        @Volatile
        private var running: Boolean = false

        fun isRunning(): Boolean = running

        /**
         * 应用内启动服务的唯一 Intent 构造入口：附带进程私有命令令牌，
         * 供播放页、挂件、磁贴与画中画 PendingIntent 使用；[action] 为 null 时为同步启动。
         */
        internal fun createCommandIntent(context: Context, action: String?): Intent =
            Intent(context, PlaybackService::class.java).apply {
                if (action != null) setAction(action)
                putExtra(EXTRA_COMMAND_TOKEN, processCommandToken)
            }

        /**
         * 供前台播放页同步启动服务：应用处于前台时允许 startService；
         * 服务已运行直接返回 true；失败记录日志并返回 false。
         * title 参数保留以兼容既有调用，标题由 MediaItem.MediaMetadata 承载。
         */
        @Suppress("UNUSED_PARAMETER")
        fun sync(context: Context, title: String): Boolean {
            if (running) return true
            val intent = createCommandIntent(context, action = null)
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
            if (running) {
                // 服务已运行时尽力投递恢复信号，使挂件/磁贴在结束态下播放前完成回零准备。
                runCatching {
                    context.startService(createCommandIntent(context, ACTION_ENSURE_RUNNING))
                }.onFailure { AppLog.w(TAG, "服务已运行时投递恢复信号失败", it) }
                return true
            }
            val intent = createCommandIntent(context, ACTION_ENSURE_RUNNING)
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

/** 按队列能力构建 MediaSession 可用播放器命令：可切时补充上一首/下一首，不可切时移除对应命令。 */
@androidx.annotation.OptIn(UnstableApi::class)
internal fun buildQueueAwarePlayerCommands(
    baseCommands: Player.Commands,
    canGoNext: Boolean,
    canGoPrevious: Boolean,
): Player.Commands = baseCommands.buildUpon()
    .removeIf(Player.COMMAND_SEEK_TO_NEXT, !canGoNext)
    .removeIf(Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM, !canGoNext)
    .removeIf(Player.COMMAND_SEEK_TO_PREVIOUS, !canGoPrevious)
    .removeIf(Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM, !canGoPrevious)
    .addIf(Player.COMMAND_SEEK_TO_NEXT, canGoNext)
    .addIf(Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM, canGoNext)
    .addIf(Player.COMMAND_SEEK_TO_PREVIOUS, canGoPrevious)
    .addIf(Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM, canGoPrevious)
    .build()

/**
 * 启动命令授权纯规则：命令令牌必须匹配进程私有令牌，且 action 为空（同步启动）
 * 或属于本服务支持的内置命令白名单；仅依赖令牌匹配与动作白名单，可被 JVM 单测覆盖。
 */
private val PLAYBACK_SERVICE_COMMAND_ACTIONS = setOf(
    PlaybackService.ACTION_PIP_TOGGLE_PLAYBACK,
    PlaybackService.ACTION_PIP_REWIND,
    PlaybackService.ACTION_PIP_FORWARD,
    PlaybackService.ACTION_ENSURE_RUNNING,
)

internal fun isAuthorizedPlaybackServiceCommand(
    action: String?,
    commandToken: String?,
    expectedToken: String,
): Boolean {
    if (expectedToken.isEmpty() || commandToken != expectedToken) return false
    return action == null || action in PLAYBACK_SERVICE_COMMAND_ACTIONS
}

/**
 * 服务端兜底进度落盘准入规则：仅正 mediaId（内部媒体）、时长已知（>0）、
 * 无前台播放页观察者且非无痕播放时允许写入。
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
