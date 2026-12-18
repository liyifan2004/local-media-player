/*
[INPUT]: 依赖 androidx.lifecycle.ViewModel、ViewModelProvider、viewModelScope、SavedStateHandle、viewmodel.initializer、viewModelFactory、createSavedStateHandle、kotlinx.coroutines（Job、CoroutineDispatcher、Dispatchers、Flow、MutableSharedFlow、SharedFlow、asSharedFlow、MutableStateFlow、StateFlow、combine、flowOn、map、distinctUntilChanged、stateIn、update、collect）、R.string 的 history_message_* 字符串资源；依赖 data.MediaRepository、MediaItemEntity、RemovedHistoryEntry；依赖 domain（HistoryPolicy、HistoryKey、HistoryFilter、HistoryRecord、HistoryStats、MediaTagPair、TagSummary）；依赖 ui.components.launchUiAction；依赖同包 HistoryMessage（含 LocalizedInfo / LocalizedUndoable）、HistoryUndoSlot、historyRemovalUndoable、markWatchedResultLocalizedMessage、resetProgressResultLocalizedMessage、historyStats、effectiveHistoryTagId、filterHistoryRecords
[OUTPUT]: 导出 HistoryViewModel（可选 SavedStateHandle 持久化筛选类型与标签 id）、HistoryUiState（Loading / Error / Ready，Ready 含 entries、allEntryCount、stats、filter、selectedTagId、tags、hiddenCount）与 HistoryEntry（含结构化 isRootLocation）；HistoryViewModel 暴露 uiState、messages、setFilter、setTagFilter、clearTagFilter、clearFilters、toggleFavorite（成功发收藏/取消收藏反馈消息）、markWatched、resetProgress、removeEntry、undoRemove、hideEntry、undoHide、undoLastAction、clearHistory；保留纯文本常量 REMOVE_FAILED_MESSAGE、RESTORE_FAILED_MESSAGE、RESTORED_MESSAGE 供兼容
[POS]: ui/history 的状态持有者。注入 computationDispatcher（默认 Dispatchers.Default）与可选 SavedStateHandle，经 repository.observeHiddenItems 统计隐藏且 lastPlayedAt 大于 0 的条目数 hiddenCount 供空历史态区分，观察失败回退 0；将历史条目、索引与统计派生到 historyBase（仅在历史或文件夹流变化时重算并去重缓存）并对 historyBase/uiState 派生链应用 flowOn(computationDispatcher)，再与筛选选项及标签上下文合并输出筛选结果，标签流变化不再重建历史列表与统计，标签摘要与标签关联流同受 retryTrigger.flatMapLatest 驱动（retryLoad 重启全部收集），并按文件夹 sourcePath 为空且相对路径 parentPath 为空写入结构化 isRootLocation；合并观察播放历史 Flow、导入文件夹、筛选、已选标签、repository.tags 观察的标签摘要与媒体标签关联对，筛选类型与标签 id 经 SavedStateHandle 持久化并在进程重建后恢复，标签删除时自动把 selectedTagId 回落 null；提供 setFilter、setTagFilter、clearTagFilter、clearFilters、toggleFavorite（同媒体防重复提交，写库经 launchUiAction 成功发资源化收藏/取消收藏成功消息，失败发失败消息）与单次消息流 messages；markWatched / resetProgress 经 repository 仅写 positionMs（不改 lastPlayedAt 与 isFavorite）并用以媒体 id 为键的在途集合防重复提交，经 launchUiAction 按结果显示资源化成功、时长未知或失败消息，Room Flow 自动刷新筛选与统计；clearHistory 单飞防重复并捕获异常，成功后清 lastPlayedAt 并重置筛选、标签筛选与撤销快照，失败发清空失败资源消息且保留原状态；removeEntry 经 repository.removeHistoryEntry 清空单条最近播放、按媒体 id 写入 HistoryUndoSlot 并发出携带目标 undoMediaId 的资源化可撤销消息；undoRemove(mediaId) 只恢复指定媒体原时间戳并移除对应快照；hideEntry 经 repository.setHidden(mediaId, true) 隐藏条目、按媒体 id 保存隐藏快照并发出携带目标 undoMediaId 的资源化「撤销」消息；undoHide(mediaId) 只写回指定媒体的 isHidden=false 并提示恢复结果；undoLastAction(mediaId) 按目标媒体 id 分派隐藏或移除撤销，null 时回退最近快照；全部一次性写库动作经共享 launchUiAction 统一取消重抛、AppLog 失败记录与 finally 清理；历史数据流异常捕获为 Error 状态并支持 retryLoad 重订阅（参考 Home/Hidden）；消息文案由 HistoryRoute 按当前语言资源解析。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */


package com.liyifan.oneframe.ui.history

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
import com.liyifan.oneframe.domain.HistoryFilter
import com.liyifan.oneframe.domain.HistoryKey
import com.liyifan.oneframe.domain.HistoryPolicy
import com.liyifan.oneframe.domain.HistoryRecord
import com.liyifan.oneframe.domain.HistoryStats
import com.liyifan.oneframe.domain.MediaTagPair
import com.liyifan.oneframe.domain.TagSummary
import com.liyifan.oneframe.ui.components.launchUiAction
import com.liyifan.oneframe.util.AppLog
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

internal const val REMOVE_FAILED_MESSAGE = "移除记录失败，请重试"
internal const val RESTORE_FAILED_MESSAGE = "恢复失败，请重试"
internal const val RESTORED_MESSAGE = "已恢复播放记录"

data class HistoryEntry(
    val item: MediaItemEntity,
    val folderName: String,
    /** 所在位置是否为根目录（文件夹名与相对路径均为空），由结构化字段判定而非比较本地化文案。 */
    val isRootLocation: Boolean = false,
)

sealed interface HistoryUiState {
    data object Loading : HistoryUiState
    data object Error : HistoryUiState
    data class Ready(
        val entries: List<HistoryEntry>,
        val allEntryCount: Int = entries.size,
        val stats: HistoryStats = HistoryStats(
            totalCount = entries.size,
            finishedCount = 0,
            inProgressCount = 0,
            favoriteCount = entries.count { it.item.isFavorite },
            watchedDurationMs = 0L,
        ),
        val filter: HistoryFilter = HistoryFilter.ALL,
        /** 当前生效的标签筛选 id；null 表示不按标签筛选。 */
        val selectedTagId: Long? = null,
        /** 可供筛选的标签摘要列表，来自 repository.tags.observeSummaries，按名称自然序。 */
        val tags: List<TagSummary> = emptyList(),
        /** 隐藏且播放过的媒体数（isHidden 且 lastPlayedAt 大于 0），供空历史态区分「没有播放记录」与「记录对应媒体全部被隐藏」。 */
        val hiddenCount: Int = 0,
    ) : HistoryUiState
}

private data class HistorySource(
    val items: List<MediaItemEntity>,
    val folders: List<ImportedFolderEntity>,
)

private data class HistoryFilterOptions(
    val filter: HistoryFilter = HistoryFilter.ALL,
    val selectedTagId: Long? = null,
)

private data class HistoryTagContext(
    val tags: List<TagSummary>,
    val pairs: List<MediaTagPair>,
)

private data class HistoryBaseState(
    val allEntries: List<HistoryEntry>,
    val entriesById: Map<Long, HistoryEntry>,
    val records: List<HistoryRecord>,
    val stats: HistoryStats,
)

private sealed interface HistoryLoad {
    data object Loading : HistoryLoad
    data object Error : HistoryLoad
    data class Base(val state: HistoryBaseState) : HistoryLoad
}

@OptIn(ExperimentalCoroutinesApi::class)
class HistoryViewModel(
    private val repository: MediaRepository,
    private val computationDispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val savedStateHandle: SavedStateHandle? = null,
) : ViewModel() {
    private val filter = MutableStateFlow(initialFilter(savedStateHandle))
    private val selectedTagId = MutableStateFlow(savedStateHandle?.get<Long>(KEY_TAG_ID))
    private val tagSummaries = MutableStateFlow<List<TagSummary>>(emptyList())
    private val _messages = MutableSharedFlow<HistoryMessage>(extraBufferCapacity = 8)
    private val _pendingUndo = MutableStateFlow(HistoryUndoSlot.EMPTY)
    private val inFlightRemovals = mutableSetOf<Long>()
    private val inFlightHides = mutableSetOf<Long>()
    private val inFlightProgressUpdates = mutableSetOf<Long>()
    private val inFlightFavorites = mutableSetOf<Long>()
    private var clearJob: Job? = null
    private val pendingHides = LinkedHashMap<Long, HiddenHistoryMedia>()
    private val inFlightUndoMedia = mutableSetOf<Long>()
    private data class HiddenHistoryMedia(val mediaId: Long, val title: String)
    private val retryTrigger = MutableStateFlow(0)
    private val historySource = retryTrigger.flatMapLatest {
        combine(
            repository.observeHistory(),
            repository.observeFolders(),
        ) { items, folders ->
            HistorySource(items = items, folders = folders)
        }.map<HistorySource, HistoryLoad> { source ->
            val allEntries = buildEntries(source.items, source.folders)
            val entriesById = allEntries.associateBy { it.item.id }
            val records = allEntries.map { it.toRecord() }
            HistoryLoad.Base(
                HistoryBaseState(
                    allEntries = allEntries,
                    entriesById = entriesById,
                    records = records,
                    stats = historyStats(records),
                ),
            )
        }.onStart { emit(HistoryLoad.Loading) }
            .catch { error ->
                AppLog.failure("HistoryViewModel", "observeHistory", error)
                emit(HistoryLoad.Error)
            }
    }
    private val filterOptions = combine(
        filter,
        selectedTagId,
    ) { currentFilter, currentTagId ->
        HistoryFilterOptions(filter = currentFilter, selectedTagId = currentTagId)
    }
    private val tagContext = retryTrigger.flatMapLatest {
        combine(
            repository.tags.observeMediaTagPairs().catch { error ->
                AppLog.failure("HistoryViewModel", "observeMediaTagPairs", error)
                emit(emptyList())
            },
            tagSummaries,
        ) { pairs, tags ->
            HistoryTagContext(tags = tags, pairs = pairs)
        }
    }

    init {
        viewModelScope.launchUiAction(
            tag = "HistoryViewModel",
            action = "observeTags",
        ) {
            retryTrigger.flatMapLatest {
                repository.tags.observeSummaries().catch { error ->
                    AppLog.failure("HistoryViewModel", "observeTags", error)
                    emit(emptyList())
                }
            }.collect { summaries ->
                tagSummaries.value = summaries
                val currentTagId = selectedTagId.value
                if (currentTagId != null && summaries.none { tag -> tag.id == currentTagId }) {
                    if (selectedTagId.compareAndSet(currentTagId, null)) {
                        savedStateHandle?.set<Long?>(KEY_TAG_ID, null)
                    }
                }
            }
        }
    }

    /** 一次性提示消息；页面单一收集循环展示，单次消费不重播。 */
    val messages: SharedFlow<HistoryMessage> = _messages.asSharedFlow()

    private val historyBase: StateFlow<HistoryLoad> =
        historySource.flowOn(computationDispatcher).distinctUntilChanged().stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = HistoryLoad.Loading,
        )

    private val hiddenCount: StateFlow<Int> = repository.observeHiddenItems()
        .catch { error ->
            AppLog.failure("HistoryViewModel", "observeHiddenItems", error)
            emit(emptyList())
        }
        .map { items -> items.count { item -> (item.lastPlayedAt ?: 0L) > 0L } }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = 0,
        )

    val uiState: StateFlow<HistoryUiState> =
        combine(
            historyBase,
            filterOptions,
            tagContext,
            hiddenCount,
        ) { load, options, tagContextValue, hiddenCountValue ->
            when (load) {
                HistoryLoad.Loading -> HistoryUiState.Loading
                HistoryLoad.Error -> HistoryUiState.Error
                is HistoryLoad.Base -> {
                    val base = load.state
                    val effectiveTagId = effectiveHistoryTagId(options.selectedTagId, tagContextValue.tags)
                    val filteredEntries = filterHistoryRecords(
                        records = base.records,
                        filter = options.filter,
                        selectedTagId = effectiveTagId,
                        pairs = tagContextValue.pairs,
                    ).mapNotNull { record -> base.entriesById[record.id] }
                    HistoryUiState.Ready(
                        entries = filteredEntries,
                        allEntryCount = base.allEntries.size,
                        stats = base.stats,
                        filter = options.filter,
                        selectedTagId = effectiveTagId,
                        tags = tagContextValue.tags,
                        hiddenCount = hiddenCountValue,
                    )
                }
            }
        }.flowOn(computationDispatcher).stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = HistoryUiState.Loading,
        )

    /** 重新订阅历史、文件夹与标签流；加载失败后由页面重试调用。 */
    fun retryLoad() {
        retryTrigger.update { it + 1 }
    }

    fun setFilter(next: HistoryFilter) {
        filter.value = next
        savedStateHandle?.set(KEY_FILTER, next.name)
    }

    /** 选择标签筛选；传入 null 或标签列表中已不存在的 id 时取消标签筛选。 */
    fun setTagFilter(tagId: Long?) {
        val validTagId = tagId?.takeIf { id -> tagSummaries.value.any { tag -> tag.id == id } }
        selectedTagId.value = validTagId
        savedStateHandle?.set<Long?>(KEY_TAG_ID, validTagId)
    }

    fun clearTagFilter() {
        setTagFilter(null)
    }

    /** 清除全部筛选（类型与标签），统计摘要仍基于全部历史记录。 */
    fun clearFilters() {
        filter.value = HistoryFilter.ALL
        selectedTagId.value = null
        savedStateHandle?.set(KEY_FILTER, HistoryFilter.ALL.name)
        savedStateHandle?.set<Long?>(KEY_TAG_ID, null)
    }

    /**
     * 写入收藏状态；同媒体防重复提交，写库成功后发出收藏/取消收藏成功反馈，失败经消息提示重试，
     * 界面状态由 Room Flow 保持原值并驱动行内星标刷新。
     */
    fun toggleFavorite(item: MediaItemEntity) {
        if (!inFlightFavorites.add(item.id)) return
        val target = !item.isFavorite
        viewModelScope.launchUiAction(
            tag = "HistoryViewModel",
            action = "toggleFavorite",
            detail = { "mediaId=${item.id}" },
            onSuccess = {
                _messages.tryEmit(
                    HistoryMessage.LocalizedInfo(
                        if (target) {
                            R.string.history_message_favorited_format
                        } else {
                            R.string.history_message_unfavorited_format
                        },
                        listOf(item.title),
                    ),
                )
            },
            onFailure = {
                _messages.tryEmit(HistoryMessage.LocalizedInfo(R.string.history_message_favorite_failed))
            },
            onFinally = { inFlightFavorites.remove(item.id) },
        ) {
            repository.setFavorite(item.id, target)
        }
    }

    /** 标记为已播完：仅写 positionMs = durationMs，成功、时长未知或失败经消息提示用户。 */
    fun markWatched(entry: HistoryEntry) {
        val mediaId = entry.item.id
        if (!inFlightProgressUpdates.add(mediaId)) return
        viewModelScope.launchUiAction(
            tag = "HistoryViewModel",
            action = "markWatched",
            detail = { "mediaId=$mediaId" },
            onSuccess = { result ->
                _messages.tryEmit(markWatchedResultLocalizedMessage(result))
            },
            onFailure = {
                _messages.tryEmit(HistoryMessage.LocalizedInfo(R.string.history_message_action_failed))
            },
            onFinally = { inFlightProgressUpdates.remove(mediaId) },
        ) {
            repository.markAsWatched(mediaId)
        }
    }

    /** 重置观看进度：仅写 positionMs = 0，成功或失败经消息提示用户。 */
    fun resetProgress(entry: HistoryEntry) {
        val mediaId = entry.item.id
        if (!inFlightProgressUpdates.add(mediaId)) return
        viewModelScope.launchUiAction(
            tag = "HistoryViewModel",
            action = "resetProgress",
            detail = { "mediaId=$mediaId" },
            onSuccess = { result ->
                _messages.tryEmit(resetProgressResultLocalizedMessage(result))
            },
            onFailure = {
                _messages.tryEmit(HistoryMessage.LocalizedInfo(R.string.history_message_action_failed))
            },
            onFinally = { inFlightProgressUpdates.remove(mediaId) },
        ) {
            repository.resetPlaybackProgress(mediaId)
        }
    }

    /**
     * 从历史列表隐藏该媒体（写 isHidden=true，不删除进度与原始文件）。
     * 成功后条目从历史观察流消失、保存可撤销快照并发出带「撤销」的提示；失败提示重试。
     */
    fun hideEntry(entry: HistoryEntry) {
        val mediaId = entry.item.id
        if (!inFlightHides.add(mediaId)) return
        viewModelScope.launchUiAction(
            tag = "HistoryViewModel",
            action = "hideEntry",
            detail = { "mediaId=$mediaId" },
            onSuccess = { hidden ->
                if (hidden) {
                    pendingHides[mediaId] = HiddenHistoryMedia(mediaId = mediaId, title = entry.item.title)
                    _messages.tryEmit(
                        HistoryMessage.LocalizedUndoable(
                            R.string.history_message_hidden_format,
                            listOf(entry.item.title),
                            undoMediaId = mediaId,
                        ),
                    )
                } else {
                    _messages.tryEmit(HistoryMessage.LocalizedInfo(R.string.history_message_hide_failed))
                }
            },
            onFailure = {
                _messages.tryEmit(HistoryMessage.LocalizedInfo(R.string.history_message_hide_failed))
            },
            onFinally = { inFlightHides.remove(mediaId) },
        ) {
            repository.setHidden(mediaId, hidden = true)
        }
    }

    /** 撤销指定媒体 id 的隐藏；未指定时撤销最近一次隐藏快照。成功移除对应快照并提示已恢复，失败保留快照提示重试。 */
    fun undoHide(mediaId: Long? = null) {
        val target = if (mediaId == null) pendingHides.values.lastOrNull() else pendingHides[mediaId]
        target ?: return
        if (!inFlightHides.add(target.mediaId)) return
        if (!inFlightUndoMedia.add(target.mediaId)) {
            inFlightHides.remove(target.mediaId)
            return
        }
        viewModelScope.launchUiAction(
            tag = "HistoryViewModel",
            action = "undoHide",
            detail = { "mediaId=${target.mediaId}" },
            onSuccess = { shown ->
                if (shown) {
                    if (pendingHides[target.mediaId] == target) pendingHides.remove(target.mediaId)
                    _messages.tryEmit(
                        HistoryMessage.LocalizedInfo(
                            R.string.history_message_unhidden_format,
                            listOf(target.title),
                        ),
                    )
                } else {
                    _messages.tryEmit(HistoryMessage.LocalizedInfo(R.string.history_message_unhide_failed))
                }
            },
            onFailure = {
                _messages.tryEmit(HistoryMessage.LocalizedInfo(R.string.history_message_unhide_failed))
            },
            onFinally = {
                inFlightHides.remove(target.mediaId)
                inFlightUndoMedia.remove(target.mediaId)
            },
        ) {
            repository.setHidden(target.mediaId, hidden = false)
        }
    }

    /** 撤销指定媒体的可撤销操作；未指定时优先最近隐藏快照，否则撤销最近一次移除。 */
    fun undoLastAction(mediaId: Long? = null) {
        if (mediaId != null) {
            if (pendingHides.containsKey(mediaId)) {
                undoHide(mediaId)
            } else {
                undoRemove(mediaId)
            }
            return
        }
        if (pendingHides.isNotEmpty()) {
            undoHide()
        } else {
            undoRemove()
        }
    }

    /**
     * 从播放历史移除单条记录：只清 lastPlayedAt，保留观看进度与收藏。
     * 成功后把最近一条快照写入撤销槽并发送带「撤销」的可操作消息；失败或条目已无有效时间戳时发送失败提示。
     */
    fun removeEntry(mediaId: Long) {
        if (!inFlightRemovals.add(mediaId)) return
        viewModelScope.launchUiAction(
            tag = "HistoryViewModel",
            action = "removeEntry",
            detail = { "mediaId=$mediaId" },
            onSuccess = { removed ->
                if (removed == null) {
                    _messages.tryEmit(HistoryMessage.LocalizedInfo(R.string.history_message_remove_failed))
                } else {
                    _pendingUndo.value = _pendingUndo.value.record(removed)
                    _messages.tryEmit(historyRemovalUndoable(removed.title, removed.mediaId))
                }
            },
            onFailure = {
                _messages.tryEmit(HistoryMessage.LocalizedInfo(R.string.history_message_remove_failed))
            },
            onFinally = { inFlightRemovals.remove(mediaId) },
        ) {
            repository.removeHistoryEntry(mediaId)
        }
    }

    /**
     * 撤销指定媒体 id 的单条历史移除：按快照写回原 lastPlayedAt；未指定时撤销最近一条快照。
     * 仅移除对应快照，成功提示已恢复，失败保留快照并提示重试。
     */
    fun undoRemove(mediaId: Long? = null) {
        val pending = _pendingUndo.value.find(mediaId) ?: return
        if (!inFlightUndoMedia.add(pending.mediaId)) return
        viewModelScope.launchUiAction(
            tag = "HistoryViewModel",
            action = "undoRemove",
            detail = { "mediaId=${pending.mediaId}" },
            onSuccess = { restored ->
                if (restored) {
                    _pendingUndo.update { slot -> slot.consume(pending) }
                    _messages.tryEmit(HistoryMessage.LocalizedInfo(R.string.history_message_restored))
                } else {
                    _messages.tryEmit(HistoryMessage.LocalizedInfo(R.string.history_message_restore_failed))
                }
            },
            onFailure = {
                _messages.tryEmit(HistoryMessage.LocalizedInfo(R.string.history_message_restore_failed))
            },
            onFinally = { inFlightUndoMedia.remove(pending.mediaId) },
        ) {
            repository.restoreHistoryEntry(pending)
        }
    }

    fun clearHistory() {
        if (clearJob?.isActive == true) return
        clearJob = viewModelScope.launchUiAction(
            tag = "HistoryViewModel",
            action = "clearHistory",
            onSuccess = {
                filter.value = HistoryFilter.ALL
                selectedTagId.value = null
                savedStateHandle?.set(KEY_FILTER, HistoryFilter.ALL.name)
                savedStateHandle?.set<Long?>(KEY_TAG_ID, null)
                pendingHides.clear()
                _pendingUndo.value = HistoryUndoSlot.EMPTY
            },
            onFailure = {
                _messages.tryEmit(HistoryMessage.LocalizedInfo(R.string.history_message_clear_failed))
            },
        ) {
            repository.clearRecentlyPlayed()
        }
    }

    private fun buildEntries(
        items: List<MediaItemEntity>,
        folders: List<ImportedFolderEntity>,
    ): List<HistoryEntry> {
        val keys = items.map { HistoryKey(id = it.id, lastPlayedAt = it.lastPlayedAt) }
        if (HistoryPolicy.isEmpty(keys)) return emptyList()
        val folderNames = folders.associate { it.id to it.name }
        val folderSourcePaths = folders.associate { it.id to it.sourcePath }
        val itemsById = items.associateBy { it.id }
        return HistoryPolicy.orderIds(keys).mapNotNull { id ->
            itemsById[id]?.let { item ->
                val folderName = folderNames[item.folderId].orEmpty()
                HistoryEntry(
                    item = item,
                    folderName = folderName,
                    isRootLocation = folderSourcePaths[item.folderId]?.isBlank() == true &&
                        item.parentPath.isBlank(),
                )
            }
        }
    }

    private fun HistoryEntry.toRecord(): HistoryRecord = HistoryRecord(
        id = item.id,
        mediaType = item.mediaType,
        durationMs = item.durationMs,
        positionMs = item.positionMs,
        isFavorite = item.isFavorite,
    )

    companion object {
        private const val KEY_FILTER = "history_filter"
        private const val KEY_TAG_ID = "history_tag_id"

        private fun initialFilter(savedStateHandle: SavedStateHandle?): HistoryFilter {
            val storedName = savedStateHandle?.get<String>(KEY_FILTER) ?: return HistoryFilter.ALL
            return HistoryFilter.entries.firstOrNull { filter -> filter.name == storedName }
                ?: HistoryFilter.ALL
        }

        fun factory(repository: MediaRepository): ViewModelProvider.Factory = viewModelFactory {
            initializer { HistoryViewModel(repository, savedStateHandle = createSavedStateHandle()) }
        }
    }
}
