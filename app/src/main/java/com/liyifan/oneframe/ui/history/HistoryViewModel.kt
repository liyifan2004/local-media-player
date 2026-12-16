/*
[INPUT]: 依赖 androidx.lifecycle.ViewModel、ViewModelProvider、viewModelScope、viewmodel.initializer、viewModelFactory、kotlinx.coroutines.flow（SharingStarted、StateFlow、combine、stateIn）；依赖 data.MediaRepository、MediaItemEntity；依赖 domain.HistoryPolicy、HistoryKey
[OUTPUT]: 导出 HistoryViewModel、HistoryUiState（Loading / Ready）与 HistoryEntry
[POS]: ui/history 的状态持有者。合并观察播放历史 Flow 与导入文件夹，用 HistoryPolicy.isEmpty 与 orderIds 生成去重倒序的 HistoryEntry（附带文件夹名）；clearHistory 复用 repository.clearRecentlyPlayed 只清 lastPlayedAt，保留 positionMs 观看进度。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.liyifan.oneframe.data.MediaItemEntity
import com.liyifan.oneframe.data.MediaRepository
import com.liyifan.oneframe.domain.HistoryKey
import com.liyifan.oneframe.domain.HistoryPolicy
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
    data class Ready(val entries: List<HistoryEntry>) : HistoryUiState
}

class HistoryViewModel(
    private val repository: MediaRepository,
) : ViewModel() {
    val uiState: StateFlow<HistoryUiState> =
        combine(
            repository.observeHistory(),
            repository.observeFolders(),
        ) { items, folders ->
            val keys = items.map { HistoryKey(id = it.id, lastPlayedAt = it.lastPlayedAt) }
            if (HistoryPolicy.isEmpty(keys)) {
                HistoryUiState.Ready(emptyList())
            } else {
                val folderNames = folders.associate { it.id to it.name }
                val itemsById = items.associateBy { it.id }
                val entries = HistoryPolicy.orderIds(keys).mapNotNull { id ->
                    itemsById[id]?.let { item ->
                        HistoryEntry(
                            item = item,
                            folderName = folderNames[item.folderId].orEmpty(),
                        )
                    }
                }
                HistoryUiState.Ready(entries)
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = HistoryUiState.Loading,
        )

    fun clearHistory() {
        viewModelScope.launch {
            repository.clearRecentlyPlayed()
        }
    }

    companion object {
        fun factory(repository: MediaRepository): ViewModelProvider.Factory = viewModelFactory {
            initializer { HistoryViewModel(repository) }
        }
    }
}
