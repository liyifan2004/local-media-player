/*
[INPUT]: 依赖 androidx.lifecycle.ViewModel、ViewModelProvider、viewModelScope、viewmodel.initializer、viewModelFactory、kotlinx.coroutines（Job、CancellationException、launch、Flow、MutableSharedFlow、SharedFlow、asSharedFlow、MutableStateFlow、StateFlow、combine、stateIn、update）、R.string 的 history_message_* 字符串资源；依赖 data.MediaRepository、MediaItemEntity、RemovedHistoryEntry；依赖 domain（HistoryPolicy、HistoryKey、HistoryFilter、HistoryRecord、HistoryStats）；依赖同包 HistoryMessage（含 LocalizedInfo / LocalizedUndoable）、HistoryUndoSlot、historyRemovalUndoable、markWatchedResultLocalizedMessage、resetProgressResultLocalizedMessage、historyStats
[OUTPUT]: 导出 HistoryViewModel、HistoryUiState（Loading / Ready）与 HistoryEntry；HistoryViewModel 暴露 uiState、messages、setFilter、toggleFavorite、markWatched、resetProgress、removeEntry、undoRemove、clearHistory；保留纯文本常量 REMOVE_FAILED_MESSAGE、RESTORE_FAILED_MESSAGE、RESTORED_MESSAGE 供兼容
[POS]: ui/history 的状态持有者。合并观察播放历史 Flow、导入文件夹与当前筛选，用 HistoryPolicy.isEmpty / orderIds 生成去重倒序的全部 HistoryEntry，用 filter 输出当前筛选列表、用 historyStats 汇总全部记录统计摘要；提供 setFilter、toggleFavorite（写库失败发资源化 LocalizedInfo 消息）与单次消息流 messages；markWatched / resetProgress 经 repository 仅写 positionMs（不改 lastPlayedAt 与 isFavorite）并用进行中集合防重复提交，按结果显示资源化成功、时长未知或失败消息，Room Flow 自动刷新筛选与统计；clearHistory 复用 repository.clearRecentlyPlayed 只清 lastPlayedAt 保留 positionMs 并重置筛选与撤销快照；removeEntry 经 repository.removeHistoryEntry 清空单条最近播放、把快照写入最近一条 HistoryUndoSlot 并发出资源化可撤销消息（失败发移除失败资源消息）；undoRemove 调用 repository.restoreHistoryEntry 恢复原时间戳，成功清空快照并发已恢复资源消息，失败保留快照并发恢复失败资源消息，并用单任务防重复提交；消息文案由 HistoryRoute 按当前语言资源解析。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.liyifan.oneframe.R
import com.liyifan.oneframe.data.ImportedFolderEntity
import com.liyifan.oneframe.data.MediaItemEntity
import com.liyifan.oneframe.data.MediaRepository
import com.liyifan.oneframe.domain.HistoryFilter
import com.liyifan.oneframe.domain.HistoryKey
import com.liyifan.oneframe.domain.HistoryPolicy
import com.liyifan.oneframe.domain.HistoryRecord
import com.liyifan.oneframe.domain.HistoryStats
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal const val REMOVE_FAILED_MESSAGE = "移除记录失败，请重试"
internal const val RESTORE_FAILED_MESSAGE = "恢复失败，请重试"
internal const val RESTORED_MESSAGE = "已恢复播放记录"

data class HistoryEntry(
    val item: MediaItemEntity,
    val folderName: String,
)

sealed interface HistoryUiState {
    data object Loading : HistoryUiState
    data class Ready(
        val entries: List<HistoryEntry>,
        val allEntryCount: Int = entries.size,
        val stats: HistoryStats = HistoryStats(
            totalCount = entries.size,
            finishedCount = 0,
            inProgressCount = 0,
            favoriteCount = entries.count { it.item.isFavorite },
            watchedDurationMs = 0L,
        ),
        val filter: HistoryFilter = HistoryFilter.ALL,
    ) : HistoryUiState
}

class HistoryViewModel(
    private val repository: MediaRepository,
) : ViewModel() {
    private val filter = MutableStateFlow(HistoryFilter.ALL)
    private val _messages = MutableSharedFlow<HistoryMessage>(extraBufferCapacity = 8)
    private val _pendingUndo = MutableStateFlow(HistoryUndoSlot.EMPTY)
    private val inFlightRemovals = mutableSetOf<Long>()
    private val inFlightProgressUpdates = mutableSetOf<Long>()
    private var undoJob: Job? = null

    /** 一次性提示消息；页面单一收集循环展示，单次消费不重播。 */
    val messages: SharedFlow<HistoryMessage> = _messages.asSharedFlow()

    val uiState: StateFlow<HistoryUiState> =
        combine(
            repository.observeHistory(),
            repository.observeFolders(),
            filter,
        ) { items, folders, currentFilter ->
            val allEntries = buildEntries(items, folders)
            val entriesById = allEntries.associateBy { it.item.id }
            val records = allEntries.map { it.toRecord() }
            val filteredEntries = HistoryPolicy.filter(records, currentFilter)
                .mapNotNull { record -> entriesById[record.id] }
            HistoryUiState.Ready(
                entries = filteredEntries,
                allEntryCount = allEntries.size,
                stats = historyStats(records),
                filter = currentFilter,
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = HistoryUiState.Loading,
        )

    fun setFilter(next: HistoryFilter) {
        filter.value = next
    }

    /** 写入收藏状态；写库失败时经消息提示用户重试，界面状态由 Room Flow 保持原值。 */
    fun toggleFavorite(item: MediaItemEntity) {
        val target = !item.isFavorite
        viewModelScope.launch {
            try {
                repository.setFavorite(item.id, target)
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                _messages.tryEmit(HistoryMessage.LocalizedInfo(R.string.history_message_favorite_failed))
            }
        }
    }

    /** 标记为已看完：仅写 positionMs = durationMs，成功、时长未知或失败经消息提示用户。 */
    fun markWatched(entry: HistoryEntry) {
        val mediaId = entry.item.id
        if (!inFlightProgressUpdates.add(mediaId)) return
        viewModelScope.launch {
            try {
                val result = repository.markAsWatched(mediaId)
                _messages.tryEmit(markWatchedResultLocalizedMessage(result))
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                _messages.tryEmit(HistoryMessage.LocalizedInfo(R.string.history_message_action_failed))
            } finally {
                inFlightProgressUpdates.remove(mediaId)
            }
        }
    }

    /** 重置观看进度：仅写 positionMs = 0，成功或失败经消息提示用户。 */
    fun resetProgress(entry: HistoryEntry) {
        val mediaId = entry.item.id
        if (!inFlightProgressUpdates.add(mediaId)) return
        viewModelScope.launch {
            try {
                val result = repository.resetPlaybackProgress(mediaId)
                _messages.tryEmit(resetProgressResultLocalizedMessage(result))
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                _messages.tryEmit(HistoryMessage.LocalizedInfo(R.string.history_message_action_failed))
            } finally {
                inFlightProgressUpdates.remove(mediaId)
            }
        }
    }

    /**
     * 从播放历史移除单条记录：只清 lastPlayedAt，保留观看进度与收藏。
     * 成功后把最近一条快照写入撤销槽并发送带「撤销」的可操作消息；失败或条目已无有效时间戳时发送失败提示。
     */
    fun removeEntry(mediaId: Long) {
        if (!inFlightRemovals.add(mediaId)) return
        viewModelScope.launch {
            try {
                val removed = repository.removeHistoryEntry(mediaId)
                if (removed == null) {
                    _messages.tryEmit(HistoryMessage.LocalizedInfo(R.string.history_message_remove_failed))
                    return@launch
                }
                _pendingUndo.value = _pendingUndo.value.record(removed)
                _messages.tryEmit(historyRemovalUndoable(removed.title))
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                _messages.tryEmit(HistoryMessage.LocalizedInfo(R.string.history_message_remove_failed))
            } finally {
                inFlightRemovals.remove(mediaId)
            }
        }
    }

    /**
     * 撤销最近一次单条历史移除：按快照写回原 lastPlayedAt。
     * 无可撤销快照或撤销进行中直接返回；成功清空快照并提示已恢复，失败保留快照并提示重试。
     */
    fun undoRemove() {
        val pending = _pendingUndo.value.pending ?: return
        if (undoJob?.isActive == true) return
        undoJob = viewModelScope.launch {
            try {
                if (repository.restoreHistoryEntry(pending)) {
                    _pendingUndo.update { slot ->
                        if (slot.pending == pending) slot.clear() else slot
                    }
                    _messages.tryEmit(HistoryMessage.LocalizedInfo(R.string.history_message_restored))
                } else {
                    _messages.tryEmit(HistoryMessage.LocalizedInfo(R.string.history_message_restore_failed))
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                _messages.tryEmit(HistoryMessage.LocalizedInfo(R.string.history_message_restore_failed))
            }
        }
    }

    fun clearHistory() {
        filter.value = HistoryFilter.ALL
        _pendingUndo.value = HistoryUndoSlot.EMPTY
        viewModelScope.launch {
            repository.clearRecentlyPlayed()
        }
    }

    private fun buildEntries(
        items: List<MediaItemEntity>,
        folders: List<ImportedFolderEntity>,
    ): List<HistoryEntry> {
        val keys = items.map { HistoryKey(id = it.id, lastPlayedAt = it.lastPlayedAt) }
        if (HistoryPolicy.isEmpty(keys)) return emptyList()
        val folderNames = folders.associate { it.id to it.name }
        val itemsById = items.associateBy { it.id }
        return HistoryPolicy.orderIds(keys).mapNotNull { id ->
            itemsById[id]?.let { item ->
                HistoryEntry(
                    item = item,
                    folderName = folderNames[item.folderId].orEmpty(),
                )
            }
        }
    }

    private fun HistoryEntry.toRecord(): HistoryRecord = HistoryRecord(
        id = item.id,
        mediaType = item.mediaType,
        durationMs = item.durationMs,
        positionMs = item.positionMs,
        isFavorite = item.isFavorite,
    )

    companion object {
        fun factory(repository: MediaRepository): ViewModelProvider.Factory = viewModelFactory {
            initializer { HistoryViewModel(repository) }
        }
    }
}
