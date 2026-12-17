/*
[INPUT]: 依赖 android.app.Application、androidx.lifecycle.ViewModel、kotlinx.coroutines；依赖 data.MediaRepository、MediaStoreScanner、ImportTaskState；依赖 domain.MediaFolderTree、ImportSelectionPreviewPolicy、FolderTreeSearchPolicy、ImportFolderTreeNode、ImportSummary；依赖同包 ImportBrowseState、ImportBrowseRestorePolicy、ImportBrowseStateStore、SharedPreferencesImportBrowseStateStore
[OUTPUT]: 导出 ImportViewModel、ImportUiState（含 searchQuery、isSearchActive、selectedTotalSizeBytes 派生值、importedSourcePaths 已导入路径集合与 pendingNotice 待展示的后台导入结果）、ImportNotice（Succeeded / Failed）、ImportError（ScanFailed / ImportFailed，detail 为 null 表示未知错误）、removeImportedSelection 纯函数与 ImportFolderTreeNode 视图派生值
[POS]: ui/importflow 的状态持有者。扫描本机媒体构建文件夹树，维护当前浏览路径、搜索查询词、已选文件夹集合（互不嵌套）与观察仓库得到的已导入文件夹 sourcePath 集合，切换目录清空搜索词，把所选文件夹转为导入计划并交给 repository.startImportFolders 在应用级作用域执行（页面销毁不取消导入）；观察 repository.importTaskState 同步 isImporting，终态被本页消费后仅从已选中移除已导入路径，本页发起时回调 onDone，离开后重新进入时写入 pendingNotice 供 Snackbar 展示；扫描与导入失败时把异常原始 detail 写入 ImportUiState.errorMessage 的 ImportError 供页面按当前语言模板渲染；首次扫描成功时经 ImportBrowseStateStore 恢复上次浏览目录与已选路径，目录切换、返回上级、勾选切换与导入成功后持久化最新状态。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.importflow

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.liyifan.oneframe.data.ImportTaskState
import com.liyifan.oneframe.data.MediaRepository
import com.liyifan.oneframe.data.MediaStoreScanner
import com.liyifan.oneframe.domain.FolderTreeSearchPolicy
import com.liyifan.oneframe.domain.ImportFolderTreeNode
import com.liyifan.oneframe.domain.ImportSelectionPreviewPolicy
import com.liyifan.oneframe.domain.ImportSummary
import com.liyifan.oneframe.domain.MediaFolderTree
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** 导入页错误模型；detail 保留异常原始信息，null 表示未知错误，由页面按当前语言渲染模板。 */
sealed interface ImportError {
    data class ScanFailed(val detail: String?) : ImportError

    data class ImportFailed(val detail: String?) : ImportError
}

/** 离开页面后由外部作用域完成的导入结果通知；页面用 Snackbar 展示后消费。 */
sealed interface ImportNotice {
    data class Succeeded(val summary: ImportSummary) : ImportNotice

    data class Failed(val detail: String?) : ImportNotice
}

/** 导入成功后从已选集合移除已导入来源路径，保留未导入的新选择。 */
internal fun removeImportedSelection(
    selectedPaths: Set<String>,
    importedSourcePaths: Set<String>,
): Set<String> {
    val imported = MediaFolderTree.normalizeSelection(importedSourcePaths)
    return selectedPaths
        .map { path -> MediaFolderTree.normalizeSelection(setOf(path)).single() }
        .filterNot { path -> path in imported }
        .toSet()
}

data class ImportUiState(
    val isLoading: Boolean = false,
    val root: ImportFolderTreeNode? = null,
    val currentPath: String = "",
    val searchQuery: String = "",
    val selectedPaths: Set<String> = emptySet(),
    val importedSourcePaths: Set<String> = emptySet(),
    val isImporting: Boolean = false,
    val errorMessage: ImportError? = null,
    val pendingNotice: ImportNotice? = null,
) {
    val currentNode: ImportFolderTreeNode?
        get() = root?.let { MediaFolderTree.findNode(it, currentPath) }

    val isSearchActive: Boolean
        get() = FolderTreeSearchPolicy.isSearchActive(searchQuery)

    val selectedFolderCount: Int
        get() = MediaFolderTree.normalizeSelection(selectedPaths).size

    val selectedMediaCount: Int
        get() = root?.let { MediaFolderTree.countMediaInSubtree(it, selectedPaths) } ?: 0

    val selectedTotalSizeBytes: Long
        get() = root?.let { ImportSelectionPreviewPolicy.totalSelectedSizeBytes(it, selectedPaths) } ?: 0L
}

class ImportViewModel(
    private val application: Application,
    private val repository: MediaRepository,
    private val browseStateStore: ImportBrowseStateStore =
        SharedPreferencesImportBrowseStateStore(application),
) : ViewModel() {
    private val _uiState = MutableStateFlow(ImportUiState())
    val uiState: StateFlow<ImportUiState> = _uiState.asStateFlow()

    private var pendingRestoredState: ImportBrowseState =
        runCatching { browseStateStore.load() }.getOrElse { ImportBrowseState() }
    private var hasRestoredBrowseState: Boolean = false
    private var pendingOnDone: ((ImportSummary) -> Unit)? = null

    init {
        viewModelScope.launch {
            repository.observeFolders().collect { folders ->
                val sourcePaths = folders.map { it.sourcePath }.toSet()
                _uiState.update { it.copy(importedSourcePaths = sourcePaths) }
            }
        }
        viewModelScope.launch {
            repository.importTaskState.collect { taskState -> handleImportTaskState(taskState) }
        }
    }

    fun loadCandidates() {
        if (_uiState.value.isImporting || _uiState.value.isLoading) return
        _uiState.update { it.copy(isLoading = true, errorMessage = null) }
        viewModelScope.launch {
            runCatching {
                MediaStoreScanner.scan(application.contentResolver)
            }.onSuccess { candidates ->
                val root = MediaFolderTree.build(candidates)
                val restoredOnFirstScan = if (hasRestoredBrowseState) {
                    null
                } else {
                    hasRestoredBrowseState = true
                    pendingRestoredState
                }
                _uiState.update { state ->
                    val seed = restoredOnFirstScan ?: ImportBrowseState(
                        currentPath = state.currentPath,
                        selectedPaths = state.selectedPaths,
                    )
                    val restored = ImportBrowseRestorePolicy.restore(seed, root)
                    state.copy(
                        isLoading = false,
                        root = root,
                        currentPath = restored.currentPath,
                        selectedPaths = restored.selectedPaths,
                    )
                }
                pendingRestoredState = ImportBrowseState()
            }.onFailure { error ->
                _uiState.update { state ->
                    state.copy(
                        isLoading = false,
                        errorMessage = ImportError.ScanFailed(detail = error.message),
                    )
                }
            }
        }
    }

    fun enterDirectory(path: String) {
        val root = _uiState.value.root ?: return
        val node = MediaFolderTree.findNode(root, path) ?: return
        _uiState.update { it.copy(currentPath = node.path, searchQuery = "") }
        persistBrowseState()
    }

    /** 返回上一级系统目录；已在存储根目录时返回 false。 */
    fun navigateUp(): Boolean {
        val current = _uiState.value.currentPath
        if (current.isEmpty()) return false
        _uiState.update {
            it.copy(
                currentPath = MediaFolderTree.parentDirectory(current),
                searchQuery = "",
            )
        }
        persistBrowseState()
        return true
    }

    fun setSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun clearSearch() {
        _uiState.update { it.copy(searchQuery = "") }
    }

    fun toggleSelection(path: String) {
        val root = _uiState.value.root ?: return
        val normalized = MediaFolderTree.normalizePath(path)
        if (MediaFolderTree.findNode(root, normalized) == null) return
        _uiState.update { state ->
            val selected = MediaFolderTree.normalizeSelection(state.selectedPaths)
            when {
                normalized in selected -> state.copy(selectedPaths = selected - normalized)
                MediaFolderTree.isCoveredBySelectedAncestor(normalized, selected) -> state
                else -> {
                    val remaining = selected.filterNot { MediaFolderTree.isSameOrDescendant(it, normalized) }
                    state.copy(selectedPaths = (remaining + normalized).toSet())
                }
            }
        }
        persistBrowseState()
    }

    fun importSelected(onDone: (ImportSummary) -> Unit) {
        val state = _uiState.value
        val root = state.root ?: return
        if (state.isImporting) return
        val plans = MediaFolderTree.planImport(root, state.selectedPaths)
        if (plans.isEmpty()) return

        pendingOnDone = onDone
        if (!repository.startImportFolders(plans)) {
            pendingOnDone = null
            return
        }
        _uiState.update { it.copy(isImporting = true, errorMessage = null) }
    }

    /** 消费已展示的后台导入结果通知。 */
    fun consumeNotice() {
        _uiState.update { it.copy(pendingNotice = null) }
    }

    private fun handleImportTaskState(taskState: ImportTaskState) {
        when (taskState) {
            ImportTaskState.Idle -> Unit
            ImportTaskState.Running -> _uiState.update { it.copy(isImporting = true, errorMessage = null) }
            is ImportTaskState.Succeeded -> {
                if (!repository.consumeImportTaskState(taskState)) return
                val onDone = pendingOnDone
                pendingOnDone = null
                pruneImportedSelection(taskState.sourcePaths)
                _uiState.update { it.copy(isImporting = false, errorMessage = null) }
                if (onDone != null) {
                    onDone(taskState.summary)
                } else {
                    _uiState.update { it.copy(pendingNotice = ImportNotice.Succeeded(taskState.summary)) }
                    if (_uiState.value.root == null) loadCandidates()
                }
            }
            is ImportTaskState.Failed -> {
                if (!repository.consumeImportTaskState(taskState)) return
                val onDone = pendingOnDone
                pendingOnDone = null
                _uiState.update { state ->
                    if (onDone != null) {
                        state.copy(
                            isImporting = false,
                            errorMessage = ImportError.ImportFailed(detail = taskState.detail),
                        )
                    } else {
                        state.copy(
                            isImporting = false,
                            pendingNotice = ImportNotice.Failed(detail = taskState.detail),
                        )
                    }
                }
                if (onDone == null && _uiState.value.root == null) loadCandidates()
            }
        }
    }

    /** 导入成功后从当前选择与待恢复选择中移除已导入路径；扫描恢复前先更新待恢复快照。 */
    private fun pruneImportedSelection(importedSourcePaths: Set<String>) {
        if (importedSourcePaths.isEmpty()) return
        if (!hasRestoredBrowseState) {
            pendingRestoredState = pendingRestoredState.copy(
                selectedPaths = removeImportedSelection(pendingRestoredState.selectedPaths, importedSourcePaths),
            )
            runCatching { browseStateStore.save(pendingRestoredState) }
            return
        }
        _uiState.update {
            it.copy(selectedPaths = removeImportedSelection(it.selectedPaths, importedSourcePaths))
        }
        persistBrowseState()
    }

    private fun persistBrowseState() {
        runCatching {
            val state = _uiState.value
            browseStateStore.save(
                ImportBrowseState(
                    currentPath = state.currentPath,
                    selectedPaths = MediaFolderTree.normalizeSelection(state.selectedPaths),
                ),
            )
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
