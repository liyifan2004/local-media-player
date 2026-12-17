/*
[INPUT]: 依赖 android.content.Context 与 SharedPreferences、androidx.lifecycle.ViewModel/viewModelScope/kotlinx.coroutines.flow；依赖 data.MediaRepository、MediaItemEntity；依赖 domain.MediaSearchPolicy、MediaSearchFilter、MediaBrowsePolicy、MediaSortField、SortDirection、MediaSortKey、TagSummary、MediaTagPair
[OUTPUT]: 导出 SearchViewModel、SearchUiState、SearchPhase、SearchError（Failed 保留原始 detail）、SearchMessage（FavoriteUpdateFailed / Hidden / HideFailed）、SearchResultItem、SearchHistoryStore、SharedPreferencesSearchHistoryStore（SearchUiState 含 filter、favoritesOnly、selectedTagId、tags、sortField 与 sortDirection）
[POS]: ui/search 的状态持有者。接收输入后按 200ms 防抖调用 repository.searchItems，空查询不查库；观察文件夹名称生成结果位置标签，经 repository.tags 观察标签摘要与媒体标签关联对（标签删除时自动回落未选），按 MediaSearchFilter、favoritesOnly 与标签允许集合在内存中先筛选，再经 MediaSearchPolicy.sortSearchResults 与 MediaBrowsePolicy.compareMedia 按当前排序字段与方向排序（默认名称自然升序，条件变更时仅在内存重排、不重新查库），隔离取消异常与过期查询回写；搜索失败时把异常原始 detail（可为 null 表示未知错误）写入 SearchPhase.Error 由页面按当前语言模板渲染；搜索成功后经 SearchHistoryStore 持久化最近搜索（置顶、去重、最多 10 条）并支持选择/删除/清空；乐观切换结果收藏并在写库失败时回滚与写入 SearchMessage.FavoriteUpdateFailed 供页面资源化提示；hideResult 写 isHidden 成功即从当前结果移除并提示标题，失败提示隐藏失败。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.search

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.liyifan.oneframe.data.MediaItemEntity
import com.liyifan.oneframe.data.MediaRepository
import com.liyifan.oneframe.domain.MediaBrowsePolicy
import com.liyifan.oneframe.domain.MediaSearchFilter
import com.liyifan.oneframe.domain.MediaSearchPolicy
import com.liyifan.oneframe.domain.MediaSortField
import com.liyifan.oneframe.domain.MediaSortKey
import com.liyifan.oneframe.domain.MediaTagPair
import com.liyifan.oneframe.domain.SortDirection
import com.liyifan.oneframe.domain.TagPolicy
import com.liyifan.oneframe.domain.TagSummary
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SearchResultItem(
    val item: MediaItemEntity,
    val locationLabel: String,
    val tags: List<TagSummary> = emptyList(),
)

/** 搜索失败原因；detail 保留异常原始信息，null 表示未知错误，由页面按当前语言渲染模板。 */
sealed interface SearchError {
    data class Failed(val detail: String?) : SearchError
}

/** 搜索页一次性操作消息；由搜索页按当前语言映射为 Snackbar 文案。 */
sealed interface SearchMessage {
    data object FavoriteUpdateFailed : SearchMessage

    data class Hidden(val title: String) : SearchMessage

    data object HideFailed : SearchMessage
}

sealed interface SearchPhase {
    data object Idle : SearchPhase
    data object Loading : SearchPhase
    data class Results(
        val items: List<SearchResultItem>,
        val unfilteredCount: Int,
    ) : SearchPhase

    data class Error(val error: SearchError) : SearchPhase
}

/** 最近搜索持久化边界：只存取规范化后的查询列表，不依赖 Android。 */
interface SearchHistoryStore {
    fun load(): List<String>
    fun save(history: List<String>)
}

/** 基于 SharedPreferences 的最近搜索存储，以转义文本写入单个键。 */
class SharedPreferencesSearchHistoryStore(context: Context) : SearchHistoryStore {
    private val preferences = context.applicationContext
        .getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    override fun load(): List<String> =
        MediaSearchPolicy.decodeHistory(preferences.getString(KEY_HISTORY, null))

    override fun save(history: List<String>) {
        preferences.edit()
            .putString(KEY_HISTORY, MediaSearchPolicy.encodeHistory(history))
            .apply()
    }

    companion object {
        const val PREFERENCES_NAME = "oneframe_search"
        const val KEY_HISTORY = "search_history"
    }
}

data class SearchUiState(
    val query: String = "",
    val filter: MediaSearchFilter = MediaSearchFilter.ALL,
    val favoritesOnly: Boolean = false,
    val selectedTagId: Long? = null,
    val tags: List<TagSummary> = emptyList(),
    val sortField: MediaSortField = MediaSearchPolicy.DEFAULT_SORT_FIELD,
    val sortDirection: SortDirection = MediaSearchPolicy.DEFAULT_SORT_DIRECTION,
    val phase: SearchPhase = SearchPhase.Idle,
    val history: List<String> = emptyList(),
    val message: SearchMessage? = null,
)

class SearchViewModel(
    private val repository: MediaRepository,
    private val historyStore: SearchHistoryStore,
) : ViewModel() {
    private val _uiState = MutableStateFlow(SearchUiState())
    val uiState: StateFlow<SearchUiState> = _uiState.asStateFlow()

    private var searchJob: Job? = null
    private var lastRequestedQuery: String = ""
    private var rawResults: List<MediaItemEntity> = emptyList()
    private var folderNames: Map<Long, String> = emptyMap()
    private var tagPairs: List<MediaTagPair> = emptyList()
    private var history: List<String> = emptyList()

    init {
        history = historyStore.load()
        _uiState.update { it.copy(history = history) }
        viewModelScope.launch {
            repository.observeFolders().collect { folders ->
                folderNames = folders.associate { it.id to it.name }
                rebuildResultsIfNeeded()
            }
        }
        viewModelScope.launch {
            repository.tags.observeSummaries().collect { summaries ->
                _uiState.update { state ->
                    val selectedTagId = state.selectedTagId?.takeIf { selectedId ->
                        summaries.any { summary -> summary.id == selectedId }
                    }
                    state.copy(tags = summaries, selectedTagId = selectedTagId)
                }
                rebuildResultsIfNeeded()
            }
        }
        viewModelScope.launch {
            repository.tags.observeMediaTagPairs().collect { pairs ->
                tagPairs = pairs
                rebuildResultsIfNeeded()
            }
        }
    }

    fun onQueryChange(rawQuery: String) {
        _uiState.update { it.copy(query = rawQuery) }
        val normalized = MediaSearchPolicy.normalizeQuery(rawQuery)
        if (normalized.isEmpty()) {
            resetToIdle()
            return
        }
        if (normalized == lastRequestedQuery) return
        lastRequestedQuery = normalized
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            delay(SEARCH_DEBOUNCE_MS)
            runSearch(normalized)
        }
    }

    /** 键盘搜索动作：跳过剩余防抖时间立即查询。 */
    fun submitQuery() {
        val normalized = MediaSearchPolicy.normalizeQuery(_uiState.value.query)
        if (normalized.isEmpty()) {
            resetToIdle()
            return
        }
        lastRequestedQuery = normalized
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            runSearch(normalized)
        }
    }

    fun clearQuery() {
        _uiState.update { it.copy(query = "") }
        resetToIdle()
    }

    /** 选择最近搜索条目：填入查询并立即执行，不等待防抖。 */
    fun onHistorySelect(rawQuery: String) {
        val normalized = MediaSearchPolicy.normalizeQuery(rawQuery)
        if (normalized.isEmpty()) return
        _uiState.update { it.copy(query = normalized) }
        lastRequestedQuery = normalized
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            runSearch(normalized)
        }
    }

    fun removeHistoryItem(query: String) {
        val updated = MediaSearchPolicy.removeHistory(history, query)
        if (updated == history) return
        persistHistory(updated)
    }

    fun clearHistory() {
        if (history.isEmpty()) return
        persistHistory(emptyList())
    }

    /** 乐观切换收藏并写库；写库失败时回滚结果并给出提示。 */
    fun toggleFavorite(item: MediaItemEntity) {
        val current = rawResults.firstOrNull { it.id == item.id } ?: return
        val target = !current.isFavorite
        applyFavorite(current.id, target)
        viewModelScope.launch {
            try {
                repository.setFavorite(current.id, target)
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                applyFavorite(current.id, !target)
                _uiState.update { it.copy(message = SearchMessage.FavoriteUpdateFailed) }
            }
        }
    }

    /** 隐藏指定搜索结果：写 isHidden 成功即从当前结果与计数移除并提示标题，失败保留结果并提示重试。 */
    fun hideResult(item: MediaItemEntity) {
        val current = rawResults.firstOrNull { it.id == item.id } ?: return
        viewModelScope.launch {
            try {
                val hidden = repository.setHidden(current.id, hidden = true)
                if (hidden) {
                    rawResults = rawResults.filterNot { it.id == current.id }
                    rebuildResultsIfNeeded()
                    _uiState.update { it.copy(message = SearchMessage.Hidden(current.title)) }
                } else {
                    _uiState.update { it.copy(message = SearchMessage.HideFailed) }
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                _uiState.update { it.copy(message = SearchMessage.HideFailed) }
            }
        }
    }

    fun consumeMessage() {
        _uiState.update { it.copy(message = null) }
    }

    fun onFilterSelect(filter: MediaSearchFilter) {
        _uiState.update { state ->
            if (state.filter == filter) return@update state
            state.copy(
                filter = filter,
                phase = rebuildPhaseIfResults(state, filter = filter),
            )
        }
    }

    /** 切换排序字段并即时重排当前结果；不重新查库，不改写搜索历史。 */
    fun setSortField(field: MediaSortField) {
        if (_uiState.value.sortField == field) return
        _uiState.update { state ->
            state.copy(
                sortField = field,
                phase = rebuildPhaseIfResults(state, sortField = field),
            )
        }
    }

    /** 切换升序/降序并即时重排当前结果；不重新查库，不改写搜索历史。 */
    fun setSortDirection(direction: SortDirection) {
        if (_uiState.value.sortDirection == direction) return
        _uiState.update { state ->
            state.copy(
                sortDirection = direction,
                phase = rebuildPhaseIfResults(state, sortDirection = direction),
            )
        }
    }

    fun toggleSortDirection() {
        val next = if (_uiState.value.sortDirection == SortDirection.ASC) {
            SortDirection.DESC
        } else {
            SortDirection.ASC
        }
        setSortDirection(next)
    }

    fun toggleFavoritesOnly() {
        setFavoritesOnly(!_uiState.value.favoritesOnly)
    }

    fun setFavoritesOnly(enabled: Boolean) {
        if (_uiState.value.favoritesOnly == enabled) return
        _uiState.update { state -> state.copy(favoritesOnly = enabled) }
        rebuildResultsIfNeeded()
    }

    /** 选择标签筛选；传入 null 或标签列表中已不存在的 id 时取消标签筛选。 */
    fun setTagFilter(tagId: Long?) {
        val validTagId = tagId?.takeIf { id -> _uiState.value.tags.any { it.id == id } }
        if (_uiState.value.selectedTagId == validTagId) return
        _uiState.update { state -> state.copy(selectedTagId = validTagId) }
        rebuildResultsIfNeeded()
    }

    fun clearTagFilter() {
        setTagFilter(null)
    }

    /** 清除全部筛选（类型、仅收藏与标签），保留当前查询与搜索历史。 */
    fun clearFilters() {
        _uiState.update { state ->
            state.copy(
                filter = MediaSearchFilter.ALL,
                favoritesOnly = false,
                selectedTagId = null,
            )
        }
        rebuildResultsIfNeeded()
    }

    fun retry() {
        val normalized = MediaSearchPolicy.normalizeQuery(_uiState.value.query)
        if (normalized.isEmpty()) {
            resetToIdle()
            return
        }
        lastRequestedQuery = normalized
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            runSearch(normalized)
        }
    }

    private fun resetToIdle() {
        searchJob?.cancel()
        lastRequestedQuery = ""
        rawResults = emptyList()
        _uiState.update { it.copy(phase = SearchPhase.Idle) }
    }

    private suspend fun runSearch(normalizedQuery: String) {
        _uiState.update { it.copy(phase = SearchPhase.Loading) }
        try {
            val results = repository.searchItems(normalizedQuery)
            currentCoroutineContext().ensureActive()
            if (!isCurrentQuery(normalizedQuery)) return
            rawResults = results
            _uiState.update { state ->
                state.copy(
                    phase = buildResultsPhase(
                        results = results,
                        filter = state.filter,
                        favoritesOnly = state.favoritesOnly,
                        allowedMediaIds = allowedMediaIdsFor(state.selectedTagId),
                        sortField = state.sortField,
                        sortDirection = state.sortDirection,
                    ),
                )
            }
            recordHistory(normalizedQuery)
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (error: Exception) {
            currentCoroutineContext().ensureActive()
            if (!isCurrentQuery(normalizedQuery)) return
            _uiState.update { state ->
                state.copy(
                    phase = SearchPhase.Error(SearchError.Failed(detail = error.message)),
                )
            }
        }
    }

    private fun recordHistory(query: String) {
        val updated = MediaSearchPolicy.updateHistory(history, query)
        if (updated == history) return
        persistHistory(updated)
    }

    private fun persistHistory(updated: List<String>) {
        history = updated
        historyStore.save(updated)
        _uiState.update { it.copy(history = updated) }
    }

    private fun applyFavorite(mediaId: Long, favorite: Boolean) {
        rawResults = rawResults.map { item ->
            if (item.id == mediaId) item.copy(isFavorite = favorite) else item
        }
        rebuildResultsIfNeeded()
    }

    private fun isCurrentQuery(normalizedQuery: String): Boolean =
        MediaSearchPolicy.normalizeQuery(_uiState.value.query) == normalizedQuery

    private fun rebuildResultsIfNeeded() {
        _uiState.update { state ->
            state.copy(phase = rebuildPhaseIfResults(state))
        }
    }

    private fun rebuildPhaseIfResults(
        state: SearchUiState,
        filter: MediaSearchFilter = state.filter,
        sortField: MediaSortField = state.sortField,
        sortDirection: SortDirection = state.sortDirection,
    ): SearchPhase {
        if (state.phase !is SearchPhase.Results) return state.phase
        return buildResultsPhase(
            results = rawResults,
            filter = filter,
            favoritesOnly = state.favoritesOnly,
            allowedMediaIds = allowedMediaIdsFor(state.selectedTagId),
            sortField = sortField,
            sortDirection = sortDirection,
        )
    }

    private fun allowedMediaIdsFor(tagId: Long?): Set<Long>? =
        MediaBrowsePolicy.mediaIdsForTag(tagId, tagPairs)

    private fun MediaItemEntity.toSortKey(): MediaSortKey = MediaSortKey(
        id = id,
        fileName = fileName,
        addedAt = addedAt,
        durationMs = durationMs,
        sizeBytes = sizeBytes,
        positionMs = positionMs,
    )

    private fun buildResultsPhase(
        results: List<MediaItemEntity>,
        filter: MediaSearchFilter,
        favoritesOnly: Boolean,
        allowedMediaIds: Set<Long>?,
        sortField: MediaSortField,
        sortDirection: SortDirection,
    ): SearchPhase.Results {
        val filtered = results.filter { item ->
            MediaSearchPolicy.matchesFilter(
                mediaId = item.id,
                mediaType = item.mediaType,
                positionMs = item.positionMs,
                durationMs = item.durationMs,
                isFavorite = item.isFavorite,
                filter = filter,
                favoritesOnly = favoritesOnly,
                allowedMediaIds = allowedMediaIds,
            )
        }
        val sorted = MediaSearchPolicy.sortSearchResults(
            items = filtered,
            field = sortField,
            direction = sortDirection,
            toSortKey = { item -> item.toSortKey() },
        )
        val tagsById = _uiState.value.tags.associateBy { it.id }
        val tagsByMedia = tagPairs.groupBy { it.mediaId }
        val items = sorted.map { item ->
            SearchResultItem(
                item = item,
                locationLabel = MediaSearchPolicy.buildLocationLabel(
                    folderName = folderNames[item.folderId].orEmpty(),
                    parentPath = item.parentPath,
                ),
                tags = TagPolicy.sortSummaries(
                    tagsByMedia[item.id].orEmpty().mapNotNull { pair -> tagsById[pair.tagId] },
                ),
            )
        }
        return SearchPhase.Results(
            items = items,
            unfilteredCount = results.size,
        )
    }

    companion object {
        private const val SEARCH_DEBOUNCE_MS = 200L

        fun factory(
            repository: MediaRepository,
            historyStore: SearchHistoryStore,
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer { SearchViewModel(repository, historyStore) }
        }

        fun factory(
            repository: MediaRepository,
            context: Context,
        ): ViewModelProvider.Factory = factory(
            repository = repository,
            historyStore = SharedPreferencesSearchHistoryStore(context),
        )
    }
}
