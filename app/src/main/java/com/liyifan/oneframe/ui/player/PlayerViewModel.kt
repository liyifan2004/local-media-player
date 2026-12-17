/*
[INPUT]: 依赖 androidx.lifecycle.ViewModel、kotlinx.coroutines；依赖 data.MediaRepository、MediaItemEntity；依赖 domain.PlaybackResumePolicy、PlaybackQueuePolicy、QueueRemovalResult、QueueRestoreResult、PlaybackShufflePolicy、QueuePlaybackPolicy、RepeatMode、NaturalOrder、MediaType；依赖同包 PlaybackQueueHandoff、ExternalMediaHandoff、ExternalMediaRequest、EXTERNAL_MEDIA_ID、externalMediaItemId、isExternalMediaId
[OUTPUT]: 导出 PlayerViewModel（含 sessionResumePositionMs、resumeRewindMs、replayCurrent(persistProgress)、retryCurrent、retryLoad、toggleShuffle/setShuffle、removeQueueIndex、undoQueueRemoval）、PlayerUiState（hasPrevious/hasNext 以 NONE 线程安全 lazy 缓存）、QueueUndo 与 PlayerLoadError
[POS]: ui/player 的状态持有者。mediaId 为负值时消费 ExternalMediaHandoff 构造外部队列，否则经 loadInternalMedia 消费 PlaybackQueueHandoff 整队列并回退同目录同类型兄弟队列；retryLoad 对内部媒体重置 Loading 后重新查库重建队列（外部媒体交接已消费不重试）；管理原始顺序、随机洗牌、移除/撤销、重复模式与重播/重试起点；hasPrevious/hasNext 惰性缓存；不持有 ExoPlayer 实例。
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
import com.liyifan.oneframe.domain.PlaybackShufflePolicy
import com.liyifan.oneframe.domain.QueuePlaybackPolicy
import com.liyifan.oneframe.domain.QueueRemovalResult
import com.liyifan.oneframe.domain.QueueRestoreResult
import com.liyifan.oneframe.domain.RepeatMode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** 播放页媒体加载失败类别；UI 层经字符串资源映射为当前语言的提示文案。 */
enum class PlayerLoadError {
    MEDIA_NOT_FOUND,
    EXTERNAL_MEDIA_MISSING,
}

/** 最近一次从队列移除的条目与它在当前队列、原始队列中的下标，用于撤销恢复。 */
data class QueueUndo(
    val item: MediaItemEntity,
    val removedIndex: Int,
    val originalIndex: Int,
)

data class PlayerUiState(
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val loadError: PlayerLoadError? = null,
    val item: MediaItemEntity? = null,
    val siblings: List<MediaItemEntity> = emptyList(),
    val currentIndex: Int = 0,
    val startPositionMs: Long = 0L,
    val playRequestId: Int = 0,
    val repeatMode: RepeatMode = RepeatMode.OFF,
    val shuffleEnabled: Boolean = false,
    val undoQueueRemoval: QueueUndo? = null,
) {
    val hasPrevious: Boolean by lazy(LazyThreadSafetyMode.NONE) {
        PlaybackQueuePolicy.resolvePreviousIndex(
            currentIndex = currentIndex,
            size = siblings.size,
            repeatMode = repeatMode,
        ) != null
    }
    val hasNext: Boolean by lazy(LazyThreadSafetyMode.NONE) {
        PlaybackQueuePolicy.resolveNextIndex(
            currentIndex = currentIndex,
            size = siblings.size,
            repeatMode = repeatMode,
            userInitiated = true,
        ) != null
    }
    val nextItem: MediaItemEntity? get() = siblings.getOrNull(currentIndex + 1)
    val previousItem: MediaItemEntity? get() = siblings.getOrNull(currentIndex - 1)
}

private data class HandoffQueue(
    val siblings: List<MediaItemEntity>,
    val index: Int,
)

class PlayerViewModel(
    private val repository: MediaRepository,
    private val mediaId: Long,
    private val resumeRewindMs: Long = 0L,
) : ViewModel() {
    private val _uiState = MutableStateFlow(PlayerUiState())
    val uiState: StateFlow<PlayerUiState> = _uiState.asStateFlow()

    /** 本次播放页会话内每个条目的最新位置，避免切换剧集时读到尚未落库的旧进度。 */
    private val latestPositions = mutableMapOf<Long, Long>()

    /** 首次加载完成后的原始队列顺序，关闭随机播放时用于恢复。 */
    private var originalSiblings: List<MediaItemEntity> = emptyList()

    init {
        if (isExternalMediaId(mediaId)) {
            loadExternalMedia()
        } else {
            loadInternalMedia()
        }
    }

    /** 媒体加载失败后重新查询媒体库并重建队列；外部媒体交接已消费，无法重试。 */
    fun retryLoad() {
        if (isExternalMediaId(mediaId)) return
        _uiState.value = PlayerUiState(isLoading = true)
        loadInternalMedia()
    }

    private fun loadInternalMedia() {
        // 在协程启动前同步消费，确保队列只被本次播放页初始化取走一次。
        val pendingQueue = PlaybackQueueHandoff.consume()
        viewModelScope.launch {
            val handoffQueue = pendingQueue?.let { loadHandoffQueue(it) }
            if (handoffQueue != null) {
                originalSiblings = handoffQueue.siblings
                val current = handoffQueue.siblings[handoffQueue.index]
                _uiState.value = PlayerUiState(
                    isLoading = false,
                    item = current,
                    siblings = handoffQueue.siblings,
                    currentIndex = handoffQueue.index,
                    startPositionMs = PlaybackResumePolicy.startPositionMs(
                        current.positionMs,
                        current.durationMs,
                        resumeRewindMs,
                    ),
                    playRequestId = 0,
                )
            } else {
                loadSiblingQueue()
            }
        }
    }

    /** 外部媒体（网络直链或系统打开/分享的本地文件队列）：同步消费一次性交接构造临时状态，不访问媒体库数据库。 */
    private fun loadExternalMedia() {
        PlaybackQueueHandoff.clear()
        val request = ExternalMediaHandoff.consume()
        if (request == null || request.items.isEmpty()) {
            _uiState.value = PlayerUiState(
                isLoading = false,
                loadError = PlayerLoadError.EXTERNAL_MEDIA_MISSING,
            )
            return
        }
        val siblings = request.items.mapIndexed { index, external ->
            MediaItemEntity(
                id = externalMediaItemId(index),
                folderId = -1L,
                uri = external.uri,
                title = external.title,
                fileName = external.title,
                mediaType = external.mediaType,
                durationMs = 0L,
                sizeBytes = 0L,
                relativePath = "",
                parentPath = "",
                addedAt = 0L,
            )
        }
        val startIndex = request.startIndex.coerceIn(0, siblings.lastIndex)
        originalSiblings = siblings
        _uiState.value = PlayerUiState(
            isLoading = false,
            item = siblings[startIndex],
            siblings = siblings,
            currentIndex = startIndex,
            startPositionMs = 0L,
            playRequestId = 0,
        )
    }

    /** 按交接队列顺序加载条目；缺失条目跳过，当前媒体不在队列或未成功加载时返回 null 以回退兄弟队列。 */
    private suspend fun loadHandoffQueue(
        pending: PlaybackQueueHandoff.PendingQueue,
    ): HandoffQueue? {
        val order = QueuePlaybackPolicy.buildPlayOrder(pending.mediaIds, shuffle = false)
        val startId = QueuePlaybackPolicy.resolveInitialMediaId(
            playOrder = order,
            requestedMediaId = mediaId,
            initialMediaId = pending.initialMediaId,
        ) ?: return null
        val loaded = mutableListOf<MediaItemEntity>()
        for (id in order) {
            val item = findItem(id) ?: continue
            loaded += item
        }
        val startIndex = QueuePlaybackPolicy.initialIndexOf(loaded.map { it.id }, startId)
        if (startIndex < 0) return null
        return HandoffQueue(siblings = loaded, index = startIndex)
    }

    /** 回退加载：按 mediaId 取条目，并以同目录同类型兄弟条目自然序作为队列。 */
    private suspend fun loadSiblingQueue() {
        val item = findItem(mediaId)
        if (item == null) {
            _uiState.value = PlayerUiState(
                isLoading = false,
                loadError = PlayerLoadError.MEDIA_NOT_FOUND,
            )
            return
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
        originalSiblings = siblings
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

    private suspend fun findItem(id: Long): MediaItemEntity? = try {
        repository.getItemById(id)
    } catch (cancellation: CancellationException) {
        throw cancellation
    } catch (_: Exception) {
        null
    }

    /** 本次播放页会话内该条目最近位置（离开后返回时恢复播放位置使用）。 */
    fun sessionResumePositionMs(itemId: Long): Long? = latestPositions[itemId]

    /** 播放器上报当前位置；durationMs 未知（<= 0）时忽略本次上报。 */
    fun recordPosition(positionMs: Long, durationMs: Long) {
        val current = _uiState.value.item ?: return
        recordPositionForItem(current.id, positionMs, durationMs)
    }

    /** 按播放源条目 id 落盘进度，避免切集瞬间把旧播放源进度写入新条目。 */
    fun recordPositionForItem(sourceItemId: Long, positionMs: Long, durationMs: Long) {
        if (sourceItemId == 0L) return
        if (durationMs <= 0L) return
        val persistable = PlaybackResumePolicy.persistablePositionMs(positionMs, durationMs)
        latestPositions[sourceItemId] = persistable
        if (sourceItemId > 0L) {
            repository.saveProgressInBackground(sourceItemId, persistable)
        }
    }

    fun setRepeatMode(mode: RepeatMode) {
        _uiState.update { it.copy(repeatMode = mode) }
    }

    fun toggleShuffle() {
        setShuffle(!_uiState.value.shuffleEnabled)
    }

    /**
     * 开启：保留当前条目原索引位置，仅洗牌其余条目，不改 item/startPositionMs/playRequestId。
     * 关闭：恢复原始队列顺序，并把 currentIndex 定位到当前条目在原始队列中的下标。
     */
    fun setShuffle(enabled: Boolean) {
        val state = _uiState.value
        if (state.shuffleEnabled == enabled) return
        if (enabled) {
            if (originalSiblings.isEmpty()) return
            val shuffled = PlaybackShufflePolicy.shuffleRemaining(
                items = state.siblings,
                currentIndex = state.currentIndex,
            )
            _uiState.update {
                it.copy(
                    siblings = shuffled,
                    currentIndex = state.currentIndex,
                    shuffleEnabled = true,
                )
            }
        } else {
            val original = originalSiblings
            if (original.isEmpty()) {
                _uiState.update { it.copy(shuffleEnabled = false) }
                return
            }
            val currentId = state.item?.id
            val foundIndex = if (currentId != null) {
                PlaybackShufflePolicy.originalIndexOf(original, currentId) { it.id }
            } else {
                -1
            }
            val restoredIndex = if (foundIndex >= 0) {
                foundIndex
            } else {
                state.currentIndex.coerceIn(0, original.lastIndex)
            }
            _uiState.update {
                it.copy(
                    siblings = original,
                    currentIndex = restoredIndex,
                    shuffleEnabled = false,
                )
            }
        }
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

    /**
     * 从当前播放队列移除指定索引的条目（仅影响本次会话队列，不改数据库）。
     * 经 PlaybackQueuePolicy.removeQueueItem 校验：越界、当前项、队列只剩一项等无效调用直接忽略且不覆盖撤销记录。
     * 移除后保持 item/startPositionMs/playRequestId/repeatMode/shuffleEnabled 不变，不重新准备当前播放；
     * 同步从 originalSiblings 移除同 id 条目，关闭随机播放恢复原始队列时不再包含被移除项；
     * 成功移除时记录最近一次 QueueUndo 供 undoQueueRemoval 恢复。
     */
    fun removeQueueIndex(index: Int) {
        val state = _uiState.value
        val result = PlaybackQueuePolicy.removeQueueItem(
            currentIndex = state.currentIndex,
            size = state.siblings.size,
            removeIndex = index,
        )
        if (result !is QueueRemovalResult.Removed) return
        val removedItem = state.siblings[index]
        val removedId = removedItem.id
        val updatedSiblings = state.siblings.toMutableList().also { it.removeAt(index) }
        val originalIndex = PlaybackShufflePolicy.originalIndexOf(
            originalItems = originalSiblings,
            currentItemId = removedId,
            idOf = { it.id },
        )
        val recordedOriginalIndex = if (originalIndex >= 0) originalIndex else index
        if (originalIndex >= 0) {
            originalSiblings = originalSiblings.toMutableList().also { it.removeAt(originalIndex) }
        }
        _uiState.update {
            it.copy(
                siblings = updatedSiblings,
                currentIndex = result.newCurrentIndex,
                undoQueueRemoval = QueueUndo(
                    item = removedItem,
                    removedIndex = index,
                    originalIndex = recordedOriginalIndex,
                ),
            )
        }
    }

    /**
     * 撤销最近一次队列移除：把记录条目插回 siblings 与 originalSiblings 并保持当前播放不变。
     * 无记录或条目已存在于 siblings 时仅清空记录（后者不重复插入）。
     * 插入位置：随机播放开启用移除时的队列下标，否则用原始队列下标，经 PlaybackQueuePolicy.restoreQueueItem 夹取并调整 currentIndex。
     * 恢复后清空撤销记录；重复调用无效果。
     */
    fun undoQueueRemoval() {
        val state = _uiState.value
        val undo = state.undoQueueRemoval ?: return
        if (state.siblings.any { it.id == undo.item.id }) {
            _uiState.update { it.copy(undoQueueRemoval = null) }
            return
        }
        val insertionIndex = if (state.shuffleEnabled) undo.removedIndex else undo.originalIndex
        val result = PlaybackQueuePolicy.restoreQueueItem(
            currentIndex = state.currentIndex,
            size = state.siblings.size,
            restoredIndex = insertionIndex,
        )
        if (result !is QueueRestoreResult.Restored) return
        val restoredSiblings = state.siblings.toMutableList().also {
            it.add(result.restoredIndex, undo.item)
        }
        if (originalSiblings.none { it.id == undo.item.id }) {
            val originalInsertIndex = undo.originalIndex.coerceIn(0, originalSiblings.size)
            originalSiblings = originalSiblings.toMutableList().also {
                it.add(originalInsertIndex, undo.item)
            }
        }
        _uiState.update {
            it.copy(
                siblings = restoredSiblings,
                currentIndex = result.newCurrentIndex,
                undoQueueRemoval = null,
            )
        }
    }

    fun replayCurrent(persistProgress: Boolean = true) {
        val current = _uiState.value.item ?: return
        if (persistProgress && current.id > 0L) {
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

    /**
     * 播放错误后原位重试当前媒体：不切集、不清空也不写入进度。
     * 起点优先取本次会话内该条目最近记录的位置（经续播回退规则），否则沿用 state.startPositionMs；
     * playRequestId 递增驱动 PlayerScreen 重新 prepareAndPlay，errorMessage 归零。
     */
    fun retryCurrent() {
        val state = _uiState.value
        val current = state.item ?: return
        val latestPositionMs = latestPositions[current.id]
        val startPositionMs = if (latestPositionMs != null) {
            PlaybackResumePolicy.startPositionMs(
                latestPositionMs,
                current.durationMs,
                resumeRewindMs,
            )
        } else {
            state.startPositionMs.coerceAtLeast(0L)
        }
        _uiState.update {
            it.copy(
                startPositionMs = startPositionMs,
                playRequestId = it.playRequestId + 1,
                errorMessage = null,
                loadError = null,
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
                loadError = null,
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
