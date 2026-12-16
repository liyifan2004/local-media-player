/*
[INPUT]: 依赖 androidx.lifecycle.ViewModel、viewModelScope 与 kotlinx.coroutines.flow；依赖 data.MediaRepository、MediaRemovalResult、ImportedFolderEntity、MediaItemEntity；依赖 domain.RelativeFolderTree、FolderDirectoryNode、FolderSearchPolicy、MediaBrowsePolicy、MediaSelectionPolicy（MediaSelectionTarget）、TagSummary 与排序/筛选类型；依赖同包 FolderPreferences、FolderPreferencesStore、SharedPreferencesFolderPreferencesStore
[OUTPUT]: 导出 FolderViewModel、FolderUiState（含排序字段/方向、gridMode 网格/列表视图、观看状态、媒体类型、仅收藏与标签筛选、标签列表 tags 与派生 tagFilterActive、当前目录媒体总数、searchQuery/searchRecursive 与派生 isSearchActive/hasActiveFilters、选择集合 selectedIds 与派生 selectionMode，以及 setSortField/setSortDirection/setGridMode 写偏好、setSearchQuery/toggleSearchRecursive/clearSearch/setTagFilter/clearFilters/toggleFavorite/removeSelectedMedia/undoLastRemoval）、MediaUndo、FolderMessage（Info/Undoable）、pendingUndo 状态流、tagState（FolderTagUiState）与 openTagDialog/tagState/dismissTagDialog/toggleTagForSelected/createTagForSelected 标签弹层入口及内部扩展 MediaItemEntity.toSelectionTarget
[POS]: ui/folder 的状态持有者。初始化时经 FolderPreferencesStore 恢复排序字段、排序方向与网格/列表视图，setSortField/setSortDirection/setGridMode 变更时写回该存储；观察单个导入文件夹及其全部条目、经 repository.tags 观察全部媒体标签关联对与标签摘要，按当前相对目录计算直接子文件夹（名称自然序，降序时反转）与直属媒体（按目录/搜索 → 标签筛选 → 观看状态/类型/仅收藏 → 排序的顺序处理，未筛选的目录媒体数单独记录）；非搜索态保持目录浏览，搜索态经 FolderSearchPolicy 过滤当前目录直属或递归子目录媒体并隐藏子文件夹，结果复用相同标签筛选、排序与其余筛选；维护当前相对路径、向上跳转与选中标签，标签被删除时自动回落 null，切换目录保留标签筛选并清空搜索词与选择；维护媒体多选集合与多选模式（仅当前可见媒体可选，切换目录、筛选含标签、搜索词或递归开关时清空，排序保留），通过 MediaRepository 切换单条收藏、批量更新所选条目的收藏标记，并经 MediaSelectionPolicy.selectedMediaIds 提取媒体 id 调用 removeMediaByIds 批量移除媒体库记录，保存最近一次移除的实体快照到 pendingUndo 并发送可撤销或普通结果消息；undoLastRemoval 按快照经 restoreMediaItems 恢复最近一批条目、清空快照并发送恢复结果消息，失败保留快照提示重试；标签弹层委托 FolderTagController 持有弹层标签列表、所选媒体标签映射与逐项三态切换，清空选择时同步关闭并清理弹层状态。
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
import com.liyifan.oneframe.data.MediaRemovalResult
import com.liyifan.oneframe.data.MediaRepository
import com.liyifan.oneframe.domain.FolderDirectoryNode
import com.liyifan.oneframe.domain.FolderSearchPolicy
import com.liyifan.oneframe.domain.MediaBrowsePolicy
import com.liyifan.oneframe.domain.MediaTagPair
import com.liyifan.oneframe.domain.MediaSelectionPolicy
import com.liyifan.oneframe.domain.MediaSelectionTarget
import com.liyifan.oneframe.domain.MediaSortField
import com.liyifan.oneframe.domain.MediaSortKey
import com.liyifan.oneframe.domain.MediaTypeFilter
import com.liyifan.oneframe.domain.PlaybackFilter
import com.liyifan.oneframe.domain.RelativeFolderTree
import com.liyifan.oneframe.domain.SortDirection
import com.liyifan.oneframe.domain.TagSummary
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal fun MediaItemEntity.toSelectionTarget(): MediaSelectionTarget = MediaSelectionTarget(
    id = id,
    isMediaItem = true,
    isFavorite = isFavorite,
    durationMs = durationMs,
)

/** 最近一次成功批量移除的完整实体快照，供撤销恢复使用。 */
data class MediaUndo(
    val items: List<MediaItemEntity>,
    val message: String,
)

/** 目录页一次性提示消息；Undoable 由页面展示带「撤销」操作的 Snackbar。 */
sealed interface FolderMessage {
    val text: String

    data class Info(override val text: String) : FolderMessage

    data class Undoable(override val text: String) : FolderMessage
}

internal const val REMOVAL_FAILED_MESSAGE = "移除失败，请重试"
internal const val RESTORE_FAILED_MESSAGE = "恢复失败，请重试"

internal fun mediaUndoFor(result: MediaRemovalResult, message: String): MediaUndo? =
    if (result.removedItems.isEmpty()) {
        null
    } else {
        MediaUndo(items = result.removedItems, message = message)
    }

internal fun removalMessage(result: MediaRemovalResult): String = when {
    result.removedCount == 0 -> "所选媒体已不在媒体库中"
    result.missingCount > 0 ->
        "已移除 ${result.removedCount} 项，另有 ${result.missingCount} 项未找到"
    else -> "已从媒体库移除 ${result.removedCount} 项"
}

internal fun restoredMessage(count: Int): String = "已恢复 $count 项"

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
    /** 网格视图为 true，列表视图为 false；跨会话持久化。 */
    val gridMode: Boolean = true,
    val playbackFilter: PlaybackFilter = PlaybackFilter.ALL,
    val mediaTypeFilter: MediaTypeFilter = MediaTypeFilter.ALL,
    val onlyFavorites: Boolean = false,
    /** 当前选中的标签筛选 id；null 表示不按标签筛选。 */
    val selectedTagId: Long? = null,
    /** 可供筛选的标签摘要列表，来自 repository.tags.observeSummaries，按名称自然序。 */
    val tags: List<TagSummary> = emptyList(),
    val searchQuery: String = "",
    val searchRecursive: Boolean = false,
    /** 当前目录筛选前的直属媒体数；用于区分「目录没有媒体」与「筛选后无结果」。 */
    val mediaInDirectoryCount: Int = 0,
    /** 当前可见媒体中被选中的条目 id 集合；只包含当前可见项。 */
    val selectedIds: Set<Long> = emptySet(),
) {
    /** 有选中项即处于多选模式。 */
    val selectionMode: Boolean
        get() = selectedIds.isNotEmpty()

    /** 搜索词去除首尾空白后非空即处于搜索态；空白回退正常目录浏览。 */
    val isSearchActive: Boolean
        get() = FolderSearchPolicy.isSearchActive(searchQuery)

    /** 当前是否启用了标签筛选。 */
    val tagFilterActive: Boolean
        get() = selectedTagId != null

    /** 观看状态、媒体类型、仅收藏或标签任一筛选生效。 */
    val hasActiveFilters: Boolean
        get() = playbackFilter != PlaybackFilter.ALL ||
            mediaTypeFilter != MediaTypeFilter.ALL ||
            onlyFavorites ||
            selectedTagId != null
}

private data class BrowseOptions(
    val sortField: MediaSortField = MediaSortField.NAME,
    val sortDirection: SortDirection = SortDirection.ASC,
    val gridMode: Boolean = true,
    val playbackFilter: PlaybackFilter = PlaybackFilter.ALL,
    val mediaTypeFilter: MediaTypeFilter = MediaTypeFilter.ALL,
    val onlyFavorites: Boolean = false,
    val selectedTagId: Long? = null,
    val searchQuery: String = "",
    val searchRecursive: Boolean = false,
)

private data class FolderItems(
    val folder: ImportedFolderEntity?,
    val items: List<MediaItemEntity>,
)

private data class TagContext(
    val pairs: List<MediaTagPair>,
    val tags: List<TagSummary>,
)

class FolderViewModel(
    private val repository: MediaRepository,
    private val folderId: Long,
    initialPath: String,
    private val preferencesStore: FolderPreferencesStore? = null,
) : ViewModel() {
    private val initialPreferences = runCatching { preferencesStore?.load() }
        .getOrNull() ?: FolderPreferences()
    private val currentPath = MutableStateFlow(RelativeFolderTree.normalizePath(initialPath))
    private val browseOptions = MutableStateFlow(
        BrowseOptions(
            sortField = initialPreferences.sortField,
            sortDirection = initialPreferences.sortDirection,
            gridMode = initialPreferences.gridMode,
        ),
    )
    private val selectedIds = MutableStateFlow<Set<Long>>(emptySet())
    private val _messages = MutableSharedFlow<FolderMessage>(extraBufferCapacity = 8)
    private val _pendingUndo = MutableStateFlow<MediaUndo?>(null)
    private val tagSummaries = MutableStateFlow<List<TagSummary>>(emptyList())
    private val tagContext = combine(
        repository.tags.observeMediaTagPairs(),
        tagSummaries,
    ) { pairs, tags -> TagContext(pairs = pairs, tags = tags) }
    private val folderItems = combine(
        repository.observeFolderById(folderId),
        repository.observeItemsByFolder(folderId),
    ) { folder, items -> FolderItems(folder = folder, items = items) }
    private var batchJob: Job? = null
    private val tagController = FolderTagController(repository, viewModelScope) { message ->
        _messages.tryEmit(message)
    }

    init {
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

    /** 批量操作结果的单次提示消息，由目录页以 Snackbar 展示。 */
    val messages: SharedFlow<FolderMessage> = _messages.asSharedFlow()

    /** 最近一次成功批量移除的撤销快照；仅保留最近一批，撤销成功或无移除结果时为空。 */
    val pendingUndo: StateFlow<MediaUndo?> = _pendingUndo.asStateFlow()

    /** 多选批量打标签弹层状态。 */
    val tagState: StateFlow<FolderTagUiState> = tagController.state

    val uiState: StateFlow<FolderUiState> = combine(
        folderItems,
        currentPath,
        browseOptions,
        selectedIds,
        tagContext,
    ) { folderAndItems, path, options, rawSelectedIds, tagContextValue ->
        val folder = folderAndItems.folder
        val allItems = folderAndItems.items
        val effectiveTagId = options.selectedTagId?.takeIf { tagId ->
            tagContextValue.tags.any { tag -> tag.id == tagId }
        }
        if (folder == null) {
            FolderUiState(
                isLoading = false,
                notFound = true,
                currentPath = path,
                sortField = options.sortField,
                sortDirection = options.sortDirection,
                gridMode = options.gridMode,
                playbackFilter = options.playbackFilter,
                mediaTypeFilter = options.mediaTypeFilter,
                onlyFavorites = options.onlyFavorites,
                selectedTagId = effectiveTagId,
                tags = tagContextValue.tags,
                searchQuery = options.searchQuery,
                searchRecursive = options.searchRecursive,
            )
        } else {
            val normalizedPath = RelativeFolderTree.normalizePath(path)
            val searchActive = FolderSearchPolicy.isSearchActive(options.searchQuery)
            val subfolders = if (searchActive) {
                emptyList()
            } else {
                RelativeFolderTree.childDirectories(
                    parentPaths = allItems.map { it.parentPath },
                    currentPath = normalizedPath,
                ).let { directories ->
                    if (options.sortDirection == SortDirection.DESC) {
                        directories.reversed()
                    } else {
                        directories
                    }
                }
            }
            val directoryItems = allItems.filter {
                RelativeFolderTree.normalizePath(it.parentPath) == normalizedPath
            }
            val candidates = if (searchActive) {
                allItems.filter { item ->
                    FolderSearchPolicy.matches(
                        title = item.title,
                        fileName = item.fileName,
                        parentPath = item.parentPath,
                        currentPath = normalizedPath,
                        query = options.searchQuery,
                        recursive = options.searchRecursive,
                    )
                }
            } else {
                directoryItems
            }
            val tagMediaIds = MediaBrowsePolicy.mediaIdsForTag(effectiveTagId, tagContextValue.pairs)
            val filteredItems = candidates
                .filter { item -> MediaBrowsePolicy.matchesTag(item.id, tagMediaIds) }
                .filter { it.matchesBrowseOptions(options) }
                .sortedWith { first, second ->
                    MediaBrowsePolicy.compareMedia(
                        first = first.toSortKey(),
                        second = second.toSortKey(),
                        field = options.sortField,
                        direction = options.sortDirection,
                    )
                }
            val selectionTargets = filteredItems.map { it.toSelectionTarget() }
            val visibleSelectedIds = MediaSelectionPolicy.retainSelectable(
                selectedIds = rawSelectedIds,
                targets = selectionTargets,
            )
            FolderUiState(
                isLoading = false,
                folder = folder,
                currentPath = normalizedPath,
                subfolders = subfolders,
                items = filteredItems,
                totalMediaCount = allItems.size,
                sortField = options.sortField,
                sortDirection = options.sortDirection,
                gridMode = options.gridMode,
                playbackFilter = options.playbackFilter,
                mediaTypeFilter = options.mediaTypeFilter,
                onlyFavorites = options.onlyFavorites,
                selectedTagId = effectiveTagId,
                tags = tagContextValue.tags,
                searchQuery = options.searchQuery,
                searchRecursive = options.searchRecursive,
                mediaInDirectoryCount = directoryItems.size,
                selectedIds = visibleSelectedIds,
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = FolderUiState(
            currentPath = currentPath.value,
            sortField = initialPreferences.sortField,
            sortDirection = initialPreferences.sortDirection,
            gridMode = initialPreferences.gridMode,
        ),
    )

    fun openDirectory(path: String) {
        val normalized = RelativeFolderTree.normalizePath(path)
        if (normalized == currentPath.value) return
        currentPath.value = normalized
        resetSearchAndSelection()
    }

    /** 返回上一级相对目录；已在根目录时返回 false。 */
    fun navigateUp(): Boolean {
        val current = currentPath.value
        if (current.isEmpty()) return false
        currentPath.value = RelativeFolderTree.parentDirectory(current)
        resetSearchAndSelection()
        return true
    }

    /** 更新当前文件夹内搜索关键词；切换关键词时清空选择，空白关键词回退正常目录浏览。 */
    fun setSearchQuery(query: String) {
        if (browseOptions.value.searchQuery == query) return
        browseOptions.update { it.copy(searchQuery = query) }
        clearSelection()
    }

    /** 切换是否递归搜索子文件夹；切换时清空选择，避免批量操作作用于不可见结果。 */
    fun toggleSearchRecursive() {
        browseOptions.update { it.copy(searchRecursive = !it.searchRecursive) }
        clearSelection()
    }

    /** 清除搜索关键词并清空选择，返回正常目录浏览；空白关键词时保持现状。 */
    fun clearSearch() {
        if (browseOptions.value.searchQuery.isEmpty()) return
        browseOptions.update { it.copy(searchQuery = "") }
        clearSelection()
    }

    fun setSortField(field: MediaSortField) {
        browseOptions.update { it.copy(sortField = field) }
        persistPreferences()
    }

    fun setSortDirection(direction: SortDirection) {
        browseOptions.update { it.copy(sortDirection = direction) }
        persistPreferences()
    }

    /** 切换网格/列表视图并持久化；true 为网格，false 为列表。 */
    fun setGridMode(gridMode: Boolean) {
        if (browseOptions.value.gridMode == gridMode) return
        browseOptions.update { it.copy(gridMode = gridMode) }
        persistPreferences()
    }

    fun setPlaybackFilter(filter: PlaybackFilter) {
        if (browseOptions.value.playbackFilter == filter) return
        browseOptions.update { it.copy(playbackFilter = filter) }
        clearSelection()
    }

    fun setMediaTypeFilter(filter: MediaTypeFilter) {
        if (browseOptions.value.mediaTypeFilter == filter) return
        browseOptions.update { it.copy(mediaTypeFilter = filter) }
        clearSelection()
    }

    fun setOnlyFavorites(enabled: Boolean) {
        if (browseOptions.value.onlyFavorites == enabled) return
        browseOptions.update { it.copy(onlyFavorites = enabled) }
        clearSelection()
    }

    /** 设置标签筛选；null 清除标签筛选，切换时清空选择。 */
    fun setTagFilter(tagId: Long?) {
        if (browseOptions.value.selectedTagId == tagId) return
        browseOptions.update { it.copy(selectedTagId = tagId) }
        clearSelection()
    }

    /** 切换条目收藏标记并写库；界面由条目 Flow 即时刷新。 */
    fun toggleFavorite(item: MediaItemEntity) {
        viewModelScope.launch {
            repository.setFavorite(id = item.id, favorite = !item.isFavorite)
        }
    }

    /** 仅清空筛选条件（含标签筛选），保留排序设置。 */
    fun clearFilters() {
        browseOptions.update {
            it.copy(
                playbackFilter = PlaybackFilter.ALL,
                mediaTypeFilter = MediaTypeFilter.ALL,
                onlyFavorites = false,
                selectedTagId = null,
            )
        }
        clearSelection()
    }

    /** 切换当前可见媒体的选中状态；非可见或非媒体 id 被忽略。 */
    fun toggleSelection(id: Long) {
        val target = uiState.value.items
            .firstOrNull { it.id == id }
            ?.toSelectionTarget()
            ?: return
        selectedIds.update { current ->
            MediaSelectionPolicy.toggle(current, target)
        }
    }

    /** 全选当前可见的全部媒体条目。 */
    fun selectAll() {
        val targets = uiState.value.items.map { it.toSelectionTarget() }
        selectedIds.value = MediaSelectionPolicy.selectAll(targets)
    }

    /** 清空多选集合并退出多选模式，同时关闭打标签弹层并清理临时状态。 */
    fun clearSelection() {
        selectedIds.value = emptySet()
        tagController.reset()
    }

    /** 为当前可见选中媒体打开标签弹层；没有选中项时不操作。 */
    fun openTagDialog() {
        val state = uiState.value
        val mediaIds = MediaSelectionPolicy.selectedMediaIds(
            state.selectedIds,
            state.items.map { it.toSelectionTarget() },
        )
        if (mediaIds.isEmpty()) return
        tagController.open(mediaIds)
    }

    /** 关闭标签弹层并清理临时状态，保留当前选择。 */
    fun dismissTagDialog() {
        tagController.dismiss()
    }

    /** 切换单个标签在所选媒体集合上的关联状态；写库失败回滚并提示。 */
    fun toggleTagForSelected(tagId: Long) {
        tagController.toggleTag(tagId)
    }

    /** 在标签弹层内快速新建标签并自动关联到当前所选媒体。 */
    fun createTagForSelected(rawName: String, onResult: (String?) -> Unit) {
        tagController.createTag(rawName, onResult)
    }

    /** 退出多选模式的语义别名，供系统返回键与关闭按钮调用。 */
    fun exitSelection() = clearSelection()

    /**
     * 把当前可见选中项批量设为 [favorite]。
     * 成功后清空选择并发出结果消息；写库失败保留选择并提示重试。
     */
    fun setSelectedFavorite(favorite: Boolean) {
        val state = uiState.value
        val targets = state.items.map { it.toSelectionTarget() }
        val visibleSelectedIds = MediaSelectionPolicy.retainSelectable(state.selectedIds, targets)
        if (visibleSelectedIds.isEmpty()) return
        if (batchJob?.isActive == true) return
        val count = visibleSelectedIds.size
        batchJob = viewModelScope.launch {
            try {
                repository.setFavoriteBatch(ids = visibleSelectedIds, favorite = favorite)
                clearSelection()
                val text = if (favorite) "已收藏 $count 项" else "已取消收藏 $count 项"
                _messages.tryEmit(FolderMessage.Info(text))
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                _messages.tryEmit(FolderMessage.Info("收藏操作失败，请重试"))
            }
        }
    }

    /**
     * 从媒体库批量移除当前可见选中的媒体条目。
     * 成功后清空选择，保存实体快照并发出带「撤销」可点击或普通的结果消息；移除失败保留选择并提示重试。
     */
    fun removeSelectedMedia() {
        val state = uiState.value
        val targets = state.items.map { it.toSelectionTarget() }
        val mediaIds = MediaSelectionPolicy.selectedMediaIds(state.selectedIds, targets)
        if (mediaIds.isEmpty()) return
        if (batchJob?.isActive == true) return
        batchJob = viewModelScope.launch {
            try {
                val result = repository.removeMediaByIds(mediaIds)
                clearSelection()
                val text = removalMessage(result)
                val undo = mediaUndoFor(result, text)
                _pendingUndo.value = undo
                _messages.tryEmit(
                    if (undo == null) FolderMessage.Info(text) else FolderMessage.Undoable(text),
                )
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                _messages.tryEmit(FolderMessage.Info(REMOVAL_FAILED_MESSAGE))
            }
        }
    }

    /**
     * 撤销最近一次成功的批量移除：恢复快照条目并清空快照。
     * 无可撤销快照或批量操作进行中直接返回；恢复失败保留快照并提示重试。
     */
    fun undoLastRemoval() {
        val undo = _pendingUndo.value ?: return
        if (batchJob?.isActive == true) return
        batchJob = viewModelScope.launch {
            try {
                repository.restoreMediaItems(undo.items)
                _pendingUndo.value = null
                _messages.tryEmit(FolderMessage.Info(restoredMessage(undo.items.size)))
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                _messages.tryEmit(FolderMessage.Info(RESTORE_FAILED_MESSAGE))
            }
        }
    }

    private fun MediaItemEntity.matchesBrowseOptions(options: BrowseOptions): Boolean =
        MediaBrowsePolicy.matchesPlaybackFilter(
            positionMs = positionMs,
            durationMs = durationMs,
            filter = options.playbackFilter,
        ) && MediaBrowsePolicy.matchesMediaTypeFilter(
            mediaType = mediaType,
            filter = options.mediaTypeFilter,
        ) && MediaBrowsePolicy.matchesFavorite(
            isFavorite = isFavorite,
            onlyFavorites = options.onlyFavorites,
        )

    private fun persistPreferences() {
        val options = browseOptions.value
        val preferences = FolderPreferences(options.sortField, options.sortDirection, options.gridMode)
        runCatching { preferencesStore?.save(preferences) }
    }

    private fun resetSearchAndSelection() {
        browseOptions.update { it.copy(searchQuery = "") }
        clearSelection()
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
            preferencesStore: FolderPreferencesStore? = null,
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val application = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY]
                val store = preferencesStore
                    ?: application?.let { SharedPreferencesFolderPreferencesStore(it) }
                FolderViewModel(repository, folderId, initialPath, store)
            }
        }
    }
}
