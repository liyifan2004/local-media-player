/*
[INPUT]: 依赖 android.content.Context、ui.components（AppUndoSnackbarMessage、appSnackbarMessage、resolveAppSnackbarText）；依赖同包 FolderMessage（Info / Undoable / LocalizedInfo / LocalizedUndoable）
[OUTPUT]: 导出 internal FolderMessage.isUndoable、FolderMessage.resolveText(context) 与 FolderMessage.toAppUndoSnackbarMessage 的文本纯重载和 Context 重载
[POS]: ui/folder 的消息模型到共享可撤销提示的映射层。FolderRoute 经 collectLatest 调用共享 showAppUndoSnackbar 展示 FolderMessage：普通消息映射 Info，可撤销消息映射带「撤销」回调的 Undoable；Localized 消息经共享 resolveAppSnackbarText 按当前语言资源渲染，携带 quantity 时按复数资源解析。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.folder

import android.content.Context
import com.liyifan.oneframe.ui.components.AppUndoSnackbarMessage
import com.liyifan.oneframe.ui.components.appSnackbarMessage
import com.liyifan.oneframe.ui.components.resolveAppSnackbarText

internal val FolderMessage.isUndoable: Boolean
    get() = this is FolderMessage.Undoable || this is FolderMessage.LocalizedUndoable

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

internal fun FolderMessage.resolveText(context: Context): String = when (this) {
    is FolderMessage.Info -> text
    is FolderMessage.Undoable -> text
    is FolderMessage.LocalizedInfo -> resolveAppSnackbarText(context, resId, args, quantity)
    is FolderMessage.LocalizedUndoable -> resolveAppSnackbarText(context, resId, args, quantity)
}
