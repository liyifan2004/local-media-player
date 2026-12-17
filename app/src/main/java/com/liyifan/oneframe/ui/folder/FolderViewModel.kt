/*
[INPUT]: 依赖 androidx.lifecycle.ViewModel、viewModelScope 与 kotlinx.coroutines（Dispatchers、flow.flowOn 及 flow 操作符）；依赖 R.string 的 folder_* 字符串资源；依赖 data.MediaRepository、ImportedFolderEntity、MediaItemEntity；依赖 domain.RelativeFolderTree、FolderSearchPolicy、MediaBrowsePolicy、MediaSelectionPolicy、TagSummary 与排序/筛选类型；依赖同包 FolderPreferences、FolderPreferencesStore、SharedPreferencesFolderPreferencesStore、FolderMessage（FolderUiState.kt）、FolderTagError、FolderTagController、FolderTitleController
[OUTPUT]: 导出 FolderViewModel、pendingUndo 状态流、tagState（FolderTagUiState）与显示标题编辑入口 openTitleEditor/openTitleEditorForMedia/titleEditState/dismissTitleEditor/clearTitleEditError/renameMediaTitle、标签弹层入口 openTagDialog/openTagDialogForMedia/dismissTagDialog/toggleTagForSelected/createTagForSelected，以及排序筛选与多选批量操作方法（enterSelectionMode/setSortField/setSortDirection/setGridMode/setSearchQuery/toggleSearchRecursive/clearSearch/setTagFilter/clearFilters/toggleFavorite/removeSelectedMedia/undoLastRemoval）与消息发送入口 postInfoMessage；messages 为 Channel 驱动的 Flow
[POS]: ui/folder 的状态持有者。初始化恢复偏好并观察文件夹、条目、标签关联与摘要；folderContent 在后台线程按浏览选项与标签上下文计算子目录、过滤排序与标签映射，选中集合单独叠加避免每次勾选重算；标签被删除回落筛选时发送「已清除筛选」提示；toggleFavorite 对同一媒体去重、异常记录 AppLog 并提示失败；批量收藏/隐藏/观看/移除/撤销经 launchBatch 统一 batchJob 互斥、异常日志与失败消息；markSelectedWatched 区分全部成功、部分跳过（时长未知）与全部未知时长结果；hideSelectedMedia 提示恢复入口。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.folder

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.liyifan.oneframe.R
import com.liyifan.oneframe.data.ImportedFolderEntity
import com.liyifan.oneframe.data.MediaItemEntity
import com.liyifan.oneframe.data.MediaRepository
import com.liyifan.oneframe.domain.FolderDirectoryNode
import com.liyifan.oneframe.domain.FolderSearchPolicy
import com.liyifan.oneframe.domain.MediaBrowsePolicy
import com.liyifan.oneframe.domain.MediaTagPair
import com.liyifan.oneframe.domain.MediaSelectionPolicy
import com.liyifan.oneframe.domain.MediaSortField
import com.liyifan.oneframe.domain.MediaSortKey
import com.liyifan.oneframe.domain.MediaTypeFilter
import com.liyifan.oneframe.domain.PlaybackFilter
import com.liyifan.oneframe.domain.RelativeFolderTree
import com.liyifan.oneframe.domain.SortDirection
import com.liyifan.oneframe.domain.TagPolicy
import com.liyifan.oneframe.domain.TagSummary
import com.liyifan.oneframe.util.AppLog
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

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

private data class SelectionState(
    val ids: Set<Long>,
    val mode: Boolean,
)

private data class FolderContent(
    val folder: ImportedFolderEntity?,
    val allItems: List<MediaItemEntity>,
    val currentPath: String,
    val normalizedPath: String,
    val subfolders: List<FolderDirectoryNode>,
    val directoryItemCount: Int,
    val filteredItems: List<MediaItemEntity>,
    val options: BrowseOptions,
    val effectiveTagId: Long?,
    val tags: List<TagSummary>,
    val tagsByMediaId: Map<Long, List<TagSummary>>,
)

class FolderViewModel(
    private val repository: MediaRepository,
    private val folderId: Long,
    initialPath: String,
    private val preferencesStore: FolderPreferencesStore? = null,
    private val computeDispatcher: CoroutineDispatcher = Dispatchers.Default,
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
    private val selectionModeEnabled = MutableStateFlow(false)
    private val selectionState = combine(selectedIds, selectionModeEnabled) { ids, mode ->
        SelectionState(ids = ids, mode = mode)
    }
    private val _messages = Channel<FolderMessage>(Channel.BUFFERED)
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
    private val favoriteMutationsInFlight = mutableSetOf<Long>()
    private val tagController = FolderTagController(repository, viewModelScope) { message ->
        postMessage(message)
    }
    private val titleController = FolderTitleController(
        repository = repository,
        scope = viewModelScope,
        messageSink = { message -> postMessage(message) },
        onRenamed = { clearSelection() },
    )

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
                    if (browseOptions.value.selectedTagId == null) {
                        postMessage(FolderMessage.LocalizedInfo(R.string.folder_tag_filter_removed))
                    }
                }
            }
        }
    }

    /** 批量操作结果的单次提示消息，由目录页以 Snackbar 展示。 */
    val messages: Flow<FolderMessage> = _messages.receiveAsFlow()

    private fun postMessage(message: FolderMessage) {
        if (_messages.trySend(message).isFailure) {
            AppLog.w("Folder", "messageDropped: $message")
        }
    }

    /** 最近一次成功批量移除的撤销快照；仅保留最近一批，撤销成功或无移除结果时为空。 */
    val pendingUndo: StateFlow<MediaUndo?> = _pendingUndo.asStateFlow()

    /** 多选批量打标签弹层状态。 */
    val tagState: StateFlow<FolderTagUiState> = tagController.state

    /** 单条媒体显示标题编辑弹窗状态。 */
    val titleEditState: StateFlow<FolderTitleEditState> = titleController.state

    /** 向目录页 Snackbar 消息通道发送一条普通提示。 */
    fun postInfoMessage(text: String) {
        postMessage(FolderMessage.Info(text))
    }

    /**
     * 与选中集合无关的目录内容：仅在文件夹条目、路径、浏览选项或标签上下文变化时重算过滤排序与标签映射。
     */
    private val folderContent: Flow<FolderContent> = combine(
        folderItems,
        currentPath,
        browseOptions,
        tagContext,
    ) { folderAndItems, path, options, tagContextValue ->
        val folder = folderAndItems.folder
        val allItems = folderAndItems.items
        val effectiveTagId = options.selectedTagId?.takeIf { tagId ->
            tagContextValue.tags.any { tag -> tag.id == tagId }
        }
        if (folder == null) {
            FolderContent(
                folder = null,
                allItems = allItems,
                currentPath = path,
                normalizedPath = RelativeFolderTree.normalizePath(path),
                subfolders = emptyList(),
                directoryItemCount = 0,
                filteredItems = emptyList(),
                options = options,
                effectiveTagId = effectiveTagId,
                tags = tagContextValue.tags,
                tagsByMediaId = emptyMap(),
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
            val tagsById = tagContextValue.tags.associateBy { it.id }
            val tagsByMediaId = tagContextValue.pairs.groupBy { it.mediaId }.mapValues { (_, pairs) ->
                TagPolicy.sortSummaries(pairs.mapNotNull { pair -> tagsById[pair.tagId] })
            }
            FolderContent(
                folder = folder,
                allItems = allItems,
                currentPath = path,
                normalizedPath = normalizedPath,
                subfolders = subfolders,
                directoryItemCount = directoryItems.size,
                filteredItems = filteredItems,
                options = options,
                effectiveTagId = effectiveTagId,
                tags = tagContextValue.tags,
                tagsByMediaId = tagsByMediaId,
            )
        }
    }.flowOn(computeDispatcher)

    val uiState: StateFlow<FolderUiState> = combine(
        folderContent,
        selectionState,
    ) { content, rawSelection ->
        val options = content.options
        if (content.folder == null) {
            FolderUiState(
                isLoading = false,
                notFound = true,
                currentPath = content.currentPath,
                sortField = options.sortField,
                sortDirection = options.sortDirection,
                gridMode = options.gridMode,
                playbackFilter = options.playbackFilter,
                mediaTypeFilter = options.mediaTypeFilter,
                onlyFavorites = options.onlyFavorites,
                selectedTagId = content.effectiveTagId,
                tags = content.tags,
                searchQuery = options.searchQuery,
                searchRecursive = options.searchRecursive,
            )
        } else {
            val selectionTargets = content.filteredItems.map { it.toSelectionTarget() }
            val visibleSelectedIds = MediaSelectionPolicy.retainSelectable(
                selectedIds = rawSelection.ids,
                targets = selectionTargets,
            )
            FolderUiState(
                isLoading = false,
                folder = content.folder,
                currentPath = content.normalizedPath,
                subfolders = content.subfolders,
                items = content.filteredItems,
                allItems = content.allItems,
                totalMediaCount = content.allItems.size,
                sortField = options.sortField,
                sortDirection = options.sortDirection,
                gridMode = options.gridMode,
                playbackFilter = options.playbackFilter,
                mediaTypeFilter = options.mediaTypeFilter,
                onlyFavorites = options.onlyFavorites,
                selectedTagId = content.effectiveTagId,
                tags = content.tags,
                tagsByMediaId = content.tagsByMediaId,
                searchQuery = options.searchQuery,
                searchRecursive = options.searchRecursive,
                mediaInDirectoryCount = content.directoryItemCount,
                selectedIds = visibleSelectedIds,
                selectionMode = rawSelection.mode,
            )
        }
    }.flowOn(computeDispatcher).stateIn(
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

    /** 切换条目收藏标记并写库；同一媒体写库进行中时忽略重复点击，失败提示重试。 */
    fun toggleFavorite(item: MediaItemEntity) {
        if (!favoriteMutationsInFlight.add(item.id)) return
        viewModelScope.launch {
            try {
                repository.setFavorite(id = item.id, favorite = !item.isFavorite)
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (error: Exception) {
                AppLog.failure("Folder", "toggleFavorite", error, "mediaId=${item.id}")
                postMessage(FolderMessage.LocalizedInfo(R.string.folder_favorite_failed))
            } finally {
                favoriteMutationsInFlight.remove(item.id)
            }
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

    /** 进入多选模式（允许零选中），由顶栏「选择」入口调用。 */
    fun enterSelectionMode() {
        selectionModeEnabled.value = true
    }

    /** 切换当前可见媒体的选中状态；长按或选择模式下点按调用，并自动进入多选模式。 */
    fun toggleSelection(id: Long) {
        val target = uiState.value.items
            .firstOrNull { it.id == id }
            ?.toSelectionTarget()
            ?: return
        selectionModeEnabled.value = true
        selectedIds.update { current ->
            MediaSelectionPolicy.toggle(current, target)
        }
    }

    /** 全选当前可见的全部媒体条目并保持多选模式。 */
    fun selectAll() {
        val targets = uiState.value.items.map { it.toSelectionTarget() }
        if (targets.isEmpty()) return
        selectionModeEnabled.value = true
        selectedIds.value = MediaSelectionPolicy.selectAll(targets)
    }

    /** 清空多选集合并退出多选模式，同时关闭打标签与编辑标题弹层并清理临时状态。 */
    fun clearSelection() {
        selectedIds.value = emptySet()
        selectionModeEnabled.value = false
        tagController.reset()
        titleController.reset()
    }

    /** 为当前恰好选中的单个可见媒体打开标题编辑弹窗；仅选中单个媒体时生效。 */
    fun openTitleEditor() {
        val state = uiState.value
        val mediaIds = MediaSelectionPolicy.selectedMediaIds(
            state.selectedIds,
            state.items.map { it.toSelectionTarget() },
        )
        if (mediaIds.size != 1) return
        val mediaId = mediaIds.single()
        val item = state.items.firstOrNull { it.id == mediaId } ?: return
        titleController.open(mediaId = item.id, title = item.title, fileName = item.fileName)
    }

    /** 直接为单个媒体打开标题编辑弹窗，不要求先进入多选；与批量编辑共用同一控制器。 */
    fun openTitleEditorForMedia(mediaId: Long) {
        val item = uiState.value.allItems.firstOrNull { it.id == mediaId } ?: return
        titleController.open(mediaId = item.id, title = item.title, fileName = item.fileName)
    }

    /** 关闭标题编辑弹窗并清理临时状态；保存中忽略关闭请求。 */
    fun dismissTitleEditor() = titleController.dismiss()

    /** 清除标题编辑弹窗内的服务端结果错误。 */
    fun clearTitleEditError() = titleController.clearError()

    /** 提交标题编辑；成功后关闭弹窗、清空多选并发送「标题已更新」消息，失败保留弹窗并显示错误。 */
    fun renameMediaTitle(newTitle: String) = titleController.rename(newTitle)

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

    /** 直接为单个媒体打开标签弹层，不改动多选集合。 */
    fun openTagDialogForMedia(mediaId: Long) {
        if (mediaId <= 0L) return
        tagController.open(listOf(mediaId))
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
    fun createTagForSelected(rawName: String, onResult: (FolderTagError?) -> Unit) {
        tagController.createTag(rawName, onResult)
    }

    /** 退出多选模式的语义别名，供系统返回键与关闭按钮调用。 */
    fun exitSelection() = clearSelection()

    private fun selectedVisibleIds(state: FolderUiState): Set<Long> =
        MediaSelectionPolicy.retainSelectable(
            selectedIds = state.selectedIds,
            targets = state.items.map { it.toSelectionTarget() },
        )

    /**
     * 统一批量操作守卫：同一时间只运行一个批量任务；取消原样重抛；其他异常记录日志并发送 [failureMessage]。
     */
    private fun launchBatch(failureMessage: FolderMessage, block: suspend () -> Unit) {
        if (batchJob?.isActive == true) return
        batchJob = viewModelScope.launch {
            try {
                block()
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (error: Exception) {
                AppLog.failure("Folder", "batchOperation", error)
                postMessage(failureMessage)
            }
        }
    }

    /**
     * 把当前可见选中项批量设为 [favorite]。
     * 成功后清空选择并发出结果消息；写库失败保留选择并提示重试。
     */
    fun setSelectedFavorite(favorite: Boolean) {
        val state = uiState.value
        val visibleSelectedIds = selectedVisibleIds(state)
        if (visibleSelectedIds.isEmpty()) return
        val count = visibleSelectedIds.size
        launchBatch(FolderMessage.LocalizedInfo(R.string.folder_favorite_failed)) {
            repository.setFavoriteBatch(ids = visibleSelectedIds, favorite = favorite)
            clearSelection()
            val message = if (favorite) {
                FolderMessage.LocalizedInfo(
                    R.string.folder_favorite_success_format,
                    listOf(count),
                )
            } else {
                FolderMessage.LocalizedInfo(
                    R.string.folder_unfavorite_success_format,
                    listOf(count),
                )
            }
            postMessage(message)
        }
    }

    /** 把当前可见选中项批量标记为未观看：进度归零并移出历史，清空选择并提示结果。 */
    fun resetSelectedWatched() {
        val state = uiState.value
        val targets = state.items.map { it.toSelectionTarget() }
        val mediaIds = MediaSelectionPolicy.selectedMediaIds(state.selectedIds, targets)
        if (mediaIds.isEmpty()) return
        launchBatch(FolderMessage.LocalizedInfo(R.string.folder_mark_unwatched_failed)) {
            val affected = repository.resetWatchedBatch(mediaIds)
            if (affected > 0) {
                clearSelection()
                postMessage(
                    FolderMessage.LocalizedInfo(
                        R.string.folder_mark_unwatched_success_format,
                        listOf(affected),
                    ),
                )
            } else {
                postMessage(FolderMessage.LocalizedInfo(R.string.folder_mark_unwatched_failed))
            }
        }
    }

    /** 把当前可见选中项批量标记为已看完：写 positionMs=durationMs 并清空选择，失败提示重试。 */
    fun markSelectedWatched() {
        val state = uiState.value
        val targets = state.items.map { it.toSelectionTarget() }
        val mediaIds = MediaSelectionPolicy.selectedMediaIds(state.selectedIds, targets)
        if (mediaIds.isEmpty()) return
        val expectedKnownCount = state.items.count { it.id in mediaIds && it.durationMs > 0L }
        launchBatch(FolderMessage.LocalizedInfo(R.string.folder_mark_watched_failed)) {
            val affected = repository.setWatchedBatch(mediaIds)
            val skipped = (mediaIds.size - affected).coerceAtLeast(0)
            when {
                affected > 0 && skipped > 0 -> {
                    clearSelection()
                    postMessage(
                        FolderMessage.LocalizedInfo(
                            R.string.folder_mark_watched_partial_format,
                            listOf(affected, skipped),
                        ),
                    )
                }
                affected > 0 -> {
                    clearSelection()
                    postMessage(
                        FolderMessage.LocalizedInfo(
                            R.string.folder_mark_watched_success_format,
                            listOf(affected),
                        ),
                    )
                }
                expectedKnownCount == 0 -> postMessage(
                    FolderMessage.LocalizedInfo(R.string.folder_mark_watched_unknown_duration),
                )
                else -> postMessage(
                    FolderMessage.LocalizedInfo(R.string.folder_mark_watched_failed),
                )
            }
        }
    }

    /**
     * 把当前可见选中项批量设为隐藏（仅改 isHidden，不删库与原始文件）。
     * 成功后清空选择并发出隐藏数量消息；写库失败保留选择并提示重试。
     */
    fun hideSelectedMedia() {
        val state = uiState.value
        val visibleSelectedIds = selectedVisibleIds(state)
        if (visibleSelectedIds.isEmpty()) return
        launchBatch(FolderMessage.LocalizedInfo(R.string.folder_hide_failed)) {
            val affected = repository.setHiddenBatch(ids = visibleSelectedIds, hidden = true)
            if (affected > 0) {
                clearSelection()
                postMessage(
                    FolderMessage.LocalizedInfo(
                        R.string.folder_hide_success_format,
                        listOf(affected),
                    ),
                )
            } else {
                postMessage(FolderMessage.LocalizedInfo(R.string.folder_hide_failed))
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
        launchBatch(FolderMessage.LocalizedInfo(R.string.folder_removal_failed)) {
            val result = repository.removeMediaByIds(mediaIds)
            clearSelection()
            val text = removalMessage(result)
            val undo = mediaUndoFor(result, text)
            _pendingUndo.value = undo
            postMessage(removalFolderMessage(result, undoable = undo != null))
        }
    }

    /**
     * 撤销最近一次成功的批量移除：恢复快照条目并清空快照。
     * 无可撤销快照或批量操作进行中直接返回；恢复失败保留快照并提示重试。
     */
    fun undoLastRemoval() {
        val undo = _pendingUndo.value ?: return
        launchBatch(FolderMessage.LocalizedInfo(R.string.folder_restore_failed)) {
            repository.restoreMediaItems(undo.items)
            _pendingUndo.value = null
            postMessage(
                FolderMessage.LocalizedInfo(
                    R.string.folder_restore_success_format,
                    listOf(undo.items.size),
                ),
            )
        }
    }

    private fun MediaItemEntity.matchesBrowseOptions(options: BrowseOptions): Boolean =
        MediaBrowsePolicy.matchesPlaybackFilter(
            positionMs = positionMs,
            durationMs = durationMs,
            filter = options.playbackFilter,
            lastPlayedAt = lastPlayedAt,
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
