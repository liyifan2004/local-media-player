/*
[INPUT]: 依赖 androidx.lifecycle.ViewModel、kotlinx.coroutines；依赖 data.MediaRepository、MediaStoreScanner、MediaCandidate、ImportResult
[OUTPUT]: 导出 ImportViewModel、ImportUiState、ImportFolder
[POS]: ui/importflow 的状态持有者。调用 MediaStoreScanner 扫描本机媒体，按文件夹分组，维护勾选集合，并把选中项交给 MediaRepository 导入。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.localmediaplayer.ui.importflow

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.liyifan.localmediaplayer.data.ImportResult
import com.liyifan.localmediaplayer.data.MediaCandidate
import com.liyifan.localmediaplayer.data.MediaRepository
import com.liyifan.localmediaplayer.data.MediaStoreScanner
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ImportFolder(
    val folderKey: String,
    val folderName: String,
    val items: List<MediaCandidate>,
)

data class ImportUiState(
    val isLoading: Boolean = false,
    val folders: List<ImportFolder> = emptyList(),
    val selectedUris: Set<String> = emptySet(),
    val isImporting: Boolean = false,
    val errorMessage: String? = null,
) {
    val totalFileCount: Int get() = folders.sumOf { it.items.size }
    val selectedCount: Int get() = selectedUris.size
}

class ImportViewModel(
    private val application: Application,
    private val repository: MediaRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(ImportUiState())
    val uiState: StateFlow<ImportUiState> = _uiState.asStateFlow()

    private var candidatesByUri: Map<String, MediaCandidate> = emptyMap()

    fun loadCandidates() {
        if (_uiState.value.isImporting) return
        _uiState.update { it.copy(isLoading = true, errorMessage = null) }
        viewModelScope.launch {
            val result = runCatching {
                MediaStoreScanner.scan(application.contentResolver)
            }
            result.onSuccess { candidates ->
                val byUri = candidates.associateBy { it.uri }
                candidatesByUri = byUri
                val folders = candidates
                    .groupBy { it.folderKey }
                    .map { (folderKey, items) ->
                        ImportFolder(
                            folderKey = folderKey,
                            folderName = items.first().folderName,
                            items = items,
                        )
                    }
                    .sortedWith(
                        compareByDescending<ImportFolder> { it.items.size }
                            .thenBy { it.folderName.lowercase() },
                    )
                _uiState.update { state ->
                    state.copy(
                        isLoading = false,
                        folders = folders,
                        selectedUris = state.selectedUris.filter { it in byUri }.toSet(),
                    )
                }
            }.onFailure { error ->
                _uiState.update { state ->
                    state.copy(
                        isLoading = false,
                        errorMessage = "扫描媒体文件失败：${error.message ?: "未知错误"}",
                    )
                }
            }
        }
    }

    fun toggleFile(uri: String) {
        _uiState.update { state ->
            val selected = state.selectedUris
            state.copy(
                selectedUris = if (uri in selected) selected - uri else selected + uri,
            )
        }
    }

    fun toggleFolder(folderKey: String) {
        val folder = _uiState.value.folders.firstOrNull { it.folderKey == folderKey } ?: return
        val folderUris = folder.items.map { it.uri }.toSet()
        _uiState.update { state ->
            val allSelected = folderUris.isNotEmpty() && state.selectedUris.containsAll(folderUris)
            state.copy(
                selectedUris = if (allSelected) {
                    state.selectedUris - folderUris
                } else {
                    state.selectedUris + folderUris
                },
            )
        }
    }

    fun selectAll() {
        _uiState.update { state ->
            state.copy(selectedUris = candidatesByUri.keys.toSet())
        }
    }

    fun clearSelection() {
        _uiState.update { it.copy(selectedUris = emptySet()) }
    }

    fun importSelected(onDone: (ImportResult) -> Unit) {
        val state = _uiState.value
        if (state.isImporting) return
        val selected = state.selectedUris.mapNotNull { candidatesByUri[it] }
        if (selected.isEmpty()) return

        _uiState.update { it.copy(isImporting = true, errorMessage = null) }
        viewModelScope.launch {
            val result = runCatching { repository.importCandidates(selected) }
            result.onSuccess { importResult ->
                _uiState.update { it.copy(isImporting = false, selectedUris = emptySet()) }
                onDone(importResult)
            }.onFailure { error ->
                _uiState.update {
                    it.copy(
                        isImporting = false,
                        errorMessage = "导入失败：${error.message ?: "未知错误"}",
                    )
                }
            }
        }
    }

    companion object {
        fun factory(
            application: Application,
            repository: MediaRepository,
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer { ImportViewModel(application, repository) }
        }
    }
}
