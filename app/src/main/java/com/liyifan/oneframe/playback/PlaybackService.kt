/*
[INPUT]: 依赖 android.app（NotificationChannel、NotificationManager、PendingIntent）、android.os.SystemClock、android.net.Uri、android.view.KeyEvent、android.content.Intent、android.content.Context、Media3 MediaSessionService、MediaSession、SessionResult、DefaultMediaNotificationProvider、Player；依赖 util.AppLog、ContextCompat、java.util.UUID；依赖 OneFrameApplication、MainActivity、domain.IncognitoPolicy、domain.PlaybackResumePolicy、domain.PlayerLaunchRoutePolicy、同包 PlaybackEngine/PlaybackQueueCommands/QueueAwarePlaybackPlayer/PlaybackSessionLifecycle 与资源 ic_notification_oneframe、player_playback_channel_name/player_playback_channel_description；依赖 kotlinx.coroutines（CoroutineScope、Dispatchers.Main.immediate、SupervisorJob、Job、delay、isActive、cancel、launch）
[OUTPUT]: 导出 PlaybackService（MediaSessionService 子类：持有包装 QueueAwarePlaybackPlayer 的 MediaSession，onGetSession 与 onConnect 均经 isTrustedPlaybackController 仅接受可信系统控制者/本应用并拒绝未知第三方，onConnect 按 PlaybackQueueCommands 可执行性动态暴露上一首/下一首可用命令，监听 PlaybackQueueCommands 可用性变化对已连接控制者经 setAvailableCommands 刷新命令，上一首/下一首经 QueueAwarePlaybackPlayer 转发队列桥而不触发 ExoPlayer 默认 seekTo(0)，onPlayerCommandRequest 按队列可切性返回成功或 RESULT_ERROR_NOT_SUPPORTED，onMediaButtonEvent 将媒体上一首/下一首键转发给队列桥并消费事件；画中画播放/暂停切换经 resolvePipPlaybackToggle(playWhenReady, playbackState, hasMedia) 判定：缓冲/准备/播放中（playWhenReady=true）暂停，结束态、暂停态与无媒体为播放（结束态经 engine.ensurePreparedForPlayback 回到开头后 play）；sessionActivity 经 PlayerLaunchRoutePolicy.sessionActivityDeepLink 生成：正 mediaId 用 oneframe://player/{id}，外部媒体或空 id 用 oneframe://player/external 回到栈顶播放页，并随媒体切换更新，onCreate 经 ensurePlaybackNotificationChannel 创建/更新本地化播放通知渠道（复用 Media3 默认渠道 id，名称与描述资源化、低重要性、无声音震动）并经 DefaultMediaNotificationProvider.Builder 配置渠道 id 与渠道名后设置媒体通知提供者，addSession 挂入服务，注册 Player 监听在暂停与用户 seek 时立即落盘并在播放状态变化时启停仅在播放中运行的 5 秒节流兜底进度协程；onStartCommand 先经 isAuthorizedPlaybackServiceCommand 校验进程私有命令令牌与动作白名单，再经 isTrustedMediaSessionAction 放行携带本进程随机生成会话 id 的 MediaSession URI 的 Media3 媒体通知动作（暂停态已退前台仍可经通知/锁屏恢复播放），并经 isMedia3SelfStartCommand 放行前台播放进行中（isPlaybackOngoing）Media3 空 action、无令牌的 startSelfIntent 前台自启（非播放中空 action 无令牌仍拒绝），未授权启动仅在服务没有已加载媒体且未播放时 stopSelf(startId)，存在有效播放会话时忽略并记录 AppLog、不停止服务并以当前媒体标题经 ensureForegroundForUnauthorizedStart 复用 Media3 默认通知 id 与 mediaPlayback 类型补发最小静默媒体通知完成 startForeground 5 秒义务（失败仅记录 AppLog），均返回 START_NOT_STICKY；通过任一校验后调用 super.onStartCommand，但不透传其返回值，Media3 自启与媒体通知动作处理后显式返回 START_NOT_STICKY，仅授权命令再处理画中画 RemoteAction 的播放/暂停与 ACTION_ENSURE_RUNNING 启动时（经 PlaybackEngine.ensurePreparedForPlayback 从结束态先回到开头）、ACTION_MEDIA_KEY 媒体按键受控入口（布防 3.5 秒看门狗后按按键码播放/暂停/切换/重播或队列上一首/下一首）与 ±10 秒 seek 动作，所有路径统一非粘性返回 START_NOT_STICKY；companion 提供 isRunning、createCommandIntent(context, action)（注入私有命令令牌，供画中画 PendingIntent 与应用内启动统一使用）、createMediaButtonIntent(context, keyCode)（复用私有令牌附带按键码，供媒体按键接收器冷启动转发）、sync(context, title)、ensureRunning(context)（以 ACTION_ENSURE_RUNNING 启动并在服务端 3.5 秒看门狗确认进入播放，否则 stopSelf 防前台服务超时）、stop(context) 以及 ACTION_PIP_TOGGLE_PLAYBACK/ACTION_PIP_REWIND/ACTION_PIP_FORWARD、ACTION_ENSURE_RUNNING、ACTION_MEDIA_KEY 与 PIP_SEEK_STEP_MS）导出 internal 函数 ensurePlaybackNotificationChannel(context)、resolvePipPlaybackToggle(playWhenReady, playbackState, hasMedia) 与 PipPlaybackToggle、internal 纯规则 shouldServicePersistProgress(mediaId, durationMs, isScreenProgressObserverActive, isIncognito)、shouldServicePersistOnTick、isTrustedPlaybackController、buildQueueAwarePlayerCommands、isAuthorizedPlaybackServiceCommand(action, commandToken, expectedToken)、isTrustedMediaSessionAction(action, sessionUriScheme, sessionUriFirstPathSegment, expectedSessionId)、isMedia3SelfStartCommand(action, commandToken, isPlaybackOngoing)、shouldStopServiceOnUnauthorizedStart(hasLoadedMedia, isPlaying)、shouldPromoteForegroundOnUnauthorizedStart(hasLoadedMedia, isPlaying)
[POS]: playback 层的系统媒体会话与通知宿主。PlayerScreen 进入播放页时调用 sync 启动服务，播放时由 MediaSessionService 自动进入前台并发布媒体通知；桌面小组件切到后台给播放命令时调用 ensureRunning 以 startForegroundService 尝试拉起服务，失败返回 false 由调用方转交前台界面，启动后未进入播放由服务端看门狗主动 stopSelf 避免前台服务超时；画中画 RemoteAction 经 PendingIntent 触发服务动作直接控制共享 ExoPlayer。清单将 PlaybackService 声明为 exported=true 且不附加自定义权限，使 Android Auto/语音助手等经 MediaSessionManager 判定可信的系统/MediaBrowser 控制者能够绑定；onGetSession 与 onConnect 均经 isTrustedPlaybackController 只接受可信系统控制者或本应用包名，拒绝任意第三方控制命令。系统媒体通知、锁屏、蓝牙与媒体按键在服务运行中通过 MediaSession 会话令牌由 MediaSessionService 的 MediaSession 回调处理，通知媒体键 Intent 携带随机会话 URI 由 MediaSessionService 内部直接路由，无 URI 的外部伪造媒体键在 onGetSession 被拒；服务停止后系统 ACTION_MEDIA_BUTTON 广播由非导出 PlaybackMediaButtonReceiver 经 createMediaButtonIntent 私有令牌拉起服务并处理播放/暂停/切换/重播/切集；应用内启动 Intent 统一经 createCommandIntent 附带进程私有令牌，Media3 会话 id 改为进程内 UUID 随机生成且仍用于 MediaSession.Builder().setId，onStartCommand 先校验令牌与动作白名单、放行携带随机会话 URI 的 Media3 媒体会话动作（暂停态退前台后仍允许通知/锁屏恢复）或前台播放进行中的 Media3 空 action 无令牌自启，未授权启动不调用 super，仅在无已加载媒体且未播放时 stopSelf(startId)（防冷启动第三方 startForegroundService 触发前台服务超时），存在有效会话时忽略且不停止服务并补发前台静默通知避免 5 秒超时崩溃，并返回 START_NOT_STICKY，避免第三方误杀正在播放的服务或误执行命令；通过校验后调用 super 但不透传返回结果，仅令牌匹配且动作在白名单内的命令执行应用内动作，Media3 自启与媒体通知动作交给 MediaSessionService 处理后显式返回 START_NOT_STICKY，所有启动路径均为非粘性。MediaSession 仅在 PlaybackQueueCommands 可执行时暴露上一首/下一首命令并经其转发到播放页队列，使锁屏、通知、蓝牙与车机的切集生效；不可切时拒绝命令避免无反应。服务内兜底进度落盘改为 Player 监听驱动：仅播放中启动 5 秒延时循环，暂停、进入 IDLE/ENDED 与销毁时立即取消，无暂停/待机轮询；写入仍受 shouldServicePersistOnTick 限制（无前台播放页观察者、正 mediaId、时长已知且非无痕），播放转暂停与 seek 时经 shouldPersistImmediately 立即写入（不要求无前台播放页观察者），onDestroy 取消兜底协程、落盘一次并经 PlaybackSessionLifecycle 广播会话结束（PlaybackSessionHolder 仅在无活跃 ViewModel 持有者时清理睡眠定时与后台任务），只释放 MediaSession 不释放应用级共享 ExoPlayer。启动与停止异常记录 AppLog 并降级，不静默吞错也不崩溃。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.playback

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.Uri
import android.os.SystemClock
import android.view.KeyEvent
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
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
import com.liyifan.oneframe.util.withAppLocale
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
    private var progressPersistJob: Job? = null
    private var foregroundWatchdogJob: Job? = null
    private var lastSeekPersistElapsedMs: Long = 0L
    private val queueCommandsListener: () -> Unit = { refreshQueueCommands() }

    private val sessionCallback = object : MediaSession.Callback {
        override fun onConnect(
            session: MediaSession,
            controller: MediaSession.ControllerInfo,
        ): MediaSession.ConnectionResult {
            val trusted = isTrustedPlaybackController(
                controllerPackageName = controller.packageName,
                isTrustedController = controller.isTrusted,
                ownPackageName = packageName,
            )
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
            Player.COMMAND_SEEK_TO_NEXT_WINDOW,
            -> if (PlaybackQueueCommands.canGoNext()) {
                SessionResult.RESULT_SUCCESS
            } else {
                SessionResult.RESULT_ERROR_NOT_SUPPORTED
            }

            Player.COMMAND_SEEK_TO_PREVIOUS,
            Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM,
            Player.COMMAND_SEEK_TO_PREVIOUS_WINDOW,
            -> if (PlaybackQueueCommands.canGoPrevious()) {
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
            val player = (application as? OneFrameApplication)?.container?.playbackEngine?.player
            if (player?.isPlaying == true) {
                startProgressPersistLoop()
            }
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            if (isPlaying) {
                foregroundWatchdogJob?.cancel()
                foregroundWatchdogJob = null
                startProgressPersistLoop()
            } else {
                cancelProgressPersistLoop()
                persistProgressOnPause()
            }
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            if (playbackState == Player.STATE_IDLE || playbackState == Player.STATE_ENDED) {
                cancelProgressPersistLoop()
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

    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(base.withAppLocale())
    }

    override fun onCreate() {
        super.onCreate()
        running = true
        val playbackEngine = engine
        ensurePlaybackNotificationChannel(this)
        val notificationProvider = DefaultMediaNotificationProvider.Builder(this)
            .setChannelId(DefaultMediaNotificationProvider.DEFAULT_CHANNEL_ID)
            .setChannelName(R.string.player_playback_channel_name)
            .build()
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
        if (playbackEngine.player.isPlaying) {
            startProgressPersistLoop()
        }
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
    private fun currentMediaId(): Long? = (application as? OneFrameApplication)?.container?.playbackEngine?.player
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
     * 服务端兜底进度协程：仅在播放中按 5 秒节流落盘，暂停、进入 IDLE/ENDED 与销毁时立即取消，
     * 无暂停态或待机态轮询。无前台播放页观察者时（桌面挂件起播或播放页已跳到设置/目录）才写入，
     * 为正 mediaId 媒体保存进度；播放转暂停与 seek 由 Player 监听另行立即落盘。
     */
    private fun startProgressPersistLoop() {
        cancelProgressPersistLoop()
        progressPersistJob = serviceScope.launch {
            var lastSavedAtElapsedMs = 0L
            while (isActive) {
                delay(PlaybackResumePolicy.SAVE_INTERVAL_MS)
                try {
                    val container = (application as? OneFrameApplication)?.container ?: continue
                    val engine = container.playbackEngine
                    val player = engine.player
                    if (!player.isPlaying) break
                    val nowElapsedMs = SystemClock.elapsedRealtime()
                    if (!PlaybackResumePolicy.shouldPersist(nowElapsedMs, lastSavedAtElapsedMs, isPlaying = true)) {
                        continue
                    }
                    val mediaId = player.currentMediaItem?.mediaId?.toLongOrNull()?.takeIf { it > 0L }
                    val durationMs = player.duration
                    val incognito = container.settingsRepository.settings.value.incognitoPlayback
                    val shouldPersist = shouldServicePersistOnTick(
                        mediaId = mediaId,
                        durationMs = durationMs,
                        isPlaying = player.isPlaying,
                        isScreenProgressObserverActive = engine.isScreenProgressObserverActive(),
                        isIncognito = incognito,
                    )
                    if (!shouldPersist || mediaId == null) continue
                    val persistable = PlaybackResumePolicy.persistablePositionMs(
                        positionMs = player.currentPosition,
                        durationMs = durationMs,
                    )
                    container.repository.saveProgressInBackground(mediaId, persistable)
                    lastSavedAtElapsedMs = nowElapsedMs
                } catch (error: RuntimeException) {
                    AppLog.w(TAG, "PlaybackService 写入兜底进度失败", error)
                }
            }
        }
    }

    private fun cancelProgressPersistLoop() {
        progressPersistJob?.cancel()
        progressPersistJob = null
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
        val isAuthorizedCommand = isAuthorizedPlaybackServiceCommand(action, commandToken, processCommandToken)
        val isTrustedMediaAction = isTrustedMediaSessionAction(
            action = action,
            sessionUriScheme = intent?.data?.scheme,
            sessionUriAuthority = intent?.data?.authority,
            sessionUriFirstPathSegment = intent?.data?.pathSegments?.firstOrNull(),
            expectedSessionId = SESSION_ID,
        )
        val isMedia3SelfStart = isMedia3SelfStartCommand(
            action = action,
            commandToken = commandToken,
            isPlaybackOngoing = isPlaybackOngoing(),
        )
        if (!isAuthorizedCommand && !isTrustedMediaAction && !isMedia3SelfStart) {
            if (intent != null) {
                AppLog.w(TAG, "忽略未授权的 PlaybackService 命令 action=$action")
            }
            val player = runCatching { engine.player }.getOrNull()
            val hasLoadedMedia = player != null && player.mediaItemCount > 0
            val isPlaying = player?.isPlaying == true
            if (shouldStopServiceOnUnauthorizedStart(
                    hasLoadedMedia = hasLoadedMedia,
                    isPlaying = isPlaying,
                )
            ) {
                stopSelf(startId)
            } else {
                AppLog.w(TAG, "检测到有效播放会话，忽略未授权启动且不停止服务")
                // 未授权 startForegroundService 仍须在 5 秒内进入前台，否则系统抛超时异常；
                // 按当前会话补发最小静默媒体通知完成前台义务，同时保持合法播放会话不停止。
                ensureForegroundForUnauthorizedStart()
            }
            return START_NOT_STICKY
        }
        // 交给 Media3 处理前台启动与通知动作，但所有启动路径均非粘性：系统回收重建时由应用自行恢复会话。
        super.onStartCommand(intent, flags, startId)
        if (!isAuthorizedCommand) return START_NOT_STICKY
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
            ACTION_MEDIA_KEY -> {
                armForegroundStartWatchdog()
                handleMediaButtonKeyCommand(intent)
            }
        }
        return START_NOT_STICKY
    }

    /**
     * 存在有效播放会话却被未授权 startForegroundService 拉起时，以当前媒体标题与通知栏渠道
     * 补发最小静默媒体通知并调用 startForeground 完成系统前台义务；复用 Media3 默认通知 id，
     * 后续 Media3 更新通知时覆盖同一条而不产生重复通知。失败仅记录日志，不终止合法播放会话。
     */
    private fun ensureForegroundForUnauthorizedStart() {
        runCatching {
            val player = engine.player
            val metadata = player.mediaMetadata
            val title = metadata.title?.toString()?.takeIf { it.isNotBlank() }
                ?: metadata.displayTitle?.toString()?.takeIf { it.isNotBlank() }
                ?: getString(R.string.app_name)
            val notification = NotificationCompat.Builder(
                this,
                DefaultMediaNotificationProvider.DEFAULT_CHANNEL_ID,
            )
                .setSmallIcon(R.drawable.ic_notification_oneframe)
                .setContentTitle(title)
                .setContentText(getString(R.string.player_playback_channel_name))
                .setContentIntent(buildSessionActivity(currentMediaId()))
                .setOngoing(true)
                .setSilent(true)
                .setOnlyAlertOnce(true)
                .setShowWhen(false)
                .setCategory(NotificationCompat.CATEGORY_TRANSPORT)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
                .build()
            ServiceCompat.startForeground(
                this,
                DefaultMediaNotificationProvider.DEFAULT_NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK,
            )
        }.onFailure { error ->
            AppLog.w(TAG, "未授权启动时补发前台播放通知失败", error)
        }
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

    /** 画中画播放/暂停切换：按 playWhenReady 结合结束态判定，缓冲/准备中也显示暂停并可立即暂停。 */
    private fun togglePlaybackFromPip() {
        val player = engine.player
        val toggle = resolvePipPlaybackToggle(
            playWhenReady = player.playWhenReady,
            playbackState = player.playbackState,
            hasMedia = player.mediaItemCount > 0,
        )
        when (toggle) {
            PipPlaybackToggle.PAUSE -> runCatching { player.pause() }
                .onFailure { AppLog.w(TAG, "画中画暂停失败", it) }
            PipPlaybackToggle.PLAY -> playFromCommand(source = "画中画")
        }
    }

    /** 系统媒体按键受控入口：播放/暂停/重播或切集当前媒体（仅经校验的私有命令 Intent 进入）。 */
    private fun handleMediaButtonKeyCommand(intent: Intent?) {
        val keyCode = intent?.getIntExtra(EXTRA_MEDIA_KEY_CODE, KeyEvent.KEYCODE_UNKNOWN)
            ?: KeyEvent.KEYCODE_UNKNOWN
        when (keyCode) {
            KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE,
            KeyEvent.KEYCODE_HEADSETHOOK,
            -> togglePlaybackFromPip()
            KeyEvent.KEYCODE_MEDIA_PLAY -> playFromCommand(source = "媒体按键")
            KeyEvent.KEYCODE_MEDIA_PAUSE,
            KeyEvent.KEYCODE_MEDIA_STOP,
            -> runCatching { engine.player.pause() }
                .onFailure { AppLog.w(TAG, "媒体按键暂停失败", it) }
            KeyEvent.KEYCODE_MEDIA_NEXT -> if (!PlaybackQueueCommands.goNext()) {
                AppLog.d(TAG, "媒体按键下一首无可用队列处理器")
            }
            KeyEvent.KEYCODE_MEDIA_PREVIOUS -> if (!PlaybackQueueCommands.goPrevious()) {
                AppLog.d(TAG, "媒体按键上一首无可用队列处理器")
            }
            else -> AppLog.d(TAG, "忽略不支持的媒体按键 keyCode=$keyCode")
        }
    }

    /** 从结束态/空闲态恢复准备后开始播放；无已加载媒体或准备失败时记录日志并由看门狗收尾。 */
    private fun playFromCommand(source: String) {
        val player = engine.player
        if (player.mediaItemCount <= 0) {
            AppLog.d(TAG, "$source 恢复播放时无已加载媒体")
            return
        }
        val prepared = engine.ensurePreparedForPlayback()
        if (!prepared) {
            AppLog.w(TAG, "$source 恢复播放准备失败")
            return
        }
        runCatching { player.play() }
            .onFailure { AppLog.w(TAG, "$source 恢复播放失败", it) }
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

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        val trusted = isTrustedPlaybackController(
            controllerPackageName = controllerInfo.packageName,
            isTrustedController = controllerInfo.isTrusted,
            ownPackageName = packageName,
        )
        if (!trusted) {
            AppLog.d(TAG, "拒绝未受信任的媒体会话连接 package=${controllerInfo.packageName}")
            return null
        }
        return mediaSession
    }

    override fun onDestroy() {
        running = false
        PlaybackSessionLifecycle.notifySessionStopped()
        cancelProgressPersistLoop()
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
        private val SESSION_ID: String by lazy { UUID.randomUUID().toString() }
        private const val REQUEST_OPEN = 1
        private const val FOREGROUND_START_GUARD_MS = 3_500L
        private const val SEEK_PERSIST_THROTTLE_MS = 1_000L
        private const val EXTRA_COMMAND_TOKEN = "com.liyifan.oneframe.playback.extra.COMMAND_TOKEN"
        const val ACTION_PIP_TOGGLE_PLAYBACK = "com.liyifan.oneframe.action.PIP_TOGGLE_PLAYBACK"
        const val ACTION_PIP_REWIND = "com.liyifan.oneframe.action.PIP_REWIND"
        const val ACTION_PIP_FORWARD = "com.liyifan.oneframe.action.PIP_FORWARD"
        internal const val ACTION_ENSURE_RUNNING = "com.liyifan.oneframe.action.ENSURE_RUNNING"
        internal const val ACTION_MEDIA_KEY = "com.liyifan.oneframe.action.MEDIA_KEY"
        internal const val EXTRA_MEDIA_KEY_CODE = "com.liyifan.oneframe.playback.extra.MEDIA_KEY_CODE"
        const val PIP_SEEK_STEP_MS: Long = 10_000L

        private val processCommandToken: String by lazy { UUID.randomUUID().toString() }

        @Volatile
        private var running: Boolean = false

        fun isRunning(): Boolean = running

        /**
         * 应用内启动服务的唯一 Intent 构造入口：附带进程私有命令令牌，
         * 供播放页、挂件、磁贴与画中画 PendingIntent 使用；[action] 为 null 时为同步启动。
         */
        internal fun createCommandIntent(context: Context, action: String?): Intent = Intent(context, PlaybackService::class.java).apply {
            if (action != null) setAction(action)
            putExtra(EXTRA_COMMAND_TOKEN, processCommandToken)
        }

        /** 系统媒体按键受控转发 Intent：复用私有命令令牌并附带按键码。 */
        internal fun createMediaButtonIntent(context: Context, keyCode: Int): Intent = createCommandIntent(context, ACTION_MEDIA_KEY).apply {
            putExtra(EXTRA_MEDIA_KEY_CODE, keyCode)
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

/** 画中画播放/暂停切换动作：依据播放意图与结束态决定，缓冲/准备中也给出暂停动作。 */
internal enum class PipPlaybackToggle {
    PLAY,
    PAUSE,
}

/**
 * 画中画/媒体按键切换纯规则：无媒体或已结束时为播放（结束态重播经准备入口回到开头）；
 * 其余只要 playWhenReady 为真即暂停（覆盖缓冲、准备与播放中），否则播放。
 */
internal fun resolvePipPlaybackToggle(
    playWhenReady: Boolean,
    playbackState: Int,
    hasMedia: Boolean,
): PipPlaybackToggle = when {
    !hasMedia -> PipPlaybackToggle.PLAY
    playbackState == Player.STATE_ENDED -> PipPlaybackToggle.PLAY
    playWhenReady -> PipPlaybackToggle.PAUSE
    else -> PipPlaybackToggle.PLAY
}

/**
 * 创建或更新播放媒体通知渠道：复用 Media3 DefaultMediaNotificationProvider 默认渠道 id 以保留
 * 既有渠道的用户设置，名称与描述取自本地化资源，重要性为低、无声音与震动且不显示角标。
 */
@androidx.annotation.OptIn(UnstableApi::class)
internal fun ensurePlaybackNotificationChannel(context: Context) {
    val notificationManager = context.getSystemService(NotificationManager::class.java) ?: return
    val localizedContext = context.withAppLocale()
    val channel = NotificationChannel(
        DefaultMediaNotificationProvider.DEFAULT_CHANNEL_ID,
        localizedContext.getString(R.string.player_playback_channel_name),
        NotificationManager.IMPORTANCE_LOW,
    ).apply {
        description = localizedContext.getString(R.string.player_playback_channel_description)
        setShowBadge(false)
        setSound(null, null)
        enableVibration(false)
    }
    runCatching { notificationManager.createNotificationChannel(channel) }
        .onFailure { AppLog.w("PlaybackService", "创建播放通知渠道失败", it) }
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
 * 未授权启动时是否停止服务：仅当服务没有已加载媒体且未在播放（冷启动被第三方 startForegroundService 拉起）时
 * stopSelf(startId) 防前台服务超时；已加载媒体/正在播放的有效会话忽略未授权 Intent 且不停止服务。
 */
internal fun shouldStopServiceOnUnauthorizedStart(
    hasLoadedMedia: Boolean,
    isPlaying: Boolean,
): Boolean = !hasLoadedMedia && !isPlaying

/**
 * 未授权启动且存在有效播放会话时是否必须补发前台通知：服务不能停止，但 startForegroundService
 * 的 5 秒前台义务仍须完成，因此以当前会话补调 startForeground。
 */
internal fun shouldPromoteForegroundOnUnauthorizedStart(
    hasLoadedMedia: Boolean,
    isPlaying: Boolean,
): Boolean = !shouldStopServiceOnUnauthorizedStart(
    hasLoadedMedia = hasLoadedMedia,
    isPlaying = isPlaying,
)

/**
 * 启动命令授权纯规则：命令令牌必须匹配进程私有令牌，且 action 为空（同步启动）
 * 或属于本服务支持的内置命令白名单；仅依赖令牌匹配与动作白名单，可被 JVM 单测覆盖。
 */
private val PLAYBACK_SERVICE_COMMAND_ACTIONS = setOf(
    PlaybackService.ACTION_PIP_TOGGLE_PLAYBACK,
    PlaybackService.ACTION_PIP_REWIND,
    PlaybackService.ACTION_PIP_FORWARD,
    PlaybackService.ACTION_ENSURE_RUNNING,
    PlaybackService.ACTION_MEDIA_KEY,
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
 * Media3 前台自启纯规则：MediaNotificationManager 进入前台时以空 action、无令牌的
 * startSelfIntent 调用 startForegroundService，随后立即设置前台通知并把
 * startedInForeground 置为 true（isPlaybackOngoing 为 true），系统稍后投递的
 * onStartCommand 由此识别为 Media3 内部自启。只在空 action、无令牌且前台播放已在进行时放行；
 * 服务未进入前台播放时外部应用伪造的空 action 启动仍按未授权处理。
 */
internal fun isMedia3SelfStartCommand(
    action: String?,
    commandToken: String?,
    isPlaybackOngoing: Boolean,
): Boolean = action == null && commandToken == null && isPlaybackOngoing

private const val MEDIA3_MEDIA_SESSION_URI_SCHEME = "androidx"
private const val MEDIA3_MEDIA_SESSION_URI_AUTHORITY = "media3.session"
private const val ACTION_SYSTEM_MEDIA_BUTTON = "android.intent.action.MEDIA_BUTTON"
private const val ACTION_MEDIA3_CUSTOM_NOTIFICATION = "androidx.media3.session.CUSTOM_NOTIFICATION_ACTION"

private val TRUSTED_MEDIA_SESSION_ACTIONS = setOf(
    ACTION_SYSTEM_MEDIA_BUTTON,
    ACTION_MEDIA3_CUSTOM_NOTIFICATION,
)

/**
 * Media3 媒体会话动作可信规则：仅接受系统媒体按键通知动作或自定义通知动作，
 * 且必须携带本服务当前 MediaSession 的 URI（Media3 1.11 形态 androidx://media3.session/<会话 id>：
 * scheme、authority 与首段随机会话 id 均匹配）。
 * 供 MediaSessionService 内部路由自身通知按钮；暂停态服务已退前台但会话仍持有通知动作，
 * 因此不以播放进行中为前提，外部伪造媒体动作或固定 session id 仍不放行。
 */
internal fun isTrustedMediaSessionAction(
    action: String?,
    sessionUriScheme: String?,
    sessionUriAuthority: String?,
    sessionUriFirstPathSegment: String?,
    expectedSessionId: String,
): Boolean {
    if (action == null || action !in TRUSTED_MEDIA_SESSION_ACTIONS) return false
    if (expectedSessionId.isEmpty()) return false
    if (!MEDIA3_MEDIA_SESSION_URI_SCHEME.equals(sessionUriScheme, ignoreCase = true)) return false
    if (!MEDIA3_MEDIA_SESSION_URI_AUTHORITY.equals(sessionUriAuthority, ignoreCase = true)) return false
    return sessionUriFirstPathSegment == expectedSessionId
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

/** 服务端兜底进度定时节拍准入规则：仅在播放中且满足 shouldServicePersistProgress 时写入。 */
internal fun shouldServicePersistOnTick(
    mediaId: Long?,
    durationMs: Long,
    isPlaying: Boolean,
    isScreenProgressObserverActive: Boolean,
    isIncognito: Boolean,
): Boolean = isPlaying &&
    shouldServicePersistProgress(
        mediaId = mediaId,
        durationMs = durationMs,
        isScreenProgressObserverActive = isScreenProgressObserverActive,
        isIncognito = isIncognito,
    )

/**
 * MediaSession 控制器信任规则：仅接受 Media3 经系统 MediaSessionManager 判定受信任的控制者
 * （状态栏/系统媒体控制/通知监听者等）或本应用自身包名，其余第三方应用拒绝连接与控制。
 */
internal fun isTrustedPlaybackController(
    controllerPackageName: String?,
    isTrustedController: Boolean,
    ownPackageName: String,
): Boolean {
    if (isTrustedController) return true
    if (controllerPackageName.isNullOrEmpty()) return false
    return controllerPackageName == ownPackageName
}
