/*
[INPUT]: 依赖 androidx.lifecycle.ViewModel/viewModelScope/kotlinx.coroutines.flow；依赖 data.MediaRepository、MediaItemEntity；依赖 domain.MediaSearchPolicy、MediaSearchFilter、NaturalOrder
[OUTPUT]: 导出 SearchViewModel、SearchUiState、SearchPhase、SearchResultItem
[POS]: ui/search 的状态持有者。接收输入后按 200ms 防抖调用 repository.searchItems，空查询不查库；观察文件夹名称生成结果位置标签，按 MediaSearchFilter 在内存中筛选并按标题自然序排序，隔离取消异常与过期查询回写。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.search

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

data class SearchUiState(
    val query: String = "",
    val filter: MediaSearchFilter = MediaSearchFilter.ALL,
    val phase: SearchPhase = SearchPhase.Idle,
)

class SearchViewModel(
    private val repository: MediaRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(SearchUiState())
    val uiState: StateFlow<SearchUiState> = _uiState.asStateFlow()

    private var searchJob: Job? = null
    private var lastRequestedQuery: String = ""
    private var rawResults: List<MediaItemEntity> = emptyList()
    private var folderNames: Map<Long, String> = emptyMap()

    init {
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

        fun factory(repository: MediaRepository): ViewModelProvider.Factory = viewModelFactory {
            initializer { SearchViewModel(repository) }
        }
    }
}
