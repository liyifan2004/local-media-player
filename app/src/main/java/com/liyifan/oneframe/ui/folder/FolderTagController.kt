/*
[INPUT]: 依赖 kotlinx.coroutines（CoroutineScope、Job、flow 更新与收集）；依赖 data.MediaRepository、TagWriteResult；依赖 domain（TagPolicy、TagSelection、TagNameError、TagSummary）；依赖同包 FolderMessage
[OUTPUT]: 导出 FolderTagUiState 与 internal FolderTagController（标签弹层状态、打开时加载标签与所选媒体映射、逐项三态切换与乐观更新、弹层内快速新建并自动关联、关闭与清理）
[POS]: ui/folder 的多选批量打标签状态控制器。FolderViewModel 持有唯一实例并转发状态与操作；控制器持续收集标签摘要，按所选媒体集合用 TagPolicy 计算三态与切换目标，通过 MediaRepository.tags 批量写库，失败回滚乐观状态并回传错误消息。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.folder

import com.liyifan.oneframe.data.MediaRepository
import com.liyifan.oneframe.data.TagWriteResult
import com.liyifan.oneframe.domain.TagNameError
import com.liyifan.oneframe.domain.TagPolicy
import com.liyifan.oneframe.domain.TagSelection
import com.liyifan.oneframe.domain.TagSummary
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal const val TAG_LOAD_FAILED_MESSAGE = "标签加载失败，请重试"
internal const val TAG_UPDATE_FAILED_MESSAGE = "标签更新失败，请重试"

data class FolderTagUiState(
    val visible: Boolean = false,
    val selectedMediaIds: List<Long> = emptyList(),
    val tags: List<TagSummary> = emptyList(),
    val tagIdsByMedia: Map<Long, Set<Long>> = emptyMap(),
    val pendingTagIds: Set<Long> = emptySet(),
    val loading: Boolean = false,
    val creating: Boolean = false,
    val errorMessage: String? = null,
)

internal class FolderTagController(
    private val repository: MediaRepository,
    private val scope: CoroutineScope,
    private val messageSink: (FolderMessage) -> Unit,
) {
    private val _state = MutableStateFlow(FolderTagUiState())
    val state: StateFlow<FolderTagUiState> = _state.asStateFlow()

    private var loadJob: Job? = null
    private var mutationJob: Job? = null
    private var createJob: Job? = null

    init {
        scope.launch {
            repository.tags.observeSummaries().collect { summaries ->
                _state.update { it.copy(tags = summaries) }
            }
        }
    }

    fun open(selectedMediaIds: List<Long>) {
        val ids = selectedMediaIds.distinct()
        if (ids.isEmpty()) return
        dismiss()
        _state.update {
            it.copy(
                visible = true,
                selectedMediaIds = ids,
                tagIdsByMedia = emptyMap(),
                loading = true,
            )
        }
        loadJob = scope.launch {
            try {
                val map = repository.tags.getTagIdsForMedia(ids)
                _state.update { current ->
                    if (current.visible && current.selectedMediaIds == ids) {
                        current.copy(tagIdsByMedia = map, loading = false)
                    } else {
                        current
                    }
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                _state.update { current ->
                    if (current.visible && current.selectedMediaIds == ids) {
                        current.copy(
                            visible = false,
                            selectedMediaIds = emptyList(),
                            tagIdsByMedia = emptyMap(),
                            loading = false,
                        )
                    } else {
                        current
                    }
                }
                messageSink(FolderMessage.Info(TAG_LOAD_FAILED_MESSAGE))
            }
        }
    }

    fun dismiss() {
        loadJob?.cancel()
        loadJob = null
        _state.update {
            it.copy(
                visible = false,
                selectedMediaIds = emptyList(),
                tagIdsByMedia = emptyMap(),
                pendingTagIds = emptySet(),
                loading = false,
                creating = false,
                errorMessage = null,
            )
        }
    }

    fun reset() {
        dismiss()
    }

    fun toggleTag(tagId: Long) {
        val current = _state.value
        if (!current.visible || current.loading || current.creating) return
        if (current.selectedMediaIds.isEmpty() || current.pendingTagIds.isNotEmpty()) return
        if (mutationJob?.isActive == true) return
        val selection = TagPolicy.tagSelectionState(
            selectedMediaIds = current.selectedMediaIds,
            tagIdsByMedia = current.tagIdsByMedia,
            tagId = tagId,
        )
        val optimistic = current.selectedMediaIds.associateWith { mediaId ->
            TagPolicy.applyToggle(
                state = selection,
                currentTagIds = current.tagIdsByMedia[mediaId].orEmpty(),
                tagId = tagId,
            )
        }
        _state.update {
            it.copy(
                tagIdsByMedia = optimistic,
                pendingTagIds = setOf(tagId),
                errorMessage = null,
            )
        }
        mutationJob = scope.launch {
            try {
                if (selection == TagSelection.ALL) {
                    repository.tags.removeTagFromMedia(tagId, current.selectedMediaIds)
                } else {
                    repository.tags.addTagToMedia(tagId, current.selectedMediaIds)
                }
                val refreshed = repository.tags.getTagIdsForMedia(current.selectedMediaIds)
                _state.update { latest ->
                    if (latest.visible && latest.selectedMediaIds == current.selectedMediaIds) {
                        latest.copy(tagIdsByMedia = refreshed)
                    } else {
                        latest
                    }
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                _state.update { latest ->
                    if (latest.visible && latest.selectedMediaIds == current.selectedMediaIds) {
                        latest.copy(
                            tagIdsByMedia = current.tagIdsByMedia,
                            errorMessage = TAG_UPDATE_FAILED_MESSAGE,
                        )
                    } else {
                        latest
                    }
                }
                messageSink(FolderMessage.Info(TAG_UPDATE_FAILED_MESSAGE))
            } finally {
                _state.update { latest ->
                    if (latest.visible) {
                        latest.copy(pendingTagIds = latest.pendingTagIds - tagId)
                    } else {
                        latest
                    }
                }
            }
        }
    }

    fun createTag(rawName: String, onResult: (String?) -> Unit) {
        val validation = TagPolicy.validateName(rawName)
        if (validation != null) {
            onResult(TagPolicy.nameErrorMessage(validation))
            return
        }
        val current = _state.value
        if (!current.visible || current.selectedMediaIds.isEmpty()) return
        if (current.creating || current.pendingTagIds.isNotEmpty()) return
        if (createJob?.isActive == true) return
        val mediaIds = current.selectedMediaIds
        val normalized = TagPolicy.normalizeName(rawName)
        _state.update { it.copy(creating = true, errorMessage = null) }
        createJob = scope.launch {
            try {
                when (val result = repository.tags.createTag(normalized)) {
                    is TagWriteResult.Success -> {
                        try {
                            repository.tags.addTagToMedia(result.tag.id, mediaIds)
                            val refreshed = repository.tags.getTagIdsForMedia(mediaIds)
                            _state.update { latest ->
                                if (latest.visible && latest.selectedMediaIds == mediaIds) {
                                    latest.copy(tagIdsByMedia = refreshed)
                                } else {
                                    latest
                                }
                            }
                        } catch (cancellation: CancellationException) {
                            throw cancellation
                        } catch (_: Exception) {
                            _state.update { latest ->
                                if (latest.visible) {
                                    latest.copy(errorMessage = TAG_UPDATE_FAILED_MESSAGE)
                                } else {
                                    latest
                                }
                            }
                            messageSink(FolderMessage.Info(TAG_UPDATE_FAILED_MESSAGE))
                        }
                        onResult(null)
                    }

                    else -> onResult(tagWriteErrorMessage(result) ?: "创建标签失败，请重试")
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                onResult("创建标签失败，请重试")
            } finally {
                _state.update { it.copy(creating = false) }
            }
        }
    }

    private fun tagWriteErrorMessage(result: TagWriteResult): String? = when (result) {
        is TagWriteResult.Success -> null
        TagWriteResult.EmptyName -> TagPolicy.nameErrorMessage(TagNameError.EMPTY)
        TagWriteResult.TooLong -> TagPolicy.nameErrorMessage(TagNameError.TOO_LONG)
        TagWriteResult.InvalidCharacter -> TagPolicy.nameErrorMessage(TagNameError.INVALID_CHARACTER)
        TagWriteResult.DuplicateName -> "已有同名标签"
        TagWriteResult.NotFound -> "标签已不存在"
    }
}
