/*
[INPUT]: 依赖 androidx.lifecycle.ViewModel、ViewModelProvider、viewModelScope、SavedStateHandle、viewmodel.initializer、viewModelFactory、createSavedStateHandle、kotlinx.coroutines（CoroutineDispatcher、Dispatchers）与 kotlinx.coroutines.flow（SharingStarted、StateFlow、MutableStateFlow、combine、flowOn、stateIn、collect、update）；依赖 data.MediaRepository、MediaItemEntity、ImportedFolderEntity；依赖 domain.HomeLibraryPolicy、FavoritesKey、FavoritesFilter、FavoritesStats、MediaSortField、SortDirection、TagSummary、MediaTagPair；依赖 ui.components（AppUiMessage、AppUiUndoAction、appUiResource、appUiText、launchUiAction）
[OUTPUT]: 导出 FavoritesViewModel（可选 SavedStateHandle 持久化筛选类型、标签 id 与排序）、FavoritesUiState（Loading / Error / Ready，含 filter、selectedTagId、tags、sortField、sortDirection、allFavoritesCount、hiddenFavoritesCount、totalFavoritesCount 与 message）、FavoritesMessage（Removed / Restored / RemovedBatch / RestoredBatch / RemoveFailed / Hidden / Unhidden / HideFailed / UndoFailed / ClearedAll / ClearAllFailed 资源化消息模型）与 FavoritesMessage.toUiMessage() 统一消息薄映射、FavoriteEntry 与 FavoriteGroup（含结构化 isLibraryRoot）
[POS]: ui/favorites 的状态持有者。注入 computationDispatcher（默认 Dispatchers.Default）与可选 SavedStateHandle，将收藏筛选排序分组与统计的派生（contentState，仅依赖收藏、文件夹、浏览选项与标签上下文）与 uiState 链经 flowOn(computationDispatcher) 移出主线程，筛选类型、标签 id、排序字段与排序方向经 SavedStateHandle 持久化并在进程重建后恢复，并与一次性消息展示解耦，消息变化只复制 Ready.message 而不触发收藏全量重算；标签摘要与标签关联流同受 retryTrigger.flatMapLatest 驱动，retryLoad 同时重启收藏/文件夹与标签收集；标签删除时自动回落未选标签；用 HomeLibraryPolicy.filterFavorites 生成筛选并排序的收藏项、favoritesStats 按当前标签筛选范围汇总总数与类型计数、groupFavoritesByLocation 生成位置分组并按文件夹 sourcePath 为空且 parentPath 为空写入结构化 isLibraryRoot；Ready.allFavoritesCount 保留未筛选可见收藏总数供空库判定、hiddenFavoritesCount 记录隐藏中的收藏数量与 totalFavoritesCount 提供全量计数；排序变更仅在内存重算不查库；提供 setFilter、setTagFilter、clearFilters、setSortField、setSortDirection、toggleSortDirection、removeFavorite、removeFavorites（批量取消收藏所选保存快照并发出 RemovedBatch 消息）与 hideFavorite（同媒体防重复提交，成功按媒体 id 保存可撤销快照并提示带目标的结果/失败）、undoRemoveFavorite(mediaId)/undoRemoveFavorites(mediaIds)/undoHideFavorite(mediaId) 按目标恢复收藏或显示（失败保留快照并提示）、undoLastAction 兼容最近快照回退、clearAllFavorites（批量取消全部收藏含隐藏中的收藏并提示总数/失败）与 consumeMessage；全部一次性写库动作经共享 launchUiAction 统一取消重抛、AppLog 失败记录、忙碌/在途清理与消息映射；收藏数据流异常捕获为 Error 状态并支持 retryLoad 重订阅（参考 Home/Hidden）；收藏页顶栏复用共享 AppPlayQueueMenu 支持播放全部/随机播放/导出 M3U 并写入 PlaybackQueueHandoff
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */


package com.liyifan.oneframe.ui.favorites

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.liyifan.oneframe.R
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
import com.liyifan.oneframe.ui.components.AppUiMessage
import com.liyifan.oneframe.ui.components.AppUiUndoAction
import com.liyifan.oneframe.ui.components.appUiResource
import com.liyifan.oneframe.ui.components.appUiText
import com.liyifan.oneframe.ui.components.launchUiAction
import com.liyifan.oneframe.util.AppLog
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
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

/** 收藏页一次性操作消息；由 FavoritesRoute 按当前语言映射为 Snackbar 文案并携带撤销目标媒体 id。 */
sealed interface FavoritesMessage {
    data class Removed(val mediaId: Long, val title: String) : FavoritesMessage

    data class Restored(val title: String) : FavoritesMessage

    data class RemovedBatch(val mediaIds: List<Long>) : FavoritesMessage

    data class RestoredBatch(val count: Int) : FavoritesMessage

    data object RemoveFailed : FavoritesMessage

    data class Hidden(val title: String, val mediaId: Long) : FavoritesMessage

    data class Unhidden(val title: String) : FavoritesMessage

    data object HideFailed : FavoritesMessage

    data object UndoFailed : FavoritesMessage

    data class ClearedAll(val count: Int) : FavoritesMessage

    data object ClearAllFailed : FavoritesMessage
}

/** 收藏消息到统一一次性消息模型的薄映射：保留各消息语义与撤销目标。 */
internal fun FavoritesMessage.toUiMessage(): AppUiMessage = when (this) {
    is FavoritesMessage.Removed -> appUiResource(
        R.string.favorites_message_removed,
        undoAction = AppUiUndoAction.of(kind = "REMOVE", id = mediaId),
    )
    is FavoritesMessage.Restored -> appUiResource(
        R.string.favorites_message_restored_format,
        args = listOf(title),
    )
    is FavoritesMessage.RemovedBatch -> appUiResource(
        R.plurals.favorites_message_removed_selected_format,
        args = listOf(mediaIds.size),
        quantity = mediaIds.size,
        undoAction = AppUiUndoAction.ofIds(kind = "REMOVE_BATCH", ids = mediaIds),
    )
    is FavoritesMessage.RestoredBatch -> appUiResource(
        R.plurals.favorites_message_restored_selected_format,
        args = listOf(count),
        quantity = count,
    )
    FavoritesMessage.RemoveFailed -> appUiResource(R.string.favorites_message_remove_failed)
    is FavoritesMessage.Hidden -> appUiResource(
        R.string.favorites_message_hidden_format,
        args = listOf(title),
        undoAction = AppUiUndoAction.of(kind = "HIDE", id = mediaId),
    )
    is FavoritesMessage.Unhidden -> appUiResource(
        R.string.favorites_message_unhidden_format,
        args = listOf(title),
    )
    FavoritesMessage.HideFailed -> appUiResource(R.string.favorites_message_hide_failed)
    FavoritesMessage.UndoFailed -> appUiResource(R.string.favorites_message_undo_failed)
    is FavoritesMessage.ClearedAll -> appUiResource(
        R.plurals.favorites_message_cleared_all_format,
        args = listOf(count),
        quantity = count,
    )
    FavoritesMessage.ClearAllFailed -> appUiResource(R.string.favorites_message_clear_all_failed)
}

sealed interface FavoritesUiState {
    data object Loading : FavoritesUiState
    data object Error : FavoritesUiState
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
        /** 未应用标签筛选时的全部可见收藏数量，用于区分空库与筛选无结果。 */
        val allFavoritesCount: Int = 0,
        /** 隐藏媒体中仍标记为收藏的数量，用于清除全部计数与弹窗说明。 */
        val hiddenFavoritesCount: Int = 0,
        val message: FavoritesMessage? = null,
    ) : FavoritesUiState {
        /** 当前是否启用了标签筛选。 */
        val tagFilterActive: Boolean
            get() = selectedTagId != null

        /** 全部收藏总数：可见收藏加隐藏中的收藏，供清除全部入口与确认弹窗计数。 */
        val totalFavoritesCount: Int
            get() = allFavoritesCount + hiddenFavoritesCount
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

private sealed interface FavoritesLoad {
    data object Loading : FavoritesLoad
    data object Error : FavoritesLoad
    data class Data(val source: FavoritesSource) : FavoritesLoad
}

private sealed interface FavoritesContent {
    data object Loading : FavoritesContent
    data object Error : FavoritesContent
    data class Ready(val state: FavoritesUiState.Ready) : FavoritesContent
}

@OptIn(ExperimentalCoroutinesApi::class)
class FavoritesViewModel(
    private val repository: MediaRepository,
    private val computationDispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val savedStateHandle: SavedStateHandle? = null,
) : ViewModel() {
    private val browseOptions = MutableStateFlow(initialBrowseOptions(savedStateHandle))
    private val message = MutableStateFlow<FavoritesMessage?>(null)
    private val tagSummaries = MutableStateFlow<List<TagSummary>>(emptyList())
    private val inFlightFavorites = mutableSetOf<Long>()
    private val inFlightHides = mutableSetOf<Long>()
    private var allFavoriteIds: List<Long> = emptyList()
    private val hiddenFavoriteIds = MutableStateFlow<List<Long>>(emptyList())
    private var clearingAll = false
    private val removedSnapshots = LinkedHashMap<Long, UndoSnapshot>()
    private val hiddenSnapshots = LinkedHashMap<Long, UndoSnapshot>()

    private data class UndoSnapshot(val mediaId: Long, val title: String)
    private val retryTrigger = MutableStateFlow(0)
    private val source = retryTrigger.flatMapLatest {
        combine(
            repository.observeFavorites(),
            repository.observeFolders(),
        ) { favorites, folders ->
            FavoritesSource(favorites = favorites, folders = folders)
        }.map<FavoritesSource, FavoritesLoad> { FavoritesLoad.Data(it) }
            .onStart { emit(FavoritesLoad.Loading) }
            .catch { error ->
                AppLog.failure("FavoritesViewModel", "observeFavorites", error)
                emit(FavoritesLoad.Error)
            }
    }
    private val tagContext = retryTrigger.flatMapLatest {
        combine(
            repository.tags.observeMediaTagPairs().catch { error ->
                AppLog.failure("FavoritesViewModel", "observeMediaTagPairs", error)
                emit(emptyList())
            },
            tagSummaries,
        ) { pairs, tags ->
            FavoritesTagContext(pairs = pairs, tags = tags)
        }
    }

    init {
        viewModelScope.launchUiAction(
            tag = "FavoritesViewModel",
            action = "trackFavoriteIds",
        ) {
            repository.observeFavorites().collect { favorites ->
                allFavoriteIds = favorites.map { item -> item.id }
            }
        }
        viewModelScope.launchUiAction(
            tag = "FavoritesViewModel",
            action = "trackHiddenFavoriteIds",
        ) {
            repository.observeHiddenItems().collect { hiddenItems ->
                hiddenFavoriteIds.value = hiddenItems
                    .filter { item -> item.isFavorite }
                    .map { item -> item.id }
            }
        }
        viewModelScope.launchUiAction(
            tag = "FavoritesViewModel",
            action = "observeTags",
        ) {
            retryTrigger.flatMapLatest {
                repository.tags.observeSummaries().catch { error ->
                    AppLog.failure("FavoritesViewModel", "observeTags", error)
                    emit(emptyList())
                }
            }.collect { summaries ->
                tagSummaries.value = summaries
                val selectedTagId = browseOptions.value.selectedTagId
                if (selectedTagId != null && summaries.none { tag -> tag.id == selectedTagId }) {
                    browseOptions.update { options ->
                        if (options.selectedTagId == selectedTagId) {
                            savedStateHandle?.set<Long?>(KEY_TAG_ID, null)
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
    ) { load, options, tagContextValue ->
        when (load) {
            FavoritesLoad.Loading -> FavoritesContent.Loading
            FavoritesLoad.Error -> FavoritesContent.Error
            is FavoritesLoad.Data -> {
                val effectiveTagId = options.selectedTagId?.takeIf { tagId ->
                    tagContextValue.tags.any { tag -> tag.id == tagId }
                }
                FavoritesContent.Ready(
                    buildReadyState(
                        favorites = load.source.favorites,
                        folders = load.source.folders,
                        options = options,
                        effectiveTagId = effectiveTagId,
                        tagContext = tagContextValue,
                    ),
                )
            }
        }
    }.flowOn(computationDispatcher)

    val uiState: StateFlow<FavoritesUiState> =
        combine(
            contentState,
            message,
            hiddenFavoriteIds,
        ) { content, currentMessage, hiddenFavorites ->
            when (content) {
                FavoritesContent.Loading -> FavoritesUiState.Loading
                FavoritesContent.Error -> FavoritesUiState.Error
                is FavoritesContent.Ready -> content.state.copy(
                    hiddenFavoritesCount = hiddenFavorites.size,
                    message = currentMessage,
                )
            }
        }.flowOn(computationDispatcher).stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = FavoritesUiState.Loading,
        )

    /** 重新订阅收藏、文件夹与标签流；加载失败后由页面重试调用。 */
    fun retryLoad() {
        retryTrigger.update { it + 1 }
    }

    fun setFilter(next: FavoritesFilter) {
        browseOptions.update { options ->
            if (options.filter == next) {
                options
            } else {
                savedStateHandle?.set(KEY_FILTER, next.name)
                options.copy(filter = next)
            }
        }
    }

    /** 选择标签筛选；传入 null 或标签列表中已不存在的 id 时取消标签筛选。 */
    fun setTagFilter(tagId: Long?) {
        val validTagId = tagId?.takeIf { id -> tagSummaries.value.any { tag -> tag.id == id } }
        browseOptions.update { options ->
            if (options.selectedTagId == validTagId) {
                options
            } else {
                savedStateHandle?.set<Long?>(KEY_TAG_ID, validTagId)
                options.copy(selectedTagId = validTagId)
            }
        }
    }

    /** 切换排序字段并即时重排当前收藏；仅在内存重算，不查库。 */
    fun setSortField(field: MediaSortField) {
        browseOptions.update { options ->
            if (options.sortField == field) {
                options
            } else {
                savedStateHandle?.set(KEY_SORT_FIELD, field.name)
                options.copy(sortField = field)
            }
        }
    }

    /** 切换排序方向并即时重排当前收藏；仅在内存重算，不查库。 */
    fun setSortDirection(direction: SortDirection) {
        browseOptions.update { options ->
            if (options.sortDirection == direction) {
                options
            } else {
                savedStateHandle?.set(KEY_SORT_DIRECTION, direction.name)
                options.copy(sortDirection = direction)
            }
        }
    }

    /** 在升序与降序之间切换并即时重排当前收藏；仅在内存重算，不查库。 */
    fun toggleSortDirection() {
        browseOptions.update { options ->
            val nextDirection = if (options.sortDirection == SortDirection.ASC) {
                SortDirection.DESC
            } else {
                SortDirection.ASC
            }
            savedStateHandle?.set(KEY_SORT_DIRECTION, nextDirection.name)
            options.copy(sortDirection = nextDirection)
        }
    }

    /** 清除类型与标签筛选，保留当前排序。 */
    fun clearFilters() {
        browseOptions.update { options ->
            if (options.filter == FavoritesFilter.ALL && options.selectedTagId == null) {
                options
            } else {
                savedStateHandle?.set(KEY_FILTER, FavoritesFilter.ALL.name)
                savedStateHandle?.set<Long?>(KEY_TAG_ID, null)
                options.copy(filter = FavoritesFilter.ALL, selectedTagId = null)
            }
        }
    }

    /** 取消收藏；同媒体防重复提交，写库成功保存可撤销快照，失败提示重试，界面由 Room Flow 保持原值。 */
    fun removeFavorite(item: MediaItemEntity) {
        if (!inFlightFavorites.add(item.id)) return
        viewModelScope.launchUiAction(
            tag = "FavoritesViewModel",
            action = "removeFavorite",
            detail = { "mediaId=${item.id}" },
            onSuccess = {
                removedSnapshots[item.id] = UndoSnapshot(mediaId = item.id, title = item.title)
                message.value = FavoritesMessage.Removed(item.id, item.title)
            },
            onFailure = { message.value = FavoritesMessage.RemoveFailed },
            onFinally = { inFlightFavorites.remove(item.id) },
        ) {
            repository.setFavorite(item.id, false)
        }
    }

    /**
     * 批量取消收藏所选条目：按媒体去重并防重复提交，写库成功按媒体保存可撤销快照并发出批量消息，
     * 失败复用取消收藏失败提示，界面由 Room Flow 保持原值。
     */
    fun removeFavorites(items: List<MediaItemEntity>) {
        if (clearingAll) return
        val targets = items.distinctBy { it.id }.filter { item -> inFlightFavorites.add(item.id) }
        if (targets.isEmpty()) return
        viewModelScope.launchUiAction(
            tag = "FavoritesViewModel",
            action = "removeFavorites",
            onSuccess = {
                targets.forEach { item ->
                    removedSnapshots[item.id] = UndoSnapshot(mediaId = item.id, title = item.title)
                }
                message.value = FavoritesMessage.RemovedBatch(targets.map { item -> item.id })
            },
            onFailure = { message.value = FavoritesMessage.RemoveFailed },
            onFinally = { targets.forEach { item -> inFlightFavorites.remove(item.id) } },
        ) {
            repository.setFavoriteBatch(targets.map { item -> item.id }, false)
        }
    }

    /**
     * 撤销批量取消收藏：按快照恢复指定媒体收藏并移除对应快照，成功发出恢复总数消息，
     * 失败保留快照并复用撤销失败提示。
     */
    fun undoRemoveFavorites(mediaIds: List<Long>) {
        val targets = mediaIds.distinct()
            .mapNotNull { id -> removedSnapshots[id] }
            .filter { snapshot -> inFlightFavorites.add(snapshot.mediaId) }
        if (targets.isEmpty()) return
        viewModelScope.launchUiAction(
            tag = "FavoritesViewModel",
            action = "undoRemoveFavorites",
            onSuccess = {
                targets.forEach { snapshot ->
                    if (removedSnapshots[snapshot.mediaId] == snapshot) {
                        removedSnapshots.remove(snapshot.mediaId)
                    }
                }
                message.value = FavoritesMessage.RestoredBatch(targets.size)
            },
            onFailure = { message.value = FavoritesMessage.UndoFailed },
            onFinally = { targets.forEach { snapshot -> inFlightFavorites.remove(snapshot.mediaId) } },
        ) {
            repository.setFavoriteBatch(targets.map { snapshot -> snapshot.mediaId }, true)
        }
    }

    /** 隐藏收藏条目：同媒体防重复提交，写 isHidden 成功保存可撤销快照并提示标题，失败提示重试。 */
    fun hideFavorite(item: MediaItemEntity) {
        if (!inFlightHides.add(item.id)) return
        viewModelScope.launchUiAction(
            tag = "FavoritesViewModel",
            action = "hideFavorite",
            detail = { "mediaId=${item.id}" },
            onSuccess = { hidden ->
                if (hidden) {
                    hiddenSnapshots[item.id] = UndoSnapshot(mediaId = item.id, title = item.title)
                    message.value = FavoritesMessage.Hidden(item.title, item.id)
                } else {
                    message.value = FavoritesMessage.HideFailed
                }
            },
            onFailure = { message.value = FavoritesMessage.HideFailed },
            onFinally = { inFlightHides.remove(item.id) },
        ) {
            repository.setHidden(item.id, hidden = true)
        }
    }

    /** 撤销指定媒体 id 的取消收藏；未指定时取最近一次取消收藏快照。成功仅移除对应快照并提示，失败保留快照提示重试。 */
    fun undoRemoveFavorite(mediaId: Long? = null) {
        val targetId = mediaId ?: removedSnapshots.keys.lastOrNull() ?: return
        val removed = removedSnapshots[targetId] ?: return
        if (!inFlightFavorites.add(removed.mediaId)) return
        viewModelScope.launchUiAction(
            tag = "FavoritesViewModel",
            action = "undoRemoveFavorite",
            detail = { "mediaId=${removed.mediaId}" },
            onSuccess = {
                if (removedSnapshots[removed.mediaId] == removed) {
                    removedSnapshots.remove(removed.mediaId)
                }
                message.value = FavoritesMessage.Restored(removed.title)
            },
            onFailure = { message.value = FavoritesMessage.UndoFailed },
            onFinally = { inFlightFavorites.remove(removed.mediaId) },
        ) {
            repository.setFavorite(removed.mediaId, true)
        }
    }

    /** 撤销指定媒体 id 的隐藏；未指定时取最近一次隐藏快照。成功仅移除对应快照并提示，失败保留快照提示重试。 */
    fun undoHideFavorite(mediaId: Long? = null) {
        val targetId = mediaId ?: hiddenSnapshots.keys.lastOrNull() ?: return
        val hidden = hiddenSnapshots[targetId] ?: return
        if (!inFlightHides.add(hidden.mediaId)) return
        viewModelScope.launchUiAction(
            tag = "FavoritesViewModel",
            action = "undoHideFavorite",
            detail = { "mediaId=${hidden.mediaId}" },
            onSuccess = { restored ->
                if (restored) {
                    if (hiddenSnapshots[hidden.mediaId] == hidden) {
                        hiddenSnapshots.remove(hidden.mediaId)
                    }
                    message.value = FavoritesMessage.Unhidden(hidden.title)
                } else {
                    message.value = FavoritesMessage.UndoFailed
                }
            },
            onFailure = { message.value = FavoritesMessage.UndoFailed },
            onFinally = { inFlightHides.remove(hidden.mediaId) },
        ) {
            repository.setHidden(hidden.mediaId, hidden = false)
        }
    }

    /** 撤销最近一次取消收藏或隐藏；指定 mediaId 时优先按该媒体目标分派，兼容旧调用。 */
    fun undoLastAction(mediaId: Long? = null) {
        if (mediaId != null) {
            if (removedSnapshots.containsKey(mediaId)) {
                undoRemoveFavorite(mediaId)
            } else {
                undoHideFavorite(mediaId)
            }
            return
        }
        if (removedSnapshots.isNotEmpty()) {
            undoRemoveFavorite()
        } else {
            undoHideFavorite()
        }
    }

    /** 批量取消全部收藏（含隐藏中的收藏，用户经确认弹窗触发）；失败提示重试，成功后由 Room Flow 刷新列表。 */
    fun clearAllFavorites() {
        val ids = (allFavoriteIds + hiddenFavoriteIds.value).distinct()
        if (clearingAll || ids.isEmpty()) return
        clearingAll = true
        viewModelScope.launchUiAction(
            tag = "FavoritesViewModel",
            action = "clearAllFavorites",
            onSuccess = {
                removedSnapshots.clear()
                hiddenSnapshots.clear()
                message.value = FavoritesMessage.ClearedAll(ids.size)
            },
            onFailure = { message.value = FavoritesMessage.ClearAllFailed },
            onFinally = { clearingAll = false },
        ) {
            repository.setFavoriteBatch(ids, false)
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
        private const val KEY_FILTER = "favorites_filter"
        private const val KEY_TAG_ID = "favorites_tag_id"
        private const val KEY_SORT_FIELD = "favorites_sort_field"
        private const val KEY_SORT_DIRECTION = "favorites_sort_direction"

        private fun initialBrowseOptions(savedStateHandle: SavedStateHandle?): FavoritesBrowseOptions {
            val storedFilter = savedStateHandle?.get<String>(KEY_FILTER)
            val storedSortField = savedStateHandle?.get<String>(KEY_SORT_FIELD)
            val storedSortDirection = savedStateHandle?.get<String>(KEY_SORT_DIRECTION)
            return FavoritesBrowseOptions(
                filter = FavoritesFilter.entries.firstOrNull { it.name == storedFilter }
                    ?: FavoritesFilter.ALL,
                selectedTagId = savedStateHandle?.get<Long>(KEY_TAG_ID),
                sortField = MediaSortField.entries.firstOrNull { it.name == storedSortField }
                    ?: MediaSortField.NAME,
                sortDirection = SortDirection.entries.firstOrNull { it.name == storedSortDirection }
                    ?: SortDirection.ASC,
            )
        }

        fun factory(repository: MediaRepository): ViewModelProvider.Factory = viewModelFactory {
            initializer { FavoritesViewModel(repository, savedStateHandle = createSavedStateHandle()) }
        }
    }
}
