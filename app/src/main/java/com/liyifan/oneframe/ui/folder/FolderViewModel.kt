/*
[INPUT]: 依赖 androidx.lifecycle（ViewModel、ViewModelProvider、SavedStateHandle）、kotlinx.coroutines（Dispatchers、ExperimentalCoroutinesApi、flow 操作符含 combine 五源/flatMapLatest/catch/first）；依赖 R.string 的 folder_* 字符串资源；依赖 data（MediaRepository、ImportedFolderEntity、MediaItemEntity）；依赖 domain（RelativeFolderTree、FolderSearchPolicy、MediaBrowsePolicy、MediaSelectionPolicy、TagSummary 与排序/筛选类型）；依赖 ui.components（UiActionResult、runUiAction、launchUiAction）；依赖同包 FolderPreferences、FolderPreferencesStore、SharedPreferencesFolderPreferencesStore、FolderMessage（FolderUiState.kt）、FolderTagError、FolderTagController、FolderTitleController、resolveFolderDetailPath 与 deriveFolderDetailItems（FolderContent.kt）
[OUTPUT]: 导出 FolderViewModel、pendingUndo 状态流、tagState（FolderTagUiState）与显示标题编辑入口 openTitleEditor/openTitleEditorForMedia/titleEditState/dismissTitleEditor/clearTitleEditError/renameMediaTitle、标签弹层入口 openTagDialog/openTagDialogForMedia/dismissTagDialog/toggleTagForSelected/createTagForSelected，以及排序筛选与多选批量操作方法（enterSelectionMode/setSortField/setSortDirection/setGridMode/setSearchQuery/toggleSearchRecursive/clearSearch/setTagFilter/clearFilters/toggleFavorite/deselectAll/hideMedia/removeMedia/hideSelectedMedia/removeSelectedMedia/undoLastRemoval/undoLastHide/retryLoad/selectDetailSubfolder/clearDetailSubfolder）与消息发送入口 postInfoMessage；messages 为 Channel 驱动的 Flow；文件内 internal 纯函数 resolveFolderInitialPath 与 internal 常量 FOLDER_STATE_CURRENT_PATH（folder_current_path）
[POS]: ui/folder 的状态持有者。初始化偏好读取与初始路径校验经共享 runUiAction 统一取消重抛与 AppLog 失败记录；偏好恢复与持久化（注入 preferencesDispatcher 在 IO 异步读取偏好，加载前以安全默认值渲染，失败记录 AppLog 并回退默认；用户已改或 SavedStateHandle 已有的字段不被覆盖）并从 SavedStateHandle 恢复目录路径/搜索词/筛选与网格状态，创建即把当前路径写入 FOLDER_STATE_CURRENT_PATH（供导航层读取目录条目真实路径），后续写入时同步保存以支持进程重建；展开宽度双窗格详情选中 detailSubfolderPath 由 MutableStateFlow 持有并经 SavedStateHandle（folder_detail_subfolder_path）与 rememberSaveable 等价的配置/进程重建路径保留，selectDetailSubfolder 只更新右栏详情选中（再次点击已选中项回落当前目录媒体）而不改变 currentPath，clearDetailSubfolder 清空详情选中，目录切换与搜索等重置路径时一并清空；folderContent 在后台线程按浏览选项与标签上下文计算子目录、过滤排序与标签映射，选中集合独立叠加避免每次勾选重算；选中子文件夹时以同一筛选排序管线计算其直接媒体并经 deriveFolderDetailItems 与当前目录直接媒体合并为 detailItems，搜索态 detailSubfolderPath 回落空串且 detailItems 等同搜索可见 items；选中/全选/标题编辑/标签弹层/批量收藏观看隐藏移除等所有可见媒体操作统一经 activeItems 取详情合并集合或当前 items；观察流异常映射为加载失败态并经 retryLoad 重订阅；经 repository.observeHiddenItems 过滤当前文件夹中 parentPath 等于当前目录的隐藏条目数 hiddenCount 供空目录区分全部媒体被隐藏，观察失败时回退 0 保留原空目录文案；标签被删除回落筛选时发送「已清除筛选」提示；toggleFavorite 对同一媒体去重并经 launchUiAction 记录失败日志与提示失败；批量收藏/隐藏/观看/移除/撤销经 launchBatch 统一 batchJob 互斥、取消重抛、AppLog 失败记录与失败消息；markSelectedWatched 区分全部成功、部分跳过（时长未知）与全部未知时长结果；hideMedia 与 hideSelectedMedia 共用隐藏管线保存隐藏 id 快照并发出带「撤销」消息，undoLastHide 恢复显示；removeMedia 与 removeSelectedMedia 共用移除管线，移除前快照标签关联与外挂字幕/歌词关联，undoLastRemoval 恢复条目、标签关联与字幕/歌词关联；deselectAll 只清空选择保持多选。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.folder

import androidx.lifecycle.SavedStateHandle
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
import com.liyifan.oneframe.ui.components.launchUiAction
import com.liyifan.oneframe.ui.components.runUiAction
import com.liyifan.oneframe.util.AppLog
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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
    val folder: ImportedFolderEntity? = null,
    val items: List<MediaItemEntity> = emptyList(),
    val failed: Boolean = false,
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
    val detailSubfolderPath: String = "",
    val detailFilteredItems: List<MediaItemEntity> = emptyList(),
    val options: BrowseOptions,
    val effectiveTagId: Long?,
    val tags: List<TagSummary>,
    val tagsByMediaId: Map<Long, List<TagSummary>>,
    val failed: Boolean = false,
)

/** SavedStateHandle 中当前目录相对路径的键，供目录条目持久化并被导航层读取以精确复用目录页。 */
internal const val FOLDER_STATE_CURRENT_PATH = "folder_current_path"

/** 校验初始相对目录是否存在；根目录总是有效，其余须出现在条目父路径构建的目录集合中。 */
internal fun resolveFolderInitialPath(requestedPath: String, parentPaths: List<String>): String {
    val normalized = RelativeFolderTree.normalizePath(requestedPath)
    if (normalized.isEmpty()) return ""
    return if (normalized in RelativeFolderTree.allDirectoryPaths(parentPaths)) normalized else ""
}

@OptIn(ExperimentalCoroutinesApi::class)
class FolderViewModel(
    private val repository: MediaRepository,
    private val folderId: Long,
    initialPath: String,
    private val preferencesStore: FolderPreferencesStore? = null,
    private val computeDispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val preferencesDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val savedStateHandle: SavedStateHandle? = null,
) : ViewModel() {
    private val savedSortField = savedStateHandle?.get<String>(STATE_SORT_FIELD)
    private val savedSortDirection = savedStateHandle?.get<String>(STATE_SORT_DIRECTION)
    private val savedGridMode = savedStateHandle?.get<Boolean>(STATE_GRID_MODE)
    private var sortFieldTouched = false
    private var sortDirectionTouched = false
    private var gridModeTouched = false
    private val currentPath = MutableStateFlow(
        RelativeFolderTree.normalizePath(
            savedStateHandle?.get<String>(FOLDER_STATE_CURRENT_PATH) ?: initialPath,
        ),
    )
    private val detailSubfolderPath = MutableStateFlow(
        RelativeFolderTree.normalizePath(
            savedStateHandle?.get<String>(STATE_DETAIL_SUBFOLDER_PATH).orEmpty(),
        ),
    )
    private val browseOptions = MutableStateFlow(
        BrowseOptions(
            sortField = parseSavedEnum(
                savedSortField,
                MediaSortField.entries,
                MediaSortField.NAME,
            ),
            sortDirection = parseSavedEnum(
                savedSortDirection,
                SortDirection.entries,
                SortDirection.ASC,
            ),
            gridMode = savedGridMode ?: true,
            playbackFilter = parseSavedEnum(
                savedStateHandle?.get<String>(STATE_PLAYBACK_FILTER),
                PlaybackFilter.entries,
                PlaybackFilter.ALL,
            ),
            mediaTypeFilter = parseSavedEnum(
                savedStateHandle?.get<String>(STATE_MEDIA_TYPE_FILTER),
                MediaTypeFilter.entries,
                MediaTypeFilter.ALL,
            ),
            onlyFavorites = savedStateHandle?.get<Boolean>(STATE_ONLY_FAVORITES) ?: false,
            selectedTagId = savedStateHandle?.get<Long>(STATE_TAG_ID),
            searchQuery = savedStateHandle?.get<String>(STATE_SEARCH_QUERY) ?: "",
            searchRecursive = savedStateHandle?.get<Boolean>(STATE_SEARCH_RECURSIVE) ?: false,
        ),
    )
    private val selectedIds = MutableStateFlow<Set<Long>>(emptySet())
    private val selectionModeEnabled = MutableStateFlow(false)
    private val selectionState = combine(selectedIds, selectionModeEnabled) { ids, mode ->
        SelectionState(ids = ids, mode = mode)
    }
    private val _messages = Channel<FolderMessage>(Channel.BUFFERED)
    private val _pendingUndo = MutableStateFlow<MediaUndo?>(null)
    private var pendingHideUndoIds: List<Long> = emptyList()
    private val tagSummaries = MutableStateFlow<List<TagSummary>>(emptyList())
    private val tagContext = combine(
        repository.tags.observeMediaTagPairs(),
        tagSummaries,
    ) { pairs, tags -> TagContext(pairs = pairs, tags = tags) }
    private val loadRetry = MutableStateFlow(0)
    private val folderItems = loadRetry.flatMapLatest {
        combine(
            repository.observeFolderById(folderId),
            repository.observeItemsByFolder(folderId),
        ) { folder, items -> FolderItems(folder = folder, items = items) }
            .catch { error ->
                AppLog.failure("Folder", "observeFolder", error, "folderId=$folderId")
                emit(FolderItems(failed = true))
            }
    }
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
        // 创建即写入当前路径，保证从目录进入播放页后导航层可读取同一路径判断能否复用目录条目。
        savedStateHandle?.let { handle ->
            if (handle.get<String>(FOLDER_STATE_CURRENT_PATH) != currentPath.value) {
                handle[FOLDER_STATE_CURRENT_PATH] = currentPath.value
            }
        }
        viewModelScope.launch {
            val loadedOutcome = runUiAction(
                tag = "Folder",
                action = "loadPreferences",
            ) {
                withContext(preferencesDispatcher) { preferencesStore?.load() }
            }
            val loadedPreferences = (
                if (loadedOutcome.isSuccess) loadedOutcome.value else null
                ) ?: FolderPreferences()
            applyLoadedPreferences(loadedPreferences)
        }
        viewModelScope.launch {
            val requestedPath = currentPath.value
            if (requestedPath.isNotEmpty()) {
                val pathOutcome = runUiAction(
                    tag = "Folder",
                    action = "resolveInitialPath",
                    detail = { "folderId=$folderId" },
                ) {
                    val folder = repository.observeFolderById(folderId).first()
                    if (folder == null) null else repository.observeItemsByFolder(folderId).first()
                }
                val items = if (pathOutcome.isSuccess) pathOutcome.value else null
                if (items != null) {
                    val resolved = resolveFolderInitialPath(requestedPath, items.map { it.parentPath })
                    if (resolved != requestedPath) {
                        if (currentPath.value == requestedPath) {
                            currentPath.value = resolved
                            persistState()
                            postMessage(FolderMessage.LocalizedInfo(R.string.folder_path_fallback_root))
                        }
                    }
                }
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
        detailSubfolderPath,
        browseOptions,
        tagContext,
    ) { folderAndItems, path, detailPath, options, tagContextValue ->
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
                failed = folderAndItems.failed,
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
            val effectiveDetailPath = if (searchActive) {
                ""
            } else {
                resolveFolderDetailPath(
                    currentPath = normalizedPath,
                    detailSubfolderPath = detailPath,
                    subfolderPaths = subfolders.map { subfolder -> subfolder.path },
                )
            }
            val tagMediaIds = MediaBrowsePolicy.mediaIdsForTag(effectiveTagId, tagContextValue.pairs)
            val filterAndSort: (List<MediaItemEntity>) -> List<MediaItemEntity> = { source ->
                source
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
            }
            val filteredItems = filterAndSort(candidates)
            val subfolderDetailItems = if (effectiveDetailPath.isEmpty()) {
                emptyList()
            } else {
                filterAndSort(
                    allItems.filter { item ->
                        RelativeFolderTree.normalizePath(item.parentPath) == effectiveDetailPath
                    },
                )
            }
            val detailFilteredItems = deriveFolderDetailItems(
                currentDirectoryItems = filteredItems,
                subfolderItems = subfolderDetailItems,
                detailSubfolderPath = effectiveDetailPath,
            )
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
                detailSubfolderPath = effectiveDetailPath,
                detailFilteredItems = detailFilteredItems,
                options = options,
                effectiveTagId = effectiveTagId,
                tags = tagContextValue.tags,
                tagsByMediaId = tagsByMediaId,
            )
        }
    }.flowOn(computeDispatcher)

    private val hiddenItems: StateFlow<List<MediaItemEntity>> = repository.observeHiddenItems()
        .catch { error ->
            AppLog.failure("Folder", "observeHiddenItems", error, "folderId=$folderId")
            emit(emptyList())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = emptyList(),
        )

    val uiState: StateFlow<FolderUiState> = combine(
        folderContent,
        selectionState,
        hiddenItems,
    ) { content, rawSelection, hiddenItemsValue ->
        val hiddenCountValue = hiddenItemsValue.count { item ->
            item.folderId == folderId &&
                RelativeFolderTree.isWithinDirectory(item.parentPath, content.normalizedPath)
        }
        val options = content.options
        if (content.failed) {
            FolderUiState(
                isLoading = false,
                loadFailed = true,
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
        } else if (content.folder == null) {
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
            val activeItems = if (content.detailSubfolderPath.isNotEmpty()) {
                content.detailFilteredItems
            } else {
                content.filteredItems
            }
            val selectionTargets = activeItems.map { it.toSelectionTarget() }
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
                detailSubfolderPath = content.detailSubfolderPath,
                detailItems = content.detailFilteredItems,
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
                hiddenCount = hiddenCountValue,
            )
        }
    }.flowOn(computeDispatcher).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = FolderUiState(
            currentPath = currentPath.value,
            sortField = browseOptions.value.sortField,
            sortDirection = browseOptions.value.sortDirection,
            gridMode = browseOptions.value.gridMode,
        ),
    )

    /** 重新订阅媒体库 Flow；用于加载失败后的重试。 */
    fun retryLoad() {
        loadRetry.update { it + 1 }
    }

    fun openDirectory(path: String) {
        val normalized = RelativeFolderTree.normalizePath(path)
        if (normalized == currentPath.value) return
        currentPath.value = normalized
        resetSearchAndSelection()
        persistState()
    }

    /** 展开宽度双窗格左栏选择子文件夹：只更新右栏详情媒体，不改变 currentPath；再次点击已选中项回落当前目录媒体。 */
    fun selectDetailSubfolder(path: String) {
        val normalized = RelativeFolderTree.normalizePath(path)
        if (normalized.isEmpty()) return
        val current = detailSubfolderPath.value
        val next = if (current == normalized) "" else normalized
        if (next == current) return
        detailSubfolderPath.value = next
        persistDetailSubfolderPath()
    }

    /** 清空双窗格左栏选中子文件夹，右栏回落当前目录直接媒体。 */
    fun clearDetailSubfolder() {
        if (detailSubfolderPath.value.isEmpty()) return
        detailSubfolderPath.value = ""
        persistDetailSubfolderPath()
    }

    /** 返回上一级相对目录；已在根目录时返回 false。 */
    fun navigateUp(): Boolean {
        val current = currentPath.value
        if (current.isEmpty()) return false
        currentPath.value = RelativeFolderTree.parentDirectory(current)
        resetSearchAndSelection()
        persistState()
        return true
    }

    /** 更新当前文件夹内搜索关键词；切换关键词时清空选择，空白关键词回退正常目录浏览。 */
    fun setSearchQuery(query: String) {
        if (browseOptions.value.searchQuery == query) return
        browseOptions.update { it.copy(searchQuery = query) }
        clearSelection()
        persistState()
    }

    /** 切换是否递归搜索子文件夹；切换时清空选择，避免批量操作作用于不可见结果。 */
    fun toggleSearchRecursive() {
        browseOptions.update { it.copy(searchRecursive = !it.searchRecursive) }
        clearSelection()
        persistState()
    }

    /** 清除搜索关键词并清空选择，返回正常目录浏览；空白关键词时保持现状。 */
    fun clearSearch() {
        if (browseOptions.value.searchQuery.isEmpty()) return
        browseOptions.update { it.copy(searchQuery = "") }
        clearSelection()
        persistState()
    }

    fun setSortField(field: MediaSortField) {
        sortFieldTouched = true
        browseOptions.update { it.copy(sortField = field) }
        persistPreferences()
        persistState()
    }

    fun setSortDirection(direction: SortDirection) {
        sortDirectionTouched = true
        browseOptions.update { it.copy(sortDirection = direction) }
        persistPreferences()
        persistState()
    }

    /** 切换网格/列表视图并持久化；true 为网格，false 为列表。 */
    fun setGridMode(gridMode: Boolean) {
        gridModeTouched = true
        if (browseOptions.value.gridMode == gridMode) return
        browseOptions.update { it.copy(gridMode = gridMode) }
        persistPreferences()
        persistState()
    }

    /** 合并异步加载的偏好：仅填充未被 SavedStateHandle 或用户操作覆盖的字段。 */
    private fun applyLoadedPreferences(loaded: FolderPreferences) {
        browseOptions.update { options ->
            options.copy(
                sortField = if (!sortFieldTouched && savedSortField == null) {
                    loaded.sortField
                } else {
                    options.sortField
                },
                sortDirection = if (!sortDirectionTouched && savedSortDirection == null) {
                    loaded.sortDirection
                } else {
                    options.sortDirection
                },
                gridMode = if (!gridModeTouched && savedGridMode == null) {
                    loaded.gridMode
                } else {
                    options.gridMode
                },
            )
        }
    }

    fun setPlaybackFilter(filter: PlaybackFilter) {
        if (browseOptions.value.playbackFilter == filter) return
        browseOptions.update { it.copy(playbackFilter = filter) }
        clearSelection()
        persistState()
    }

    fun setMediaTypeFilter(filter: MediaTypeFilter) {
        if (browseOptions.value.mediaTypeFilter == filter) return
        browseOptions.update { it.copy(mediaTypeFilter = filter) }
        clearSelection()
        persistState()
    }

    fun setOnlyFavorites(enabled: Boolean) {
        if (browseOptions.value.onlyFavorites == enabled) return
        browseOptions.update { it.copy(onlyFavorites = enabled) }
        clearSelection()
        persistState()
    }

    /** 设置标签筛选；null 清除标签筛选，切换时清空选择。 */
    fun setTagFilter(tagId: Long?) {
        if (browseOptions.value.selectedTagId == tagId) return
        browseOptions.update { it.copy(selectedTagId = tagId) }
        clearSelection()
        persistState()
    }

    /** 切换条目收藏标记并写库；同一媒体写库进行中时忽略重复点击，失败提示重试。 */
    fun toggleFavorite(item: MediaItemEntity) {
        if (!favoriteMutationsInFlight.add(item.id)) return
        viewModelScope.launchUiAction(
            tag = "Folder",
            action = "toggleFavorite",
            detail = { "mediaId=${item.id}" },
            onFailure = {
                postMessage(FolderMessage.LocalizedInfo(R.string.folder_favorite_failed))
            },
            onFinally = { favoriteMutationsInFlight.remove(item.id) },
        ) {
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
        persistState()
    }

    /** 进入多选模式（允许零选中），由顶栏「选择」入口调用。 */
    fun enterSelectionMode() {
        selectionModeEnabled.value = true
    }

    /** 当前可见媒体列表：双窗格选中子文件夹时取详情合并集合，否则保持当前目录/搜索可见媒体。 */
    private fun FolderUiState.activeItems(): List<MediaItemEntity> =
        if (this.detailSubfolderPath.isNotEmpty()) this.detailItems else this.items

    /** 切换当前可见媒体的选中状态；长按或选择模式下点按调用，并自动进入多选模式。 */
    fun toggleSelection(id: Long) {
        val target = uiState.value.activeItems()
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
        val targets = uiState.value.activeItems().map { it.toSelectionTarget() }
        if (targets.isEmpty()) return
        selectionModeEnabled.value = true
        selectedIds.value = MediaSelectionPolicy.selectAll(targets)
    }

    /** 只清空已选条目并保持多选模式，供操作栏「取消全选」使用。 */
    fun deselectAll() {
        selectedIds.value = emptySet()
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
        val visibleItems = state.activeItems()
        val mediaIds = MediaSelectionPolicy.selectedMediaIds(
            state.selectedIds,
            visibleItems.map { it.toSelectionTarget() },
        )
        if (mediaIds.size != 1) return
        val mediaId = mediaIds.single()
        val item = visibleItems.firstOrNull { it.id == mediaId } ?: return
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
            state.activeItems().map { it.toSelectionTarget() },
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
            targets = state.activeItems().map { it.toSelectionTarget() },
        )

    /**
     * 统一批量操作守卫：同一时间只运行一个批量任务；取消原样重抛；其他异常记录日志并发送 [failureMessage]。
     */
    private fun launchBatch(failureMessage: FolderMessage, block: suspend () -> Unit) {
        if (batchJob?.isActive == true) return
        batchJob = viewModelScope.launchUiAction(
            tag = "Folder",
            action = "batchOperation",
            onFailure = { postMessage(failureMessage) },
        ) {
            block()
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
                    R.plurals.folder_favorite_success_format,
                    listOf(count),
                    quantity = count,
                )
            } else {
                FolderMessage.LocalizedInfo(
                    R.plurals.folder_unfavorite_success_format,
                    listOf(count),
                    quantity = count,
                )
            }
            postMessage(message)
        }
    }

    /** 把当前可见选中项批量标记为未观看：进度归零并移出历史，清空选择并提示结果。 */
    fun resetSelectedWatched() {
        val state = uiState.value
        val targets = state.activeItems().map { it.toSelectionTarget() }
        val mediaIds = MediaSelectionPolicy.selectedMediaIds(state.selectedIds, targets)
        if (mediaIds.isEmpty()) return
        launchBatch(FolderMessage.LocalizedInfo(R.string.folder_mark_unwatched_failed)) {
            val affected = repository.resetWatchedBatch(mediaIds)
            if (affected > 0) {
                clearSelection()
                postMessage(
                    FolderMessage.LocalizedInfo(
                        R.plurals.folder_mark_unwatched_success_format,
                        listOf(affected),
                        quantity = affected,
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
        val targets = state.activeItems().map { it.toSelectionTarget() }
        val mediaIds = MediaSelectionPolicy.selectedMediaIds(state.selectedIds, targets)
        if (mediaIds.isEmpty()) return
        val expectedKnownCount = state.activeItems().count { it.id in mediaIds && it.durationMs > 0L }
        launchBatch(FolderMessage.LocalizedInfo(R.string.folder_mark_watched_failed)) {
            val affected = repository.setWatchedBatch(mediaIds)
            val skipped = (mediaIds.size - affected).coerceAtLeast(0)
            when {
                affected > 0 && skipped > 0 -> {
                    clearSelection()
                    postMessage(
                        FolderMessage.LocalizedInfo(
                            R.plurals.folder_mark_watched_partial_format,
                            listOf(affected, skipped),
                            quantity = affected,
                        ),
                    )
                }
                affected > 0 -> {
                    clearSelection()
                    postMessage(
                        FolderMessage.LocalizedInfo(
                            R.plurals.folder_mark_watched_success_format,
                            listOf(affected),
                            quantity = affected,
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
        hideMediaIds(visibleSelectedIds.toList())
    }

    /** 隐藏单个媒体（不要求进入多选）；沿用隐藏撤销快照与可撤销消息。 */
    fun hideMedia(mediaId: Long) {
        hideMediaIds(listOf(mediaId))
    }

    private fun hideMediaIds(ids: List<Long>) {
        if (ids.isEmpty()) return
        launchBatch(FolderMessage.LocalizedInfo(R.string.folder_hide_failed)) {
            val affected = repository.setHiddenBatch(ids = ids, hidden = true)
            if (affected > 0) {
                pendingHideUndoIds = ids
                clearSelection()
                postMessage(
                    FolderMessage.LocalizedUndoable(
                        R.plurals.folder_hide_success_format,
                        listOf(affected),
                        quantity = affected,
                        undoAction = FolderUndoAction.HIDE,
                    ),
                )
            } else {
                postMessage(FolderMessage.LocalizedInfo(R.string.folder_hide_failed))
            }
        }
    }

    /** 撤销最近一次批量隐藏：按快照恢复显示；无快照或批量操作进行中直接返回，失败保留快照并提示重试。 */
    fun undoLastHide() {
        val ids = pendingHideUndoIds
        if (ids.isEmpty()) return
        launchBatch(FolderMessage.LocalizedInfo(R.string.folder_unhide_failed)) {
            val affected = repository.setHiddenBatch(ids = ids, hidden = false)
            if (affected > 0) {
                pendingHideUndoIds = emptyList()
                postMessage(
                    FolderMessage.LocalizedInfo(
                        R.plurals.folder_unhide_success_format,
                        listOf(affected),
                        quantity = affected,
                    ),
                )
            } else {
                postMessage(FolderMessage.LocalizedInfo(R.string.folder_unhide_failed))
            }
        }
    }

    /**
     * 从媒体库批量移除当前可见选中的媒体条目。
     * 成功后清空选择，保存实体快照并发出带「撤销」可点击或普通的结果消息；移除失败保留选择并提示重试。
     */
    fun removeSelectedMedia() {
        val state = uiState.value
        val targets = state.activeItems().map { it.toSelectionTarget() }
        val mediaIds = MediaSelectionPolicy.selectedMediaIds(state.selectedIds, targets)
        if (mediaIds.isEmpty()) return
        removeMediaIds(mediaIds.toList())
    }

    /** 从媒体库移除单个媒体条目（不要求进入多选）；与批量移除共用快照撤销管线。 */
    fun removeMedia(mediaId: Long) {
        removeMediaIds(listOf(mediaId))
    }

    private fun removeMediaIds(mediaIds: List<Long>) {
        if (mediaIds.isEmpty()) return
        val state = uiState.value
        launchBatch(FolderMessage.LocalizedInfo(R.string.folder_removal_failed)) {
            val tagSnapshot = repository.tags.getTagIdsForMedia(mediaIds)
            val associationUris = state.allItems
                .filter { item -> item.id in mediaIds }
                .map { item -> item.uri }
                .ifEmpty {
                    state.activeItems().filter { item -> item.id in mediaIds }.map { item -> item.uri }
                }
            val associationSnapshot = repository.snapshotMediaAssociations(associationUris)
            val result = repository.removeMediaByIds(mediaIds)
            clearSelection()
            val text = removalMessage(result)
            val undo = mediaUndoFor(result, text, tagSnapshot, associationSnapshot)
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
            undo.tagIdsByMedia.forEach { (mediaId, tagIds) ->
                if (tagIds.isNotEmpty()) {
                    repository.tags.setTagsForMedia(listOf(mediaId), tagIds)
                }
            }
            repository.restoreMediaAssociations(undo.associations)
            _pendingUndo.value = null
            postMessage(
                FolderMessage.LocalizedInfo(
                    R.plurals.folder_restore_success_format,
                    listOf(undo.items.size),
                    quantity = undo.items.size,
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

    private fun persistState() {
        val handle = savedStateHandle ?: return
        val options = browseOptions.value
        handle[FOLDER_STATE_CURRENT_PATH] = currentPath.value
        handle[STATE_DETAIL_SUBFOLDER_PATH] = detailSubfolderPath.value
        handle[STATE_SORT_FIELD] = options.sortField.name
        handle[STATE_SORT_DIRECTION] = options.sortDirection.name
        handle[STATE_GRID_MODE] = options.gridMode
        handle[STATE_PLAYBACK_FILTER] = options.playbackFilter.name
        handle[STATE_MEDIA_TYPE_FILTER] = options.mediaTypeFilter.name
        handle[STATE_ONLY_FAVORITES] = options.onlyFavorites
        handle[STATE_TAG_ID] = options.selectedTagId
        handle[STATE_SEARCH_QUERY] = options.searchQuery
        handle[STATE_SEARCH_RECURSIVE] = options.searchRecursive
    }

    private fun persistDetailSubfolderPath() {
        val handle = savedStateHandle ?: return
        if (handle.get<String>(STATE_DETAIL_SUBFOLDER_PATH) != detailSubfolderPath.value) {
            handle[STATE_DETAIL_SUBFOLDER_PATH] = detailSubfolderPath.value
        }
    }

    private fun resetSearchAndSelection() {
        browseOptions.update { it.copy(searchQuery = "") }
        detailSubfolderPath.value = ""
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
            savedStateHandle: SavedStateHandle? = null,
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val application = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY]
                val store = preferencesStore
                    ?: application?.let { SharedPreferencesFolderPreferencesStore(it) }
                FolderViewModel(
                    repository = repository,
                    folderId = folderId,
                    initialPath = initialPath,
                    preferencesStore = store,
                    savedStateHandle = savedStateHandle,
                )
            }
        }

        private const val STATE_SORT_FIELD = "folder_sort_field"
        private const val STATE_SORT_DIRECTION = "folder_sort_direction"
        private const val STATE_GRID_MODE = "folder_grid_mode"
        private const val STATE_PLAYBACK_FILTER = "folder_playback_filter"
        private const val STATE_MEDIA_TYPE_FILTER = "folder_media_type_filter"
        private const val STATE_ONLY_FAVORITES = "folder_only_favorites"
        private const val STATE_TAG_ID = "folder_tag_id"
        private const val STATE_SEARCH_QUERY = "folder_search_query"
        private const val STATE_SEARCH_RECURSIVE = "folder_search_recursive"
        private const val STATE_DETAIL_SUBFOLDER_PATH = "folder_detail_subfolder_path"
    }
}

private fun <T : Enum<T>> parseSavedEnum(raw: String?, entries: List<T>, default: T): T =
    entries.firstOrNull { entry -> entry.name == raw } ?: default
