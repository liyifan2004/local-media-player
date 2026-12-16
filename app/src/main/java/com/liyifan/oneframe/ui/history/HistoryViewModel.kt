/*
[INPUT]: 依赖 androidx.lifecycle.ViewModel、ViewModelProvider、viewModelScope、viewmodel.initializer、viewModelFactory、kotlinx.coroutines.flow（SharingStarted、StateFlow、MutableStateFlow、combine、stateIn）；依赖 data.MediaRepository、MediaItemEntity；依赖 domain.HistoryPolicy、HistoryKey、HistoryFilter、HistoryRecord、HistoryStats
[OUTPUT]: 导出 HistoryViewModel、HistoryUiState（Loading / Ready）与 HistoryEntry
[POS]: ui/history 的状态持有者。合并观察播放历史 Flow、导入文件夹、当前筛选与提示消息，用 HistoryPolicy.isEmpty / orderIds 生成去重倒序的全部 HistoryEntry，用 filter 输出当前筛选列表、用 stats 汇总全部记录统计摘要；提供 setFilter、toggleFavorite（写库失败提示消息）与 consumeMessage；clearHistory 复用 repository.clearRecentlyPlayed 只清 lastPlayedAt 保留 positionMs，并重置筛选为全部。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.liyifan.oneframe.data.ImportedFolderEntity
import com.liyifan.oneframe.data.MediaItemEntity
import com.liyifan.oneframe.data.MediaRepository
import com.liyifan.oneframe.domain.HistoryFilter
import com.liyifan.oneframe.domain.HistoryKey
import com.liyifan.oneframe.domain.HistoryPolicy
import com.liyifan.oneframe.domain.HistoryRecord
import com.liyifan.oneframe.domain.HistoryStats
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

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
        val message: String? = null,
    ) : HistoryUiState
}

class HistoryViewModel(
    private val repository: MediaRepository,
) : ViewModel() {
    private val filter = MutableStateFlow(HistoryFilter.ALL)
    private val message = MutableStateFlow<String?>(null)

    val uiState: StateFlow<HistoryUiState> =
        combine(
            repository.observeHistory(),
            repository.observeFolders(),
            filter,
            message,
        ) { items, folders, currentFilter, currentMessage ->
            val allEntries = buildEntries(items, folders)
            val entriesById = allEntries.associateBy { it.item.id }
            val records = allEntries.map { it.toRecord() }
            val filteredEntries = HistoryPolicy.filter(records, currentFilter)
                .mapNotNull { record -> entriesById[record.id] }
            HistoryUiState.Ready(
                entries = filteredEntries,
                allEntryCount = allEntries.size,
                stats = HistoryPolicy.stats(records),
                filter = currentFilter,
                message = currentMessage,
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
                message.value = "收藏更新失败，请重试"
            }
        }
    }

    fun consumeMessage() {
        message.value = null
    }

    fun clearHistory() {
        filter.value = HistoryFilter.ALL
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
