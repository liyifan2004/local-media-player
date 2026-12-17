/*
[INPUT]: 依赖 androidx.lifecycle.ViewModel、ViewModelProvider、viewModelScope、viewmodel.initializer、viewModelFactory、kotlinx.coroutines.flow（MutableStateFlow、StateFlow、SharingStarted、asStateFlow、stateIn、combine、collect）；依赖 data.MediaRepository、TagWriteResult、TagMergeResult；依赖 domain（MediaTagPair、TagSummary、TagPolicy、TagNameError、TagMergeError）；依赖同包 TagsError、TagsMessage 与扩展映射 toTagsError
[OUTPUT]: 导出 TagsUiState（全部标签、searchQuery、派生 visibleTags 与 isSearchActive）与 TagsViewModel（观察标签摘要、按名称搜索过滤标签、创建/重命名/删除/合并标签、busy 防重复提交状态与 TagsMessage 消息流）与 factory
[POS]: ui/tags 的状态持有者。只通过 MediaRepository.tags 读写标签，不直接接触 DAO；将标签摘要流与搜索词合并为 TagsUiState，过滤经 TagPolicy.filterSummaries 保持自然序；创建、重命名、删除与合并统一经 launchExclusive 单飞闸门执行，协程结束或取消时在 finally 释放 busy；创建与重命名先经 TagPolicy 同步校验并以 TagsError 回调，重名与缺失映射为错误枚举；合并标签先经 TagPolicy.validateMerge 校验同 id 与存在性，并由 observeMediaTagPairs 快照记录来源/目标关联，成功写入 TagsMessage.Merged 消息流，失败通过回调返回 TagsError；undoMerge 重建来源标签、恢复来源关联并只从原本不含目标标签的媒体移除目标关联，成功/失败写 MergeUndone/MergeUndoFailed 消息；写库异常转为 TagsError，删除结果写入单次 TagsMessage 消息流供页面按当前语言渲染 Snackbar。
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
import com.liyifan.oneframe.domain.MediaTagPair
import com.liyifan.oneframe.domain.TagPolicy
import com.liyifan.oneframe.domain.TagSummary
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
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
    private data class MergeUndoSnapshot(
        val sourceName: String,
        val targetId: Long,
        val sourceMediaIds: Set<Long>,
        val targetMediaIds: Set<Long>,
    )

    private val _busy = MutableStateFlow(false)
    private var mediaTagPairs: List<MediaTagPair> = emptyList()
    private var lastMergeUndo: MergeUndoSnapshot? = null
    private val _message = MutableStateFlow<TagsMessage?>(null)
    private val _searchQuery = MutableStateFlow("")

    init {
        viewModelScope.launch {
            repository.tags.observeMediaTagPairs().collect { pairs ->
                mediaTagPairs = pairs
            }
        }
    }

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

    /** 单次操作结果消息，由页面按当前语言渲染为 Snackbar 后调用 consumeMessage 清空。 */
    val message: StateFlow<TagsMessage?> = _message.asStateFlow()

    /** 更新标签搜索词；空白查询等价于不过滤。 */
    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    /** 清空标签搜索词并恢复全部标签展示。 */
    fun clearSearch() {
        _searchQuery.value = ""
    }

    /** 以单飞 busy 闸门执行写操作；无论正常结束、异常还是协程取消都在 finally 释放 busy。 */
    private fun launchExclusive(block: suspend () -> Unit): Boolean {
        if (_busy.value) return false
        _busy.value = true
        viewModelScope.launch {
            try {
                block()
            } finally {
                _busy.value = false
            }
        }
        return true
    }

    fun createTag(rawName: String, onResult: (TagsError?) -> Unit) {
        val validation = TagPolicy.validateName(rawName)
        if (validation != null) {
            onResult(validation.toTagsError())
            return
        }
        launchExclusive {
            val error = try {
                repository.tags.createTag(rawName).toTagsError()
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                TagsError.CREATE_FAILED
            }
            onResult(error)
        }
    }

    fun renameTag(tagId: Long, rawName: String, onResult: (TagsError?) -> Unit) {
        val validation = TagPolicy.validateName(rawName)
        if (validation != null) {
            onResult(validation.toTagsError())
            return
        }
        launchExclusive {
            val error = try {
                repository.tags.renameTag(tagId, rawName).toTagsError()
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                TagsError.RENAME_FAILED
            }
            if (error != null) _message.value = TagsMessage.Error(error)
            onResult(error)
        }
    }

    fun deleteTag(tagId: Long) {
        launchExclusive {
            try {
                val deleted = repository.tags.deleteTag(tagId)
                _message.value = if (deleted) TagsMessage.Deleted else TagsMessage.NotFound
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                _message.value = TagsMessage.DeleteFailed
            }
        }
    }

    /**
     * 将来源标签合并到目标标签；成功写入 TagsMessage.Merged 消息并回调 null，失败通过回调返回错误枚举。
     * 先经 TagPolicy.validateMerge 校验同 id 与存在性，busy 期间忽略重复提交。
     */
    fun mergeTags(
        sourceId: Long,
        targetId: Long,
        targetName: String,
        onResult: (TagsError?) -> Unit,
    ) {
        val validation = TagPolicy.validateMerge(sourceId, targetId, tags.value)
        if (validation != null) {
            onResult(validation.toTagsError())
            return
        }
        launchExclusive {
            val sourceName = tags.value.firstOrNull { tag -> tag.id == sourceId }?.name.orEmpty()
            val pairsSnapshot = mediaTagPairs
            val sourceMediaIds = pairsSnapshot
                .filter { pair -> pair.tagId == sourceId }
                .map { pair -> pair.mediaId }
                .toSet()
            val targetMediaIds = pairsSnapshot
                .filter { pair -> pair.tagId == targetId }
                .map { pair -> pair.mediaId }
                .toSet()
            val error = try {
                when (val result = repository.tags.mergeTags(sourceId, targetId)) {
                    is TagMergeResult.Success -> {
                        lastMergeUndo = MergeUndoSnapshot(
                            sourceName = sourceName,
                            targetId = targetId,
                            sourceMediaIds = sourceMediaIds,
                            targetMediaIds = targetMediaIds,
                        )
                        _message.value = TagsMessage.Merged(targetName)
                        null
                    }
                    TagMergeResult.SameTag -> TagsError.MERGE_SAME_TAG
                    TagMergeResult.SourceNotFound -> TagsError.MERGE_SOURCE_MISSING
                    TagMergeResult.TargetNotFound -> TagsError.MERGE_TARGET_MISSING
                    TagMergeResult.Failure -> TagsError.MERGE_FAILED
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                TagsError.MERGE_FAILED
            }
            onResult(error)
        }
    }

    /** 撤销最近一次合并：重建来源标签并把原关联恢复到来源，同时只从原本不含目标标签的媒体移除目标关联。 */
    fun undoMerge() {
        val snapshot = lastMergeUndo ?: return
        launchExclusive {
            val error = try {
                when (val created = repository.tags.createTag(snapshot.sourceName)) {
                    is TagWriteResult.Success -> {
                        val restoredTagId = created.tag.id
                        if (snapshot.sourceMediaIds.isNotEmpty()) {
                            repository.tags.addTagToMedia(restoredTagId, snapshot.sourceMediaIds)
                        }
                        val onlySourceMediaIds = snapshot.sourceMediaIds - snapshot.targetMediaIds
                        if (onlySourceMediaIds.isNotEmpty()) {
                            repository.tags.removeTagFromMedia(snapshot.targetId, onlySourceMediaIds)
                        }
                        if (lastMergeUndo == snapshot) lastMergeUndo = null
                        _message.value = TagsMessage.MergeUndone(snapshot.sourceName)
                        null
                    }
                    TagWriteResult.DuplicateName,
                    TagWriteResult.NotFound,
                    TagWriteResult.EmptyName,
                    TagWriteResult.TooLong,
                    TagWriteResult.InvalidCharacter -> TagsError.MERGE_FAILED
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                TagsError.MERGE_FAILED
            }
            if (error != null) {
                _message.value = TagsMessage.MergeUndoFailed
            }
        }
    }

    fun consumeMessage() {
        _message.value = null
    }

    companion object {
        fun factory(repository: MediaRepository): ViewModelProvider.Factory = viewModelFactory {
            initializer { TagsViewModel(repository) }
        }
    }
}
