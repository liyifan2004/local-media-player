/*
[INPUT]: 依赖 androidx.lifecycle.ViewModel、ViewModelProvider、viewModelScope、viewmodel.initializer、viewModelFactory、kotlinx.coroutines.flow（SharingStarted、StateFlow、MutableStateFlow、combine、stateIn）；依赖 data.MediaRepository、MediaItemEntity、ImportedFolderEntity；依赖 domain.HomeLibraryPolicy、FavoritesKey、FavoritesFilter、FavoritesStats
[OUTPUT]: 导出 FavoritesViewModel、FavoritesUiState（Loading / Ready）、FavoriteEntry 与 FavoriteGroup
[POS]: ui/favorites 的状态持有者。合并观察收藏 Flow、导入文件夹、当前筛选与消息，用 HomeLibraryPolicy.filterFavorites 生成筛选并稳定排序的收藏项、用 favoritesStats 汇总总数与类型计数、用 groupFavoritesByLocation 生成位置分组；提供 setFilter、removeFavorite（写库失败提示消息）与 consumeMessage。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.favorites

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.liyifan.oneframe.data.ImportedFolderEntity
import com.liyifan.oneframe.data.MediaItemEntity
import com.liyifan.oneframe.data.MediaRepository
import com.liyifan.oneframe.domain.FavoritesFilter
import com.liyifan.oneframe.domain.FavoritesKey
import com.liyifan.oneframe.domain.FavoritesStats
import com.liyifan.oneframe.domain.HomeLibraryPolicy
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class FavoriteEntry(
    val item: MediaItemEntity,
    val locationLabel: String,
)

data class FavoriteGroup(
    val key: String,
    val locationLabel: String,
    val entries: List<FavoriteEntry>,
)

sealed interface FavoritesUiState {
    data object Loading : FavoritesUiState
    data class Ready(
        val groups: List<FavoriteGroup>,
        val stats: FavoritesStats = FavoritesStats(0, 0, 0),
        val filter: FavoritesFilter = FavoritesFilter.ALL,
        val message: String? = null,
    ) : FavoritesUiState
}

class FavoritesViewModel(
    private val repository: MediaRepository,
) : ViewModel() {
    private val filter = MutableStateFlow(FavoritesFilter.ALL)
    private val message = MutableStateFlow<String?>(null)

    val uiState: StateFlow<FavoritesUiState> =
        combine(
            repository.observeFavorites(),
            repository.observeFolders(),
            filter,
            message,
        ) { favorites, folders, currentFilter, currentMessage ->
            buildReadyState(favorites, folders, currentFilter, currentMessage)
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = FavoritesUiState.Loading,
        )

    fun setFilter(next: FavoritesFilter) {
        filter.value = next
    }

    /** 取消收藏；写库失败时提示用户重试，界面由 Room Flow 保持原值。 */
    fun removeFavorite(item: MediaItemEntity) {
        viewModelScope.launch {
            try {
                repository.setFavorite(item.id, false)
                message.value = "已取消收藏"
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                message.value = "取消收藏失败，请重试"
            }
        }
    }

    fun consumeMessage() {
        message.value = null
    }

    private fun buildReadyState(
        favorites: List<MediaItemEntity>,
        folders: List<ImportedFolderEntity>,
        currentFilter: FavoritesFilter,
        currentMessage: String?,
    ): FavoritesUiState.Ready {
        val folderNames = folders.associate { it.id to it.name }
        val keys = favorites.map { item ->
            FavoritesKey(
                id = item.id,
                folderId = item.folderId,
                folderName = folderNames[item.folderId].orEmpty(),
                parentPath = item.parentPath,
                relativePath = item.relativePath,
                title = item.title,
                mediaType = item.mediaType,
            )
        }
        val entriesById = favorites.associateBy { it.id }
        val groups = HomeLibraryPolicy.groupFavoritesByLocation(
            HomeLibraryPolicy.filterFavorites(keys, currentFilter),
        ).mapNotNull { group ->
            val entries = group.itemIds.mapNotNull { id ->
                entriesById[id]?.let { item ->
                    FavoriteEntry(item = item, locationLabel = group.locationLabel)
                }
            }
            if (entries.isEmpty()) {
                null
            } else {
                FavoriteGroup(
                    key = "${group.folderId}|${group.parentPath}",
                    locationLabel = group.locationLabel,
                    entries = entries,
                )
            }
        }
        return FavoritesUiState.Ready(
            groups = groups,
            stats = HomeLibraryPolicy.favoritesStats(keys),
            filter = currentFilter,
            message = currentMessage,
        )
    }

    companion object {
        fun factory(repository: MediaRepository): ViewModelProvider.Factory = viewModelFactory {
            initializer { FavoritesViewModel(repository) }
        }
    }
}
