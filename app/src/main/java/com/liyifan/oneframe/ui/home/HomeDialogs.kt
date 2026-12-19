/*
[INPUT]: 依赖 Compose foundation（布局、verticalScroll、imePadding、键盘选项/动作）、Material3（MaterialTheme、Text）、ui.components（AppAlertDialog、AlertDialogInitialFocus、AppOutlinedTextField、AppTextButton）、runtime（LaunchedEffect、rememberSaveable、状态）、focus（FocusRequester）、platform.LocalFocusManager、semantics（liveRegion/heading）、ui.res.stringResource/pluralStringResource 与 R.string/R.plurals.home_* 首页资源、domain.FolderAliasPolicy、ui.folder.folderAliasErrorMessage、ui.theme（appColors、Spacing）；依赖同包 FolderSummary 与 HomeMessage（来自 HomeViewModel）；焦点控件复用 ui.components 的 AppTextButton
[OUTPUT]: 导出 internal 可组合 ClearRecentDialog、DeleteFolderDialog、RenameFolderDialog、FolderOrganizeConfirmDialog 与 homeMessageText
[POS]: ui/home 的弹窗层。HomeRoute 在清空最近播放、移除文件夹、重命名文件夹或整理文件夹请求时渲染；显示名在根目录空路径与空白路径时使用本地化根名/未命名回退名；移除确认文案说明收藏/标签/隐藏记录一并移除、原文件不删除且移除后可在提示条中撤销或重新导入恢复，媒体数量取 FolderSummary.mediaCount（含隐藏条目）并使用复数资源，数量为 0 时确认按钮回退通用 home_remove_folder_confirm 文案避免出现「移除 0 项」；确认弹窗仅正文保留单一 liveRegion；重命名弹窗使用 AppOutlinedTextField 并经 errorMessage 统一错误槽展示校验与服务端错误，错误态附加 mergeDescendants polite liveRegion 播报，LocalFocusManager 在 AppAlertDialog 内容 lambda 内读取以操作弹窗窗口焦点树，首焦点经 withFrameNanos 等待并以输入框 onFocusChanged 实际焦点状态判定成功、失败重试一次并 moveFocus(Next) 兜底，校验或服务端失败时聚焦输入框，支持一键恢复默认名称，内容可滚动并 imePadding 避让键盘；整理确认弹窗统一经 AppAlertDialog 并默认聚焦取消；禁用态取消/确认文字按 enabled 取 textTertiary；AppTextButton 内文案继承共享 labelLarge 样式不显式覆盖字号字重；四个弹窗标题均带 heading 语义、支持 returnFocusRequester 归还触发控件焦点。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.home

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import com.liyifan.oneframe.R
import com.liyifan.oneframe.domain.FolderAliasPolicy
import com.liyifan.oneframe.domain.MediaFolderTree
import com.liyifan.oneframe.ui.components.AlertDialogInitialFocus
import com.liyifan.oneframe.ui.components.AppAlertDialog
import com.liyifan.oneframe.ui.components.AppOutlinedTextField
import com.liyifan.oneframe.ui.components.AppTextButton
import com.liyifan.oneframe.ui.folder.folderAliasErrorMessage
import com.liyifan.oneframe.ui.theme.AppSize
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors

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
    returnFocusRequester: FocusRequester? = null,
) {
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
                text = stringResource(R.string.home_clear_recent_dialog_title),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.semantics { heading() },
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
    returnFocusRequester: FocusRequester? = null,
) {
    val mediaCount = summary.mediaCount
    val unnamedFolderFallback = stringResource(R.string.settings_stats_unnamed_folder)
    val displayName = if (MediaFolderTree.normalizePath(summary.folder.sourcePath).isEmpty()) {
        stringResource(R.string.home_internal_storage)
    } else {
        FolderAliasPolicy.displayName(
            summary.folder.name,
            summary.folder.sourcePath,
            unnamedFolderFallback,
        )
    }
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
                text = stringResource(R.string.home_delete_folder_dialog_title),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.semantics { heading() },
            )
        },
        text = {
            Text(
                text = pluralStringResource(
                    R.plurals.home_delete_folder_dialog_message,
                    mediaCount,
                    displayName,
                    mediaCount,
                ),
                style = MaterialTheme.typography.bodyMedium,
            )
        },
        confirmButton = {
            AppTextButton(onClick = onConfirm) {
                Text(
                    text = if (mediaCount == 0) {
                        stringResource(R.string.home_remove_folder_confirm)
                    } else {
                        pluralStringResource(
                            R.plurals.home_remove_confirm,
                            mediaCount,
                            mediaCount,
                        )
                    },
                    color = appColors.error,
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
    returnFocusRequester: FocusRequester? = null,
) {
    var name by rememberSaveable(summary.folder.id) { mutableStateOf(summary.folder.name) }
    var resultError by remember(summary.folder.id) { mutableStateOf<HomeMessage?>(null) }
    val validation = FolderAliasPolicy.validateAlias(name)
    val resultErrorText = resultError?.let { homeMessageText(it) }
    val validationError = validation?.let { folderAliasErrorMessage(it) }
    val errorMessage = resultErrorText ?: validationError
    val canSubmit = !busy && validation == null
    val focusRequester = remember { FocusRequester() }
    var inputHasFocus by remember(summary.folder.id) { mutableStateOf(false) }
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

    AppAlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        initialFocus = AlertDialogInitialFocus.NONE,
        returnFocusRequester = returnFocusRequester,
        shape = MaterialTheme.shapes.extraLarge,
        containerColor = appColors.surfaceElevated,
        titleContentColor = appColors.textPrimary,
        textContentColor = appColors.textSecondary,
        title = {
            Text(
                text = stringResource(R.string.home_rename_dialog_title),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.semantics { heading() },
            )
        },
        text = {
            val focusManager = LocalFocusManager.current
            LaunchedEffect(summary.folder.id) {
                withFrameNanos { }
                runCatching { focusRequester.requestFocus() }
                withFrameNanos { }
                var focused = inputHasFocus
                if (!focused) {
                    withFrameNanos { }
                    runCatching { focusRequester.requestFocus() }
                    withFrameNanos { }
                    focused = inputHasFocus
                }
                if (!focused) {
                    runCatching { focusManager.moveFocus(FocusDirection.Next) }
                }
            }
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .imePadding(),
            ) {
                AppOutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        resultError = null
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(
                            if (errorMessage != null) {
                                Modifier.semantics(mergeDescendants = true) {
                                    liveRegion = LiveRegionMode.Polite
                                }
                            } else {
                                Modifier
                            },
                        )
                        .onFocusChanged { inputHasFocus = it.hasFocus }
                        .focusRequester(focusRequester),
                    enabled = !busy,
                    singleLine = true,
                    isError = errorMessage != null,
                    errorMessage = errorMessage,
                    label = stringResource(R.string.home_rename_label),
                    placeholder = stringResource(R.string.home_rename_placeholder),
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
                )
                Spacer(Modifier.height(Spacing.s8))
                Text(
                    text = stringResource(R.string.home_rename_helper),
                    style = MaterialTheme.typography.bodySmall,
                    color = appColors.textTertiary,
                )
                val unnamedFolderFallback = stringResource(R.string.settings_stats_unnamed_folder)
                val defaultFolderName = FolderAliasPolicy.displayName(
                    "",
                    summary.folder.sourcePath,
                    unnamedFolderFallback,
                )
                if (
                    defaultFolderName != unnamedFolderFallback &&
                    FolderAliasPolicy.normalizeAlias(name) != defaultFolderName
                ) {
                    AppTextButton(
                        onClick = {
                            name = defaultFolderName
                            resultError = null
                        },
                        enabled = !busy,
                        modifier = Modifier.heightIn(min = AppSize.TouchTarget),
                    ) {
                        Text(
                            text = stringResource(R.string.home_rename_use_default),
                            color = if (busy) appColors.textTertiary else appColors.accent,
                        )
                    }
                }
            }
        },
        confirmButton = {
            AppTextButton(
                onClick = submit,
                enabled = canSubmit,
                modifier = Modifier.heightIn(min = AppSize.TouchTarget),
            ) {
                Text(
                    text = stringResource(
                        if (busy) R.string.home_rename_saving else R.string.home_rename_save,
                    ),
                    color = if (canSubmit) appColors.accent else appColors.textTertiary,
                )
            }
        },
        dismissButton = {
            AppTextButton(
                onClick = onDismiss,
                enabled = !busy,
                modifier = Modifier.heightIn(min = AppSize.TouchTarget),
            ) {
                Text(
                    stringResource(R.string.home_cancel),
                    color = if (busy) appColors.textTertiary else appColors.textSecondary,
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
    returnFocusRequester: FocusRequester? = null,
) {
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
                text = title,
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.semantics { heading() },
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
                modifier = Modifier.heightIn(min = AppSize.TouchTarget),
            ) {
                Text(
                    text = confirmLabel,
                    color = appColors.accent,
                )
            }
        },
        dismissButton = {
            AppTextButton(
                onClick = onDismiss,
                modifier = Modifier.heightIn(min = AppSize.TouchTarget),
            ) {
                Text(
                    text = stringResource(R.string.home_cancel),
                    color = appColors.textSecondary,
                )
            }
        },
    )
}
