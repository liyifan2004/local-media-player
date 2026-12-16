/*
[INPUT]: 依赖 androidx.compose.material3（SnackbarHostState、SnackbarDuration、SnackbarResult）；依赖 data.RemovedHistoryEntry
[OUTPUT]: 导出 HistoryMessage（Info / Undoable）、HistoryUndoSlot（最近一条可撤销移除快照的纯状态）、historyRemovalMessage 文案函数、UNDO_ACTION_LABEL 与挂起函数 showHistoryMessage
[POS]: ui/history 的 Snackbar 消息展示器与可撤销快照规则。HistoryViewModel 用 HistoryUndoSlot 记录/清空撤销快照并发出 HistoryMessage；HistoryRoute 以单一收集循环调用 showHistoryMessage 展示单次消息，Undoable 带「撤销」操作并在点击时回调撤销。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.history

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import com.liyifan.oneframe.data.RemovedHistoryEntry

/** 历史页一次性提示消息；Undoable 由页面展示带「撤销」操作的长时 Snackbar。 */
sealed interface HistoryMessage {
    val text: String

    data class Info(override val text: String) : HistoryMessage

    data class Undoable(override val text: String) : HistoryMessage
}

/** 最近一次成功移除的播放历史快照；只保留最新一条，撤销成功后清空。 */
data class HistoryUndoSlot(
    val pending: RemovedHistoryEntry? = null,
) {
    /** 记录新的可撤销条目并覆盖旧快照。 */
    fun record(entry: RemovedHistoryEntry): HistoryUndoSlot = HistoryUndoSlot(pending = entry)

    /** 清空可撤销快照。 */
    fun clear(): HistoryUndoSlot = EMPTY

    companion object {
        val EMPTY: HistoryUndoSlot = HistoryUndoSlot()
    }
}

internal fun historyRemovalMessage(title: String): String = "已移除「$title」"

internal const val UNDO_ACTION_LABEL = "撤销"

internal suspend fun showHistoryMessage(
    snackbarHostState: SnackbarHostState,
    message: HistoryMessage,
    onUndo: () -> Unit,
) {
    snackbarHostState.currentSnackbarData?.dismiss()
    when (message) {
        is HistoryMessage.Info -> snackbarHostState.showSnackbar(message.text)
        is HistoryMessage.Undoable -> {
            val result = snackbarHostState.showSnackbar(
                message = message.text,
                actionLabel = UNDO_ACTION_LABEL,
                duration = SnackbarDuration.Long,
            )
            if (result == SnackbarResult.ActionPerformed) onUndo()
        }
    }
}
