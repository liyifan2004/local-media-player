/*
[INPUT]: 依赖 domain（AppSettings、IncognitoPolicy、PlaybackEndAction、PlaybackQueuePolicy）与同包 PlayerUiState；依赖 data.MediaItemEntity
[OUTPUT]: 导出 PlayerAutoAdvanceController（播完自动下一集/单曲重播/显示结束态的实时状态驱动决策，并同步触发引擎立即准备下一媒体）
[POS]: ui/player 的后台自动连播决策器。PlayerScreenActions 在播放结束时调用；所有判断读取 ViewModel 与设置仓库的实时状态而非 Compose 快照，即使界面停止重组或息屏也能立即准备下一条。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import com.liyifan.oneframe.data.MediaItemEntity
import com.liyifan.oneframe.domain.AppSettings
import com.liyifan.oneframe.domain.IncognitoPolicy
import com.liyifan.oneframe.domain.PlaybackEndAction
import com.liyifan.oneframe.domain.PlaybackQueuePolicy

internal class PlayerAutoAdvanceController(
    private val currentState: () -> PlayerUiState,
    private val currentSettings: () -> AppSettings,
    private val persistEndedProgress: () -> Unit,
    private val playIndex: (Int) -> Unit,
    private val replayCurrent: (Boolean) -> Unit,
    private val prepareItem: (MediaItemEntity, Long, Int, AppSettings) -> Unit,
    private val showEnded: () -> Unit,
) {
    fun onPlaybackEnded(endedBySleepTimer: Boolean) {
        persistEndedProgress()
        if (endedBySleepTimer) {
            showEnded()
            return
        }
        val liveState = currentState()
        val liveSettings = currentSettings()
        val action = PlaybackQueuePolicy.resolveEndAction(
            currentIndex = liveState.currentIndex,
            size = liveState.siblings.size,
            repeatMode = liveState.repeatMode,
            autoPlayNext = liveSettings.autoPlayNext,
        )
        when (action) {
            PlaybackEndAction.SHOW_ENDED -> showEnded()
            PlaybackEndAction.REPLAY_CURRENT -> replayAndPrepare(liveSettings)
            PlaybackEndAction.ADVANCE -> {
                val nextIndex = PlaybackQueuePolicy.resolveNextIndex(
                    currentIndex = liveState.currentIndex,
                    size = liveState.siblings.size,
                    repeatMode = liveState.repeatMode,
                    userInitiated = false,
                )
                when {
                    nextIndex == null -> showEnded()
                    nextIndex == liveState.currentIndex -> replayAndPrepare(liveSettings)
                    else -> {
                        playIndex(nextIndex)
                        prepareCurrentFromLiveState()
                    }
                }
            }
        }
    }

    private fun replayAndPrepare(settings: AppSettings) {
        replayCurrent(IncognitoPolicy.shouldPersistProgress(settings.incognitoPlayback))
        prepareCurrentFromLiveState()
    }

    private fun prepareCurrentFromLiveState() {
        val updatedState = currentState()
        val nextItem = updatedState.item ?: return
        prepareItem(
            nextItem,
            updatedState.startPositionMs.coerceAtLeast(0L),
            updatedState.playRequestId,
            currentSettings(),
        )
    }
}
