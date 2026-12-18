/*
[INPUT]: 依赖 android.content.Context、ui.components（AppUiMessage、AppUndoSnackbarMessage、appSnackbarMessage、resolveAppSnackbarText）；依赖同包 FolderMessage（含 toUiMessage 薄映射）
[OUTPUT]: 导出 internal FolderMessage.isUndoable、FolderMessage.resolveText(context) 与 FolderMessage.toAppUndoSnackbarMessage 的文本纯重载和 Context 重载
[POS]: ui/folder 的消息模型到共享可撤销提示的映射层。FolderMessage 先经 toUiMessage 映射为共享 AppUiMessage（isUndoable 取统一 undoable 标记），文本解析委托共享 resolveAppSnackbarText 按当前语言资源渲染并支持复数 quantity；FolderRoute 经 collectLatest 调用共享 showAppUndoSnackbar 展示 FolderMessage：普通消息映射 Info，可撤销消息映射带「撤销」回调的 Undoable。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.folder

import android.content.Context
import com.liyifan.oneframe.ui.components.AppUndoSnackbarMessage
import com.liyifan.oneframe.ui.components.appSnackbarMessage
import com.liyifan.oneframe.ui.components.resolveAppSnackbarText

internal val FolderMessage.isUndoable: Boolean
    get() = toUiMessage().undoable

internal fun FolderMessage.toAppUndoSnackbarMessage(
    text: String,
    undoLabel: String,
    onUndo: () -> Unit,
): AppUndoSnackbarMessage {
    val undoable = this.isUndoable
    return appSnackbarMessage(
        text = text,
        undoLabel = if (undoable) undoLabel else null,
        onUndo = if (undoable) onUndo else null,
    )
}

internal fun FolderMessage.toAppUndoSnackbarMessage(
    context: Context,
    undoLabel: String,
    onUndo: () -> Unit,
): AppUndoSnackbarMessage = toAppUndoSnackbarMessage(
    text = resolveText(context),
    undoLabel = undoLabel,
    onUndo = onUndo,
)

internal fun FolderMessage.resolveText(context: Context): String {
    val message = toUiMessage()
    val rawText = message.text
    if (rawText != null) return rawText
    return resolveAppSnackbarText(context, message.resId, message.args, message.quantity)
}
