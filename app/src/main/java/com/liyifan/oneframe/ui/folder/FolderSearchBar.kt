/*
[INPUT]: 依赖 Compose foundation（布局/键盘选项/键盘动作）、Material3（OutlinedTextField/Icon/Text）、图标（Search/Close）、focus、platform、semantics（Role/liveRegion/stateDescription）、pluralStringResource/stringResource 与 R.string/R.plurals 的 folder_* 资源；依赖 ui.components（AppFocusIconButton、ChoiceChip、rememberTelevisionOrKeyboardInput、Modifier.releaseFocusOnBack）、ui.theme（AppSpacing/Spacing/appColors/tabular）
[OUTPUT]: 导出内部 FolderSearchInput（触屏自动聚焦并弹软键盘；TV/键盘输入不自动弹 IME 且 Back/Escape 先释放输入焦点；持久 label「搜索当前文件夹中的媒体」、前置搜索图标、48dp 清除按钮、IME 搜索动作）与 FolderSearchOptionsRow（「包含子文件夹」ChoiceChip 与结果计数）
[POS]: ui/folder 的目录内搜索控件层。FolderScreen 在展开搜索时挂载搜索输入框与搜索选项行；触屏自动聚焦经下一帧重试避免静默失败，「包含子文件夹」开关芯片使用 Checkbox 角色与 stateDescription，结果计数使用复数资源与 liveRegion。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.folder

import com.liyifan.oneframe.ui.components.AppFocusIconButton
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.liyifan.oneframe.ui.theme.AppIcons
import com.liyifan.oneframe.ui.theme.AppIconSize
import com.liyifan.oneframe.R
import com.liyifan.oneframe.ui.components.ChoiceChip
import com.liyifan.oneframe.ui.components.releaseFocusOnBack
import com.liyifan.oneframe.ui.components.rememberTelevisionOrKeyboardInput
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors
import com.liyifan.oneframe.ui.theme.controlBorder
import com.liyifan.oneframe.ui.theme.tabular

@Composable
internal fun FolderSearchInput(
    query: String,
    onQueryChange: (String) -> Unit,
    onClearQuery: () -> Unit,
    modifier: Modifier = Modifier,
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
                text = stringResource(R.string.folder_search_input_label),
                style = MaterialTheme.typography.bodySmall,
            )
        },
        placeholder = {
            Text(
                text = stringResource(R.string.folder_search_placeholder),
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
                ) {
                    Icon(
                        imageVector = AppIcons.Close,
                        contentDescription = stringResource(R.string.folder_search_clear),
                        tint = appColors.textSecondary,
                        modifier = Modifier.size(AppIconSize.s20),
                    )
                }
            }
        },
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

@Composable
internal fun FolderSearchOptionsRow(
    recursive: Boolean,
    resultCount: Int,
    onToggleRecursive: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(
                start = AppSpacing.screenHorizontal,
                end = AppSpacing.screenHorizontal,
                bottom = Spacing.s8,
            ),
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.controlGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val recursiveStateDescription = if (recursive) {
            stringResource(R.string.folder_search_recursive_on)
        } else {
            stringResource(R.string.folder_search_recursive_off)
        }
        val resultCountText = pluralStringResource(
            R.plurals.folder_search_result_count,
            resultCount,
            resultCount,
        )
        ChoiceChip(
            text = stringResource(R.string.folder_search_recursive),
            selected = recursive,
            onClick = onToggleRecursive,
            role = Role.Checkbox,
            modifier = Modifier.semantics {
                stateDescription = recursiveStateDescription
            },
        )
        Text(
            text = resultCountText,
            style = MaterialTheme.typography.bodySmall.tabular(),
            color = appColors.textTertiary,
            textAlign = TextAlign.End,
            maxLines = 1,
            modifier = Modifier
                .weight(1f)
                .semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
}
