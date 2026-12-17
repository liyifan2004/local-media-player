/*
[INPUT]: 依赖 Compose foundation（布局/键盘选项/键盘动作）、Material3（MaterialTheme/Icon/Text）、图标（Search/Close）、focus、platform、semantics（Role/liveRegion/stateDescription）、pluralStringResource/stringResource 与 R.string/R.plurals 的 folder_* 资源；依赖 ui.components（AppFocusIconButton、AppOutlinedTextField、ChoiceChip、rememberTelevisionOrKeyboardInput、Modifier.releaseFocusOnBack）、ui.theme（AppSpacing/Spacing/AppIconSize/appColors/tabular）
[OUTPUT]: 导出内部 FolderSearchInput（触屏自动聚焦并弹软键盘；TV/键盘输入不自动弹 IME 且 Back/Escape 先释放输入焦点；持久 label「搜索当前文件夹中的媒体」、前置搜索图标、48dp 清除按钮、IME 搜索动作）与 FolderSearchOptionsRow（「包含子文件夹」ChoiceChip 与结果计数）
[POS]: ui/folder 的目录内搜索控件层。FolderScreen 在展开搜索时挂载搜索输入框与搜索选项行；搜索输入框统一走 AppOutlinedTextField；触屏自动聚焦经下一帧重试避免静默失败，「包含子文件夹」开关芯片经 toggleable 提供 Checkbox 角色（不重复 stateDescription），结果计数使用复数资源与 liveRegion。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.folder

import com.liyifan.oneframe.ui.components.AppFocusIconButton
import com.liyifan.oneframe.ui.components.AppOutlinedTextField
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.liyifan.oneframe.ui.theme.AppIcons
import com.liyifan.oneframe.ui.theme.AppIconSize
import com.liyifan.oneframe.R
import com.liyifan.oneframe.ui.components.ChoiceChip
import com.liyifan.oneframe.ui.components.releaseFocusOnBack
import com.liyifan.oneframe.ui.components.rememberTelevisionOrKeyboardInput
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.AppComponentTokens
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
    AppOutlinedTextField(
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
        label = stringResource(R.string.folder_search_input_label),
        placeholder = stringResource(R.string.folder_search_placeholder),
        leadingIcon = AppIcons.Search,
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
        textStyle = MaterialTheme.typography.bodyMedium,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(
            onSearch = {
                focusManager.clearFocus()
                keyboardController?.hide()
            },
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
        val resultCountText = pluralStringResource(
            R.plurals.folder_search_result_count,
            resultCount,
            resultCount,
        )
        RecursiveToggleChip(
            label = stringResource(R.string.folder_search_recursive),
            checked = recursive,
            onCheckedChange = { onToggleRecursive() },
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

@Composable
private fun RecursiveToggleChip(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val shape = MaterialTheme.shapes.small
    Box(
        modifier = Modifier
            .clip(shape)
            .background(if (checked) appColors.accent else appColors.surfaceElevated)
            .then(
                if (checked) {
                    Modifier
                } else {
                    Modifier.border(AppComponentTokens.CardBorderWidth, appColors.controlBorder, shape)
                },
            )
            .toggleable(
                value = checked,
                role = Role.Checkbox,
                onValueChange = onCheckedChange,
            )
            .widthIn(min = AppComponentTokens.ChipMinWidth)
            .heightIn(min = AppComponentTokens.ChipMinHeight)
            .padding(horizontal = Spacing.s16, vertical = Spacing.s8),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (checked) FontWeight.SemiBold else FontWeight.Medium,
            color = if (checked) appColors.onAccent else appColors.textSecondary,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
