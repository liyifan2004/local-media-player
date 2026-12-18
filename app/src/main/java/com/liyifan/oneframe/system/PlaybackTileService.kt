/*
[INPUT]: 依赖 android.annotation.SuppressLint、android.app.PendingIntent、android.content.Context/Intent、android.graphics.drawable.Icon、android.net.Uri、android.os.Build、android.service.quicksettings.Tile/TileService、android.widget.Toast、Media3 MediaItem/Player/Player.Listener；依赖同包外的 MainActivity、OneFrameApplication、R（tile_* 字符串与 ic_tile_play/ic_tile_pause/ic_tile_playback）、util.withAppLocale、domain.TileStatePolicy/TilePlaybackState/TilePlaybackIcon、domain.PlaybackResumePolicy、domain.PlaybackRestartPolicy/PlaybackRestartAction、domain.ExternalFilePolicy、domain.PlayerLaunchRoute/PlayerLaunchRoutePolicy、data.PlaybackStateSnapshot/PlaybackStateSnapshotStore、playback.PlaybackService
[OUTPUT]: 导出 PlaybackTileService（快速设置磁贴：展示播放/暂停/无媒体状态与区分图标，点击控制应用级 PlaybackEngine player 播放或暂停并落盘暂停进度，无媒体时打开 MainActivity 选择媒体，失败以 Toast 提示）
[POS]: system 子包的唯一快速设置磁贴入口。AndroidManifest 注册 BIND_QUICK_SETTINGS_TILE 权限服务；attachBaseContext 经 withAppLocale 包装当前应用语言上下文，磁贴文案与 Toast 均用 withAppLocale 读取当前语言；onStartListening 优先读取 data.PlaybackStateSnapshotStore 进程内快照并由 TileStatePolicy 解析状态，仅在播放器已观测或 PlaybackService 运行中才访问与挂载 Player.Listener，避免冷启动 QS 面板时主线程构造 ExoPlayer；面板打开期间监听 isPlaying/playbackState/mediaItem 变化并回写快照；点击后刷新状态：继续播放前经 PlaybackRestartPolicy 在 STATE_IDLE 先 prepare()、在 STATE_ENDED 先 seekToDefaultPosition() 回到开头，准备成功后经 ui.player.BackgroundPlaybackNotificationPrompt.markIfNeeded 在 Android 13+ 未授权 POST_NOTIFICATIONS 时置位一次性前台通知引导标记，再经 PlaybackService.ensureRunning 拉起前台播放服务后 play()，准备失败不拉起服务直接提示并打开前台页面，服务拉起后 play() 抛错时若服务此前未运行则立即停止服务、提示并打开前台页面，避免服务启动后不进入播放态触发前台服务超时，后台启动被系统拒绝时按 PlayerLaunchRoutePolicy 优先携带当前库内媒体 oneframe://player/{mediaId} 深链、仅外部媒体携带受支持 URI 打开 MainActivity，暂停直接作用于应用级播放器并在服务未运行时按 PlaybackResumePolicy 立即落盘进度；暂停/播放失败以 Toast 告知用户并记录 AppLog；API 34+ 使用 PendingIntent 版 startActivityAndCollapse，低版本使用 Intent 版；启动与打开失败记录日志不崩溃。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.system

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon
import android.net.Uri
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import android.widget.Toast
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import com.liyifan.oneframe.MainActivity
import com.liyifan.oneframe.OneFrameApplication
import com.liyifan.oneframe.R
import com.liyifan.oneframe.data.PlaybackStateSnapshot
import com.liyifan.oneframe.data.PlaybackStateSnapshotStore
import com.liyifan.oneframe.domain.PlaybackRestartAction
import com.liyifan.oneframe.domain.PlaybackRestartPolicy
import com.liyifan.oneframe.domain.ExternalFilePolicy
import com.liyifan.oneframe.domain.PlaybackResumePolicy
import com.liyifan.oneframe.domain.PlayerLaunchRoute
import com.liyifan.oneframe.domain.PlayerLaunchRoutePolicy
import com.liyifan.oneframe.domain.TilePlaybackIcon
import com.liyifan.oneframe.domain.TilePlaybackState
import com.liyifan.oneframe.domain.TileStatePolicy
import com.liyifan.oneframe.playback.PlaybackService
import com.liyifan.oneframe.ui.player.BackgroundPlaybackNotificationPrompt
import com.liyifan.oneframe.util.AppLog
import com.liyifan.oneframe.util.withAppLocale

class PlaybackTileService : TileService() {
    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(base.withAppLocale())
    }

    private var listenedPlayer: Player? = null

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            refreshTile()
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            refreshTile()
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            refreshTile()
        }
    }

    override fun onTileAdded() {
        super.onTileAdded()
        refreshTile()
    }

    override fun onStartListening() {
        super.onStartListening()
        attachPlayerListener()
        refreshTile()
    }

    override fun onStopListening() {
        detachPlayerListener()
        super.onStopListening()
    }

    override fun onDestroy() {
        detachPlayerListener()
        super.onDestroy()
    }

    override fun onClick() {
        super.onClick()
        when (currentState()) {
            TilePlaybackState.PAUSE -> {
                val player = enginePlayer()
                if (player != null) {
                    try {
                        player.pause()
                        recordSnapshot(player)
                        if (!PlaybackService.isRunning()) {
                            persistProgressOnPause(player)
                        }
                    } catch (error: RuntimeException) {
                        AppLog.w(TAG, "磁贴暂停播放失败", error)
                        showPlaybackFailure()
                    }
                }
            }

            TilePlaybackState.PLAY -> {
                val player = enginePlayer()
                if (player == null) {
                    openMainActivity()
                } else {
                    val prepared = preparePlayerForPlayback(player)
                    if (!prepared) {
                        showPlaybackFailure()
                        openPlayerOrHome(player)
                    } else {
                        BackgroundPlaybackNotificationPrompt.markIfNeeded(this)
                        val wasRunning = PlaybackService.isRunning()
                        if (PlaybackService.ensureRunning(this)) {
                            try {
                                player.play()
                                recordSnapshot(player)
                            } catch (error: RuntimeException) {
                                AppLog.w(TAG, "磁贴继续播放失败", error)
                                if (!wasRunning) PlaybackService.stop(this)
                                showPlaybackFailure()
                                openPlayerOrHome(player)
                            }
                        } else {
                            openPlayerOrHome(player)
                        }
                    }
                }
            }

            TilePlaybackState.OPEN_APP -> openMainActivity()
        }
        refreshTile()
    }

    /**
     * 播放前准备：STATE_IDLE 先 prepare()，STATE_ENDED 先 seekToDefaultPosition() 回到开头；
     * 准备失败返回 false，调用方不拉起前台服务并提示失败。
     */
    private fun preparePlayerForPlayback(player: Player): Boolean = runCatching {
        when (
            PlaybackRestartPolicy.resolve(
                isIdle = player.playbackState == Player.STATE_IDLE,
                isEnded = player.playbackState == Player.STATE_ENDED,
            )
        ) {
            PlaybackRestartAction.PREPARE -> player.prepare()
            PlaybackRestartAction.SEEK_TO_START -> player.seekToDefaultPosition()
            PlaybackRestartAction.NONE -> Unit
        }
    }.onFailure { AppLog.w(TAG, "磁贴播放前准备播放器失败", it) }.isSuccess

    private fun refreshTile() {
        val tile = qsTile ?: return
        val state = currentState()
        runCatching {
            tile.state = if (TileStatePolicy.activeState(state)) {
                Tile.STATE_ACTIVE
            } else {
                Tile.STATE_INACTIVE
            }
            val label = labelFor(state)
            tile.label = label
            tile.contentDescription = contentDescriptionFor(state, label)
            tile.icon = Icon.createWithResource(this, iconResId(state))
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                tile.stateDescription = contentDescriptionFor(state, label)
            }
            tile.updateTile()
        }.onFailure { AppLog.w(TAG, "刷新磁贴失败 state=$state", it) }
    }

    private fun currentState(): TilePlaybackState {
        if (!canAccessEngine()) {
            val snapshot = PlaybackStateSnapshotStore.snapshot()
            return TileStatePolicy.resolveTileState(
                isPlaying = snapshot?.isPlaying == true,
                hasMedia = snapshot?.hasLoadedMedia == true,
            )
        }
        val player = enginePlayer()
        val isPlaying = runCatching { player?.isPlaying == true }
            .onFailure { AppLog.w(TAG, "读取播放状态失败", it) }
            .getOrDefault(false)
        val hasMedia = runCatching { (player?.mediaItemCount ?: 0) > 0 }
            .onFailure { AppLog.w(TAG, "读取已加载媒体数量失败", it) }
            .getOrDefault(false)
        if (player != null) {
            recordSnapshot(player, isPlaying = isPlaying, hasLoadedMedia = hasMedia)
        }
        return TileStatePolicy.resolveTileState(isPlaying = isPlaying, hasMedia = hasMedia)
    }

    /** 仅在本进程已观测播放器或前台播放服务运行时才安全访问引擎，避免冷启动构造 ExoPlayer。 */
    private fun canAccessEngine(): Boolean =
        PlaybackStateSnapshotStore.isEngineObserved() || PlaybackService.isRunning()

    private fun enginePlayer(): Player? {
        val application = application as? OneFrameApplication ?: return null
        return runCatching { application.container.playbackEngine.player }
            .onFailure { AppLog.w(TAG, "获取播放器失败", it) }
            .onSuccess { PlaybackStateSnapshotStore.noteEngineObserved() }
            .getOrNull()
    }

    private fun recordSnapshot(
        player: Player,
        isPlaying: Boolean = runCatching { player.isPlaying }.getOrDefault(false),
        hasLoadedMedia: Boolean = runCatching { player.mediaItemCount > 0 }.getOrDefault(false),
    ) {
        PlaybackStateSnapshotStore.record(
            PlaybackStateSnapshot(
                isPlaying = isPlaying,
                hasLoadedMedia = hasLoadedMedia,
            ),
        )
    }

    private fun labelFor(state: TilePlaybackState): String {
        val localized = runCatching { withAppLocale().getString(labelResId(state)) }
            .onFailure { AppLog.w(TAG, "读取磁贴本地化文案失败 state=$state", it) }
            .getOrNull()
        return TileStatePolicy.label(state, localized)
    }

    private fun contentDescriptionFor(state: TilePlaybackState, label: String): String = when (state) {
        TilePlaybackState.OPEN_APP -> runCatching {
            withAppLocale().getString(R.string.tile_state_open_app_description)
        }.onFailure { AppLog.w(TAG, "读取磁贴描述文案失败", it) }.getOrDefault(label)
        else -> label
    }

    private fun labelResId(state: TilePlaybackState): Int = when (state) {
        TilePlaybackState.PLAY -> R.string.tile_state_play
        TilePlaybackState.PAUSE -> R.string.tile_state_pause
        TilePlaybackState.OPEN_APP -> R.string.tile_state_open_app
    }

    private fun iconResId(state: TilePlaybackState): Int = when (TileStatePolicy.icon(state)) {
        TilePlaybackIcon.PLAY -> R.drawable.ic_tile_play
        TilePlaybackIcon.PAUSE -> R.drawable.ic_tile_pause
        TilePlaybackIcon.APP -> R.drawable.ic_tile_playback
    }

    /** 服务未运行时暂停直接落盘当前进度，规则与 PlaybackService 暂停落盘保持一致。 */
    private fun persistProgressOnPause(player: Player) {
        val container = (application as? OneFrameApplication)?.container ?: return
        val mediaId = player.currentMediaItem?.mediaId?.toLongOrNull()?.takeIf { it > 0L } ?: return
        val durationMs = player.duration
        val incognito = container.settingsRepository.settings.value.incognitoPlayback
        if (!PlaybackResumePolicy.shouldPersistImmediately(mediaId, durationMs, incognito)) return
        val persistable = PlaybackResumePolicy.persistablePositionMs(
            positionMs = player.currentPosition,
            durationMs = durationMs,
        )
        container.repository.saveProgressInBackground(mediaId, persistable)
    }

    private fun showPlaybackFailure() {
        runCatching {
            Toast.makeText(
                withAppLocale(),
                R.string.tile_playback_failed,
                Toast.LENGTH_SHORT,
            ).show()
        }.onFailure { AppLog.w(TAG, "显示磁贴失败提示失败", it) }
    }

    private fun currentMediaId(player: Player): Long? = runCatching {
        PlayerLaunchRoutePolicy.mediaIdFromPlayerString(player.currentMediaItem?.mediaId)
    }.onFailure { AppLog.w(TAG, "读取磁贴当前媒体 id 失败", it) }.getOrNull()

    private fun currentMediaUri(player: Player): String? = runCatching {
        player.currentMediaItem
            ?.localConfiguration
            ?.uri
            ?.toString()
            ?.takeIf { uri -> ExternalFilePolicy.isSupportedIncomingUri(uri) }
    }.onFailure { AppLog.w(TAG, "读取磁贴当前媒体地址失败", it) }.getOrNull()

    /** 播放回退统一路由：优先库内 mediaId 深链保留续播，外部媒体才携带原始 URI。 */
    private fun openPlayerOrHome(player: Player) {
        openMainActivity(
            mediaId = currentMediaId(player),
            mediaUri = currentMediaUri(player),
        )
    }

    @SuppressLint("StartActivityAndCollapseDeprecated")
    private fun openMainActivity(mediaId: Long? = null, mediaUri: String? = null) {
        val route = PlayerLaunchRoutePolicy.resolve(mediaId = mediaId, mediaUri = mediaUri)
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_SINGLE_TOP or
                Intent.FLAG_ACTIVITY_CLEAR_TOP
            when (route) {
                is PlayerLaunchRoute.LibraryMedia -> {
                    val deepLink = PlayerLaunchRoutePolicy.deepLinkForLibraryMedia(route.mediaId)
                    if (deepLink != null) {
                        action = Intent.ACTION_VIEW
                        data = Uri.parse(deepLink)
                    }
                }

                is PlayerLaunchRoute.ExternalMedia -> {
                    action = Intent.ACTION_VIEW
                    data = Uri.parse(route.uri)
                }

                PlayerLaunchRoute.AppHome -> Unit
            }
        }
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                val pendingIntent = PendingIntent.getActivity(
                    this,
                    REQUEST_OPEN_APP,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )
                startActivityAndCollapse(pendingIntent)
            } else {
                @Suppress("DEPRECATION")
                startActivityAndCollapse(intent)
            }
        } catch (error: RuntimeException) {
            AppLog.w(TAG, "磁贴打开应用失败", error)
        }
    }

    private fun attachPlayerListener() {
        detachPlayerListener()
        if (!canAccessEngine()) return
        val player = enginePlayer() ?: return
        runCatching { player.addListener(playerListener) }
            .onFailure { AppLog.w(TAG, "注册播放状态监听失败", it) }
            .onSuccess { listenedPlayer = player }
    }

    private fun detachPlayerListener() {
        val player = listenedPlayer ?: return
        listenedPlayer = null
        runCatching { player.removeListener(playerListener) }
            .onFailure { AppLog.w(TAG, "移除播放状态监听失败", it) }
    }

    companion object {
        private const val TAG = "PlaybackTileService"
        private const val REQUEST_OPEN_APP = 2
    }
}
