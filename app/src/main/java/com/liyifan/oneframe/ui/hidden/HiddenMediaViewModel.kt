/*
[INPUT]: 依赖 androidx.annotation.StringRes、androidx.lifecycle（ViewModel、ViewModelProvider、viewModelScope、viewModelFactory）、kotlinx.coroutines（CancellationException、Channel、Job、flow、launch）、R.string 的 hidden_* 字符串资源、data（MediaItemEntity、MediaRepository）与 util.AppLog
[OUTPUT]: 导出 HiddenMediaUiState、HiddenMediaMessage（资源 ID 与参数）、HiddenMediaError（LoadFailed）与 HiddenMediaViewModel（加载/重试、单条取消隐藏与全部恢复的防重复提交、异常捕获与资源化消息）
[POS]: ui/hidden 的状态持有者。HiddenMediaRoute 通过 factory 注入 MediaRepository 并收集状态与消息；所有写库与错误处理离开 Composable 回调，单条/批量操作维护忙碌状态供页面禁用按钮；消息经 Channel 一次性交付。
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
import com.liyifan.oneframe.util.AppLog
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** 隐藏媒体页加载失败分类；文案由页面按当前语言资源渲染。 */
enum class HiddenMediaError {
    LOAD_FAILED,
}

/** 隐藏媒体页一次性提示消息；参数由页面按当前语言资源解析。 */
data class HiddenMediaMessage(
    @StringRes val resId: Int,
    val args: List<Any> = emptyList(),
    val quantity: Int? = null,
)

data class HiddenMediaUiState(
    val isLoading: Boolean = true,
    val items: List<MediaItemEntity> = emptyList(),
    val error: HiddenMediaError? = null,
    val busyIds: Set<Long> = emptySet(),
    val busyAll: Boolean = false,
) {
    val operationBusy: Boolean
        get() = busyAll || busyIds.isNotEmpty()
}

class HiddenMediaViewModel(
    private val repository: MediaRepository?,
) : ViewModel() {
    private val _uiState = MutableStateFlow(HiddenMediaUiState())
    val uiState: StateFlow<HiddenMediaUiState> = _uiState.asStateFlow()

    private val _messages = Channel<HiddenMediaMessage>(Channel.BUFFERED)
    val messages: Flow<HiddenMediaMessage> = _messages.receiveAsFlow()

    private var observeJob: Job? = null

    init {
        startObserving()
    }

    /** 重新订阅隐藏媒体流；恢复加载态并清除错误。 */
    fun retryLoad() {
        if (observeJob?.isActive == true) return
        _uiState.update { it.copy(isLoading = true, error = null) }
        startObserving()
    }

    /** 取消隐藏单条媒体；同一媒体在途或批量恢复中时忽略重复点击。 */
    fun unhide(item: MediaItemEntity) {
        val current = _uiState.value
        if (current.busyAll || item.id in current.busyIds) return
        _uiState.update { it.copy(busyIds = it.busyIds + item.id) }
        viewModelScope.launch {
            try {
                val hidden = repository?.setHidden(item.id, hidden = false) == true
                postMessage(
                    if (hidden) {
                        HiddenMediaMessage(R.string.hidden_unhide_success, listOf(item.title))
                    } else {
                        HiddenMediaMessage(R.string.hidden_unhide_failed)
                    },
                )
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (error: Exception) {
                AppLog.failure("Hidden", "unhide", error, "mediaId=${item.id}")
                postMessage(HiddenMediaMessage(R.string.hidden_unhide_failed))
            } finally {
                _uiState.update { it.copy(busyIds = it.busyIds - item.id) }
            }
        }
    }

    /** 恢复全部隐藏媒体；返回受影响数量并与请求数量比较给出部分失败提示。 */
    fun unhideAll() {
        val current = _uiState.value
        if (current.busyAll || current.busyIds.isNotEmpty()) return
        val ids = current.items.map { it.id }
        if (ids.isEmpty()) return
        _uiState.update { it.copy(busyAll = true) }
        viewModelScope.launch {
            try {
                val affected = repository?.setHiddenBatch(ids, hidden = false) ?: 0
                val notRestored = (ids.size - affected).coerceAtLeast(0)
                val message = when {
                    affected > 0 && notRestored > 0 -> HiddenMediaMessage(
                        R.plurals.hidden_unhide_all_partial_format,
                        listOf(affected, notRestored),
                        quantity = affected,
                    )
                    affected > 0 -> HiddenMediaMessage(
                        R.plurals.hidden_unhide_all_success,
                        listOf(affected),
                        quantity = affected,
                    )
                    else -> HiddenMediaMessage(R.string.hidden_unhide_all_failed)
                }
                postMessage(message)
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (error: Exception) {
                AppLog.failure("Hidden", "unhideAll", error, "count=${ids.size}")
                postMessage(HiddenMediaMessage(R.string.hidden_unhide_all_failed))
            } finally {
                _uiState.update { it.copy(busyAll = false) }
            }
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
        observeJob = viewModelScope.launch {
            try {
                repo.observeHiddenItems().collect { items ->
                    _uiState.update { state ->
                        state.copy(isLoading = false, items = items, error = null)
                    }
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (error: Exception) {
                AppLog.failure("Hidden", "observeHiddenItems", error)
                _uiState.update { state ->
                    state.copy(isLoading = false, error = HiddenMediaError.LOAD_FAILED)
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
