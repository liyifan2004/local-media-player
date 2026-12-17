/*
[INPUT]: 依赖 Compose foundation（布局、键盘选项/动作）、Material3（MaterialTheme、OutlinedTextField、OutlinedTextFieldDefaults、Text，输入框持久 label 与 label 配色）、ui.components（AppAlertDialog、AlertDialogInitialFocus、AppTextButton）、runtime（LaunchedEffect、rememberSaveable、状态）、focus（FocusRequester）、semantics（liveRegion）、ui.res.stringResource 与 R.string.home_* 首页字符串资源、domain.FolderAliasPolicy、ui.folder.folderAliasErrorMessage、ui.theme（appColors、Spacing）；依赖同包 FolderSummary 与 HomeMessage（来自 HomeViewModel）；焦点控件复用 ui.components 的 AppTextButton
[OUTPUT]: 导出 internal 可组合 ClearRecentDialog、DeleteFolderDialog、RenameFolderDialog、FolderOrganizeConfirmDialog 与 homeMessageText
[POS]: ui/home 的弹窗层。HomeRoute 在清空最近播放、移除文件夹、重命名文件夹或整理文件夹请求时渲染；移除确认文案说明收藏/标签/隐藏记录一并移除且重新导入可恢复观看记录，确认按钮显示移除数量；重命名弹窗在字段上关联 error 语义，校验或服务端失败时聚焦输入框；整理确认弹窗统一经 AppAlertDialog 并默认聚焦取消；三个原有弹窗经 AppAlertDialog 包装。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.home

import com.liyifan.oneframe.ui.components.AlertDialogInitialFocus
import com.liyifan.oneframe.ui.components.AppAlertDialog
import com.liyifan.oneframe.ui.components.AppTextButton
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import com.liyifan.oneframe.R
import com.liyifan.oneframe.domain.FolderAliasPolicy
import com.liyifan.oneframe.ui.folder.folderAliasErrorMessage
import com.liyifan.oneframe.ui.components.AppMessageSeverity
import com.liyifan.oneframe.ui.components.AppStatusMessage
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors
import com.liyifan.oneframe.ui.theme.controlBorder

/** 按当前语言资源解析首页消息文案。 */
@Composable
internal fun homeMessageText(message: HomeMessage): String = if (message.args.isEmpty()) {
    stringResource(message.resId)
} else {
    stringResource(message.resId, *message.args.toTypedArray())
}

@Composable
internal fun ClearRecentDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AppAlertDialog(
        onDismissRequest = onDismiss,
        initialFocus = AlertDialogInitialFocus.DISMISS,
        shape = MaterialTheme.shapes.extraLarge,
        containerColor = appColors.surfaceElevated,
        titleContentColor = appColors.textPrimary,
        textContentColor = appColors.textSecondary,
        title = {
            Text(
                text = stringResource(R.string.home_clear_recent_dialog_title),
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Text(
                text = stringResource(R.string.home_clear_recent_dialog_message),
                style = MaterialTheme.typography.bodyMedium,
            )
        },
        confirmButton = {
            AppTextButton(onClick = onConfirm) {
                Text(
                    stringResource(R.string.home_clear_confirm),
                    color = appColors.error,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        },
        dismissButton = {
            AppTextButton(onClick = onDismiss) {
                Text(
                    stringResource(R.string.home_cancel),
                    color = appColors.textSecondary,
                )
            }
        },
    )
}

@Composable
internal fun DeleteFolderDialog(
    summary: FolderSummary,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val mediaCount = summary.videoCount + summary.audioCount
    val displayName = FolderAliasPolicy.displayName(
        summary.folder.name,
        summary.folder.sourcePath,
    )
    AppAlertDialog(
        onDismissRequest = onDismiss,
        initialFocus = AlertDialogInitialFocus.DISMISS,
        shape = MaterialTheme.shapes.extraLarge,
        containerColor = appColors.surfaceElevated,
        titleContentColor = appColors.textPrimary,
        textContentColor = appColors.textSecondary,
        title = {
            Text(
                text = stringResource(R.string.home_delete_folder_dialog_title),
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Text(
                text = stringResource(
                    R.string.home_delete_folder_dialog_message,
                    displayName,
                    mediaCount,
                ),
                style = MaterialTheme.typography.bodyMedium,
            )
        },
        confirmButton = {
            AppTextButton(onClick = onConfirm) {
                Text(
                    stringResource(R.string.home_remove_confirm, mediaCount),
                    color = appColors.error,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        },
        dismissButton = {
            AppTextButton(onClick = onDismiss) {
                Text(
                    stringResource(R.string.home_cancel),
                    color = appColors.textSecondary,
                )
            }
        },
    )
}

@Composable
internal fun RenameFolderDialog(
    summary: FolderSummary,
    busy: Boolean,
    onConfirm: (String, (HomeMessage?) -> Unit) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by rememberSaveable(summary.folder.id) { mutableStateOf(summary.folder.name) }
    var resultError by remember(summary.folder.id) { mutableStateOf<HomeMessage?>(null) }
    val validation = FolderAliasPolicy.validateAlias(name)
    val resultErrorText = resultError?.let { homeMessageText(it) }
    val validationError = validation?.let { folderAliasErrorMessage(it) }
    val errorMessage = resultErrorText ?: validationError
    val canSubmit = !busy && validation == null
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val submit = {
        if (canSubmit) {
            resultError = null
            onConfirm(name) { error ->
                if (error == null) {
                    onDismiss()
                } else {
                    resultError = error
                    runCatching { focusRequester.requestFocus() }
                }
            }
        } else if (errorMessage != null) {
            runCatching { focusRequester.requestFocus() }
        }
    }

    LaunchedEffect(summary.folder.id) {
        runCatching { focusRequester.requestFocus() }
    }

    AppAlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        initialFocus = AlertDialogInitialFocus.NONE,
        shape = MaterialTheme.shapes.extraLarge,
        containerColor = appColors.surfaceElevated,
        titleContentColor = appColors.textPrimary,
        textContentColor = appColors.textSecondary,
        title = {
            Text(
                text = stringResource(R.string.home_rename_dialog_title),
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Column {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        resultError = null
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                        .semantics {
                            if (errorMessage != null) error(errorMessage)
                        },
                    enabled = !busy,
                    singleLine = true,
                    isError = errorMessage != null,
                    label = {
                        Text(
                            text = stringResource(R.string.home_rename_label),
                            style = MaterialTheme.typography.bodySmall,
                        )
                    },
                    placeholder = {
                        Text(
                            text = stringResource(R.string.home_rename_placeholder),
                            style = MaterialTheme.typography.bodyMedium,
                            color = appColors.textTertiary,
                        )
                    },
                    shape = MaterialTheme.shapes.small,
                    textStyle = MaterialTheme.typography.bodyMedium,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            if (canSubmit) {
                                submit()
                                focusManager.clearFocus()
                            } else if (errorMessage != null) {
                                runCatching { focusRequester.requestFocus() }
                            }
                        },
                    ),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = appColors.textPrimary,
                        unfocusedTextColor = appColors.textPrimary,
                        errorTextColor = appColors.textPrimary,
                        focusedContainerColor = appColors.surfaceElevated,
                        unfocusedContainerColor = appColors.surfaceElevated,
                        errorContainerColor = appColors.surfaceElevated,
                        focusedBorderColor = appColors.accent,
                        unfocusedBorderColor = appColors.controlBorder,
                        errorBorderColor = appColors.error,
                        cursorColor = appColors.accent,
                        errorCursorColor = appColors.error,
                        focusedLabelColor = appColors.textSecondary,
                        unfocusedLabelColor = appColors.textTertiary,
                        errorLabelColor = appColors.error,
                        focusedPlaceholderColor = appColors.textTertiary,
                        unfocusedPlaceholderColor = appColors.textTertiary,
                    ),
                )
                if (errorMessage != null) {
                    AppStatusMessage(
                        text = errorMessage,
                        severity = AppMessageSeverity.ERROR,
                        modifier = Modifier.padding(top = Spacing.s4),
                    )
                }
                Spacer(Modifier.height(Spacing.s8))
                Text(
                    text = stringResource(R.string.home_rename_helper),
                    style = MaterialTheme.typography.bodySmall,
                    color = appColors.textTertiary,
                )
            }
        },
        confirmButton = {
            AppTextButton(
                onClick = submit,
                enabled = canSubmit,
                modifier = Modifier.heightIn(min = Spacing.s48),
            ) {
                Text(
                    text = stringResource(
                        if (busy) R.string.home_rename_saving else R.string.home_rename_save,
                    ),
                    color = if (canSubmit) appColors.accent else appColors.textTertiary,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        },
        dismissButton = {
            AppTextButton(
                onClick = onDismiss,
                enabled = !busy,
                modifier = Modifier.heightIn(min = Spacing.s48),
            ) {
                Text(
                    stringResource(R.string.home_cancel),
                    color = appColors.textSecondary,
                )
            }
        },
    )
}

@Composable
internal fun FolderOrganizeConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AppAlertDialog(
        onDismissRequest = onDismiss,
        initialFocus = AlertDialogInitialFocus.DISMISS,
        shape = MaterialTheme.shapes.extraLarge,
        containerColor = appColors.surfaceElevated,
        titleContentColor = appColors.textPrimary,
        textContentColor = appColors.textSecondary,
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        },
        text = {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        },
        confirmButton = {
            AppTextButton(
                onClick = onConfirm,
                modifier = Modifier.heightIn(min = Spacing.s48),
            ) {
                Text(
                    text = confirmLabel,
                    color = appColors.accent,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        },
        dismissButton = {
            AppTextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = Spacing.s48),
            ) {
                Text(
                    text = stringResource(R.string.home_cancel),
                    color = appColors.textSecondary,
                )
            }
        },
    )
}
