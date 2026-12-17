/*
[INPUT]: 依赖 Compose foundation（selection.triStateToggleable、布局、LazyColumn）、Material3（BottomSheetDefaults、ModalBottomSheet、CircularProgressIndicator、Icon、MaterialTheme、OutlinedTextField、OutlinedTextFieldDefaults、Text、TextButton、rememberModalBottomSheetState）、图标（CheckBox、IndeterminateCheckBox、CheckBoxOutlineBlank）、语义（Role、liveRegion）、runtime（remember、rememberSaveable、mutableStateOf）、ui.state.ToggleableState、ui.res.stringResource 与 R.string 的 folder_* 字符串资源；依赖同包 FolderTagUiState、FolderTagError、folderTagErrorMessage；依赖 domain（TagPolicy、TagSelection、TagSummary）、ui.components（AppPrimaryButton、AppTextButton、initialFocusGroup、rememberInitialScreenFocusRequester）、ui.theme；焦点控件复用 ui.components 的 AppTextButton
[OUTPUT]: 导出 internal FolderTagDialog（多选/单媒体打标签底部弹层：预设标签多选芯片（Role.Checkbox；不存在时一键创建并关联）、快速新建输入（持久 label 与 label 配色）与错误提示、标签三态行列表、媒体计数、关闭按钮）
[POS]: ui/folder 的批量标签底部弹层。FolderRoute 在 tagState.visible 时挂载并传入控制器回调；只接受状态与回调，预设芯片以 toggleable(Role.Checkbox) 表达多选，标签行通过 Modifier.triStateToggleable 暴露 On/Off/Indeterminate 语义供 TalkBack 读出三态，点击即触发切换并写库；新建与更新错误以 FolderTagError 保存并经 folderTagErrorMessage 按当前语言渲染；弹层打开后经 initialFocusGroup 落焦首个可操作控件，标签 LazyColumn 挂 focusRestorer 记忆行焦点。
[PROTOCOL]: 变更时更新此头部，然后检查 CLAUDE.md
 */

package com.liyifan.oneframe.ui.folder

import com.liyifan.oneframe.ui.components.AppTextButton
import com.liyifan.oneframe.ui.components.initialFocusGroup
import com.liyifan.oneframe.ui.components.rememberInitialScreenFocusRequester
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.selection.triStateToggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.liyifan.oneframe.ui.theme.AppIcons
import com.liyifan.oneframe.ui.theme.AppIconSize
import com.liyifan.oneframe.R
import com.liyifan.oneframe.domain.TagPolicy
import com.liyifan.oneframe.domain.TagSelection
import com.liyifan.oneframe.domain.TagSummary
import com.liyifan.oneframe.ui.components.AppPrimaryButton
import com.liyifan.oneframe.ui.components.appSheetWindowInsets
import com.liyifan.oneframe.ui.components.AppMessageSeverity
import com.liyifan.oneframe.ui.components.AppStatusMessage
import com.liyifan.oneframe.ui.theme.AppComponentTokens
import com.liyifan.oneframe.ui.theme.AppSpacing
import com.liyifan.oneframe.ui.theme.Spacing
import com.liyifan.oneframe.ui.theme.appColors
import com.liyifan.oneframe.ui.theme.controlBorder

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class, ExperimentalComposeUiApi::class)
@Composable
internal fun FolderTagDialog(
    state: FolderTagUiState,
    onDismiss: () -> Unit,
    onToggleTag: (Long) -> Unit,
    onCreateTag: (String, (FolderTagError?) -> Unit) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var newTagName by rememberSaveable { mutableStateOf("") }
    var createError by remember { mutableStateOf<FolderTagError?>(null) }
    val focusManager = LocalFocusManager.current
    val initialFocusRequester = rememberInitialScreenFocusRequester(
        isReady = !state.loading,
        key = state.selectedMediaIds,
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
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = appColors.surface,
        shape = MaterialTheme.shapes.extraLarge,
        dragHandle = { BottomSheetDefaults.DragHandle(color = appColors.controlBorder) },
        contentWindowInsets = { appSheetWindowInsets() },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = AppSpacing.sheetHorizontal)
                .padding(bottom = AppSpacing.sheetBottom)
                .initialFocusGroup(initialFocusRequester),
        ) {
            Text(
                text = stringResource(R.string.folder_tag_dialog_title),
                style = MaterialTheme.typography.titleLarge,
                color = appColors.textPrimary,
            )
            Spacer(Modifier.height(AppSpacing.sheetTitleGap))
            Text(
                text = stringResource(
                    R.string.folder_tag_dialog_subtitle,
                    state.selectedMediaIds.size,
                ),
                style = MaterialTheme.typography.bodySmall,
                color = appColors.textSecondary,
            )
            Spacer(Modifier.height(AppSpacing.sectionHeaderGap))
            Text(
                text = stringResource(R.string.folder_tag_presets_title),
                style = MaterialTheme.typography.labelLarge,
                color = appColors.textSecondary,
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
                    val normalizedPreset = TagPolicy.normalizeName(presetName)
                    val existing = state.tags.firstOrNull {
                        TagPolicy.normalizeName(it.name) == normalizedPreset
                    }
                    val selected = existing != null && TagPolicy.tagSelectionState(
                        selectedMediaIds = state.selectedMediaIds,
                        tagIdsByMedia = state.tagIdsByMedia,
                        tagId = existing.id,
                    ) != TagSelection.NONE
                    TagPresetChip(
                        text = presetName,
                        selected = selected,
                        enabled = interactionEnabled,
                        onClick = {
                            if (existing != null) {
                                onToggleTag(existing.id)
                            } else {
                                onCreateTag(presetName) { error ->
                                    if (error == null) createError = null else createError = error
                                }
                            }
                        },
                    )
                }
            }
            Spacer(Modifier.height(Spacing.s8))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.controlGap),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = newTagName,
                    onValueChange = {
                        newTagName = it
                        createError = null
                    },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    enabled = interactionEnabled,
                    placeholder = {
                        Text(
                            text = stringResource(R.string.folder_tag_new_placeholder),
                            style = MaterialTheme.typography.bodyMedium,
                            color = appColors.textTertiary,
                        )
                    },
                    isError = createError != null,
                    label = {
                        Text(
                            text = stringResource(R.string.folder_tag_new_label),
                            style = MaterialTheme.typography.bodySmall,
                        )
                    },
                    shape = MaterialTheme.shapes.small,
                    textStyle = MaterialTheme.typography.bodyMedium,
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
                AppPrimaryButton(
                    text = stringResource(R.string.folder_tag_add),
                    onClick = {
                        onCreateTag(newTagName) { error ->
                            if (error == null) {
                                newTagName = ""
                                createError = null
                                focusManager.clearFocus()
                            } else {
                                createError = error
                            }
                        }
                    },
                    loading = state.creating,
                    enabled = interactionEnabled,
                )
            }
            if (createErrorText != null) {
                AppStatusMessage(
                    text = createErrorText,
                    severity = AppMessageSeverity.ERROR,
                    modifier = Modifier.padding(top = Spacing.s4),
                )
            }
            if (stateErrorText != null) {
                AppStatusMessage(
                    text = stateErrorText,
                    severity = AppMessageSeverity.ERROR,
                    modifier = Modifier.padding(top = Spacing.s4),
                )
            }
            Spacer(Modifier.height(AppSpacing.controlGap))
            when {
                state.loading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(96.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(AppIconSize.s24),
                            color = appColors.accent,
                            strokeWidth = 2.dp,
                        )
                    }
                }

                state.tags.isEmpty() -> {
                    Text(
                        text = stringResource(R.string.folder_tag_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = appColors.textSecondary,
                        modifier = Modifier.padding(vertical = Spacing.s24),
                    )
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 360.dp)
                            .focusRestorer(),
                    ) {
                        items(items = state.tags, key = { tag -> tag.id }) { tag ->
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
                }
            }
            Spacer(Modifier.height(AppSpacing.controlGap))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                AppTextButton(
                    onClick = onDismiss,
                    modifier = Modifier.heightIn(min = 48.dp),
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
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .triStateToggleable(
                state = toggleState,
                onClick = onClick,
                enabled = enabled,
                role = Role.Checkbox,
            )
            .heightIn(min = 52.dp)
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
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(AppSpacing.tightGap))
            Text(
                text = stringResource(R.string.folder_tag_row_media_count, tag.mediaCount),
                style = MaterialTheme.typography.bodySmall,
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
    val shape = MaterialTheme.shapes.small
    val contentColor = if (selected) appColors.onAccent else appColors.textSecondary
    Box(
        modifier = Modifier
            .clip(shape)
            .background(if (selected) appColors.accent else appColors.surfaceElevated)
            .then(if (selected) Modifier else Modifier.border(1.dp, appColors.controlBorder, shape))
            .toggleable(
                value = selected,
                enabled = enabled,
                role = Role.Checkbox,
                onValueChange = { onClick() },
            )
            .heightIn(min = AppComponentTokens.ChipMinHeight)
            .padding(horizontal = Spacing.s16, vertical = Spacing.s8),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = contentColor,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
