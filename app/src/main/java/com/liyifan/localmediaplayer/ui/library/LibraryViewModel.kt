/*
[INPUT]: 依赖 androidx.lifecycle.ViewModel、viewModelScope、viewModelFactory；依赖同级的 data.MediaRepository 与 data.MediaItemEntity
[OUTPUT]: 导出 LibraryViewModel 与 LibraryUiState
[POS]: ui/library 的状态持有者。观察 Room 的媒体库 Flow，向界面提供只读列表并处理移除操作。不直接访问 DAO。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.localmediaplayer.ui.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.liyifan.localmediaplayer.data.MediaItemEntity
import com.liyifan.localmediaplayer.data.MediaRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface LibraryUiState {
    data object Loading : LibraryUiState
    data class Ready(val items: List<MediaItemEntity>) : LibraryUiState
}

class LibraryViewModel(
    private val repository: MediaRepository,
) : ViewModel() {
    val uiState: StateFlow<LibraryUiState> = repository.observeLibrary()
        .map<List<MediaItemEntity>, LibraryUiState> { LibraryUiState.Ready(it) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = LibraryUiState.Loading,
        )

    fun deleteItem(mediaId: Long) {
        viewModelScope.launch {
            repository.deleteById(mediaId)
        }
    }

    companion object {
        fun factory(repository: MediaRepository): ViewModelProvider.Factory = viewModelFactory {
            initializer { LibraryViewModel(repository) }
        }
    }
}
