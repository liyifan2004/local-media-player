/*
[INPUT]: 依赖 androidx.annotation.StringRes、androidx.lifecycle（ViewModel、ViewModelProvider、viewModelScope、viewModelFactory）、kotlinx.coroutines（Channel、Job、flow）、R.string 与 R.plurals 的 hidden_* 字符串资源、ui.components（AppUiMessage、AppUiUndoAction、launchUiAction）、data（MediaItemEntity、MediaRepository）与 util.AppLog
[OUTPUT]: 导出 HiddenMediaUiState、HiddenMediaMessage（资源 ID、参数、复数数量与 undoable 标记）与 HiddenMediaMessage.toUiMessage() 统一消息薄映射、HiddenMediaError（LoadFailed）、HiddenMediaUndoSnapshot、HiddenMediaUndoStore、HiddenUndoResult 与 resolveHiddenUndoResult 纯规则，以及 HiddenMediaViewModel（加载/重试、单条取消隐藏与全部恢复的防重复提交、保存最近恢复快照、undoUnhide 批量重新隐藏与异常捕获资源化消息）
[POS]: ui/hidden 的状态持有者。HiddenMediaRoute 通过 factory 注入 MediaRepository 并收集状态与消息；所有写库动作经共享 launchUiAction 统一取消重抛、AppLog 失败记录、忙碌态与 finally 清理，单条/批量/撤销操作维护忙碌状态供页面禁用按钮；单条与全部恢复成功后保存最近快照并在成功消息上标记 undoable，undoUnhide 校验实际受影响数后清除快照或保留重试；消息经 Channel 一次性交付，页面经 toUiMessage 薄映射与共享解析器渲染。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.hidden

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.liyifan.oneframe.R
import com.liyifan.oneframe.data.MediaItemEntity
import com.liyifan.oneframe.data.MediaRepository
import com.liyifan.oneframe.ui.components.AppUiMessage
import com.liyifan.oneframe.ui.components.AppUiUndoAction
import com.liyifan.oneframe.ui.components.launchUiAction
import com.liyifan.oneframe.util.AppLog
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update

/** 隐藏媒体页加载失败分类；文案由页面按当前语言资源渲染。 */
enum class HiddenMediaError {
    LOAD_FAILED,
}

/** 隐藏媒体页一次性提示消息；参数由页面按当前语言资源解析，undoable 为 true 时页面提供「撤销」动作并调用 undoUnhide。 */
data class HiddenMediaMessage(
    val resId: Int,
    val args: List<Any> = emptyList(),
    val quantity: Int? = null,
    val undoable: Boolean = false,
)

/** 隐藏媒体消息到统一一次性消息模型的薄映射：保留资源参数、复数数量与可撤销标记。 */
internal fun HiddenMediaMessage.toUiMessage(): AppUiMessage = AppUiMessage(
    resId = resId,
    args = args,
    quantity = quantity,
    undoAction = if (undoable) AppUiUndoAction(kind = "UNDO_UNHIDE") else null,
)

/** 最近一次恢复显示的快照：撤销时按这些媒体 id 批量重新隐藏。 */
data class HiddenMediaUndoSnapshot(
    val mediaIds: List<Long>,
)

/** 最近恢复快照槽；空快照忽略，记录时去重并保留最新一次操作。 */
internal class HiddenMediaUndoStore {
    private var snapshot: HiddenMediaUndoSnapshot? = null

    val current: HiddenMediaUndoSnapshot?
        get() = snapshot

    fun record(snapshot: HiddenMediaUndoSnapshot) {
        if (snapshot.mediaIds.isEmpty()) return
        this.snapshot = HiddenMediaUndoSnapshot(snapshot.mediaIds.distinct())
    }

    fun clear() {
        snapshot = null
    }
}

/** 撤销重新隐藏的结果分类。 */
internal enum class HiddenUndoResult {
    RESTORED_TO_HIDDEN,
    PARTIAL,
    FAILED,
}

/** 按请求数量与实际受影响数量判定撤销结果；完整命中才视为成功并清空快照。 */
internal fun resolveHiddenUndoResult(affected: Int, requested: Int): HiddenUndoResult = when {
    requested <= 0 || affected <= 0 -> HiddenUndoResult.FAILED
    affected >= requested -> HiddenUndoResult.RESTORED_TO_HIDDEN
    else -> HiddenUndoResult.PARTIAL
}

data class HiddenMediaUiState(
    val isLoading: Boolean = true,
    val items: List<MediaItemEntity> = emptyList(),
    val error: HiddenMediaError? = null,
    val busyIds: Set<Long> = emptySet(),
    val busyAll: Boolean = false,
    val undoing: Boolean = false,
) {
    val operationBusy: Boolean
        get() = busyAll || busyIds.isNotEmpty() || undoing
}

class HiddenMediaViewModel(
    private val repository: MediaRepository?,
) : ViewModel() {
    private val _uiState = MutableStateFlow(HiddenMediaUiState())
    val uiState: StateFlow<HiddenMediaUiState> = _uiState.asStateFlow()

    private val _messages = Channel<HiddenMediaMessage>(Channel.BUFFERED)
    val messages: Flow<HiddenMediaMessage> = _messages.receiveAsFlow()

    private var observeJob: Job? = null
    private val undoStore = HiddenMediaUndoStore()

    init {
        startObserving()
    }

    /** 重新订阅隐藏媒体流；恢复加载态并清除错误。 */
    fun retryLoad() {
        if (observeJob?.isActive == true) return
        _uiState.update { it.copy(isLoading = true, error = null) }
        startObserving()
    }

    /** 取消隐藏单条媒体；同一媒体在途或批量恢复中时忽略重复点击，成功后保存可撤销快照。 */
    fun unhide(item: MediaItemEntity) {
        val current = _uiState.value
        if (current.operationBusy || item.id in current.busyIds) return
        _uiState.update { it.copy(busyIds = it.busyIds + item.id) }
        viewModelScope.launchUiAction(
            tag = "Hidden",
            action = "unhide",
            detail = { "mediaId=${item.id}" },
            onSuccess = { hidden ->
                if (hidden) {
                    undoStore.record(HiddenMediaUndoSnapshot(listOf(item.id)))
                }
                postMessage(
                    if (hidden) {
                        HiddenMediaMessage(
                            R.string.hidden_unhide_success,
                            listOf(item.title),
                            undoable = true,
                        )
                    } else {
                        HiddenMediaMessage(R.string.hidden_unhide_failed)
                    },
                )
            },
            onFailure = { postMessage(HiddenMediaMessage(R.string.hidden_unhide_failed)) },
            onFinally = { _uiState.update { it.copy(busyIds = it.busyIds - item.id) } },
        ) {
            repository?.setHidden(item.id, hidden = false) == true
        }
    }

    /** 恢复全部隐藏媒体；返回受影响数量并与请求数量比较给出部分失败提示，成功后保存可撤销快照。 */
    fun unhideAll() {
        val current = _uiState.value
        if (current.operationBusy) return
        val ids = current.items.map { it.id }
        if (ids.isEmpty()) return
        _uiState.update { it.copy(busyAll = true) }
        viewModelScope.launchUiAction(
            tag = "Hidden",
            action = "unhideAll",
            detail = { "count=${ids.size}" },
            onSuccess = { affected ->
                val notRestored = (ids.size - affected).coerceAtLeast(0)
                if (affected > 0) {
                    undoStore.record(HiddenMediaUndoSnapshot(ids))
                }
                val message = when {
                    affected > 0 && notRestored > 0 -> HiddenMediaMessage(
                        R.plurals.hidden_unhide_all_partial_format,
                        listOf(affected, notRestored),
                        quantity = affected,
                        undoable = true,
                    )
                    affected > 0 -> HiddenMediaMessage(
                        R.plurals.hidden_unhide_all_success,
                        listOf(affected),
                        quantity = affected,
                        undoable = true,
                    )
                    else -> HiddenMediaMessage(R.string.hidden_unhide_all_failed)
                }
                postMessage(message)
            },
            onFailure = { postMessage(HiddenMediaMessage(R.string.hidden_unhide_all_failed)) },
            onFinally = { _uiState.update { it.copy(busyAll = false) } },
        ) {
            repository?.setHiddenBatch(ids, hidden = false) ?: 0
        }
    }

    /** 撤销最近一次取消隐藏：按最近快照批量重新隐藏，完整成功才清空快照，失败保留快照供重试。 */
    fun undoUnhide() {
        val current = _uiState.value
        if (current.operationBusy) return
        val snapshot = undoStore.current ?: return
        _uiState.update { it.copy(undoing = true) }
        viewModelScope.launchUiAction(
            tag = "Hidden",
            action = "undoUnhide",
            detail = { "count=${snapshot.mediaIds.size}" },
            onSuccess = { affected ->
                when (resolveHiddenUndoResult(affected, snapshot.mediaIds.size)) {
                    HiddenUndoResult.RESTORED_TO_HIDDEN -> {
                        undoStore.clear()
                        postMessage(
                            HiddenMediaMessage(
                                resId = R.plurals.hidden_undo_success,
                                args = listOf(snapshot.mediaIds.size),
                                quantity = snapshot.mediaIds.size,
                            ),
                        )
                    }
                    HiddenUndoResult.PARTIAL, HiddenUndoResult.FAILED -> {
                        postMessage(HiddenMediaMessage(R.string.hidden_undo_failed))
                    }
                }
            },
            onFailure = { postMessage(HiddenMediaMessage(R.string.hidden_undo_failed)) },
            onFinally = { _uiState.update { it.copy(undoing = false) } },
        ) {
            repository?.setHiddenBatch(snapshot.mediaIds, hidden = true) ?: 0
        }
    }

    private fun startObserving() {
        val repo = repository
        if (repo == null) {
            _uiState.update {
                it.copy(isLoading = false, error = HiddenMediaError.LOAD_FAILED)
            }
            return
        }
        observeJob = viewModelScope.launchUiAction(
            tag = "Hidden",
            action = "observeHiddenItems",
            onFailure = {
                _uiState.update { state ->
                    state.copy(isLoading = false, error = HiddenMediaError.LOAD_FAILED)
                }
            },
        ) {
            repo.observeHiddenItems().collect { items ->
                _uiState.update { state ->
                    state.copy(isLoading = false, items = items, error = null)
                }
            }
        }
    }

    private fun postMessage(message: HiddenMediaMessage) {
        if (_messages.trySend(message).isFailure) {
            AppLog.w("Hidden", "messageDropped: $message")
        }
    }

    companion object {
        fun factory(repository: MediaRepository?): ViewModelProvider.Factory = viewModelFactory {
            initializer { HiddenMediaViewModel(repository) }
        }
    }
}
