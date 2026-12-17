/*
[INPUT]: 依赖 androidx.lifecycle.ViewModel、kotlinx.coroutines；依赖 data.MediaRepository、MediaItemEntity；依赖 domain.PlaybackResumePolicy、PlaybackQueuePolicy、QueueRemovalResult、QueueRestoreResult、PlaybackShufflePolicy、QueuePlaybackPolicy、RepeatMode、NaturalOrder、MediaType；依赖同包 PlaybackQueueHandoff、ExternalMediaHandoff、ExternalMediaRequest、EXTERNAL_MEDIA_ID、externalMediaItemId、isExternalMediaId
[OUTPUT]: 导出 PlayerViewModel（含 sessionResumePositionMs 会话内最近位置；构造参数含可选 resumeRewindMs 续播回退毫秒数；replayCurrent 可传 persistProgress 控制是否写入进度；retryCurrent 原位重新准备当前媒体且不写进度；toggleShuffle/setShuffle 切换随机播放；removeQueueIndex 从当前播放队列移除条目并记录撤销；undoQueueRemoval 恢复最近一次被移除条目）、PlayerUiState（含重复模式 repeatMode、shuffleEnabled、可撤销移除记录 undoQueueRemoval、hasPrevious/hasNext、结构化加载错误 loadError 与兼容字段 errorMessage）、QueueUndo（item、removedIndex、originalIndex）与 PlayerLoadError（MEDIA_NOT_FOUND、EXTERNAL_MEDIA_MISSING）
[POS]: ui/player 的状态持有者。mediaId 为外部媒体 id（isExternalMediaId，即负值）时同步消费一次 ExternalMediaHandoff（清空残留 PlaybackQueueHandoff），按顺序为每个条目构造外部媒体临时实体（id = externalMediaItemId(index)，folderId = -1）并作为兄弟队列，按 request.startIndex 定位当前条目（网络直链为单条目，系统多文件分享为完整队列），交接为空或列表为空写入 loadError=EXTERNAL_MEDIA_MISSING，id 非正时不写进度与最近播放，切换条目仍用当前 siblings 顺序且每条目唯一负值 id，重播仍按 startPositionMs=0 重新准备。普通初始化时同步消费一次 PlaybackQueueHandoff 队列：若队列经 QueuePlaybackPolicy 解析出当前起始媒体，则按队列顺序逐个取库构建混合类型播放队列（缺失条目跳过），起始索引指向当前媒体；交接为空、不含当前媒体或目标加载失败时回退按 id 加载条目及同目录同类型兄弟队列（自然排序）。条目不存在时写入 loadError=MEDIA_NOT_FOUND（不写中文文案，由 PlayerRoute 按资源展示）。私有持有 originalSiblings 原始顺序，经 PlaybackShufflePolicy 在开启随机播放时保留当前条目位置洗牌其余条目（不改 item/startPositionMs/playRequestId），关闭时按当前条目 id 恢复原始队列与下标；切换队列条目始终使用当前 siblings 播放顺序。removeQueueIndex 经 PlaybackQueuePolicy.removeQueueItem 校验后移除 siblings 指定索引并按结果调整 currentIndex，同步从 originalSiblings 移除同 id 条目，记录最近一次移除的 QueueUndo（被移除条目、当前队列下标与原始队列下标）覆盖旧记录，保持 item/startPositionMs/playRequestId 不变且不触碰数据库；无效索引、当前项或单条目队列忽略且不覆盖既有撤销记录。undoQueueRemoval 经 PlaybackQueuePolicy.restoreQueueItem 将记录条目插回 siblings（当前随机播放开启用 removedIndex，否则用 originalIndex，均夹取到队列长度）并把 currentIndex 调整到恢复后的当前项，同步按 originalIndex 插回 originalSiblings，已有同 id 时只清空记录，恢复后清空撤销记录且不重新准备当前播放；撤销记录与队列同生命周期，切集不清理、队列重建（初始加载/外部队列）归空。经 PlaybackQueuePolicy 解析用户手动上一个/下一个与循环模式下的边界，管理重播切换、错误原位重试（沿用当前条目的会话内最近位置或 state.startPositionMs 并经 PlaybackResumePolicy 计算续播起点）与各自的续播起点（经 PlaybackResumePolicy.startPositionMs 应用续播回退），接收播放器上报并落盘进度；无痕播放时由调用方传入 persistProgress=false 跳过重播进度归零写入。不持有 ExoPlayer 实例。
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
    @Suppress("UNUSED_PARAMETER")
    fun retryCurrent(persistProgress: Boolean = false) {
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
