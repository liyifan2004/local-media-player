/*
[INPUT]: 依赖 androidx.lifecycle.ViewModel、ViewModelProvider、viewModelScope、viewmodel.initializer、viewModelFactory、kotlinx.coroutines.flow（MutableStateFlow、StateFlow、SharingStarted、stateIn）；依赖 data.MediaRepository、TagWriteResult；依赖 domain（TagSummary、TagPolicy、TagNameError）
[OUTPUT]: 导出 TagsViewModel（观察标签摘要、创建/重命名/删除标签、busy 防重复提交状态与 Snackbar 消息流）与 factory
[POS]: ui/tags 的状态持有者。只通过 MediaRepository 读写标签，不直接接触 DAO；创建与重命名先经 TagPolicy 同步校验并返回可读错误，重名与缺失映射为内联提示；写库异常转为可读消息，删除与重命名异常写入单次消息流供页面 Snackbar 显示。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.tags

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.liyifan.oneframe.data.MediaRepository
import com.liyifan.oneframe.data.TagWriteResult
import com.liyifan.oneframe.domain.TagNameError
import com.liyifan.oneframe.domain.TagPolicy
import com.liyifan.oneframe.domain.TagSummary
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class TagsViewModel(
    private val repository: MediaRepository,
) : ViewModel() {
    private val _busy = MutableStateFlow(false)
    private val _message = MutableStateFlow<String?>(null)

    val tags: StateFlow<List<TagSummary>> = repository.observeTagSummaries()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = emptyList(),
        )

    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    /** 单次操作结果消息，由页面以 Snackbar 展示后调用 consumeMessage 清空。 */
    val message: StateFlow<String?> = _message.asStateFlow()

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
                tagWriteErrorMessage(repository.createTag(rawName))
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
                tagWriteErrorMessage(repository.renameTag(tagId, rawName))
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
                val deleted = repository.deleteTag(tagId)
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
