/*
[INPUT]: 依赖 Compose foundation（selection.triStateToggleable、interaction.MutableInteractionSource、布局与 PaddingValues/imePadding、单一 LazyColumn、键盘选项/动作）、Material3（BottomSheetDefaults、ModalBottomSheet、Icon、MaterialTheme、Text、rememberModalBottomSheetState）、图标（CheckBox、IndeterminateCheckBox、CheckBoxOutlineBlank）、语义（Role、liveRegion、contentDescription、error）、focus、runtime（含 DisposableEffect、rememberUpdatedState）、ui.platform.LocalFocusManager、ui.state.ToggleableState、pluralStringResource/stringResource 与 R.string/R.plurals 的 folder_* 资源；依赖同包 FolderTagUiState、FolderTagError、folderTagErrorMessage；依赖 domain（TagPolicy、TagSelection、TagSummary）、ui.components（AppOutlinedTextField、AppPrimaryButton、AppTextButton、AppSpinner、AppSpinnerDefaults、initialFocusGroup、rememberInitialScreenFocusRequester、rememberTelevisionOrKeyboardInput、moveFocusOrClear、restoreFocusOrFallback）、ui.theme（含 rememberAppFocusIndicationForShape）
[OUTPUT]: 导出 internal FolderTagDialog（多选/单媒体打标签底部弹层：预设标签多选芯片（复用共享 ChoiceChip 并传入 enabled，不存在时一键创建并关联）、快速新建输入（持久 label 与 label 配色）与错误提示、标签三态行列表、媒体计数（等宽数字）、关闭按钮；可选 returnFocusRequester 在关闭/取消后经父窗口归还焦点，失败 moveFocusOrClear 兜底）
[POS]: ui/folder 的批量/单媒体标签底部弹层。仅在尚无任何标签时显示快捷预设芯片（复用共享 ChoiceChip 经 enabled 参数呈现禁用态与 Role.Button、文案允许两行）并标明点击即创建；显式关闭与关闭按钮先以 sheetState.hide() 播放收起动画再回调 onDismiss，拖拽条取 appColors.controlBorder，标题与预设标题带 heading 语义；单条媒体（selectedMediaIds.size == 1）副标题显示独立简短文案「点按标签添加或移除」，仅多选保留三态说明；新建输入行与按钮统一顶对齐（Alignment.Top）且按钮沿用 48dp 最小高度；新建错误状态经 rememberSaveable 保留错误名，标签行名称允许两行；新建输入框统一走 AppOutlinedTextField，支持 IME 完成提交并关联 error 语义，失败时聚焦输入框并保留输入，新建成功时仅触屏清焦点、TV/键盘保持输入框焦点；弹层内容 lambda 内读取自身 LocalFocusManager 操作 clearFocus 与 moveFocusOrClear 兜底，确保作用于弹窗窗口而非父窗口；可选 returnFocusRequester 在弹层销毁时经父窗口 restoreFocusOrFallback 归还焦点；标签行经独立 MutableInteractionSource 与 rememberAppFocusIndicationForShape(shapes.small) 接入共享焦点环并保持 Role.Checkbox；弹层使用 imePadding 避让键盘；加载状态外层单一 liveRegion 播报且 AppSpinner 不重复描述；已选媒体计数与标签行媒体计数使用等宽数字；单一 LazyColumn 承载标题/预设/输入/错误/标签项/关闭按钮（整段无嵌套滚动与固定限高），所有 item 与 items 显式提供稳定 contentType；标签行三态切换、初始焦点与 focusRestorer 保持不变。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.folder

import com.liyifan.oneframe.ui.components.AppTextButton
import com.liyifan.oneframe.ui.components.initialFocusGroup
import com.liyifan.oneframe.ui.components.moveFocusOrClear
import com.liyifan.oneframe.ui.components.rememberInitialScreenFocusRequester
import com.liyifan.oneframe.ui.components.rememberTelevisionOrKeyboardInput
import com.liyifan.oneframe.ui.components.restoreFocusOrFallback
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.selection.triStateToggleable
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import com.liyifan.oneframe.ui.theme.AppIcons
import com.liyifan.oneframe.ui.theme.AppIconSize
import com.liyifan.oneframe.R
import com.liyifan.oneframe.domain.TagPolicy
import com.liyifan.oneframe.domain.TagSelection
import com.liyifan.oneframe.domain.TagSummary
import com.liyifan.oneframe.ui.components.AppOutlinedTextField
import com.liyifan.oneframe.ui.components.ChoiceChip
import com.liyifan.oneframe.ui.components.AppPrimaryButton
import com.liyifan.oneframe.ui.components.AppSpinner
import com.liyifan.oneframe.ui.components.AppSpinnerDefaults
import com.liyifan.oneframe.ui.components.appSheetWindowInsets
import com.liyifan.oneframe.ui.components.AppMessageSeverity
import com.liyifan.oneframe.ui.components.AppStatusMessage
import com.liyifan.oneframe.ui.theme.AppComponentTokens
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors
import com.liyifan.oneframe.ui.theme.controlBorder
import com.liyifan.oneframe.ui.theme.rememberAppFocusIndicationForShape
import com.liyifan.oneframe.ui.theme.tabular
import com.liyifan.oneframe.ui.theme.AppList
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class, ExperimentalComposeUiApi::class)
@Composable
internal fun FolderTagDialog(
    state: FolderTagUiState,
    onDismiss: () -> Unit,
    onToggleTag: (Long) -> Unit,
    onCreateTag: (String, (FolderTagError?) -> Unit) -> Unit,
    returnFocusRequester: FocusRequester? = null,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val dismissScope = rememberCoroutineScope()
    var dismissing by remember { mutableStateOf(false) }
    val dismissAfterHide: () -> Unit = {
        if (!dismissing) {
            dismissing = true
            dismissScope.launch {
                runCatching { sheetState.hide() }
                onDismiss()
            }
        }
    }
    var newTagName by rememberSaveable { mutableStateOf("") }
    var createErrorName by rememberSaveable { mutableStateOf<String?>(null) }
    val createError: FolderTagError? = createErrorName?.let { name ->
        FolderTagError.entries.firstOrNull { error -> error.name == name }
    }
    val setCreateError: (FolderTagError?) -> Unit = { error -> createErrorName = error?.name }
    val televisionOrKeyboardInput = rememberTelevisionOrKeyboardInput()
    val currentReturnFocusRequester by rememberUpdatedState(returnFocusRequester)
    val currentTelevisionOrKeyboardInput by rememberUpdatedState(televisionOrKeyboardInput)
    val newTagFocusRequester = remember { FocusRequester() }
    val loadingLabel = stringResource(R.string.folder_tag_loading)
    val initialFocusRequester = rememberInitialScreenFocusRequester(
        isReady = !state.loading,
        key = "folder-tag-dialog",
    )
    val interactionEnabled = !state.loading && !state.creating && state.pendingTagIds.isEmpty()
    val createErrorText = when (val error = createError) {
        null -> null
        else -> folderTagErrorMessage(error)
    }
    val stateErrorText = when (val error = state.error) {
        null -> null
        else -> folderTagErrorMessage(error)
    }

    ModalBottomSheet(
        onDismissRequest = dismissAfterHide,
        sheetState = sheetState,
        containerColor = appColors.surface,
        shape = MaterialTheme.shapes.extraLarge,
        dragHandle = { BottomSheetDefaults.DragHandle(color = appColors.controlBorder) },
        contentWindowInsets = { appSheetWindowInsets() },
    ) {
        val dialogFocusManager = LocalFocusManager.current
        val requestNewTagFocus: () -> Unit = {
            runCatching { newTagFocusRequester.requestFocus() }.onFailure {
                dialogFocusManager.moveFocusOrClear()
            }
        }
        val submitNewTag: () -> Unit = {
            if (interactionEnabled) {
                onCreateTag(newTagName) { error ->
                    if (error == null) {
                        newTagName = ""
                        setCreateError(null)
                        if (televisionOrKeyboardInput) {
                            requestNewTagFocus()
                        } else {
                            dialogFocusManager.clearFocus()
                        }
                    } else {
                        setCreateError(error)
                        requestNewTagFocus()
                    }
                }
            }
        }
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .focusRestorer()
                .initialFocusGroup(initialFocusRequester),
            contentPadding = PaddingValues(
                start = AppSpacing.sheetHorizontal,
                end = AppSpacing.sheetHorizontal,
                bottom = AppSpacing.sheetBottom,
            ),
        ) {
            item(key = "title", contentType = "tag-dialog-title") {
                Text(
                    text = stringResource(R.string.folder_tag_dialog_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = appColors.textPrimary,
                    modifier = Modifier.semantics { heading() },
                )
            }
            item(key = "subtitle", contentType = "tag-dialog-subtitle") {
                Spacer(Modifier.height(AppSpacing.sheetTitleGap))
                val subtitleText = if (state.selectedMediaIds.size == 1) {
                    stringResource(R.string.folder_tag_dialog_subtitle_single)
                } else {
                    pluralStringResource(
                        R.plurals.folder_tag_dialog_subtitle,
                        state.selectedMediaIds.size,
                        state.selectedMediaIds.size,
                    )
                }
                Text(
                    text = subtitleText,
                    style = MaterialTheme.typography.bodySmall.tabular(),
                    color = appColors.textSecondary,
                )
                Spacer(Modifier.height(AppSpacing.sectionHeaderGap))
            }
            if (state.tags.isEmpty()) {
                item(key = "presets", contentType = "tag-dialog-presets") {
                    Text(
                        text = stringResource(R.string.folder_tag_presets_title),
                        style = MaterialTheme.typography.labelLarge,
                        color = appColors.textSecondary,
                        modifier = Modifier.semantics { heading() },
                    )
                    Spacer(Modifier.height(Spacing.s8))
                    val presetNames = listOf(
                        stringResource(R.string.folder_tag_preset_1),
                        stringResource(R.string.folder_tag_preset_2),
                        stringResource(R.string.folder_tag_preset_3),
                        stringResource(R.string.folder_tag_preset_4),
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(AppSpacing.controlGap),
                        verticalArrangement = Arrangement.spacedBy(Spacing.s8),
                    ) {
                        presetNames.forEach { presetName ->
                            TagPresetChip(
                                text = stringResource(
                                    R.string.folder_tag_preset_create_format,
                                    presetName,
                                ),
                                selected = false,
                                enabled = interactionEnabled,
                                onClick = {
                                    onCreateTag(presetName) { error ->
                                        if (error == null) {
                                            setCreateError(null)
                                        } else {
                                            setCreateError(error)
                                            requestNewTagFocus()
                                        }
                                    }
                                },
                            )
                        }
                    }
                    Spacer(Modifier.height(Spacing.s8))
                }
            }
            item(key = "new-tag-input", contentType = "tag-dialog-new-input") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.controlGap),
                    verticalAlignment = Alignment.Top,
                ) {
                    AppOutlinedTextField(
                        value = newTagName,
                        onValueChange = {
                            newTagName = it
                            setCreateError(null)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .focusRequester(newTagFocusRequester)
                            .semantics {
                                if (createErrorText != null) error(createErrorText)
                            },
                        singleLine = true,
                        enabled = interactionEnabled,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { submitNewTag() }),
                        placeholder = stringResource(R.string.folder_tag_new_placeholder),
                        isError = createError != null,
                        label = stringResource(R.string.folder_tag_new_label),
                        textStyle = MaterialTheme.typography.bodyMedium,
                    )
                    AppPrimaryButton(
                        text = stringResource(R.string.folder_tag_add),
                        onClick = submitNewTag,
                        loading = state.creating,
                        enabled = interactionEnabled,
                    )
                }
            }
            if (createErrorText != null) {
                item(key = "create-error", contentType = "tag-dialog-error") {
                    AppStatusMessage(
                        text = createErrorText,
                        severity = AppMessageSeverity.ERROR,
                        modifier = Modifier.padding(top = Spacing.s4),
                    )
                }
            }
            if (stateErrorText != null) {
                item(key = "state-error", contentType = "tag-dialog-error") {
                    AppStatusMessage(
                        text = stateErrorText,
                        severity = AppMessageSeverity.ERROR,
                        modifier = Modifier.padding(top = Spacing.s4),
                    )
                }
            }
            when {
                state.loading -> item(key = "loading", contentType = "tag-dialog-loading") {
                    Spacer(Modifier.height(AppSpacing.controlGap))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(Spacing.s96)
                            .semantics(mergeDescendants = true) {
                                contentDescription = loadingLabel
                                liveRegion = LiveRegionMode.Polite
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        AppSpinner(
                            size = AppSpinnerDefaults.MediumSize,
                            strokeWidth = AppSpinnerDefaults.MediumStroke,
                            color = appColors.accent,
                        )
                    }
                }

                state.tags.isEmpty() -> item(key = "empty-tags", contentType = "tag-dialog-empty") {
                    Text(
                        text = stringResource(R.string.folder_tag_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = appColors.textSecondary,
                        modifier = Modifier.padding(vertical = Spacing.s24),
                    )
                }

                else -> items(
                    items = state.tags,
                    key = { tag -> tag.id },
                    contentType = { "tag-row" },
                ) { tag ->
                    FolderTagRow(
                        tag = tag,
                        selection = TagPolicy.tagSelectionState(
                            selectedMediaIds = state.selectedMediaIds,
                            tagIdsByMedia = state.tagIdsByMedia,
                            tagId = tag.id,
                        ),
                        enabled = interactionEnabled,
                        onClick = { onToggleTag(tag.id) },
                    )
                }
            }
            item(key = "close", contentType = "tag-dialog-close") {
                Spacer(Modifier.height(AppSpacing.controlGap))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    AppTextButton(
                        onClick = dismissAfterHide,
                        modifier = Modifier.heightIn(min = AppComponentTokens.TouchTarget),
                    ) {
                        Text(
                            text = stringResource(R.string.folder_tag_close),
                            style = MaterialTheme.typography.labelLarge,
                            color = appColors.accent,
                        )
                    }
                }
            }
        }
    }
    val parentFocusManager = LocalFocusManager.current
    DisposableEffect(Unit) {
        onDispose {
            if (!currentTelevisionOrKeyboardInput) return@onDispose
            val requester = currentReturnFocusRequester ?: return@onDispose
            parentFocusManager.restoreFocusOrFallback(requester)
        }
    }
}

@Composable
private fun FolderTagRow(
    tag: TagSummary,
    selection: TagSelection,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val toggleState = when (selection) {
        TagSelection.ALL -> ToggleableState.On
        TagSelection.SOME -> ToggleableState.Indeterminate
        TagSelection.NONE -> ToggleableState.Off
    }
    val icon = when (selection) {
        TagSelection.ALL -> AppIcons.CheckBox
        TagSelection.SOME -> AppIcons.IndeterminateCheckBox
        TagSelection.NONE -> AppIcons.CheckBoxOutlineBlank
    }
    val iconTint = when (selection) {
        TagSelection.ALL, TagSelection.SOME -> appColors.accent
        TagSelection.NONE -> appColors.textTertiary
    }
    val shape = MaterialTheme.shapes.small
    val interactionSource = remember { MutableInteractionSource() }
    val focusIndication = rememberAppFocusIndicationForShape(
        shape = shape,
        drawPressOverlay = true,
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .triStateToggleable(
                state = toggleState,
                interactionSource = interactionSource,
                indication = focusIndication,
                onClick = onClick,
                enabled = enabled,
                role = Role.Checkbox,
            )
            .heightIn(min = AppList.rowMinHeight)
            .padding(horizontal = Spacing.s4, vertical = Spacing.s8),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(AppIconSize.s24),
        )
        Spacer(Modifier.width(Spacing.s12))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = tag.name,
                style = MaterialTheme.typography.titleSmall,
                color = appColors.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(AppSpacing.tightGap))
            Text(
                text = pluralStringResource(
                    R.plurals.folder_tag_row_media_count,
                    tag.mediaCount,
                    tag.mediaCount,
                ),
                style = MaterialTheme.typography.bodySmall.tabular(),
                color = appColors.textTertiary,
            )
        }
    }
}

@Composable
private fun TagPresetChip(
    text: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    ChoiceChip(
        selected = selected,
        onClick = onClick,
        enabled = enabled,
        role = Role.Button,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
