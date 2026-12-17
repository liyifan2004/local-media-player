/*
[INPUT]: 依赖 Media3 Player、data.AppSettingsRepository、data.MediaItemEntity、domain（IncognitoPolicy、PlaybackSpeedPolicy、SpeedScopePolicy）、playback.PlaybackEngine 与同包 PlayerAutoAdvanceController、PlayerUiState、resetTrackSelection、applyTrackLanguagePreferences
[OUTPUT]: 导出 internal PlayerBackgroundPlaybackController（setForegroundEndHandler/release；监听共享 ExoPlayer STATE_ENDED，前台处理器存在时转交播放页 UI，否则按实时设置与 ViewModel 队列执行自动连播/单曲重播并立即准备引擎）
[POS]: ui/player 的后台播放结束协调器。由 PlayerViewModel 在持有引擎与设置仓库时创建并随 ViewModel 存活，不依赖 PlayerScreen 组合；离开播放页到设置/目录后仍执行播完自动连播，回到播放页或配置重建时复用同一引擎准备结果；切集与重播通过已处理的 playRequestId 与前台请求区分。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import androidx.media3.common.Player
import com.liyifan.oneframe.domain.AppSettings
import com.liyifan.oneframe.data.AppSettingsRepository
import com.liyifan.oneframe.data.MediaItemEntity
import com.liyifan.oneframe.domain.IncognitoPolicy
import com.liyifan.oneframe.domain.PlaybackSpeedPolicy
import com.liyifan.oneframe.domain.SpeedScopePolicy
import com.liyifan.oneframe.playback.PlaybackEngine

internal class PlayerBackgroundPlaybackController(
    private val engine: PlaybackEngine,
    private val settingsRepository: AppSettingsRepository,
    private val currentState: () -> PlayerUiState,
    private val persistEndedProgress: (MediaItemEntity, Long) -> Unit,
    private val playIndex: (Int) -> Unit,
    private val replayCurrent: (Boolean) -> Unit,
    private val markPlayRequestHandled: (Int) -> Unit,
) {
    private val player = engine.player
    @Volatile
    private var foregroundEndHandler: (() -> Unit)? = null

    private val listener = object : Player.Listener {
        override fun onPlaybackStateChanged(playbackState: Int) {
            if (playbackState == Player.STATE_ENDED) {
                handlePlaybackEnded()
            }
        }
    }

    init {
        player.addListener(listener)
    }

    fun setForegroundEndHandler(handler: (() -> Unit)?) {
        foregroundEndHandler = handler
    }

    fun release() {
        foregroundEndHandler = null
        player.removeListener(listener)
    }

    private fun handlePlaybackEnded() {
        val handler = foregroundEndHandler
        if (handler != null) {
            handler()
            return
        }
        val autoAdvance = PlayerAutoAdvanceController(
            currentState = currentState,
            currentSettings = { settingsRepository.settings.value },
            persistEndedProgress = {
                val liveSettings = settingsRepository.settings.value
                if (IncognitoPolicy.shouldPersistProgress(liveSettings.incognitoPlayback)) {
                    val item = currentState().item
                    val durationMs = player.duration.takeIf { it > 0L } ?: item?.durationMs ?: 0L
                    if (item != null && durationMs > 0L) {
                        persistEndedProgress(item, durationMs)
                    }
                }
            },
            playIndex = playIndex,
            replayCurrent = { persist -> replayCurrent(persist) },
            prepareItem = ::prepareItemForBackgroundAutoAdvance,
            showEnded = {},
        )
        autoAdvance.onPlaybackEnded(endedBySleepTimer = false)
    }

    /** 不依赖界面重组，直接将下一条媒体交给共享引擎准备并播放。 */
    private fun prepareItemForBackgroundAutoAdvance(
        item: MediaItemEntity,
        startPositionMs: Long,
        playRequestId: Int,
        liveSettings: AppSettings,
    ) {
        val nextSpeed = SpeedScopePolicy.speedForNewMedia(
            liveSettings.speedScope,
            liveSettings.rememberedSpeed,
        )
        engine.clearExternalSubtitleForNextItem()
        resetTrackSelection(player)
        applyTrackLanguagePreferences(
            player = player,
            preferredAudioLanguage = liveSettings.preferredAudioLanguage,
            preferredSubtitleLanguage = liveSettings.preferredSubtitleLanguage,
        )
        engine.prepareAndPlay(
            uri = item.uri,
            startPositionMs = startPositionMs.coerceAtLeast(0L),
            speed = PlaybackSpeedPolicy.effectiveSpeed(nextSpeed, false),
            title = item.title,
            displayTitle = item.title,
            mediaId = item.id,
        )
        markPlayRequestHandled(playRequestId)
    }
}
