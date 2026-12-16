/*
[INPUT]: 依赖 androidx.lifecycle.ViewModel、kotlinx.coroutines.flow；依赖 data.MediaRepository、ImportedFolderEntity、MediaItemEntity；依赖 domain.RelativeFolderTree、FolderDirectoryNode、NaturalOrder
[OUTPUT]: 导出 FolderViewModel 与 FolderUiState
[POS]: ui/folder 的状态持有者。观察单个导入文件夹及其全部条目，按当前相对目录计算直接子文件夹与直属媒体，维护当前相对路径与向上跳转。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.localmediaplayer.ui.folder

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.liyifan.localmediaplayer.data.ImportedFolderEntity
import com.liyifan.localmediaplayer.data.MediaItemEntity
import com.liyifan.localmediaplayer.data.MediaRepository
import com.liyifan.localmediaplayer.domain.FolderDirectoryNode
import com.liyifan.localmediaplayer.domain.NaturalOrder
import com.liyifan.localmediaplayer.domain.RelativeFolderTree
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class FolderUiState(
    val isLoading: Boolean = true,
    val notFound: Boolean = false,
    val folder: ImportedFolderEntity? = null,
    val currentPath: String = "",
    val subfolders: List<FolderDirectoryNode> = emptyList(),
    val items: List<MediaItemEntity> = emptyList(),
    val totalMediaCount: Int = 0,
)

class FolderViewModel(
    repository: MediaRepository,
    private val folderId: Long,
    initialPath: String,
) : ViewModel() {
    private val currentPath = MutableStateFlow(RelativeFolderTree.normalizePath(initialPath))

    val uiState: StateFlow<FolderUiState> = combine(
        repository.observeFolderById(folderId),
        repository.observeItemsByFolder(folderId),
        currentPath,
    ) { folder, allItems, path ->
        if (folder == null) {
            FolderUiState(
                isLoading = false,
                notFound = true,
                currentPath = path,
            )
        } else {
            val normalizedPath = RelativeFolderTree.normalizePath(path)
            FolderUiState(
                isLoading = false,
                folder = folder,
                currentPath = normalizedPath,
                subfolders = RelativeFolderTree.childDirectories(
                    parentPaths = allItems.map { it.parentPath },
                    currentPath = normalizedPath,
                ),
                items = allItems
                    .filter { RelativeFolderTree.normalizePath(it.parentPath) == normalizedPath }
                    .sortedWith { first, second ->
                        val nameComparison = NaturalOrder.compare(first.fileName, second.fileName)
                        if (nameComparison != 0) nameComparison else first.id.compareTo(second.id)
                    },
                totalMediaCount = allItems.size,
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = FolderUiState(currentPath = currentPath.value),
    )

    fun openDirectory(path: String) {
        currentPath.value = RelativeFolderTree.normalizePath(path)
    }

    /** 返回上一级相对目录；已在根目录时返回 false。 */
    fun navigateUp(): Boolean {
        val current = currentPath.value
        if (current.isEmpty()) return false
        currentPath.value = RelativeFolderTree.parentDirectory(current)
        return true
    }

    companion object {
        fun factory(
            repository: MediaRepository,
            folderId: Long,
            initialPath: String,
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer { FolderViewModel(repository, folderId, initialPath) }
        }
    }
}
