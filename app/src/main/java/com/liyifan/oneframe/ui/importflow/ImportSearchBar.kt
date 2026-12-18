/*
[INPUT]: 依赖 Compose foundation（布局/键盘选项/键盘动作）、Material3（Icon/Text）、图标（Search/Close）、focus、platform（FocusManager/SoftwareKeyboardController）、saveable（rememberSaveable）、ui.res.stringResource 与 R.string 导入搜索资源；依赖 ui.components（AppFocusIconButton、AppOutlinedTextField、rememberTelevisionOrKeyboardInput、Modifier.releaseFocusOnBack、requestFocusBestEffort、moveFocusOrClear）、ui.theme（AppSpacing/AppIconSize/appColors）
[OUTPUT]: 导出内部 ImportSearchInput 与纯规则 shouldAutoFocusImportSearch（仅在 autoFocus 由用户点击展开搜索置位、autoFocusHandled 未处理、搜索词为空且触屏输入时下一帧经 requestFocusBestEffort 聚焦并弹软键盘一次，处理状态经 rememberSaveable 保留，旋转恢复/TV 与键盘输入切换不重触发；支持 enabled 禁用；失败 moveFocusOrClear 兜底；TV/键盘输入不自动弹 IME 且 Back/Escape 先释放输入焦点；持久 label「搜索要导入的文件夹」、前置搜索图标、48dp 清除按钮、IME 搜索动作）
[POS]: ui/importflow 的文件夹搜索输入控件层。ImportScreen 在搜索展开或搜索态激活时挂载，仅用户点击展开搜索时传 autoFocus 并交回 onAutoFocusHandled 清除一次性标记；搜索输入框统一走 AppOutlinedTextField，清除按钮内容描述为「清除搜索词」并与启用态同步着色，与空态「清除搜索」按钮区分；自动聚焦、清除与 TV/键盘提交回焦统一经 requestFocusBestEffort + moveFocusOrClear；IME 搜索提交仅触屏清焦点，TV/键盘保持输入框焦点。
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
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
import com.liyifan.oneframe.ui.components.AppOutlinedTextField
import com.liyifan.oneframe.ui.components.moveFocusOrClear
import com.liyifan.oneframe.ui.components.releaseFocusOnBack
import com.liyifan.oneframe.ui.components.rememberTelevisionOrKeyboardInput
import com.liyifan.oneframe.ui.components.requestFocusBestEffort
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors
import kotlinx.coroutines.launch

/** 仅用户点击展开搜索、一次性标记未处理、搜索词为空且为触屏输入时自动聚焦并弹出软键盘。 */
internal fun shouldAutoFocusImportSearch(
    autoFocus: Boolean,
    autoFocusHandled: Boolean,
    query: String,
    televisionOrKeyboardInput: Boolean,
): Boolean = autoFocus && !autoFocusHandled && query.isEmpty() && !televisionOrKeyboardInput

@Composable
internal fun ImportSearchInput(
    query: String,
    onQueryChange: (String) -> Unit,
    onClearQuery: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    autoFocus: Boolean = false,
    onAutoFocusHandled: () -> Unit = {},
    onSubmitSearch: () -> Unit = {},
) {
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val televisionOrKeyboardInput = rememberTelevisionOrKeyboardInput()
    val focusScope = rememberCoroutineScope()
    val requestInputFocus: () -> Unit = {
        focusScope.launch {
            if (!focusRequester.requestFocusBestEffort()) {
                focusManager.moveFocusOrClear()
            }
        }
    }
    var autoFocusHandled by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(televisionOrKeyboardInput, autoFocus) {
        if (!autoFocus || autoFocusHandled) return@LaunchedEffect
        val shouldFocus = shouldAutoFocusImportSearch(
            autoFocus = autoFocus,
            autoFocusHandled = autoFocusHandled,
            query = query,
            televisionOrKeyboardInput = televisionOrKeyboardInput,
        )
        autoFocusHandled = true
        onAutoFocusHandled()
        if (shouldFocus) {
            withFrameNanos { }
            val focused = focusRequester.requestFocusBestEffort()
            if (!focused) focusManager.moveFocusOrClear()
            if (focused) keyboardController?.show()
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
        label = stringResource(R.string.import_search_input_label),
        placeholder = stringResource(R.string.import_search_folders),
        leadingIcon = AppIcons.Search,
        trailingIcon = {
            if (query.isNotEmpty()) {
                AppFocusIconButton(
                    onClick = {
                        onClearQuery()
                        requestInputFocus()
                        if (!televisionOrKeyboardInput) keyboardController?.show()
                    },
                    enabled = enabled,
                ) {
                    Icon(
                        imageVector = AppIcons.Close,
                        contentDescription = stringResource(R.string.import_clear_search_text),
                        tint = if (enabled) appColors.textSecondary else appColors.textTertiary,
                        modifier = Modifier.size(AppIconSize.s20),
                    )
                }
            }
        },
        enabled = enabled,
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyMedium,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(
            onSearch = {
                onSubmitSearch()
                keyboardController?.hide()
                if (!televisionOrKeyboardInput) {
                    focusManager.clearFocus()
                } else {
                    requestInputFocus()
                }
            },
        ),
    )
}
