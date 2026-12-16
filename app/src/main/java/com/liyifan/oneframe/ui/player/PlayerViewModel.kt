/*
[INPUT]: 依赖 androidx.lifecycle.ViewModel、kotlinx.coroutines；依赖 data.MediaRepository、MediaItemEntity；依赖 domain.PlaybackResumePolicy、PlaybackQueuePolicy、RepeatMode、NaturalOrder
[OUTPUT]: 导出 PlayerViewModel（构造参数含可选 resumeRewindMs 续播回退毫秒数；replayCurrent 可传 persistProgress 控制是否写入进度）与 PlayerUiState（含 repeatMode、hasPrevious/hasNext）
[POS]: ui/player 的状态持有者。按 id 加载条目及同目录同类型的兄弟队列（自然排序），经 PlaybackQueuePolicy 解析用户手动上一个/下一个与循环模式下的边界，管理重播切换与各自的续播起点（经 PlaybackResumePolicy.startPositionMs 应用续播回退），接收播放器上报并落盘进度；无痕播放时由调用方传入 persistProgress=false 跳过重播进度归零写入。不持有 ExoPlayer 实例。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.player

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.liyifan.oneframe.data.MediaItemEntity
import com.liyifan.oneframe.data.MediaRepository
import com.liyifan.oneframe.domain.NaturalOrder
import com.liyifan.oneframe.domain.PlaybackQueuePolicy
import com.liyifan.oneframe.domain.PlaybackResumePolicy
import com.liyifan.oneframe.domain.RepeatMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PlayerUiState(
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val item: MediaItemEntity? = null,
    val siblings: List<MediaItemEntity> = emptyList(),
    val currentIndex: Int = 0,
    val startPositionMs: Long = 0L,
    val playRequestId: Int = 0,
    val repeatMode: RepeatMode = RepeatMode.OFF,
) {
    val hasPrevious: Boolean
        get() = PlaybackQueuePolicy.resolvePreviousIndex(
            currentIndex = currentIndex,
            size = siblings.size,
            repeatMode = repeatMode,
        ) != null
    val hasNext: Boolean
        get() = PlaybackQueuePolicy.resolveNextIndex(
            currentIndex = currentIndex,
            size = siblings.size,
            repeatMode = repeatMode,
            userInitiated = true,
        ) != null
    val nextItem: MediaItemEntity? get() = siblings.getOrNull(currentIndex + 1)
    val previousItem: MediaItemEntity? get() = siblings.getOrNull(currentIndex - 1)
}

class PlayerViewModel(
    private val repository: MediaRepository,
    private val mediaId: Long,
    private val resumeRewindMs: Long = 0L,
) : ViewModel() {
    private val _uiState = MutableStateFlow(PlayerUiState())
    val uiState: StateFlow<PlayerUiState> = _uiState.asStateFlow()

    /** 本次播放页会话内每个条目的最新位置，避免切换剧集时读到尚未落库的旧进度。 */
    private val latestPositions = mutableMapOf<Long, Long>()

    init {
        viewModelScope.launch {
            val item = runCatching { repository.getItemById(mediaId) }.getOrNull()
            if (item == null) {
                _uiState.value = PlayerUiState(
                    isLoading = false,
                    errorMessage = "媒体不存在，可能已从媒体库移除",
                )
                return@launch
            }
            val rawSiblings = runCatching { repository.getSiblings(item) }.getOrDefault(emptyList())
            val siblings = (if (rawSiblings.any { it.id == item.id } || rawSiblings.isEmpty()) {
                rawSiblings
            } else {
                rawSiblings + item
            }).sortedWith { first, second ->
                val nameComparison = NaturalOrder.compare(first.fileName, second.fileName)
                if (nameComparison != 0) nameComparison else first.id.compareTo(second.id)
            }
            val index = siblings.indexOfFirst { it.id == item.id }.coerceAtLeast(0)
            val current = siblings.getOrNull(index) ?: item
            _uiState.value = PlayerUiState(
                isLoading = false,
                item = current,
                siblings = siblings,
                currentIndex = index,
                startPositionMs = PlaybackResumePolicy.startPositionMs(
                    current.positionMs,
                    current.durationMs,
                    resumeRewindMs,
                ),
                playRequestId = 0,
            )
        }
    }

    /** 播放器上报当前位置；durationMs 未知（<= 0）时忽略本次上报。 */
    fun recordPosition(positionMs: Long, durationMs: Long) {
        val current = _uiState.value.item ?: return
        if (durationMs <= 0L) return
        val persistable = PlaybackResumePolicy.persistablePositionMs(positionMs, durationMs)
        latestPositions[current.id] = persistable
        repository.saveProgressInBackground(current.id, persistable)
    }

    fun setRepeatMode(mode: RepeatMode) {
        _uiState.update { it.copy(repeatMode = mode) }
    }

    fun playNext() {
        val state = _uiState.value
        val nextIndex = PlaybackQueuePolicy.resolveNextIndex(
            currentIndex = state.currentIndex,
            size = state.siblings.size,
            repeatMode = state.repeatMode,
            userInitiated = true,
        ) ?: return
        switchToIndex(nextIndex)
    }

    fun playPrevious() {
        val state = _uiState.value
        val previousIndex = PlaybackQueuePolicy.resolvePreviousIndex(
            currentIndex = state.currentIndex,
            size = state.siblings.size,
            repeatMode = state.repeatMode,
        ) ?: return
        switchToIndex(previousIndex)
    }

    /** 队列弹层点击条目时切换到指定索引；越界忽略。 */
    fun playIndex(index: Int) {
        switchToIndex(index)
    }

    fun replayCurrent(persistProgress: Boolean = true) {
        val current = _uiState.value.item ?: return
        if (persistProgress) {
            latestPositions[current.id] = 0L
            repository.saveProgressInBackground(current.id, 0L)
        }
        _uiState.update {
            it.copy(
                startPositionMs = 0L,
                playRequestId = it.playRequestId + 1,
            )
        }
    }

    private fun switchToIndex(index: Int) {
        val state = _uiState.value
        if (index !in state.siblings.indices) return
        val target = state.siblings[index]
        val savedPosition = latestPositions[target.id] ?: target.positionMs
        _uiState.update {
            it.copy(
                item = target,
                currentIndex = index,
                startPositionMs = PlaybackResumePolicy.startPositionMs(
                    savedPosition,
                    target.durationMs,
                    resumeRewindMs,
                ),
                playRequestId = it.playRequestId + 1,
                errorMessage = null,
            )
        }
    }

    companion object {
        fun factory(
            repository: MediaRepository,
            mediaId: Long,
            resumeRewindMs: Long = 0L,
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer { PlayerViewModel(repository, mediaId, resumeRewindMs) }
        }
    }
}
