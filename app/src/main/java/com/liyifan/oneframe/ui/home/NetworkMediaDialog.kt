/*
[INPUT]: 依赖 Compose foundation 布局/键盘选项、Material3（AlertDialog、OutlinedTextField、Text、TextButton）、runtime、focus、semantics、ui.res.stringResource 与 R.string.home_network_* 首页字符串资源；依赖 domain（NetworkMediaPolicy、NetworkUrlError）；依赖 ui.theme（appColors、Spacing）
[OUTPUT]: 导出 internal 可组合 NetworkMediaDialog 与 internal networkUrlErrorMessage
[POS]: ui/home 的网络媒体入口弹窗。输入 HTTPS 媒体直链，实时按 NetworkMediaPolicy 校验并内联展示资源化错误；合法提交后经回调返回去除首尾空白的链接并关闭，无效时禁用播放按钮。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.home

import androidx.annotation.StringRes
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import com.liyifan.oneframe.R
import com.liyifan.oneframe.domain.NetworkMediaPolicy
import com.liyifan.oneframe.domain.NetworkUrlError
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors

@Composable
internal fun networkUrlErrorMessage(error: NetworkUrlError): String =
    stringResource(networkUrlErrorMessageRes(error))

@StringRes
internal fun networkUrlErrorMessageRes(error: NetworkUrlError): Int = when (error) {
    NetworkUrlError.EMPTY -> R.string.home_network_error_empty
    NetworkUrlError.TOO_LONG -> R.string.home_network_error_too_long
    NetworkUrlError.INVALID_FORMAT -> R.string.home_network_error_invalid_format
    NetworkUrlError.INSECURE_SCHEME -> R.string.home_network_error_insecure_scheme
    NetworkUrlError.UNSUPPORTED_SCHEME -> R.string.home_network_error_unsupported_scheme
    NetworkUrlError.MISSING_HOST -> R.string.home_network_error_missing_host
}

@Composable
internal fun NetworkMediaDialog(
    onPlay: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var url by rememberSaveable { mutableStateOf("") }
    val trimmed = url.trim()
    val validation = if (trimmed.isEmpty()) null else NetworkMediaPolicy.validateNetworkUrl(url)
    val errorMessage = validation?.let { networkUrlErrorMessage(it) }
    val canPlay = trimmed.isNotEmpty() && validation == null
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val submit = {
        val checked = NetworkMediaPolicy.validateNetworkUrl(url)
        if (checked == null) {
            onPlay(url.trim())
            onDismiss()
        }
    }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = MaterialTheme.shapes.extraLarge,
        containerColor = appColors.surfaceElevated,
        titleContentColor = appColors.textPrimary,
        textContentColor = appColors.textSecondary,
        title = {
            Text(
                text = stringResource(R.string.home_network_dialog_title),
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Column {
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester),
                    singleLine = true,
                    isError = errorMessage != null,
                    placeholder = {
                        Text(
                            text = stringResource(R.string.home_network_dialog_placeholder),
                            style = MaterialTheme.typography.bodyMedium,
                            color = appColors.textTertiary,
                        )
                    },
                    shape = MaterialTheme.shapes.small,
                    textStyle = MaterialTheme.typography.bodyMedium,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Uri,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            if (canPlay) {
                                submit()
                                focusManager.clearFocus()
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
                    text = stringResource(R.string.home_network_dialog_helper),
                    style = MaterialTheme.typography.bodySmall,
                    color = appColors.textTertiary,
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = submit,
                enabled = canPlay,
                modifier = Modifier.heightIn(min = Spacing.s48),
            ) {
                Text(
                    text = stringResource(R.string.home_play_action),
                    color = if (canPlay) appColors.accent else appColors.textTertiary,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        },
        dismissButton = {
            TextButton(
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
