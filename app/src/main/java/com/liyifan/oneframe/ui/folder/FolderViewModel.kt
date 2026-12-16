/*
[INPUT]: 依赖 androidx.lifecycle.ViewModel、viewModelScope 与 kotlinx.coroutines.flow；依赖 data.MediaRepository、ImportedFolderEntity、MediaItemEntity；依赖 domain.RelativeFolderTree、FolderDirectoryNode、NaturalOrder、MediaBrowsePolicy 与排序/筛选类型
[OUTPUT]: 导出 FolderViewModel 与 FolderUiState（含排序字段/方向、观看状态、媒体类型与仅收藏筛选、当前目录媒体总数及 toggleFavorite）
[POS]: ui/folder 的状态持有者。观察单个导入文件夹及其全部条目，按当前相对目录计算直接子文件夹（名称自然序，降序时反转）与直属媒体（按所选排序与三类筛选规则处理，未筛选的目录媒体数单独记录），维护当前相对路径、向上跳转与浏览选项，并通过 MediaRepository 切换条目的收藏标记。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.folder

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.liyifan.oneframe.data.ImportedFolderEntity
import com.liyifan.oneframe.data.MediaItemEntity
import com.liyifan.oneframe.data.MediaRepository
import com.liyifan.oneframe.domain.FolderDirectoryNode
import com.liyifan.oneframe.domain.MediaBrowsePolicy
import com.liyifan.oneframe.domain.MediaSortField
import com.liyifan.oneframe.domain.MediaSortKey
import com.liyifan.oneframe.domain.MediaTypeFilter
import com.liyifan.oneframe.domain.NaturalOrder
import com.liyifan.oneframe.domain.PlaybackFilter
import com.liyifan.oneframe.domain.RelativeFolderTree
import com.liyifan.oneframe.domain.SortDirection
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class FolderUiState(
    val isLoading: Boolean = true,
    val notFound: Boolean = false,
    val folder: ImportedFolderEntity? = null,
    val currentPath: String = "",
    val subfolders: List<FolderDirectoryNode> = emptyList(),
    val items: List<MediaItemEntity> = emptyList(),
    val totalMediaCount: Int = 0,
    val sortField: MediaSortField = MediaSortField.NAME,
    val sortDirection: SortDirection = SortDirection.ASC,
    val playbackFilter: PlaybackFilter = PlaybackFilter.ALL,
    val mediaTypeFilter: MediaTypeFilter = MediaTypeFilter.ALL,
    val onlyFavorites: Boolean = false,
    /** 当前目录筛选前的直属媒体数；用于区分「目录没有媒体」与「筛选后无结果」。 */
    val mediaInDirectoryCount: Int = 0,
)

private data class BrowseOptions(
    val sortField: MediaSortField = MediaSortField.NAME,
    val sortDirection: SortDirection = SortDirection.ASC,
    val playbackFilter: PlaybackFilter = PlaybackFilter.ALL,
    val mediaTypeFilter: MediaTypeFilter = MediaTypeFilter.ALL,
    val onlyFavorites: Boolean = false,
)

class FolderViewModel(
    private val repository: MediaRepository,
    private val folderId: Long,
    initialPath: String,
) : ViewModel() {
    private val currentPath = MutableStateFlow(RelativeFolderTree.normalizePath(initialPath))
    private val browseOptions = MutableStateFlow(BrowseOptions())

    val uiState: StateFlow<FolderUiState> = combine(
        repository.observeFolderById(folderId),
        repository.observeItemsByFolder(folderId),
        currentPath,
        browseOptions,
    ) { folder, allItems, path, options ->
        if (folder == null) {
            FolderUiState(
                isLoading = false,
                notFound = true,
                currentPath = path,
                sortField = options.sortField,
                sortDirection = options.sortDirection,
                playbackFilter = options.playbackFilter,
                mediaTypeFilter = options.mediaTypeFilter,
                onlyFavorites = options.onlyFavorites,
            )
        } else {
            val normalizedPath = RelativeFolderTree.normalizePath(path)
            val subfolders = RelativeFolderTree.childDirectories(
                parentPaths = allItems.map { it.parentPath },
                currentPath = normalizedPath,
            ).let { directories ->
                if (options.sortDirection == SortDirection.DESC) directories.reversed() else directories
            }
            val directoryItems = allItems.filter {
                RelativeFolderTree.normalizePath(it.parentPath) == normalizedPath
            }
            val filteredItems = directoryItems
                .filter { item ->
                    MediaBrowsePolicy.matchesPlaybackFilter(
                        positionMs = item.positionMs,
                        durationMs = item.durationMs,
                        filter = options.playbackFilter,
                    ) && MediaBrowsePolicy.matchesMediaTypeFilter(
                        mediaType = item.mediaType,
                        filter = options.mediaTypeFilter,
                    ) && MediaBrowsePolicy.matchesFavorite(
                        isFavorite = item.isFavorite,
                        onlyFavorites = options.onlyFavorites,
                    )
                }
                .sortedWith { first, second ->
                    MediaBrowsePolicy.compareMedia(
                        first = first.toSortKey(),
                        second = second.toSortKey(),
                        field = options.sortField,
                        direction = options.sortDirection,
                    )
                }
            FolderUiState(
                isLoading = false,
                folder = folder,
                currentPath = normalizedPath,
                subfolders = subfolders,
                items = filteredItems,
                totalMediaCount = allItems.size,
                sortField = options.sortField,
                sortDirection = options.sortDirection,
                playbackFilter = options.playbackFilter,
                mediaTypeFilter = options.mediaTypeFilter,
                onlyFavorites = options.onlyFavorites,
                mediaInDirectoryCount = directoryItems.size,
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

    fun setSortField(field: MediaSortField) {
        browseOptions.update { it.copy(sortField = field) }
    }

    fun setSortDirection(direction: SortDirection) {
        browseOptions.update { it.copy(sortDirection = direction) }
    }

    fun setPlaybackFilter(filter: PlaybackFilter) {
        browseOptions.update { it.copy(playbackFilter = filter) }
    }

    fun setMediaTypeFilter(filter: MediaTypeFilter) {
        browseOptions.update { it.copy(mediaTypeFilter = filter) }
    }

    fun setOnlyFavorites(enabled: Boolean) {
        browseOptions.update { it.copy(onlyFavorites = enabled) }
    }

    /** 切换条目收藏标记并写库；界面由条目 Flow 即时刷新。 */
    fun toggleFavorite(item: MediaItemEntity) {
        viewModelScope.launch {
            repository.setFavorite(id = item.id, favorite = !item.isFavorite)
        }
    }

    /** 仅清空筛选条件，保留排序设置。 */
    fun clearFilters() {
        browseOptions.update {
            it.copy(
                playbackFilter = PlaybackFilter.ALL,
                mediaTypeFilter = MediaTypeFilter.ALL,
                onlyFavorites = false,
            )
        }
    }

    private fun MediaItemEntity.toSortKey(): MediaSortKey = MediaSortKey(
        id = id,
        fileName = fileName,
        addedAt = addedAt,
        durationMs = durationMs,
        sizeBytes = sizeBytes,
        positionMs = positionMs,
    )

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
