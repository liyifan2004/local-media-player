/*
[INPUT]: 依赖 android.content.Context、androidx.compose.material3（SnackbarHostState、SnackbarDuration、SnackbarResult）；依赖同包 FolderMessage（Info / Undoable / LocalizedInfo / LocalizedUndoable）
[OUTPUT]: 导出内部常量 UNDO_ACTION_LABEL（非 Composable 默认中文回退）、挂起函数 showFolderMessage（传入 Context 解析资源化消息文案与 actionLabel）与 FolderMessage.resolveText
[POS]: ui/folder 的 Snackbar 消息展示器。FolderRoute 以 collectLatest 调用它显示 FolderMessage，新消息取消尚未结束的上一条展示以降低提示延迟：普通消息显示短时消息，可撤销消息显示带「撤销」操作的长时消息并在操作触发时回调撤销；Localized 消息按当前语言资源渲染，携带 quantity 时按复数资源解析。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.folder

import android.content.Context
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult

internal const val UNDO_ACTION_LABEL = "撤销"

internal suspend fun showFolderMessage(
    context: Context,
    snackbarHostState: SnackbarHostState,
    message: FolderMessage,
    onUndo: () -> Unit,
    actionLabel: String = UNDO_ACTION_LABEL,
) {
    snackbarHostState.currentSnackbarData?.dismiss()
    val text = message.resolveText(context)
    val undoable = message is FolderMessage.Undoable ||
        message is FolderMessage.LocalizedUndoable
    if (!undoable) {
        snackbarHostState.showSnackbar(text)
    } else {
        val result = snackbarHostState.showSnackbar(
            message = text,
            actionLabel = actionLabel,
            duration = SnackbarDuration.Long,
        )
        if (result == SnackbarResult.ActionPerformed) onUndo()
    }
}

internal fun FolderMessage.resolveText(context: Context): String = when (this) {
    is FolderMessage.Info -> text
    is FolderMessage.Undoable -> text
    is FolderMessage.LocalizedInfo -> resolveLocalizedText(context, resId, args, quantity)
    is FolderMessage.LocalizedUndoable -> resolveLocalizedText(context, resId, args, quantity)
}

private fun resolveLocalizedText(
    context: Context,
    resId: Int,
    args: List<Any>,
    quantity: Int?,
): String = when {
    quantity != null -> context.resources.getQuantityString(
        resId,
        quantity,
        *args.toTypedArray(),
    )
    args.isEmpty() -> context.getString(resId)
    else -> context.getString(resId, *args.toTypedArray())
}
