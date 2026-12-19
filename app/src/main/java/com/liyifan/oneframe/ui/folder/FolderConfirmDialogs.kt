/*
[INPUT]: 依赖 Compose Material3（Text）、ui.components（AppAlertDialog、AlertDialogInitialFocus、AppTextButton）、semantics（heading/liveRegion/stateDescription）、pluralStringResource/stringResource、ui.theme（Spacing、appColors）与 R.string/R.plurals 的 folder_* 资源
[OUTPUT]: 导出 internal 可组合 RemoveSelectedMediaDialog、MarkUnwatchedConfirmDialog 与 MarkWatchedConfirmDialog
[POS]: ui/folder 的批量操作确认弹窗集合。所有弹窗经 AppAlertDialog 并显式设置 containerColor，默认聚焦取消，正文保留单一 polite liveRegion，数量与状态描述使用复数资源；移除弹窗支持单条媒体标题文案并保留破坏性 error 确认色，标记已播完与未播放同构且确认按钮使用非危险 accent 色；关闭后经 returnFocusRequester 归还触发焦点。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.folder

import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import com.liyifan.oneframe.R
import com.liyifan.oneframe.ui.components.AlertDialogInitialFocus
import com.liyifan.oneframe.ui.components.AppAlertDialog
import com.liyifan.oneframe.ui.components.AppTextButton
import com.liyifan.oneframe.ui.theme.AppSize
import com.liyifan.oneframe.ui.theme.appColors

@Composable
internal fun RemoveSelectedMediaDialog(
    selectedCount: Int,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    returnFocusRequester: FocusRequester? = null,
    mediaTitle: String? = null,
) {
    val dialogTitle = if (mediaTitle != null) {
        stringResource(R.string.folder_remove_single_dialog_title, mediaTitle)
    } else {
        stringResource(R.string.folder_remove_dialog_title)
    }
    val dialogMessage = if (mediaTitle != null) {
        stringResource(R.string.folder_remove_single_dialog_message, mediaTitle)
    } else {
        pluralStringResource(
            R.plurals.folder_remove_dialog_message,
            selectedCount,
            selectedCount,
        )
    }
    val confirmStateDescription = if (mediaTitle != null) {
        stringResource(R.string.folder_remove_single_dialog_confirm_state_description, mediaTitle)
    } else {
        pluralStringResource(
            R.plurals.folder_remove_dialog_confirm_state_description,
            selectedCount,
            selectedCount,
        )
    }
    val confirmText = stringResource(R.string.folder_remove_confirm)
    val cancelText = stringResource(R.string.folder_cancel)
    AppAlertDialog(
        onDismissRequest = onDismiss,
        initialFocus = AlertDialogInitialFocus.DISMISS,
        returnFocusRequester = returnFocusRequester,
        shape = MaterialTheme.shapes.extraLarge,
        containerColor = appColors.surfaceElevated,
        titleContentColor = appColors.textPrimary,
        textContentColor = appColors.textSecondary,
        title = {
            Text(
                text = dialogTitle,
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.semantics { heading() },
            )
        },
        text = {
            Text(
                text = dialogMessage,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        },
        confirmButton = {
            AppTextButton(
                onClick = onConfirm,
                modifier = Modifier.semantics {
                    stateDescription = confirmStateDescription
                },
            ) {
                Text(confirmText, color = appColors.error)
            }
        },
        dismissButton = {
            AppTextButton(onClick = onDismiss) {
                Text(cancelText, color = appColors.textSecondary)
            }
        },
    )
}

@Composable
internal fun MarkUnwatchedConfirmDialog(
    selectedCount: Int,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    returnFocusRequester: FocusRequester? = null,
) {
    val dialogTitle = stringResource(R.string.folder_mark_unwatched_dialog_title)
    val dialogMessage = pluralStringResource(
        R.plurals.folder_mark_unwatched_dialog_message,
        selectedCount,
        selectedCount,
    )
    val confirmStateDescription = pluralStringResource(
        R.plurals.folder_mark_unwatched_dialog_confirm_state_description,
        selectedCount,
        selectedCount,
    )
    val confirmText = stringResource(R.string.folder_mark_unwatched_confirm)
    val cancelText = stringResource(R.string.folder_cancel)
    AppAlertDialog(
        onDismissRequest = onDismiss,
        initialFocus = AlertDialogInitialFocus.DISMISS,
        returnFocusRequester = returnFocusRequester,
        shape = MaterialTheme.shapes.extraLarge,
        containerColor = appColors.surfaceElevated,
        titleContentColor = appColors.textPrimary,
        textContentColor = appColors.textSecondary,
        title = {
            Text(
                text = dialogTitle,
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.semantics { heading() },
            )
        },
        text = {
            Text(
                text = dialogMessage,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        },
        confirmButton = {
            AppTextButton(
                onClick = onConfirm,
                modifier = Modifier
                    .heightIn(min = AppSize.TouchTarget)
                    .semantics {
                        stateDescription = confirmStateDescription
                    },
            ) {
                Text(confirmText, color = appColors.accent)
            }
        },
        dismissButton = {
            AppTextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = AppSize.TouchTarget),
            ) {
                Text(cancelText, color = appColors.textSecondary)
            }
        },
    )
}

@Composable
internal fun MarkWatchedConfirmDialog(
    selectedCount: Int,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    returnFocusRequester: FocusRequester? = null,
) {
    val dialogTitle = stringResource(R.string.folder_mark_watched_dialog_title)
    val dialogMessage = pluralStringResource(
        R.plurals.folder_mark_watched_dialog_message,
        selectedCount,
        selectedCount,
    )
    val confirmStateDescription = pluralStringResource(
        R.plurals.folder_mark_watched_dialog_confirm_state_description,
        selectedCount,
        selectedCount,
    )
    val confirmText = stringResource(R.string.folder_mark_watched_confirm)
    val cancelText = stringResource(R.string.folder_cancel)
    AppAlertDialog(
        onDismissRequest = onDismiss,
        initialFocus = AlertDialogInitialFocus.DISMISS,
        returnFocusRequester = returnFocusRequester,
        shape = MaterialTheme.shapes.extraLarge,
        containerColor = appColors.surfaceElevated,
        titleContentColor = appColors.textPrimary,
        textContentColor = appColors.textSecondary,
        title = {
            Text(
                text = dialogTitle,
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.semantics { heading() },
            )
        },
        text = {
            Text(
                text = dialogMessage,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        },
        confirmButton = {
            AppTextButton(
                onClick = onConfirm,
                modifier = Modifier
                    .heightIn(min = AppSize.TouchTarget)
                    .semantics {
                        stateDescription = confirmStateDescription
                    },
            ) {
                Text(confirmText, color = appColors.accent)
            }
        },
        dismissButton = {
            AppTextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = AppSize.TouchTarget),
            ) {
                Text(cancelText, color = appColors.textSecondary)
            }
        },
    )
}
