/*
[INPUT]: 依赖 Compose foundation（布局/键盘选项/键盘动作）、Material3（MaterialTheme/Icon/Text）、图标（Search/Close）、focus、platform（LocalDensity/LocalFocusManager）、saveable（rememberSaveable）、semantics（Role/liveRegion/stateDescription）、TextOverflow、pluralStringResource/stringResource 与 R.string/R.plurals 的 folder_* 资源；依赖 ui.components（AppFocusIconButton、AppOutlinedTextField、ChoiceChip、rememberTelevisionOrKeyboardInput、Modifier.releaseFocusOnBack、requestFocusBestEffort、moveFocusOrClear）与共享 FilterToggleChip、domain.ScreenLayoutPolicy、ui.theme（AppSpacing/Spacing/AppIconSize/appColors/tabular）
[OUTPUT]: 导出内部 FolderSearchInput（仅在 autoFocus 由用户点击搜索图标展开且未处理、搜索词为空、触屏输入时下一帧经 requestFocusBestEffort 聚焦并弹软键盘，失败 moveFocusOrClear 兜底，处理状态经 rememberSaveable 保留使旋转恢复/已有搜索词不自动弹键盘；TV/键盘输入不自动弹 IME 且 Back/Escape 先释放输入焦点；持久 label「搜索当前文件夹中的媒体」、前置搜索图标、48dp 清除按钮、IME 搜索动作）、纯规则 shouldAutoFocusFolderSearch、shouldStackFolderSearchOptionsMeta 与 FolderSearchOptionsRow（「包含子文件夹」ChoiceChip 与结果计数）
[POS]: ui/folder 的目录内搜索控件层。FolderScreen 在展开搜索时挂载搜索输入框与搜索选项行，仅点击展开传 autoFocus = true 并在处理后回调清除；搜索输入框统一走 AppOutlinedTextField；触屏自动聚焦经下一帧重试避免静默失败，清除与 TV/键盘提交回焦统一走 requestFocusBestEffort + moveFocusOrClear 兜底，IME 搜索提交仅触屏清焦点并隐藏键盘、TV/键盘保持输入框焦点；「包含子文件夹」开关芯片复用共享 FilterToggleChip（toggleable Role.Switch，不重复 stateDescription），结果计数使用复数资源，仅在正结果数时播报 polite liveRegion，零结果交给空态单一播报；字体倍率 ≥1.3× 时结果计数经 shouldStackFolderSearchOptionsMeta 下移到开关芯片下一行独占整行并允许两行省略，360dp 2.0× 中英完整可读。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.folder

import com.liyifan.oneframe.ui.components.AppFocusIconButton
import com.liyifan.oneframe.ui.components.AppOutlinedTextField
import com.liyifan.oneframe.ui.components.FilterToggleChip
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.liyifan.oneframe.domain.ScreenLayoutPolicy
import com.liyifan.oneframe.ui.theme.AppIcons
import com.liyifan.oneframe.ui.theme.AppIconSize
import com.liyifan.oneframe.R
import com.liyifan.oneframe.ui.components.ChoiceChip
import com.liyifan.oneframe.ui.components.moveFocusOrClear
import com.liyifan.oneframe.ui.components.releaseFocusOnBack
import com.liyifan.oneframe.ui.components.rememberTelevisionOrKeyboardInput
import com.liyifan.oneframe.ui.components.requestFocusBestEffort
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors
import com.liyifan.oneframe.ui.theme.tabular
import kotlinx.coroutines.launch

/** 仅用户点击展开、尚未处理、搜索词为空且为触屏输入时自动聚焦搜索框并弹出软键盘。 */
internal fun shouldAutoFocusFolderSearch(
    autoFocus: Boolean,
    autoFocusHandled: Boolean,
    query: String,
    televisionOrKeyboardInput: Boolean,
): Boolean = autoFocus && !autoFocusHandled && query.isEmpty() && !televisionOrKeyboardInput

@Composable
internal fun FolderSearchInput(
    query: String,
    onQueryChange: (String) -> Unit,
    onClearQuery: () -> Unit,
    modifier: Modifier = Modifier,
    autoFocus: Boolean = false,
    onAutoFocusHandled: () -> Unit = {},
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
        val shouldFocus = shouldAutoFocusFolderSearch(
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
        label = stringResource(R.string.folder_search_input_label),
        placeholder = stringResource(R.string.folder_search_placeholder),
        leadingIcon = AppIcons.Search,
        trailingIcon = {
            if (query.isNotEmpty()) {
                AppFocusIconButton(
                    onClick = {
                        onClearQuery()
                        requestInputFocus()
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

/** 字体倍率达到大字号档位（1.3×）时把结果计数下移到开关芯片下一行，避免窄屏与 200% 字号裁切。 */
internal fun shouldStackFolderSearchOptionsMeta(fontScale: Float): Boolean =
    fontScale >= ScreenLayoutPolicy.GRID_LARGE_FONT_SCALE

@Composable
internal fun FolderSearchOptionsRow(
    recursive: Boolean,
    resultCount: Int,
    onToggleRecursive: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val resultCountText = pluralStringResource(
        R.plurals.folder_search_result_count,
        resultCount,
        resultCount,
    )
    val stackMeta = shouldStackFolderSearchOptionsMeta(LocalDensity.current.fontScale)
    if (stackMeta) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .padding(
                    start = AppSpacing.screenHorizontal,
                    end = AppSpacing.screenHorizontal,
                    bottom = Spacing.s8,
                ),
            verticalArrangement = Arrangement.spacedBy(Spacing.s4),
        ) {
            FilterToggleChip(
                text = stringResource(R.string.folder_search_recursive),
                checked = recursive,
                onCheckedChange = { onToggleRecursive() },
            )
            Text(
                text = resultCountText,
                style = MaterialTheme.typography.bodySmall.tabular(),
                color = appColors.textTertiary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (resultCount > 0) {
                            Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                        } else {
                            Modifier
                        },
                    ),
            )
        }
    } else {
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
            FilterToggleChip(
                text = stringResource(R.string.folder_search_recursive),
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
                    .then(
                        if (resultCount > 0) {
                            Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                        } else {
                            Modifier
                        },
                    ),
            )
        }
    }
}
