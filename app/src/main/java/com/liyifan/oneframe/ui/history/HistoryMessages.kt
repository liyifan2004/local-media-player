/*
[INPUT]: 依赖 android.content.Context、androidx.annotation.StringRes、ui.components（AppUiMessage、AppUiUndoAction、AppUndoSnackbarMessage、appUiResource、appUiText、resolveAppSnackbarText）；依赖 R.string 的 history_* 字符串资源；依赖 data.RemovedHistoryEntry
[OUTPUT]: 导出 HistoryMessage（Info / Undoable / LocalizedInfo / LocalizedUndoable，可撤销消息携带 undoMediaId 目标）、HistoryMessage.toUiMessage() 统一消息薄映射、HistoryMessage.resolveText(context) 与 HistoryMessage.toAppUndoSnackbarMessage 的文本纯重载和 Context 重载、HistoryUndoSlot（按媒体 id 保存多条可撤销移除快照的纯状态）、historyRemovalMessage 与 historyRemovalUndoable 消息函数
[POS]: ui/history 的消息模型、可撤销快照规则与共享提示映射层。HistoryViewModel 用 HistoryUndoSlot 按媒体 id 记录/移除/清空撤销快照并发出带目标 id 的 HistoryMessage；HistoryMessage 经 toUiMessage 映射到共享 AppUiMessage，文案经共享 resolveAppSnackbarText 解析；HistoryRoute 以 collectLatest 将消息映射为共享 AppUndoSnackbarMessage 后经 showAppUndoSnackbar 展示，Undoable/LocalizedUndoable 带「撤销」操作并在点击时把目标媒体 id 回传撤销回调。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.history

import android.content.Context
import androidx.annotation.StringRes
import com.liyifan.oneframe.R
import com.liyifan.oneframe.data.RemovedHistoryEntry
import com.liyifan.oneframe.ui.components.AppUiMessage
import com.liyifan.oneframe.ui.components.AppUiUndoAction
import com.liyifan.oneframe.ui.components.AppUndoSnackbarMessage
import com.liyifan.oneframe.ui.components.appUiResource
import com.liyifan.oneframe.ui.components.appUiText
import com.liyifan.oneframe.ui.components.resolveAppSnackbarText

/** 历史页一次性提示消息；Undoable/LocalizedUndoable 由页面展示带「撤销」操作的长时 Snackbar。 */
sealed interface HistoryMessage {
    /** 纯文本消息内容；Localized 消息由 resolveText 按当前语言资源解析。 */
    val text: String
        get() = ""

    /** 可撤销消息对应的目标媒体 id；非可撤销消息为 null。 */
    val undoMediaId: Long?
        get() = null

    data class Info(override val text: String) : HistoryMessage

    data class Undoable(
        override val text: String,
        override val undoMediaId: Long? = null,
    ) : HistoryMessage

    data class LocalizedInfo(
        @StringRes val resId: Int,
        val args: List<Any> = emptyList(),
    ) : HistoryMessage

    data class LocalizedUndoable(
        @StringRes val resId: Int,
        val args: List<Any> = emptyList(),
        override val undoMediaId: Long? = null,
    ) : HistoryMessage
}

/** 历史消息到统一一次性消息模型的薄映射：可撤销消息保留目标媒体 id。 */
internal fun HistoryMessage.toUiMessage(): AppUiMessage = when (this) {
    is HistoryMessage.Info -> appUiText(text)
    is HistoryMessage.Undoable -> appUiText(
        text = text,
        undoAction = AppUiUndoAction(
            kind = "UNDO",
            targets = listOfNotNull(undoMediaId),
        ),
    )
    is HistoryMessage.LocalizedInfo -> appUiResource(
        resId = resId,
        args = args,
    )
    is HistoryMessage.LocalizedUndoable -> appUiResource(
        resId = resId,
        args = args,
        undoAction = AppUiUndoAction(
            kind = "UNDO",
            targets = listOfNotNull(undoMediaId),
        ),
    )
}

/** 按媒体 id 保存的可撤销移除快照集合；pending 为最近记录的一条，撤销成功后移除对应条目。 */
data class HistoryUndoSlot(
    val entries: Map<Long, RemovedHistoryEntry> = emptyMap(),
) {
    /** 记录一条可撤销移除快照；同媒体 id 覆盖旧快照，其余条目保留。 */
    fun record(entry: RemovedHistoryEntry): HistoryUndoSlot {
        val updated = LinkedHashMap(entries)
        updated.remove(entry.mediaId)
        updated[entry.mediaId] = entry
        return HistoryUndoSlot(entries = updated)
    }

    /** 最近一次记录的可撤销条目；没有时返回 null。 */
    val pending: RemovedHistoryEntry?
        get() = entries.values.lastOrNull()

    /** 按媒体 id 取快照；id 为 null 时取最近一条。 */
    fun find(mediaId: Long?): RemovedHistoryEntry? =
        if (mediaId == null) pending else entries[mediaId]

    /** 仅当该媒体仍保存同一快照时移除，避免误删后续新快照。 */
    fun consume(entry: RemovedHistoryEntry): HistoryUndoSlot =
        if (entries[entry.mediaId] == entry) {
            HistoryUndoSlot(entries = entries - entry.mediaId)
        } else {
            this
        }

    /** 清空全部可撤销快照。 */
    fun clear(): HistoryUndoSlot = EMPTY

    companion object {
        val EMPTY: HistoryUndoSlot = HistoryUndoSlot()
    }
}

internal fun historyRemovalMessage(title: String): String = "已移除「$title」"

internal fun historyRemovalUndoable(title: String, mediaId: Long? = null): HistoryMessage.LocalizedUndoable =
    HistoryMessage.LocalizedUndoable(
        R.string.history_message_removed_format,
        listOf(title),
        undoMediaId = mediaId,
    )

internal fun HistoryMessage.toAppUndoSnackbarMessage(
    text: String,
    undoLabel: String,
    onUndo: (Long?) -> Unit,
): AppUndoSnackbarMessage = when (this) {
    is HistoryMessage.Info,
    is HistoryMessage.LocalizedInfo -> AppUndoSnackbarMessage.Info(text = text)

    is HistoryMessage.Undoable,
    is HistoryMessage.LocalizedUndoable -> AppUndoSnackbarMessage.Undoable(
        text = text,
        undoLabel = undoLabel,
        onUndo = { onUndo(undoMediaId) },
    )
}

internal fun HistoryMessage.toAppUndoSnackbarMessage(
    context: Context,
    undoLabel: String,
    onUndo: (Long?) -> Unit,
): AppUndoSnackbarMessage = toAppUndoSnackbarMessage(
    text = resolveText(context),
    undoLabel = undoLabel,
    onUndo = onUndo,
)

/** 按当前 Context 语言解析消息文案：直出文本优先，其余委托共享资源解析。 */
internal fun HistoryMessage.resolveText(context: Context): String {
    val message = toUiMessage()
    val rawText = message.text
    if (rawText != null) return rawText
    return resolveAppSnackbarText(context, message.resId, message.args, message.quantity)
}
