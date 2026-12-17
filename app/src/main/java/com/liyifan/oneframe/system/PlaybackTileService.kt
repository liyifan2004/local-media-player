/*
[INPUT]: 依赖 android.annotation.SuppressLint、android.app.PendingIntent、android.content.Intent、android.graphics.drawable.Icon、android.os.Build、android.service.quicksettings.Tile/TileService、android.widget.Toast、Media3 MediaItem/Player/Player.Listener；依赖同包外的 MainActivity、OneFrameApplication、R（tile_* 字符串与 ic_tile_play/ic_tile_pause/ic_tile_playback）、domain.TileStatePolicy/TilePlaybackState/TilePlaybackIcon、domain.PlaybackResumePolicy、playback.PlaybackService
[OUTPUT]: 导出 PlaybackTileService（快速设置磁贴：展示播放/暂停/无媒体状态与区分图标，点击控制应用级 PlaybackEngine player 播放或暂停并落盘暂停进度，无媒体时打开 MainActivity 选择媒体，失败以 Toast 提示）
[POS]: system 子包的唯一快速设置磁贴入口。AndroidManifest 注册 BIND_QUICK_SETTINGS_TILE 权限服务；onStartListening 读取应用级 ExoPlayer 的 isPlaying 与 mediaItemCount 经 TileStatePolicy 解析状态并刷新磁贴（激活态仅播放中，图标按 PLAY/PAUSE/APP 语义选择 ic_tile_play/ic_tile_pause/ic_tile_playback），同时挂载短暂 Player.Listener 响应面板打开期间的播放变化，onStopListening/onDestroy 解除监听；点击后刷新状态：继续播放前经 PlaybackService.ensureRunning 尝试拉起前台播放服务，后台启动被系统拒绝时改为打开 MainActivity，暂停直接作用于应用级播放器并在服务未运行时按 PlaybackResumePolicy 立即落盘进度；暂停/播放失败以 Toast 告知用户并记录 AppLog；API 34+ 使用 PendingIntent 版 startActivityAndCollapse，低版本使用 Intent 版；启动与打开失败记录日志不崩溃。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.system

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Intent
import android.graphics.drawable.Icon
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import android.widget.Toast
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import com.liyifan.oneframe.MainActivity
import com.liyifan.oneframe.OneFrameApplication
import com.liyifan.oneframe.R
import com.liyifan.oneframe.domain.PlaybackResumePolicy
import com.liyifan.oneframe.domain.TilePlaybackIcon
import com.liyifan.oneframe.domain.TilePlaybackState
import com.liyifan.oneframe.domain.TileStatePolicy
import com.liyifan.oneframe.playback.PlaybackService
import com.liyifan.oneframe.util.AppLog

class PlaybackTileService : TileService() {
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
                } else if (PlaybackService.ensureRunning(this)) {
                    try {
                        player.play()
                    } catch (error: RuntimeException) {
                        AppLog.w(TAG, "磁贴继续播放失败", error)
                        showPlaybackFailure()
                    }
                } else {
                    openMainActivity()
                }
            }

            TilePlaybackState.OPEN_APP -> openMainActivity()
        }
        refreshTile()
    }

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
        val player = enginePlayer()
        val isPlaying = runCatching { player?.isPlaying == true }
            .onFailure { AppLog.w(TAG, "读取播放状态失败", it) }
            .getOrDefault(false)
        val hasMedia = runCatching { (player?.mediaItemCount ?: 0) > 0 }
            .onFailure { AppLog.w(TAG, "读取已加载媒体数量失败", it) }
            .getOrDefault(false)
        return TileStatePolicy.resolveTileState(isPlaying = isPlaying, hasMedia = hasMedia)
    }

    private fun enginePlayer(): Player? {
        val application = application as? OneFrameApplication ?: return null
        return runCatching { application.container.playbackEngine.player }
            .onFailure { AppLog.w(TAG, "获取播放器失败", it) }
            .getOrNull()
    }

    private fun labelFor(state: TilePlaybackState): String {
        val localized = runCatching { getString(labelResId(state)) }
            .onFailure { AppLog.w(TAG, "读取磁贴本地化文案失败 state=$state", it) }
            .getOrNull()
        return TileStatePolicy.label(state, localized)
    }

    private fun contentDescriptionFor(state: TilePlaybackState, label: String): String = when (state) {
        TilePlaybackState.OPEN_APP -> runCatching {
            getString(R.string.tile_state_open_app_description)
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
            Toast.makeText(this, R.string.tile_playback_failed, Toast.LENGTH_SHORT).show()
        }.onFailure { AppLog.w(TAG, "显示磁贴失败提示失败", it) }
    }

    @SuppressLint("StartActivityAndCollapseDeprecated")
    private fun openMainActivity() {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_SINGLE_TOP or
                Intent.FLAG_ACTIVITY_CLEAR_TOP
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
