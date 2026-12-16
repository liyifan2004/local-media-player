/*
[INPUT]: 依赖 android.app.PendingIntent、android.content.Intent、android.graphics.drawable.Icon、android.os.Build、android.service.quicksettings.Tile/TileService、Media3 Player/Player.Listener；依赖同包外的 MainActivity、OneFrameApplication、R（tile_* 字符串与 ic_tile_playback）、domain.TileStatePolicy/TilePlaybackState
[OUTPUT]: 导出 PlaybackTileService（快速设置磁贴：展示播放/暂停/无媒体状态，点击控制应用级 PlaybackEngine player 播放或暂停，无媒体时打开 MainActivity 选择媒体）
[POS]: system 子包的唯一快速设置磁贴入口。AndroidManifest 注册 BIND_QUICK_SETTINGS_TILE 权限服务；onStartListening 读取应用级 ExoPlayer 的 isPlaying 与 mediaItemCount 经 TileStatePolicy 解析状态并刷新磁贴，同时挂载短暂 Player.Listener 响应面板打开期间的播放变化，onStopListening/onDestroy 解除监听；点击后刷新状态，API 34+ 使用 PendingIntent 版 startActivityAndCollapse，低版本使用 Intent 版。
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
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import com.liyifan.oneframe.MainActivity
import com.liyifan.oneframe.OneFrameApplication
import com.liyifan.oneframe.R
import com.liyifan.oneframe.domain.TilePlaybackState
import com.liyifan.oneframe.domain.TileStatePolicy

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
            TilePlaybackState.PAUSE -> runCatching { enginePlayer()?.pause() }
            TilePlaybackState.PLAY -> runCatching { enginePlayer()?.play() }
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
            tile.icon = Icon.createWithResource(this, R.drawable.ic_tile_playback)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                tile.stateDescription = contentDescriptionFor(state, label)
            }
            tile.updateTile()
        }
    }

    private fun currentState(): TilePlaybackState {
        val player = enginePlayer()
        val isPlaying = runCatching { player?.isPlaying == true }.getOrDefault(false)
        val hasMedia = runCatching { (player?.mediaItemCount ?: 0) > 0 }.getOrDefault(false)
        return TileStatePolicy.resolveTileState(isPlaying = isPlaying, hasMedia = hasMedia)
    }

    private fun enginePlayer(): Player? {
        val application = application as? OneFrameApplication ?: return null
        return runCatching { application.container.playbackEngine.player }.getOrNull()
    }

    private fun labelFor(state: TilePlaybackState): String {
        val localized = runCatching { getString(labelResId(state)) }.getOrNull()
        return TileStatePolicy.label(state, localized)
    }

    private fun contentDescriptionFor(state: TilePlaybackState, label: String): String = when (state) {
        TilePlaybackState.OPEN_APP -> runCatching {
            getString(R.string.tile_state_open_app_description)
        }.getOrDefault(label)
        else -> label
    }

    private fun labelResId(state: TilePlaybackState): Int = when (state) {
        TilePlaybackState.PLAY -> R.string.tile_state_play
        TilePlaybackState.PAUSE -> R.string.tile_state_pause
        TilePlaybackState.OPEN_APP -> R.string.tile_state_open_app
    }

    @SuppressLint("StartActivityAndCollapseDeprecated")
    private fun openMainActivity() {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_SINGLE_TOP or
                Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        runCatching {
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
        }
    }

    private fun attachPlayerListener() {
        detachPlayerListener()
        val player = enginePlayer() ?: return
        runCatching { player.addListener(playerListener) }.onSuccess {
            listenedPlayer = player
        }
    }

    private fun detachPlayerListener() {
        val player = listenedPlayer ?: return
        listenedPlayer = null
        runCatching { player.removeListener(playerListener) }
    }

    companion object {
        private const val REQUEST_OPEN_APP = 2
    }
}
