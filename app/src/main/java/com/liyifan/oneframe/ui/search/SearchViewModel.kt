/*
[INPUT]: 依赖 android.content.Context 与 SharedPreferences、androidx.lifecycle.ViewModel/viewModelScope/kotlinx.coroutines.flow；依赖 data.MediaRepository、MediaItemEntity；依赖 domain.MediaSearchPolicy、MediaSearchFilter、NaturalOrder
[OUTPUT]: 导出 SearchViewModel、SearchUiState、SearchPhase、SearchResultItem、SearchHistoryStore、SharedPreferencesSearchHistoryStore
[POS]: ui/search 的状态持有者。接收输入后按 200ms 防抖调用 repository.searchItems，空查询不查库；观察文件夹名称生成结果位置标签，按 MediaSearchFilter 在内存中筛选并按标题自然序排序，隔离取消异常与过期查询回写；搜索成功后经 SearchHistoryStore 持久化最近搜索（置顶、去重、最多 10 条）并支持选择/删除/清空；乐观切换结果收藏并在写库失败时回滚与提示。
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
import com.liyifan.oneframe.domain.MediaSearchFilter
import com.liyifan.oneframe.domain.MediaSearchPolicy
import com.liyifan.oneframe.domain.NaturalOrder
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
)

sealed interface SearchPhase {
    data object Idle : SearchPhase
    data object Loading : SearchPhase
    data class Results(
        val items: List<SearchResultItem>,
        val unfilteredCount: Int,
    ) : SearchPhase

    data class Error(val message: String) : SearchPhase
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
    val phase: SearchPhase = SearchPhase.Idle,
    val history: List<String> = emptyList(),
    val message: String? = null,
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
                _uiState.update { it.copy(message = "收藏更新失败，请重试") }
            }
        }
    }

    fun consumeMessage() {
        _uiState.update { it.copy(message = null) }
    }

    fun onFilterSelect(filter: MediaSearchFilter) {
        _uiState.update { state ->
            if (state.filter == filter) return@update state
            val phase = state.phase
            val nextPhase = if (phase is SearchPhase.Results) {
                buildResultsPhase(rawResults, filter)
            } else {
                phase
            }
            state.copy(filter = filter, phase = nextPhase)
        }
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
                state.copy(phase = buildResultsPhase(results, state.filter))
            }
            recordHistory(normalizedQuery)
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (error: Exception) {
            currentCoroutineContext().ensureActive()
            if (!isCurrentQuery(normalizedQuery)) return
            _uiState.update { state ->
                state.copy(
                    phase = SearchPhase.Error("搜索失败：${error.message ?: "未知错误"}"),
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
            if (state.phase is SearchPhase.Results) {
                state.copy(phase = buildResultsPhase(rawResults, state.filter))
            } else {
                state
            }
        }
    }

    private fun buildResultsPhase(
        results: List<MediaItemEntity>,
        filter: MediaSearchFilter,
    ): SearchPhase.Results {
        val sorted = results.sortedWith { first, second ->
            val titleComparison = NaturalOrder.compare(first.title, second.title)
            if (titleComparison != 0) titleComparison else first.id.compareTo(second.id)
        }
        val filtered = sorted
            .filter { item ->
                MediaSearchPolicy.matchesFilter(
                    mediaType = item.mediaType,
                    positionMs = item.positionMs,
                    durationMs = item.durationMs,
                    filter = filter,
                )
            }
            .map { item ->
                SearchResultItem(
                    item = item,
                    locationLabel = MediaSearchPolicy.buildLocationLabel(
                        folderName = folderNames[item.folderId].orEmpty(),
                        parentPath = item.parentPath,
                    ),
                )
            }
        return SearchPhase.Results(
            items = filtered,
            unfilteredCount = sorted.size,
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
