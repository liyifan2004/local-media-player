/*
[INPUT]: 依赖 Compose foundation（布局、键盘选项/动作）、Material3（AlertDialog、MaterialTheme、OutlinedTextField、OutlinedTextFieldDefaults、Text、TextButton）、runtime（LaunchedEffect、rememberSaveable、状态）、focus（FocusRequester）、semantics（liveRegion）；依赖 domain.MediaTitlePolicy、ui.theme（appColors、Spacing）；依赖同包 FolderTitleEditState
[OUTPUT]: 导出 internal 可组合 RenameMediaDialog（编辑媒体库显示标题弹窗）
[POS]: ui/folder 的标题编辑弹窗层。FolderRoute 在 titleEditState.visible 时挂载，预填当前显示标题，实时校验并展示内联错误，IME 完成或点按「保存」提交；保存中禁用输入与按钮防重复提交，失败保留弹窗显示服务端错误。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.folder

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import com.liyifan.oneframe.domain.MediaTitlePolicy
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors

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
    val errorMessage = state.errorMessage ?: validation?.let(MediaTitlePolicy::titleErrorMessage)
    val canSubmit = !state.busy && validation == null
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val submit = {
        if (canSubmit) {
            focusManager.clearFocus()
            onConfirm(title)
        }
    }

    LaunchedEffect(mediaId) {
        focusRequester.requestFocus()
    }

    AlertDialog(
        onDismissRequest = { if (!state.busy) onDismiss() },
        shape = MaterialTheme.shapes.extraLarge,
        containerColor = appColors.surfaceElevated,
        titleContentColor = appColors.textPrimary,
        textContentColor = appColors.textSecondary,
        title = {
            Text(
                text = "编辑显示标题",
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
                        .focusRequester(focusRequester),
                    enabled = !state.busy,
                    singleLine = true,
                    isError = errorMessage != null,
                    placeholder = {
                        Text(
                            text = "媒体标题",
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
                        unfocusedBorderColor = appColors.borderSubtle,
                        errorBorderColor = appColors.error,
                        cursorColor = appColors.accent,
                        errorCursorColor = appColors.error,
                        focusedPlaceholderColor = appColors.textTertiary,
                        unfocusedPlaceholderColor = appColors.textTertiary,
                    ),
                )
                if (errorMessage != null) {
                    Spacer(Modifier.height(Spacing.s4))
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = appColors.error,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    )
                }
                Spacer(Modifier.height(Spacing.s8))
                Text(
                    text = "只修改媒体库中的显示标题，不会更改原文件名、路径或文件内容。",
                    style = MaterialTheme.typography.bodySmall,
                    color = appColors.textTertiary,
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = submit,
                enabled = canSubmit,
                modifier = Modifier
                    .heightIn(min = Spacing.s48)
                    .semantics { stateDescription = "保存媒体库显示标题" },
            ) {
                Text(
                    text = if (state.busy) "保存中…" else "保存",
                    color = if (canSubmit) appColors.accent else appColors.textTertiary,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !state.busy,
                modifier = Modifier.heightIn(min = Spacing.s48),
            ) {
                Text("取消", color = appColors.textSecondary)
            }
        },
    )
}
