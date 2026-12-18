/*
[INPUT]: 依赖 kotlinx.coroutines（CoroutineScope、flow 更新）；依赖 data（MediaRepository、MediaTitleRenameResult）；依赖 domain（MediaTitlePolicy、MediaTitleError）；依赖 ui.components（UiActionResult、runUiAction）；依赖同包 FolderMessage（含 LocalizedInfo 资源消息）
[OUTPUT]: 导出 FolderTitleError 枚举（含 from 映射）、FolderTitleEditState（error: FolderTitleError?）与 internal FolderTitleController（open/rename/dismiss/clearError/reset）及 internal 纯函数 titleRenameError、titleRenameErrorMessage
[POS]: ui/folder 的单条媒体显示标题编辑状态控制器。FolderViewModel 持有实例并转发状态与操作；重命名写库经共享 runUiAction 统一取消重抛与 AppLog 失败记录；FolderRoute 在弹窗可见时挂载 RenameMediaDialog，由 UI 按 FolderTitleError 以当前语言渲染内联错误；状态携带 defaultTitle（由 fileName 派生的默认显示名）供弹窗一键恢复默认名称；写库成功后重置弹窗、通过回调清空多选并发送资源化「标题已更新」消息，失败保留弹窗并写入错误枚举。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.folder

import com.liyifan.oneframe.R
import com.liyifan.oneframe.data.MediaRepository
import com.liyifan.oneframe.data.MediaTitleRenameResult
import com.liyifan.oneframe.domain.MediaTitleError
import com.liyifan.oneframe.domain.MediaTitlePolicy
import com.liyifan.oneframe.ui.components.runUiAction
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** 标题编辑错误枚举：校验错误与结果错误由 UI 按当前语言资源渲染。 */
enum class FolderTitleError {
    EMPTY,
    TOO_LONG,
    INVALID_CHARACTER,
    MEDIA_MISSING,
    RENAME_FAILED,
    ;

    companion object {
        fun from(error: MediaTitleError): FolderTitleError = when (error) {
            MediaTitleError.EMPTY -> EMPTY
            MediaTitleError.TOO_LONG -> TOO_LONG
            MediaTitleError.INVALID_CHARACTER -> INVALID_CHARACTER
        }
    }
}

/** 单条媒体标题编辑弹窗状态；mediaId 非空即弹窗可见，initialTitle 为打开时的预填文本。 */
data class FolderTitleEditState(
    val mediaId: Long? = null,
    val initialTitle: String = "",
    val busy: Boolean = false,
    val error: FolderTitleError? = null,
    /** 由原文件名派生的默认显示名，用于恢复默认名称。 */
    val defaultTitle: String = "",
) {
    val visible: Boolean
        get() = mediaId != null
}

internal fun titleRenameError(result: MediaTitleRenameResult): FolderTitleError? = when (result) {
    MediaTitleRenameResult.Success -> null
    is MediaTitleRenameResult.Invalid -> FolderTitleError.from(result.error)
    MediaTitleRenameResult.NotFound -> FolderTitleError.MEDIA_MISSING
    MediaTitleRenameResult.Failure -> FolderTitleError.RENAME_FAILED
}

internal fun titleRenameErrorMessage(result: MediaTitleRenameResult): String? = when (result) {
    MediaTitleRenameResult.Success -> null
    is MediaTitleRenameResult.Invalid -> MediaTitlePolicy.titleErrorMessage(result.error)
    MediaTitleRenameResult.NotFound -> MediaTitlePolicy.MESSAGE_MEDIA_MISSING
    MediaTitleRenameResult.Failure -> MediaTitlePolicy.MESSAGE_RENAME_FAILED
}

internal class FolderTitleController(
    private val repository: MediaRepository,
    private val scope: CoroutineScope,
    private val messageSink: (FolderMessage) -> Unit,
    private val onRenamed: () -> Unit,
) {
    private val _state = MutableStateFlow(FolderTitleEditState())
    val state: StateFlow<FolderTitleEditState> = _state.asStateFlow()

    /** 打开标题编辑弹窗并预填当前显示标题（title 为空回退文件名）；保存中忽略重复打开。 */
    fun open(mediaId: Long, title: String, fileName: String) {
        if (_state.value.busy) return
        _state.value = FolderTitleEditState(
            mediaId = mediaId,
            initialTitle = MediaTitlePolicy.displayTitle(title, fileName),
            defaultTitle = MediaTitlePolicy.displayTitle("", fileName),
        )
    }

    /** 关闭弹窗并清空状态；保存中忽略关闭请求。 */
    fun dismiss() {
        if (_state.value.busy) return
        _state.value = FolderTitleEditState()
    }

    /** 清除服务端结果错误，保留当前弹窗与预填文本；输入变更时由弹窗调用。 */
    fun clearError() {
        _state.update { current ->
            if (current.error == null) current else current.copy(error = null)
        }
    }

    /** 校验并调用仓库更新标题；成功重置弹窗、回调清空选择并发送提示，失败写入错误枚举并保留弹窗。 */
    fun rename(rawTitle: String) {
        val current = _state.value
        val mediaId = current.mediaId ?: return
        if (current.busy) return
        val validation = MediaTitlePolicy.validateTitle(rawTitle)
        if (validation != null) {
            _state.value = current.copy(error = FolderTitleError.from(validation))
            return
        }
        _state.value = current.copy(busy = true, error = null)
        scope.launch {
            val outcome = runUiAction(
                tag = "FolderTitleController",
                action = "renameMediaTitle",
                detail = { "mediaId=$mediaId" },
            ) {
                repository.renameMediaTitle(mediaId, rawTitle)
            }
            val result = if (outcome.isSuccess) outcome.value else MediaTitleRenameResult.Failure
            if (_state.value.mediaId != mediaId) return@launch
            val error = titleRenameError(result)
            if (error == null) {
                _state.value = FolderTitleEditState()
                messageSink(FolderMessage.LocalizedInfo(R.string.folder_title_renamed))
                onRenamed()
            } else {
                _state.update { state ->
                    if (state.mediaId == mediaId) {
                        state.copy(busy = false, error = error)
                    } else {
                        state
                    }
                }
            }
        }
    }

    /** 清空弹窗状态；由 FolderViewModel.clearSelection 同步调用，丢弃已离开弹窗的在途结果。 */
    fun reset() {
        _state.value = FolderTitleEditState()
    }
}
