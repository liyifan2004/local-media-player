/*
[INPUT]: 依赖 androidx.lifecycle.ViewModel、kotlinx.coroutines.flow；依赖 data.MediaRepository、ImportedFolderEntity、MediaItemEntity；依赖 domain.MediaType、ContinueWatchingPolicy、RelativeFolderTree、NaturalOrder
[OUTPUT]: 导出 HomeViewModel、HomeUiState、FolderSummary（含封面条目）、ContinueCardState
[POS]: ui/home 的状态持有者。合并观察导入文件夹与全部媒体条目，计算文件夹汇总与封面、最近播放列表和首页继续观看卡片，并处理移除文件夹。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.localmediaplayer.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.liyifan.localmediaplayer.data.ImportedFolderEntity
import com.liyifan.localmediaplayer.data.MediaItemEntity
import com.liyifan.localmediaplayer.data.MediaRepository
import com.liyifan.localmediaplayer.domain.ContinueCandidate
import com.liyifan.localmediaplayer.domain.ContinueWatchingPolicy
import com.liyifan.localmediaplayer.domain.MediaType
import com.liyifan.localmediaplayer.domain.NaturalOrder
import com.liyifan.localmediaplayer.domain.RelativeFolderTree
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class FolderSummary(
    val folder: ImportedFolderEntity,
    val videoCount: Int,
    val audioCount: Int,
    val subfolderCount: Int,
    val totalSizeBytes: Long,
    val coverItems: List<MediaItemEntity>,
)

data class ContinueCardState(
    val primaryItem: MediaItemEntity,
    val nextItem: MediaItemEntity?,
    val isResume: Boolean,
    val lastPlayedItem: MediaItemEntity,
)

sealed interface HomeUiState {
    data object Loading : HomeUiState
    data class Ready(
        val folders: List<FolderSummary>,
        val continueCard: ContinueCardState?,
        val recentlyPlayed: List<MediaItemEntity>,
        val totalMediaCount: Int,
    ) : HomeUiState
}

class HomeViewModel(
    private val repository: MediaRepository,
) : ViewModel() {
    val uiState: StateFlow<HomeUiState> =
        combine(repository.observeFolders(), repository.observeAllItems()) { folders, items ->
            buildReadyState(folders, items)
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = HomeUiState.Loading,
        )

    fun deleteFolder(folderId: Long) {
        viewModelScope.launch {
            repository.deleteFolder(folderId)
        }
    }

    private fun buildReadyState(
        folders: List<ImportedFolderEntity>,
        items: List<MediaItemEntity>,
    ): HomeUiState.Ready {
        val itemsByFolder = items.groupBy { it.folderId }
        val summaries = folders.map { folder ->
            val folderItems = itemsByFolder[folder.id].orEmpty()
            val videos = folderItems.filter { it.mediaType == MediaType.VIDEO }
            val coverPool = videos.ifEmpty { folderItems }
            FolderSummary(
                folder = folder,
                videoCount = videos.size,
                audioCount = folderItems.count { it.mediaType == MediaType.AUDIO },
                subfolderCount = RelativeFolderTree.allDirectoryPaths(folderItems.map { it.parentPath }).size,
                totalSizeBytes = folderItems.sumOf { it.sizeBytes },
                coverItems = coverPool
                    .sortedWith { first, second -> NaturalOrder.compare(first.relativePath, second.relativePath) }
                    .take(4),
            )
        }
        val itemsById = items.associateBy { it.id }
        val continueCard = ContinueWatchingPolicy
            .suggest(items.map { it.toContinueCandidate() })
            ?.let { suggestion ->
                val primary = itemsById[suggestion.primaryItemId] ?: return@let null
                ContinueCardState(
                    primaryItem = primary,
                    nextItem = suggestion.nextItemId?.let { itemsById[it] },
                    isResume = suggestion.primaryIsResume,
                    lastPlayedItem = itemsById[suggestion.lastPlayedItemId] ?: primary,
                )
            }
        val recentlyPlayed = items
            .filter { it.lastPlayedAt != null }
            .sortedWith(
                compareByDescending<MediaItemEntity> { it.lastPlayedAt ?: 0L }
                    .thenByDescending { it.id },
            )
            .take(10)
        return HomeUiState.Ready(
            folders = summaries,
            continueCard = continueCard,
            recentlyPlayed = recentlyPlayed,
            totalMediaCount = items.size,
        )
    }

    companion object {
        fun factory(repository: MediaRepository): ViewModelProvider.Factory = viewModelFactory {
            initializer { HomeViewModel(repository) }
        }
    }
}

private fun MediaItemEntity.toContinueCandidate(): ContinueCandidate = ContinueCandidate(
    id = id,
    folderId = folderId,
    parentPath = parentPath,
    fileName = fileName,
    mediaType = mediaType.name,
    positionMs = positionMs,
    durationMs = durationMs,
    lastPlayedAtMs = lastPlayedAt,
)
