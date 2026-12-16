/*
[INPUT]: 依赖 android.content.Context、androidx.annotation.StringRes、androidx.compose.material3（SnackbarHostState、SnackbarDuration、SnackbarResult）、R.string 的 history_* 字符串资源；依赖 data.RemovedHistoryEntry
[OUTPUT]: 导出 HistoryMessage（Info / Undoable / LocalizedInfo / LocalizedUndoable）、HistoryMessage.resolveText、HistoryUndoSlot（最近一条可撤销移除快照的纯状态）、historyRemovalMessage 与 historyRemovalUndoable 消息函数、UNDO_ACTION_LABEL 与挂起函数 showHistoryMessage
[POS]: ui/history 的 Snackbar 消息展示器与可撤销快照规则。HistoryViewModel 用 HistoryUndoSlot 记录/清空撤销快照并发出 HistoryMessage；HistoryRoute 以单一收集循环传入 Context 与当前语言「撤销」文案调用 showHistoryMessage 按资源解析展示单次消息，Undoable/LocalizedUndoable 带撤销操作并在点击时回调撤销。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.history

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import com.liyifan.oneframe.R
import com.liyifan.oneframe.data.RemovedHistoryEntry

/** 历史页一次性提示消息；Undoable/LocalizedUndoable 由页面展示带「撤销」操作的长时 Snackbar。 */
sealed interface HistoryMessage {
    /** 纯文本消息内容；Localized 消息由 resolveText 按当前语言资源解析。 */
    val text: String
        get() = ""

    data class Info(override val text: String) : HistoryMessage

    data class Undoable(override val text: String) : HistoryMessage

    data class LocalizedInfo(
        @StringRes val resId: Int,
        val args: List<Any> = emptyList(),
    ) : HistoryMessage

    data class LocalizedUndoable(
        @StringRes val resId: Int,
        val args: List<Any> = emptyList(),
    ) : HistoryMessage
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

internal fun historyRemovalUndoable(title: String): HistoryMessage.LocalizedUndoable =
    HistoryMessage.LocalizedUndoable(
        R.string.history_message_removed_format,
        listOf(title),
    )

internal const val UNDO_ACTION_LABEL = "撤销"

internal suspend fun showHistoryMessage(
    context: Context,
    snackbarHostState: SnackbarHostState,
    message: HistoryMessage,
    onUndo: () -> Unit,
    actionLabel: String = UNDO_ACTION_LABEL,
) {
    snackbarHostState.currentSnackbarData?.dismiss()
    val text = message.resolveText(context)
    when (message) {
        is HistoryMessage.Info,
        is HistoryMessage.LocalizedInfo -> snackbarHostState.showSnackbar(text)

        is HistoryMessage.Undoable,
        is HistoryMessage.LocalizedUndoable -> {
            val result = snackbarHostState.showSnackbar(
                message = text,
                actionLabel = actionLabel,
                duration = SnackbarDuration.Long,
            )
            if (result == SnackbarResult.ActionPerformed) onUndo()
        }
    }
}

/** 按当前 Context 语言解析消息文案。 */
internal fun HistoryMessage.resolveText(context: Context): String = when (this) {
    is HistoryMessage.Info -> text
    is HistoryMessage.Undoable -> text
    is HistoryMessage.LocalizedInfo -> resolveLocalizedText(context, resId, args)
    is HistoryMessage.LocalizedUndoable -> resolveLocalizedText(context, resId, args)
}

private fun resolveLocalizedText(context: Context, resId: Int, args: List<Any>): String =
    if (args.isEmpty()) {
        context.getString(resId)
    } else {
        context.getString(resId, *args.toTypedArray())
    }
