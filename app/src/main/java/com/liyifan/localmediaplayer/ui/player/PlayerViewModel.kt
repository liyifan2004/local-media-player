/*
[INPUT]: 依赖 androidx.lifecycle.ViewModel、kotlinx.coroutines；依赖 data.MediaRepository、MediaItemEntity；依赖 domain.PlaybackResumePolicy
[OUTPUT]: 导出 PlayerViewModel 与 PlayerUiState
[POS]: ui/player 的状态持有者。按 id 加载媒体条目，接收播放器上报的位置，经 PlaybackResumePolicy 过滤后写入媒体库。不持有 ExoPlayer 实例。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.localmediaplayer.ui.player

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.liyifan.localmediaplayer.data.MediaItemEntity
import com.liyifan.localmediaplayer.data.MediaRepository
import com.liyifan.localmediaplayer.domain.PlaybackResumePolicy
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface PlayerUiState {
    data object Loading : PlayerUiState
    data class Ready(val item: MediaItemEntity) : PlayerUiState
    data class Error(val message: String) : PlayerUiState
}

class PlayerViewModel(
    private val repository: MediaRepository,
    private val mediaId: Long,
) : ViewModel() {
    private val _uiState = MutableStateFlow<PlayerUiState>(PlayerUiState.Loading)
    val uiState: StateFlow<PlayerUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val item = runCatching { repository.getById(mediaId) }.getOrNull()
            _uiState.value = if (item == null) {
                PlayerUiState.Error("媒体不存在，可能已从媒体库移除")
            } else {
                PlayerUiState.Ready(item)
            }
        }
    }

    /** 播放器上报当前位置；durationMs 未知（<= 0）或非法时忽略本次上报。 */
    fun recordPosition(positionMs: Long, durationMs: Long) {
        if (durationMs <= 0L) return
        val persistable = PlaybackResumePolicy.persistablePositionMs(positionMs, durationMs)
        repository.saveProgressInBackground(mediaId, persistable)
    }

    companion object {
        fun factory(
            repository: MediaRepository,
            mediaId: Long,
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer { PlayerViewModel(repository, mediaId) }
        }
    }
}
