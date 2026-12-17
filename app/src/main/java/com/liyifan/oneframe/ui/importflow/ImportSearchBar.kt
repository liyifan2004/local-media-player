/*
[INPUT]: 依赖 Compose foundation（布局/键盘选项/键盘动作）、Material3（OutlinedTextField/IconButton/Icon/Text）、图标（Search/Close）、focus、platform（FocusManager/SoftwareKeyboardController）、ui.res.stringResource 与 R.string 导入搜索资源；依赖 ui.components（rememberTelevisionOrKeyboardInput、Modifier.releaseFocusOnBack）、ui.theme（AppSpacing/Search 样式色板 appColors）
[OUTPUT]: 导出内部 ImportSearchInput（支持 enabled 禁用；触屏自动聚焦并弹软键盘；TV/键盘输入不自动弹 IME 且 Back/Escape 先释放输入焦点；持久 label「搜索要导入的文件夹」、前置搜索图标、48dp 清除按钮、IME 搜索动作）
[POS]: ui/importflow 的文件夹搜索输入控件层。ImportScreen 在搜索展开时挂载，传递查询值、启用态与回调；清除按钮内容描述为「清除搜索词」，与空态「清除搜索」按钮区分。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.importflow

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.liyifan.oneframe.ui.theme.AppIcons
import com.liyifan.oneframe.ui.theme.AppIconSize
import com.liyifan.oneframe.R
import com.liyifan.oneframe.ui.components.AppFocusIconButton
import com.liyifan.oneframe.ui.components.releaseFocusOnBack
import com.liyifan.oneframe.ui.components.rememberTelevisionOrKeyboardInput
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors
import com.liyifan.oneframe.ui.theme.controlBorder

@Composable
internal fun ImportSearchInput(
    query: String,
    onQueryChange: (String) -> Unit,
    onClearQuery: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val televisionOrKeyboardInput = rememberTelevisionOrKeyboardInput()
    LaunchedEffect(televisionOrKeyboardInput) {
        if (!televisionOrKeyboardInput) {
            withFrameNanos { }
            if (runCatching { focusRequester.requestFocus() }.isFailure) {
                withFrameNanos { }
                runCatching { focusRequester.requestFocus() }
            }
            keyboardController?.show()
        }
    }
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = modifier
            .fillMaxWidth()
            .padding(
                start = AppSpacing.screenHorizontal,
                end = AppSpacing.screenHorizontal,
                top = Spacing.s4,
                bottom = Spacing.s8,
            )
            .releaseFocusOnBack(
                enabled = televisionOrKeyboardInput,
                focusManager = focusManager,
                keyboardController = keyboardController,
            )
            .focusRequester(focusRequester),
        label = {
            Text(
                text = stringResource(R.string.import_search_input_label),
                style = MaterialTheme.typography.bodySmall,
            )
        },
        placeholder = {
            Text(
                text = stringResource(R.string.import_search_folders),
                style = MaterialTheme.typography.bodyMedium,
                color = appColors.textTertiary,
            )
        },
        leadingIcon = {
            Icon(
                imageVector = AppIcons.Search,
                contentDescription = null,
                tint = appColors.textTertiary,
                modifier = Modifier.size(AppIconSize.s20),
            )
        },
        trailingIcon = {
            if (query.isNotEmpty()) {
                AppFocusIconButton(
                    onClick = {
                        onClearQuery()
                        runCatching { focusRequester.requestFocus() }
                        if (!televisionOrKeyboardInput) keyboardController?.show()
                    },
                    enabled = enabled,
                ) {
                    Icon(
                        imageVector = AppIcons.Close,
                        contentDescription = stringResource(R.string.import_clear_search_text),
                        tint = appColors.textSecondary,
                        modifier = Modifier.size(AppIconSize.s20),
                    )
                }
            }
        },
        enabled = enabled,
        singleLine = true,
        shape = MaterialTheme.shapes.small,
        textStyle = MaterialTheme.typography.bodyMedium,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(
            onSearch = {
                focusManager.clearFocus()
                keyboardController?.hide()
            },
        ),
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = appColors.textPrimary,
            unfocusedTextColor = appColors.textPrimary,
            focusedContainerColor = appColors.surfaceElevated,
            unfocusedContainerColor = appColors.surfaceElevated,
            focusedBorderColor = appColors.accent,
            unfocusedBorderColor = appColors.controlBorder,
            cursorColor = appColors.accent,
            focusedLabelColor = appColors.textSecondary,
            unfocusedLabelColor = appColors.textTertiary,
            focusedPlaceholderColor = appColors.textTertiary,
            unfocusedPlaceholderColor = appColors.textTertiary,
            focusedLeadingIconColor = appColors.textTertiary,
            unfocusedLeadingIconColor = appColors.textTertiary,
            focusedTrailingIconColor = appColors.textSecondary,
            unfocusedTrailingIconColor = appColors.textSecondary,
        ),
    )
}
