/*
[INPUT]: 依赖 androidx.lifecycle.ViewModel、ViewModelProvider、viewModelScope、viewmodel.initializer、viewModelFactory、kotlinx.coroutines.flow（MutableStateFlow、StateFlow、SharingStarted、asStateFlow、stateIn、combine）；依赖 data.MediaRepository、TagWriteResult、TagMergeResult；依赖 domain（TagSummary、TagPolicy、TagNameError、TagMergeError）
[OUTPUT]: 导出 TagsUiState（全部标签、searchQuery、派生 visibleTags 与 isSearchActive）与 TagsViewModel（观察标签摘要、按名称搜索过滤标签、创建/重命名/删除/合并标签、busy 防重复提交状态与 Snackbar 消息流）与 factory
[POS]: ui/tags 的状态持有者。只通过 MediaRepository.tags 读写标签，不直接接触 DAO；将标签摘要流与搜索词合并为 TagsUiState，过滤经 TagPolicy.filterSummaries 保持自然序，setSearchQuery/clearSearch 只改查询不改标签数据；创建与重命名先经 TagPolicy 同步校验并返回可读错误，重名与缺失映射为内联提示；合并标签先经 TagPolicy.validateMerge 校验同 id 与存在性，成功写入「已合并到「目标」」消息流，失败通过回调返回可读错误；写库异常转为可读消息，删除异常写入单次消息流供页面 Snackbar 显示。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.tags

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.liyifan.oneframe.data.MediaRepository
import com.liyifan.oneframe.data.TagMergeResult
import com.liyifan.oneframe.data.TagWriteResult
import com.liyifan.oneframe.domain.TagMergeError
import com.liyifan.oneframe.domain.TagNameError
import com.liyifan.oneframe.domain.TagPolicy
import com.liyifan.oneframe.domain.TagSummary
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** 标签管理页状态：全部标签、搜索词与经 TagPolicy 过滤的展示标签。 */
data class TagsUiState(
    val tags: List<TagSummary> = emptyList(),
    val searchQuery: String = "",
) {
    /** 按名称过滤后的标签，保持既有自然序；空白查询返回全部。 */
    val visibleTags: List<TagSummary> = TagPolicy.filterSummaries(tags, searchQuery)

    /** 查询去除空白后非空即处于搜索态。 */
    val isSearchActive: Boolean
        get() = TagPolicy.normalizeName(searchQuery).isNotEmpty()
}

class TagsViewModel(
    private val repository: MediaRepository,
) : ViewModel() {
    private val _busy = MutableStateFlow(false)
    private val _message = MutableStateFlow<String?>(null)
    private val _searchQuery = MutableStateFlow("")

    val tags: StateFlow<List<TagSummary>> = repository.tags.observeSummaries()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = emptyList(),
        )

    /** 标签列表与搜索词合并后的页面状态；新增/重命名/删除/合并后过滤结果随标签流自动更新。 */
    val uiState: StateFlow<TagsUiState> = combine(tags, _searchQuery) { summaries, query ->
        TagsUiState(tags = summaries, searchQuery = query)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = TagsUiState(),
    )

    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    /** 单次操作结果消息，由页面以 Snackbar 展示后调用 consumeMessage 清空。 */
    val message: StateFlow<String?> = _message.asStateFlow()

    /** 更新标签搜索词；空白查询等价于不过滤。 */
    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    /** 清空标签搜索词并恢复全部标签展示。 */
    fun clearSearch() {
        _searchQuery.value = ""
    }

    fun createTag(rawName: String, onResult: (String?) -> Unit) {
        val validation = TagPolicy.validateName(rawName)
        if (validation != null) {
            onResult(TagPolicy.nameErrorMessage(validation))
            return
        }
        if (_busy.value) return
        _busy.value = true
        viewModelScope.launch {
            val error = try {
                tagWriteErrorMessage(repository.tags.createTag(rawName))
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                "创建标签失败，请重试"
            }
            _busy.value = false
            onResult(error)
        }
    }

    fun renameTag(tagId: Long, rawName: String, onResult: (String?) -> Unit) {
        val validation = TagPolicy.validateName(rawName)
        if (validation != null) {
            onResult(TagPolicy.nameErrorMessage(validation))
            return
        }
        if (_busy.value) return
        _busy.value = true
        viewModelScope.launch {
            val error = try {
                tagWriteErrorMessage(repository.tags.renameTag(tagId, rawName))
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                "重命名失败，请重试"
            }
            if (error != null) _message.value = error
            _busy.value = false
            onResult(error)
        }
    }

    fun deleteTag(tagId: Long) {
        if (_busy.value) return
        _busy.value = true
        viewModelScope.launch {
            try {
                val deleted = repository.tags.deleteTag(tagId)
                _message.value = if (deleted) "已删除标签" else "标签已不存在"
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                _message.value = "删除标签失败，请重试"
            } finally {
                _busy.value = false
            }
        }
    }

    /**
     * 将来源标签合并到目标标签；成功写入 Snackbar 消息并回调 null，失败通过回调返回可读错误。
     * 先经 TagPolicy.validateMerge 校验同 id 与存在性，busy 期间忽略重复提交。
     */
    fun mergeTags(
        sourceId: Long,
        targetId: Long,
        targetName: String,
        onResult: (String?) -> Unit,
    ) {
        val validation = TagPolicy.validateMerge(sourceId, targetId, tags.value)
        if (validation != null) {
            onResult(TagPolicy.mergeErrorMessage(validation))
            return
        }
        if (_busy.value) return
        _busy.value = true
        viewModelScope.launch {
            val error = try {
                when (val result = repository.tags.mergeTags(sourceId, targetId)) {
                    is TagMergeResult.Success -> {
                        _message.value = "已合并到「$targetName」"
                        null
                    }
                    TagMergeResult.SameTag -> TagPolicy.mergeErrorMessage(TagMergeError.SAME_TAG)
                    TagMergeResult.SourceNotFound -> TagPolicy.mergeErrorMessage(TagMergeError.SOURCE_NOT_FOUND)
                    TagMergeResult.TargetNotFound -> TagPolicy.mergeErrorMessage(TagMergeError.TARGET_NOT_FOUND)
                    TagMergeResult.Failure -> "合并失败，请重试"
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                "合并失败，请重试"
            }
            _busy.value = false
            onResult(error)
        }
    }

    fun consumeMessage() {
        _message.value = null
    }

    private fun tagWriteErrorMessage(result: TagWriteResult): String? = when (result) {
        is TagWriteResult.Success -> null
        TagWriteResult.EmptyName -> TagPolicy.nameErrorMessage(TagNameError.EMPTY)
        TagWriteResult.TooLong -> TagPolicy.nameErrorMessage(TagNameError.TOO_LONG)
        TagWriteResult.InvalidCharacter -> TagPolicy.nameErrorMessage(TagNameError.INVALID_CHARACTER)
        TagWriteResult.DuplicateName -> "已有同名标签"
        TagWriteResult.NotFound -> "标签已不存在"
    }

    companion object {
        fun factory(repository: MediaRepository): ViewModelProvider.Factory = viewModelFactory {
            initializer { TagsViewModel(repository) }
        }
    }
}
