/*
[INPUT]: 依赖 R.string 的 folder_* 字符串资源；依赖 kotlinx.coroutines（CoroutineScope、Job、flow 更新与收集）；依赖 data.MediaRepository、TagWriteResult；依赖 domain（TagPolicy、TagSelection、TagNameError、TagSummary）；依赖 ui.components（UiActionResult、runUiAction、launchUiAction）；依赖同包 FolderMessage（含 LocalizedInfo 资源消息）
[OUTPUT]: 导出 FolderTagError 枚举、FolderTagUiState（含 error: FolderTagError?）与 internal FolderTagController（标签弹层状态、打开时加载标签与所选媒体映射、逐项三态切换与乐观更新、弹层内快速新建并自动关联、关闭与清理）
[POS]: ui/folder 的多选批量打标签状态控制器。FolderViewModel 持有唯一实例并转发状态与操作；控制器收集标签摘要，按所选媒体集合用 TagPolicy 计算三态与切换目标；加载、切换、创建与关联写库经共享 runUiAction/launchUiAction 统一取消重抛、AppLog 失败记录、回滚与消息映射；dismiss/reset 取消加载与在途写入/新建任务并清空临时状态，避免旧任务阻塞新弹层交互；快速新建后关联失败返回 ASSOCIATE_FAILED 并保留弹窗输入供重试。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.folder

import com.liyifan.oneframe.R
import com.liyifan.oneframe.data.MediaRepository
import com.liyifan.oneframe.data.TagWriteResult
import com.liyifan.oneframe.domain.TagNameError
import com.liyifan.oneframe.domain.TagPolicy
import com.liyifan.oneframe.domain.TagSelection
import com.liyifan.oneframe.domain.TagSummary
import com.liyifan.oneframe.ui.components.launchUiAction
import com.liyifan.oneframe.ui.components.runUiAction
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** 标签弹层错误枚举：校验、新建与更新失败由 FolderTagDialog 按当前语言资源渲染。 */
enum class FolderTagError {
    NAME_EMPTY,
    NAME_TOO_LONG,
    NAME_INVALID,
    DUPLICATE_NAME,
    NOT_FOUND,
    CREATE_FAILED,
    UPDATE_FAILED,
    ASSOCIATE_FAILED,
}

data class FolderTagUiState(
    val visible: Boolean = false,
    val selectedMediaIds: List<Long> = emptyList(),
    val tags: List<TagSummary> = emptyList(),
    val tagIdsByMedia: Map<Long, Set<Long>> = emptyMap(),
    val pendingTagIds: Set<Long> = emptySet(),
    val loading: Boolean = false,
    val creating: Boolean = false,
    val error: FolderTagError? = null,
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
            val outcome = runUiAction(
                tag = "FolderTagController",
                action = "openTags",
                detail = { "count=${ids.size}" },
            ) {
                repository.tags.getTagIdsForMedia(ids)
            }
            if (outcome.isSuccess) {
                _state.update { current ->
                    if (current.visible && current.selectedMediaIds == ids) {
                        current.copy(tagIdsByMedia = outcome.value, loading = false)
                    } else {
                        current
                    }
                }
            } else {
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
                messageSink(FolderMessage.LocalizedInfo(R.string.folder_tag_load_failed))
            }
        }
    }

    fun dismiss() {
        loadJob?.cancel()
        loadJob = null
        mutationJob?.cancel()
        mutationJob = null
        createJob?.cancel()
        createJob = null
        _state.update {
            it.copy(
                visible = false,
                selectedMediaIds = emptyList(),
                tagIdsByMedia = emptyMap(),
                pendingTagIds = emptySet(),
                loading = false,
                creating = false,
                error = null,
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
                error = null,
            )
        }
        mutationJob = scope.launchUiAction(
            tag = "FolderTagController",
            action = "toggleTag",
            detail = { "tagId=$tagId" },
            onFailure = {
                _state.update { latest ->
                    if (latest.visible && latest.selectedMediaIds == current.selectedMediaIds) {
                        latest.copy(
                            tagIdsByMedia = current.tagIdsByMedia,
                            error = FolderTagError.UPDATE_FAILED,
                        )
                    } else {
                        latest
                    }
                }
                messageSink(FolderMessage.LocalizedInfo(R.string.folder_tag_update_failed))
            },
            onFinally = {
                _state.update { latest ->
                    if (latest.visible) {
                        latest.copy(pendingTagIds = latest.pendingTagIds - tagId)
                    } else {
                        latest
                    }
                }
            },
        ) {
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
        }
    }

    fun createTag(rawName: String, onResult: (FolderTagError?) -> Unit) {
        val validation = TagPolicy.validateName(rawName)
        if (validation != null) {
            onResult(validation.toFolderTagError())
            return
        }
        val current = _state.value
        if (!current.visible || current.selectedMediaIds.isEmpty()) return
        if (current.creating || current.pendingTagIds.isNotEmpty()) return
        if (createJob?.isActive == true) return
        val mediaIds = current.selectedMediaIds
        val normalized = TagPolicy.normalizeName(rawName)
        _state.update { it.copy(creating = true, error = null) }
        createJob = scope.launchUiAction(
            tag = "FolderTagController",
            action = "createTag",
            detail = { "nameLength=${normalized.length}" },
            onFailure = { onResult(FolderTagError.CREATE_FAILED) },
            onFinally = { _state.update { it.copy(creating = false) } },
        ) {
            val outcome = runUiAction(
                tag = "FolderTagController",
                action = "createTag.create",
            ) {
                repository.tags.createTag(normalized)
            }
            if (outcome.isSuccess) {
                when (val result = outcome.value) {
                    is TagWriteResult.Success -> {
                        val associated = runUiAction(
                            tag = "FolderTagController",
                            action = "createTag.associate",
                            detail = { "tagId=${result.tag.id}" },
                        ) {
                            repository.tags.addTagToMedia(result.tag.id, mediaIds)
                            val refreshed = repository.tags.getTagIdsForMedia(mediaIds)
                            _state.update { latest ->
                                if (latest.visible && latest.selectedMediaIds == mediaIds) {
                                    latest.copy(tagIdsByMedia = refreshed)
                                } else {
                                    latest
                                }
                            }
                        }
                        val associateError: FolderTagError? = if (associated.isSuccess) {
                            null
                        } else {
                            _state.update { latest ->
                                if (latest.visible) {
                                    latest.copy(error = FolderTagError.ASSOCIATE_FAILED)
                                } else {
                                    latest
                                }
                            }
                            messageSink(
                                FolderMessage.LocalizedInfo(
                                    R.string.folder_tag_create_associate_failed,
                                ),
                            )
                            FolderTagError.ASSOCIATE_FAILED
                        }
                        onResult(associateError)
                    }

                    else -> onResult(
                        result.toFolderTagError() ?: FolderTagError.CREATE_FAILED,
                    )
                }
            } else {
                onResult(FolderTagError.CREATE_FAILED)
            }
        }
    }
}

private fun TagNameError.toFolderTagError(): FolderTagError = when (this) {
    TagNameError.EMPTY -> FolderTagError.NAME_EMPTY
    TagNameError.TOO_LONG -> FolderTagError.NAME_TOO_LONG
    TagNameError.INVALID_CHARACTER -> FolderTagError.NAME_INVALID
}

private fun TagWriteResult.toFolderTagError(): FolderTagError? = when (this) {
    is TagWriteResult.Success -> null
    TagWriteResult.EmptyName -> FolderTagError.NAME_EMPTY
    TagWriteResult.TooLong -> FolderTagError.NAME_TOO_LONG
    TagWriteResult.InvalidCharacter -> FolderTagError.NAME_INVALID
    TagWriteResult.DuplicateName -> FolderTagError.DUPLICATE_NAME
    TagWriteResult.NotFound -> FolderTagError.NOT_FOUND
}
