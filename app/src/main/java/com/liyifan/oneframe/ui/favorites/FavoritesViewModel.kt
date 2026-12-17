/*
[INPUT]: 依赖 androidx.lifecycle.ViewModel、ViewModelProvider、viewModelScope、viewmodel.initializer、viewModelFactory、kotlinx.coroutines.flow（SharingStarted、StateFlow、MutableStateFlow、combine、stateIn、collect、update）；依赖 data.MediaRepository、MediaItemEntity、ImportedFolderEntity；依赖 domain.HomeLibraryPolicy、FavoritesKey、FavoritesFilter、FavoritesStats、MediaSortField、SortDirection、TagSummary、MediaTagPair
[OUTPUT]: 导出 FavoritesViewModel、FavoritesUiState（Loading / Ready，含 filter、selectedTagId、tags、sortField、sortDirection、allFavoritesCount 与 message）、FavoritesMessage（Removed / Restored / RemoveFailed / Hidden / Unhidden / HideFailed / UndoFailed / ClearedAll / ClearAllFailed 资源化消息模型）、FavoriteEntry 与 FavoriteGroup（含结构化 isLibraryRoot）
[POS]: ui/favorites 的状态持有者。将收藏筛选排序分组与统计的派生（contentState，仅依赖收藏、文件夹、浏览选项与标签上下文）和一次性消息展示解耦，消息变化只复制 Ready.message 而不触发收藏全量重算；标签删除时自动回落未选标签；用 HomeLibraryPolicy.filterFavorites 生成筛选并排序的收藏项、favoritesStats 按当前标签筛选范围汇总总数与类型计数、groupFavoritesByLocation 生成位置分组并按文件夹 sourcePath 为空且 parentPath 为空写入结构化 isLibraryRoot；Ready.allFavoritesCount 保留未筛选收藏总数供空库判定与清除全部计数；排序变更仅在内存重算不查库；提供 setFilter、setTagFilter、clearFilters、setSortField、setSortDirection、toggleSortDirection、removeFavorite 与 hideFavorite（同媒体防重复提交，成功保存可撤销快照并提示结果/失败）、undoLastAction（恢复收藏或恢复显示，失败保留快照并提示）、clearAllFavorites（批量取消全部收藏并提示数量/失败）与 consumeMessage；收藏页顶栏 FavoritesPlayQueueMenu 支持播放全部/随机播放/导出 M3U 并写入 PlaybackQueueHandoff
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
import com.liyifan.oneframe.domain.MediaSortField
import com.liyifan.oneframe.domain.MediaTagPair
import com.liyifan.oneframe.domain.SortDirection
import com.liyifan.oneframe.domain.TagPolicy
import com.liyifan.oneframe.domain.TagSummary
import com.liyifan.oneframe.util.AppLog
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class FavoriteEntry(
    val item: MediaItemEntity,
    val locationLabel: String,
    val tags: List<TagSummary> = emptyList(),
    /** 所在位置是否为媒体库根部（文件夹名与相对路径均为空），由结构化字段判定而非比较本地化文案。 */
    val isLibraryRoot: Boolean = false,
)

data class FavoriteGroup(
    val key: String,
    val locationLabel: String,
    val entries: List<FavoriteEntry>,
    /** 分组位置是否为媒体库根部（文件夹名与相对路径均为空）。 */
    val isLibraryRoot: Boolean = false,
)

/** 收藏页一次性操作消息；由 FavoritesRoute 按当前语言映射为 Snackbar 文案。 */
sealed interface FavoritesMessage {
    data object Removed : FavoritesMessage

    data class Restored(val title: String) : FavoritesMessage

    data object RemoveFailed : FavoritesMessage

    data class Hidden(val title: String) : FavoritesMessage

    data class Unhidden(val title: String) : FavoritesMessage

    data object HideFailed : FavoritesMessage

    data object UndoFailed : FavoritesMessage

    data class ClearedAll(val count: Int) : FavoritesMessage

    data object ClearAllFailed : FavoritesMessage
}

sealed interface FavoritesUiState {
    data object Loading : FavoritesUiState
    data class Ready(
        val groups: List<FavoriteGroup>,
        val stats: FavoritesStats = FavoritesStats(0, 0, 0),
        val filter: FavoritesFilter = FavoritesFilter.ALL,
        /** 当前生效的标签筛选 id；null 表示不按标签筛选。 */
        val selectedTagId: Long? = null,
        /** 可供筛选的标签摘要列表，来自 repository.tags.observeSummaries，按名称自然序。 */
        val tags: List<TagSummary> = emptyList(),
        val sortField: MediaSortField = MediaSortField.NAME,
        val sortDirection: SortDirection = SortDirection.ASC,
        /** 未应用标签筛选时的全部收藏数量，用于区分空库与筛选无结果。 */
        val allFavoritesCount: Int = 0,
        val message: FavoritesMessage? = null,
    ) : FavoritesUiState {
        /** 当前是否启用了标签筛选。 */
        val tagFilterActive: Boolean
            get() = selectedTagId != null
    }
}

private data class FavoritesBrowseOptions(
    val filter: FavoritesFilter = FavoritesFilter.ALL,
    val selectedTagId: Long? = null,
    val sortField: MediaSortField = MediaSortField.NAME,
    val sortDirection: SortDirection = SortDirection.ASC,
)

private data class FavoritesSource(
    val favorites: List<MediaItemEntity>,
    val folders: List<ImportedFolderEntity>,
)

private data class FavoritesTagContext(
    val pairs: List<MediaTagPair>,
    val tags: List<TagSummary>,
)

class FavoritesViewModel(
    private val repository: MediaRepository,
) : ViewModel() {
    private val browseOptions = MutableStateFlow(FavoritesBrowseOptions())
    private val message = MutableStateFlow<FavoritesMessage?>(null)
    private val tagSummaries = MutableStateFlow<List<TagSummary>>(emptyList())
    private val inFlightFavorites = mutableSetOf<Long>()
    private val inFlightHides = mutableSetOf<Long>()
    private var allFavoriteIds: List<Long> = emptyList()
    private var clearingAll = false
    private var lastRemoved: UndoSnapshot? = null
    private var lastHidden: UndoSnapshot? = null
    private var undoInFlight = false

    private data class UndoSnapshot(val mediaId: Long, val title: String)
    private val source = combine(
        repository.observeFavorites(),
        repository.observeFolders(),
    ) { favorites, folders ->
        FavoritesSource(favorites = favorites, folders = folders)
    }
    private val tagContext = combine(
        repository.tags.observeMediaTagPairs(),
        tagSummaries,
    ) { pairs, tags ->
        FavoritesTagContext(pairs = pairs, tags = tags)
    }

    init {
        viewModelScope.launch {
            repository.observeFavorites().collect { favorites ->
                allFavoriteIds = favorites.map { item -> item.id }
            }
        }
        viewModelScope.launch {
            repository.tags.observeSummaries().collect { summaries ->
                tagSummaries.value = summaries
                val selectedTagId = browseOptions.value.selectedTagId
                if (selectedTagId != null && summaries.none { tag -> tag.id == selectedTagId }) {
                    browseOptions.update { options ->
                        if (options.selectedTagId == selectedTagId) {
                            options.copy(selectedTagId = null)
                        } else {
                            options
                        }
                    }
                }
            }
        }
    }

    private val contentState = combine(
        source,
        browseOptions,
        tagContext,
    ) { sourceValue, options, tagContextValue ->
        val effectiveTagId = options.selectedTagId?.takeIf { tagId ->
            tagContextValue.tags.any { tag -> tag.id == tagId }
        }
        buildReadyState(
            favorites = sourceValue.favorites,
            folders = sourceValue.folders,
            options = options,
            effectiveTagId = effectiveTagId,
            tagContext = tagContextValue,
        )
    }

    val uiState: StateFlow<FavoritesUiState> =
        combine(
            contentState,
            message,
        ) { ready, currentMessage ->
            ready.copy(message = currentMessage)
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = FavoritesUiState.Loading,
        )

    fun setFilter(next: FavoritesFilter) {
        browseOptions.update { options ->
            if (options.filter == next) options else options.copy(filter = next)
        }
    }

    /** 选择标签筛选；传入 null 或标签列表中已不存在的 id 时取消标签筛选。 */
    fun setTagFilter(tagId: Long?) {
        val validTagId = tagId?.takeIf { id -> tagSummaries.value.any { tag -> tag.id == id } }
        browseOptions.update { options ->
            if (options.selectedTagId == validTagId) {
                options
            } else {
                options.copy(selectedTagId = validTagId)
            }
        }
    }

    /** 切换排序字段并即时重排当前收藏；仅在内存重算，不查库。 */
    fun setSortField(field: MediaSortField) {
        browseOptions.update { options ->
            if (options.sortField == field) options else options.copy(sortField = field)
        }
    }

    /** 切换排序方向并即时重排当前收藏；仅在内存重算，不查库。 */
    fun setSortDirection(direction: SortDirection) {
        browseOptions.update { options ->
            if (options.sortDirection == direction) {
                options
            } else {
                options.copy(sortDirection = direction)
            }
        }
    }

    /** 在升序与降序之间切换并即时重排当前收藏；仅在内存重算，不查库。 */
    fun toggleSortDirection() {
        browseOptions.update { options ->
            options.copy(
                sortDirection = if (options.sortDirection == SortDirection.ASC) {
                    SortDirection.DESC
                } else {
                    SortDirection.ASC
                },
            )
        }
    }

    /** 清除类型与标签筛选，保留当前排序。 */
    fun clearFilters() {
        browseOptions.update { options ->
            if (options.filter == FavoritesFilter.ALL && options.selectedTagId == null) {
                options
            } else {
                options.copy(filter = FavoritesFilter.ALL, selectedTagId = null)
            }
        }
    }

    /** 取消收藏；同媒体防重复提交，写库成功保存可撤销快照，失败提示重试，界面由 Room Flow 保持原值。 */
    fun removeFavorite(item: MediaItemEntity) {
        if (!inFlightFavorites.add(item.id)) return
        viewModelScope.launch {
            try {
                repository.setFavorite(item.id, false)
                lastRemoved = UndoSnapshot(mediaId = item.id, title = item.title)
                lastHidden = null
                message.value = FavoritesMessage.Removed
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                message.value = FavoritesMessage.RemoveFailed
            } finally {
                inFlightFavorites.remove(item.id)
            }
        }
    }

    /** 隐藏收藏条目：同媒体防重复提交，写 isHidden 成功保存可撤销快照并提示标题，失败提示重试。 */
    fun hideFavorite(item: MediaItemEntity) {
        if (!inFlightHides.add(item.id)) return
        viewModelScope.launch {
            try {
                val hidden = repository.setHidden(item.id, hidden = true)
                if (hidden) {
                    lastHidden = UndoSnapshot(mediaId = item.id, title = item.title)
                    lastRemoved = null
                    message.value = FavoritesMessage.Hidden(item.title)
                } else {
                    message.value = FavoritesMessage.HideFailed
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                message.value = FavoritesMessage.HideFailed
            } finally {
                inFlightHides.remove(item.id)
            }
        }
    }

    /** 撤销最近一次取消收藏或隐藏；成功清空快照并提示恢复结果，失败保留快照提示重试。 */
    fun undoLastAction() {
        if (undoInFlight) return
        val removed = lastRemoved
        if (removed != null) {
            if (!inFlightFavorites.add(removed.mediaId)) return
            undoInFlight = true
            viewModelScope.launch {
                try {
                    repository.setFavorite(removed.mediaId, true)
                    if (lastRemoved == removed) lastRemoved = null
                    message.value = FavoritesMessage.Restored(removed.title)
                } catch (cancellation: CancellationException) {
                    throw cancellation
                } catch (error: Exception) {
                    AppLog.failure("FavoritesViewModel", "undoRemoveFavorite", error)
                    message.value = FavoritesMessage.UndoFailed
                } finally {
                    inFlightFavorites.remove(removed.mediaId)
                    undoInFlight = false
                }
            }
            return
        }
        val hidden = lastHidden ?: return
        if (!inFlightHides.add(hidden.mediaId)) return
        undoInFlight = true
        viewModelScope.launch {
            try {
                val restored = repository.setHidden(hidden.mediaId, hidden = false)
                if (restored) {
                    if (lastHidden == hidden) lastHidden = null
                    message.value = FavoritesMessage.Unhidden(hidden.title)
                } else {
                    message.value = FavoritesMessage.UndoFailed
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (error: Exception) {
                AppLog.failure("FavoritesViewModel", "undoHideFavorite", error)
                message.value = FavoritesMessage.UndoFailed
            } finally {
                inFlightHides.remove(hidden.mediaId)
                undoInFlight = false
            }
        }
    }

    /** 批量取消全部收藏（用户经确认弹窗触发）；失败提示重试，成功后由 Room Flow 刷新列表。 */
    fun clearAllFavorites() {
        val ids = allFavoriteIds
        if (clearingAll || ids.isEmpty()) return
        clearingAll = true
        viewModelScope.launch {
            try {
                repository.setFavoriteBatch(ids, false)
                lastRemoved = null
                lastHidden = null
                message.value = FavoritesMessage.ClearedAll(ids.size)
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (error: Exception) {
                AppLog.failure("FavoritesViewModel", "clearAllFavorites", error)
                message.value = FavoritesMessage.ClearAllFailed
            } finally {
                clearingAll = false
            }
        }
    }

    fun consumeMessage() {
        message.value = null
    }

    private fun buildReadyState(
        favorites: List<MediaItemEntity>,
        folders: List<ImportedFolderEntity>,
        options: FavoritesBrowseOptions,
        effectiveTagId: Long?,
        tagContext: FavoritesTagContext,
    ): FavoritesUiState.Ready {
        val folderNames = folders.associate { it.id to it.name }
        val folderSourcePaths = folders.associate { it.id to it.sourcePath }
        val keys = favorites.map { item ->
            FavoritesKey(
                id = item.id,
                folderId = item.folderId,
                folderName = folderNames[item.folderId].orEmpty(),
                parentPath = item.parentPath,
                relativePath = item.relativePath,
                title = item.title,
                mediaType = item.mediaType,
                addedAt = item.addedAt,
                durationMs = item.durationMs,
                sizeBytes = item.sizeBytes,
                positionMs = item.positionMs,
            )
        }
        val tagsById = tagContext.tags.associateBy { it.id }
        val tagsByMedia = tagContext.pairs.groupBy { it.mediaId }
        val entriesById = favorites.associateBy { it.id }
        val groups = HomeLibraryPolicy.groupFavoritesByLocation(
            HomeLibraryPolicy.filterFavorites(
                favorites = keys,
                filter = options.filter,
                tagId = effectiveTagId,
                tagPairs = tagContext.pairs,
                sortField = options.sortField,
                sortDirection = options.sortDirection,
            ),
        ).mapNotNull { group ->
            val isLibraryRoot = folderSourcePaths[group.folderId]?.isBlank() == true &&
                group.parentPath.isBlank()
            val entries = group.itemIds.mapNotNull { id ->
                entriesById[id]?.let { item ->
                    FavoriteEntry(
                        item = item,
                        locationLabel = group.locationLabel,
                        tags = TagPolicy.sortSummaries(
                            tagsByMedia[item.id].orEmpty().mapNotNull { pair -> tagsById[pair.tagId] },
                        ),
                        isLibraryRoot = isLibraryRoot,
                    )
                }
            }
            if (entries.isEmpty()) {
                null
            } else {
                FavoriteGroup(
                    key = "${group.folderId}|${group.parentPath}",
                    locationLabel = group.locationLabel,
                    entries = entries,
                    isLibraryRoot = isLibraryRoot,
                )
            }
        }
        val tagScopedKeys = if (effectiveTagId == null) {
            keys
        } else {
            HomeLibraryPolicy.filterFavorites(
                favorites = keys,
                filter = FavoritesFilter.ALL,
                tagId = effectiveTagId,
                tagPairs = tagContext.pairs,
                sortField = options.sortField,
                sortDirection = options.sortDirection,
            )
        }
        return FavoritesUiState.Ready(
            groups = groups,
            stats = HomeLibraryPolicy.favoritesStats(tagScopedKeys),
            filter = options.filter,
            selectedTagId = effectiveTagId,
            tags = tagContext.tags,
            sortField = options.sortField,
            sortDirection = options.sortDirection,
            allFavoritesCount = keys.size,
        )
    }

    companion object {
        fun factory(repository: MediaRepository): ViewModelProvider.Factory = viewModelFactory {
            initializer { FavoritesViewModel(repository) }
        }
    }
}
