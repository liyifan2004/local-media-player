/*
[INPUT]: 依赖 Compose foundation（布局、键盘选项/动作）、Material3（MaterialTheme、OutlinedTextField、OutlinedTextFieldDefaults、Text，输入框持久 label 与 label 配色）、ui.components（AppAlertDialog、AlertDialogInitialFocus、AppTextButton）、runtime（LaunchedEffect、rememberSaveable、状态）、focus（FocusRequester）、semantics（liveRegion）、ui.res.stringResource 与 R.string 的 folder_* 字符串资源；依赖 domain.MediaTitlePolicy、ui.theme（appColors、Spacing）；依赖同包 FolderTitleEditState、FolderTitleError、folderTitleErrorMessage；焦点控件复用 ui.components 的 AppTextButton
[OUTPUT]: 导出 internal 可组合 RenameMediaDialog（编辑媒体库显示标题弹窗）
[POS]: ui/folder 的标题编辑弹窗层。FolderRoute 在 titleEditState.visible 时挂载，预填当前显示标题，实时校验并经 FolderTitleError 映射内联错误；输入框以 error 语义关联错误，校验或服务端失败时聚焦输入框；IME 完成或点按「保存」提交，保存中禁用输入与按钮；弹窗经 AppAlertDialog（NONE 保留输入框焦点）。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.folder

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
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import com.liyifan.oneframe.R
import com.liyifan.oneframe.domain.MediaTitlePolicy
import com.liyifan.oneframe.ui.components.AppMessageSeverity
import com.liyifan.oneframe.ui.components.AppStatusMessage
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors
import com.liyifan.oneframe.ui.theme.controlBorder

@Composable
internal fun RenameMediaDialog(
    state: FolderTitleEditState,
    onConfirm: (String) -> Unit,
    onInputChange: () -> Unit,
    onDismiss: () -> Unit,
) {
    val mediaId = state.mediaId ?: return
    var title by rememberSaveable(mediaId) { mutableStateOf(state.initialTitle) }
    val validation = MediaTitlePolicy.validateTitle(title)
    val error = state.error ?: validation?.let { mediaTitleError ->
        FolderTitleError.from(mediaTitleError)
    }
    val errorMessage = when (error) {
        null -> null
        else -> folderTitleErrorMessage(error)
    }
    val canSubmit = !state.busy && validation == null
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val submit = {
        if (canSubmit) {
            focusManager.clearFocus()
            onConfirm(title)
        } else if (errorMessage != null) {
            runCatching { focusRequester.requestFocus() }
        }
    }

    LaunchedEffect(mediaId) {
        runCatching { focusRequester.requestFocus() }
    }
    LaunchedEffect(state.error) {
        if (state.error != null) {
            runCatching { focusRequester.requestFocus() }
        }
    }
    val dialogTitle = stringResource(R.string.folder_rename_dialog_title)
    val labelText = stringResource(R.string.folder_rename_label)
    val placeholderText = stringResource(R.string.folder_rename_placeholder)
    val hintText = stringResource(R.string.folder_rename_hint)
    val saveStateDescription = stringResource(R.string.folder_rename_save_state_description)
    val saveText = if (state.busy) {
        stringResource(R.string.folder_saving)
    } else {
        stringResource(R.string.folder_save)
    }
    val cancelText = stringResource(R.string.folder_cancel)

    AppAlertDialog(
        onDismissRequest = { if (!state.busy) onDismiss() },
        initialFocus = AlertDialogInitialFocus.NONE,
        shape = MaterialTheme.shapes.extraLarge,
        containerColor = appColors.surfaceElevated,
        titleContentColor = appColors.textPrimary,
        textContentColor = appColors.textSecondary,
        title = {
            Text(
                text = dialogTitle,
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Column {
                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it
                        onInputChange()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                        .semantics {
                            if (errorMessage != null) error(errorMessage)
                        },
                    enabled = !state.busy,
                    singleLine = true,
                    isError = errorMessage != null,
                    label = {
                        Text(
                            text = labelText,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    },
                    placeholder = {
                        Text(
                            text = placeholderText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = appColors.textTertiary,
                        )
                    },
                    shape = MaterialTheme.shapes.small,
                    textStyle = MaterialTheme.typography.bodyMedium,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { submit() }),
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
                    text = hintText,
                    style = MaterialTheme.typography.bodySmall,
                    color = appColors.textTertiary,
                )
            }
        },
        confirmButton = {
            AppTextButton(
                onClick = submit,
                enabled = canSubmit,
                modifier = Modifier
                    .heightIn(min = Spacing.s48)
                    .semantics { stateDescription = saveStateDescription },
            ) {
                Text(
                    text = saveText,
                    color = if (canSubmit) appColors.accent else appColors.textTertiary,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        },
        dismissButton = {
            AppTextButton(
                onClick = onDismiss,
                enabled = !state.busy,
                modifier = Modifier.heightIn(min = Spacing.s48),
            ) {
                Text(cancelText, color = appColors.textSecondary)
            }
        },
    )
}
