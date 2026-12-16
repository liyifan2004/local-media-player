/*
[INPUT]: 依赖 androidx.compose.material3（SnackbarHostState、SnackbarDuration、SnackbarResult）；依赖同包 FolderMessage
[OUTPUT]: 导出内部常量 UNDO_ACTION_LABEL（非 Composable 默认中文回退）与挂起函数 showFolderMessage（可传入资源化 actionLabel）
[POS]: ui/folder 的 Snackbar 消息展示器。FolderRoute 以单一收集循环调用它显示 FolderMessage：Info 显示短时消息，Undoable 显示带「撤销」操作的长时消息并在操作触发时回调撤销。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.folder

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult

internal const val UNDO_ACTION_LABEL = "撤销"

internal suspend fun showFolderMessage(
    snackbarHostState: SnackbarHostState,
    message: FolderMessage,
    onUndo: () -> Unit,
    actionLabel: String = UNDO_ACTION_LABEL,
) {
    snackbarHostState.currentSnackbarData?.dismiss()
    when (message) {
        is FolderMessage.Info -> snackbarHostState.showSnackbar(message.text)
        is FolderMessage.Undoable -> {
            val result = snackbarHostState.showSnackbar(
                message = message.text,
                actionLabel = actionLabel,
                duration = SnackbarDuration.Long,
            )
            if (result == SnackbarResult.ActionPerformed) onUndo()
        }
    }
}
